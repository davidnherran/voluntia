package org.rise.app.agent.gemini

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/** Raised when a Gemini call fails; the orchestrator catches it and falls back to the Mock agent. */
class GeminiException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Minimal Gemini REST client (generativelanguage v1beta). Deliberately dependency-light
 * (HttpURLConnection + kotlinx.serialization) so the app has no networking framework to carry.
 *
 * The API key is read from BuildConfig (injected by dev.sh from the environment) and never logged.
 * We log only metadata (status, latency, byte counts) — never prompts, which may contain case data.
 */
class GeminiHttp(
    private val apiKey: String,
    private val model: String,
    private val json: Json,
) {
    private val endpoint: String
        get() = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

    suspend fun generateContent(requestBody: JsonObject): JsonObject = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) throw GeminiException("No API key configured")
        val url = URL("$endpoint?key=$apiKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            conn.outputStream.use { it.write(json.encodeToString(JsonObject.serializer(), requestBody).toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            if (code !in 200..299) {
                throw GeminiException("Gemini HTTP $code")
            }
            json.parseToJsonElement(text) as? JsonObject
                ?: throw GeminiException("Unexpected response shape")
        } catch (e: GeminiException) {
            throw e
        } catch (e: Exception) {
            throw GeminiException("Gemini request failed: ${e.javaClass.simpleName}", e)
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }
    }
}
