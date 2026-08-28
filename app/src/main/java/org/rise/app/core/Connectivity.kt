package org.rise.app.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.util.UUID

/** Abstracts network reachability so the sync engine is testable without a real network. */
fun interface Connectivity {
    fun isOnline(): Boolean
}

class AndroidConnectivity(private val context: Context) : Connectivity {
    override fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

/** Stable per-install device id used as the mesh origin. Persisted; not tied to any user identity. */
object DeviceId {
    private const val PREFS = "rise_device"
    private const val KEY = "device_id"

    fun get(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY, null)?.let { return it }
        val id = "dev_" + UUID.randomUUID().toString().replace("-", "").take(10)
        prefs.edit().putString(KEY, id).apply()
        return id
    }
}
