package org.rise.app.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Approximate great-circle distance in km. Used with coarse coordinates only. */
object Geo {
    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    fun distanceKmOrNull(
        lat1: Double?, lng1: Double?, lat2: Double?, lng2: Double?,
    ): Double? {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) return null
        return distanceKm(lat1, lng1, lat2, lng2)
    }
}
