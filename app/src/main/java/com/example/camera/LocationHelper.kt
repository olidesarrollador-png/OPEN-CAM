package com.example.camera

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager

class LocationHelper(private val context: Context) {

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(hasFine: Boolean, hasCoarse: Boolean): Location? {
        if (!hasFine && !hasCoarse) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = buildList {
            if (hasFine) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best
    }

    fun formatLocationLabel(location: Location?): String? {
        location ?: return null
        return "%.4f, %.4f".format(location.latitude, location.longitude)
    }
}
