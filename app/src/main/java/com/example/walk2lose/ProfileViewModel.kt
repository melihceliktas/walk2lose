package com.example.walk2lose

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.walk2lose.social.SocialViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

class ProfileViewModel : ViewModel() {
    private val _userData = MutableStateFlow<UserData?>(null)
    val userData: StateFlow<UserData?> = _userData.asStateFlow()

    private val _dailyStats = MutableStateFlow<List<DailyStats>>(emptyList())
    val dailyStats: StateFlow<List<DailyStats>> = _dailyStats.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    @RequiresApi(Build.VERSION_CODES.O)
    fun loadUserData() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _userData.value = null
            return
        }

        _isLoading.value = true
        firestore.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val data = document.toObject(UserData::class.java) ?: UserData(
                    email = auth.currentUser?.email.orEmpty()
                )
                _userData.value = data
                _isLoading.value = false
                syncPublicSnapshot(data, _dailyStats.value)
            }
            .addOnFailureListener { e ->
                Log.e("ProfileViewModel", "Error loading user data", e)
                _userData.value = UserData(email = auth.currentUser?.email.orEmpty())
                _isLoading.value = false
            }

        loadDailyStats(uid)
    }

    fun updateUserData(
        updatedUser: UserData,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("users").document(uid)
            .set(updatedUser)
            .addOnSuccessListener {
                _userData.value = updatedUser
                syncPublicSnapshot(updatedUser, _dailyStats.value)
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e("ProfileViewModel", "Error updating user data", e)
                onFailure(e)
            }
    }

    fun updateCaloriesBurned(calories: Int) {
        val currentData = _userData.value ?: return
        val updatedUser = currentData.copy(caloriesBurned = currentData.caloriesBurned + calories)
        updateUserData(updatedUser, {}, {})
    }

    fun updateProfilePhoto(photoBase64: String, onComplete: (Boolean) -> Unit = {}) {
        val currentData = _userData.value ?: run {
            onComplete(false)
            return
        }
        val safePhoto = photoBase64.take(com.example.walk2lose.data.ProfilePhotoHelper.MAX_BASE64_LENGTH)
        updateUserData(
            updatedUser = currentData.copy(photoBase64 = safePhoto),
            onSuccess = { onComplete(true) },
            onFailure = { onComplete(false) }
        )
    }

    fun signOut() {
        auth.signOut()
        _userData.value = null
        _dailyStats.value = emptyList()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getTodayCaloriesFlow(): StateFlow<Int> {
        return dailyStats.map { getTodayCalories(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getTodayStepsFlow(): StateFlow<Int> {
        return dailyStats.map { getTodaySteps(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun loadDailyStats(uid: String) {
        firestore.collection("users")
            .document(uid)
            .collection("dailyStats")
            .get()
            .addOnSuccessListener { snapshot ->
                val stats = snapshot.documents.mapNotNull { doc ->
                    val data = doc.toObject(DailyStats::class.java)
                    val timestamp = doc.id.toLongOrNull() ?: return@mapNotNull null
                    data?.copy(date = timestamp)
                }

                val aggregated = stats.groupBy {
                    Instant.ofEpochMilli(it.date)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                        .toEpochDay()
                }.map { entry ->
                    DailyStats(
                        date = entry.key,
                        steps = entry.value.sumOf { it.steps },
                        caloriesBurned = entry.value.sumOf { it.caloriesBurned }
                    )
                }

                _dailyStats.value = aggregated
                _userData.value?.let { syncPublicSnapshot(it, aggregated) }
            }
            .addOnFailureListener { e ->
                Log.e("ProfileViewModel", "Error loading daily stats", e)
            }
    }

    fun saveDailyStats(steps: Int, caloriesBurned: Int) {
        val uid = auth.currentUser?.uid ?: return
        val timestamp = Calendar.getInstance().timeInMillis
        val safeSteps = steps.coerceAtLeast(0)
        val safeCalories = caloriesBurned.coerceAtLeast(0)

        val statsMap = hashMapOf(
            "steps" to safeSteps,
            "caloriesBurned" to safeCalories
        )

        firestore.collection("users")
            .document(uid)
            .collection("dailyStats")
            .document(timestamp.toString())
            .set(statsMap)
            .addOnSuccessListener {
                Log.d("ProfileViewModel", "Daily stats saved successfully")
                _userData.value?.let { user ->
                    val totalSteps = _dailyStats.value.sumOf { it.steps } + safeSteps
                    val totalCalories = _dailyStats.value.sumOf { it.caloriesBurned } + safeCalories
                    SocialViewModel.syncPublicProfile(user, totalSteps, totalCalories)
                }
            }
            .addOnFailureListener { e ->
                Log.e("ProfileViewModel", "Error saving daily stats", e)
            }
    }

    private fun syncPublicSnapshot(user: UserData, stats: List<DailyStats>) {
        val totalSteps = stats.sumOf { it.steps }
        val totalCalories = stats.sumOf { it.caloriesBurned }
        SocialViewModel.syncPublicProfile(user, totalSteps, totalCalories)
    }
}

@RequiresApi(Build.VERSION_CODES.O)
fun getTodayEpochDay(): Long = LocalDate.now().toEpochDay()

@RequiresApi(Build.VERSION_CODES.O)
fun getTodayCalories(stats: List<DailyStats>): Int {
    val today = getTodayEpochDay()
    return stats.filter { it.date == today }.sumOf { it.caloriesBurned }
}

@RequiresApi(Build.VERSION_CODES.O)
fun getTodaySteps(stats: List<DailyStats>): Int {
    val today = getTodayEpochDay()
    return stats.filter { it.date == today }.sumOf { it.steps }
}
