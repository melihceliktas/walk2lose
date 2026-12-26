package com.example.walk2lose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.walk2lose.data.AppPreferences
import com.example.walk2lose.ui.components.Walk2LoseAnimatedLogo
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(navController: NavController) {
    val windowInfo = rememberAdaptiveWindowInfo()
    var showText by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(320L)
        showText = true
        delay(1080L)
        val destination = when {
            !AppPreferences.onboardingCompleted.value -> "onboarding?fromProfile=false"
            FirebaseAuth.getInstance().currentUser != null -> "main"
            else -> "login"
        }
        navController.navigate(destination) {
            popUpTo("splash") { inclusive = true }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF042F2E),
                        Color(0xFF064E3B),
                        Color(0xFF0B1120)
                    )
                )
            )
            .displayCutoutPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Walk2LoseAnimatedLogo(
                size = if (windowInfo.isCompactHeight) 84.dp else 116.dp,
                animate = true
            )

            Spacer(modifier = Modifier.height(if (windowInfo.isCompactHeight) 14.dp else 24.dp))

            AnimatedVisibility(
                visible = showText,
                enter = fadeIn(tween(450)) + slideInVertically(initialOffsetY = { it / 3 })
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Walk2Lose",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Adım At. Keşfet. Yarış.",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFA7F3D0)
                    )
                }
            }
        }

        Text(
            text = "OpenStreetMap • 3D Rotalar • Sosyal Düello",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.5f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        )
    }
}
