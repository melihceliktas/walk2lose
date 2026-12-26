package com.example.walk2lose

import org.osmdroid.util.GeoPoint

data class OsrmRoute(
    val distanceMeters: Int,
    val durationSeconds: Int,
    val points: List<GeoPoint>
)
