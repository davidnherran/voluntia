package org.rise.app.sync

import kotlinx.coroutines.flow.Flow
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.DeliveryReceiptEntity
import org.rise.app.data.local.SyncDao
import org.rise.app.domain.model.MeshPriority

/** What happened when an inbound envelope was offered to the queue. */
enum class IngestResult { ACCEPTED, DUPLICATE, EXPIRED }

/**
 * The offline-first outbox and the store-and-forward inbox in one place. Enforces the three
 * correctness rules of an opportunistic mesh:
 *   - Deduplication: a message seen before (own or via a receipt) is never processed twice.
 *   - TTL: an expired envelope is dropped, never forwarded.
 *   - Hop limit: hopCount is bounded by maxHops so a packet cannot circulate forever.
 */
class SyncQueue(
    private val dao: SyncDao,
    private val deviceId: String,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val json: kotlinx.serialization.json.Json,
) {
    fun observePendingCount(): Flow<Int> = dao.observePendingCount()
    fun observeAll() = dao.observeAll()

    /** Enqueue a locally-originated signal for eventual sync/forwarding. */
    suspend fun enqueueLocal(
        type: String,
        entityId: String,
        priority: MeshPriority,
        payloadJson: String,
        ttlMillis: Long = DEFAULT_TTL_MILLIS,
        maxHops: Int = DEFAULT_MAX_HOPS,
    ): SyncEnvelope {
        val now = clock.nowMillis()
        val envelope = SyncEnvelope(
            messageId = ids.prefixed("msg"),
            originDeviceId = deviceId,
            type = type,
            entityId = entityId,
            priority = priority,
            createdAt = now,
            expiresAt = now + ttlMillis,
            hopCount = 0,
            maxHops = maxHops,
            payloadJson = payloadJson,
        )
        dao.upsert(envelope.toEntity())
        // Record our own receipt so a rebroadcast of our message back to us is deduplicated.
        dao.recordReceipt(DeliveryReceiptEntity(envelope.messageId, deviceId, now))
        return envelope
    }

    /**
     * Ingest an envelope arriving from a peer. Returns whether it was accepted, and if so the caller
     * (SyncEngine) applies its payload and decides whether to re-broadcast [SyncEnvelope.forwarded].
     */
    suspend fun ingest(envelope: SyncEnvelope): IngestResult {
        val now = clock.nowMillis()
        if (envelope.isExpired(now)) return IngestResult.EXPIRED
        if (isDuplicate(envelope.messageId)) return IngestResult.DUPLICATE

        dao.recordReceipt(DeliveryReceiptEntity(envelope.messageId, deviceId, now))
        // Persist for onward forwarding only if it still has hop budget; otherwise we keep the
        // receipt (for dedup) but do not store-and-forward a dead packet.
        if (envelope.canForward(now)) {
            dao.upsert(envelope.toEntity())
        }
        return IngestResult.ACCEPTED
    }

    private suspend fun isDuplicate(messageId: String): Boolean =
        dao.hasReceipt(messageId, deviceId) > 0 || dao.exists(messageId) > 0

    suspend fun pending(): List<SyncEnvelope> {
        purgeExpired()
        return dao.pending().map { SyncEnvelope.fromEntity(it) }
    }

    suspend fun markDelivered(messageId: String) = dao.markDelivered(messageId)

    suspend fun purgeExpired(): Int = dao.purgeExpired(clock.nowMillis())

    val jsonCodec get() = json

    companion object {
        const val DEFAULT_TTL_MILLIS: Long = 24 * 60 * 60 * 1000 // 24h — disaster windows are long
        const val DEFAULT_MAX_HOPS: Int = 6
    }
}
