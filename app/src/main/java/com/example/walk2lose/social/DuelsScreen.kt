package com.example.walk2lose.social

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralBright
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DuelsScreen(
    navController: NavController,
    socialViewModel: SocialViewModel = viewModel()
) {
    val windowInfo = rememberAdaptiveWindowInfo()
    val isTwoColumn = windowInfo.widthDp >= 720.dp
    val duels by socialViewModel.duels.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    val myUid = socialViewModel.currentUid.orEmpty()

    var showCreateSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        socialViewModel.startSocialListeners()
    }

    val activeDuels = remember(duels, myUid) {
        duels.filter {
            it.status == "active" && (it.creatorUid == myUid || it.opponentUid == myUid)
        }
    }
    val openDuels = remember(duels, myUid) {
        duels.filter {
            it.status == "open" && (it.opponentUid.isEmpty() || it.opponentUid == myUid || it.creatorUid == myUid)
        }
    }
    val completedDuels = remember(duels) {
        duels.filter { it.status == "completed" }.take(15)
    }

    ResponsiveContentContainer(
        maxWidth = 920.dp,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .displayCutoutPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = windowInfo.horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "EŞ ZAMANLI YARIŞ",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CoralSecondary
                    )
                    Text(
                        text = "Canlı Düellolar",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Hero Duel Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(CoralSecondary, CoralBright)))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Arkadaşınla Aynı Anda Yürü",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Canlı adım çubukları harita üzerinde anlık güncellenir!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Button(
                                onClick = { showCreateSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = CoralSecondary
                                )
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Yeni Düello Oluştur",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Active Duels
            if (activeDuels.isNotEmpty()) {
                item {
                    Text(
                        text = "Aktif Düellolarım",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (isTwoColumn) {
                    items(activeDuels.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            pair.forEach { duel ->
                                Box(modifier = Modifier.weight(1f)) {
                                    ActiveDuelCard(
                                        duel = duel,
                                        myUid = myUid,
                                        onEnterRace = {
                                            navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                        }
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(activeDuels, key = { it.id }) { duel ->
                        ActiveDuelCard(
                            duel = duel,
                            myUid = myUid,
                            onEnterRace = {
                                navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                            }
                        )
                    }
                }
            }

            // Open Challenges
            item {
                Text(
                    text = "Açık Meydan Okumalar",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (openDuels.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "Şu anda açık düello yok. İlk meydan okumayı sen başlat!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else if (isTwoColumn) {
                items(openDuels.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { duel ->
                            Box(modifier = Modifier.weight(1f)) {
                                OpenDuelCard(
                                    duel = duel,
                                    isMine = duel.creatorUid == myUid,
                                    onAction = {
                                        if (duel.creatorUid == myUid) {
                                            navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                        } else {
                                            socialViewModel.acceptDuel(duel.id) {
                                                navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                items(openDuels, key = { it.id }) { duel ->
                    OpenDuelCard(
                        duel = duel,
                        isMine = duel.creatorUid == myUid,
                        onAction = {
                            if (duel.creatorUid == myUid) {
                                navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                            } else {
                                socialViewModel.acceptDuel(duel.id) {
                                    navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                }
                            }
                        }
                    )
                }
            }

            // Completed Duels
            if (completedDuels.isNotEmpty()) {
                item {
                    Text(
                        text = "Tamamlananlar",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(completedDuels, key = { it.id }) { duel ->
                    val winnerName = if (duel.winnerUid == duel.creatorUid) duel.creatorName else duel.opponentName
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${duel.creatorName} vs ${duel.opponentName.ifBlank { "Rakip" }}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Kazanan: ${winnerName.ifBlank { "-" }} • %,d adım".format(duel.targetSteps),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var pickedSteps by rememberSaveable { mutableIntStateOf(3000) }
        var isRoundTrip by rememberSaveable { mutableStateOf(true) }
        var selectedOpponentUid by rememberSaveable { mutableStateOf<String?>(null) }
        val otherWalkers = walkers.filter { it.uid != myUid }
        val selectedOpponent = otherWalkers.find { it.uid == selectedOpponentUid }

        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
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
                Text(
                    text = "Yeni Canlı Düello",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text("Adım Hedefi", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(3000, 6000, 10000).forEach { steps ->
                        FilterChip(
                            selected = pickedSteps == steps,
                            onClick = { pickedSteps = steps },
                            label = { Text("%,d".format(steps)) }
                        )
                    }
                }

                Text("Rota Tipi", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = isRoundTrip,
                        onClick = { isRoundTrip = true },
                        label = { Text("Gidiş-Dönüş") }
                    )
                    FilterChip(
                        selected = !isRoundTrip,
                        onClick = { isRoundTrip = false },
                        label = { Text("Tek Yön") }
                    )
                }

                if (otherWalkers.isNotEmpty()) {
                    Text("Rakip (Opsiyonel)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedOpponentUid == null,
                            onClick = { selectedOpponentUid = null },
                            label = { Text("Açık Lobi") }
                        )
                        otherWalkers.take(6).forEach { walker ->
                            FilterChip(
                                selected = selectedOpponentUid == walker.uid,
                                onClick = { selectedOpponentUid = walker.uid },
                                label = { Text(walker.displayName.substringBefore(" ")) }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val chatRoom = if (selectedOpponent != null) {
                            buildDirectRoomId(myUid, selectedOpponent.uid)
                        } else {
                            SocialViewModel.GLOBAL_LOUNGE_ROOM
                        }
                        showCreateSheet = false
                        socialViewModel.createDuel(
                            targetSteps = pickedSteps,
                            isRoundTrip = isRoundTrip,
                            opponent = selectedOpponent,
                            chatRoomToNotify = chatRoom
                        ) { duelId ->
                            navController.navigate("challenge/$pickedSteps/$isRoundTrip?duelId=$duelId")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Düelloyu Oluştur ve Başla",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun OpenDuelCard(
    duel: DuelChallenge,
    isMine: Boolean,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CoralSecondary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = CoralSecondary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMine) "Senin Davetin" else duel.creatorName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "%,d adım • %s".format(
                        duel.targetSteps,
                        if (duel.isRoundTrip) "Gidiş-Dönüş" else "Tek Yön"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isMine) EmeraldPrimary else CoralSecondary
                )
            ) {
                Text(
                    text = if (isMine) "Başla" else "Kabul Et",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ActiveDuelCard(
    duel: DuelChallenge,
    myUid: String,
    onEnterRace: () -> Unit
) {
    val isCreator = duel.creatorUid == myUid
    val mySteps = if (isCreator) duel.creatorSteps else duel.opponentSteps
    val oppSteps = if (isCreator) duel.opponentSteps else duel.creatorSteps
    val oppName = if (isCreator) duel.opponentName.ifBlank { "Rakip" } else duel.creatorName
    val myProgress = (mySteps.toFloat() / duel.targetSteps.coerceAtLeast(1)).coerceIn(0f, 1f)
    val oppProgress = (oppSteps.toFloat() / duel.targetSteps.coerceAtLeast(1)).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onEnterRace),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.45f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sen vs $oppName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldPrimary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "CANLI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sen", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                    Text("%,d / %,d".format(mySteps, duel.targetSteps), style = MaterialTheme.typography.labelSmall)
                }
                LinearProgressIndicator(
                    progress = { myProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = EmeraldPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(oppName, style = MaterialTheme.typography.labelSmall, color = IndigoTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("%,d / %,d".format(oppSteps, duel.targetSteps), style = MaterialTheme.typography.labelSmall)
                }
                LinearProgressIndicator(
                    progress = { oppProgress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = IndigoTertiary
                )
            }

            Button(
                onClick = onEnterRace,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Yarışa Gir", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
