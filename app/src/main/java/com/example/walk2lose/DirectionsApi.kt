package com.example.walk2lose

import android.location.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Dedicated OpenStreetMap pedestrian routing API (FOSSGIS OSRM foot profile).
 * Uses lon,lat coordinate order per the OSRM specification.
 */
interface DirectionsApi {
    @GET("route/v1/foot/{coordinates}")
    suspend fun getDirections(
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "polyline",
        @Query("alternatives") alternatives: Boolean = false
    ): String
}

object OsrmClient {
    private const val FOOT_ROUTING_BASE_URL = "https://routing.openstreetmap.de/routed-foot/"
    private const val USER_AGENT = "Walk2Lose/1.0 (Android; melihceliktas4@gmail.com)"

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val api: DirectionsApi by lazy {
        Retrofit.Builder()
            .baseUrl(FOOT_ROUTING_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(DirectionsApi::class.java)
    }

    suspend fun fetchWalkingRoute(
        origin: LatLng,
        destination: LatLng,
        viaWaypoint: LatLng? = null
    ): OsrmRoute? = withContext(Dispatchers.IO) {
        val coords = buildList {
            add("${origin.longitude},${origin.latitude}")
            if (viaWaypoint != null) {
                add("${viaWaypoint.longitude},${viaWaypoint.latitude}")
            }
            add("${destination.longitude},${destination.latitude}")
        }.joinToString(";")

        val rawJson = api.getDirections(
            coordinates = coords,
            alternatives = viaWaypoint == null
        )
        parseOsrmRoute(rawJson, origin, destination)
    }

    /**
     * Generates a walkable challenge whose target is ALWAYS snapped onto a real OpenStreetMap
     * street/footpath (never inside a building or inaccessible area).
     *
     * @param isRoundTrip If true, generates a half-distance outbound + scenic return-to-start loop.
     *                    If false (one-way), generates a full-distance route straight to the target.
     */
    suspend fun generateWalkableChallenge(
        origin: LatLng,
        targetSteps: Int,
        strideMeters: Double = 0.72,
        isRoundTrip: Boolean = true,
        strictTolerance: Boolean = false,
        maxAttempts: Int = if (strictTolerance) 9 else 6
    ): ChallengeRoutePlan? = withContext(Dispatchers.IO) {
        val targetTotalMeters = targetSteps * strideMeters
        val oneWayMeters = if (isRoundTrip) targetTotalMeters / 2.0 else targetTotalMeters
        val toleranceMeters = targetTotalMeters * if (strictTolerance) 0.06 else 0.15

        val baseAngle = Random.nextDouble(0.0, 2.0 * Math.PI)
        var bestPlan: ChallengeRoutePlan? = null
        var bestDelta = Double.MAX_VALUE

        for (attempt in 0 until maxAttempts) {
            val radiusFactor = Random.nextDouble(0.68, 0.84)
            val radiusMeters = oneWayMeters * radiusFactor
            val angle = baseAngle + attempt * (2.0 * Math.PI / maxAttempts) + Random.nextDouble(-0.2, 0.2)
            val candidate = projectPoint(origin, radiusMeters, angle)

            val outbound = runCatching { fetchWalkingRoute(origin, candidate) }.getOrNull() ?: continue
            val snappedTarget = outbound.snappedDestination

            if (distanceMeters(origin, snappedTarget) < 100f) continue

            val plan = if (isRoundTrip) {
                val sideSign = if (Random.nextBoolean()) 1.0 else -1.0
                val midpoint = LatLng(
                    (outbound.snappedOrigin.latitude + snappedTarget.latitude) / 2.0,
                    (outbound.snappedOrigin.longitude + snappedTarget.longitude) / 2.0
                )
                val loopVia = projectPoint(
                    midpoint,
                    distanceMeters = (oneWayMeters * 0.22).coerceIn(80.0, 350.0),
                    angleRad = angle + sideSign * (Math.PI / 2.0)
                )

                val scenicReturn = runCatching {
                    fetchWalkingRoute(snappedTarget, outbound.snappedOrigin, viaWaypoint = loopVia)
                }.getOrNull()

                val directReturn = if (scenicReturn == null || scenicReturn.distanceMeters > outbound.distanceMeters * 1.45) {
                    runCatching { fetchWalkingRoute(snappedTarget, outbound.snappedOrigin) }.getOrNull()
                } else null

                val returnRoute = directReturn ?: scenicReturn ?: continue

                ChallengeRoutePlan(
                    startPoint = outbound.snappedOrigin,
                    targetPoint = snappedTarget,
                    targetLabel = outbound.destinationName.ifBlank { "Hedef Nokta" },
                    isRoundTrip = true,
                    outboundPoints = outbound.points,
                    returnPoints = returnRoute.points,
                    outboundDistanceMeters = outbound.distanceMeters,
                    returnDistanceMeters = returnRoute.distanceMeters,
                    totalDistanceMeters = outbound.distanceMeters + returnRoute.distanceMeters,
                    totalDurationSeconds = outbound.durationSeconds + returnRoute.durationSeconds
                )
            } else {
                ChallengeRoutePlan(
                    startPoint = outbound.snappedOrigin,
                    targetPoint = snappedTarget,
                    targetLabel = outbound.destinationName.ifBlank { "Hedef Nokta" },
                    isRoundTrip = false,
                    outboundPoints = outbound.points,
                    returnPoints = emptyList(),
                    outboundDistanceMeters = outbound.distanceMeters,
                    returnDistanceMeters = 0,
                    totalDistanceMeters = outbound.distanceMeters,
                    totalDurationSeconds = outbound.durationSeconds
                )
            }

            val delta = abs(plan.totalDistanceMeters - targetTotalMeters)

            if (delta < bestDelta) {
                bestDelta = delta
                bestPlan = plan
            }

            if (delta <= toleranceMeters) {
                return@withContext plan
            }
        }

        bestPlan
    }

    private fun projectPoint(origin: LatLng, distanceMeters: Double, angleRad: Double): LatLng {
        val metersPerDegLat = 111_132.0
        val metersPerDegLon = 111_320.0 * cos(Math.toRadians(origin.latitude)).coerceAtLeast(0.01)
        val dLat = (distanceMeters * sin(angleRad)) / metersPerDegLat
        val dLon = (distanceMeters * cos(angleRad)) / metersPerDegLon
        return LatLng(origin.latitude + dLat, origin.longitude + dLon)
    }

    private fun distanceMeters(a: LatLng, b: LatLng): Float {
        val results = FloatArray(1)
        Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, results)
        return results[0]
    }

    private fun parseOsrmRoute(
        rawJson: String,
        fallbackOrigin: LatLng,
        fallbackDest: LatLng
    ): OsrmRoute? {
        val root = JSONObject(rawJson)
        if (root.optString("code") != "Ok") return null
        val routes = root.optJSONArray("routes") ?: return null
        if (routes.length() == 0) return null

        val firstRoute = routes.getJSONObject(0)
        val distanceMeters = firstRoute.optDouble("distance", 0.0).toInt()
        val rawDurationSeconds = firstRoute.optDouble("duration", 0.0).toInt()
        val durationSeconds = if (rawDurationSeconds > 0 && distanceMeters > 0) {
            val speedMps = distanceMeters.toDouble() / rawDurationSeconds.toDouble()
            if (speedMps > 2.2) (distanceMeters / 1.33).toInt() else rawDurationSeconds
        } else {
            (distanceMeters / 1.33).toInt()
        }
        val geometry = firstRoute.optString("geometry", "")
        if (geometry.isEmpty()) return null

        val decodedPoints = decodePolyline(geometry)
        var snappedOrigin = decodedPoints.firstOrNull() ?: fallbackOrigin
        var snappedDest = decodedPoints.lastOrNull() ?: fallbackDest
        var destName = ""

        val waypoints = root.optJSONArray("waypoints")
        if (waypoints != null && waypoints.length() >= 2) {
            waypoints.optJSONObject(0)?.optJSONArray("location")?.let { loc ->
                if (loc.length() >= 2) {
                    snappedOrigin = LatLng(loc.getDouble(1), loc.getDouble(0))
                }
            }
            val lastWp = waypoints.optJSONObject(waypoints.length() - 1)
            lastWp?.let { wp ->
                destName = wp.optString("name", "").trim()
                wp.optJSONArray("location")?.let { loc ->
                    if (loc.length() >= 2) {
                        snappedDest = LatLng(loc.getDouble(1), loc.getDouble(0))
                    }
                }
            }
        }

        return OsrmRoute(
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            points = decodedPoints,
            snappedOrigin = snappedOrigin,
            snappedDestination = snappedDest,
            destinationName = destName
        )
    }
}
