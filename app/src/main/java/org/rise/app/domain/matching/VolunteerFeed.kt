package org.rise.app.domain.matching

import org.rise.app.data.local.CaseEntity
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.repository.CaseRepository
import org.rise.app.data.repository.MissionRepository
import org.rise.app.data.repository.VolunteerRepository
import org.rise.app.core.Geo
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.MatchCandidate

/** One discovered, compatible need for a volunteer — case + action + why it matches. */
data class FeedItem(
    val case: CaseEntity,
    val action: RecoveryActionEntity,
    val match: MatchCandidate,
    /** Non-identifying locality shown in the feed. */
    val localityLabel: String?,
)

/**
 * Builds a volunteer's discovery feed: ready actions across open cases, scored for THIS volunteer,
 * best first. This is the "hay N necesidades cerca de ti que coinciden con tus habilidades" surface —
 * recommendations, never assignments. Volunteers at the active-mission cap still see items, but the
 * card shows they must free capacity first.
 */
class VolunteerFeedBuilder(
    private val caseRepository: CaseRepository,
    private val volunteerRepository: VolunteerRepository,
    private val missionRepository: MissionRepository,
) {
    suspend fun build(volunteerId: String, strings: org.rise.app.core.i18n.Strings): List<FeedItem> {
        val volunteer = volunteerRepository.getVolunteer(volunteerId) ?: return emptyList()
        val activeCount = missionRepository.activeCount(volunteerId)
        val completed = volunteerRepository.currentStats(volunteerId).missionsCompleted
        val input = VolunteerMatchInput(volunteer, activeCount, completed)

        val items = mutableListOf<FeedItem>()
        for (case in caseRepository.getOpenCasesSnapshot()) {
            val actions = caseRepository.getActionsForCase(case.id)
                .filter { it.status == ActionStatus.READY || it.status == ActionStatus.IN_PROGRESS }
            for (action in actions) {
                // Skip actions this volunteer already has a mission on.
                val already = missionRepository.hasMissionForAction(action.id, volunteerId)
                if (already) continue
                // Show ALL open jobs so the feed feels full; ones outside the volunteer's specialty come
                // back as locked (ineligible) instead of being hidden.
                val match = MatchingEngine.evaluate(input, action, case.approxLat, case.approxLng, strings)
                    ?: MatchCandidate(
                        volunteer = volunteer, score = -1,
                        distanceKm = Geo.distanceKmOrNull(case.approxLat, case.approxLng, volunteer.approxLat, volunteer.approxLng),
                        reasons = listOf(strings.matchOtherSpecialty),
                        eligible = false,
                        ineligibleReason = strings.ineligibleOtherSpecialty(strings.category(action.category)),
                    )
                items += FeedItem(case, action, match, case.approxLabel)
            }
        }
        return items.sortedWith(
            compareByDescending<FeedItem> { it.match.eligible }
                .thenByDescending { it.match.score },
        )
    }
}
