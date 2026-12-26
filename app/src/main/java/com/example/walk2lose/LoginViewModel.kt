package com.example.walk2lose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class UserData(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val age: Int = 0,
    val weight: Int = 0,
    val height: Int = 0,
    val caloriesBurned: Int = 0,
    val photoBase64: String = ""
)

data class DailyStats(
    val date: Long = 0, // Tarih (epoch day formatında)
    val steps: Int = 0,
    val caloriesBurned: Int = 0
)

class LoginViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    fun login(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                _isLoading.value = false

                if (task.isSuccessful) {
                    onResult(true, null)
                } else {
                    val errorMsg = task.exception?.localizedMessage ?: "Giriş başarısız."
                    onResult(false, errorMsg)
                }
            }
    }

    fun registerUser(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        age: Int,
        height: Int,
        weight: Int,
        photoBase64: String = "",
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = task.result.user?.uid
                    if (uid != null) {
                        val safePhoto = photoBase64.take(com.example.walk2lose.data.ProfilePhotoHelper.MAX_BASE64_LENGTH)
                        val userData = hashMapOf(
                            "firstName" to firstName,
                            "lastName" to lastName,
                            "age" to age,
                            "height" to height,
                            "weight" to weight,
                            "email" to email,
                            "photoBase64" to safePhoto
                        )
                        firestore.collection("users").document(uid)
                            .set(userData)
                            .addOnSuccessListener {
                                com.example.walk2lose.social.SocialViewModel.syncPublicProfile(
                                    userData = UserData(
                                        firstName = firstName,
                                        lastName = lastName,
                                        email = email,
                                        age = age,
                                        weight = weight,
                                        height = height,
                                        photoBase64 = safePhoto
                                    ),
                                    totalSteps = 0,
                                    totalCalories = 0
                                )
                                onSuccess()
                            }
                            .addOnFailureListener { exception -> onFailure(exception) }
                    } else {
                        onFailure(Exception("UID alınamadı"))
                    }
                } else {
                    onFailure(task.exception ?: Exception("Bilinmeyen kayıt hatası"))
                }
            }
    }
    }
