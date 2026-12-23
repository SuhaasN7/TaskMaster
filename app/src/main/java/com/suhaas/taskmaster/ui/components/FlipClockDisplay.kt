package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.ui.theme.GoogleSansFontFamily

/**
 * Splits a formatted timer string like "25:00", "120:05", or "1:04:09" into
 * colon-separated digit groups for split-flap rendering.
 */
internal fun splitFlipClockGroups(formatted: String): List<String> =
    formatted.split(":").filter { it.isNotEmpty() }

/**
 * Vintage split-flap (flip clock) display for Focus Timer, adapting seamlessly
 * between Clean Light tiles in light mode and Classic Dark tiles in dark mode.
 */
@Composable
fun FlipClockDisplay(
    formattedTime: String,
    progress: Float,
    accentColor: Color,
    statusLabel: String,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val groups = remember(formattedTime) { splitFlipClockGroups(formattedTime) }
    val totalDigits = remember(groups) { groups.sumOf { it.length } }

    // Automatically scale tiles cleanly for 4 digits ("25:00"), 5 digits ("120:00"), or 6 digits ("1:05:30")
    val cardWidth: Dp
    val cardHeight: Dp
    val fontSize: TextUnit
    val cornerRadius: Dp
    when {
        totalDigits <= 4 -> {
            cardWidth = 60.dp
            cardHeight = 86.dp
            fontSize = 54.sp
            cornerRadius = 12.dp
        }
        totalDigits == 5 -> {
            cardWidth = 50.dp
            cardHeight = 76.dp
            fontSize = 44.sp
            cornerRadius = 10.dp
        }
        else -> {
            cardWidth = 42.dp
            cardHeight = 66.dp
            fontSize = 36.sp
            cornerRadius = 9.dp
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            groups.forEachIndexed { groupIdx, group ->
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    group.forEachIndexed { charIdx, ch ->
                        FlipDigitCard(
                            digit = ch,
                            isDark = isDark,
                            cardWidth = cardWidth,
                            cardHeight = cardHeight,
                            fontSize = fontSize,
                            cornerRadius = cornerRadius
                        )
                    }
                }
                if (groupIdx < groups.lastIndex) {
                    FlipClockColon(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Smooth slim progress track beneath the flip tiles
        Box(
            modifier = Modifier
                .width(210.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = statusLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = accentColor
        )
    }
}

@Composable
private fun FlipClockColon(color: Color) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
private fun FlipDigitCard(
    digit: Char,
    isDark: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    fontSize: TextUnit,
    cornerRadius: Dp
) {
    var displayedDigit by remember { mutableStateOf(digit) }
    var targetDigit by remember { mutableStateOf(digit) }
    val flipProgress = remember { Animatable(1f) }

    LaunchedEffect(digit) {
        if (digit != targetDigit) {
            displayedDigit = targetDigit
            targetDigit = digit
            flipProgress.snapTo(0f)
            flipProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            displayedDigit = digit
        }
    }

    val density = LocalDensity.current.density
    val p = flipProgress.value
    val isFlipping = p < 1f
    val halfHeight = cardHeight / 2

    val topShape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
    val bottomShape = RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)
    val fullShape = RoundedCornerShape(cornerRadius)

    val topGradient = if (isDark) {
        listOf(Color(0xFF282C34), Color(0xFF1E2128))
    } else {
        listOf(Color(0xFFFFFFFF), Color(0xFFF6F8FB))
    }
    val bottomGradient = if (isDark) {
        listOf(Color(0xFF1A1D23), Color(0xFF22262E))
    } else {
        listOf(Color(0xFFF0F3F7), Color(0xFFFFFFFF))
    }
    val digitColor = if (isDark) Color(0xFFF4F5F7) else Color(0xFF1A1C1E)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x180F172A)
    val seamColor = if (isDark) Color.Black.copy(alpha = 0.72f) else Color(0x260F172A)
    val seamHighlight = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.9f)
    val hingeColor = if (isDark) Color(0xFF0E1014) else Color(0x300F172A)

    Box(
        modifier = Modifier
            .size(cardWidth, cardHeight)
            .shadow(
                elevation = if (isDark) 6.dp else 3.dp,
                shape = fullShape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.4f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f)
            )
            .clip(fullShape)
            .border(width = 1.dp, color = borderColor, shape = fullShape)
    ) {
        // 1. Static TOP half — shows the incoming targetDigit (revealed as old top flap folds away)
        DigitHalfSurface(
            char = targetDigit,
            isTop = true,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            halfHeight = halfHeight,
            fontSize = fontSize,
            shape = topShape,
            gradient = topGradient,
            textColor = digitColor,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 2. Static BOTTOM half — shows the previous displayedDigit (covered when new bottom flap lands)
        DigitHalfSurface(
            char = if (isFlipping) displayedDigit else targetDigit,
            isTop = false,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            halfHeight = halfHeight,
            fontSize = fontSize,
            shape = bottomShape,
            gradient = bottomGradient,
            textColor = digitColor,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 3. Animated TOP flap (0.0 -> 0.5): old digit folds forward & down 0° -> -90°
        if (isFlipping && p < 0.5f) {
            val phase = (p / 0.5f).coerceIn(0f, 1f)
            DigitHalfSurface(
                char = displayedDigit,
                isTop = true,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                halfHeight = halfHeight,
                fontSize = fontSize,
                shape = topShape,
                gradient = topGradient,
                textColor = digitColor,
                shadeAlpha = phase * (if (isDark) 0.34f else 0.18f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        rotationX = -phase * 90f
                        cameraDistance = 12f * density
                    }
            )
        }

        // 4. Animated BOTTOM flap (0.5 -> 1.0): new digit swings down +90° -> 0°
        if (isFlipping && p >= 0.5f) {
            val phase = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)
            DigitHalfSurface(
                char = targetDigit,
                isTop = false,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                halfHeight = halfHeight,
                fontSize = fontSize,
                shape = bottomShape,
                gradient = bottomGradient,
                textColor = digitColor,
                shadeAlpha = (1f - phase) * (if (isDark) 0.30f else 0.16f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        rotationX = (1f - phase) * 90f
                        cameraDistance = 12f * density
                    }
            )
        }

        // 5. Crisp horizontal split seam + subtle mechanical side hinge pins
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(seamColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(seamHighlight)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 2.dp)
                .size(width = 3.dp, height = 8.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(hingeColor)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp)
                .size(width = 3.dp, height = 8.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(hingeColor)
        )
    }
}

@Composable
private fun DigitHalfSurface(
    char: Char,
    isTop: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    halfHeight: Dp,
    fontSize: TextUnit,
    shape: RoundedCornerShape,
    gradient: List<Color>,
    textColor: Color,
    shadeAlpha: Float = 0f,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(cardWidth, halfHeight)
            .clip(shape)
            .background(Brush.verticalGradient(gradient))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .requiredSize(cardWidth, cardHeight)
                .offset(y = if (isTop) halfHeight / 2 else -halfHeight / 2)
        ) {
            Text(
                text = char.toString(),
                style = TextStyle(
                    fontFamily = GoogleSansFontFamily,
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = textColor,
                maxLines = 1
            )
        }
        if (shadeAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = shadeAlpha))
            )
        }
    }
}
