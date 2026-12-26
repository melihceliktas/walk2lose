package com.example.walk2lose

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

class ChallengeViewModel : ViewModel() {
    private val _targetLocation = MutableStateFlow<GeoPoint?>(null)
    val targetLocation: StateFlow<GeoPoint?> = _targetLocation.asStateFlow()

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _elapsedTime = MutableStateFlow(0)
    val elapsedTime: StateFlow<Int> = _elapsedTime

    private var job: Job? = null

    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    fun setTargetLocation(location: GeoPoint) {
        _targetLocation.value = location
    }

    private var started = false

    fun startTimer() {
        if (started) return
        started = true
        job?.cancel()
        job = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                if (!_isPaused.value) {
                    _elapsedTime.value += 1
                }
            }
        }
    }

    fun stopTimer() {
        job?.cancel()
        started = false
    }

    fun resetTimer() {
        _elapsedTime.value = 0
    }

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused

    fun togglePause() {
        _isPaused.value = !_isPaused.value
    }

    fun setPause(value: Boolean) {
        _isPaused.value = value
    }
}
