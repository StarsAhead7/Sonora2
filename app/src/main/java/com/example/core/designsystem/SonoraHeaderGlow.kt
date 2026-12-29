package com.example.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Edge-to-edge top-left tonal accent glow drawn in perceptual Oklab stops behind
 * main page titles, extending smoothly under the status bar and fading out as the user scrolls.
 */
@Composable
fun SonoraTopLeftGlowBackdrop(
    collapseProgressProvider: () -> Float,
    modifier: Modifier = Modifier,
    headerHeight: Dp = 360.dp
) {
    val tokens = SonoraTheme.tokens
    val glowColor = tokens.headerGlowColor
    val isDark = tokens.isDark

    // Exact spec alpha stops:
    // Light: 0.85 at center, 0.45 at half radius, 0 at edge
    // Dark:  0.90 at center, 0.50 at half radius, 0 at edge
    val colorStops = remember(glowColor, isDark) {
        val centerAlpha = if (isDark) 0.90f else 0.85f
        val midAlpha = if (isDark) 0.50f else 0.45f
        arrayOf(
            0.0f to glowColor.copy(alpha = centerAlpha),
            0.5f to glowColor.copy(alpha = midAlpha),
            1.0f to glowColor.copy(alpha = 0f)
        )
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val glowHeight = maxOf(maxWidth * 0.90f, headerHeight)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(glowHeight)
                .graphicsLayer {
                    val p = collapseProgressProvider().coerceIn(0f, 1f)
                    alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                    translationY = -p * size.height * 0.25f
                }
        ) {
            val radius = size.width * 0.90f
            val center = Offset.Zero
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = colorStops,
                    center = center,
                    radius = radius
                )
            )
        }
    }
}

/**
 * Collapsing left-aligned main page header (40sp weight 900 title, tight letter spacing,
 * tonal color with guaranteed >= 4.5:1 contrast in light and dark modes).
 */
@Composable
fun SonoraMainPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapseProgress: Float = 0f,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val tokens = SonoraTheme.tokens
    val p = collapseProgress.coerceIn(0f, 1f)
    val fontSize = lerp(40.dp, 24.dp, p).value.sp
    val heavyWeight = sonoraHeavyWeight(tokens.themeConfig.fontPreset)
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current
    val verticalGap = with(density) { lerp(14.dp, 4.dp, p) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topInset + 8.dp, start = 20.dp, end = 16.dp, bottom = verticalGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.08f,
                    fontWeight = heavyWeight,
                    letterSpacing = (-1.1 + 0.7 * p).sp
                ),
                color = tokens.headerTitleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        if (!subtitle.isNullOrBlank() && p < 0.85f) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.headerTitleColor.copy(alpha = (0.72f * (1f - p * 1.2f)).coerceIn(0f, 0.72f)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

/**
 * Convenience container placing [SonoraTopLeftGlowBackdrop] edge-to-edge behind screen content.
 */
@Composable
fun SonoraGlowPageFrame(
    collapseProgressProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .sonoraAmbientBackground()
    ) {
        SonoraTopLeftGlowBackdrop(
            collapseProgressProvider = collapseProgressProvider,
            modifier = Modifier.align(Alignment.TopStart)
        )
        content()
    }
}

/**
 * Realistic non-interactive lightbulb-style ambient glow anchored at the top-left corner
 * (no visible bulb shape). Drawn above UI layers and fading naturally to transparent by ~20%
 * of screen height. When [trackKey] changes, holds the previous color for 1 second, turns off
 * smoothly, switches to the new song color, and turns back on like a real lamp changing color.
 */
@Composable
fun SonoraCornerLightBulbOverlay(
    trackKey: Any?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isDark: Boolean = SonoraTheme.tokens.isDark,
    reduceMotion: Boolean = SonoraTheme.tokens.motion.reduceMotion
) {
    var displayedColor by remember { mutableStateOf(accentColor) }
    var lastTrackKey by remember { mutableStateOf(trackKey) }
    val bulbIntensity = remember { Animatable(1f) }

    LaunchedEffect(trackKey, accentColor, reduceMotion) {
        val songChanged = trackKey != null && lastTrackKey != null && trackKey != lastTrackKey
        lastTrackKey = trackKey
        if (reduceMotion) {
            displayedColor = accentColor
            bulbIntensity.snapTo(1f)
            return@LaunchedEffect
        }
        if (songChanged) {
            // Hold the previous color for 1 full second before switching the lamp off & on.
            delay(1000L)
            bulbIntensity.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutLinearInEasing)
            )
            displayedColor = accentColor
            delay(70L)
            bulbIntensity.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = LinearOutSlowInEasing)
            )
        } else if (displayedColor != accentColor) {
            // Subtle first-load / theme-mode color sync without an unnecessary blink.
            displayedColor = accentColor
            if (bulbIntensity.value < 0.99f) {
                bulbIntensity.animateTo(1f, tween(280, easing = LinearOutSlowInEasing))
            }
        }
    }

    val bulbCoreColor = remember(displayedColor, isDark) {
        if (isDark) SonoraColorEngine.toneColor(displayedColor, tone = 78f, chromaScale = 1.15f)
        else SonoraColorEngine.toneColor(displayedColor, tone = 72f, chromaScale = 1.25f)
    }
    val bulbHaloColor = remember(displayedColor, isDark) {
        if (isDark) SonoraColorEngine.toneColor(displayedColor, tone = 48f, chromaScale = 1.25f)
        else SonoraColorEngine.toneColor(displayedColor, tone = 64f, chromaScale = 1.20f)
    }

    val primaryStops = remember(bulbCoreColor, bulbHaloColor, isDark) {
        val coreAlpha = if (isDark) 0.56f else 0.44f
        val innerAlpha = if (isDark) 0.34f else 0.26f
        val midAlpha = if (isDark) 0.14f else 0.11f
        val tailAlpha = if (isDark) 0.04f else 0.03f
        arrayOf(
            0.00f to bulbCoreColor.copy(alpha = coreAlpha),
            0.22f to bulbCoreColor.copy(alpha = innerAlpha),
            0.48f to bulbHaloColor.copy(alpha = midAlpha),
            0.78f to bulbHaloColor.copy(alpha = tailAlpha),
            1.00f to Color.Transparent
        )
    }
    val hotspotStops = remember(bulbCoreColor, isDark) {
        arrayOf(
            0.00f to Color.White.copy(alpha = if (isDark) 0.26f else 0.34f),
            0.38f to bulbCoreColor.copy(alpha = if (isDark) 0.22f else 0.18f),
            1.00f to Color.Transparent
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val lightHeight = maxHeight * 0.26f
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(lightHeight)
                .align(Alignment.TopStart)
                .graphicsLayer {
                    alpha = bulbIntensity.value.coerceIn(0f, 1f)
                }
        ) {
            val outerRadius = maxOf(size.width * 0.72f, size.height * 0.96f)
            val hotspotRadius = outerRadius * 0.32f
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = primaryStops,
                    center = Offset.Zero,
                    radius = outerRadius
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = hotspotStops,
                    center = Offset.Zero,
                    radius = hotspotRadius
                ),
                radius = hotspotRadius,
                center = Offset.Zero
            )
        }
    }
}

/**
 * Retained as a lightweight no-op so no flat shadow band ever cuts across scrolled content.
 * Ambient top-left depth is now rendered by [SonoraCornerLightBulbOverlay].
 */
@Composable
fun SonoraListTopShadow(
    scrollProgressProvider: () -> Float,
    modifier: Modifier = Modifier,
    height: Dp = 0.dp,
    baseColor: Color = SonoraTheme.tokens.flatBackgroundColor,
    accentTint: Color = MaterialTheme.colorScheme.primary
) {
    // Intentionally empty — replaced by SonoraCornerLightBulbOverlay above layers.
}

/**
 * Returns a 0..1 scroll progress provider for [LazyListState].
 */
fun androidx.compose.foundation.lazy.LazyListState.topShadowProgressProvider(
    fadeDistancePx: Float = 64f
): () -> Float = {
    if (firstVisibleItemIndex > 0) 1f
    else (firstVisibleItemScrollOffset / fadeDistancePx.coerceAtLeast(1f)).coerceIn(0f, 1f)
}


