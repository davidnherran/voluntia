package org.rise.app.agent.tools

import org.rise.app.agent.ActionRefDTO
import org.rise.app.agent.CandidateDTO
import org.rise.app.agent.ResourceDTO
import org.rise.app.data.repository.CaseRepository
import org.rise.app.data.repository.ResourceRepository
import org.rise.app.data.repository.VolunteerRepository
import org.rise.app.domain.matching.MatchingEngine
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerKind

/**
 * The real, case-scoped implementation of the agent's tools. Constructed per-case, it refuses to
 * serve actions that don't belong to [scopedCaseId] — so the model literally cannot reach another
 * case's data. Every return is a minimized DTO (role label instead of a name, distance bucket
 * instead of coordinates). Read-only: the agent can look, never mutate.
 */
class RepositoryAgentTools(
    private val scopedCaseId: String,
    override val caseRef: String,
    private val caseRepository: CaseRepository,
    private val volunteerRepository: VolunteerRepository,
    private val resourceRepository: ResourceRepository,
    private val strings: org.rise.app.core.i18n.Strings,
) : AgentToolPort {

    override suspend fun getReadyActions(): List<ActionRefDTO> =
        caseRepository.getActionsForCase(scopedCaseId)
            .filter { it.status == ActionStatus.READY || it.status == ActionStatus.IN_PROGRESS }
            .map { ActionRefDTO(it.id, it.title, it.category, it.requiresProfessional) }

    override suspend fun findCandidateVolunteers(actionRef: String, limit: Int): List<CandidateDTO> {
        val action = requireScopedAction(actionRef) ?: return emptyList()
        val case = caseRepository.getCase(scopedCaseId)
        val ranked = MatchingEngine.rankVolunteers(
            action = action,
            candidates = volunteerRepository.matchInputs(),
            seekerLat = case?.approxLat,
            seekerLng = case?.approxLng,
            strings = strings,
        )
        return ranked.take(limit).map { c ->
            val v = c.volunteer
            val professionName = strings.profession(v.professionKey)
            val role = when {
                v.kind == VolunteerKind.PROFESSIONAL && v.verification == VerificationStatus.VERIFIED ->
                    strings.roleVerified(professionName)
                v.kind == VolunteerKind.PROFESSIONAL -> strings.roleUnverified(professionName)
                else -> strings.roleCollaborator
            }
            CandidateDTO(
                volunteerRef = v.id,
                roleLabel = role,
                verified = v.verification == VerificationStatus.VERIFIED,
                distanceBucket = AgentToolPort.distanceBucket(c.distanceKm, strings.noLocation),
                matchScore = c.score,
                eligible = c.eligible,
                note = c.ineligibleReason,
            )
        }
    }

    override suspend fun findCompatibleResources(actionRef: String, limit: Int): List<ResourceDTO> {
        val action = requireScopedAction(actionRef) ?: return emptyList()
        val case = caseRepository.getCase(scopedCaseId)
        // Quantity comes from the linked need, if any.
        val requiredQty = action.needId?.let { needId ->
            caseRepository.getNeeds(scopedCaseId).firstOrNull { it.id == needId }?.quantity
        }
        return MatchingEngine.rankResources(
            category = action.category,
            requiredQuantity = requiredQty,
            resources = resourceRepository.available(),
            seekerLat = case?.approxLat,
            seekerLng = case?.approxLng,
            strings = strings,
        ).take(limit).map { m ->
            ResourceDTO(
                resourceRef = m.resource.id,
                title = m.resource.title,
                quantity = m.resource.quantity,
                unit = m.resource.unit,
                distanceBucket = AgentToolPort.distanceBucket(m.distanceKm, strings.noLocation),
                matchScore = m.score,
            )
        }
    }

    /** Scope guard: the action must belong to this case, or the tool returns nothing. */
    private suspend fun requireScopedAction(actionRef: String) =
        caseRepository.getAction(actionRef)?.takeIf { action ->
            caseRepository.getActionsForCase(scopedCaseId).any { it.id == action.id }
        }
}
