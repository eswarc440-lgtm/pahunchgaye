package com.example.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

const val GEOFENCE_RADIUS_METERS = 500.0
const val DEMO_MIN_SECONDS = 60L

enum class FogRiskLevel(val label: String, val guidance: String) {
    DENSE_FOG("Dense Fog", "Visibility critical (< 200 m). Slow down & use fog lamps."),
    MODERATE_FOG("Moderate Fog", "Reduced visibility. Avoid overtaking on rural highways."),
    LIGHT_MIST("Light Mist", "Mild haze ahead. Stay alert near junctions & bends."),
    CLEAR("Clear Road", "Good visibility along the route."),
    UNKNOWN("Checking...", "Awaiting live Open-Meteo visibility reading."),
}

data class LatLon(val lat: Double, val lon: Double)

object GeoUtils {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double =
        distanceMeters(lat1, lon1, lat2, lon2) / 1000.0

    fun interpolate(start: LatLon, end: LatLon, fraction: Double): LatLon {
        val t = fraction.coerceIn(0.0, 1.0)
        return LatLon(
            lat = start.lat + (end.lat - start.lat) * t,
            lon = start.lon + (end.lon - start.lon) * t,
        )
    }

    /**
     * Exact Demo Mode duration formula from the Pahunch Gaye? report:
     * compresses 1 minute into 1 second, with a minimum 60-second ETA.
     */
    fun computeDurationMillis(etaMinutes: Int, isDemoMode: Boolean): Long {
        val safeMinutes = etaMinutes.coerceAtLeast(1)
        return if (isDemoMode) {
            maxOf(DEMO_MIN_SECONDS, safeMinutes.toLong()) * 1000L
        } else {
            safeMinutes * 60_000L
        }
    }

    fun classifyFog(visibilityMeters: Int?): FogRiskLevel = when {
        visibilityMeters == null -> FogRiskLevel.UNKNOWN
        visibilityMeters < 200 -> FogRiskLevel.DENSE_FOG
        visibilityMeters < 1000 -> FogRiskLevel.MODERATE_FOG
        visibilityMeters < 4000 -> FogRiskLevel.LIGHT_MIST
        else -> FogRiskLevel.CLEAR
    }

    fun weatherCodeLabel(code: Int?): String = when (code) {
        0 -> "Clear sky"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Fog / Rime fog"
        51, 53, 55 -> "Light drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Monitoring"
    }

    fun formatVisibility(visibilityMeters: Int?): String {
        if (visibilityMeters == null) return "--"
        val formatted = NumberFormat.getIntegerInstance(Locale.US).format(visibilityMeters)
        return "$formatted m"
    }

    fun formatCountdown(remainingMillis: Long): String {
        val absSeconds = (kotlin.math.abs(remainingMillis) + 999) / 1000
        val hours = absSeconds / 3600
        val minutes = (absSeconds % 3600) / 60
        val seconds = absSeconds % 60
        val prefix = if (remainingMillis < 0) "-" else ""
        return if (hours > 0) {
            String.format(Locale.US, "%s%d:%02d:%02d", prefix, hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%s%02d:%02d", prefix, minutes, seconds)
        }
    }

    fun formatClock(epochMillis: Long): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale.US)
        return fmt.format(Date(epochMillis))
    }

    fun formatDateTime(epochMillis: Long): String {
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        return fmt.format(Date(epochMillis))
    }

    fun formatCoords(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.4f, %.4f", lat, lon)

    fun buildGuardianMapUrl(lat: Double, lon: Double): String =
        String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=14/%.5f/%.5f", lat, lon, lat, lon)

    fun estimateMinutesFromDistanceKm(km: Double): Int {
        // Rural/fog-safe average highway speed ~ 36 km/h
        val mins = (km / 36.0 * 60.0).toInt()
        return mins.coerceIn(10, 480)
    }
}
