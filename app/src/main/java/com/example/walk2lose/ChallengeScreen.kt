package com.example.walk2lose

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.Location
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun ChallengeScreen(
    selectedSteps: Int,
    viewModel: ChallengeViewModel = viewModel(),
    udviewModel: ProfileViewModel = viewModel(),
    navController: NavController
) {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    val targetLocation by viewModel.targetLocation.collectAsState()
    var toTargetPoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }
    var toStartPoints by remember { mutableStateOf<List<GeoPoint>>(emptyList()) }

    var totalDistanceWalked by remember { mutableStateOf(0.0) }
    var lastLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var totalDistance by remember { mutableIntStateOf(0) }
    var totalDuration by remember { mutableIntStateOf(0) }

    val isPaused by viewModel.isPaused.collectAsState()
    var isRouteLoading by remember { mutableStateOf(false) }
    val elapsed by viewModel.elapsedTime.collectAsState()
    var reachedTarget by remember { mutableStateOf(false) }

    var distanceText by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("") }

    val userIcon = remember(context) { context.scaledDrawableFromRes(R.drawable.ic_user_marker) }
    val targetIcon = remember(context) { context.scaledDrawableFromRes(R.drawable.ic_target_marker) }

    val osmTileSource = remember {
        XYTileSource(
            "OpenStreetMapStandard",
            0,
            19,
            256,
            ".png",
            arrayOf("https://tile.openstreetmap.org/"),
            "© OpenStreetMap contributors"
        )
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(osmTileSource)
            setMultiTouchControls(true)
            controller.setZoom(15.5)
        }
    }

    // Bind MapView lifecycle to Compose lifecycle
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    BackHandler(enabled = true) { }

    LaunchedEffect(Unit) { udviewModel.loadUserData() }
    LaunchedEffect(Unit) { viewModel.resetTimer() }

    // Location updates
    DisposableEffect(lifecycleOwner) {
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.locations.lastOrNull()?.let { location ->
                    userLocation = GeoPoint(location.latitude, location.longitude)
                }
            }
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(3000L)
            .build()

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        }

        onDispose {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    // Track walked distance
    LaunchedEffect(userLocation) {
        val current = userLocation
        val previous = lastLocation
        if (!isPaused && previous != null && current != null) {
            totalDistanceWalked += calculateDistance(previous, current)
        }
        lastLocation = current
    }

    // Center camera smoothly on user location
    LaunchedEffect(userLocation) {
        userLocation?.let { loc ->
            mapView.controller.animateTo(loc, 16.0, 500L)
        }
    }

    // Generate target location once user location is available
    LaunchedEffect(userLocation) {
        val current = userLocation
        if (current != null && targetLocation == null) {
            isRouteLoading = true
            val randomLoc = try {
                generateValidTarget(current, selectedSteps)
            } catch (e: Exception) {
                Log.e("ChallengeScreen", "Error generating target", e)
                generateRandomLocation(current, selectedSteps)
            }
            if (randomLoc != null) {
                viewModel.setTargetLocation(randomLoc)
            }
            isRouteLoading = false
        }
    }

    LaunchedEffect(toTargetPoints, toStartPoints, isPaused) {
        if ((toTargetPoints.isNotEmpty() || toStartPoints.isNotEmpty()) && !isPaused) {
            viewModel.startTimer()
        } else {
            viewModel.stopTimer()
        }
    }

    // Fetch walking route from OSRM (OpenStreetMap)
    LaunchedEffect(userLocation, targetLocation) {
        val origin = userLocation
        val target = targetLocation
        if (origin != null && target != null) {
            isRouteLoading = true
            try {
                val toTargetRoute = OsrmClient.fetchWalkingRoute(origin, target)
                val toStartRoute = OsrmClient.fetchWalkingRoute(target, origin)

                toTargetPoints = toTargetRoute?.points ?: listOf(origin, target)
                toStartPoints = toStartRoute?.points ?: listOf(target, origin)

                val dist1 = toTargetRoute?.distanceMeters ?: calculateDistance(origin, target).toInt()
                val dist2 = toStartRoute?.distanceMeters ?: calculateDistance(target, origin).toInt()
                totalDistance = dist1 + dist2

                if (totalDistance > 0) {
                    distanceText = "%.2f km".format(totalDistance / 1000.0)
                }

                totalDuration = (toTargetRoute?.durationSeconds ?: 0) + (toStartRoute?.durationSeconds ?: 0)
                val minutes = totalDuration / 60
                durationText = "$minutes dakika"

                val userWeightKg = udviewModel.userData.value?.weight ?: 0
                val met = 3.5
                val caloriesBurned = (met * 3.5 * userWeightKg / 200) * minutes
                caloriesText = "%.0f kcal".format(caloriesBurned)
            } catch (e: Exception) {
                Log.e("OSRM", "Error fetching walking route", e)
            } finally {
                isRouteLoading = false
            }
        }
    }

    // Progress calculation
    val progress = when {
        totalDistance <= 0 -> 0.0
        !reachedTarget -> (totalDistanceWalked / (totalDistance / 2.0)).coerceIn(0.0, 1.0) * 0.5
        else -> 0.5 + ((totalDistanceWalked - (totalDistance / 2.0)) / (totalDistance / 2.0)).coerceIn(0.0, 1.0) * 0.5
    }

    LaunchedEffect(userLocation, targetLocation, totalDistanceWalked) {
        val current = userLocation
        val target = targetLocation
        if (!reachedTarget && current != null && target != null) {
            if (isUserAtTarget(current, target)) {
                reachedTarget = true
            }
        }
    }

    LaunchedEffect(progress) {
        if (progress >= 1.0 && userLocation != null && targetLocation != null) {
            val userWeightKg = udviewModel.userData.value?.weight ?: 0
            val met = 3.5
            val caloriesBurned = (met * 3.5 * userWeightKg / 200) * (totalDuration / 60)

            val minutes = elapsed / 60
            val seconds = elapsed % 60
            val formattedDuration = String.format("%02d:%02d", minutes, seconds)

            udviewModel.updateCaloriesBurned(caloriesBurned.toInt())
            udviewModel.saveDailyStats(selectedSteps, caloriesBurned.toInt())

            viewModel.stopTimer()

            navController.navigate("finish/$selectedSteps/${caloriesBurned.toInt()}/$formattedDuration") {
                popUpTo("challenge/$selectedSteps") { inclusive = true }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { mapView },
                    update = { map ->
                        map.overlays.clear()

                        // Draw active route leg
                        val activePoints = if (!reachedTarget) toTargetPoints else toStartPoints
                        if (activePoints.isNotEmpty()) {
                            val polyline = Polyline(map).apply {
                                setPoints(activePoints)
                                outlinePaint.color = if (!reachedTarget) {
                                    Color(0xFFFF5252).copy(alpha = 0.9f).toArgb()
                                } else {
                                    Color(0xFF3F51B5).copy(alpha = 0.85f).toArgb()
                                }
                                outlinePaint.strokeWidth = 14f
                            }
                            map.overlays.add(polyline)
                        }

                        userLocation?.let { loc ->
                            val marker = Marker(map).apply {
                                position = loc
                                title = "Senin Konumun"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                userIcon?.let { icon = it }
                            }
                            map.overlays.add(marker)
                        }

                        targetLocation?.let { loc ->
                            val marker = Marker(map).apply {
                                position = loc
                                title = "Hedef"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                targetIcon?.let { icon = it }
                            }
                            map.overlays.add(marker)
                        }

                        map.invalidate()
                    }
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Mesafe: $distanceText", style = MaterialTheme.typography.titleMedium)
                    Text("Tahmini Süre: $durationText", style = MaterialTheme.typography.titleMedium)
                    Text("Yaklaşık Kalori: $caloriesText", style = MaterialTheme.typography.titleMedium)

                    val minutes = elapsed / 60
                    val seconds = elapsed % 60
                    val formattedDuration = String.format("%02d:%02d", minutes, seconds)

                    Text(
                        "Geçen Süre: $formattedDuration",
                        style = MaterialTheme.typography.titleMedium
                    )

                    LinearProgressIndicator(
                        progress = { progress.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        "${(progress * 100).toInt()}% tamamlandı",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = { totalDistanceWalked = totalDistance.toDouble() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(
                            "Test",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Button(
                        onClick = { viewModel.togglePause() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            if (isPaused) "Devam Et" else "Durdur",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Button(
                        onClick = {
                            val userWeightKg = udviewModel.userData.value?.weight ?: 0
                            val met = 3.5
                            val caloriesBurned = (met * 3.5 * userWeightKg / 200) * (elapsed / 60.0)
                            val stepLength = 0.70
                            val currentSteps = (totalDistanceWalked / stepLength).toInt()

                            udviewModel.updateCaloriesBurned(caloriesBurned.toInt())
                            udviewModel.saveDailyStats(currentSteps, caloriesBurned.toInt())
                            viewModel.stopTimer()

                            navController.navigate("incomplete/$currentSteps/${caloriesBurned.toInt()}/$formattedDuration") {
                                popUpTo("challenge/$selectedSteps") { inclusive = true }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(
                            "Challenge'ı Bitir",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        if (isRouteLoading || (userLocation != null && targetLocation == null)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("En uygun rota bulunuyor...", color = Color.White, fontSize = 18.sp)
                }
            }
        }
    }
}

fun generateRandomLocation(center: GeoPoint, selectedSteps: Int): GeoPoint {
    val stepLength = 0.70 // Average step length (meters)
    val totalDistance = selectedSteps * stepLength // Round trip
    val oneWayDistance = totalDistance / 2.0

    val minRadius = oneWayDistance * 0.75
    val maxRadius = oneWayDistance * 0.9

    val random = java.util.Random()
    val radiusInDegreesMin = minRadius / 111000f
    val radiusInDegreesMax = maxRadius / 111000f

    val u = random.nextDouble()
    val v = random.nextDouble()
    val radiusInDegrees = radiusInDegreesMin + (radiusInDegreesMax - radiusInDegreesMin) * u

    val t = 2 * Math.PI * v
    val x = radiusInDegrees * cos(t)
    val y = radiusInDegrees * sin(t)

    val newLat = center.latitude + y
    val newLng = center.longitude + x / cos(Math.toRadians(center.latitude))

    return GeoPoint(newLat, newLng)
}

fun calculateBearing(start: GeoPoint, end: GeoPoint): Float {
    val lat1 = Math.toRadians(start.latitude)
    val lon1 = Math.toRadians(start.longitude)
    val lat2 = Math.toRadians(end.latitude)
    val lon2 = Math.toRadians(end.longitude)

    val dLon = lon2 - lon1
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)

    val bearing = Math.toDegrees(atan2(y, x)).toFloat()
    return (bearing + 360) % 360
}

suspend fun generateValidTargetLocation(center: GeoPoint, radiusMeters: Int): GeoPoint {
    var target: GeoPoint
    do {
        target = generateRandomLocation(center, radiusMeters)
    } while (!isRoadNearby(target.latitude, target.longitude))
    return target
}

fun isUserAtTarget(userLoc: GeoPoint, targetLoc: GeoPoint): Boolean {
    val distance = calculateDistance(userLoc, targetLoc)
    return distance < 10
}

fun calculateDistance(start: GeoPoint, end: GeoPoint): Float {
    val results = FloatArray(1)
    Location.distanceBetween(start.latitude, start.longitude, end.latitude, end.longitude, results)
    return results[0]
}

suspend fun generateValidTarget(
    userLocation: GeoPoint,
    selectedSteps: Int,
    maxAttempts: Int = 5
): GeoPoint? {
    val targetDistance = selectedSteps * 0.7 // meters
    val tolerance = targetDistance * 0.1      // 10% tolerance

    repeat(maxAttempts) {
        val randomLoc = generateRandomLocation(userLocation, selectedSteps)
        val toTarget = OsrmClient.fetchWalkingRoute(userLocation, randomLoc)
        val toStart = OsrmClient.fetchWalkingRoute(randomLoc, userLocation)
        val totalDistance = (toTarget?.distanceMeters ?: 0) + (toStart?.distanceMeters ?: 0)

        if (totalDistance > 0 && abs(totalDistance - targetDistance) <= tolerance) {
            return randomLoc
        }
    }

    return generateRandomLocation(userLocation, selectedSteps)
}

fun Context.scaledDrawableFromRes(resId: Int, sizePx: Int = 96): Drawable? {
    val bitmap = BitmapFactory.decodeResource(resources, resId) ?: return null
    val scaled = Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
    return BitmapDrawable(resources, scaled)
}

fun offsetTarget(geoPoint: GeoPoint): GeoPoint {
    val offsetLat = geoPoint.latitude + (0.0009 - Math.random() * 0.0004)
    val offsetLng = geoPoint.longitude + (0.0009 - Math.random() * 0.0004)
    return GeoPoint(offsetLat, offsetLng)
}
