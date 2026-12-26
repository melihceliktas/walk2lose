package com.example.walk2lose

import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * OSRM (Open Source Routing Machine) walking route API backed by OpenStreetMap data.
 * Uses lon,lat coordinate order per the OSRM specification.
 */
interface DirectionsApi {
    @GET("route/v1/foot/{origin};{destination}")
    suspend fun getDirections(
        @Path("origin", encoded = true) origin: String,
        @Path("destination", encoded = true) destination: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "polyline"
    ): String
}

object OsrmClient {
    val api: DirectionsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://router.project-osrm.org/")
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
            .create(DirectionsApi::class.java)
    }

    suspend fun fetchWalkingRoute(origin: GeoPoint, destination: GeoPoint): OsrmRoute? {
        val originParam = "${origin.longitude},${origin.latitude}"
        val destParam = "${destination.longitude},${destination.latitude}"
        val rawJson = api.getDirections(origin = originParam, destination = destParam)
        return parseOsrmRoute(rawJson)
    }

    private fun parseOsrmRoute(rawJson: String): OsrmRoute? {
        val root = JSONObject(rawJson)
        if (root.optString("code") != "Ok") return null
        val routes = root.optJSONArray("routes") ?: return null
        if (routes.length() == 0) return null
        val firstRoute = routes.getJSONObject(0)
        val distanceMeters = firstRoute.optDouble("distance", 0.0).toInt()
        val durationSeconds = firstRoute.optDouble("duration", 0.0).toInt()
        val geometry = firstRoute.optString("geometry", "")
        if (geometry.isEmpty()) return null
        return OsrmRoute(
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            points = decodePolyline(geometry)
        )
    }
}
