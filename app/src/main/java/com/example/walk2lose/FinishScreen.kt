package com.example.walk2lose

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.social.ShareCardGenerator
import com.example.walk2lose.social.SocialViewModel
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.StaggeredEntrance
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary

@Composable
fun FinishScreen(
    navController: NavController,
    steps: Int,
    calories: Int,
    duration: String,
    socialViewModel: SocialViewModel = viewModel()
) {
    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val myName by socialViewModel.myDisplayName.collectAsState()
    val myPhotoBase64 by socialViewModel.myPhotoBase64.collectAsState()
    var postedToFeed by rememberSaveable { mutableStateOf(false) }
    val badgeScale = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val estDistanceKm = steps * 0.00072
    val badgeSize = if (windowInfo.isCompactHeight) 72.dp else 100.dp
    val iconSize = if (windowInfo.isCompactHeight) 38.dp else 54.dp
    val sectionGap = if (windowInfo.isCompactHeight) 14.dp else 24.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        ResponsiveContentContainer(maxWidth = 560.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = windowInfo.horizontalPadding, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldBright))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Tamamlandı",
                        tint = Color.White,
                        modifier = Modifier.size(iconSize)
                    )
                }

                Spacer(modifier = Modifier.height(if (windowInfo.isCompactHeight) 12.dp else 22.dp))

                StaggeredEntrance(index = 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tebrikler!",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Challenge başarıyla tamamlandı ve günlük istatistiklerine kaydedildi.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(sectionGap))

                StaggeredEntrance(index = 1) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(if (windowInfo.isCompactHeight) 14.dp else 20.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultMetric("%,d".format(steps), "Adım", EmeraldPrimary, Modifier.weight(1f))
                            ResultMetric("$calories", "kcal", CoralSecondary, Modifier.weight(1f))
                            ResultMetric(duration, "Süre", IndigoTertiary, Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(sectionGap))

                StaggeredEntrance(index = 2) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Social media branded PNG share card
                        Button(
                            onClick = {
                                ShareCardGenerator.shareWorkoutCard(
                                    context = context,
                                    title = "Challenge Tamamlandı!",
                                    subtitle = "Walk2Lose ile yeni hedef geride kaldı",
                                    steps = steps,
                                    calories = calories,
                                    duration = duration,
                                    distanceKm = estDistanceKm,
                                    userName = myName,
                                    avatarBase64 = myPhotoBase64
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sosyal Medyada Paylaş",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        // Publish verified score to Walk2Lose community feed
                        if (steps > 0) {
                            OutlinedButton(
                                onClick = {
                                    if (postedToFeed) return@OutlinedButton
                                    socialViewModel.publishWorkoutPost(
                                        steps = steps,
                                        calories = calories,
                                        duration = duration,
                                        distanceKm = estDistanceKm,
                                        routeMode = "Tamamlandı",
                                        caption = "Walk2Lose challenge tamamlandı!"
                                    ) { ok ->
                                        if (ok) {
                                            postedToFeed = true
                                            Toast.makeText(context, "Topluluk akışında paylaşıldı!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Paylaşılamadı.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                enabled = !postedToFeed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = if (postedToFeed) Icons.Default.Check else Icons.Default.Groups,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (postedToFeed) "Paylaşıldı ✓" else "Topluluk Akışında Paylaş",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                navController.navigate("main") {
                                    popUpTo("main") { inclusive = true }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Ana Ekrana Dön",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ResultMetric(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = accentColor,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
