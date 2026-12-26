package com.example.walk2lose.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.walk2lose.data.ProfilePhotoHelper
import com.example.walk2lose.ui.theme.EmeraldBright
import com.example.walk2lose.ui.theme.EmeraldPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Custom animated Walk2Lose brand emblem featuring an emerald rounded badge,
 * winding stylized "W" walking trail, springing coral destination pin, and
 * soft pulsing destination halo.
 */
@Composable
fun Walk2LoseAnimatedLogo(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    animate: Boolean = true
) {
    val trailProgress = remember { Animatable(if (animate) 0f else 1f) }
    val pinScale = remember { Animatable(if (animate) 0f else 1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "logoPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    LaunchedEffect(animate) {
        if (animate) {
            launch {
                trailProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(450)
                pinScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        } else {
            trailProgress.snapTo(1f)
            pinScale.snapTo(1f)
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Rounded emerald gradient background
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF10B981)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            cornerRadius = CornerRadius(w * 0.27f, h * 0.27f)
        )

        // Subtle inner diagonal sheen
        val sheenPath = Path().apply {
            moveTo(0f, h * 0.27f)
            lineTo(w * 0.65f, 0f)
            lineTo(w * 0.28f, h)
            lineTo(0f, h)
            close()
        }
        drawPath(sheenPath, color = Color.White.copy(alpha = 0.08f))

        // Winding "W" trail path
        val fullTrail = Path().apply {
            moveTo(w * 0.21f, h * 0.42f)
            cubicTo(w * 0.25f, h * 0.72f, w * 0.33f, h * 0.76f, w * 0.39f, h * 0.56f)
            cubicTo(w * 0.44f, h * 0.41f, w * 0.49f, h * 0.41f, w * 0.53f, h * 0.56f)
            cubicTo(w * 0.57f, h * 0.72f, w * 0.66f, h * 0.71f, w * 0.72f, h * 0.46f)
        }
        val pathMeasure = PathMeasure().apply { setPath(fullTrail, false) }
        val animatedTrail = Path()
        pathMeasure.getSegment(0f, pathMeasure.length * trailProgress.value, animatedTrail, true)

        drawPath(
            path = animatedTrail,
            color = Color.White,
            style = Stroke(
                width = w * 0.075f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Start point dot
        if (trailProgress.value > 0.02f) {
            drawCircle(
                color = Color(0xFFA7F3D0),
                radius = w * 0.048f,
                center = Offset(w * 0.21f, h * 0.42f)
            )
        }

        // Destination pin with pulsing halo
        val pinCenter = Offset(w * 0.72f, h * 0.32f)
        val pinBottomY = h * 0.48f
        if (pinScale.value > 0.05f) {
            if (animate) {
                drawCircle(
                    color = Color(0xFFFB923C).copy(alpha = (1f - pulse) * 0.42f),
                    radius = w * (0.11f + pulse * 0.14f),
                    center = pinCenter
                )
            }
            withTransform({
                scale(pinScale.value, pinScale.value, pivot = Offset(pinCenter.x, pinBottomY))
            }) {
                val pinPath = Path().apply {
                    val r = w * 0.125f
                    moveTo(pinCenter.x, pinBottomY)
                    cubicTo(
                        pinCenter.x - r * 1.15f, pinBottomY - r * 0.75f,
                        pinCenter.x - r * 1.1f, pinCenter.y - r * 0.9f,
                        pinCenter.x, pinCenter.y - r
                    )
                    cubicTo(
                        pinCenter.x + r * 1.1f, pinCenter.y - r * 0.9f,
                        pinCenter.x + r * 1.15f, pinBottomY - r * 0.75f,
                        pinCenter.x, pinBottomY
                    )
                    close()
                }
                drawPath(
                    path = pinPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFB923C), Color(0xFFEA580C)),
                        startY = pinCenter.y - w * 0.125f,
                        endY = pinBottomY
                    )
                )
                drawCircle(
                    color = Color.White,
                    radius = w * 0.05f,
                    center = Offset(pinCenter.x, pinCenter.y + w * 0.005f)
                )
            }
        }
    }
}

/**
 * Reusable staggered entrance animation for smooth page-entry choreography.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 65L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(320)) +
            slideInVertically(
                animationSpec = tween(360, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 6 }
            )
    ) {
        content()
    }
}

/**
 * Reusable circular user avatar that renders an optional Base64 profile picture
 * and falls back cleanly to an emerald gradient initials badge.
 */
@Composable
fun UserAvatar(
    photoBase64: String,
    initials: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "Profil Fotoğrafı",
    onClick: (() -> Unit)? = null
) {
    val imageBitmap = remember(photoBase64) {
        ProfilePhotoHelper.decodeAvatarImageBitmap(photoBase64)
    }
    val label = initials.ifBlank { "W" }.take(2).uppercase()
    val fontSize = (size.value * 0.36f).coerceIn(12f, 34f).sp

    val baseModifier = modifier
        .size(size)
        .clip(CircleShape)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    if (imageBitmap != null) {
        Box(
            modifier = baseModifier
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Box(
            modifier = baseModifier
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldBright))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}
