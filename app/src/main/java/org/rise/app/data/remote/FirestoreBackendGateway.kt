package org.rise.app.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.rise.app.data.auth.AuthRepository
import org.rise.app.sync.BackendGateway
import org.rise.app.sync.SyncEnvelope
import org.rise.app.sync.SyncTypes

/**
 * Cloud backend for the offline-first sync engine, backed by Firestore. Uploads only NON-IDENTIFYING
 * case signals (public code, category, priority, coarse locality) to `signals/{messageId}` — never
 * PII, never media. Requires a signed-in user; if not authenticated it accepts nothing (envelopes
 * stay queued until the user signs in / comes online), exactly like a real store-and-forward outbox.
 */
class FirestoreBackendGateway(
    private val firestore: FirebaseFirestore,
    private val auth: AuthRepository,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : BackendGateway {

    override suspend fun upload(envelopes: List<SyncEnvelope>): Set<String> {
        val uid = auth.currentUser()?.uid ?: return emptySet()
        val accepted = mutableSetOf<String>()
        for (env in envelopes) {
            val ok = runCatching {
                val doc = mutableMapOf<String, Any?>(
                    "messageId" to env.messageId,
                    "originUid" to uid,
                    "type" to env.type,
                    "entityId" to env.entityId,
                    "priority" to env.priority.name,
                    "createdAt" to env.createdAt,
                    "expiresAt" to env.expiresAt,
                    "hopCount" to env.hopCount,
                )
                // For case signals, flatten the minimized payload fields (all non-PII) for querying.
                if (env.type == SyncTypes.CASE_SIGNAL) {
                    runCatching {
                        val p = json.parseToJsonElement(env.payloadJson).jsonObject
                        doc["caseRef"] = p["caseRef"]?.jsonPrimitive?.content
                        doc["topCategory"] = p["topCategory"]?.jsonPrimitive?.content
                        doc["signalPriority"] = p["priority"]?.jsonPrimitive?.content
                        doc["status"] = p["status"]?.jsonPrimitive?.content
                        doc["approxLocality"] = p["approxLocality"]?.jsonPrimitive?.content
                        doc["openNeeds"] = p["openNeeds"]?.jsonPrimitive?.content?.toIntOrNull()
                    }
                }
                firestore.collection("signals").document(env.messageId).set(doc).await()
            }.isSuccess
            if (ok) accepted += env.messageId
        }
        return accepted
    }
}
