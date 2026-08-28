package org.rise.app.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.rise.app.core.Connectivity
import org.rise.app.data.repository.AuditLogger
import org.rise.app.sync.mesh.MeshTransport
import org.rise.app.sync.mesh.RadioState

/** Where an outbound backend upload actually goes. Mock now; real HTTP later — same seam. */
interface BackendGateway {
    /** Uploads envelopes; returns the messageIds the backend accepted. */
    suspend fun upload(envelopes: List<SyncEnvelope>): Set<String>
}

/**
 * Mock backend: when online, "accepts" everything (stands in for the real backend the web team
 * builds). Swapping in an HTTP implementation is the only change needed for real sync.
 */
class MockBackendGateway(private val connectivity: Connectivity) : BackendGateway {
    override suspend fun upload(envelopes: List<SyncEnvelope>): Set<String> =
        if (connectivity.isOnline()) envelopes.map { it.messageId }.toSet() else emptySet()
}

data class SyncReport(
    val pending: Int,
    val uploaded: Int,
    val forwarded: Int,
    val received: Int,
    val accepted: Int,
    val duplicates: Int,
    val expiredPurged: Int,
    val online: Boolean,
    val meshRadio: RadioState,
) {
    companion object {
        val IDLE = SyncReport(0, 0, 0, 0, 0, 0, 0, false, RadioState.UNSUPPORTED)
    }
}

/**
 * The offline-first sync brain. One [runOnce] pass:
 *   online  → hand pending envelopes to the backend, mark accepted ones delivered.
 *   offline → exchange with nearby peers (store-and-forward); ingest inbound with full
 *             dedup/TTL/hop enforcement; mark delivered anything a peer carried to the internet.
 *
 * Serialized with a mutex so overlapping WorkManager + manual triggers can't double-process.
 */
class SyncEngine(
    private val queue: SyncQueue,
    private val connectivity: Connectivity,
    private val mesh: MeshTransport,
    private val backend: BackendGateway,
    private val audit: AuditLogger,
) {
    private val mutex = Mutex()
    private val _lastReport = MutableStateFlow(SyncReport.IDLE)
    val lastReport: StateFlow<SyncReport> = _lastReport.asStateFlow()

    fun observePendingCount() = queue.observePendingCount()

    suspend fun runOnce(): SyncReport = mutex.withLock {
        val purged = queue.purgeExpired()
        val pending = queue.pending()
        val online = connectivity.isOnline()

        var uploaded = 0
        var forwarded = 0
        var received = 0
        var accepted = 0
        var duplicates = 0

        if (online && pending.isNotEmpty()) {
            val ok = backend.upload(pending)
            ok.forEach { queue.markDelivered(it) }
            uploaded = ok.size
        } else if (!online) {
            val result = mesh.exchange(pending)
            forwarded = result.forwardedTo.size
            result.carriedToInternet.forEach { queue.markDelivered(it) }
            uploaded += result.carriedToInternet.size
            for (env in result.received) {
                received++
                when (queue.ingest(env)) {
                    IngestResult.ACCEPTED -> accepted++
                    IngestResult.DUPLICATE -> duplicates++
                    IngestResult.EXPIRED -> {}
                }
            }
        }

        val report = SyncReport(
            pending = pending.size,
            uploaded = uploaded,
            forwarded = forwarded,
            received = received,
            accepted = accepted,
            duplicates = duplicates,
            expiredPurged = purged,
            online = online,
            meshRadio = mesh.radioState(),
        )
        _lastReport.value = report
        if (uploaded > 0 || accepted > 0 || purged > 0) {
            audit.log("SYNC_RUN", "sync", "queue", actorRole = "system",
                newState = "up=$uploaded;fwd=$forwarded;recv=$received;dup=$duplicates;purged=$purged",
                source = if (online) "backend" else mesh.name)
        }
        report
    }
}
