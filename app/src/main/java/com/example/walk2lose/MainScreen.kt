package com.example.walk2lose

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.walk2lose.data.AppPreferences
import com.example.walk2lose.data.ThemeMode
import com.example.walk2lose.social.SocialViewModel
import com.example.walk2lose.social.buildDirectRoomId
import com.example.walk2lose.social.buildInitials
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.StaggeredEntrance
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralBright
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary
import com.example.walk2lose.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    navController: NavHostController,
    viewModel: ProfileViewModel = viewModel(),
    socialViewModel: SocialViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.loadUserData()
        socialViewModel.startSocialListeners()
    }

    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val userData by viewModel.userData.collectAsState()
    val dailyCalories by viewModel.getTodayCaloriesFlow().collectAsState()
    val dailySteps by viewModel.getTodayStepsFlow().collectAsState()
    val duels by socialViewModel.duels.collectAsState()
    val friendships by socialViewModel.friendships.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    val myUid = socialViewModel.currentUid.orEmpty()
    val incomingOffer = remember(duels, myUid) {
        duels.firstOrNull { it.status == "pending" && it.opponentUid == myUid }
    }
    val incomingFriendReq = remember(friendships, myUid) {
        friendships.firstOrNull { it.status == "pending" && it.addresseeUid == myUid }
    }
    val isDark = LocalIsDarkTheme.current
    var customSteps by rememberSaveable { mutableFloatStateOf(5000f) }
    var pendingSelectedSteps by rememberSaveable { mutableStateOf<Int?>(null) }

    val userWeight = (userData?.weight ?: 70).coerceAtLeast(40)
    val userHeight = userData?.height ?: 170
    val strideMeters = if (userHeight in 120..230) (userHeight * 0.414) / 100.0 else 0.72
    val initials = buildInitials(userData?.firstName.orEmpty(), userData?.lastName.orEmpty())

    val presetSection: @Composable (Modifier) -> Unit = { sectionModifier ->
        Column(
            modifier = sectionModifier,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Hızlı Challenge Seç",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            ChallengePresetCard(
                title = "3.000 Adım",
                subtitle = "Hızlı Isınma Turu",
                steps = 3000,
                strideMeters = strideMeters,
                weightKg = userWeight,
                accentColor = EmeraldPrimary,
                imageRes = R.drawable.ic_oneshoe,
                onClick = { pendingSelectedSteps = 3000 }
            )

            ChallengePresetCard(
                title = "6.000 Adım",
                subtitle = "Günlük Yağ Yakımı",
                steps = 6000,
                strideMeters = strideMeters,
                weightKg = userWeight,
                accentColor = CoralSecondary,
                imageRes = R.drawable.ic_duoshoe,
                onClick = { pendingSelectedSteps = 6000 }
            )

            ChallengePresetCard(
                title = "10.000 Adım",
                subtitle = "Tam Gün Hedefi",
                steps = 10000,
                strideMeters = strideMeters,
                weightKg = userWeight,
                accentColor = IndigoTertiary,
                imageRes = R.drawable.ic_tripleshoe,
                onClick = { pendingSelectedSteps = 10000 }
            )
        }
    }

    val customGoalSection: @Composable (Modifier) -> Unit = { cardModifier ->
        val roundedCustomSteps = (customSteps / 500f).roundToInt() * 500
        val customKm = (roundedCustomSteps * strideMeters) / 1000.0
        val customMinutes = (customKm / 4.8 * 60).roundToInt()
        val customKcal = ((3.5 * 3.5 * userWeight / 200.0) * customMinutes).roundToInt()

        Surface(
            modifier = cardModifier,
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Özel Hedef Belirle",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "%,d adım".format(roundedCustomSteps),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Slider(
                    value = customSteps,
                    onValueChange = { customSteps = it },
                    valueRange = 1000f..15000f,
                    steps = 27,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )

                Text(
                    text = "≈ %.1f km  •  ~%d dk  •  ~%d kcal".format(customKm, customMinutes, customKcal),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { pendingSelectedSteps = roundedCustomSteps },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Rota Oluştur ve Başla",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    ResponsiveContentContainer(
        maxWidth = 960.dp,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .displayCutoutPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = windowInfo.horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Header with Dark Mode Toggle, Help Guide, and UserAvatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Walk2Lose",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (!userData?.firstName.isNullOrBlank()) {
                            "Merhaba, ${userData?.firstName}"
                        } else {
                            "Yürümeye Hazır mısın?"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            AppPreferences.setThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                        }
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Tema Değiştir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { navController.navigate("onboarding?fromProfile=true") }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "Nasıl Kullanılır",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    UserAvatar(
                        photoBase64 = userData?.photoBase64.orEmpty(),
                        initials = initials,
                        size = 44.dp,
                        contentDescription = "Profil",
                        onClick = { navController.navigate("profile") }
                    )
                }
            }

            // Today's Hero Summary Card
            StaggeredEntrance(index = 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldBright)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bugünkü Özet",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Surface(
                                onClick = { navController.navigate("duels") },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Canlı Düello",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeroMetric(
                                label = "Adım",
                                value = "%,d".format(dailySteps),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetric(
                                label = "Kalori",
                                value = "$dailyCalories kcal",
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetric(
                                label = "Kilo",
                                value = if ((userData?.weight ?: 0) > 0) "${userData?.weight} kg" else "--",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Incoming Friend Challenge Offer Banner (only shown when a friend invites you)
            if (incomingOffer != null) {
                val senderProfile = walkers.find { it.uid == incomingOffer.creatorUid }
                val senderInitials = senderProfile?.initials?.ifBlank { incomingOffer.creatorName.take(1).uppercase() }
                    ?: incomingOffer.creatorName.take(1).uppercase()
                val dmRoomId = buildDirectRoomId(myUid, incomingOffer.creatorUid)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.5.dp, CoralSecondary.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                photoBase64 = senderProfile?.photoBase64.orEmpty(),
                                initials = senderInitials,
                                size = 46.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GELEN DÜELLO TEKLİFİ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = CoralSecondary
                                )
                                Text(
                                    text = "${incomingOffer.creatorName} seni %,d adımlık düelloya davet etti!".format(incomingOffer.targetSteps),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = (if (incomingOffer.isRoundTrip) "Gidiş-Dönüş" else "Tek Yön") +
                                        if (incomingOffer.shareLocation) " • Canlı Konum" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    navController.navigate("chat/$dmRoomId/${Uri.encode(incomingOffer.creatorName.ifBlank { "Arkadaş" })}")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Sohbet",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    socialViewModel.declineDuel(incomingOffer.id) {
                                        Toast.makeText(context, "Teklif reddedildi.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("Reddet", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    socialViewModel.acceptDuel(
                                        duelId = incomingOffer.id,
                                        onAccepted = {
                                            navController.navigate(
                                                "challenge/${incomingOffer.targetSteps}/${incomingOffer.isRoundTrip}?duelId=${incomingOffer.id}"
                                            )
                                        },
                                        onError = { msg ->
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                },
                                modifier = Modifier.weight(1.3f).height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("Kabul Et", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Incoming Friend Request Card (when someone sends a friend request)
            if (incomingFriendReq != null) {
                val reqProfile = walkers.find { it.uid == incomingFriendReq.requesterUid }
                val reqInitials = reqProfile?.initials?.ifBlank { incomingFriendReq.requesterName.take(1).uppercase() }
                    ?: incomingFriendReq.requesterName.take(1).uppercase()

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                photoBase64 = reqProfile?.photoBase64.orEmpty(),
                                initials = reqInitials,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ARKADAŞLIK İSTEĞİ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = EmeraldPrimary
                                )
                                Text(
                                    text = "${incomingFriendReq.requesterName} seni arkadaş olarak eklemek istiyor",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    socialViewModel.declineOrCancelOrRemoveFriend(incomingFriendReq.id) { ok ->
                                        if (ok) Toast.makeText(context, "İstek reddedildi.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Reddet", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    socialViewModel.acceptFriendRequest(incomingFriendReq.id) { ok ->
                                        Toast.makeText(
                                            context,
                                            if (ok) "Artık arkadaşsınız!" else "İşlem başarısız.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1.3f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                            ) {
                                Text("Kabul Et", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (windowInfo.isMediumOrLargerWidth) {
                StaggeredEntrance(index = 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        presetSection(Modifier.weight(1.1f))
                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Kendi Hedefin",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            customGoalSection(Modifier.fillMaxWidth())
                        }
                    }
                }
            } else {
                StaggeredEntrance(index = 1) {
                    presetSection(Modifier.fillMaxWidth())
                }
                StaggeredEntrance(index = 2) {
                    customGoalSection(Modifier.fillMaxWidth())
                }
            }

            // Social Quick Banner
            StaggeredEntrance(index = 3) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { navController.navigate("duels") },
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(CoralSecondary, CoralBright)))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Arkadaşınla Aynı Anda Yarış",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Canlı düello oluştur, sohbet et ve skorunu paylaş",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // Route Type Picker Bottom Sheet (One-Way vs Round-Trip)
    val chosenSteps = pendingSelectedSteps
    if (chosenSteps != null) {
        val totalKm = (chosenSteps * strideMeters) / 1000.0
        val halfKm = totalKm / 2.0
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { pendingSelectedSteps = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text(
                        text = "%,d Adım — Rota Tipi Seç".format(chosenSteps),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Başlangıç noktasına dönmek mi istersin yoksa tek yönlü yeni bir hedefe mi yürümek istersin?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                RouteTypeOptionCard(
                    title = "Gidiş - Dönüş",
                    description = "≈ %.1f km gidiş + %.1f km farklı sokaktan başlangıca dönüş döngüsü".format(halfKm, halfKm),
                    badge = "Döngü",
                    accentColor = EmeraldPrimary,
                    icon = Icons.Default.Refresh,
                    onClick = {
                        pendingSelectedSteps = null
                        navController.navigate("challenge/$chosenSteps/true")
                    }
                )

                RouteTypeOptionCard(
                    title = "Tek Yön",
                    description = "≈ %.1f km boyunca doğrudan yeni bir hedef noktasına yürüyüş".format(totalKm),
                    badge = "Keşif",
                    accentColor = Color(0xFF007AFF),
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = {
                        pendingSelectedSteps = null
                        navController.navigate("challenge/$chosenSteps/false")
                    }
                )
            }
        }
    }
}

@Composable
private fun RouteTypeOptionCard(
    title: String,
    description: String,
    badge: String,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HeroMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}

@Composable
private fun ChallengePresetCard(
    title: String,
    subtitle: String,
    steps: Int,
    strideMeters: Double,
    weightKg: Int,
    accentColor: Color,
    imageRes: Int,
    onClick: () -> Unit
) {
    val estKm = (steps * strideMeters) / 1000.0
    val estMinutes = (estKm / 4.8 * 60).roundToInt()
    val estKcal = ((3.5 * 3.5 * weightKg / 200.0) * estMinutes).roundToInt()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "≈ %.1f km • ~%d dk • ~%d kcal".format(estKm, estMinutes, estKcal),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Başla",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
