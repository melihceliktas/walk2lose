package com.example.walk2lose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.maplibre.android.geometry.LatLng

enum class ChallengePhase {
    PREVIEW,
    ACTIVE_OUTBOUND,
    ACTIVE_RETURN
}

class ChallengeViewModel : ViewModel() {
    private val _routePlan = MutableStateFlow<ChallengeRoutePlan?>(null)
    val routePlan: StateFlow<ChallengeRoutePlan?> = _routePlan.asStateFlow()

    private val _phase = MutableStateFlow(ChallengePhase.PREVIEW)
    val phase: StateFlow<ChallengePhase> = _phase.asStateFlow()

    private val _isRouteLoading = MutableStateFlow(false)
    val isRouteLoading: StateFlow<Boolean> = _isRouteLoading.asStateFlow()

    private val _routeError = MutableStateFlow<String?>(null)
    val routeError: StateFlow<String?> = _routeError.asStateFlow()

    private val _elapsedTime = MutableStateFlow(0)
    val elapsedTime: StateFlow<Int> = _elapsedTime.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private var timerJob: Job? = null
    private var routeJob: Job? = null
    private var started = false

    fun generateRoute(
        origin: LatLng,
        selectedSteps: Int,
        heightCm: Int,
        isRoundTrip: Boolean = true,
        strictTolerance: Boolean = false
    ) {
        if (routeJob?.isActive == true) return
        val strideMeters = com.example.walk2lose.tracking.RouteMath.calculateStrideMeters(heightCm)
        routeJob = viewModelScope.launch {
            _isRouteLoading.value = true
            _routeError.value = null
            _phase.value = ChallengePhase.PREVIEW
            stopTimer()
            _elapsedTime.value = 0
            try {
                val plan = OsrmClient.generateWalkableChallenge(
                    origin = origin,
                    targetSteps = selectedSteps,
                    strideMeters = strideMeters,
                    isRoundTrip = isRoundTrip,
                    strictTolerance = strictTolerance
                )
                if (plan != null) {
                    _routePlan.value = plan
                } else {
                    _routeError.value = "Yürünebilir rota bulunamadı. Tekrar deneyin."
                }
            } catch (_: Exception) {
                _routeError.value = "Rota alınırken bağlantı hatası oluştu."
            } finally {
                _isRouteLoading.value = false
            }
        }
    }

    fun rerollRoute(
        origin: LatLng,
        selectedSteps: Int,
        heightCm: Int,
        isRoundTrip: Boolean = true,
        strictTolerance: Boolean = false
    ) {
        routeJob?.cancel()
        _routePlan.value = null
        resetTimer()
        _phase.value = ChallengePhase.PREVIEW
        generateRoute(origin, selectedSteps, heightCm, isRoundTrip, strictTolerance)
    }

    fun acceptRoute() {
        if (_routePlan.value == null) return
        _phase.value = ChallengePhase.ACTIVE_OUTBOUND
        _isPaused.value = false
        startTimer()
    }

    /**
     * Switches to the return-to-starting-point leg. If the user is turning back early
     * from a different spot, recalculates a fresh walking route from currentPos to startPoint.
     */
    fun startReturnToStart(currentPos: LatLng? = null) {
        val currentPlan = _routePlan.value ?: return
        _phase.value = ChallengePhase.ACTIVE_RETURN
        if (currentPos != null) {
            viewModelScope.launch {
                val freshReturn = runCatching {
                    OsrmClient.fetchWalkingRoute(currentPos, currentPlan.startPoint)
                }.getOrNull()
                if (freshReturn != null && freshReturn.points.size >= 2) {
                    _routePlan.value = currentPlan.copy(
                        returnPoints = freshReturn.points,
                        returnDistanceMeters = freshReturn.distanceMeters
                    )
                }
            }
        }
    }

    /**
     * Recalculates the active leg (outbound -> targetPoint, or return -> startPoint) from
     * the user's current position when they wander off-route.
     */
    fun rerouteFromCurrentPosition(currentPos: LatLng, onResult: (Boolean) -> Unit = {}) {
        val currentPlan = _routePlan.value ?: run {
            onResult(false)
            return
        }
        val currentPhase = _phase.value
        if (currentPhase == ChallengePhase.PREVIEW) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val destination = if (currentPhase == ChallengePhase.ACTIVE_OUTBOUND) {
                currentPlan.targetPoint
            } else {
                currentPlan.startPoint
            }
            val freshLeg = runCatching {
                OsrmClient.fetchWalkingRoute(currentPos, destination)
            }.getOrNull()
            if (freshLeg != null && freshLeg.points.size >= 2) {
                _routePlan.value = if (currentPhase == ChallengePhase.ACTIVE_OUTBOUND) {
                    currentPlan.copy(
                        outboundPoints = freshLeg.points,
                        outboundDistanceMeters = freshLeg.distanceMeters
                    )
                } else {
                    currentPlan.copy(
                        returnPoints = freshLeg.points,
                        returnDistanceMeters = freshLeg.distanceMeters
                    )
                }
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun startTimer() {
        if (started) return
        started = true
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (!_isPaused.value) {
                    _elapsedTime.value += 1
                }
            }
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        started = false
    }

    fun resetTimer() {
        stopTimer()
        _elapsedTime.value = 0
        _isPaused.value = false
    }

    fun togglePause() {
        _isPaused.value = !_isPaused.value
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        routeJob?.cancel()
    }
}
