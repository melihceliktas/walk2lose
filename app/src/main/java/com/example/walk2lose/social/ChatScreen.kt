package com.example.walk2lose.social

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    roomId: String,
    roomTitle: String,
    navController: NavController,
    socialViewModel: SocialViewModel = viewModel()
) {
    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val messages by socialViewModel.messages.collectAsState()
    val duels by socialViewModel.duels.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    val friendships by socialViewModel.friendships.collectAsState()
    val walkersByUid = remember(walkers) { walkers.associateBy { it.uid } }
    val myUid = socialViewModel.currentUid.orEmpty()
    val acceptedFriends = remember(friendships, myUid, walkersByUid) {
        friendships.filter { it.status == "accepted" }.map { f ->
            val peerId = if (f.requesterUid == myUid) f.addresseeUid else f.requesterUid
            val fallbackName = if (f.requesterUid == myUid) f.addresseeName else f.requesterName
            walkersByUid[peerId] ?: PublicProfile(
                uid = peerId,
                displayName = fallbackName,
                initials = fallbackName.take(1).uppercase()
            )
        }
    }

    val peerUid = remember(roomId, myUid) { extractPeerUidFromDirectRoom(roomId, myUid) }
    val peerProfile = remember(walkers, peerUid) { peerUid?.let { uid -> walkers.find { it.uid == uid } } }
    val activeDuelWithPeer = remember(duels, myUid, peerUid) {
        if (peerUid == null) null else duels.firstOrNull {
            it.status == "active" &&
                ((it.creatorUid == myUid && it.opponentUid == peerUid) ||
                    (it.creatorUid == peerUid && it.opponentUid == myUid))
        }
    }

    var inputText by rememberSaveable { mutableStateOf("") }
    var showOfferSheet by remember { mutableStateOf(false) }
    var isSendingOffer by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val bubbleMaxWidth = (windowInfo.widthDp * 0.78f).coerceIn(220.dp, 460.dp)

    DisposableEffect(roomId) {
        socialViewModel.startChatListener(roomId)
        onDispose { socialViewModel.stopChatListener() }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (peerProfile != null) {
                            UserAvatar(
                                photoBase64 = peerProfile.photoBase64,
                                initials = peerProfile.initials.ifBlank { roomTitle.take(1).uppercase() },
                                size = 32.dp
                            )
                        }
                        Text(
                            text = roomTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    IconButton(onClick = { showOfferSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Challenge Teklifi Gönder",
                            tint = CoralSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .displayCutoutPadding()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Sticky banner when a live duel with this friend is active
            if (activeDuelWithPeer != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            navController.navigate(
                                "challenge/${activeDuelWithPeer.targetSteps}/${activeDuelWithPeer.isRoundTrip}?duelId=${activeDuelWithPeer.id}"
                            )
                        },
                    color = EmeraldPrimary
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Canlı Düello Aktif • Haritaya Dön",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            ResponsiveContentContainer(
                maxWidth = 760.dp,
                modifier = Modifier.weight(1f)
            ) {
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "İlk mesajı yaz veya sağ üstteki ⚡ butonuyla canlı düello teklifi gönder!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            horizontal = windowInfo.horizontalPadding,
                            vertical = 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isMe = msg.senderUid == myUid
                            if (msg.type == "duel_invite" && msg.duelId.isNotBlank()) {
                                val linkedDuel = duels.find { it.id == msg.duelId }
                                DuelInviteBubble(
                                    message = msg,
                                    linkedDuel = linkedDuel,
                                    isMe = isMe,
                                    maxWidth = bubbleMaxWidth,
                                    onAccept = {
                                        socialViewModel.acceptDuel(
                                            duelId = msg.duelId,
                                            onAccepted = {
                                                val steps = linkedDuel?.targetSteps ?: msg.targetSteps.coerceAtLeast(1000)
                                                val roundTrip = linkedDuel?.isRoundTrip ?: true
                                                navController.navigate("challenge/$steps/$roundTrip?duelId=${msg.duelId}")
                                            },
                                            onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                        )
                                    },
                                    onDecline = {
                                        socialViewModel.declineDuel(msg.duelId) {
                                            Toast.makeText(context, "Teklif reddedildi.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onCancel = {
                                        socialViewModel.cancelDuel(msg.duelId) {
                                            Toast.makeText(context, "Teklif iptal edildi.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onOpenLobby = {
                                        navController.navigate("duel_lobby/${msg.duelId}")
                                    },
                                    onEnterRace = {
                                        val steps = linkedDuel?.targetSteps ?: msg.targetSteps.coerceAtLeast(1000)
                                        val roundTrip = linkedDuel?.isRoundTrip ?: true
                                        navController.navigate("challenge/$steps/$roundTrip?duelId=${msg.duelId}")
                                    }
                                )
                            } else {
                                ChatBubble(message = msg, isMe = isMe, maxWidth = bubbleMaxWidth)
                            }
                        }
                    }
                }
            }

            // Input bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                ResponsiveContentContainer(maxWidth = 760.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it.take(500) },
                            placeholder = { Text("Mesaj yaz...") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            IconButton(
                                onClick = {
                                    if (inputText.isNotBlank()) {
                                        socialViewModel.sendChatMessage(roomId, inputText)
                                        inputText = ""
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Gönder",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOfferSheet) {
        SendChallengeOfferSheet(
            friends = acceptedFriends,
            myUid = myUid,
            preselectedFriend = peerProfile,
            isSending = isSendingOffer,
            onAddFriendsClick = {
                showOfferSheet = false
                navController.navigate("social?tab=1")
            },
            onDismiss = { showOfferSheet = false },
            onSendOffer = { opponent, targetSteps, isRoundTrip, shareLocation ->
                isSendingOffer = true
                socialViewModel.sendChallengeOffer(
                    opponent = opponent,
                    targetSteps = targetSteps,
                    isRoundTrip = isRoundTrip,
                    shareLocation = shareLocation,
                    onSent = { _ ->
                        isSendingOffer = false
                        showOfferSheet = false
                        Toast.makeText(context, "Teklif sohbete gönderildi!", Toast.LENGTH_SHORT).show()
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
private fun ChatBubble(message: ChatMessage, isMe: Boolean, maxWidth: Dp) {
    val timeText = remember(message.createdAtMillis) {
        if (message.createdAtMillis <= 0L) "" else {
            SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr")).format(Date(message.createdAtMillis))
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = maxWidth),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMe) 18.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 18.dp
            ),
            color = if (isMe) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isMe) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMe) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun DuelInviteBubble(
    message: ChatMessage,
    linkedDuel: DuelChallenge?,
    isMe: Boolean,
    maxWidth: Dp,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onCancel: () -> Unit,
    onOpenLobby: () -> Unit,
    onEnterRace: () -> Unit
) {
    val status = linkedDuel?.status ?: "pending"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = maxWidth),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.5.dp,
                color = when (status) {
                    "active" -> EmeraldPrimary.copy(alpha = 0.7f)
                    "pending" -> CoralSecondary.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                }
            ),
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (status == "pending" && isMe) Icons.Default.HourglassTop else Icons.Default.Bolt,
                        contentDescription = null,
                        tint = if (status == "active") EmeraldPrimary else CoralSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (status) {
                            "active" -> "CANLI DÜELLO AKTİF"
                            "declined" -> "TEKLİF REDDEDİLDİ"
                            "cancelled" -> "TEKLİF İPTAL EDİLDİ"
                            "completed" -> "DÜELLO TAMAMLANDI"
                            else -> if (isMe) "ONAY BEKLENİYOR" else "CANLI DÜELLO TEKLİFİ"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = when (status) {
                            "active" -> EmeraldPrimary
                            "pending" -> CoralSecondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                when (status) {
                    "pending" -> {
                        if (isMe) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCancel,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("İptal", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = onOpenLobby,
                                    modifier = Modifier.weight(1.3f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Bekleme Odası", color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDecline,
                                    modifier = Modifier.weight(0.9f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Reddet", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = onAccept,
                                    modifier = Modifier.weight(1.4f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Kabul Et & Başla", color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                                }
                            }
                        }
                    }

                    "active" -> {
                        Button(
                            onClick = onEnterRace,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text(
                                text = "Yarışa Gir",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
