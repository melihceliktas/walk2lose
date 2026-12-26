package com.example.walk2lose.social

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralBright
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary

@Composable
fun DuelsScreen(
    navController: NavController,
    socialViewModel: SocialViewModel = viewModel()
) {
    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val isTwoColumn = windowInfo.widthDp >= 720.dp
    val duels by socialViewModel.duels.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    val friendships by socialViewModel.friendships.collectAsState()
    val walkersByUid = remember(walkers) { walkers.associateBy { it.uid } }
    val myUid = socialViewModel.currentUid.orEmpty()
    val acceptedFriends = remember(friendships, myUid, walkersByUid) {
        friendships.filter { it.status == "accepted" }.map { f ->
            val peerUid = if (f.requesterUid == myUid) f.addresseeUid else f.requesterUid
            val fallbackName = if (f.requesterUid == myUid) f.addresseeName else f.requesterName
            walkersByUid[peerUid] ?: PublicProfile(
                uid = peerUid,
                displayName = fallbackName,
                initials = fallbackName.take(1).uppercase()
            )
        }
    }

    var showOfferSheet by remember { mutableStateOf(false) }
    var preselectedFriend by remember { mutableStateOf<PublicProfile?>(null) }
    var isSendingOffer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        socialViewModel.startSocialListeners()
    }

    val incomingOffers = remember(duels, myUid) {
        duels.filter { it.status == "pending" && it.opponentUid == myUid }
    }
    val activeDuels = remember(duels, myUid) {
        duels.filter {
            it.status == "active" && (it.creatorUid == myUid || it.opponentUid == myUid)
        }
    }
    val sentOffers = remember(duels, myUid) {
        duels.filter { it.status == "pending" && it.creatorUid == myUid }
    }
    val completedDuels = remember(duels, myUid) {
        duels.filter {
            it.status == "completed" && (it.creatorUid == myUid || it.opponentUid == myUid)
        }.take(15)
    }

    fun openPrivateChat(peerUid: String, peerName: String) {
        if (peerUid.isBlank()) return
        val roomId = buildDirectRoomId(myUid, peerUid)
        navController.navigate("chat/$roomId/${Uri.encode(peerName.ifBlank { "Arkadaş" })}")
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

            // Hero Duel Offer Banner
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
                                        text = "Arkadaşına Teklif Gönder",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Arkadaşın kabul edince canlı harita, konum paylaşımı ve yarış aynı anda başlar!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    preselectedFriend = null
                                    showOfferSheet = true
                                },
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
                                    text = "Challenge Teklifi Gönder",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // 1. Incoming Offers (requires explicit accept)
            if (incomingOffers.isNotEmpty()) {
                item {
                    Text(
                        text = "Gelen Teklifler (${incomingOffers.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (isTwoColumn) {
                    items(incomingOffers.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            pair.forEach { duel ->
                                Box(modifier = Modifier.weight(1f)) {
                                    IncomingOfferCard(
                                        duel = duel,
                                        senderProfile = walkersByUid[duel.creatorUid],
                                        onAccept = {
                                            socialViewModel.acceptDuel(
                                                duelId = duel.id,
                                                onAccepted = {
                                                    navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                                },
                                                onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                            )
                                        },
                                        onDecline = {
                                            socialViewModel.declineDuel(duel.id) {
                                                Toast.makeText(context, "Teklif reddedildi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onChat = { openPrivateChat(duel.creatorUid, duel.creatorName) }
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(incomingOffers, key = { it.id }) { duel ->
                        IncomingOfferCard(
                            duel = duel,
                            senderProfile = walkersByUid[duel.creatorUid],
                            onAccept = {
                                socialViewModel.acceptDuel(
                                    duelId = duel.id,
                                    onAccepted = {
                                        navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                    },
                                    onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                )
                            },
                            onDecline = {
                                socialViewModel.declineDuel(duel.id) {
                                    Toast.makeText(context, "Teklif reddedildi.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onChat = { openPrivateChat(duel.creatorUid, duel.creatorName) }
                        )
                    }
                }
            }

            // 2. Active Live Duels
            if (activeDuels.isNotEmpty()) {
                item {
                    Text(
                        text = "Aktif Canlı Düellolar",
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
                                val peerUid = if (duel.creatorUid == myUid) duel.opponentUid else duel.creatorUid
                                val peerName = if (duel.creatorUid == myUid) duel.opponentName else duel.creatorName
                                Box(modifier = Modifier.weight(1f)) {
                                    ActiveDuelCard(
                                        duel = duel,
                                        myUid = myUid,
                                        peerProfile = walkersByUid[peerUid],
                                        onEnterRace = {
                                            navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                                        },
                                        onCancel = {
                                            socialViewModel.cancelDuel(duel.id) {
                                                Toast.makeText(context, "Düello iptal edildi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onChat = { openPrivateChat(peerUid, peerName) }
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(activeDuels, key = { it.id }) { duel ->
                        val peerUid = if (duel.creatorUid == myUid) duel.opponentUid else duel.creatorUid
                        val peerName = if (duel.creatorUid == myUid) duel.opponentName else duel.creatorName
                        ActiveDuelCard(
                            duel = duel,
                            myUid = myUid,
                            peerProfile = walkersByUid[peerUid],
                            onEnterRace = {
                                navController.navigate("challenge/${duel.targetSteps}/${duel.isRoundTrip}?duelId=${duel.id}")
                            },
                            onCancel = {
                                socialViewModel.cancelDuel(duel.id) {
                                    Toast.makeText(context, "Düello iptal edildi.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onChat = { openPrivateChat(peerUid, peerName) }
                        )
                    }
                }
            }

            // 3. Sent Offers (Awaiting Friend Approval — NO auto-start!)
            item {
                Text(
                    text = "Gönderilen Teklifler (Onay Bekleniyor)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (sentOffers.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "Şu anda onay bekleyen teklifin yok. Yukarıdan bir arkadaşına challenge teklifi gönder!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else if (isTwoColumn) {
                items(sentOffers.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { duel ->
                            Box(modifier = Modifier.weight(1f)) {
                                SentOfferCard(
                                    duel = duel,
                                    opponentProfile = walkersByUid[duel.opponentUid],
                                    onOpenLobby = { navController.navigate("duel_lobby/${duel.id}") },
                                    onCancel = {
                                        socialViewModel.cancelDuel(duel.id) {
                                            Toast.makeText(context, "Teklif iptal edildi.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onChat = { openPrivateChat(duel.opponentUid, duel.opponentName) }
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                items(sentOffers, key = { it.id }) { duel ->
                    SentOfferCard(
                        duel = duel,
                        opponentProfile = walkersByUid[duel.opponentUid],
                        onOpenLobby = { navController.navigate("duel_lobby/${duel.id}") },
                        onCancel = {
                            socialViewModel.cancelDuel(duel.id) {
                                Toast.makeText(context, "Teklif iptal edildi.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onChat = { openPrivateChat(duel.opponentUid, duel.opponentName) }
                    )
                }
            }

            // 4. Completed Duels + Rematch Offer
            if (completedDuels.isNotEmpty()) {
                item {
                    Text(
                        text = "Tamamlananlar",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(completedDuels, key = { it.id }) { duel ->
                    val isCreator = duel.creatorUid == myUid
                    val isWinner = duel.winnerUid == myUid
                    val winnerName = if (duel.winnerUid == duel.creatorUid) duel.creatorName else duel.opponentName
                    val peerUid = if (isCreator) duel.opponentUid else duel.creatorUid
                    val peerName = if (isCreator) duel.opponentName.ifBlank { "Rakip" } else duel.creatorName.ifBlank { "Rakip" }
                    val mySteps = if (isCreator) duel.creatorSteps else duel.opponentSteps
                    val oppSteps = if (isCreator) duel.opponentSteps else duel.creatorSteps
                    val myCal = if (isCreator) duel.creatorCalories else duel.opponentCalories
                    val myDurSec = if (isCreator) duel.creatorDurationSec else duel.opponentDurationSec
                    val myDurText = String.format("%02d:%02d", myDurSec / 60, myDurSec % 60)
                    val maxSteps = maxOf(duel.targetSteps, mySteps, oppSteps, 1)
                    val peerProfile = walkersByUid[peerUid] ?: PublicProfile(
                        uid = peerUid,
                        displayName = peerName,
                        initials = peerName.take(1).uppercase()
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                navController.navigate("finish/$mySteps/$myCal/$myDurText?duelId=${duel.id}")
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isWinner) Color(0xFFF59E0B).copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (isWinner) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sen vs $peerName",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isWinner) "Tebrikler, Kazandın! 🏆"
                                        else "Kazanan: ${winnerName.ifBlank { peerName }}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isWinner) EmeraldPrimary else CoralSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isWinner) EmeraldPrimary.copy(alpha = 0.14f) else CoralSecondary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isWinner) "GALİBİYET" else "TAMAMLANDI",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isWinner) EmeraldPrimary else CoralSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Compact head-to-head comparison bars
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Sen",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldPrimary,
                                        modifier = Modifier.width(44.dp),
                                        maxLines = 1
                                    )
                                    LinearProgressIndicator(
                                        progress = { (mySteps.toFloat() / maxSteps).coerceIn(0f, 1f) },
                                        modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)),
                                        color = EmeraldPrimary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        drawStopIndicator = {}
                                    )
                                    Text(
                                        text = "%,d".format(mySteps),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.width(44.dp),
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = peerName.substringBefore(" ").take(7),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CoralSecondary,
                                        modifier = Modifier.width(44.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    LinearProgressIndicator(
                                        progress = { (oppSteps.toFloat() / maxSteps).coerceIn(0f, 1f) },
                                        modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp)),
                                        color = CoralSecondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        drawStopIndicator = {}
                                    )
                                    Text(
                                        text = "%,d".format(oppSteps),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.width(44.dp),
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        navController.navigate("finish/$mySteps/$myCal/$myDurText?duelId=${duel.id}")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Karşılaştır", style = MaterialTheme.typography.labelMedium)
                                }
                                if (peerUid.isNotBlank() && peerUid != myUid) {
                                    Button(
                                        onClick = {
                                            preselectedFriend = peerProfile
                                            showOfferSheet = true
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                    ) {
                                        Text("Rövanş", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showOfferSheet) {
        SendChallengeOfferSheet(
            friends = acceptedFriends,
            myUid = myUid,
            preselectedFriend = preselectedFriend,
            isSending = isSendingOffer,
            onAddFriendsClick = {
                showOfferSheet = false
                preselectedFriend = null
                navController.navigate("social?tab=1")
            },
            onDismiss = {
                showOfferSheet = false
                preselectedFriend = null
            },
            onSendOffer = { opponent, targetSteps, isRoundTrip, shareLocation ->
                isSendingOffer = true
                socialViewModel.sendChallengeOffer(
                    opponent = opponent,
                    targetSteps = targetSteps,
                    isRoundTrip = isRoundTrip,
                    shareLocation = shareLocation,
                    onSent = { duelId ->
                        isSendingOffer = false
                        showOfferSheet = false
                        preselectedFriend = null
                        Toast.makeText(context, "Teklif gönderildi! Onay bekleniyor.", Toast.LENGTH_SHORT).show()
                        navController.navigate("duel_lobby/$duelId")
                    },
                    onError = { msg ->
                        isSendingOffer = false
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        )
    }
}

@Composable
private fun IncomingOfferCard(
    duel: DuelChallenge,
    senderProfile: PublicProfile?,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onChat: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, CoralSecondary.copy(alpha = 0.65f)),
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    photoBase64 = senderProfile?.photoBase64.orEmpty(),
                    initials = senderProfile?.initials?.ifBlank { duel.creatorName.take(1).uppercase() }
                        ?: duel.creatorName.take(1).uppercase(),
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = duel.creatorName,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onChat) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Özel Sohbet",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (duel.shareLocation) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldPrimary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Canlı Konum Paylaşımı Açık",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Reddet", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Kabul Et", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SentOfferCard(
    duel: DuelChallenge,
    opponentProfile: PublicProfile?,
    onOpenLobby: () -> Unit,
    onCancel: () -> Unit,
    onChat: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenLobby),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    photoBase64 = opponentProfile?.photoBase64.orEmpty(),
                    initials = opponentProfile?.initials?.ifBlank { duel.opponentName.take(1).uppercase() }
                        ?: duel.opponentName.take(1).uppercase(),
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = duel.opponentName.ifBlank { "Arkadaş" },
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onChat) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Özel Sohbet",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CoralSecondary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = null,
                        tint = CoralSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Onay Bekleniyor",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CoralSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("İptal Et", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onOpenLobby,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary)
                ) {
                    Text("Bekleme Odası", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ActiveDuelCard(
    duel: DuelChallenge,
    myUid: String,
    peerProfile: PublicProfile?,
    onEnterRace: () -> Unit,
    onCancel: () -> Unit,
    onChat: () -> Unit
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    photoBase64 = peerProfile?.photoBase64.orEmpty(),
                    initials = peerProfile?.initials?.ifBlank { oppName.take(1).uppercase() }
                        ?: oppName.take(1).uppercase(),
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sen vs $oppName",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (duel.shareLocation) {
                        Text(
                            text = "Canlı konum aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                    }
                }
                IconButton(onClick = onChat) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Özel Sohbet",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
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
                    color = EmeraldPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {}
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
                    color = IndigoTertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {}
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("İptal Et", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                }
                Button(
                    onClick = onEnterRace,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Haritaya Gir", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
