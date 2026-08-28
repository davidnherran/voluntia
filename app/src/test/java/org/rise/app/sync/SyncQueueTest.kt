package org.rise.app.sync

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Test
import org.rise.app.data.local.DeliveryReceiptEntity
import org.rise.app.data.local.SyncDao
import org.rise.app.data.local.SyncQueueEntity
import org.rise.app.domain.model.MeshPriority
import org.rise.app.fixedClock
import org.rise.app.seqIds

/** In-memory SyncDao so the queue's dedup/TTL/hop logic is unit-tested without Room. */
private class FakeSyncDao : SyncDao {
    val entries = LinkedHashMap<String, SyncQueueEntity>()
    val receipts = HashSet<Pair<String, String>>()

    override suspend fun upsert(entry: SyncQueueEntity) { entries[entry.messageId] = entry }
    override suspend fun pending(): List<SyncQueueEntity> =
        entries.values.filter { !it.delivered }.sortedWith(compareBy({ it.priority.order }, { it.createdAt }))
    override fun observeAll(): Flow<List<SyncQueueEntity>> = flowOf(entries.values.toList())
    override suspend fun get(id: String): SyncQueueEntity? = entries[id]
    override suspend fun exists(id: String): Int = if (entries.containsKey(id)) 1 else 0
    override suspend fun markDelivered(id: String) { entries[id]?.let { entries[id] = it.copy(delivered = true) } }
    override suspend fun purgeExpired(now: Long): Int {
        val toRemove = entries.values.filter { it.expiresAt < now && !it.delivered }.map { it.messageId }
        toRemove.forEach { entries.remove(it) }
        return toRemove.size
    }
    override fun observePendingCount(): Flow<Int> = flowOf(entries.values.count { !it.delivered })
    override suspend fun recordReceipt(receipt: DeliveryReceiptEntity) { receipts.add(receipt.messageId to receipt.deviceId) }
    override suspend fun hasReceipt(messageId: String, deviceId: String): Int =
        if (receipts.contains(messageId to deviceId)) 1 else 0
}

class SyncQueueTest {

    private val now = 1_000_000L
    private val json = Json { ignoreUnknownKeys = true }

    private fun queue(dao: FakeSyncDao) = SyncQueue(dao, "deviceA", fixedClock(now), seqIds(), json)

    private fun envelope(
        id: String, origin: String = "peer", hop: Int = 0, maxHops: Int = 6, expiresIn: Long = 3_600_000,
    ) = SyncEnvelope(
        messageId = id, originDeviceId = origin, type = SyncTypes.CASE_SIGNAL, entityId = "RISE-1",
        priority = MeshPriority.HIGH, createdAt = now, expiresAt = now + expiresIn,
        hopCount = hop, maxHops = maxHops, payloadJson = "{}",
    )

    @Test
    fun `enqueue local stores the message and records our own receipt`() = runTest {
        val dao = FakeSyncDao()
        val env = queue(dao).enqueueLocal(SyncTypes.CASE_SIGNAL, "RISE-1", MeshPriority.HIGH, "{}")
        assertThat(dao.entries).containsKey(env.messageId)
        assertThat(dao.hasReceipt(env.messageId, "deviceA")).isEqualTo(1)
    }

    @Test
    fun `ingesting a fresh envelope is accepted and stored for forwarding`() = runTest {
        val dao = FakeSyncDao()
        val result = queue(dao).ingest(envelope("m1"))
        assertThat(result).isEqualTo(IngestResult.ACCEPTED)
        assertThat(dao.entries).containsKey("m1")
    }

    @Test
    fun `a duplicate envelope is dropped (deduplication)`() = runTest {
        val dao = FakeSyncDao()
        val q = queue(dao)
        assertThat(q.ingest(envelope("m1"))).isEqualTo(IngestResult.ACCEPTED)
        assertThat(q.ingest(envelope("m1"))).isEqualTo(IngestResult.DUPLICATE)
    }

    @Test
    fun `an expired envelope is dropped and never stored (TTL)`() = runTest {
        val dao = FakeSyncDao()
        val result = queue(dao).ingest(envelope("old", expiresIn = -1))
        assertThat(result).isEqualTo(IngestResult.EXPIRED)
        assertThat(dao.entries).doesNotContainKey("old")
    }

    @Test
    fun `an envelope at its hop limit is acknowledged but not forwarded`() = runTest {
        val dao = FakeSyncDao()
        val result = queue(dao).ingest(envelope("maxed", hop = 6, maxHops = 6))
        assertThat(result).isEqualTo(IngestResult.ACCEPTED) // receipt recorded for dedup
        assertThat(dao.entries).doesNotContainKey("maxed") // but not stored to re-broadcast
        assertThat(dao.hasReceipt("maxed", "deviceA")).isEqualTo(1)
    }

    @Test
    fun `purgeExpired removes stale undelivered entries`() = runTest {
        val dao = FakeSyncDao()
        dao.upsert(envelope("stale", expiresIn = -1).toEntity())
        val purged = queue(dao).purgeExpired()
        assertThat(purged).isEqualTo(1)
        assertThat(dao.entries).doesNotContainKey("stale")
    }

    @Test
    fun `envelope helpers compute expiry and hop budget`() {
        val env = envelope("m", hop = 2, maxHops = 3)
        assertThat(env.isExpired(now)).isFalse()
        assertThat(env.canForward(now)).isTrue()
        assertThat(env.forwarded().hopCount).isEqualTo(3)
        assertThat(env.forwarded().canForward(now)).isFalse() // hit the cap
    }
}
