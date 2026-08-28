package org.rise.app.agent.gemini

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.rise.app.agent.AgentCaseView
import org.rise.app.agent.AgentPrompts
import org.rise.app.agent.AiAgent
import org.rise.app.agent.CandidateDTO
import org.rise.app.agent.CaseUnderstanding
import org.rise.app.agent.NeedDraft
import org.rise.app.agent.RecommendationDraft
import org.rise.app.agent.RecoveryPlanDraft
import org.rise.app.agent.ResourceDTO
import org.rise.app.agent.tools.AgentToolCatalog
import org.rise.app.agent.tools.AgentToolPort
import org.rise.app.core.AppLanguage
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.i18n.Strings
import org.rise.app.core.i18n.recNoEligible
import org.rise.app.core.i18n.recRecommend
import org.rise.app.core.prefixed

/**
 * Google Gemini implementation of the recovery agent.
 *  - analyzeSituation / proposePlan use STRUCTURED OUTPUT (responseSchema) → typed drafts.
 *  - recommendForAction uses FUNCTION CALLING: the model is forced to consult the least-privilege
 *    [AgentToolPort] for real candidates/resources; it cannot invent availability. We ground the
 *    final recommendation in the tool results WE executed, using the model only for the rationale.
 *
 * Structured output and function calling are separate requests by design — Gemini does not combine
 * responseSchema with tools — which is exactly why the pipeline is staged.
 */
class GeminiAiAgent(
    private val http: GeminiHttp,
    private val modelLabel: String,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val json: Json = GeminiHttp.json,
) : AiAgent {

    override val label: String = modelLabel
    override val isRemote: Boolean = true

    private fun languageDirective(strings: Strings): String =
        if (strings.lang == AppLanguage.ENGLISH)
            "Respond in English. All titles, descriptions and questions must be in English."
        else
            "Responde en español. Todos los títulos, descripciones y preguntas deben estar en español."

    override suspend fun analyzeSituation(view: AgentCaseView, strings: Strings): CaseUnderstanding {
        val prompt = buildString {
            appendLine(languageDirective(strings))
            appendLine("Analiza el siguiente caso (${view.caseRef}). Localidad aproximada: ${view.coarseLocality ?: "desconocida"}.")
            appendLine("Personas en el hogar: ${view.peopleInHousehold}. Miembros vulnerables: ${view.hasVulnerableMembers}.")
            appendLine("Adjuntos: ${if (view.hasPhoto) "foto " else ""}${if (view.hasAudioTranscript) "audio-transcrito" else ""}".trim())
            appendLine("Identifica necesidades, restablece el entendimiento y haz solo las preguntas imprescindibles.")
            appendLine(view.sanitizedNarrative)
        }
        val resp = http.generateContent(structuredRequest(AgentPrompts.SYSTEM, prompt, GeminiSchemas.understandingSchema))
        val text = extractText(resp) ?: throw GeminiException("Respuesta vacía del modelo")
        return json.decodeFromString(CaseUnderstanding.serializer(), text)
    }

    override suspend fun proposePlan(view: AgentCaseView, needs: List<NeedDraft>, strings: Strings): RecoveryPlanDraft {
        val needsText = needs.joinToString("\n") { "- ${it.category.name}: ${it.title} (prioridad ${it.priority.name})" }
        val prompt = buildString {
            appendLine(languageDirective(strings))
            appendLine("Caso ${view.caseRef}. Personas en el hogar: ${view.peopleInHousehold}.")
            appendLine("Necesidades confirmadas por la persona:")
            appendLine(needsText)
            appendLine()
            appendLine(AgentPrompts.PLANNER)
        }
        val resp = http.generateContent(structuredRequest(AgentPrompts.SYSTEM, prompt, GeminiSchemas.planSchema))
        val text = extractText(resp) ?: throw GeminiException("Respuesta vacía del modelo")
        return json.decodeFromString(RecoveryPlanDraft.serializer(), text)
    }

    override suspend fun recommendForAction(
        view: AgentCaseView,
        actionRef: String,
        tools: AgentToolPort,
        strings: Strings,
    ): RecommendationDraft {
        val system = AgentPrompts.SYSTEM + "\n\n" + AgentPrompts.RECOMMENDER
        val contents = mutableListOf<JsonObject>(
            userTurn("Caso ${view.caseRef}. Recomienda cómo avanzar la acción con id \"$actionRef\". " +
                "Consulta las herramientas para ver candidatos y recursos reales antes de responder."),
        )

        val executedCandidates = mutableListOf<CandidateDTO>()
        val executedResources = mutableListOf<ResourceDTO>()
        var finalText: String? = null

        repeat(MAX_TOOL_TURNS) {
            val resp = http.generateContent(toolRequest(system, contents))
            val parts = extractParts(resp)
            val calls = parts.mapNotNull { it["functionCall"]?.jsonObject }

            if (calls.isEmpty()) {
                finalText = parts.mapNotNull { it["text"]?.jsonPrimitive?.content }.joinToString(" ").ifBlank { null }
                return@repeat
            }
            // Echo the model's function-call turn back, then answer each call with real tool data.
            contents += modelTurn(parts)
            val responseParts = buildJsonArray {
                calls.forEach { call ->
                    val name = call["name"]?.jsonPrimitive?.content ?: return@forEach
                    val ref = call["args"]?.jsonObject?.get("actionRef")?.jsonPrimitive?.content ?: actionRef
                    val resultJson = when (name) {
                        AgentToolCatalog.FIND_CANDIDATE_VOLUNTEERS -> {
                            val list = tools.findCandidateVolunteers(ref)
                            executedCandidates += list
                            json.encodeToJsonElement(ListSerializer(CandidateDTO.serializer()), list)
                        }
                        AgentToolCatalog.FIND_COMPATIBLE_RESOURCES -> {
                            val list = tools.findCompatibleResources(ref)
                            executedResources += list
                            json.encodeToJsonElement(ListSerializer(ResourceDTO.serializer()), list)
                        }
                        else -> json.parseToJsonElement("[]")
                    }
                    addJsonObject {
                        putJsonObject("functionResponse") {
                            put("name", name)
                            putJsonObject("response") { put("result", resultJson) }
                        }
                    }
                }
            }
            contents += buildJsonObject {
                put("role", "user")
                put("parts", responseParts)
            }
        }

        // Ground the recommendation in the data WE executed; the model supplies the human rationale.
        val topEligible = executedCandidates.firstOrNull { it.eligible }
        val evidence = buildList {
            executedCandidates.take(3).forEach { add("Candidato ${it.roleLabel} · ${it.distanceBucket} · score ${it.matchScore}") }
            executedResources.take(2).forEach { add("Recurso ${it.title} (${it.quantity} ${it.unit})") }
        }
        val reason = finalText
            ?: topEligible?.let { strings.recRecommend(it.roleLabel, it.distanceBucket, false, null) }
            ?: strings.recNoEligible()
        return RecommendationDraft(
            recommendationId = ids.prefixed("rec"),
            type = "VOLUNTEER_MATCH",
            subjectRef = topEligible?.volunteerRef,
            reason = reason,
            confidence = if (topEligible != null) 0.75f else 0.4f,
            requiresHumanReview = topEligible == null || !topEligible.verified,
            evidence = evidence,
            generatedAt = clock.nowMillis(),
        )
    }

    // --- request builders ---

    private fun structuredRequest(system: String, user: String, schema: JsonObject): JsonObject = buildJsonObject {
        putSystem(system)
        putJsonArray("contents") { add(userTurn(user)) }
        putJsonObject("generationConfig") {
            put("responseMimeType", "application/json")
            put("responseSchema", schema)
            put("temperature", 0.4)
        }
    }

    private fun toolRequest(system: String, contents: List<JsonObject>): JsonObject = buildJsonObject {
        putSystem(system)
        putJsonArray("contents") { contents.forEach { add(it) } }
        putJsonArray("tools") {
            addJsonObject { put("functionDeclarations", GeminiSchemas.toolDeclarations) }
        }
        putJsonObject("generationConfig") { put("temperature", 0.3) }
    }

    private fun JsonObjectBuilderScope.putSystem(system: String) {
        putJsonObject("systemInstruction") {
            putJsonArray("parts") { addJsonObject { put("text", system) } }
        }
    }

    private fun userTurn(text: String): JsonObject = buildJsonObject {
        put("role", "user")
        putJsonArray("parts") { addJsonObject { put("text", text) } }
    }

    private fun modelTurn(parts: List<JsonObject>): JsonObject = buildJsonObject {
        put("role", "model")
        putJsonArray("parts") { parts.forEach { add(it) } }
    }

    // --- response parsing ---

    private fun extractParts(resp: JsonObject): List<JsonObject> {
        val partsElement = (resp["candidates"] as? JsonArray)?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject?.get("parts")
        return (partsElement as? JsonArray)?.map { it.jsonObject } ?: emptyList()
    }

    private fun extractText(resp: JsonObject): String? =
        extractParts(resp).mapNotNull { it["text"]?.jsonPrimitive?.content }
            .joinToString("").ifBlank { null }

    companion object {
        private const val MAX_TOOL_TURNS = 4
    }
}

// Alias so the extension receiver reads clearly; kotlinx uses JsonObjectBuilder internally.
private typealias JsonObjectBuilderScope = kotlinx.serialization.json.JsonObjectBuilder
