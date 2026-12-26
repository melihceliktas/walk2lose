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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.StaggeredEntrance
import com.example.walk2lose.ui.components.UserAvatar
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialScreen(
    navController: NavController,
    socialViewModel: SocialViewModel = viewModel()
) {
    val context = LocalContext.current
    val windowInfo = rememberAdaptiveWindowInfo()
    val posts by socialViewModel.posts.collectAsState()
    val walkers by socialViewModel.walkers.collectAsState()
    val walkersByUid = remember(walkers) { walkers.associateBy { it.uid } }
    val myUid = socialViewModel.currentUid.orEmpty()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var offerTarget by remember { mutableStateOf<Triple<PublicProfile, Int, Boolean>?>(null) }
    var isSendingOffer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        socialViewModel.startSocialListeners()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        ResponsiveContentContainer(
            maxWidth = 960.dp,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = windowInfo.horizontalPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TOPLULUK",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Walk2Lose Sosyal",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${walkers.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // Segmented switcher
                    val tabs = listOf("Akış", "Sohbet", "Yürüyüşçüler")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { index, label ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                                onClick = { selectedTab = index },
                                selected = selectedTab == index
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> FeedTab(
                        posts = posts,
                        walkersByUid = walkersByUid,
                        myUid = myUid,
                        isTwoColumn = windowInfo.widthDp >= 720.dp,
                        horizontalPadding = windowInfo.horizontalPadding,
                        onLike = { socialViewModel.toggleLike(it) },
                        onShareCard = { post, avatarBase64 ->
                            ShareCardGenerator.shareWorkoutCard(
                                context = context,
                                title = "Topluluk Yürüyüşü",
                                subtitle = post.caption.ifBlank { "${post.routeMode} Challenge" },
                                steps = post.steps,
                                calories = post.calories,
                                duration = post.duration,
                                distanceKm = post.distanceKm,
                                userName = post.authorName,
                                avatarBase64 = avatarBase64
                            )
                        },
                        onChallengeAuthor = { post ->
                            if (post.authorUid != myUid) {
                                val target = walkersByUid[post.authorUid] ?: PublicProfile(
                                    uid = post.authorUid,
                                    displayName = post.authorName,
                                    initials = post.authorInitials,
                                    photoBase64 = post.authorPhotoBase64
                                )
                                offerTarget = Triple(
                                    target,
                                    post.steps.coerceIn(1500, 10000),
                                    post.routeMode.contains("Dönüş")
                                )
                            } else {
                                navController.navigate("duels")
                            }
                        },
                        onStartChallenge = {
                            navController.navigate("main") {
                                launchSingleTop = true
                            }
                        }
                    )

                    1 -> ChatDirectoryTab(
                        walkers = walkers.filter { it.uid != myUid },
                        horizontalPadding = windowInfo.horizontalPadding,
                        onOpenGlobal = {
                            val title = Uri.encode("Genel Sohbet")
                            navController.navigate("chat/${SocialViewModel.GLOBAL_LOUNGE_ROOM}/$title")
                        },
                        onOpenDirect = { walker ->
                            val roomId = buildDirectRoomId(myUid, walker.uid)
                            val title = Uri.encode(walker.displayName.ifBlank { "Yürüyüşçü" })
                            navController.navigate("chat/$roomId/$title")
                        }
                    )

                    2 -> WalkersLeaderboardTab(
                        walkers = walkers,
                        myUid = myUid,
                        horizontalPadding = windowInfo.horizontalPadding,
                        onChat = { walker ->
                            val roomId = buildDirectRoomId(myUid, walker.uid)
                            val title = Uri.encode(walker.displayName.ifBlank { "Yürüyüşçü" })
                            navController.navigate("chat/$roomId/$title")
                        },
                        onDuel = { walker ->
                            offerTarget = Triple(walker, 3000, true)
                        }
                    )
                }
            }
        }
    }

    val pendingOffer = offerTarget
    if (pendingOffer != null) {
        SendChallengeOfferSheet(
            walkers = walkers,
            myUid = myUid,
            preselectedFriend = pendingOffer.first,
            initialSteps = pendingOffer.second,
            initialRoundTrip = pendingOffer.third,
            isSending = isSendingOffer,
            onDismiss = { offerTarget = null },
            onSendOffer = { opponent, targetSteps, isRoundTrip, shareLocation ->
                isSendingOffer = true
                socialViewModel.sendChallengeOffer(
                    opponent = opponent,
                    targetSteps = targetSteps,
                    isRoundTrip = isRoundTrip,
                    shareLocation = shareLocation,
                    onSent = { duelId ->
                        isSendingOffer = false
                        offerTarget = null
                        Toast.makeText(
                            context,
                            "${opponent.displayName} kişisine teklif gönderildi!",
                            Toast.LENGTH_SHORT
                        ).show()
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
private fun FeedTab(
    posts: List<SocialPost>,
    walkersByUid: Map<String, PublicProfile>,
    myUid: String,
    isTwoColumn: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    onLike: (SocialPost) -> Unit,
    onShareCard: (SocialPost, String) -> Unit,
    onChallengeAuthor: (SocialPost) -> Unit,
    onStartChallenge: () -> Unit
) {
    if (posts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Henüz paylaşılan skor yok",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Bir yürüyüş challenge'ını tamamladıktan sonra doğrulanmış skorunu toplulukla paylaşabilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onStartChallenge, shape = RoundedCornerShape(14.dp)) {
                    Text("Challenge Başlat")
                }
            }
        }
    } else if (isTwoColumn) {
        val rows = remember(posts) { posts.chunked(2) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(rows) { rowIndex, rowPosts ->
                StaggeredEntrance(index = rowIndex.coerceAtMost(5)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        rowPosts.forEach { post ->
                            val avatar = walkersByUid[post.authorUid]?.photoBase64?.takeIf { it.isNotBlank() }
                                ?: post.authorPhotoBase64
                            Box(modifier = Modifier.weight(1f)) {
                                SocialPostCard(
                                    post = post,
                                    avatarBase64 = avatar,
                                    isLiked = post.likedBy.contains(myUid),
                                    isOwnPost = post.authorUid == myUid,
                                    onLike = { onLike(post) },
                                    onShareCard = { onShareCard(post, avatar) },
                                    onChallenge = { onChallengeAuthor(post) }
                                )
                            }
                        }
                        if (rowPosts.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(posts, key = { _, p -> p.id }) { index, post ->
                val avatar = walkersByUid[post.authorUid]?.photoBase64?.takeIf { it.isNotBlank() }
                    ?: post.authorPhotoBase64
                StaggeredEntrance(index = index.coerceAtMost(6)) {
                    SocialPostCard(
                        post = post,
                        avatarBase64 = avatar,
                        isLiked = post.likedBy.contains(myUid),
                        isOwnPost = post.authorUid == myUid,
                        onLike = { onLike(post) },
                        onShareCard = { onShareCard(post, avatar) },
                        onChallenge = { onChallengeAuthor(post) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    avatarBase64: String,
    isLiked: Boolean,
    isOwnPost: Boolean,
    onLike: () -> Unit,
    onShareCard: () -> Unit,
    onChallenge: () -> Unit
) {
    val timeText = remember(post.createdAtMillis) {
        if (post.createdAtMillis <= 0L) "" else {
            SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("tr")).format(Date(post.createdAtMillis))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Author row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    photoBase64 = avatarBase64,
                    initials = post.authorInitials.ifBlank { "W" },
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName.ifBlank { "Yürüyüşçü" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = post.routeMode,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (post.steps > 0 || post.calories > 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PostMiniMetric("%,d".format(post.steps), "Adım", EmeraldPrimary)
                        PostMiniMetric("${post.calories}", "kcal", CoralSecondary)
                        if (post.distanceKm > 0.0) {
                            PostMiniMetric("%.2f".format(post.distanceKm), "km", IndigoTertiary)
                        }
                        if (post.duration.isNotBlank()) {
                            PostMiniMetric(post.duration, "Süre", MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

            // Actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Beğen",
                            tint = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${post.likedBy.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onShareCard) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Paylaş",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isOwnPost && post.steps >= 500) {
                    OutlinedButton(
                        onClick = onChallenge,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = CoralSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Düello Teklif Et",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = CoralSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostMiniMetric(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = color,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ChatDirectoryTab(
    walkers: List<PublicProfile>,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    onOpenGlobal: () -> Unit,
    onOpenDirect: (PublicProfile) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenGlobal),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldBright)))
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Genel Sohbet Odası",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Tüm yürüyüşçülerle sohbet et ve açık düello davetleri gönder",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Birebir Sohbetler",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (walkers.isEmpty()) {
            item {
                Text(
                    text = "Diğer yürüyüşçüler katıldığında buradan birebir mesajlaşabilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(walkers, key = { it.uid }) { walker ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenDirect(walker) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            photoBase64 = walker.photoBase64,
                            initials = walker.initials.ifBlank { "W" },
                            size = 44.dp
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Sohbet",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkersLeaderboardTab(
    walkers: List<PublicProfile>,
    myUid: String,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    onChat: (PublicProfile) -> Unit,
    onDuel: (PublicProfile) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(walkers, key = { _, w -> w.uid }) { index, walker ->
            val rank = index + 1
            val medalColor = when (rank) {
                1 -> Color(0xFFF59E0B)
                2 -> Color(0xFF94A3B8)
                3 -> Color(0xFFD97706)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val isMe = walker.uid == myUid

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (isMe) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isMe) 1.5.dp else 1.dp,
                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = medalColor,
                        modifier = Modifier.width(34.dp)
                    )
                    UserAvatar(
                        photoBase64 = walker.photoBase64,
                        initials = walker.initials.ifBlank { "W" },
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMe) "${walker.displayName} (Sen)" else walker.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "%,d adım • %d kcal".format(walker.totalSteps, walker.totalCalories),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!isMe) {
                        IconButton(onClick = { onChat(walker) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Sohbet",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDuel(walker) }) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Düello",
                                tint = CoralSecondary
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
