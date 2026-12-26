package com.example.walk2lose

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.data.AppPreferences
import com.example.walk2lose.data.ProfilePhotoHelper
import com.example.walk2lose.data.ThemeMode
import com.example.walk2lose.social.ShareCardGenerator
import com.example.walk2lose.social.SocialViewModel
import com.example.walk2lose.social.buildInitials
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.StaggeredEntrance
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    viewModel: ProfileViewModel = viewModel(),
    socialViewModel: SocialViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.loadUserData()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowInfo = rememberAdaptiveWindowInfo()
    val isTwoPane = windowInfo.widthDp >= 720.dp
    val userData by viewModel.userData.collectAsState()
    val dailyStats by viewModel.dailyStats.collectAsState()
    val friendships by socialViewModel.friendships.collectAsState()
    val myUid = socialViewModel.currentUid.orEmpty()
    val acceptedFriendsCount = remember(friendships) { friendships.count { it.status == "accepted" } }
    val pendingFriendReqCount = remember(friendships, myUid) {
        friendships.count { it.status == "pending" && it.addresseeUid == myUid }
    }
    val themeMode by AppPreferences.themeMode.collectAsState()
    var isUpdatingPhoto by remember { mutableStateOf(false) }

    val quickPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isUpdatingPhoto = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ProfilePhotoHelper.uriToAvatarBase64(context, uri)
                }
                if (encoded != null) {
                    viewModel.updateProfilePhoto(encoded) { ok ->
                        isUpdatingPhoto = false
                        Toast.makeText(
                            context,
                            if (ok) "Profil fotoğrafı güncellendi" else "Fotoğraf kaydedilemedi.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    isUpdatingPhoto = false
                    Toast.makeText(
                        context,
                        "Fotoğraf işlenemedi. Lütfen başka bir görsel seç.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Profil",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    if (navController.previousBackStackEntry != null) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Geri"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate("edit_profile") }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Profili Düzenle",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        val user = userData
        if (user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val totalSteps = remember(dailyStats) { dailyStats.sumOf { it.steps } }
            val totalCalories = remember(dailyStats) { dailyStats.sumOf { it.caloriesBurned } }
            val activeDays = remember(dailyStats) { dailyStats.count { it.steps > 0 || it.caloriesBurned > 0 } }
            val displayName = "${user.firstName} ${user.lastName}".trim().ifEmpty { "Walk2Lose Kullanıcısı" }
            val initials = buildInitials(user.firstName, user.lastName)

            val launchQuickPhoto = {
                quickPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }

            val profileInfoColumn: @Composable (Modifier) -> Unit = { colModifier ->
                Column(
                    modifier = colModifier,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Identity & BMI Header Card
                    StaggeredEntrance(index = 0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(contentAlignment = Alignment.BottomEnd) {
                                        UserAvatar(
                                            photoBase64 = user.photoBase64,
                                            initials = initials,
                                            size = 68.dp,
                                            contentDescription = "Profil fotoğrafını güncelle",
                                            onClick = launchQuickPhoto
                                        )
                                        if (isUpdatingPhoto) {
                                            Box(
                                                modifier = Modifier
                                                    .size(68.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.45f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                .clickable(onClick = launchQuickPhoto),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CameraAlt,
                                                contentDescription = "Fotoğraf Değiştir",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = user.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    ProfileStatItem(label = "Yaş", value = if (user.age > 0) "${user.age}" else "--")
                                    ProfileStatItem(label = "Boy", value = if (user.height > 0) "${user.height} cm" else "--")
                                    ProfileStatItem(label = "Kilo", value = if (user.weight > 0) "${user.weight} kg" else "--")
                                    if (user.height > 0 && user.weight > 0) {
                                        val hMeters = user.height / 100.0
                                        val bmi = user.weight / (hMeters * hMeters)
                                        ProfileStatItem(label = "VKİ", value = "%.1f".format(bmi))
                                    }
                                }
                            }
                        }
                    }

                    // All-Time Activity Totals + Share Stats
                    StaggeredEntrance(index = 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryChipCard(
                                    value = formatCompactNumber(totalSteps),
                                    label = "Toplam Adım",
                                    accent = EmeraldPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryChipCard(
                                    value = "$totalCalories",
                                    label = "Toplam kcal",
                                    accent = CoralSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryChipCard(
                                    value = "$activeDays",
                                    label = "Aktif Gün",
                                    accent = IndigoTertiary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = {
                                    ShareCardGenerator.shareWorkoutCard(
                                        context = context,
                                        title = "Toplam Performansım",
                                        subtitle = "$activeDays aktif gün • Walk2Lose",
                                        steps = totalSteps,
                                        calories = totalCalories,
                                        duration = "$activeDays gün",
                                        distanceKm = totalSteps * 0.00072,
                                        userName = displayName,
                                        avatarBase64 = user.photoBase64
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "İstatistiklerimi Paylaş",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    // Theme Mode Selector (Sistem / Açık / Koyu)
                    StaggeredEntrance(index = 2) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Görünüm",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val options = listOf(
                                    ThemeMode.SYSTEM to "Sistem",
                                    ThemeMode.LIGHT to "Açık",
                                    ThemeMode.DARK to "Koyu"
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    options.forEachIndexed { index, (mode, label) ->
                                        SegmentedButton(
                                            shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                            onClick = { AppPreferences.setThemeMode(mode) },
                                            selected = themeMode == mode
                                        ) {
                                            Text(label, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Friends Shortcut Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { navController.navigate("social?tab=1") },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Arkadaşlarım",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$acceptedFriendsCount Arkadaş",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (pendingFriendReqCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CoralSecondary
                                ) {
                                    Text(
                                        text = "$pendingFriendReqCount yeni istek",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // How to Use Guide Button
                    OutlinedButton(
                        onClick = { navController.navigate("onboarding?fromProfile=true") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nasıl Kullanılır?",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    // Sign Out Button
                    OutlinedButton(
                        onClick = {
                            socialViewModel.stopAllListeners()
                            viewModel.signOut()
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Çıkış Yap",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            ResponsiveContentContainer(
                maxWidth = 980.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .displayCutoutPadding()
                    .verticalScroll(rememberScrollState())
            ) {
                if (isTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowInfo.horizontalPadding, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        profileInfoColumn(Modifier.weight(1f))
                        Box(modifier = Modifier.weight(1f)) {
                            MonthlyActivityCalendar(dailyStats = dailyStats)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = windowInfo.horizontalPadding, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        profileInfoColumn(Modifier.fillMaxWidth())
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                        ) {
                            MonthlyActivityCalendar(dailyStats = dailyStats)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SummaryChipCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = accent,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
private fun MonthlyActivityCalendar(dailyStats: List<DailyStats>) {
    val today = remember { LocalDate.now() }
    var currentMonthIso by rememberSaveable { mutableStateOf(today.withDayOfMonth(1).toString()) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val currentMonth = remember(currentMonthIso) { LocalDate.parse(currentMonthIso) }
    val selectedDate = remember(selectedEpochDay) { LocalDate.ofEpochDay(selectedEpochDay) }

    val statsByEpochDay = remember(dailyStats) { dailyStats.associateBy { it.date } }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("tr")) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentMonthIso = currentMonth.minusMonths(1).toString() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Önceki Ay"
                    )
                }
                Text(
                    text = currentMonth.format(monthFormatter).replaceFirstChar { it.uppercaseChar() },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = { currentMonthIso = currentMonth.plusMonths(1).toString() },
                    enabled = currentMonth.isBefore(today.withDayOfMonth(1))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Sonraki Ay"
                    )
                }
            }

            val weekDays = listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDays.forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val firstDayOffset = currentMonth.dayOfWeek.value - 1
            val daysInMonth = currentMonth.lengthOfMonth()
            val totalCells = firstDayOffset + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0..6) {
                            val cellIndex = row * 7 + col
                            val dayNumber = cellIndex - firstDayOffset + 1
                            if (dayNumber in 1..daysInMonth) {
                                val date = currentMonth.withDayOfMonth(dayNumber)
                                val stat = statsByEpochDay[date.toEpochDay()]
                                val isFuture = date.isAfter(today)
                                val isSelected = date == selectedDate
                                val isToday = date == today

                                val intensityColor = when {
                                    stat == null || stat.steps <= 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    stat.steps >= 8000 -> EmeraldPrimary
                                    stat.steps >= 4000 -> EmeraldPrimary.copy(alpha = 0.65f)
                                    else -> EmeraldPrimary.copy(alpha = 0.32f)
                                }

                                val textColor = when {
                                    stat != null && stat.steps >= 4000 -> Color.White
                                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(intensityColor)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.onSurface,
                                                    RoundedCornerShape(10.dp)
                                                )
                                            } else if (isToday) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(10.dp)
                                                )
                                            } else Modifier
                                        )
                                        .clickable(enabled = !isFuture) { selectedEpochDay = date.toEpochDay() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNumber",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isToday || isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                        ),
                                        color = textColor
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            val selectedStat = statsByEpochDay[selectedDate.toEpochDay()]
            val dayFormatter = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr")) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(dayFormatter),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedStat != null && (selectedStat.steps > 0 || selectedStat.caloriesBurned > 0)) {
                    Text(
                        text = "%,d adım  •  %d kcal".format(selectedStat.steps, selectedStat.caloriesBurned),
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldPrimary
                    )
                } else {
                    Text(
                        text = "Kayıt yok",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatCompactNumber(value: Int): String {
    return when {
        value >= 1000 -> String.format(Locale.US, "%.1fk", value / 1000.0)
        else -> "$value"
    }
}
