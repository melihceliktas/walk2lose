package com.example.walk2lose.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

enum class WindowHeightClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

data class AdaptiveWindowInfo(
    val widthDp: Dp,
    val heightDp: Dp,
    val widthClass: WindowWidthClass,
    val heightClass: WindowHeightClass
) {
    val isCompactWidth: Boolean get() = widthClass == WindowWidthClass.COMPACT
    val isMediumOrLargerWidth: Boolean get() = widthClass != WindowWidthClass.COMPACT
    val isExpandedWidth: Boolean get() = widthClass == WindowWidthClass.EXPANDED
    val isCompactHeight: Boolean get() = heightClass == WindowHeightClass.COMPACT
    val useNavigationRail: Boolean get() = widthClass != WindowWidthClass.COMPACT
    val isNarrowPhone: Boolean get() = widthDp < 360.dp
    val horizontalPadding: Dp
        get() = when {
            widthDp < 360.dp -> 16.dp
            widthDp < 600.dp -> 20.dp
            widthDp < 840.dp -> 24.dp
            else -> 32.dp
        }
}

@Composable
fun rememberAdaptiveWindowInfo(): AdaptiveWindowInfo {
    val config = LocalConfiguration.current
    val widthDp = config.screenWidthDp.dp
    val heightDp = config.screenHeightDp.dp
    val widthClass = when {
        widthDp < 600.dp -> WindowWidthClass.COMPACT
        widthDp < 840.dp -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.EXPANDED
    }
    val heightClass = when {
        heightDp < 480.dp -> WindowHeightClass.COMPACT
        heightDp < 900.dp -> WindowHeightClass.MEDIUM
        else -> WindowHeightClass.EXPANDED
    }
    return AdaptiveWindowInfo(
        widthDp = widthDp,
        heightDp = heightDp,
        widthClass = widthClass,
        heightClass = heightClass
    )
}

@Composable
fun ResponsiveContentContainer(
    maxWidth: Dp = 680.dp,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = contentAlignment
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
