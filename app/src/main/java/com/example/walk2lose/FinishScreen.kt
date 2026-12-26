package com.example.walk2lose

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.social.DuelChallenge
import com.example.walk2lose.social.ShareCardGenerator
import com.example.walk2lose.social.SocialViewModel
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.StaggeredEntrance
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary

private val TrophyGold = Color(0xFFF59E0B)
private val TrophyGoldDark = Color(0xFFD97706)

@Composable
fun FinishScreen(
    navController: NavController,
    steps: Int,
    calories: Int,
    duration: String,
    duelId: String = "",
    socialViewModel: SocialViewModel = viewModel()
) {
    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val myName by socialViewModel.myDisplayName.collectAsState()
    val myInitials by socialViewModel.myInitials.collectAsState()
    val myPhotoBase64 by socialViewModel.myPhotoBase64.collectAsState()
    val myUid = socialViewModel.currentUid.orEmpty()
    val activeDuel by socialViewModel.activeDuel.collectAsState()
    val allDuels by socialViewModel.duels.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    var postedToFeed by rememberSaveable { mutableStateOf(false) }
    val badgeScale = remember { Animatable(0f) }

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

    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val duel: DuelChallenge? = remember(duelId, activeDuel, allDuels) {
        if (duelId.isBlank()) null
        else activeDuel?.takeIf { it.id == duelId } ?: allDuels.find { it.id == duelId }
    }

    val isDuel = duelId.isNotBlank() && duel != null
    val isCreator = duel?.creatorUid == myUid
    val oppUid = if (isCreator) duel?.opponentUid.orEmpty() else duel?.creatorUid.orEmpty()
    val oppName = if (isCreator) {
        duel?.opponentName?.ifBlank { "Rakip" } ?: "Rakip"
    } else {
        duel?.creatorName?.ifBlank { "Rakip" } ?: "Rakip"
    }
    val oppProfile = remember(walkers, oppUid) { walkers.find { it.uid == oppUid } }
    val oppInitials = oppProfile?.initials?.ifBlank { oppName.take(1).uppercase() } ?: oppName.take(1).uppercase()

    val myDuelSteps = if (isDuel) {
        maxOf(steps, if (isCreator) duel.creatorSteps else duel.opponentSteps)
    } else steps
    val oppDuelSteps = if (isDuel) {
        if (isCreator) duel.opponentSteps else duel.creatorSteps
    } else 0
    val isWinner = isDuel && (
        if (duel.winnerUid.isNotBlank()) duel.winnerUid == myUid
        else myDuelSteps >= oppDuelSteps
    )
    val myDuelCalories = if (isDuel) {
        val raw = maxOf(calories, if (isCreator) duel.creatorCalories else duel.opponentCalories)
        if (raw > 0) raw else (myDuelSteps * 0.045).toInt()
    } else calories
    val oppDuelCalories = if (isDuel) {
        val stored = if (isCreator) duel.opponentCalories else duel.creatorCalories
        if (stored > 0) stored else (oppDuelSteps * 0.045).toInt()
    } else 0
    val myDuelDurationSec = if (isDuel) {
        val stored = if (isCreator) duel.creatorDurationSec else duel.opponentDurationSec
        if (stored > 0) stored else parseDurationToSec(duration)
    } else parseDurationToSec(duration)
    val oppDuelDurationSec = if (isDuel) {
        val stored = if (isCreator) duel.opponentDurationSec else duel.creatorDurationSec
        if (stored > 0) stored else myDuelDurationSec
    } else 0

    val winnerName = if (duel != null) {
        when (duel.winnerUid) {
            duel.creatorUid -> duel.creatorName.ifBlank { "Rakip" }
            duel.opponentUid -> duel.opponentName.ifBlank { "Rakip" }
            else -> ""
        }
    } else ""

    val estDistanceKm = myDuelSteps * 0.00072
    val badgeSize = if (windowInfo.isCompactHeight) 72.dp else 100.dp
    val iconSize = if (windowInfo.isCompactHeight) 38.dp else 54.dp
    val sectionGap = if (windowInfo.isCompactHeight) 14.dp else 22.dp

    val badgeGradient = when {
        isDuel && isWinner -> listOf(TrophyGold, TrophyGoldDark)
        isDuel && !isWinner -> listOf(IndigoTertiary, CoralSecondary)
        else -> listOf(EmeraldPrimary, EmeraldBright)
    }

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
                // Hero Badge
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .scale(badgeScale.value)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(badgeGradient)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDuel && isWinner -> Icons.Default.EmojiEvents
                            isDuel && !isWinner -> Icons.Default.MilitaryTech
                            else -> Icons.Default.Check
                        },
                        contentDescription = "Tamamlandı",
                        tint = Color.White,
                        modifier = Modifier.size(iconSize)
                    )
                }

                Spacer(modifier = Modifier.height(sectionGap))

                StaggeredEntrance(index = 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                isDuel && isWinner -> "Tebrikler, Kazandın!"
                                isDuel && !isWinner -> "Harika Mücadele!"
                                else -> "Tebrikler!"
                            },
                            style = if (windowInfo.isCompactHeight) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.displayMedium
                            },
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when {
                                isDuel && isWinner ->
                                    "$oppName karşısında %,d adımlık düelloyu önde tamamladın ve sonuç kaydedildi!".format(
                                        duel.targetSteps
                                    )
                                isDuel && !isWinner ->
                                    "${winnerName.ifBlank { oppName }} yarışı önde bitirdi. Performansın günlük istatistiklerine kaydedildi!"
                                else ->
                                    "Challenge başarıyla tamamlandı ve günlük istatistiklerine kaydedildi."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(sectionGap))

                // Duel Head-to-Head Comparison Chart Card
                if (isDuel) {
                    StaggeredEntrance(index = 1) {
                        DuelComparisonChartCard(
                            myName = myName.ifBlank { "Sen" },
                            myInitials = myInitials,
                            myPhotoBase64 = myPhotoBase64,
                            oppName = oppName,
                            oppInitials = oppInitials,
                            oppPhotoBase64 = oppProfile?.photoBase64.orEmpty(),
                            isWinner = isWinner,
                            targetSteps = duel.targetSteps,
                            mySteps = myDuelSteps,
                            oppSteps = oppDuelSteps,
                            myCalories = myDuelCalories,
                            oppCalories = oppDuelCalories,
                            myDurationSec = myDuelDurationSec,
                            oppDurationSec = oppDuelDurationSec
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    // Solo Metrics Card
                    StaggeredEntrance(index = 1) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ResultMetric(
                                    value = "%,d".format(steps),
                                    label = "Adım",
                                    accentColor = EmeraldPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                ResultMetric(
                                    value = "$calories",
                                    label = "kcal",
                                    accentColor = CoralSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                ResultMetric(
                                    value = duration,
                                    label = "Süre",
                                    accentColor = IndigoTertiary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(sectionGap))
                }

                // Action Buttons
                StaggeredEntrance(index = 2) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                ShareCardGenerator.shareWorkoutCard(
                                    context = context,
                                    title = if (isDuel) {
                                        if (isWinner) "Düello Zaferi 🏆" else "Canlı Düello"
                                    } else "Walk2Lose Challenge",
                                    subtitle = if (isDuel) {
                                        "$oppName vs ${myName.ifBlank { "Sen" }}"
                                    } else "Hedef Tamamlandı",
                                    steps = myDuelSteps,
                                    calories = myDuelCalories,
                                    duration = formatSecAsClock(myDuelDurationSec),
                                    distanceKm = estDistanceKm,
                                    userName = myName.ifBlank { "Walk2Lose Yürüyüşçüsü" },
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

                        if (myDuelSteps > 0) {
                            OutlinedButton(
                                onClick = {
                                    if (postedToFeed) return@OutlinedButton
                                    val caption = if (isDuel) {
                                        if (isWinner) "$oppName karşısında canlı düelloyu kazandım! 🏆"
                                        else "$oppName ile harika bir canlı düello tamamladık!"
                                    } else {
                                        "Walk2Lose challenge tamamlandı!"
                                    }
                                    socialViewModel.publishWorkoutPost(
                                        steps = myDuelSteps,
                                        calories = myDuelCalories,
                                        duration = formatSecAsClock(myDuelDurationSec),
                                        distanceKm = estDistanceKm,
                                        routeMode = if (isDuel) "Canlı Düello" else "Tamamlandı",
                                        caption = caption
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
private fun DuelComparisonChartCard(
    myName: String,
    myInitials: String,
    myPhotoBase64: String,
    oppName: String,
    oppInitials: String,
    oppPhotoBase64: String,
    isWinner: Boolean,
    targetSteps: Int,
    mySteps: Int,
    oppSteps: Int,
    myCalories: Int,
    oppCalories: Int,
    myDurationSec: Int,
    oppDurationSec: Int
) {
    val maxSteps = maxOf(targetSteps, mySteps, oppSteps, 1)
    val maxCalories = maxOf(myCalories, oppCalories, 1)
    val maxDuration = maxOf(myDurationSec, oppDurationSec, 1)
    val stepDiff = mySteps - oppSteps

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isWinner) TrophyGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        ),
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Title + Step Diff Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Düello Karşılaştırması",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (stepDiff >= 0) EmeraldPrimary.copy(alpha = 0.14f) else CoralSecondary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = when {
                            stepDiff > 0 -> "+%,d adım fark".format(stepDiff)
                            stepDiff < 0 -> "%,d adım fark".format(stepDiff)
                            else -> "Berabere"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (stepDiff >= 0) EmeraldPrimary else CoralSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Players Header Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerLegendBadge(
                    name = "Sen (${myName.substringBefore(" ")})",
                    initials = myInitials,
                    photoBase64 = myPhotoBase64,
                    color = EmeraldPrimary,
                    isWinner = isWinner,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                PlayerLegendBadge(
                    name = oppName.substringBefore(" "),
                    initials = oppInitials,
                    photoBase64 = oppPhotoBase64,
                    color = CoralSecondary,
                    isWinner = !isWinner,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

            // 1. Steps Comparison Bars
            ComparisonMetricRow(
                label = "Adım (Hedef: %,d)".format(targetSteps),
                myValueText = "%,d adım".format(mySteps),
                oppValueText = "%,d adım".format(oppSteps),
                myFraction = (mySteps.toFloat() / maxSteps).coerceIn(0f, 1f),
                oppFraction = (oppSteps.toFloat() / maxSteps).coerceIn(0f, 1f)
            )

            // 2. Calories Comparison Bars
            ComparisonMetricRow(
                label = "Yakılan Kalori",
                myValueText = "$myCalories kcal",
                oppValueText = if (oppCalories > 0) "$oppCalories kcal" else "--",
                myFraction = (myCalories.toFloat() / maxCalories).coerceIn(0f, 1f),
                oppFraction = (oppCalories.toFloat() / maxCalories).coerceIn(0f, 1f)
            )

            // 3. Duration Comparison Bars
            ComparisonMetricRow(
                label = "Süre",
                myValueText = formatSecAsClock(myDurationSec),
                oppValueText = if (oppDurationSec > 0) formatSecAsClock(oppDurationSec) else "--",
                myFraction = (myDurationSec.toFloat() / maxDuration).coerceIn(0f, 1f),
                oppFraction = (oppDurationSec.toFloat() / maxDuration).coerceIn(0f, 1f)
            )
        }
    }
}

@Composable
private fun PlayerLegendBadge(
    name: String,
    initials: String,
    photoBase64: String,
    color: Color,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UserAvatar(
            photoBase64 = photoBase64,
            initials = initials,
            size = 32.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isWinner) {
                Text(
                    text = "🏆 Kazanan",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = TrophyGold
                )
            }
        }
    }
}

@Composable
private fun ComparisonMetricRow(
    label: String,
    myValueText: String,
    oppValueText: String,
    myFraction: Float,
    oppFraction: Float
) {
    val animMy by animateFloatAsState(
        targetValue = myFraction,
        animationSpec = tween(durationMillis = 650),
        label = "cmpMy_$label"
    )
    val animOpp by animateFloatAsState(
        targetValue = oppFraction,
        animationSpec = tween(durationMillis = 650),
        label = "cmpOpp_$label"
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // My Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animMy.coerceAtLeast(0.03f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(EmeraldPrimary)
                )
            }
            Text(
                text = myValueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = EmeraldPrimary,
                modifier = Modifier.width(74.dp),
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }

        // Opponent Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animOpp.coerceAtLeast(0.03f))
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(CoralSecondary)
                )
            }
            Text(
                text = oppValueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = CoralSecondary,
                modifier = Modifier.width(74.dp),
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

private fun parseDurationToSec(clock: String): Int {
    val parts = clock.split(":")
    if (parts.size != 2) return 0
    val m = parts[0].toIntOrNull() ?: 0
    val s = parts[1].toIntOrNull() ?: 0
    return m * 60 + s
}

private fun formatSecAsClock(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    return String.format("%02d:%02d", safe / 60, safe % 60)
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
