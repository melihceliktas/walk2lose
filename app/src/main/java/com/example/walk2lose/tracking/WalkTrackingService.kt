package com.example.walk2lose.tracking

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.walk2lose.MainActivity
import com.example.walk2lose.R
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng
import kotlin.math.roundToInt

data class WalkTrackingSnapshot(
    val sessionKey: String = "",
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val currentLocation: LatLng? = null,
    val distanceWalkedMeters: Double = 0.0,
    val sensorStepsDelta: Int = 0,
    val elapsedSeconds: Int = 0
)

/**
 * Shared in-process state repository backed by [WalkTrackingService].
 * Survives screen-off, backgrounding, and configuration changes while a walk is active.
 */
object WalkTrackingRepository {
    private val _state = MutableStateFlow(WalkTrackingSnapshot())
    val state: StateFlow<WalkTrackingSnapshot> = _state.asStateFlow()

    internal fun update(transform: (WalkTrackingSnapshot) -> WalkTrackingSnapshot) {
        _state.update(transform)
    }

    internal fun reset() {
        _state.value = WalkTrackingSnapshot()
    }
}

/**
 * Foreground Location Service that keeps GPS distance accumulation, hardware step fusion,
 * and elapsed timer running reliably when the phone is locked or in the user's pocket.
 */
class WalkTrackingService : Service(), SensorEventListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null

    private var timerJob: Job? = null
    private var lastPoint: LatLng? = null
    private var strideMeters: Double = 0.72
    private var targetSteps: Int = 3000

    private var baselineSensorSteps: Float? = null
    private var lastSensorReading: Float? = null
    private var pausedSensorOffset: Float = 0f

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.locations.lastOrNull() ?: return
            val newPoint = LatLng(location.latitude, location.longitude)
            val snapshot = WalkTrackingRepository.state.value
            val prev = lastPoint

            var addedDistance = 0.0
            if (snapshot.isRunning &&
                !snapshot.isPaused &&
                prev != null &&
                (!location.hasAccuracy() || location.accuracy <= 35f)
            ) {
                val delta = RouteMath.distanceBetweenMeters(prev, newPoint)
                if (delta in 2f..60f) {
                    addedDistance = delta.toDouble()
                }
            }
            lastPoint = newPoint

            WalkTrackingRepository.update { current ->
                current.copy(
                    currentLocation = newPoint,
                    distanceWalkedMeters = current.distanceWalkedMeters + addedDistance
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sessionKey = intent.getStringExtra(EXTRA_SESSION_KEY).orEmpty()
                val initialDistance = intent.getDoubleExtra(EXTRA_INITIAL_DISTANCE, 0.0)
                strideMeters = intent.getDoubleExtra(EXTRA_STRIDE_METERS, 0.72).coerceIn(0.4, 1.2)
                targetSteps = intent.getIntExtra(EXTRA_TARGET_STEPS, 3000).coerceAtLeast(100)
                startWalkSession(sessionKey, initialDistance)
            }
            ACTION_PAUSE -> {
                WalkTrackingRepository.update { it.copy(isPaused = true) }
                refreshNotification()
            }
            ACTION_RESUME -> {
                WalkTrackingRepository.update { it.copy(isPaused = false) }
                refreshNotification()
            }
            ACTION_SEED_DISTANCE -> {
                val seeded = intent.getDoubleExtra(EXTRA_INITIAL_DISTANCE, 0.0)
                WalkTrackingRepository.update { current ->
                    if (seeded > current.distanceWalkedMeters) {
                        current.copy(distanceWalkedMeters = seeded)
                    } else current
                }
            }
            ACTION_STOP -> {
                stopWalkSession()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startWalkSession(sessionKey: String, initialDistance: Double) {
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

        if (!hasLocationPermission) {
            Log.w(TAG, "Cannot start location foreground service without location permission.")
            stopSelf()
            return
        }

        val current = WalkTrackingRepository.state.value
        val isSameActiveSession = current.isRunning &&
            sessionKey.isNotBlank() &&
            current.sessionKey == sessionKey

        if (!isSameActiveSession) {
            lastPoint = current.currentLocation
            baselineSensorSteps = null
            lastSensorReading = null
            pausedSensorOffset = 0f
            WalkTrackingRepository.update {
                WalkTrackingSnapshot(
                    sessionKey = sessionKey,
                    isRunning = true,
                    isPaused = false,
                    currentLocation = current.currentLocation,
                    distanceWalkedMeters = initialDistance.coerceAtLeast(0.0),
                    sensorStepsDelta = 0,
                    elapsedSeconds = 0
                )
            }
        } else {
            WalkTrackingRepository.update { it.copy(isPaused = false) }
        }

        val notification = buildNotification(WalkTrackingRepository.state.value)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enter foreground mode", e)
            stopSelf()
            return
        }

        startLocationUpdates()
        registerStepSensorIfPermitted()
        startTimerLoop()
    }

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3500L)
            .setMinUpdateIntervalMillis(1500L)
            .build()
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null &&
                    lastPoint == null &&
                    RouteMath.isFreshLocationFix(
                        ageMillis = (SystemClock.elapsedRealtimeNanos() - loc.elapsedRealtimeNanos) / 1_000_000L,
                        accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null
                    )
                ) {
                    val initial = LatLng(loc.latitude, loc.longitude)
                    lastPoint = initial
                    WalkTrackingRepository.update {
                        if (it.currentLocation == null) it.copy(currentLocation = initial) else it
                    }
                }
            }
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (se: SecurityException) {
            Log.e(TAG, "Location permission missing while requesting updates", se)
        }
    }

    private fun registerStepSensorIfPermitted() {
        val sensor = stepSensor ?: return
        val hasActivityPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasActivityPerm) return

        sensorManager?.unregisterListener(this)
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val snap = WalkTrackingRepository.state.value
                if (snap.isRunning && !snap.isPaused) {
                    val nextElapsed = snap.elapsedSeconds + 1
                    WalkTrackingRepository.update { it.copy(elapsedSeconds = nextElapsed) }
                    if (nextElapsed % 3 == 0) {
                        refreshNotification()
                    }
                }
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
        val totalSinceBoot = event.values.firstOrNull() ?: return
        val snap = WalkTrackingRepository.state.value
        if (!snap.isRunning) return

        val base = baselineSensorSteps
        if (base == null) {
            baselineSensorSteps = totalSinceBoot
            lastSensorReading = totalSinceBoot
            return
        }

        val prev = lastSensorReading ?: totalSinceBoot
        val stepIncrement = (totalSinceBoot - prev).coerceAtLeast(0f)
        lastSensorReading = totalSinceBoot

        if (snap.isPaused) {
            pausedSensorOffset += stepIncrement
            return
        }

        val netSteps = (totalSinceBoot - base - pausedSensorOffset).roundToInt().coerceAtLeast(0)
        WalkTrackingRepository.update { it.copy(sensorStepsDelta = netSteps) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun stopWalkSession() {
        timerJob?.cancel()
        timerJob = null
        fusedLocationClient.removeLocationUpdates(locationCallback)
        sensorManager?.unregisterListener(this)
        lastPoint = null
        baselineSensorSteps = null
        lastSensorReading = null
        pausedSensorOffset = 0f
        WalkTrackingRepository.reset()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Aktif Yürüyüş Takibi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Yürüyüş ve canlı düello sırasında arka planda GPS ve adım takibi"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun refreshNotification() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_ID, buildNotification(WalkTrackingRepository.state.value))
    }

    private fun buildNotification(snapshot: WalkTrackingSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val gpsSteps = (snapshot.distanceWalkedMeters / strideMeters).roundToInt()
        val fusedSteps = RouteMath.fuseWalkedSteps(gpsSteps, snapshot.sensorStepsDelta)
        val distanceKm = snapshot.distanceWalkedMeters / 1000.0
        val clock = RouteMath.formatDurationClock(snapshot.elapsedSeconds)
        val title = if (snapshot.isPaused) "Walk2Lose • Duraklatıldı" else "Walk2Lose • Aktif Yürüyüş"
        val body = "%,d / %,d adım  •  %.2f km  •  %s".format(fusedSteps, targetSteps, distanceKm, clock)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        sensorManager?.unregisterListener(this)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "WalkTrackingService"
        private const val CHANNEL_ID = "walk2lose_active_walk"
        private const val NOTIFICATION_ID = 4102

        private const val ACTION_START = "com.example.walk2lose.tracking.START"
        private const val ACTION_PAUSE = "com.example.walk2lose.tracking.PAUSE"
        private const val ACTION_RESUME = "com.example.walk2lose.tracking.RESUME"
        private const val ACTION_SEED_DISTANCE = "com.example.walk2lose.tracking.SEED_DISTANCE"
        private const val ACTION_STOP = "com.example.walk2lose.tracking.STOP"

        private const val EXTRA_SESSION_KEY = "extra_session_key"
        private const val EXTRA_INITIAL_DISTANCE = "extra_initial_distance"
        private const val EXTRA_STRIDE_METERS = "extra_stride_meters"
        private const val EXTRA_TARGET_STEPS = "extra_target_steps"

        fun start(
            context: Context,
            sessionKey: String,
            initialDistanceMeters: Double,
            strideMeters: Double,
            targetSteps: Int
        ) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SESSION_KEY, sessionKey)
                putExtra(EXTRA_INITIAL_DISTANCE, initialDistanceMeters)
                putExtra(EXTRA_STRIDE_METERS, strideMeters)
                putExtra(EXTRA_TARGET_STEPS, targetSteps)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.e(TAG, "Unable to start WalkTrackingService", e)
            }
        }

        fun pause(context: Context) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_PAUSE
            }
            runCatching { context.startService(intent) }
        }

        fun resume(context: Context) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_RESUME
            }
            runCatching { context.startService(intent) }
        }

        fun seedDistance(context: Context, distanceMeters: Double) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_SEED_DISTANCE
                putExtra(EXTRA_INITIAL_DISTANCE, distanceMeters)
            }
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
