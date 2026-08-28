package org.rise.app.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.BadgeDao
import org.rise.app.data.local.BadgeEntity
import org.rise.app.data.local.MissionDao
import org.rise.app.data.local.ProfessionalVerificationEntity
import org.rise.app.data.local.ReputationDao
import org.rise.app.data.local.ReputationEntity
import org.rise.app.data.local.VolunteerDao
import org.rise.app.data.local.VolunteerEntity
import org.rise.app.domain.badges.BadgeContext
import org.rise.app.domain.badges.BadgeDef
import org.rise.app.domain.badges.BadgeEngine
import org.rise.app.domain.impact.ImpactCalculator
import org.rise.app.domain.matching.VolunteerMatchInput
import org.rise.app.domain.model.ImpactStats
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerProfileView
import org.rise.app.domain.reputation.ReputationEngine
import org.rise.app.domain.reputation.ReputationSignals

/**
 * Owns volunteer identity, the impact profile aggregation, and the derived reputation/badges.
 * Impact numbers are always recomputed from missions — never stored ad-hoc — so they cannot drift.
 */
class VolunteerRepository(
    private val volunteerDao: VolunteerDao,
    private val missionDao: MissionDao,
    private val badgeDao: BadgeDao,
    private val reputationDao: ReputationDao,
    private val audit: AuditLogger,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    fun observeVolunteer(id: String): Flow<VolunteerEntity?> = volunteerDao.observe(id)
    suspend fun getVolunteer(id: String): VolunteerEntity? = volunteerDao.get(id)
    suspend fun allVolunteers(): List<VolunteerEntity> = volunteerDao.all()
    suspend fun upsert(v: VolunteerEntity) = volunteerDao.upsert(v)

    suspend fun setActive(id: String, active: Boolean) {
        val v = volunteerDao.get(id) ?: return
        volunteerDao.upsert(v.copy(active = active))
        audit.log("VOLUNTEER_ACTIVE", "volunteer", id, actorRole = "volunteer", newState = active.toString())
    }

    suspend fun setAutoAssign(id: String, enabled: Boolean) {
        val v = volunteerDao.get(id) ?: return
        volunteerDao.upsert(v.copy(autoAssign = enabled))
        audit.log("VOLUNTEER_AUTOASSIGN", "volunteer", id, actorRole = "volunteer", newState = enabled.toString())
    }

    /** Local-only profile photo (a file path in the app's private storage). Never leaves the device. */
    suspend fun setPhoto(id: String, path: String?) {
        val v = volunteerDao.get(id) ?: return
        volunteerDao.upsert(v.copy(photoRef = path))
        audit.log("VOLUNTEER_PHOTO", "volunteer", id, actorRole = "volunteer", newState = if (path != null) "set" else "cleared")
    }

    suspend fun submitVerification(volunteerId: String, professionKey: String, credentialType: String, credentialRef: String?) {
        val v = volunteerDao.get(volunteerId) ?: return
        volunteerDao.upsertVerification(
            ProfessionalVerificationEntity(
                id = ids.prefixed("ver"),
                volunteerId = volunteerId,
                professionKey = professionKey,
                credentialType = credentialType,
                credentialRef = credentialRef,
                status = VerificationStatus.PENDING,
                submittedAt = clock.nowMillis(),
                reviewedAt = null,
                reviewerNote = null,
            ),
        )
        volunteerDao.upsert(v.copy(verification = VerificationStatus.PENDING))
        audit.log("VERIFICATION_SUBMITTED", "volunteer", volunteerId, actorRole = "volunteer",
            newState = "PENDING", note = "profession=$professionKey")
    }

    /** Live impact profile for the "dopamine" screen. */
    fun observeProfileView(volunteerId: String): Flow<VolunteerProfileView?> =
        combine(
            volunteerDao.observe(volunteerId),
            missionDao.observeForVolunteer(volunteerId),
            badgeDao.observeForVolunteer(volunteerId),
            reputationDao.observe(volunteerId),
        ) { volunteer, missions, badges, reputation ->
            volunteer?.let {
                VolunteerProfileView(it, ImpactCalculator.compute(missions), badges, reputation)
            }
        }

    /** Assembles the inputs the matching engine needs for all active volunteers (keeps engine pure). */
    suspend fun matchInputs(): List<VolunteerMatchInput> = volunteerDao.allActive().map { v ->
        val missions = missionDao.getForVolunteer(v.id)
        VolunteerMatchInput(
            volunteer = v,
            activeMissionCount = missions.count { it.status.countsAsActive },
            missionsCompleted = missions.count { it.status == MissionStatus.COMPLETED || it.status == MissionStatus.VALIDATED },
        )
    }

    /**
     * Recomputes impact-derived reputation and awards any newly earned badges. Returns the badges
     * newly unlocked so the UI can celebrate them. Called after mission completion.
     */
    suspend fun recomputeDerived(volunteerId: String): List<BadgeDef> {
        val v = volunteerDao.get(volunteerId) ?: return emptyList()
        val missions = missionDao.getForVolunteer(volunteerId)
        val stats = ImpactCalculator.compute(missions)

        // Reputation
        val accepted = missions.count { it.acceptedAt != null }
        val completed = missions.count { it.status == MissionStatus.COMPLETED || it.status == MissionStatus.VALIDATED }
        val cancelled = missions.count { it.status == MissionStatus.CANCELLED }
        val responseTimes = missions.mapNotNull { m ->
            if (m.offeredAt != null && m.acceptedAt != null) ((m.acceptedAt - m.offeredAt) / 60000).toInt() else null
        }
        val avgResponse = if (responseTimes.isEmpty()) 30 else responseTimes.average().toInt()
        val signals = ReputationSignals(
            missionsAccepted = accepted,
            missionsCompleted = completed,
            cancellations = cancelled,
            avgResponseMinutes = avgResponse,
            avgRating = 4.6f, // seeded default until validations accumulate
            verification = v.verification,
        )
        val rep = ReputationEngine.evaluate(signals)
        reputationDao.upsert(
            ReputationEntity(
                volunteerId = volunteerId,
                score = rep.score,
                missionsAccepted = accepted,
                missionsCompleted = completed,
                cancellations = cancelled,
                avgResponseMinutes = avgResponse,
                rating = signals.avgRating,
                updatedAt = clock.nowMillis(),
            ),
        )

        // Badges
        val existing = badgeDao.getForVolunteer(volunteerId).map { it.badgeKey }.toSet()
        val newly = BadgeEngine.newlyEarned(BadgeContext(stats, v.verification), existing)
        if (newly.isNotEmpty()) {
            badgeDao.upsertAll(newly.map {
                BadgeEntity(ids.prefixed("badge"), volunteerId, it.key, clock.nowMillis())
            })
            audit.log("BADGES_AWARDED", "volunteer", volunteerId, actorRole = "system",
                newState = newly.joinToString(",") { it.key })
        }
        return newly
    }

    suspend fun currentStats(volunteerId: String): ImpactStats =
        ImpactCalculator.compute(missionDao.getForVolunteer(volunteerId))
}
