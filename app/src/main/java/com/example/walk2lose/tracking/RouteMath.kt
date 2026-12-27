package com.example.walk2lose.tracking

import org.maplibre.android.geometry.LatLng
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin geometry, step fusion, and fitness calculation utilities.
 * Keeps route math free of Android framework dependencies so it is fast and unit-testable.
 */
object RouteMath {
    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val METERS_PER_DEG_LAT = 111_132.0
    const val DEFAULT_OFF_ROUTE_THRESHOLD_METERS = 45f
    const val DEFAULT_MAX_INITIAL_FIX_AGE_MILLIS = 30_000L
    const val DEFAULT_MAX_INITIAL_FIX_ACCURACY_METERS = 50f

    /**
     * Determines whether a cached GPS fix is fresh and accurate enough to use as a walk's
     * initial origin or tracking anchor. Rejects stale fixes so routes don't generate at an
     * old location from a previous session.
     */
    fun isFreshLocationFix(
        ageMillis: Long,
        accuracyMeters: Float? = null,
        maxAgeMillis: Long = DEFAULT_MAX_INITIAL_FIX_AGE_MILLIS,
        maxAccuracyMeters: Float = DEFAULT_MAX_INITIAL_FIX_ACCURACY_METERS
    ): Boolean {
        if (ageMillis < 0L || ageMillis > maxAgeMillis) return false
        if (accuracyMeters != null && accuracyMeters > maxAccuracyMeters) return false
        return true
    }

    fun haversineDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val sinLat = sin(dLat / 2.0)
        val sinLon = sin(dLon / 2.0)
        val a = sinLat * sinLat + cos(rLat1) * cos(rLat2) * sinLon * sinLon
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_METERS * c
    }

    fun distanceBetweenMeters(a: LatLng, b: LatLng): Float {
        return haversineDistanceMeters(a.latitude, a.longitude, b.latitude, b.longitude).toFloat()
    }

    /**
     * Computes the shortest distance (in meters) from point P to segment AB using
     * a local equirectangular tangent plane centered at P.
     */
    fun distanceToSegmentMeters(
        pLat: Double,
        pLon: Double,
        aLat: Double,
        aLon: Double,
        bLat: Double,
        bLon: Double
    ): Double {
        val metersPerDegLon = (111_320.0 * cos(Math.toRadians(pLat))).coerceAtLeast(1.0)
        val ax = (aLon - pLon) * metersPerDegLon
        val ay = (aLat - pLat) * METERS_PER_DEG_LAT
        val bx = (bLon - pLon) * metersPerDegLon
        val by = (bLat - pLat) * METERS_PER_DEG_LAT

        val dx = bx - ax
        val dy = by - ay
        val segLenSq = dx * dx + dy * dy
        if (segLenSq < 1e-6) {
            return hypot(ax, ay)
        }
        val t = (-(ax * dx + ay * dy) / segLenSq).coerceIn(0.0, 1.0)
        val projX = ax + t * dx
        val projY = ay + t * dy
        return hypot(projX, projY)
    }

    /**
     * Returns the minimum distance in meters from [point] to any segment of [polyline].
     * Returns 0f if [polyline] is empty.
     */
    fun distanceToPolylineMeters(point: LatLng, polyline: List<LatLng>): Float {
        if (polyline.isEmpty()) return 0f
        if (polyline.size == 1) return distanceBetweenMeters(point, polyline[0])

        var minMeters = Double.MAX_VALUE
        for (i in 0 until polyline.lastIndex) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val dist = distanceToSegmentMeters(
                pLat = point.latitude,
                pLon = point.longitude,
                aLat = a.latitude,
                aLon = a.longitude,
                bLat = b.latitude,
                bLon = b.longitude
            )
            if (dist < minMeters) {
                minMeters = dist
            }
        }
        return minMeters.toFloat()
    }

    fun isOffRoute(
        point: LatLng,
        polyline: List<LatLng>,
        thresholdMeters: Float = DEFAULT_OFF_ROUTE_THRESHOLD_METERS
    ): Boolean {
        if (polyline.size < 2) return false
        return distanceToPolylineMeters(point, polyline) > thresholdMeters
    }

    fun calculateStrideMeters(heightCm: Int): Double {
        return if (heightCm in 120..230) (heightCm * 0.414) / 100.0 else 0.72
    }

    fun estimateCalories(weightKg: Int, elapsedSeconds: Int): Int {
        val safeWeight = weightKg.coerceIn(30, 250)
        val minutes = (elapsedSeconds / 60.0).coerceAtLeast(1.0)
        return ((3.5 * 3.5 * safeWeight / 200.0) * minutes).roundToInt()
    }

    fun formatDurationClock(elapsedSeconds: Int): String {
        val safe = elapsedSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
    }

    /**
     * Fuses hardware step counter delta with GPS-derived steps.
     * - When hardware step sensor is unavailable or idle (e.g., emulators / mock GPS), uses GPS steps.
     * - When both GPS and hardware sensor are active, prefers hardware steps bounded within a
     *   reasonable sanity range of GPS distance to prevent shaking/vehicle drift inflation.
     */
    fun fuseWalkedSteps(gpsSteps: Int, sensorDeltaSteps: Int): Int {
        val safeGps = gpsSteps.coerceAtLeast(0)
        val safeSensor = sensorDeltaSteps.coerceAtLeast(0)
        if (safeSensor == 0) return safeGps
        if (safeGps == 0) return safeSensor
        val maxPlausible = (safeGps * 1.45).roundToInt().coerceAtLeast(safeGps + 25)
        val minPlausible = (safeGps * 0.65).roundToInt()
        return safeSensor.coerceIn(minPlausible, maxPlausible)
    }
}
