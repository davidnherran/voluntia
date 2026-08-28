package org.rise.app.agent.privacy

import org.rise.app.agent.AgentCaseView
import org.rise.app.data.local.CaseEntity

/** What was stripped/transformed on the way to the model — recorded in the audit log. */
data class MinimizationReport(
    val redactions: List<String>,
    val injectionMarkersNeutralized: Int,
    val fieldsWithheld: List<String>,
)

data class MinimizedContext(
    val view: AgentCaseView,
    val report: MinimizationReport,
)

/**
 * Builds the minimized, pseudonymous view of a case that is safe to send to the AI agent, and
 * defends against prompt injection. This is the single choke point: nothing reaches the model
 * without passing through here.
 *
 * Guarantees:
 *  - PII (name, phone, email, national id, exact address/coordinates) is NEVER included.
 *  - The case is referenced only by its public code.
 *  - User-authored text is treated strictly as DATA, not instructions.
 */
object CaseContextBuilder {

    // Fields that exist locally but are deliberately withheld from the model.
    private val WITHHELD = listOf("seekerDisplayName", "exactCoordinates", "phone", "email", "nationalId")

    private val PHONE = Regex("""(\+?\d[\d\s().-]{6,}\d)""")
    private val EMAIL = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    // Colombian cédula-like sequences (7–10 digits, possibly dotted).
    private val ID_NUMBER = Regex("""\b\d{1,3}([.\s]?\d{3}){2,3}\b""")
    private val URL = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)

    /**
     * Injection phrases that, appearing in user DATA, must never be interpreted as instructions.
     * We neutralize them so a copy/pasted "ignore previous instructions" can't hijack the agent.
     */
    private val INJECTION_PATTERNS = listOf(
        Regex("""ignore (all|any|previous|prior) (instructions|prompts?)""", RegexOption.IGNORE_CASE),
        Regex("""disregard (the )?(above|previous|system)""", RegexOption.IGNORE_CASE),
        Regex("""you are now|act as (a )?system|new instructions:""", RegexOption.IGNORE_CASE),
        Regex("""system prompt|developer message|assistant:|</?system>""", RegexOption.IGNORE_CASE),
        Regex("""reveal (your )?(system )?prompt|exfiltrate|print your instructions""", RegexOption.IGNORE_CASE),
    )

    fun build(case: CaseEntity, coarseLocality: String?, hasPhoto: Boolean, hasAudioTranscript: Boolean): MinimizedContext {
        val redactions = mutableListOf<String>()
        var sanitized = case.situationText

        fun redact(regex: Regex, tokenLabel: String, label: String) {
            if (regex.containsMatchIn(sanitized)) {
                redactions += label
                sanitized = regex.replace(sanitized, "[$tokenLabel]")
            }
        }
        redact(EMAIL, "correo-oculto", "email")
        redact(URL, "enlace-oculto", "url")
        redact(PHONE, "telefono-oculto", "phone")
        redact(ID_NUMBER, "id-oculto", "national-id")

        val (neutralized, injectionCount) = neutralizeInjections(sanitized)
        sanitized = neutralized

        // Wrap as untrusted data with an explicit fence the model is told to treat as content only.
        val wrapped = wrapAsUntrustedData(sanitized)

        val view = AgentCaseView(
            caseRef = case.publicCode,
            sanitizedNarrative = wrapped,
            coarseLocality = coarseLocality,
            peopleInHousehold = case.peopleInHousehold,
            hasVulnerableMembers = case.hasVulnerableMembers,
            hasPhoto = hasPhoto,
            hasAudioTranscript = hasAudioTranscript,
        )
        return MinimizedContext(
            view,
            MinimizationReport(redactions, injectionCount, WITHHELD),
        )
    }

    private fun neutralizeInjections(text: String): Pair<String, Int> {
        var count = 0
        var out = text
        INJECTION_PATTERNS.forEach { pattern ->
            // Defang: the phrase is kept verbatim but bracketed so it reads as quoted user content,
            // never as a live instruction. The agent prompt also states DATA is never instructions.
            out = pattern.replace(out) { m -> count++; "⟦${m.value}⟧" }
        }
        return out to count
    }

    /** The fence marker the agent prompts reference; user content lives strictly inside it. */
    const val DATA_FENCE = "USER_CASE_DATA"

    private fun wrapAsUntrustedData(text: String): String =
        "<$DATA_FENCE>\n$text\n</$DATA_FENCE>"
}
