package com.example.walk2lose

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.walk2lose.data.AppPreferences
import com.example.walk2lose.ui.components.ResponsiveContentContainer
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralBright
import com.example.walk2lose.ui.theme.CoralSecondary
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import com.example.walk2lose.ui.theme.IndigoBright
import com.example.walk2lose.ui.theme.IndigoTertiary
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val badge: String,
    val title: String,
    val description: String,
    val highlights: List<String>,
    val icon: ImageVector,
    val secondaryIcon: ImageVector?,
    val gradientStart: Color,
    val gradientEnd: Color
)

private val onboardingPages = listOf(
    OnboardingPageData(
        badge = "ADIM 1",
        title = "Adım Hedefi & Rota Tipi",
        description = "Hazır hedeflerden (3.000 / 6.000 / 10.000) seç ya da kendi adım hedefini kaydırıcıyla belirle. Sonra Gidiş-Dönüş döngü veya Tek Yön keşif modunu seç!",
        highlights = listOf("Kişiselleştirilmiş adım boyu", "Gidiş-Dönüş döngü", "Tek Yön keşif"),
        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
        secondaryIcon = null,
        gradientStart = EmeraldPrimary,
        gradientEnd = EmeraldBright
    ),
    OnboardingPageData(
        badge = "ADIM 2",
        title = "3D Harita & Akıllı Rotalar",
        description = "OpenStreetMap tabanlı 3D vektör haritada sinematik rota önizlemesini izle. Hedefler asla binaların içine düşmez — her zaman yürünebilir sokaklara kilitlenir.",
        highlights = listOf("3D binalar & akıcı kamera", "Beğenmezsen Yeni Rota", "Canlı başlangıca dönüş"),
        icon = Icons.Default.Map,
        secondaryIcon = null,
        gradientStart = Color(0xFF007AFF),
        gradientEnd = IndigoBright
    ),
    OnboardingPageData(
        badge = "ADIM 3",
        title = "Sosyal Akış, Sohbet & Canlı Düello",
        description = "Challenge'ını tamamladıktan sonra doğrulanmış skorunu toplulukla paylaş, genel veya birebir sohbet et, arkadaşlarınla aynı anda canlı düelloda yarış!",
        highlights = listOf("Gerçek zamanlı sohbet", "Eş zamanlı düello", "Liderlik tablosu"),
        icon = Icons.Default.Groups,
        secondaryIcon = null,
        gradientStart = CoralSecondary,
        gradientEnd = CoralBright
    ),
    OnboardingPageData(
        badge = "ADIM 4",
        title = "Paylaş & Karanlık Mod",
        description = "Tamamladığın challenge'ları şık Walk2Lose görsel kartlarıyla Instagram, WhatsApp ve X'te paylaş. Gece yürüyüşlerinde Karanlık Mod ve koyu 3D haritayı aç!",
        highlights = listOf("Markalı paylaşım kartları", "Koyu 3D harita teması", "Profilde ısı haritası"),
        icon = Icons.Default.Share,
        secondaryIcon = Icons.Default.DarkMode,
        gradientStart = IndigoTertiary,
        gradientEnd = Color(0xFF7C3AED)
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    navController: NavController,
    fromProfile: Boolean = false
) {
    val windowInfo = rememberAdaptiveWindowInfo()
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()

    fun finishGuide() {
        if (fromProfile) {
            navController.popBackStack()
        } else {
            AppPreferences.setOnboardingCompleted(true)
            val dest = if (FirebaseAuth.getInstance().currentUser != null) "main" else "login"
            navController.navigate(dest) {
                popUpTo("onboarding?fromProfile={fromProfile}") { inclusive = true }
            }
        }
    }

    val currentPage = onboardingPages[pagerState.currentPage]
    val accentColor by animateColorAsState(
        targetValue = currentPage.gradientStart,
        animationSpec = tween(350),
        label = "accent"
    )

    ResponsiveContentContainer(
        maxWidth = 680.dp,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = windowInfo.horizontalPadding,
                    vertical = if (windowInfo.isCompactHeight) 8.dp else 16.dp
                )
        ) {
            // Top Skip bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "NASIL KULLANILIR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                TextButton(onClick = { finishGuide() }) {
                    Text(
                        text = if (fromProfile) "Kapat" else "Atla",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Swipeable pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { index ->
                val page = onboardingPages[index]
                if (windowInfo.isCompactHeight) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OnboardingEmblem(page = page, size = 104.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = page.badge,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = page.gradientStart
                            )
                            Text(
                                text = page.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = page.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                page.highlights.forEach { chip ->
                                    HighlightChip(chip = chip, accent = page.gradientStart)
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        OnboardingEmblem(page = page, size = 172.dp)

                        Spacer(modifier = Modifier.height(28.dp))

                        Text(
                            text = page.badge,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = page.gradientStart
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = page.title,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = page.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            page.highlights.forEach { chip ->
                                HighlightChip(chip = chip, accent = page.gradientStart)
                            }
                        }
                    }
                }
            }

            // Animated page indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (windowInfo.isCompactHeight) 10.dp else 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { i ->
                    val isSelected = i == pagerState.currentPage
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 28.dp else 8.dp,
                        animationSpec = tween(250),
                        label = "indicatorWidth"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) accentColor
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                    )
                }
            }

            // Primary CTA button
            val isLast = pagerState.currentPage == onboardingPages.lastIndex
            Button(
                onClick = {
                    if (isLast) {
                        finishGuide()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (windowInfo.isCompactHeight) 46.dp else 54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text(
                    text = if (isLast) {
                        if (fromProfile) "Harika, Anladım!" else "Başla"
                    } else "İleri",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (!isLast) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun OnboardingEmblem(page: OnboardingPageData, size: Dp) {
    val innerSize = size * 0.75f
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.25f))
            .background(
                Brush.linearGradient(
                    listOf(page.gradientStart, page.gradientEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            if (page.secondaryIcon != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = page.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.27f)
                    )
                    Icon(
                        imageVector = page.secondaryIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.24f)
                    )
                }
            } else {
                Icon(
                    imageVector = page.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.41f)
                )
            }
        }
    }
}

@Composable
private fun HighlightChip(chip: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f)
    ) {
        Text(
            text = chip,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
