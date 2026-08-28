package org.rise.app.agent.tools

import org.rise.app.agent.ActionRefDTO
import org.rise.app.agent.CandidateDTO
import org.rise.app.agent.ResourceDTO

/**
 * The agent's ONLY window onto real data. Deliberately narrow (least privilege):
 *  - Every instance is scoped to a single case at construction; the agent cannot read other cases.
 *  - Methods are read-only. The agent never mutates state — sensitive changes require a human.
 *  - Returns are minimized DTOs (no PII, coarse distance buckets).
 *
 * This is what lets us honestly say "the model interprets and recommends; the system controls
 * reality": availability of volunteers and resources comes from here, never from the model.
 */
interface AgentToolPort {
    /** The case this port is locked to. */
    val caseRef: String

    /** Ready recovery actions for this case (so the agent can reason about what to recommend next). */
    suspend fun getReadyActions(): List<ActionRefDTO>

    /** Ranked, eligibility-checked volunteer candidates for one action of THIS case. */
    suspend fun findCandidateVolunteers(actionRef: String, limit: Int = 5): List<CandidateDTO>

    /** Compatible material resources for one need/action category of THIS case. */
    suspend fun findCompatibleResources(actionRef: String, limit: Int = 5): List<ResourceDTO>

    companion object {
        fun distanceBucket(km: Double?, noLocation: String = "—"): String = when {
            km == null -> noLocation
            km <= 2 -> "≤2 km"
            km <= 5 -> "2–5 km"
            km <= 15 -> "5–15 km"
            else -> ">15 km"
        }
    }
}

/** The catalogue of tools we expose to a function-calling model, as JSON-schema-ish descriptors. */
object AgentToolCatalog {
    const val GET_READY_ACTIONS = "get_ready_actions"
    const val FIND_CANDIDATE_VOLUNTEERS = "find_candidate_volunteers"
    const val FIND_COMPATIBLE_RESOURCES = "find_compatible_resources"
}
