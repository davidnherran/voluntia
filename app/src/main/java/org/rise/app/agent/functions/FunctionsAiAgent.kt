package org.rise.app.agent.functions

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.rise.app.agent.AgentCaseView
import org.rise.app.agent.AiAgent
import org.rise.app.agent.CaseUnderstanding
import org.rise.app.agent.NeedDraft
import org.rise.app.agent.RecommendationDraft
import org.rise.app.agent.RecoveryPlanDraft
import org.rise.app.agent.tools.AgentToolPort
import org.rise.app.core.i18n.Strings

/**
 * The server-side recovery agent: calls the deployed Cloud Functions (Vertex AI Gemini) for
 * comprehension and planning. It requires the user to be signed in and online; on any failure the
 * [org.rise.app.agent.AgentProvider] transparently falls back to the offline agent.
 *
 * Recommendation still runs locally ([local]) because it consults the device's least-privilege
 * tools (real candidate/resource availability) — the server never sees other users' data.
 */
class FunctionsAiAgent(
    private val functions: FirebaseFunctions,
    private val local: AiAgent,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AiAgent {

    override val label: String = "Gemini (nube · VOLUNTIA)"
    override val isRemote: Boolean = true

    override suspend fun analyzeSituation(view: AgentCaseView, strings: Strings): CaseUnderstanding {
        val payload = hashMapOf<String, Any?>(
            "caseRef" to view.caseRef,
            "narrative" to view.sanitizedNarrative,
            "coarseLocality" to view.coarseLocality,
            "peopleInHousehold" to view.peopleInHousehold,
            "hasVulnerableMembers" to view.hasVulnerableMembers,
            "hasPhoto" to view.hasPhoto,
            "hasAudioTranscript" to view.hasAudioTranscript,
            "language" to strings.lang.tag,
        )
        val result = functions.getHttpsCallable("analyzeCase").call(payload).await().data
        val obj = toJson(result).jsonObject
        val understanding = obj["understanding"] ?: error("missing understanding")
        return json.decodeFromJsonElement(CaseUnderstanding.serializer(), understanding)
    }

    override suspend fun proposePlan(view: AgentCaseView, needs: List<NeedDraft>, strings: Strings): RecoveryPlanDraft {
        val payload = hashMapOf<String, Any?>(
            "caseRef" to view.caseRef,
            "peopleInHousehold" to view.peopleInHousehold,
            "language" to strings.lang.tag,
            "needs" to needs.map {
                hashMapOf("category" to it.category.name, "title" to it.title, "priority" to it.priority.name)
            },
        )
        val result = functions.getHttpsCallable("buildRecoveryPlan").call(payload).await().data
        val obj = toJson(result).jsonObject
        val plan = obj["plan"] ?: error("missing plan")
        return json.decodeFromJsonElement(RecoveryPlanDraft.serializer(), plan)
    }

    override suspend fun recommendForAction(
        view: AgentCaseView,
        actionRef: String,
        tools: AgentToolPort,
        strings: Strings,
    ): RecommendationDraft = local.recommendForAction(view, actionRef, tools, strings)

    /** Converts the callable's decoded Map/List/primitive tree into a kotlinx JsonElement. */
    private fun toJson(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is Map<*, *> -> JsonObject(value.entries.associate { (k, v) -> k.toString() to toJson(v) })
        is List<*> -> JsonArray(value.map { toJson(it) })
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is String -> JsonPrimitive(value)
        else -> JsonPrimitive(value.toString())
    }
}
