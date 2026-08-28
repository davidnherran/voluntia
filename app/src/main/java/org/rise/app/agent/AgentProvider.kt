package org.rise.app.agent

/** Outcome of a resilient agent call: the value plus which agent actually served it. */
data class AgentRun<T>(
    val value: T,
    val agentLabel: String,
    val usedFallback: Boolean,
    val note: String? = null,
)

/**
 * Selects the agent and provides resilient fallback. If the primary (Gemini) fails — offline, no
 * key, rate-limited, malformed response — we transparently fall back to the offline Mock agent so a
 * disaster-time user is never blocked. The UI can surface which agent answered.
 */
class AgentProvider(
    val primary: AiAgent,
    private val mock: AiAgent,
) {
    val primaryLabel: String get() = primary.label
    val primaryIsRemote: Boolean get() = primary.isRemote

    suspend fun <T> run(block: suspend (AiAgent) -> T): AgentRun<T> {
        if (!primary.isRemote) {
            // Primary already the mock — no remote attempt to make.
            return AgentRun(block(mock), mock.label, usedFallback = false)
        }
        return try {
            AgentRun(block(primary), primary.label, usedFallback = false)
        } catch (e: Exception) {
            AgentRun(block(mock), mock.label, usedFallback = true, note = e.message)
        }
    }
}
