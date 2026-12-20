package com.meteo.station

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import java.util.Locale

object Loc {

    private fun save(ctx: Context, l: Location) {
        ctx.getSharedPreferences("meteo", Context.MODE_PRIVATE).edit()
            .putString("lat", l.latitude.toString())
            .putString("lon", l.longitude.toString())
            .apply()
    }

    fun saved(ctx: Context): Pair<Double, Double>? {
        val p = ctx.getSharedPreferences("meteo", Context.MODE_PRIVATE)
        val la = p.getString("lat", null)?.toDoubleOrNull()
        val lo = p.getString("lon", null)?.toDoubleOrNull()
        return if (la != null && lo != null) Pair(la, lo) else null
    }

    fun get(ctx: Context): Pair<Double, Double>? {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var best: Location? = null
        try {
            for (p in lm.getProviders(true)) {
                val l = lm.getLastKnownLocation(p) ?: continue
                val b = best
                if (b == null || l.time > b.time) best = l
            }
        } catch (e: SecurityException) {
        }
        val b = best
        if (b != null) {
            save(ctx, b)
            return Pair(b.latitude, b.longitude)
        }
        return saved(ctx)
    }

    @Suppress("DEPRECATION")
    fun refresh(ctx: Context) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            for (prov in lm.getProviders(true)) {
                if (prov == LocationManager.PASSIVE_PROVIDER) continue
                lm.requestSingleUpdate(prov, object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        save(ctx, l)
                    }
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }, Looper.getMainLooper())
            }
        } catch (e: SecurityException) {
        }
    }

    @Suppress("DEPRECATION")
    fun name(ctx: Context, lat: Double, lon: Double): String {
        return try {
            val a = Geocoder(ctx, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()
            a?.locality ?: a?.subAdminArea ?: "Ma position"
        } catch (e: Exception) {
            "Ma position"
        }
    }
}
