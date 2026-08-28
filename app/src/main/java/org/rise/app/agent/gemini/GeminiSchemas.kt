package org.rise.app.agent.gemini

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.rise.app.agent.tools.AgentToolCatalog
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority

/**
 * Gemini request shapes: response schemas for the structured stages and function declarations
 * for the tool-using recommendation stage. Kept separate from transport so the contract is
 * readable in one place and mirrors [org.rise.app.agent] models exactly (field names must match).
 */
internal object GeminiSchemas {

    private fun strType() = buildJsonObject { put("type", "STRING") }
    private fun numType() = buildJsonObject { put("type", "NUMBER") }
    private fun boolType() = buildJsonObject { put("type", "BOOLEAN") }
    private fun enumType(values: List<String>) = buildJsonObject {
        put("type", "STRING")
        putJsonArray("enum") { values.forEach { add(it) } }
    }

    private fun arrayOf(items: JsonObject) = buildJsonObject {
        put("type", "ARRAY"); put("items", items)
    }

    private val categoryEnum = enumType(NeedCategory.entries.map { it.name })
    private val priorityEnum = enumType(Priority.entries.map { it.name })
    private val provenanceEnum = enumType(listOf("OBSERVED", "AI_INFERENCE"))

    private val needDraftSchema = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            put("category", categoryEnum)
            put("title", strType())
            put("description", strType())
            put("priority", priorityEnum)
            put("provenance", provenanceEnum)
            put("confidence", numType())
            put("requiresHumanReview", boolType())
            put("quantity", numType())
            put("unit", strType())
        }
        putJsonArray("required") {
            add("category"); add("title"); add("description"); add("priority")
            add("provenance"); add("confidence"); add("requiresHumanReview")
        }
    }

    val understandingSchema: JsonObject = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            put("restated", strType())
            put("needs", arrayOf(needDraftSchema))
            put("questions", arrayOf(buildJsonObject {
                put("type", "OBJECT")
                putJsonObject("properties") {
                    put("id", strType()); put("text", strType()); put("relatesToCategory", categoryEnum)
                }
                putJsonArray("required") { add("id"); add("text") }
            }))
            put("safetyNotes", arrayOf(strType()))
        }
        putJsonArray("required") { add("restated"); add("needs"); add("questions") }
    }

    private val planActionSchema = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            put("tempId", strType())
            put("goalTempId", strType())
            put("category", categoryEnum)
            put("title", strType())
            put("description", strType())
            put("priority", priorityEnum)
            put("estimatedHours", numType())
            put("requiresProfessional", boolType())
            put("requiresHumanReview", boolType())
            put("dependsOn", arrayOf(strType()))
            put("unlocksNote", strType())
        }
        putJsonArray("required") {
            add("tempId"); add("goalTempId"); add("category"); add("title"); add("description")
            add("priority"); add("estimatedHours"); add("requiresProfessional"); add("requiresHumanReview")
        }
    }

    val planSchema: JsonObject = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            put("summary", strType())
            put("goals", arrayOf(buildJsonObject {
                put("type", "OBJECT")
                putJsonObject("properties") {
                    put("tempId", strType()); put("title", strType()); put("icon", strType())
                }
                putJsonArray("required") { add("tempId"); add("title"); add("icon") }
            }))
            put("actions", arrayOf(planActionSchema))
        }
        putJsonArray("required") { add("summary"); add("goals"); add("actions") }
    }

    /** Function declarations exposed to the model for the recommendation stage. */
    val toolDeclarations: JsonArray = buildJsonArray {
        addJsonObject {
            put("name", AgentToolCatalog.FIND_CANDIDATE_VOLUNTEERS)
            put("description", "Devuelve voluntarios candidatos reales y verificados para una acción del caso actual. Úsala; no inventes voluntarios.")
            putJsonObject("parameters") {
                put("type", "OBJECT")
                putJsonObject("properties") {
                    put("actionRef", buildJsonObject { put("type", "STRING"); put("description", "El id de la acción del caso actual") })
                }
                putJsonArray("required") { add("actionRef") }
            }
        }
        addJsonObject {
            put("name", AgentToolCatalog.FIND_COMPATIBLE_RESOURCES)
            put("description", "Devuelve materiales/recursos reales compatibles con la categoría de una acción del caso actual.")
            putJsonObject("parameters") {
                put("type", "OBJECT")
                putJsonObject("properties") {
                    put("actionRef", buildJsonObject { put("type", "STRING") })
                }
                putJsonArray("required") { add("actionRef") }
            }
        }
    }

    val recommendationSchema: JsonObject = buildJsonObject {
        put("type", "OBJECT")
        putJsonObject("properties") {
            put("subjectRef", strType())
            put("reason", strType())
            put("confidence", numType())
            put("requiresHumanReview", boolType())
            put("evidence", arrayOf(strType()))
        }
        putJsonArray("required") { add("reason"); add("confidence"); add("requiresHumanReview") }
    }
}
