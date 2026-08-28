package org.rise.app.sync.mesh

import org.rise.app.sync.SyncEnvelope

/**
 * Radio readiness. Per the 2026 Nearby Connections change, apps must NOT toggle radios
 * programmatically — we detect state and ask the user to enable what's off.
 */
enum class RadioState {
    READY,
    BLUETOOTH_OFF,
    WIFI_OFF,
    PERMISSION_MISSING,
    UNSUPPORTED,
}

/** Result of one opportunistic exchange round with nearby peers. */
data class MeshExchangeResult(
    /** Peer endpoint ids we forwarded outgoing envelopes to. */
    val forwardedTo: List<String>,
    /** messageIds a connected peer with internet uploaded on our behalf → can be marked delivered. */
    val carriedToInternet: List<String>,
    /** Envelopes received from peers, to be ingested (dedup/TTL/hop enforced by the queue). */
    val received: List<SyncEnvelope>,
)

/**
 * Opportunistic device-to-device transport. Implementations:
 *  - [LoopbackMeshTransport]: in-process simulation that makes A→B→internet demonstrable now.
 *  - [NearbyMeshTransport]:   Google Nearby Connections (P2P_CLUSTER) scaffold for real hardware.
 *
 * The [org.rise.app.sync.SyncEngine] is written against this interface, so the demo works today and
 * upgrades to real radios without touching sync logic.
 */
interface MeshTransport {
    val name: String
    fun radioState(): RadioState

    /** Offer outgoing envelopes to nearby peers and collect anything they hand back. */
    suspend fun exchange(outgoing: List<SyncEnvelope>): MeshExchangeResult
}
