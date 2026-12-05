package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion

@Composable
fun CircularCheckbox(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    modifier: Modifier = Modifier,
    uncheckedBorderColor: Color = MaterialTheme.colorScheme.secondary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val popScale = rememberChangePopScale(
        triggerKey = checked,
        peakScale = if (checked) 1.24f else 0.92f
    )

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
    val primaryColor = MaterialTheme.colorScheme.primary
    val checkTint = MaterialTheme.colorScheme.onPrimary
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
        modifier = modifier
            .size(24.dp)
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
