package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion

/**
 * Applies a GPU-composited spring scale-down while [interactionSource] is pressed.
 * Runs strictly in the graphicsLayer draw phase so layout never invalidates.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.90f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = TaskMasterMotion.SnappySpringFloat,
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Returns an animated scale that pops smoothly whenever [triggerKey] changes after initial composition.
 */
@Composable
fun rememberChangePopScale(
    triggerKey: Any?,
    peakScale: Float = 1.24f
): Float {
    val scale = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(triggerKey) {
        if (!initialized) {
            initialized = true
        } else {
            scale.snapTo(peakScale)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = TaskMasterMotion.BouncySpringFloat
            )
        }
    }
    return scale.value
}

/**
 * Drop-in IconButton with spring press scale feedback.
 */
@Composable
fun AnimatedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        modifier = modifier.pressScale(interactionSource, pressedScale = 0.86f),
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * Smooth vertical rolling counter for numeric labels.
 */
@Composable
fun RollingCountContent(
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (targetState > initialState) {
                (slideInVertically(TaskMasterMotion.emphasizedTween(220)) { it / 2 } +
                    fadeIn(TaskMasterMotion.emphasizedTween(180)))
                    .togetherWith(
                        slideOutVertically(TaskMasterMotion.emphasizedTween(180)) { -it / 2 } +
                            fadeOut(TaskMasterMotion.emphasizedTween(140))
                    )
            } else {
                (slideInVertically(TaskMasterMotion.emphasizedTween(220)) { -it / 2 } +
                    fadeIn(TaskMasterMotion.emphasizedTween(180)))
                    .togetherWith(
                        slideOutVertically(TaskMasterMotion.emphasizedTween(180)) { it / 2 } +
                            fadeOut(TaskMasterMotion.emphasizedTween(140))
                    )
            }
        },
        modifier = modifier,
        label = "rollingCount"
    ) { targetCount ->
        content(targetCount)
    }
}
