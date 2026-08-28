package org.rise.app.sync.mesh

import org.rise.app.sync.SyncEnvelope
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * A deterministic, in-process simulation of a nearby peer, so the store-and-forward story is
 * demonstrable without a second phone. It models exactly one neighbour, "Dispositivo B":
 *  - If B has internet ([peerHasInternet]), any envelope we forward is "carried to internet" and
 *    reported as delivered — the A→B→backend hand-off.
 *  - If B has no internet, envelopes are still forwarded (B stores them) but not yet delivered.
 *  - [injectFromPeer] simulates B handing us a message that originated elsewhere, exercising the
 *    receive → dedup → hop path.
 *
 * This is the seam the real [NearbyMeshTransport] slots into; the SyncEngine can't tell them apart.
 */
class LoopbackMeshTransport(
    @Volatile var peerPresent: Boolean = true,
    @Volatile var peerHasInternet: Boolean = false,
) : MeshTransport {

    override val name: String = "Simulación (Dispositivo B)"

    /** What B is holding to hand to us on the next exchange. */
    private val inbox = ConcurrentLinkedQueue<SyncEnvelope>()

    /** What B has stored from us (visualised in the demo as "en tránsito"). */
    val carried = ConcurrentLinkedQueue<SyncEnvelope>()

    fun injectFromPeer(envelope: SyncEnvelope) = inbox.add(envelope)

    override fun radioState(): RadioState = if (peerPresent) RadioState.READY else RadioState.UNSUPPORTED

    override suspend fun exchange(outgoing: List<SyncEnvelope>): MeshExchangeResult {
        if (!peerPresent) {
            return MeshExchangeResult(emptyList(), emptyList(), drainInbox())
        }
        val forwardedTo = if (outgoing.isNotEmpty()) listOf("peer-B") else emptyList()
        val delivered = if (peerHasInternet) {
            outgoing.forEach { carried.add(it.forwarded()) }
            outgoing.map { it.messageId }
        } else {
            outgoing.forEach { carried.add(it.forwarded()) }
            emptyList()
        }
        return MeshExchangeResult(forwardedTo, delivered, drainInbox())
    }

    private fun drainInbox(): List<SyncEnvelope> {
        val out = ArrayList<SyncEnvelope>()
        while (true) { out.add(inbox.poll() ?: break) }
        return out
    }
}
