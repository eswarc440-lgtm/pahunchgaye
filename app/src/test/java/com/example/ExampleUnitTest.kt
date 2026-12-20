package com.example

import com.example.domain.FogRiskLevel
import com.example.domain.GeoUtils
import com.example.domain.KnownCorridors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun demoModeDuration_respectsMinimumSixtySecondsAndOneMinPerSec() {
        assertEquals(60_000L, GeoUtils.computeDurationMillis(etaMinutes = 15, isDemoMode = true))
        assertEquals(90_000L, GeoUtils.computeDurationMillis(etaMinutes = 90, isDemoMode = true))
        assertEquals(45 * 60_000L, GeoUtils.computeDurationMillis(etaMinutes = 45, isDemoMode = false))
    }

    @Test
    fun eluruToNuzvid_distanceIsReasonable() {
        val km = GeoUtils.distanceKm(
            KnownCorridors.ELURU.lat,
            KnownCorridors.ELURU.lon,
            KnownCorridors.NUZVID.lat,
            KnownCorridors.NUZVID.lon,
        )
        assertTrue("Expected Eluru-Nuzvid ~25-32 km, got $km", km in 24.0..33.0)
    }

    @Test
    fun fogRiskClassification_matchesVisibilityThresholds() {
        assertEquals(FogRiskLevel.DENSE_FOG, GeoUtils.classifyFog(150))
        assertEquals(FogRiskLevel.MODERATE_FOG, GeoUtils.classifyFog(600))
        assertEquals(FogRiskLevel.LIGHT_MIST, GeoUtils.classifyFog(2500))
        assertEquals(FogRiskLevel.CLEAR, GeoUtils.classifyFog(10_460))
        assertEquals(FogRiskLevel.UNKNOWN, GeoUtils.classifyFog(null))
    }

    @Test
    fun countdownFormatter_handlesNormalAndOverdue() {
        assertEquals("01:05", GeoUtils.formatCountdown(65_000L))
        assertEquals("-00:10", GeoUtils.formatCountdown(-10_000L))
        assertEquals("1:02:03", GeoUtils.formatCountdown(3_723_000L))
    }
}
