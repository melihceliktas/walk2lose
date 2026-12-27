package com.example.walk2lose

import com.example.walk2lose.tracking.RouteMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.android.geometry.LatLng

class RouteMathTest {

    @Test
    fun haversineDistance_samePoint_isZero() {
        val dist = RouteMath.haversineDistanceMeters(41.03995, 28.98600, 41.03995, 28.98600)
        assertEquals(0.0, dist, 0.001)
    }

    @Test
    fun haversineDistance_shortWalkingStep_isAccurate() {
        // 0.0003 deg latitude is ~33.35 meters
        val dist = RouteMath.haversineDistanceMeters(41.03700, 28.98500, 41.03730, 28.98500)
        assertEquals(33.36, dist, 0.5)
    }

    @Test
    fun distanceToPolyline_onRouteAndOffRoute() {
        val route = listOf(
            LatLng(41.04000, 28.98600),
            LatLng(41.04100, 28.98600),
            LatLng(41.04100, 28.98750)
        )

        // Directly on the first segment midpoint
        val onRoutePoint = LatLng(41.04050, 28.98600)
        assertEquals(0f, RouteMath.distanceToPolylineMeters(onRoutePoint, route), 0.5f)
        assertFalse(RouteMath.isOffRoute(onRoutePoint, route))

        // ~20 meters east of the first segment -> still within 45m threshold
        val slightOffset = LatLng(41.04050, 28.98624)
        val slightDist = RouteMath.distanceToPolylineMeters(slightOffset, route)
        assertTrue("Expected ~20m, got $slightDist", slightDist in 15f..25f)
        assertFalse(RouteMath.isOffRoute(slightOffset, route))

        // ~84 meters west of the first segment -> clearly off-route (> 45m)
        val farOffset = LatLng(41.04050, 28.98500)
        val farDist = RouteMath.distanceToPolylineMeters(farOffset, route)
        assertTrue("Expected ~84m, got $farDist", farDist in 75f..95f)
        assertTrue(RouteMath.isOffRoute(farOffset, route))
    }

    @Test
    fun distanceToPolyline_emptyOrSinglePoint_handledSafely() {
        val p = LatLng(41.04000, 28.98600)
        assertEquals(0f, RouteMath.distanceToPolylineMeters(p, emptyList()), 0.01f)
        assertFalse(RouteMath.isOffRoute(p, emptyList()))
        assertFalse(RouteMath.isOffRoute(p, listOf(p)))
    }

    @Test
    fun calculateStrideMeters_validAndFallbackHeights() {
        assertEquals(0.7452, RouteMath.calculateStrideMeters(180), 0.0001)
        assertEquals(0.72, RouteMath.calculateStrideMeters(0), 0.0001)
        assertEquals(0.72, RouteMath.calculateStrideMeters(90), 0.0001)
        assertEquals(0.72, RouteMath.calculateStrideMeters(260), 0.0001)
    }

    @Test
    fun estimateCalories_respectsDurationAndWeight() {
        // 75 kg walking for 10 min: (3.5 * 3.5 * 75 / 200) * 10 = 45.9375 -> 46 kcal
        assertEquals(46, RouteMath.estimateCalories(weightKg = 75, elapsedSeconds = 600))
        // Minimum 1 minute floor even when elapsed < 60s
        assertEquals(5, RouteMath.estimateCalories(weightKg = 75, elapsedSeconds = 10))
    }

    @Test
    fun formatDurationClock_formatsMinutesAndSeconds() {
        assertEquals("00:00", RouteMath.formatDurationClock(0))
        assertEquals("00:00", RouteMath.formatDurationClock(-15))
        assertEquals("01:05", RouteMath.formatDurationClock(65))
        assertEquals("12:30", RouteMath.formatDurationClock(750))
    }

    @Test
    fun fuseWalkedSteps_handlesEmulatorAndHardwareSensor() {
        // Mock GPS / emulator (no hardware step counter events): uses GPS steps
        assertEquals(420, RouteMath.fuseWalkedSteps(gpsSteps = 420, sensorDeltaSteps = 0))
        // Both active and closely aligned: prefers hardware step counter
        assertEquals(510, RouteMath.fuseWalkedSteps(gpsSteps = 500, sensorDeltaSteps = 510))
        // Hardware sensor wildly inflated (e.g. phone shaking): clamped to upper plausibility bound
        assertEquals(725, RouteMath.fuseWalkedSteps(gpsSteps = 500, sensorDeltaSteps = 2000))
        // Hardware sensor severely under-reporting: clamped to lower plausibility bound
        assertEquals(325, RouteMath.fuseWalkedSteps(gpsSteps = 500, sensorDeltaSteps = 50))
    }

    @Test
    fun decodePolyline_decodesStandardOsrmString() {
        // Standard Google polyline example: "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val decoded = decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].latitude, 0.001)
        assertEquals(-120.2, decoded[0].longitude, 0.001)
        assertEquals(40.7, decoded[1].latitude, 0.001)
        assertEquals(-120.95, decoded[1].longitude, 0.001)
        assertEquals(43.252, decoded[2].latitude, 0.001)
        assertEquals(-126.453, decoded[2].longitude, 0.001)
    }

    @Test
    fun isFreshLocationFix_acceptsFreshAndRejectsStaleOrCoarse() {
        assertTrue(RouteMath.isFreshLocationFix(ageMillis = 5_000L, accuracyMeters = 12f))
        assertTrue(RouteMath.isFreshLocationFix(ageMillis = 30_000L, accuracyMeters = 50f))
        assertTrue(RouteMath.isFreshLocationFix(ageMillis = 0L, accuracyMeters = null))

        // Too old (> 30s default)
        assertFalse(RouteMath.isFreshLocationFix(ageMillis = 30_001L, accuracyMeters = 10f))
        assertFalse(RouteMath.isFreshLocationFix(ageMillis = 3_600_000L, accuracyMeters = 5f))
        // Negative clock age
        assertFalse(RouteMath.isFreshLocationFix(ageMillis = -100L, accuracyMeters = 5f))
        // Too inaccurate (> 50m default)
        assertFalse(RouteMath.isFreshLocationFix(ageMillis = 2_000L, accuracyMeters = 75f))
    }
}
