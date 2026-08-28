package org.rise.app.data.repository

import kotlinx.coroutines.flow.Flow
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.EvidenceDao
import org.rise.app.data.local.EvidenceEntity
import org.rise.app.data.local.MissionDao
import org.rise.app.data.local.MissionEntity
import org.rise.app.data.local.RecoveryDao
import org.rise.app.data.local.VolunteerDao
import org.rise.app.domain.badges.BadgeDef
import org.rise.app.domain.impact.ProfessionRates
import org.rise.app.domain.matching.MatchingEngine
import org.rise.app.domain.model.EvidenceType
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.Provenance

/** Outcome of a mission state transition — models the 2-active-mission rule explicitly. */
sealed interface MissionActionResult {
    data class Success(val mission: MissionEntity) : MissionActionResult
    /** Blocked by a business rule; [reason] is safe to show the user. */
    data class Rejected(val reason: String) : MissionActionResult
}

/** Result of completing a mission — carries any badges newly unlocked, for celebration. */
data class CompletionResult(val mission: MissionEntity, val newlyEarnedBadges: List<BadgeDef>)

/**
 * Owns the mission lifecycle. The core invariant — a volunteer may never hold more than
 * [MatchingEngine.MAX_ACTIVE_MISSIONS] active missions — is enforced here at acceptance time,
 * even when auto-assign is on. Completion recomputes the volunteer's impact and badges.
 */
class MissionRepository(
    private val missionDao: MissionDao,
    private val volunteerDao: VolunteerDao,
    private val recoveryDao: RecoveryDao,
    private val evidenceDao: EvidenceDao,
    private val volunteerRepository: VolunteerRepository,
    private val caseRepository: CaseRepository,
    private val audit: AuditLogger,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    fun observeForVolunteer(vid: String): Flow<List<MissionEntity>> = missionDao.observeForVolunteer(vid)
    fun observeForCase(caseId: String): Flow<List<MissionEntity>> = missionDao.observeForCase(caseId)
    fun observeMission(id: String): Flow<MissionEntity?> = missionDao.observe(id)
    suspend fun getMission(id: String): MissionEntity? = missionDao.get(id)
    suspend fun activeCount(volunteerId: String): Int = missionDao.activeCountForVolunteer(volunteerId)

    /**
     * True if the volunteer has already *committed* to this action (accepted/in-progress/completed).
     * A merely RECOMMENDED (not yet accepted) mission must NOT hide the need from discovery — it is
     * still something the volunteer can choose to accept.
     */
    suspend fun hasMissionForAction(actionId: String, volunteerId: String): Boolean =
        missionDao.getForAction(actionId).any {
            it.volunteerId == volunteerId &&
                (it.status.countsAsActive ||
                    it.status == MissionStatus.COMPLETED || it.status == MissionStatus.VALIDATED)
        }

    /** Inserts an already-completed mission (used only by seeding to give a profile real history). */
    suspend fun insertHistorical(
        volunteerId: String, caseId: String, actionId: String,
        hours: Double, people: Int, rateSnapshot: Long, completedAt: Long,
    ) {
        missionDao.upsert(
            MissionEntity(
                id = ids.prefixed("mission"), caseId = caseId, actionId = actionId, volunteerId = volunteerId,
                status = MissionStatus.COMPLETED, recommendationId = null,
                offeredAt = completedAt - 7_200_000, acceptedAt = completedAt - 6_600_000,
                startedAt = completedAt - 3_600_000, completedAt = completedAt,
                hoursLogged = hours, ratePerHourCopSnapshot = rateSnapshot, peopleImpactedSnapshot = people, note = null,
            ),
        )
    }

    /** Creates a RECOMMENDED mission tying an action to a suggested volunteer. Not yet accepted. */
    suspend fun createRecommendation(
        caseId: String,
        actionId: String,
        suggestedVolunteerId: String?,
        recommendationId: String?,
    ): MissionEntity {
        val mission = MissionEntity(
            id = ids.prefixed("mission"),
            caseId = caseId,
            actionId = actionId,
            volunteerId = suggestedVolunteerId,
            status = MissionStatus.RECOMMENDED,
            recommendationId = recommendationId,
            offeredAt = clock.nowMillis(),
            acceptedAt = null,
            startedAt = null,
            completedAt = null,
            hoursLogged = 0.0,
            ratePerHourCopSnapshot = 0,
            peopleImpactedSnapshot = 0,
            note = null,
        )
        missionDao.upsert(mission)
        audit.log("MISSION_RECOMMENDED", "mission", mission.id, actorRole = "agent",
            newState = MissionStatus.RECOMMENDED.name, note = "action=$actionId")
        return mission
    }

    /**
     * Accept help for an action: reuse an existing RECOMMENDED mission for this volunteer if one
     * exists (e.g. one the agent proposed), otherwise create it, then accept. Avoids duplicate
     * missions when a volunteer accepts a need already recommended to them.
     */
    suspend fun acceptForAction(caseId: String, actionId: String, volunteerId: String): MissionActionResult {
        val existing = missionDao.getForAction(actionId)
            .firstOrNull { it.volunteerId == volunteerId && it.status == MissionStatus.RECOMMENDED }
        val mission = existing ?: createRecommendation(caseId, actionId, volunteerId, null)
        return accept(mission.id, volunteerId)
    }

    /**
     * A volunteer accepts a mission. Enforces the active-mission cap. Even under auto-assign this
     * is the gate — nothing is ever assigned without an explicit acceptance passing this rule.
     */
    suspend fun accept(missionId: String, volunteerId: String): MissionActionResult {
        val mission = missionDao.get(missionId) ?: return MissionActionResult.Rejected("La misión ya no existe.")
        if (mission.status == MissionStatus.ACCEPTED || mission.status == MissionStatus.IN_PROGRESS) {
            return MissionActionResult.Rejected("Esta misión ya está en curso.")
        }
        val active = missionDao.activeCountForVolunteer(volunteerId)
        if (active >= MatchingEngine.MAX_ACTIVE_MISSIONS) {
            return MissionActionResult.Rejected(
                "Ya tienes ${MatchingEngine.MAX_ACTIVE_MISSIONS} misiones activas. Completa una antes de aceptar otra.",
            )
        }
        val updated = mission.copy(
            volunteerId = volunteerId,
            status = MissionStatus.ACCEPTED,
            acceptedAt = clock.nowMillis(),
        )
        missionDao.upsert(updated)
        audit.log("MISSION_ACCEPTED", "mission", missionId, actorRole = "volunteer", actorId = volunteerId,
            previousState = mission.status.name, newState = MissionStatus.ACCEPTED.name)
        return MissionActionResult.Success(updated)
    }

    suspend fun decline(missionId: String, volunteerId: String) {
        val mission = missionDao.get(missionId) ?: return
        missionDao.upsert(mission.copy(status = MissionStatus.DECLINED))
        audit.log("MISSION_DECLINED", "mission", missionId, actorRole = "volunteer", actorId = volunteerId,
            previousState = mission.status.name, newState = MissionStatus.DECLINED.name)
    }

    suspend fun start(missionId: String): MissionActionResult {
        val mission = missionDao.get(missionId) ?: return MissionActionResult.Rejected("La misión ya no existe.")
        val updated = mission.copy(status = MissionStatus.IN_PROGRESS, startedAt = clock.nowMillis())
        missionDao.upsert(updated)
        audit.log("MISSION_STARTED", "mission", missionId, actorRole = "volunteer", actorId = mission.volunteerId,
            previousState = mission.status.name, newState = MissionStatus.IN_PROGRESS.name)
        return MissionActionResult.Success(updated)
    }

    suspend fun cancel(missionId: String, reason: String?) {
        val mission = missionDao.get(missionId) ?: return
        missionDao.upsert(mission.copy(status = MissionStatus.CANCELLED, note = reason))
        audit.log("MISSION_CANCELLED", "mission", missionId, actorRole = "volunteer", actorId = mission.volunteerId,
            previousState = mission.status.name, newState = MissionStatus.CANCELLED.name, note = reason)
        mission.volunteerId?.let { volunteerRepository.recomputeDerived(it) }
    }

    suspend fun addEvidence(caseId: String, missionId: String?, type: EvidenceType, ref: String, caption: String?, authorRole: String) {
        evidenceDao.upsert(
            EvidenceEntity(
                id = ids.prefixed("ev"),
                caseId = caseId,
                missionId = missionId,
                type = type,
                ref = ref,
                caption = caption,
                provenance = if (authorRole == "seeker") Provenance.OBSERVED else Provenance.PROFESSIONAL_INPUT,
                authorRole = authorRole,
                createdAt = clock.nowMillis(),
            ),
        )
        audit.log("EVIDENCE_ADDED", "evidence", missionId ?: caseId, actorRole = authorRole, note = type.name)
    }

    /**
     * Completes a mission: snapshots the profession rate, records hours & people impacted, marks the
     * linked action DONE (which cascades plan/case progress), and recomputes the volunteer's impact.
     */
    suspend fun completeWithEvidence(
        missionId: String,
        hoursLogged: Double,
        peopleImpacted: Int,
        evidenceCaption: String?,
    ): CompletionResult? {
        val mission = missionDao.get(missionId) ?: return null
        val volunteerId = mission.volunteerId ?: return null
        val volunteer = volunteerDao.get(volunteerId)
        val rate = ProfessionRates.rateFor(volunteer?.professionKey)

        if (evidenceCaption != null) {
            addEvidence(mission.caseId, missionId, EvidenceType.NOTE, evidenceCaption, evidenceCaption, authorRole = "volunteer")
        }

        val completed = mission.copy(
            status = MissionStatus.COMPLETED,
            completedAt = clock.nowMillis(),
            hoursLogged = hoursLogged,
            ratePerHourCopSnapshot = rate,
            peopleImpactedSnapshot = peopleImpacted,
        )
        missionDao.upsert(completed)
        audit.log("MISSION_COMPLETED", "mission", missionId, actorRole = "volunteer", actorId = volunteerId,
            previousState = mission.status.name, newState = MissionStatus.COMPLETED.name,
            note = "hours=$hoursLogged;people=$peopleImpacted")

        // Cascade: the action linked to this mission is now done.
        caseRepository.markActionDone(mission.actionId)

        val newBadges = volunteerRepository.recomputeDerived(volunteerId)
        return CompletionResult(completed, newBadges)
    }
}
