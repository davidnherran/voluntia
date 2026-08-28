package org.rise.app.sync

import kotlinx.serialization.json.Json
import org.rise.app.data.repository.CaseRepository
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.MeshPriority
import org.rise.app.domain.model.Priority

/**
 * Turns a case into a tiny, non-identifying beacon and enqueues it for opportunistic propagation.
 * This is the only thing about a case that ever leaves the device over the mesh: a public code, a
 * category, a priority and a coarse locality — enough for an org/volunteer with connectivity to
 * discover unmet needs, with zero PII.
 */
class SignalPublisher(
    private val queue: SyncQueue,
    private val caseRepository: CaseRepository,
    private val json: Json,
) {
    suspend fun publishCaseSignal(caseId: String) {
        val case = caseRepository.getCase(caseId) ?: return
        val needs = caseRepository.getNeeds(caseId)
        val actions = caseRepository.getActionsForCase(caseId)
        val open = actions.count { it.status != ActionStatus.DONE }.let { if (it > 0) it else needs.size }
        val top = needs.maxByOrNull { it.priority.weight }
        val payload = CaseSignalPayload(
            caseRef = case.publicCode,
            topCategory = (top?.category?.name ?: "OTHER"),
            priority = (top?.priority ?: Priority.MEDIUM).name,
            status = case.status.name,
            approxLocality = case.approxLabel,
            openNeeds = open,
        )
        val meshPriority = when (top?.priority) {
            Priority.CRITICAL -> MeshPriority.CRITICAL
            Priority.HIGH -> MeshPriority.HIGH
            else -> MeshPriority.NORMAL
        }
        queue.enqueueLocal(
            type = SyncTypes.CASE_SIGNAL,
            entityId = case.publicCode,
            priority = meshPriority,
            payloadJson = json.encodeToString(CaseSignalPayload.serializer(), payload),
        )
    }
}
