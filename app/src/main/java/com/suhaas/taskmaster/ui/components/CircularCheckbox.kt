package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CircularCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier,
    uncheckedBorderColor: Color = MaterialTheme.colorScheme.secondary,
    checkedFillColor: Color? = null
) {
    val isEInk = LocalIsEInkTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val popScale = rememberChangePopScale(
        triggerKey = checked,
        peakScale = if (checked) 1.24f else 0.92f
    )

    // Expanding ring + delicate 6-particle burst when transitioning unchecked -> checked
    val burstProgress = remember { Animatable(0f) }
    var previousChecked by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        val transitionedToChecked = !previousChecked && checked
        previousChecked = checked
        if (transitionedToChecked && !isEInk) {
            burstProgress.snapTo(0.01f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
            burstProgress.snapTo(0f)
        } else if (!checked) {
            burstProgress.snapTo(0f)
        }
    }

    val fillProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = TaskMasterMotion.SnappySpringFloat,
        label = "checkboxFillProgress"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (checked) 220 else 120,
            delayMillis = if (checked) 50 else 0,
            easing = TaskMasterMotion.EmphasizedEasing
        ),
        label = "checkboxCheckProgress"
    )
    val primaryColor = checkedFillColor ?: MaterialTheme.colorScheme.primary
    val checkTint = if (checkedFillColor != null) Color.White else MaterialTheme.colorScheme.onPrimary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val borderColor by animateColorAsState(
        targetValue = if (checked) primaryColor else uncheckedBorderColor,
        animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
        label = "checkboxBorderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (!checked && uncheckedBorderColor != secondaryColor) 2.dp else 1.5.dp,
        animationSpec = TaskMasterMotion.emphasizedTween(TaskMasterMotion.DurationFast),
        label = "checkboxBorderWidth"
    )

    val fullCheckPath = remember { Path() }
    val animatedCheckPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(24.dp)
    ) {
        // Unclipped burst overlay (renders outside the 24dp bounds without affecting layout)
        val p = burstProgress.value
        if (p > 0f && p < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = size.minDimension / 2f
                val ringRadius = baseRadius * (1.0f + 0.95f * p)
                val ringAlpha = (1f - p).coerceIn(0f, 1f) * 0.55f
                drawCircle(
                    color = primaryColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    style = Stroke(width = (2.0.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(0.6f))
                )

                val particleCount = 6
                val sparkTravel = baseRadius * (1.15f + 1.05f * p)
                val sparkRadius = (2.1.dp.toPx() * (1f - p * 0.85f)).coerceAtLeast(0.5f)
                val sparkAlpha = ((1f - p) * 1.15f).coerceIn(0f, 0.85f)
                for (i in 0 until particleCount) {
                    val angle = (i * 60.0 - 25.0) * (PI / 180.0)
                    val dx = (cos(angle) * sparkTravel).toFloat()
                    val dy = (sin(angle) * sparkTravel).toFloat()
                    drawCircle(
                        color = primaryColor.copy(alpha = sparkAlpha),
                        radius = sparkRadius,
                        center = Offset(center.x + dx, center.y + dy)
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                }
                .pressScale(interactionSource, pressedScale = 0.85f)
                .clip(CircleShape)
                .border(
                    width = borderWidth,
                    color = borderColor,
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onCheckedChange
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (fillProgress > 0.01f) {
                    drawCircle(
                        color = primaryColor.copy(alpha = fillProgress.coerceIn(0f, 1f)),
                        radius = (size.minDimension / 2f) * fillProgress.coerceIn(0f, 1f)
                    )
                }
                if (checkProgress > 0.01f) {
                    fullCheckPath.reset()
                    fullCheckPath.moveTo(size.width * 0.27f, size.height * 0.52f)
                    fullCheckPath.lineTo(size.width * 0.44f, size.height * 0.69f)
                    fullCheckPath.lineTo(size.width * 0.75f, size.height * 0.33f)

                    pathMeasure.setPath(fullCheckPath, false)
                    animatedCheckPath.reset()
                    pathMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = pathMeasure.length * checkProgress.coerceIn(0f, 1f),
                        destination = animatedCheckPath,
                        startWithMoveTo = true
                    )
                    drawPath(
                        path = animatedCheckPath,
                        color = checkTint,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}
