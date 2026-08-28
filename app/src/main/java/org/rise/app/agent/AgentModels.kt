package org.rise.app.agent

import kotlinx.serialization.Serializable
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority

/**
 * The typed contract between RISE and its recovery agent. Every field is deliberate:
 * the agent works over a MINIMIZED, PSEUDONYMOUS view of a case (never PII), and every
 * inference it returns carries provenance, confidence and a human-review flag.
 *
 * Confidence is a ranking signal, NOT certainty. requiresHumanReview gates anything sensitive.
 */

/** Pseudonymous, minimized case view — the ONLY thing the model ever sees. No name/phone/address. */
@Serializable
data class AgentCaseView(
    /** Public case code (e.g. "RISE-184"). Used in place of any identity. */
    val caseRef: String,
    /** Sanitized narrative: PII redacted, wrapped as untrusted DATA (see CaseContextBuilder). */
    val sanitizedNarrative: String,
    /** Coarse locality label only (e.g. "zona sur"), never exact coordinates or address. */
    val coarseLocality: String?,
    val peopleInHousehold: Int,
    val hasVulnerableMembers: Boolean,
    val hasPhoto: Boolean,
    val hasAudioTranscript: Boolean,
)

@Serializable
enum class AgentProvenance { OBSERVED, AI_INFERENCE }

@Serializable
data class NeedDraft(
    val category: NeedCategory,
    val title: String,
    val description: String,
    val priority: Priority,
    val provenance: AgentProvenance,
    /** 0f..1f preliminary confidence. Not certainty. */
    val confidence: Float,
    /** Regulated/high-stakes needs must be reviewed by a qualified human. */
    val requiresHumanReview: Boolean,
    val quantity: Double? = null,
    val unit: String? = null,
)

@Serializable
data class FollowUpQuestion(
    val id: String,
    val text: String,
    /** Optional hint of which need the question refines. */
    val relatesToCategory: NeedCategory? = null,
)

/**
 * The agent's read of the situation: a plain-language restatement the seeker can confirm or
 * correct, the structured needs, and only the questions genuinely required to proceed.
 * safetyNotes carry the observed-vs-professional-judgement caveats.
 */
@Serializable
data class CaseUnderstanding(
    val restated: String,
    val needs: List<NeedDraft>,
    val questions: List<FollowUpQuestion>,
    val safetyNotes: List<String> = emptyList(),
)

@Serializable
data class PlanGoalDraft(
    val tempId: String,
    val title: String,
    val icon: String,
)

@Serializable
data class PlanActionDraft(
    val tempId: String,
    val goalTempId: String,
    /** Category this action addresses; used to link back to a need and to matching. */
    val category: NeedCategory,
    val title: String,
    val description: String,
    val priority: Priority,
    val estimatedHours: Double,
    val requiresProfessional: Boolean,
    val requiresHumanReview: Boolean,
    /** tempIds of actions that must complete first. */
    val dependsOn: List<String> = emptyList(),
    val unlocksNote: String? = null,
)

@Serializable
data class RecoveryPlanDraft(
    val summary: String,
    val goals: List<PlanGoalDraft>,
    val actions: List<PlanActionDraft>,
)

/** A traceable recommendation record produced with the help of least-privilege tools. */
@Serializable
data class RecommendationDraft(
    val recommendationId: String,
    /** "VOLUNTEER_MATCH" | "RESOURCE_MATCH" | "NEXT_BEST_ACTION". */
    val type: String,
    val subjectRef: String?,
    val reason: String,
    val confidence: Float,
    val requiresHumanReview: Boolean,
    val evidence: List<String>,
    val generatedAt: Long,
)

/** Minimized DTOs the agent's tools return — no PII, coarse distance buckets only. */
@Serializable
data class CandidateDTO(
    val volunteerRef: String,
    val roleLabel: String,      // e.g. "Arquitecto/a verificado/a" — no personal name
    val verified: Boolean,
    val distanceBucket: String, // "≤2 km", "2–5 km", "5–15 km", ">15 km", "sin ubicación"
    val matchScore: Int,
    val eligible: Boolean,
    val note: String?,
)

@Serializable
data class ResourceDTO(
    val resourceRef: String,
    val title: String,
    val quantity: Double,
    val unit: String,
    val distanceBucket: String,
    val matchScore: Int,
)

@Serializable
data class ActionRefDTO(
    val actionRef: String,
    val title: String,
    val category: NeedCategory,
    val requiresProfessional: Boolean,
)

/** Which errors the orchestrator surfaces without leaking internals. */
sealed interface AgentError {
    data object Offline : AgentError
    data object NoApiKey : AgentError
    data class Failed(val message: String) : AgentError
}
