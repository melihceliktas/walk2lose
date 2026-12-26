package com.example.walk2lose

import org.maplibre.android.geometry.LatLng

data class OsrmRoute(
    val distanceMeters: Int,
    val durationSeconds: Int,
    val points: List<LatLng>,
    val snappedOrigin: LatLng,
    val snappedDestination: LatLng,
    val destinationName: String = ""
)

data class ChallengeRoutePlan(
    val startPoint: LatLng,
    val targetPoint: LatLng,
    val targetLabel: String,
    val isRoundTrip: Boolean = true,
    val outboundPoints: List<LatLng>,
    val returnPoints: List<LatLng>,
    val outboundDistanceMeters: Int,
    val returnDistanceMeters: Int,
    val totalDistanceMeters: Int,
    val totalDurationSeconds: Int
)
