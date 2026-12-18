package com.suhaas.taskmaster.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import com.suhaas.taskmaster.domain.model.Task
import kotlinx.coroutines.CancellationException
import kotlin.math.abs

/**
 * Identifies an item hit at touch-down inside a non-moving parent container.
 * When [isDirectHandle] is true (user touched a dedicated drag handle), vertical drag
 * activates almost immediately without waiting for the full long-press timeout.
 */
data class DragHit(
    val id: Long,
    val isDirectHandle: Boolean = false
)

/**
 * A logical section inside [com.suhaas.taskmaster.ui.screens.TaskListScreen] whose tasks
 * can be independently reordered via drag-and-drop.
 */
data class TaskListSection(
    val id: String,
    val tasks: List<Task>,
    val onReorderSection: ((List<Task>) -> Unit)? = null,
    val header: (@Composable () -> Unit)? = null
)

/**
 * Container-level vertical drag-to-reorder modifier.
 *
 * Attach this to a NON-MOVING parent container (`LazyColumn`, `Column`, etc.), NEVER
 * inside a `graphicsLayer { translationY = ... }` node. Because it runs on
 * [PointerEventPass.Initial]:
 * - Normal quick taps, horizontal swipes (e.g. `SwipeToDismissBox`), and vertical scrolling
 *   pass through untouched before activation.
 * - Once long-press (or drag handle vertical movement) activates, ALL subsequent pointer
 *   events (including release) are consumed on [PointerEventPass.Initial], cleanly canceling
 *   child `clickable` ripples and blocking parent/child scroll or swipe conflicts.
 */
fun Modifier.containerVerticalDragToReorder(
    enabled: Boolean,
    longPressTimeoutMillis: Long = 320L,
    findItemAt: (Offset) -> DragHit?,
    onDragStart: (id: Long, startPos: Offset) -> Unit,
    onDrag: (deltaY: Float, currentPos: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
): Modifier = composed {
    val currentFindItemAt by rememberUpdatedState(findItemAt)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    if (!enabled) {
        this
    } else {
        this.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val hit = currentFindItemAt(down.position) ?: return@awaitEachGesture
                val pointerId = down.id
                val touchSlop = viewConfiguration.touchSlop

                var dragActivated = false
                var lastPos = down.position

                if (hit.isDirectHandle) {
                    var cancelled = false
                    var immediateChange: PointerInputChange? = null
                    withTimeoutOrNull(140L) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null || !change.pressed) {
                                cancelled = true
                                break
                            }
                            val dx = abs(change.position.x - down.position.x)
                            val dy = abs(change.position.y - down.position.y)
                            if (dy > touchSlop * 0.35f && dy >= dx) {
                                change.consume()
                                immediateChange = change
                                break
                            }
                            if (dx > touchSlop) {
                                cancelled = true
                                break
                            }
                            lastPos = change.position
                        }
                    }
                    if (immediateChange != null) {
                        dragActivated = true
                        lastPos = immediateChange!!.position
                    } else if (!cancelled) {
                        val current = currentEvent.changes.firstOrNull { it.id == pointerId }
                        if (current != null && current.pressed) {
                            dragActivated = true
                            lastPos = current.position
                        }
                    }
                } else {
                    var cancelled = false
                    withTimeoutOrNull(longPressTimeoutMillis) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null || !change.pressed) {
                                cancelled = true
                                break
                            }
                            val distance = (change.position - down.position).getDistance()
                            if (distance > touchSlop) {
                                cancelled = true
                                break
                            }
                            lastPos = change.position
                        }
                    }
                    if (!cancelled) {
                        val current = currentEvent.changes.firstOrNull { it.id == pointerId }
                        if (current != null && current.pressed) {
                            dragActivated = true
                            lastPos = current.position
                        }
                    }
                }

                if (!dragActivated) return@awaitEachGesture

                currentOnDragStart(hit.id, lastPos)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                        if (change == null) {
                            currentOnDragCancel()
                            break
                        }
                        // Consume every event on Initial so child clickable, SwipeToDismissBox,
                        // and scrolling containers stay completely quiet during drag and drop.
                        change.consume()
                        if (!change.pressed) {
                            currentOnDragEnd()
                            break
                        }
                        val deltaY = change.position.y - lastPos.y
                        lastPos = change.position
                        if (deltaY != 0f) {
                            currentOnDrag(deltaY, lastPos)
                        }
                    }
                } catch (e: CancellationException) {
                    currentOnDragCancel()
                    throw e
                }
            }
        }
    }
}

/**
 * Helper to check if a pointer [Offset] falls inside a [Rect] with optional horizontal/vertical slop.
 */
fun Rect.containsPoint(point: Offset, paddingPx: Float = 0f): Boolean =
    point.x >= left - paddingPx &&
        point.x <= right + paddingPx &&
        point.y >= top - paddingPx &&
        point.y <= bottom + paddingPx
