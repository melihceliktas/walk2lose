package com.example.walk2lose

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.social.DuelMapMarkerHelper
import com.example.walk2lose.social.SocialViewModel
import com.example.walk2lose.social.buildDirectRoomId
import com.example.walk2lose.tracking.RouteMath
import com.example.walk2lose.tracking.WalkTrackingRepository
import com.example.walk2lose.tracking.WalkTrackingService
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.LocalIsDarkTheme
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionBase
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionColor
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionHeight
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionOpacity
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionVerticalGradient
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconAnchor
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.visibility
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val OPENFREEMAP_LIBERTY_STYLE = "https://tiles.openfreemap.org/styles/liberty"
private const val OPENFREEMAP_DARK_STYLE = "https://tiles.openfreemap.org/styles/dark"
private const val SOURCE_OUTBOUND = "source-outbound"
private const val SOURCE_RETURN = "source-return"
private const val SOURCE_START = "source-start"
private const val SOURCE_USER = "source-user"
private const val SOURCE_TARGET = "source-target"
private const val SOURCE_OPPONENT = "source-opponent"

private const val LAYER_RETURN_CASING = "layer-return-casing"
private const val LAYER_RETURN_LINE = "layer-return-line"
private const val LAYER_OUTBOUND_CASING = "layer-outbound-casing"
private const val LAYER_OUTBOUND_LINE = "layer-outbound-line"
private const val LAYER_START_PIN = "layer-start-pin"
private const val LAYER_TARGET_PULSE = "layer-target-pulse"
private const val LAYER_TARGET_OUTER = "layer-target-outer"
private const val LAYER_TARGET_INNER = "layer-target-inner"
private const val LAYER_USER_HALO = "layer-user-halo"
private const val LAYER_USER_PUCK = "layer-user-puck"
private const val LAYER_OPPONENT_PULSE = "layer-opponent-pulse"
private const val LAYER_OPPONENT_PIN = "layer-opponent-pin"
private const val IMAGE_OPPONENT_PIN = "image-opponent-pin"

private val NavBannerDark = Color(0xFF1C1C1E)
private val NavBlue = Color(0xFF007AFF)

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChallengeScreen(
    selectedSteps: Int,
    isRoundTrip: Boolean = true,
    duelId: String = "",
    viewModel: ChallengeViewModel = viewModel(),
    udviewModel: ProfileViewModel = viewModel(),
    socialViewModel: SocialViewModel = viewModel(),
    navController: NavController
) {
    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = LocalIsDarkTheme.current
    val mapStyleUri = if (isDark) OPENFREEMAP_DARK_STYLE else OPENFREEMAP_LIBERTY_STYLE

    val userData by udviewModel.userData.collectAsState()
    val activeDuel by socialViewModel.activeDuel.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    val duelChatMessages by socialViewModel.duelChatMessages.collectAsState()
    val myInitials by socialViewModel.myInitials.collectAsState()
    val myPhotoBase64 by socialViewModel.myPhotoBase64.collectAsState()
    val myUid = socialViewModel.currentUid.orEmpty()

    val isDuelCreator = activeDuel?.creatorUid == myUid
    val opponentUid = remember(activeDuel, myUid) {
        val duel = activeDuel ?: return@remember ""
        if (duel.creatorUid == myUid) duel.opponentUid else duel.creatorUid
    }
    val opponentName = remember(activeDuel, myUid) {
        val duel = activeDuel ?: return@remember "Rakip"
        if (duel.creatorUid == myUid) duel.opponentName.ifBlank { "Rakip" } else duel.creatorName.ifBlank { "Rakip" }
    }
    val opponentProfile = remember(walkers, opponentUid) {
        if (opponentUid.isBlank()) null else walkers.find { it.uid == opponentUid }
    }
    val opponentLocation = remember(activeDuel, myUid) {
        val duel = activeDuel ?: return@remember null
        if (!duel.shareLocation) return@remember null
        val lat = if (duel.creatorUid == myUid) duel.opponentLat else duel.creatorLat
        val lng = if (duel.creatorUid == myUid) duel.opponentLng else duel.creatorLng
        val updatedAt = if (duel.creatorUid == myUid) duel.opponentLocationUpdatedAt else duel.creatorLocationUpdatedAt
        if (updatedAt > 0L && lat != 0.0 && lng != 0.0) LatLng(lat, lng) else null
    }
    val duelDmRoomId = remember(myUid, opponentUid) {
        if (duelId.isNotBlank() && myUid.isNotBlank() && opponentUid.isNotBlank()) {
            buildDirectRoomId(myUid, opponentUid)
        } else ""
    }

    val routePlan by viewModel.routePlan.collectAsState()
    val phase by viewModel.phase.collectAsState()
    val isRouteLoading by viewModel.isRouteLoading.collectAsState()
    val routeError by viewModel.routeError.collectAsState()
    val elapsed by viewModel.elapsedTime.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    var lastSyncedDuelSteps by remember { mutableIntStateOf(0) }
    var lastLocationSyncMillis by remember { mutableLongStateOf(0L) }
    var lastSyncedLocation by remember { mutableStateOf<LatLng?>(null) }
    var showInDuelChatSheet by remember { mutableStateOf(false) }
    var seenChatCount by remember { mutableIntStateOf(0) }
    var hasRedirectedPending by remember { mutableStateOf(false) }

    DisposableEffect(duelId) {
        if (duelId.isNotBlank()) {
            socialViewModel.startActiveDuelListener(duelId)
        }
        onDispose {
            if (duelId.isNotBlank()) {
                socialViewModel.stopActiveDuelListener()
            }
        }
    }

    // Never allow entering a race while offer is still awaiting friend approval
    LaunchedEffect(duelId, activeDuel?.status, activeDuel?.id) {
        val duel = activeDuel
        if (duelId.isNotBlank() && duel != null && duel.id == duelId &&
            duel.status == "pending" && !hasRedirectedPending
        ) {
            hasRedirectedPending = true
            navController.navigate("duel_lobby/$duelId") {
                popUpTo("challenge/{steps}/{isRoundTrip}?duelId={duelId}") { inclusive = true }
            }
        }
    }

    DisposableEffect(duelDmRoomId) {
        if (duelDmRoomId.isNotBlank()) {
            socialViewModel.startDuelChatListener(duelDmRoomId)
        }
        onDispose {
            if (duelDmRoomId.isNotBlank()) {
                socialViewModel.stopDuelChatListener()
            }
        }
    }

    LaunchedEffect(showInDuelChatSheet, duelChatMessages.size) {
        if (showInDuelChatSheet) {
            seenChatCount = duelChatMessages.size
        }
    }

    val trackingState by WalkTrackingRepository.state.collectAsState()
    val sessionKey = remember(duelId, selectedSteps, isRoundTrip) {
        if (duelId.isNotBlank()) "duel_$duelId" else "solo_${selectedSteps}_$isRoundTrip"
    }
    val isServiceTrackingThisSession = trackingState.isRunning && trackingState.sessionKey == sessionKey

    var rawUserLocation by remember { mutableStateOf<LatLng?>(null) }
    var lastLocation by remember { mutableStateOf<LatLng?>(null) }
    var totalDistanceWalked by remember { mutableDoubleStateOf(0.0) }
    var is3dFollowMode by rememberSaveable { mutableStateOf(true) }
    var controlsExpanded by rememberSaveable { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var hasCompleted by remember { mutableStateOf(false) }
    var isReroutingOffRoute by remember { mutableStateOf(false) }

    val userLocation = if (isServiceTrackingThisSession) {
        trackingState.currentLocation ?: rawUserLocation
    } else {
        rawUserLocation
    }

    // Keep local distance mirror in sync with foreground service so background walks persist
    LaunchedEffect(trackingState.distanceWalkedMeters, isServiceTrackingThisSession) {
        if (isServiceTrackingThisSession && trackingState.distanceWalkedMeters > totalDistanceWalked) {
            totalDistanceWalked = trackingState.distanceWalkedMeters
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapStyleReady by remember { mutableStateOf(false) }

    // Cinematic intro animation state (PREVIEW phase)
    val outboundDrawProgress = remember { Animatable(0f) }
    val returnDrawProgress = remember { Animatable(0f) }
    var introCaption by remember { mutableStateOf("Hedef nokta belirleniyor...") }
    var introReadyForDecision by remember { mutableStateOf(false) }

    // Continuous pulse for target ring during PREVIEW
    val infiniteTransition = rememberInfiniteTransition(label = "targetPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val userWeightKg = (userData?.weight ?: 70).coerceAtLeast(40)
    val userHeightCm = userData?.height ?: 170
    val strideMeters = if (userHeightCm in 120..230) (userHeightCm * 0.414) / 100.0 else 0.72

    val mapView = remember(context) {
        MapView(context).apply {
            onCreate(null)
            getMapAsync { map ->
                map.uiSettings.isCompassEnabled = false
                map.uiSettings.isLogoEnabled = false
                map.uiSettings.isAttributionEnabled = false
                map.setStyle(Style.Builder().fromUri(mapStyleUri)) { style ->
                    // Keep map minimal like Apple Maps: hide cluttered POI icons, keep 3D buildings & streets
                    style.layers.forEach { layer ->
                        if (layer.id.lowercase().contains("poi")) {
                            layer.setProperties(visibility(Property.NONE))
                        }
                    }

                    // Ensure 3D buildings exist in Dark Mode (OpenFreeMap's dark style omits building-3d)
                    if (style.getLayer("building-3d") == null && style.getSource("openmaptiles") != null) {
                        val building3dLayer = FillExtrusionLayer("building-3d", "openmaptiles").apply {
                            sourceLayer = "building"
                            minZoom = 13.5f
                            setProperties(
                                fillExtrusionColor("#2B384E"),
                                fillExtrusionOpacity(0.9f),
                                fillExtrusionVerticalGradient(true),
                                fillExtrusionHeight(
                                    Expression.coalesce(
                                        Expression.get("render_height"),
                                        Expression.literal(12.0)
                                    )
                                ),
                                fillExtrusionBase(
                                    Expression.coalesce(
                                        Expression.get("render_min_height"),
                                        Expression.literal(0.0)
                                    )
                                )
                            )
                        }
                        // Insert above roads and below street/place labels so roofs aren't covered by roads
                        val labelLayerId = style.layers.firstOrNull { layer ->
                            layer.id == "highway_name_other" ||
                                layer.id.startsWith("highway_name") ||
                                layer.id.startsWith("place_")
                        }?.id
                        if (labelLayerId != null) {
                            style.addLayerBelow(building3dLayer, labelLayerId)
                        } else {
                            style.addLayer(building3dLayer)
                        }
                    }

                    style.addSource(GeoJsonSource(SOURCE_RETURN))
                    style.addSource(GeoJsonSource(SOURCE_OUTBOUND))
                    style.addSource(GeoJsonSource(SOURCE_START))
                    style.addSource(GeoJsonSource(SOURCE_TARGET))
                    style.addSource(GeoJsonSource(SOURCE_USER))
                    style.addSource(GeoJsonSource(SOURCE_OPPONENT))

                    // Return-to-start route (Emerald green)
                    style.addLayer(
                        LineLayer(LAYER_RETURN_CASING, SOURCE_RETURN).withProperties(
                            lineColor("#047857"),
                            lineWidth(9f),
                            lineOpacity(0.85f),
                            lineCap(Property.LINE_CAP_ROUND),
                            lineJoin(Property.LINE_JOIN_ROUND)
                        )
                    )
                    style.addLayer(
                        LineLayer(LAYER_RETURN_LINE, SOURCE_RETURN).withProperties(
                            lineColor("#10B981"),
                            lineWidth(6f),
                            lineOpacity(0.95f),
                            lineCap(Property.LINE_CAP_ROUND),
                            lineJoin(Property.LINE_JOIN_ROUND)
                        )
                    )

                    // Outbound route (Apple Maps Blue)
                    style.addLayer(
                        LineLayer(LAYER_OUTBOUND_CASING, SOURCE_OUTBOUND).withProperties(
                            lineColor("#0051B3"),
                            lineWidth(10f),
                            lineOpacity(0.9f),
                            lineCap(Property.LINE_CAP_ROUND),
                            lineJoin(Property.LINE_JOIN_ROUND)
                        )
                    )
                    style.addLayer(
                        LineLayer(LAYER_OUTBOUND_LINE, SOURCE_OUTBOUND).withProperties(
                            lineColor("#007AFF"),
                            lineWidth(6.5f),
                            lineOpacity(1f),
                            lineCap(Property.LINE_CAP_ROUND),
                            lineJoin(Property.LINE_JOIN_ROUND)
                        )
                    )

                    // Starting point marker (Emerald green home dot with white border)
                    style.addLayer(
                        CircleLayer(LAYER_START_PIN, SOURCE_START).withProperties(
                            circleRadius(7.5f),
                            circleColor("#10B981"),
                            circleStrokeColor("#FFFFFF"),
                            circleStrokeWidth(2.5f)
                        )
                    )

                    // Pulsing target ring + red/coral target pin
                    style.addLayer(
                        CircleLayer(LAYER_TARGET_PULSE, SOURCE_TARGET).withProperties(
                            circleRadius(14f),
                            circleColor("#EF4444"),
                            circleOpacity(0.3f)
                        )
                    )
                    style.addLayer(
                        CircleLayer(LAYER_TARGET_OUTER, SOURCE_TARGET).withProperties(
                            circleRadius(10.5f),
                            circleColor("#FFFFFF")
                        )
                    )
                    style.addLayer(
                        CircleLayer(LAYER_TARGET_INNER, SOURCE_TARGET).withProperties(
                            circleRadius(6.8f),
                            circleColor("#EF4444")
                        )
                    )

                    // User navigation puck
                    style.addLayer(
                        CircleLayer(LAYER_USER_HALO, SOURCE_USER).withProperties(
                            circleRadius(18f),
                            circleColor("#007AFF"),
                            circleOpacity(0.2f)
                        )
                    )
                    style.addLayer(
                        CircleLayer(LAYER_USER_PUCK, SOURCE_USER).withProperties(
                            circleRadius(8.5f),
                            circleColor("#007AFF"),
                            circleStrokeColor("#FFFFFF"),
                            circleStrokeWidth(3f)
                        )
                    )

                    // Opponent live location pulsing ring + custom avatar pin
                    style.addLayer(
                        CircleLayer(LAYER_OPPONENT_PULSE, SOURCE_OPPONENT).withProperties(
                            circleRadius(18f),
                            circleColor("#EA580C"),
                            circleOpacity(0.28f)
                        )
                    )
                    style.addLayer(
                        SymbolLayer(LAYER_OPPONENT_PIN, SOURCE_OPPONENT).withProperties(
                            iconImage(IMAGE_OPPONENT_PIN),
                            iconAllowOverlap(true),
                            iconIgnorePlacement(true),
                            iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                            iconSize(0.6f)
                        )
                    )

                    mapLibreMap = map
                    mapStyleReady = true
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    BackHandler(enabled = true) {
        if (phase == ChallengePhase.PREVIEW) {
            navController.popBackStack()
        } else {
            showFinishDialog = true
        }
    }

    LaunchedEffect(Unit) {
        udviewModel.loadUserData()
        viewModel.resetTimer()
    }

    // Location updates (only accumulate locally if ForegroundService is not running)
    DisposableEffect(lifecycleOwner) {
        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.locations.lastOrNull()?.let { location ->
                    val newPoint = LatLng(location.latitude, location.longitude)
                    val previous = lastLocation
                    val serviceActive = WalkTrackingRepository.state.value.let {
                        it.isRunning && it.sessionKey == sessionKey
                    }
                    if (!serviceActive &&
                        phase != ChallengePhase.PREVIEW &&
                        !isPaused &&
                        previous != null &&
                        (!location.hasAccuracy() || location.accuracy <= 35f)
                    ) {
                        val delta = calculateDistance(previous, newPoint)
                        if (delta in 2f..60f) {
                            totalDistanceWalked += delta
                        }
                    }
                    lastLocation = newPoint
                    rawUserLocation = newPoint
                }
            }
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
            .setMinUpdateIntervalMillis(2000L)
            .build()
        val currentLocationCts = CancellationTokenSource()

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null &&
                    rawUserLocation == null &&
                    RouteMath.isFreshLocationFix(
                        ageMillis = (SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos) / 1_000_000L,
                        accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                    )
                ) {
                    val initial = LatLng(loc.latitude, loc.longitude)
                    rawUserLocation = initial
                    lastLocation = initial
                } else if (rawUserLocation == null) {
                    // Reject stale cached fix and request a fresh high-accuracy GPS fix
                    fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        currentLocationCts.token
                    ).addOnSuccessListener { freshLoc ->
                        if (freshLoc != null && rawUserLocation == null) {
                            val freshPoint = LatLng(freshLoc.latitude, freshLoc.longitude)
                            rawUserLocation = freshPoint
                            lastLocation = freshPoint
                        }
                    }
                }
            }
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        }

        onDispose {
            currentLocationCts.cancel()
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    // Generate street-snapped route once GPS fix arrives (tighter ±6% tolerance for fair duels)
    LaunchedEffect(userLocation) {
        val origin = userLocation
        if (origin != null && routePlan == null && !isRouteLoading && routeError == null) {
            viewModel.generateRoute(
                origin = origin,
                selectedSteps = selectedSteps,
                heightCm = userHeightCm,
                isRoundTrip = isRoundTrip,
                strictTolerance = duelId.isNotBlank()
            )
        }
    }

    // Register friend's custom avatar pin image on MapLibre style
    LaunchedEffect(mapStyleReady, opponentProfile, opponentName, duelId) {
        if (duelId.isBlank()) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        val initials = opponentProfile?.initials?.ifBlank { opponentName.take(1).uppercase() }
            ?: opponentName.take(1).uppercase()
        val pinBitmap = DuelMapMarkerHelper.createOpponentPinBitmap(
            displayName = opponentName,
            initials = initials,
            photoBase64 = opponentProfile?.photoBase64.orEmpty()
        )
        style.addImage(IMAGE_OPPONENT_PIN, pinBitmap)
    }

    // Publish own live GPS coordinates to active duel (throttled every >= 4s or >= 8m)
    LaunchedEffect(userLocation, activeDuel?.status, activeDuel?.shareLocation, duelId) {
        val loc = userLocation ?: return@LaunchedEffect
        val duel = activeDuel ?: return@LaunchedEffect
        if (duelId.isBlank() || duel.id != duelId || duel.status != "active" || !duel.shareLocation) {
            return@LaunchedEffect
        }
        val now = System.currentTimeMillis()
        val prev = lastSyncedLocation
        val movedEnough = prev == null || calculateDistance(prev, loc) >= 8f
        val elapsedEnough = now - lastLocationSyncMillis >= 4000L
        if (prev == null || movedEnough || elapsedEnough) {
            lastSyncedLocation = loc
            lastLocationSyncMillis = now
            socialViewModel.updateDuelLocation(duelId, loc.latitude, loc.longitude)
        }
    }

    // Render opponent live location + coral pulse animation
    LaunchedEffect(mapStyleReady, opponentLocation, pulseProgress, activeDuel?.shareLocation) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        val oppSource = style.getSourceAs<GeoJsonSource>(SOURCE_OPPONENT) ?: return@LaunchedEffect
        val oppLoc = opponentLocation
        if (oppLoc != null && activeDuel?.shareLocation == true) {
            oppSource.setGeoJson(
                Feature.fromGeometry(Point.fromLngLat(oppLoc.longitude, oppLoc.latitude))
            )
            style.getLayerAs<CircleLayer>(LAYER_OPPONENT_PULSE)?.setProperties(
                circleRadius(12f + pulseProgress * 22f),
                circleOpacity((1f - pulseProgress) * 0.42f)
            )
        } else {
            oppSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
            style.getLayerAs<CircleLayer>(LAYER_OPPONENT_PULSE)?.setProperties(circleOpacity(0f))
        }
    }

    // Pulse the target halo layer on MapLibre during PREVIEW
    LaunchedEffect(mapStyleReady, pulseProgress, phase) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        val pulseLayer = style.getLayerAs<CircleLayer>(LAYER_TARGET_PULSE) ?: return@LaunchedEffect
        if (phase == ChallengePhase.PREVIEW) {
            pulseLayer.setProperties(
                circleRadius(12f + pulseProgress * 22f),
                circleOpacity((1f - pulseProgress) * 0.45f)
            )
        } else {
            pulseLayer.setProperties(circleRadius(10f), circleOpacity(0f))
        }
    }

    // Cinematic 3-stage intro animation whenever a new route loads in PREVIEW phase
    LaunchedEffect(mapStyleReady, routePlan, phase) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val plan = routePlan ?: return@LaunchedEffect
        if (phase != ChallengePhase.PREVIEW) {
            outboundDrawProgress.snapTo(1f)
            returnDrawProgress.snapTo(1f)
            introReadyForDecision = false
            return@LaunchedEffect
        }

        introReadyForDecision = false
        outboundDrawProgress.snapTo(0f)
        returnDrawProgress.snapTo(0f)

        // Stage 1: Dramatic 3D fly-to the Target Point
        introCaption = "Hedef: ${plan.targetLabel}"
        val targetCam = CameraPosition.Builder()
            .target(plan.targetPoint)
            .zoom(17.1)
            .tilt(55.0)
            .bearing(calculateBearing(plan.startPoint, plan.targetPoint).toDouble())
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(targetCam), 1100)
        delay(1250)

        // Stage 2: Pull back to full overview & progressively draw Outbound (blue), then Return (emerald) if round-trip
        introCaption = if (plan.isRoundTrip) "Gidiş ve dönüş rotası çiziliyor..." else "Tek yön rotası çiziliyor..."
        val boundsBuilder = LatLngBounds.Builder()
        plan.outboundPoints.forEach { boundsBuilder.include(it) }
        plan.returnPoints.forEach { boundsBuilder.include(it) }
        boundsBuilder.include(plan.startPoint)
        boundsBuilder.include(plan.targetPoint)
        map.animateCamera(
            CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100, 220, 100, 380),
            950
        )

        outboundDrawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
        if (plan.isRoundTrip && plan.returnPoints.size >= 2) {
            returnDrawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        } else {
            returnDrawProgress.snapTo(1f)
        }

        // Stage 3: Ready for user to Accept or Retry
        introCaption = "Rotayı beğendin mi?"
        introReadyForDecision = true
    }

    // Update MapLibre GeoJSON sources & layer emphasis based on phase + draw progress
    LaunchedEffect(
        mapStyleReady,
        routePlan,
        userLocation,
        phase,
        outboundDrawProgress.value,
        returnDrawProgress.value
    ) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect

        userLocation?.let { loc ->
            style.getSourceAs<GeoJsonSource>(SOURCE_USER)?.setGeoJson(
                Feature.fromGeometry(Point.fromLngLat(loc.longitude, loc.latitude))
            )
        }

        val plan = routePlan ?: return@LaunchedEffect

        style.getSourceAs<GeoJsonSource>(SOURCE_START)?.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(plan.startPoint.longitude, plan.startPoint.latitude))
        )
        style.getSourceAs<GeoJsonSource>(SOURCE_TARGET)?.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(plan.targetPoint.longitude, plan.targetPoint.latitude))
        )

        // Slice outbound & return polylines according to intro draw progress
        val outboundSlice = slicePolyline(plan.outboundPoints, outboundDrawProgress.value)
        val returnSlice = slicePolyline(plan.returnPoints, returnDrawProgress.value)

        style.getSourceAs<GeoJsonSource>(SOURCE_OUTBOUND)?.setGeoJson(pointsToFeatureCollection(outboundSlice))
        style.getSourceAs<GeoJsonSource>(SOURCE_RETURN)?.setGeoJson(pointsToFeatureCollection(returnSlice))

        // Adjust route layer emphasis depending on phase
        val outOpacity = if (phase == ChallengePhase.ACTIVE_RETURN) 0.3f else 1f
        val outWidth = if (phase == ChallengePhase.ACTIVE_RETURN) 4.5f else 6.5f
        val retOpacity = if (phase == ChallengePhase.ACTIVE_OUTBOUND) 0.35f else 1f
        val retWidth = if (phase == ChallengePhase.ACTIVE_OUTBOUND) 4.5f else 6.5f

        style.getLayerAs<LineLayer>(LAYER_OUTBOUND_LINE)?.setProperties(lineOpacity(outOpacity), lineWidth(outWidth))
        style.getLayerAs<LineLayer>(LAYER_OUTBOUND_CASING)?.setProperties(lineOpacity(outOpacity * 0.85f), lineWidth(outWidth + 3.5f))
        style.getLayerAs<LineLayer>(LAYER_RETURN_LINE)?.setProperties(lineOpacity(retOpacity), lineWidth(retWidth))
        style.getLayerAs<LineLayer>(LAYER_RETURN_CASING)?.setProperties(lineOpacity(retOpacity * 0.85f), lineWidth(retWidth + 3.5f))
    }

    // Active Navigation Camera (3D tilted follow vs Full Overview) — only after user accepts route
    LaunchedEffect(mapStyleReady, routePlan, userLocation, is3dFollowMode, phase) {
        if (phase == ChallengePhase.PREVIEW) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val loc = userLocation ?: return@LaunchedEffect
        val plan = routePlan ?: return@LaunchedEffect

        if (is3dFollowMode) {
            val activePts = if (phase == ChallengePhase.ACTIVE_OUTBOUND) plan.outboundPoints else plan.returnPoints
            val lookTarget = activePts.getOrNull(3)
                ?: if (phase == ChallengePhase.ACTIVE_OUTBOUND) plan.targetPoint else plan.startPoint
            val bearing = calculateBearing(loc, lookTarget).toDouble()
            val position = CameraPosition.Builder()
                .target(loc)
                .zoom(16.8)
                .tilt(52.0)
                .bearing(bearing)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(position), 700)
        } else {
            val boundsBuilder = LatLngBounds.Builder()
            plan.outboundPoints.forEach { boundsBuilder.include(it) }
            plan.returnPoints.forEach { boundsBuilder.include(it) }
            boundsBuilder.include(loc)
            boundsBuilder.include(plan.targetPoint)
            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100, 240, 100, 220),
                650
            )
        }
    }

    val effectiveDistanceWalked = if (isServiceTrackingThisSession) {
        maxOf(totalDistanceWalked, trackingState.distanceWalkedMeters)
    } else {
        totalDistanceWalked
    }
    val effectiveElapsed = if (isServiceTrackingThisSession) {
        maxOf(elapsed, trackingState.elapsedSeconds)
    } else {
        elapsed
    }

    val totalDistance = routePlan?.totalDistanceMeters ?: (selectedSteps * strideMeters).roundToInt()
    val totalDurationSec = routePlan?.totalDurationSeconds ?: ((totalDistance / 1.33).roundToInt())
    val remainingMeters = (totalDistance - effectiveDistanceWalked.roundToInt()).coerceAtLeast(0)
    val estimatedMinutes = (totalDurationSec / 60).coerceAtLeast(1)
    val estimatedCalories = RouteMath.estimateCalories(userWeightKg, estimatedMinutes * 60)
    val gpsDerivedSteps = (effectiveDistanceWalked / strideMeters).roundToInt()
    val walkedSteps = RouteMath.fuseWalkedSteps(
        gpsSteps = gpsDerivedSteps,
        sensorDeltaSteps = if (isServiceTrackingThisSession) trackingState.sensorStepsDelta else 0
    )
    val liveCalories = RouteMath.estimateCalories(userWeightKg, effectiveElapsed)

    val activeLegPoints = remember(routePlan, phase) {
        val plan = routePlan ?: return@remember emptyList()
        if (phase == ChallengePhase.ACTIVE_RETURN) plan.returnPoints else plan.outboundPoints
    }
    val distanceFromRouteMeters = remember(userLocation, activeLegPoints, phase) {
        val loc = userLocation ?: return@remember 0f
        if (phase == ChallengePhase.PREVIEW || activeLegPoints.size < 2) return@remember 0f
        RouteMath.distanceToPolylineMeters(loc, activeLegPoints)
    }
    val isUserOffRoute = phase != ChallengePhase.PREVIEW &&
        distanceFromRouteMeters > RouteMath.DEFAULT_OFF_ROUTE_THRESHOLD_METERS

    // Resume walked distance from Firestore if re-entering an already-started active duel
    var hasResumedDuelSteps by remember(duelId) { mutableStateOf(false) }
    LaunchedEffect(activeDuel?.id, activeDuel?.status, duelId) {
        val duel = activeDuel ?: return@LaunchedEffect
        if (!hasResumedDuelSteps && duelId.isNotBlank() && duel.id == duelId && duel.status == "active") {
            hasResumedDuelSteps = true
            val savedSteps = if (duel.creatorUid == myUid) duel.creatorSteps else duel.opponentSteps
            if (savedSteps > 0 && effectiveDistanceWalked == 0.0) {
                val seededMeters = savedSteps * strideMeters
                totalDistanceWalked = seededMeters
                lastSyncedDuelSteps = savedSteps
                if (isServiceTrackingThisSession) {
                    WalkTrackingService.seedDistance(context, seededMeters)
                }
            }
        }
    }

    // Sync live duel progress to Firestore reliably every >= 5 steps once activeDuel is ready
    LaunchedEffect(walkedSteps, duelId, phase, activeDuel?.id, activeDuel?.status) {
        val duel = activeDuel
        if (duelId.isNotBlank() &&
            duel != null &&
            duel.id == duelId &&
            duel.status == "active" &&
            phase != ChallengePhase.PREVIEW &&
            walkedSteps > 0 &&
            (walkedSteps - lastSyncedDuelSteps >= 5 || lastSyncedDuelSteps == 0)
        ) {
            lastSyncedDuelSteps = walkedSteps
            socialViewModel.updateDuelProgress(
                duelId = duelId,
                currentSteps = walkedSteps,
                targetSteps = selectedSteps,
                durationSec = effectiveElapsed,
                calories = liveCalories
            )
        }
    }

    val rawProgress = if (totalDistance > 0) {
        (effectiveDistanceWalked / totalDistance.toDouble()).coerceIn(0.0, 1.0)
    } else 0.0
    val animatedProgress by animateFloatAsState(targetValue = rawProgress.toFloat(), label = "progress")

    val formattedDuration = RouteMath.formatDurationClock(effectiveElapsed)

    fun finishAndNavigate(finalSteps: Int, markWinnerIfUnset: Boolean) {
        if (hasCompleted) return
        hasCompleted = true
        WalkTrackingService.stop(context)
        val caloriesBurned = RouteMath.estimateCalories(userWeightKg, effectiveElapsed)
        if (duelId.isNotBlank()) {
            socialViewModel.completeDuelForPlayer(
                duelId = duelId,
                finalSteps = finalSteps,
                durationSec = effectiveElapsed.coerceAtLeast(1),
                calories = caloriesBurned,
                targetSteps = selectedSteps,
                markWinnerIfUnset = markWinnerIfUnset
            )
        }
        if (finalSteps > 0) {
            udviewModel.updateCaloriesBurned(caloriesBurned)
            udviewModel.saveDailyStats(finalSteps, caloriesBurned)
        }
        viewModel.stopTimer()
        val finishRoute = if (duelId.isNotBlank()) {
            "finish/$finalSteps/$caloriesBurned/$formattedDuration?duelId=$duelId"
        } else {
            "finish/$finalSteps/$caloriesBurned/$formattedDuration"
        }
        navController.navigate(finishRoute) {
            popUpTo("challenge/{steps}/{isRoundTrip}?duelId={duelId}") { inclusive = true }
        }
    }

    // If opponent finishes the duel first, record our live stats and open Duel Result & Comparison
    LaunchedEffect(duelId, activeDuel?.status, activeDuel?.winnerUid, phase) {
        val duel = activeDuel ?: return@LaunchedEffect
        if (duelId.isNotBlank() &&
            duel.id == duelId &&
            duel.status == "completed" &&
            !hasCompleted &&
            phase != ChallengePhase.PREVIEW
        ) {
            val myRecordedSteps = maxOf(walkedSteps, if (duel.creatorUid == myUid) duel.creatorSteps else duel.opponentSteps)
            finishAndNavigate(finalSteps = myRecordedSteps, markWinnerIfUnset = false)
        }
    }

    // Auto-switch to Return-to-Start (round-trip) or complete immediately (one-way) when arriving at target
    LaunchedEffect(userLocation, routePlan, phase) {
        if (phase != ChallengePhase.ACTIVE_OUTBOUND) return@LaunchedEffect
        val current = userLocation ?: return@LaunchedEffect
        val plan = routePlan ?: return@LaunchedEffect
        if (calculateDistance(current, plan.targetPoint) <= 25f) {
            if (plan.isRoundTrip) {
                viewModel.startReturnToStart()
            } else if (!hasCompleted) {
                val finalSteps = maxOf(selectedSteps, walkedSteps)
                finishAndNavigate(finalSteps = finalSteps, markWinnerIfUnset = true)
            }
        }
    }

    // Auto-complete challenge when returning to start after target or reaching 100% distance
    LaunchedEffect(rawProgress, userLocation, phase) {
        if (hasCompleted || phase == ChallengePhase.PREVIEW) return@LaunchedEffect
        val plan = routePlan ?: return@LaunchedEffect
        val current = userLocation ?: return@LaunchedEffect
        val returnedToStart = plan.isRoundTrip &&
            phase == ChallengePhase.ACTIVE_RETURN &&
            totalDistanceWalked >= plan.outboundDistanceMeters * 0.65 &&
            calculateDistance(current, plan.startPoint) <= 25f

        if (rawProgress >= 1.0 || returnedToStart) {
            val finalSteps = maxOf(selectedSteps, walkedSteps)
            finishAndNavigate(finalSteps = finalSteps, markWinnerIfUnset = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Top Dark Navigation Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = NavBannerDark,
                shadowElevation = 8.dp
            ) {
                ResponsiveContentContainer(
                    maxWidth = 760.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = windowInfo.horizontalPadding,
                                vertical = if (windowInfo.isCompactHeight) 6.dp else 14.dp
                            )
                    ) {
                    if (phase == ChallengePhase.PREVIEW) {
                        // Preview Mode Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Geri",
                                    tint = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ROTA ÖNİZLEME",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldBright
                                )
                                Text(
                                    text = introCaption,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "%,d adım".format(selectedSteps),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    } else {
                        // Active Navigation Header (Apple Maps style)
                        val isReturning = phase == ChallengePhase.ACTIVE_RETURN
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (windowInfo.isCompactHeight) 38.dp else 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isReturning) EmeraldPrimary.copy(alpha = 0.25f)
                                        else Color.White.copy(alpha = 0.1f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isReturning) Icons.Default.Home else Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = if (isReturning) EmeraldBright else Color.White,
                                    modifier = Modifier.size(if (windowInfo.isCompactHeight) 22.dp else 28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (remainingMeters >= 1000) {
                                            "%.2f km".format(remainingMeters / 1000.0)
                                        } else {
                                            "$remainingMeters m"
                                        },
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (!isReturning) NavBlue else EmeraldPrimary
                                    ) {
                                        Text(
                                            text = if (!isReturning) "Gidiş" else "Dönüş",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = if (isReturning) {
                                        "Başlangıç Noktasına Dön"
                                    } else {
                                        routePlan?.targetLabel ?: "Hedef Nokta"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = formattedDuration,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (!windowInfo.isCompactHeight) {
                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f))
                            )
                        }
                    }
                    }
                }
            }

            // 2. Full-bleed 3D Vector MapLibre Map
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { mapView }
                )

                // Simultaneous Live Duel Overlay Tracker Bar
                val duel = activeDuel
                if (duelId.isNotBlank() && duel != null && duel.status != "pending" && phase != ChallengePhase.PREVIEW) {
                    val myDuelSteps = maxOf(walkedSteps, if (isDuelCreator) duel.creatorSteps else duel.opponentSteps)
                    val oppSteps = if (isDuelCreator) duel.opponentSteps else duel.creatorSteps
                    val liveDistanceText = remember(userLocation, opponentLocation, duel.shareLocation) {
                        when {
                            !duel.shareLocation -> "Konum paylaşımı kapalı"
                            userLocation != null && opponentLocation != null -> {
                                val dist = calculateDistance(userLocation, opponentLocation)
                                if (dist >= 1000f) "%.2f km uzakta • Canlı".format(dist / 1000f)
                                else "%d m uzakta • Canlı".format(dist.roundToInt())
                            }
                            else -> "Konum bekleniyor..."
                        }
                    }
                    val oppInitials = opponentProfile?.initials?.ifBlank { opponentName.take(1).uppercase() }
                        ?: opponentName.take(1).uppercase()

                    LiveDuelOverlayCard(
                        duel = duel,
                        myUid = myUid,
                        myPhotoBase64 = myPhotoBase64,
                        myInitials = myInitials,
                        myDuelSteps = myDuelSteps,
                        oppName = opponentName,
                        oppPhotoBase64 = opponentProfile?.photoBase64.orEmpty(),
                        oppInitials = oppInitials,
                        oppSteps = oppSteps,
                        liveDistanceText = liveDistanceText,
                        hasOpponentLocation = opponentLocation != null,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }

                // Off-Route Warning Banner with 1-tap street reroute
                OffRouteBanner(
                    visible = isUserOffRoute,
                    distanceFromRouteMeters = distanceFromRouteMeters,
                    isRerouting = isReroutingOffRoute,
                    onRerouteClick = {
                        val loc = userLocation ?: return@OffRouteBanner
                        isReroutingOffRoute = true
                        viewModel.rerouteFromCurrentPosition(loc) { ok ->
                            isReroutingOffRoute = false
                            if (ok) {
                                Toast.makeText(context, "Rota bulunduğun yerden yenilendi", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Rota yenilenemedi, tekrar dene", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Floating Right Circular Action Buttons (only during active navigation)
                if (phase != ChallengePhase.PREVIEW) {
                    val hasDuelHud = duelId.isNotBlank() && activeDuel != null && activeDuel?.status != "pending"
                    val unreadChatCount = (duelChatMessages.size - seenChatCount).coerceAtLeast(0)

                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(
                                top = if (hasDuelHud) 128.dp else 16.dp,
                                end = 14.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SmallFloatingActionButton(
                            onClick = { is3dFollowMode = !is3dFollowMode },
                            shape = CircleShape,
                            containerColor = Color.White,
                            contentColor = NavBlue,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = if (is3dFollowMode) "Genel Bakış" else "3D Navigasyon"
                            )
                        }

                        if (hasDuelHud) {
                            SmallFloatingActionButton(
                                onClick = {
                                    val me = userLocation
                                    val opp = opponentLocation
                                    val map = mapLibreMap
                                    if (me != null && opp != null && map != null) {
                                        is3dFollowMode = false
                                        val bounds = LatLngBounds.Builder()
                                            .include(me)
                                            .include(opp)
                                            .build()
                                        map.animateCamera(
                                            CameraUpdateFactory.newLatLngBounds(bounds, 120, 280, 120, 160),
                                            700
                                        )
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Arkadaşının konumu henüz alınmadı",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = CircleShape,
                                containerColor = Color.White,
                                contentColor = CoralSecondary,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = "İkimizi Göster"
                                )
                            }

                            BadgedBox(
                                badge = {
                                    if (unreadChatCount > 0 && !showInDuelChatSheet) {
                                        Badge(containerColor = CoralSecondary) {
                                            Text(if (unreadChatCount > 9) "9+" else "$unreadChatCount")
                                        }
                                    }
                                }
                            ) {
                                SmallFloatingActionButton(
                                    onClick = {
                                        seenChatCount = duelChatMessages.size
                                        showInDuelChatSheet = true
                                    },
                                    shape = CircleShape,
                                    containerColor = EmeraldPrimary,
                                    contentColor = Color.White,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = "Özel Sohbet"
                                    )
                                }
                            }
                        }

                        if (isRoundTrip && phase == ChallengePhase.ACTIVE_OUTBOUND) {
                            SmallFloatingActionButton(
                                onClick = { viewModel.startReturnToStart(userLocation) },
                                shape = CircleShape,
                                containerColor = Color.White,
                                contentColor = EmeraldPrimary,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = "Başlangıca Dön"
                                )
                            }
                        }
                    }
                }

                // Floating Preview Decision Card (slides in after intro animation finishes)
                androidx.compose.animation.AnimatedVisibility(
                    visible = phase == ChallengePhase.PREVIEW && routePlan != null && introReadyForDecision,
                    enter = fadeIn(tween(350)) + slideInVertically(initialOffsetY = { it / 2 }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    val plan = routePlan
                    if (plan != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .displayCutoutPadding(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 540.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = if (windowInfo.isCompactHeight) 8.dp else 14.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 6.dp,
                                shadowElevation = 12.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(if (windowInfo.isCompactHeight) 14.dp else 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (windowInfo.isCompactHeight) 10.dp else 14.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = plan.targetLabel,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (plan.isRoundTrip) {
                                                RouteLegendChip(
                                                    color = NavBlue,
                                                    text = "Gidiş %.1f km".format(plan.outboundDistanceMeters / 1000.0)
                                                )
                                                RouteLegendChip(
                                                    color = EmeraldPrimary,
                                                    text = "Dönüş %.1f km".format(plan.returnDistanceMeters / 1000.0)
                                                )
                                            } else {
                                                RouteLegendChip(
                                                    color = NavBlue,
                                                    text = "Tek Yön %.1f km".format(plan.outboundDistanceMeters / 1000.0)
                                                )
                                            }
                                        }
                                    }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CompactNavMetric("%.2f".format(totalDistance / 1000.0), "toplam km")
                                    CompactNavMetric("$estimatedMinutes", "tahmini dk")
                                    CompactNavMetric("$estimatedCalories", "tahmini kcal")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            userLocation?.let { loc ->
                                                viewModel.rerollRoute(
                                                    origin = loc,
                                                    selectedSteps = selectedSteps,
                                                    heightCm = userHeightCm,
                                                    isRoundTrip = isRoundTrip,
                                                    strictTolerance = duelId.isNotBlank()
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Yeni Rota",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            is3dFollowMode = true
                                            viewModel.acceptRoute()
                                            WalkTrackingService.start(
                                                context = context,
                                                sessionKey = sessionKey,
                                                initialDistanceMeters = effectiveDistanceWalked,
                                                strideMeters = strideMeters,
                                                targetSteps = selectedSteps
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NavBlue)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Rotayı Kabul Et",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }

            // 3. Minimal Compact Bottom Bar (only during ACTIVE navigation)
            if (phase != ChallengePhase.PREVIEW) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .displayCutoutPadding()
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = if (phase == ChallengePhase.ACTIVE_RETURN) EmeraldPrimary else NavBlue,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        ResponsiveContentContainer(maxWidth = 760.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = windowInfo.horizontalPadding,
                                    vertical = if (windowInfo.isCompactHeight) 8.dp else 14.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CompactNavMetric(
                                value = "%,d".format(walkedSteps),
                                label = "/ %,d adım".format(selectedSteps)
                            )
                            CompactNavMetric(value = "$estimatedMinutes", label = "dk")
                            CompactNavMetric(value = "%.1f".format(totalDistance / 1000.0), label = "km")
                            CompactNavMetric(value = "$estimatedCalories", label = "kcal")

                            IconButton(
                                onClick = { controlsExpanded = !controlsExpanded },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Icon(
                                    imageVector = if (controlsExpanded) {
                                        Icons.Default.KeyboardArrowDown
                                    } else {
                                        Icons.Default.KeyboardArrowUp
                                    },
                                    contentDescription = "Kontroller",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        AnimatedVisibility(visible = controlsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (isRoundTrip && phase == ChallengePhase.ACTIVE_OUTBOUND) {
                                    OutlinedButton(
                                        onClick = {
                                            controlsExpanded = false
                                            viewModel.startReturnToStart(userLocation)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, EmeraldPrimary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Başlangıç Noktasına Dönüş Rotası Çiz",
                                            color = EmeraldPrimary,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val willPause = !isPaused
                                            viewModel.togglePause()
                                            if (willPause) WalkTrackingService.pause(context)
                                            else WalkTrackingService.resume(context)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.5.dp, NavBlue)
                                    ) {
                                        Text(
                                            text = if (isPaused) "Devam Et" else "Duraklat",
                                            color = NavBlue,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }

                                    Button(
                                        onClick = { showFinishDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary)
                                    ) {
                                        Text(
                                            text = "Bitir",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                            }
                        }
                    }
                }
            }
        }

        // Loading / Error Overlay
        if (isRouteLoading || (routePlan == null && routeError == null)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = NavBlue)
                        Text(
                            text = if (userLocation == null) {
                                "GPS konumun alınıyor..."
                            } else {
                                "Gidiş-dönüş rotan hazırlanıyor..."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else if (routeError != null && routePlan == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = routeError.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { navController.popBackStack() }) {
                                Text("Geri Dön")
                            }
                            Button(
                                onClick = {
                                    userLocation?.let {
                                        viewModel.rerollRoute(
                                            origin = it,
                                            selectedSteps = selectedSteps,
                                            heightCm = userHeightCm,
                                            isRoundTrip = isRoundTrip,
                                            strictTolerance = duelId.isNotBlank()
                                        )
                                    }
                                }
                            ) {
                                Text("Tekrar Dene")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Challenge'ı Bitir?") },
            text = {
                Text("Şu ana kadar %,d adım yürüdün. Yürüyüşü şimdi bitirip istatistiklerini kaydetmek istiyor musun?".format(walkedSteps))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishDialog = false
                        WalkTrackingService.stop(context)
                        val caloriesBurned = RouteMath.estimateCalories(userWeightKg, effectiveElapsed)
                        udviewModel.updateCaloriesBurned(caloriesBurned)
                        udviewModel.saveDailyStats(walkedSteps, caloriesBurned)
                        viewModel.stopTimer()
                        navController.navigate("incomplete/$walkedSteps/$caloriesBurned/$formattedDuration") {
                            popUpTo("challenge/{steps}/{isRoundTrip}?duelId={duelId}") { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary)
                ) {
                    Text("Evet, Bitir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text("Devam Et")
                }
            }
        )
    }

    if (showInDuelChatSheet && duelDmRoomId.isNotBlank()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val chatListState = rememberLazyListState()
        var draftText by rememberSaveable { mutableStateOf("") }
        val oppInitials = opponentProfile?.initials?.ifBlank { opponentName.take(1).uppercase() }
            ?: opponentName.take(1).uppercase()

        LaunchedEffect(duelChatMessages.size) {
            if (duelChatMessages.isNotEmpty()) {
                chatListState.animateScrollToItem(duelChatMessages.lastIndex)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showInDuelChatSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        photoBase64 = opponentProfile?.photoBase64.orEmpty(),
                        initials = oppInitials,
                        size = 38.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = opponentName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Canlı düello özel sohbeti",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                    }
                }

                // 1-tap quick cheer chips while walking
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Neredesin? 📍", "Hadi yetiş! 🏃", "Az kaldı! 🔥", "Harika gidiyorsun! 💪").forEach { cheer ->
                        SuggestionChip(
                            onClick = {
                                socialViewModel.sendChatMessage(duelDmRoomId, cheer)
                            },
                            label = { Text(cheer, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                LazyColumn(
                    state = chatListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (duelChatMessages.isEmpty()) {
                        item {
                            Text(
                                text = "Yürürken arkadaşına hızlı mesaj gönder!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(duelChatMessages, key = { it.id }) { msg ->
                            val isMe = msg.senderUid == myUid
                            val timeText = remember(msg.createdAtMillis) {
                                if (msg.createdAtMillis <= 0L) "" else {
                                    SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr")).format(Date(msg.createdAtMillis))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 260.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isMe) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMe) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.End)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it.take(500) },
                        placeholder = { Text("Mesaj yaz...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        IconButton(
                            onClick = {
                                if (draftText.isNotBlank()) {
                                    socialViewModel.sendChatMessage(duelDmRoomId, draftText)
                                    draftText = ""
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Gönder",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteLegendChip(color: Color, text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = color
            )
        }
    }
}

@Composable
private fun CompactNavMetric(
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun slicePolyline(points: List<LatLng>, progress: Float): List<LatLng> {
    if (points.size < 2 || progress <= 0.01f) return emptyList()
    if (progress >= 0.999f) return points
    val count = (points.size * progress).roundToInt().coerceIn(2, points.size)
    return points.subList(0, count)
}

private fun pointsToFeatureCollection(points: List<LatLng>): FeatureCollection {
    return if (points.size >= 2) {
        FeatureCollection.fromFeature(
            Feature.fromGeometry(
                LineString.fromLngLats(points.map { Point.fromLngLat(it.longitude, it.latitude) })
            )
        )
    } else {
        FeatureCollection.fromFeatures(emptyArray())
    }
}

fun calculateDistance(start: LatLng, end: LatLng): Float {
    val results = FloatArray(1)
    Location.distanceBetween(start.latitude, start.longitude, end.latitude, end.longitude, results)
    return results[0]
}

fun calculateBearing(start: LatLng, end: LatLng): Float {
    val lat1 = Math.toRadians(start.latitude)
    val lon1 = Math.toRadians(start.longitude)
    val lat2 = Math.toRadians(end.latitude)
    val lon2 = Math.toRadians(end.longitude)

    val dLon = lon2 - lon1
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return ((Math.toDegrees(atan2(y, x)).toFloat()) + 360f) % 360f
}
