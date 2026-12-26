package com.example.walk2lose.social

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldPrimary

@Composable
fun FriendsTab(
    walkers: List<PublicProfile>,
    friendships: List<Friendship>,
    myUid: String,
    isTwoColumn: Boolean,
    horizontalPadding: Dp,
    onSendRequest: (PublicProfile) -> Unit,
    onAcceptRequest: (Friendship) -> Unit,
    onDeclineOrCancel: (Friendship) -> Unit,
    onRemoveFriend: (Friendship) -> Unit,
    onOpenChat: (PublicProfile) -> Unit,
    onSendDuelOffer: (PublicProfile) -> Unit
) {
    val walkersByUid = remember(walkers) { walkers.associateBy { it.uid } }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingRemoveFriend by remember { mutableStateOf<Pair<Friendship, String>?>(null) }

    val query = searchQuery.trim()

    val incomingRequests = remember(friendships, myUid) {
        friendships.filter { it.status == "pending" && it.addresseeUid == myUid }
    }
    val sentRequests = remember(friendships, myUid) {
        friendships.filter { it.status == "pending" && it.requesterUid == myUid }
    }
    val acceptedFriendships = remember(friendships, myUid, walkersByUid, query) {
        friendships.filter { it.status == "accepted" }.filter { f ->
            if (query.isEmpty()) true else {
                val peerUid = if (f.requesterUid == myUid) f.addresseeUid else f.requesterUid
                val peerName = walkersByUid[peerUid]?.displayName
                    ?: if (f.requesterUid == myUid) f.addresseeName else f.requesterName
                peerName.contains(query, ignoreCase = true)
            }
        }
    }
    val connectedUids = remember(friendships) {
        friendships.flatMap { it.userIds }.toSet()
    }
    val discoverableWalkers = remember(walkers, myUid, connectedUids, query) {
        walkers.filter { it.uid != myUid && it.uid !in connectedUids }.filter {
            query.isEmpty() || it.displayName.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("İsimle kullanıcı ara ve arkadaş ekle...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section 1: Incoming Friend Requests
        if (incomingRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Gelen İstekler (${incomingRequests.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CoralSecondary
                )
            }
            items(incomingRequests, key = { it.id }) { req ->
                val senderProfile = walkersByUid[req.requesterUid]
                val senderName = senderProfile?.displayName?.ifBlank { req.requesterName } ?: req.requesterName
                val senderInitials = senderProfile?.initials?.ifBlank { senderName.take(1).uppercase() }
                    ?: senderName.take(1).uppercase()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, CoralSecondary.copy(alpha = 0.55f)),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    text = senderName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (senderProfile != null) {
                                        "%,d toplam adım".format(senderProfile.totalSteps)
                                    } else {
                                        "Seni arkadaş olarak eklemek istiyor"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onDeclineOrCancel(req) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Reddet", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onAcceptRequest(req) },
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
        }

        // Section 2: Accepted Friends
        item {
            Text(
                text = "Arkadaşlarım (${acceptedFriendships.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (acceptedFriendships.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = if (query.isNotEmpty()) {
                            "Aramanla eşleşen arkadaş bulunamadı."
                        } else {
                            "Henüz arkadaşın yok. Aşağıdaki yürüyüşçülere arkadaşlık isteği göndererek özel sohbet ve canlı düello başlatabilirsin!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (isTwoColumn) {
            items(acceptedFriendships.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { f ->
                        val peerUid = if (f.requesterUid == myUid) f.addresseeUid else f.requesterUid
                        val fallbackName = if (f.requesterUid == myUid) f.addresseeName else f.requesterName
                        val profile = walkersByUid[peerUid] ?: PublicProfile(
                            uid = peerUid,
                            displayName = fallbackName,
                            initials = fallbackName.take(1).uppercase()
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            FriendCard(
                                profile = profile,
                                onChat = { onOpenChat(profile) },
                                onDuel = { onSendDuelOffer(profile) },
                                onRemove = { pendingRemoveFriend = f to profile.displayName }
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(acceptedFriendships, key = { it.id }) { f ->
                val peerUid = if (f.requesterUid == myUid) f.addresseeUid else f.requesterUid
                val fallbackName = if (f.requesterUid == myUid) f.addresseeName else f.requesterName
                val profile = walkersByUid[peerUid] ?: PublicProfile(
                    uid = peerUid,
                    displayName = fallbackName,
                    initials = fallbackName.take(1).uppercase()
                )
                FriendCard(
                    profile = profile,
                    onChat = { onOpenChat(profile) },
                    onDuel = { onSendDuelOffer(profile) },
                    onRemove = { pendingRemoveFriend = f to profile.displayName }
                )
            }
        }

        // Section 3: Sent Friend Requests
        if (sentRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Gönderilen İstekler (${sentRequests.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(sentRequests, key = { it.id }) { req ->
                val targetProfile = walkersByUid[req.addresseeUid]
                val targetName = targetProfile?.displayName?.ifBlank { req.addresseeName } ?: req.addresseeName
                val targetInitials = targetProfile?.initials?.ifBlank { targetName.take(1).uppercase() }
                    ?: targetName.take(1).uppercase()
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
                        UserAvatar(
                            photoBase64 = targetProfile?.photoBase64.orEmpty(),
                            initials = targetInitials,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = targetName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = null,
                                    tint = CoralSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Yanıt Bekleniyor",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralSecondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onDeclineOrCancel(req) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("İptal Et", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Section 4: Discover Walkers / Add Friends
        item {
            Text(
                text = "Arkadaş Ekle / Yürüyüşçüleri Keşfet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (discoverableWalkers.isEmpty()) {
            item {
                Text(
                    text = if (query.isNotEmpty()) {
                        "\"$query\" ile eşleşen yeni kullanıcı bulunamadı."
                    } else {
                        "Şu anda ekleyebileceğin yeni bir yürüyüşçü görünmüyor."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else if (isTwoColumn) {
            items(discoverableWalkers.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { walker ->
                        Box(modifier = Modifier.weight(1f)) {
                            DiscoverWalkerCard(
                                walker = walker,
                                onAddFriend = { onSendRequest(walker) }
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(discoverableWalkers, key = { it.uid }) { walker ->
                DiscoverWalkerCard(
                    walker = walker,
                    onAddFriend = { onSendRequest(walker) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    val toRemove = pendingRemoveFriend
    if (toRemove != null) {
        AlertDialog(
            onDismissRequest = { pendingRemoveFriend = null },
            title = { Text("Arkadaşlıktan Çıkar?") },
            text = { Text("${toRemove.second} kişisini arkadaş listenden çıkarmak istediğine emin misin?") },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveFriend(toRemove.first)
                        pendingRemoveFriend = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Çıkar")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveFriend = null }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun FriendCard(
    profile: PublicProfile,
    onChat: () -> Unit,
    onDuel: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                photoBase64 = profile.photoBase64,
                initials = profile.initials.ifBlank { profile.displayName.take(1).uppercase() },
                size = 44.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "%,d adım • %d kcal".format(profile.totalSteps, profile.totalCalories),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onChat) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = "Özel Sohbet",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDuel) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Düello Teklif Et",
                    tint = CoralSecondary
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.PersonRemove,
                    contentDescription = "Arkadaşlıktan Çıkar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DiscoverWalkerCard(
    walker: PublicProfile,
    onAddFriend: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                photoBase64 = walker.photoBase64,
                initials = walker.initials.ifBlank { "W" },
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = walker.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "%,d toplam adım".format(walker.totalSteps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAddFriend,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Ekle",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}
