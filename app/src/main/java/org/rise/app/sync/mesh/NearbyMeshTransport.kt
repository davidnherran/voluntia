package org.rise.app.sync.mesh

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import org.rise.app.sync.SyncEnvelope

/**
 * Real-hardware transport backed by Google Nearby Connections (P2P_CLUSTER strategy), which
 * transparently uses BLE + Bluetooth Classic + Wi-Fi to move BYTES payloads between nearby devices
 * with no internet. This class is a production-shaped SCAFFOLD:
 *
 *  - [radioState] is fully implemented: we detect Bluetooth/Wi-Fi/permission readiness. Per the
 *    July-2026 API change, we NEVER enable radios programmatically — we report what's off so the UI
 *    can ask the user to turn it on.
 *  - [exchange] documents exactly where the ConnectionsClient advertise/discover/sendPayload calls
 *    go. It is intentionally inert until a live session exists, so the app is safe to ship and demo
 *    on the [LoopbackMeshTransport]; wiring the real session does not touch the SyncEngine.
 *
 * Payloads must stay small (Case signals), matching the "propagate metadata, not media" rule.
 */
class NearbyMeshTransport(
    private val context: Context,
    private val serviceId: String = "org.rise.app.mesh",
) : MeshTransport {

    override val name: String = "Nearby Connections (P2P_CLUSTER)"

    override fun radioState(): RadioState {
        if (!hasNearbyPermissions()) return RadioState.PERMISSION_MISSING
        val bt = bluetoothAdapter()
            ?: return RadioState.UNSUPPORTED
        if (!bt.isEnabled) return RadioState.BLUETOOTH_OFF
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifi != null && !wifi.isWifiEnabled) return RadioState.WIFI_OFF
        return RadioState.READY
    }

    override suspend fun exchange(outgoing: List<SyncEnvelope>): MeshExchangeResult {
        // --- Where the real Nearby Connections session lives ---
        // val client = Nearby.getConnectionsClient(context)
        // client.startAdvertising(deviceName, serviceId, connectionLifecycleCallback,
        //     AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
        // client.startDiscovery(serviceId, endpointDiscoveryCallback,
        //     DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
        // On an established endpoint:
        //   client.sendPayload(endpointId, Payload.fromBytes(json.encode(envelope).toByteArray()))
        // Inbound bytes → SyncEnvelope → return in MeshExchangeResult.received.
        //
        // Kept inert until a live session is established (requires runtime permissions + a peer).
        if (radioState() != RadioState.READY) {
            return MeshExchangeResult(emptyList(), emptyList(), emptyList())
        }
        return MeshExchangeResult(emptyList(), emptyList(), emptyList())
    }

    private fun bluetoothAdapter(): BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private fun hasNearbyPermissions(): Boolean {
        val required = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            }
        }
        return required.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }
}
