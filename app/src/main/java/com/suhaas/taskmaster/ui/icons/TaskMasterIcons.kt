package com.suhaas.taskmaster.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom crisp, soft-rounded 24dp vector icon set for TaskMaster.
 *
 * Unlike legacy Material 2 `Icons.Rounded.*` (heavy filled silhouettes with tiny corner radii),
 * these icons use smooth rounded strokes (`StrokeCap.Round`, `StrokeJoin.Round`), generous 4dp
 * rounded corners, and soft rounded fills so every screen matches modern Things 3 / SF Symbols
 * visual softness.
 */
object TaskMasterIcons {

    private val Black = SolidColor(Color.Black)

    private inline fun icon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = "TaskMaster.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply(block).build()

    private inline fun ImageVector.Builder.strokePath(
        width: Float = 2.0f,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = Black,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private inline fun ImageVector.Builder.softFilledPath(
        strokeWidth: Float = 1.8f,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = Black,
            stroke = Black,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private inline fun ImageVector.Builder.filledPath(
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = Black,
            pathBuilder = block
        )
    }

    private fun PathBuilder.roundedRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float
    ) {
        val r = radius.coerceAtMost((right - left) / 2f).coerceAtMost((bottom - top) / 2f)
        moveTo(left + r, top)
        lineTo(right - r, top)
        arcTo(r, r, 0f, false, true, right, top + r)
        lineTo(right, bottom - r)
        arcTo(r, r, 0f, false, true, right - r, bottom)
        lineTo(left + r, bottom)
        arcTo(r, r, 0f, false, true, left, bottom - r)
        lineTo(left, top + r)
        arcTo(r, r, 0f, false, true, left + r, top)
        close()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
        close()
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            strokePath(width = 2.4f) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath(width = 2.2f) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            strokePath(width = 2.3f) {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17.3f)
                lineTo(19f, 7.2f)
            }
        }
    }

    val DoneAll: ImageVector by lazy {
        icon("DoneAll") {
            strokePath(width = 2.0f) {
                moveTo(2.8f, 12.6f)
                lineTo(7.4f, 17.2f)
                lineTo(16.2f, 7.6f)
                moveTo(12.2f, 17.2f)
                lineTo(21.2f, 7.6f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle") {
            strokePath(width = 2.0f) {
                circle(12f, 12f, 8.8f)
            }
            strokePath(width = 2.0f) {
                moveTo(8.4f, 12.4f)
                lineTo(10.9f, 14.9f)
                lineTo(15.8f, 9.6f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft", autoMirror = true) {
            strokePath(width = 2.2f) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val ExpandMore: ImageVector by lazy {
        icon("ExpandMore") {
            strokePath(width = 2.2f) {
                moveTo(6.5f, 9.2f)
                lineTo(12f, 14.8f)
                lineTo(17.5f, 9.2f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        icon("Menu") {
            strokePath(width = 2.2f) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 17f)
                lineTo(20f, 17f)
            }
        }
    }

    val FilterList: ImageVector by lazy {
        icon("FilterList") {
            strokePath(width = 2.2f) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(7f, 12f)
                lineTo(17f, 12f)
                moveTo(10f, 17f)
                lineTo(14f, 17f)
            }
        }
    }

    val Inbox: ImageVector by lazy {
        icon("Inbox") {
            strokePath(width = 2.0f) {
                roundedRect(3f, 4f, 21f, 20f, 4f)
            }
            strokePath(width = 2.0f) {
                moveTo(3f, 13f)
                lineTo(7.5f, 13f)
                arcTo(1.5f, 1.5f, 0f, false, true, 8.8f, 13.8f)
                lineTo(9.7f, 15.4f)
                arcTo(1.5f, 1.5f, 0f, false, false, 11f, 16.2f)
                lineTo(13f, 16.2f)
                arcTo(1.5f, 1.5f, 0f, false, false, 14.3f, 15.4f)
                lineTo(15.2f, 13.8f)
                arcTo(1.5f, 1.5f, 0f, false, true, 16.5f, 13f)
                lineTo(21f, 13f)
            }
        }
    }

    val Star: ImageVector by lazy {
        icon("Star") {
            softFilledPath(strokeWidth = 1.9f) {
                moveTo(12f, 3.4f)
                lineTo(14.7f, 8.8f)
                lineTo(20.6f, 9.7f)
                lineTo(16.3f, 13.9f)
                lineTo(17.3f, 19.8f)
                lineTo(12f, 17f)
                lineTo(6.7f, 19.8f)
                lineTo(7.7f, 13.9f)
                lineTo(3.4f, 9.7f)
                lineTo(9.3f, 8.8f)
                close()
            }
        }
    }

    val NightsStay: ImageVector by lazy {
        icon("NightsStay") {
            softFilledPath(strokeWidth = 1.7f) {
                moveTo(19.6f, 14.6f)
                arcTo(8.2f, 8.2f, 0f, true, true, 9.4f, 4.4f)
                arcTo(6.7f, 6.7f, 0f, false, false, 19.6f, 14.6f)
                close()
            }
        }
    }

    val DateRange: ImageVector by lazy {
        icon("DateRange") {
            strokePath(width = 2.0f) {
                roundedRect(3f, 5f, 21f, 21f, 4f)
            }
            strokePath(width = 2.0f) {
                moveTo(3f, 10f)
                lineTo(21f, 10f)
                moveTo(8f, 2.8f)
                lineTo(8f, 6.2f)
                moveTo(16f, 2.8f)
                lineTo(16f, 6.2f)
            }
        }
    }

    val Event: ImageVector by lazy {
        icon("Event") {
            strokePath(width = 2.0f) {
                roundedRect(3f, 5f, 21f, 21f, 4f)
            }
            strokePath(width = 2.0f) {
                moveTo(3f, 10f)
                lineTo(21f, 10f)
                moveTo(8f, 2.8f)
                lineTo(8f, 6.2f)
                moveTo(16f, 2.8f)
                lineTo(16f, 6.2f)
            }
            filledPath {
                circle(15.2f, 15.2f, 1.8f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        icon("Layers") {
            strokePath(width = 2.0f) {
                moveTo(12f, 3.6f)
                lineTo(20.4f, 8f)
                lineTo(12f, 12.4f)
                lineTo(3.6f, 8f)
                close()
                moveTo(3.6f, 12.4f)
                lineTo(12f, 16.8f)
                lineTo(20.4f, 12.4f)
                moveTo(3.6f, 16.6f)
                lineTo(12f, 21f)
                lineTo(20.4f, 16.6f)
            }
        }
    }

    val Archive: ImageVector by lazy {
        icon("Archive") {
            strokePath(width = 2.0f) {
                roundedRect(3f, 4f, 21f, 8.6f, 2.2f)
            }
            strokePath(width = 2.0f) {
                moveTo(4.6f, 8.6f)
                lineTo(4.6f, 16.8f)
                arcTo(3.2f, 3.2f, 0f, false, false, 7.8f, 20f)
                lineTo(16.2f, 20f)
                arcTo(3.2f, 3.2f, 0f, false, false, 19.4f, 16.8f)
                lineTo(19.4f, 8.6f)
                moveTo(9.8f, 13.2f)
                lineTo(14.2f, 13.2f)
            }
        }
    }

    val MenuBook: ImageVector by lazy {
        icon("MenuBook", autoMirror = true) {
            strokePath(width = 2.0f) {
                moveTo(12f, 6.8f)
                arcTo(2.8f, 2.8f, 0f, false, false, 9.2f, 4.5f)
                lineTo(5.2f, 4.5f)
                arcTo(2.2f, 2.2f, 0f, false, false, 3f, 6.7f)
                lineTo(3f, 16.4f)
                arcTo(2.2f, 2.2f, 0f, false, false, 5.2f, 18.6f)
                lineTo(9.5f, 18.6f)
                arcTo(2.5f, 2.5f, 0f, false, true, 12f, 20.5f)
                moveTo(12f, 6.8f)
                arcTo(2.8f, 2.8f, 0f, false, true, 14.8f, 4.5f)
                lineTo(18.8f, 4.5f)
                arcTo(2.2f, 2.2f, 0f, false, true, 21f, 6.7f)
                lineTo(21f, 16.4f)
                arcTo(2.2f, 2.2f, 0f, false, true, 18.8f, 18.6f)
                lineTo(14.5f, 18.6f)
                arcTo(2.5f, 2.5f, 0f, false, false, 12f, 20.5f)
                moveTo(12f, 6.8f)
                lineTo(12f, 20.5f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        icon("Folder") {
            softFilledPath(strokeWidth = 1.6f) {
                moveTo(3f, 7.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 5.5f, 5f)
                lineTo(9.7f, 5f)
                lineTo(11.7f, 7f)
                lineTo(18.5f, 7f)
                arcTo(2.5f, 2.5f, 0f, false, true, 21f, 9.5f)
                lineTo(21f, 16.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 18.5f, 19f)
                lineTo(5.5f, 19f)
                arcTo(2.5f, 2.5f, 0f, false, true, 3f, 16.5f)
                close()
            }
        }
    }

    val ViewAgenda: ImageVector by lazy {
        icon("ViewAgenda") {
            strokePath(width = 2.0f) {
                roundedRect(3.5f, 4f, 20.5f, 10.2f, 2.8f)
            }
            strokePath(width = 2.0f) {
                roundedRect(3.5f, 13.8f, 20.5f, 20f, 2.8f)
            }
        }
    }

    val Flag: ImageVector by lazy {
        icon("Flag") {
            strokePath(width = 2.0f) {
                moveTo(6f, 20.4f)
                lineTo(6f, 4.5f)
            }
            softFilledPath(strokeWidth = 1.8f) {
                moveTo(6f, 4.5f)
                lineTo(17.5f, 4.5f)
                lineTo(15.1f, 9f)
                lineTo(17.5f, 13.5f)
                lineTo(6f, 13.5f)
                close()
            }
        }
    }

    val FlagOutlined: ImageVector by lazy {
        icon("FlagOutlined") {
            strokePath(width = 2.0f) {
                moveTo(6f, 20.4f)
                lineTo(6f, 4.5f)
                lineTo(17.5f, 4.5f)
                lineTo(15.1f, 9f)
                lineTo(17.5f, 13.5f)
                lineTo(6f, 13.5f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        icon("Repeat") {
            strokePath(width = 2.0f) {
                moveTo(17f, 2.8f)
                lineTo(20f, 5.8f)
                lineTo(17f, 8.8f)
                moveTo(4f, 11f)
                lineTo(4f, 9f)
                arcTo(3.2f, 3.2f, 0f, false, true, 7.2f, 5.8f)
                lineTo(20f, 5.8f)
                moveTo(7f, 21.2f)
                lineTo(4f, 18.2f)
                lineTo(7f, 15.2f)
                moveTo(20f, 13f)
                lineTo(20f, 15f)
                arcTo(3.2f, 3.2f, 0f, false, true, 16.8f, 18.2f)
                lineTo(4f, 18.2f)
            }
        }
    }

    val NotificationsActive: ImageVector by lazy {
        icon("NotificationsActive") {
            strokePath(width = 2.0f) {
                moveTo(18f, 15.8f)
                lineTo(18f, 11f)
                arcTo(6f, 6f, 0f, true, false, 6f, 11f)
                lineTo(6f, 15.8f)
                lineTo(4.2f, 17.8f)
                lineTo(19.8f, 17.8f)
                close()
                moveTo(10f, 20f)
                arcTo(2f, 2f, 0f, false, false, 14f, 20f)
            }
        }
    }

    val Checklist: ImageVector by lazy {
        icon("Checklist") {
            strokePath(width = 2.1f) {
                moveTo(4f, 7.6f)
                lineTo(5.6f, 9.2f)
                lineTo(8.6f, 6f)
                moveTo(12f, 7.6f)
                lineTo(20f, 7.6f)
                moveTo(4f, 16.4f)
                lineTo(5.6f, 18f)
                lineTo(8.6f, 14.8f)
                moveTo(12f, 16.4f)
                lineTo(20f, 16.4f)
            }
        }
    }

    val AttachFile: ImageVector by lazy {
        icon("AttachFile") {
            strokePath(width = 2.0f) {
                moveTo(20.4f, 11.4f)
                lineTo(11.9f, 19.9f)
                arcTo(4.8f, 4.8f, 0f, false, true, 5.1f, 13.1f)
                lineTo(14.1f, 4.1f)
                arcTo(3.2f, 3.2f, 0f, false, true, 18.6f, 8.6f)
                lineTo(9.6f, 17.6f)
                arcTo(1.6f, 1.6f, 0f, false, true, 7.3f, 15.3f)
                lineTo(15.5f, 7.1f)
            }
        }
    }

    val Link: ImageVector by lazy {
        icon("Link") {
            strokePath(width = 2.0f) {
                moveTo(10.2f, 13.8f)
                arcTo(4.4f, 4.4f, 0f, false, false, 16.4f, 13.8f)
                lineTo(18.8f, 11.4f)
                arcTo(4.4f, 4.4f, 0f, false, false, 12.6f, 5.2f)
                lineTo(11.2f, 6.6f)
                moveTo(13.8f, 10.2f)
                arcTo(4.4f, 4.4f, 0f, false, false, 7.6f, 10.2f)
                lineTo(5.2f, 12.6f)
                arcTo(4.4f, 4.4f, 0f, false, false, 11.4f, 18.8f)
                lineTo(12.8f, 17.4f)
            }
        }
    }

    val Image: ImageVector by lazy {
        icon("Image") {
            strokePath(width = 2.0f) {
                roundedRect(3f, 4f, 21f, 20f, 4f)
            }
            filledPath {
                circle(8.6f, 9.2f, 1.4f)
            }
            strokePath(width = 2.0f) {
                moveTo(4.4f, 18.2f)
                lineTo(9.6f, 13f)
                lineTo(13.2f, 16.4f)
                lineTo(16.4f, 13.2f)
                lineTo(19.8f, 16.8f)
            }
        }
    }

    val AudioFile: ImageVector by lazy {
        icon("AudioFile") {
            strokePath(width = 2.0f) {
                moveTo(9.2f, 17.5f)
                lineTo(9.2f, 6.4f)
                lineTo(19.2f, 4.4f)
                lineTo(19.2f, 15.5f)
            }
            filledPath {
                circle(6.8f, 17.5f, 2.5f)
                circle(16.8f, 15.5f, 2.5f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        icon("Timer") {
            strokePath(width = 2.0f) {
                circle(12f, 13.2f, 7.5f)
                moveTo(12f, 13.2f)
                lineTo(12f, 9.4f)
                moveTo(9.4f, 3f)
                lineTo(14.6f, 3f)
                moveTo(17.7f, 7.5f)
                lineTo(19.1f, 6.1f)
            }
        }
    }

    val Schedule: ImageVector by lazy {
        icon("Schedule") {
            strokePath(width = 2.0f) {
                circle(12f, 12f, 8.6f)
                moveTo(12f, 7.6f)
                lineTo(12f, 12f)
                lineTo(15.2f, 14f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            strokePath(width = 2.0f) {
                moveTo(4.8f, 7f)
                lineTo(19.2f, 7f)
                moveTo(9.5f, 7f)
                lineTo(9.5f, 5.2f)
                arcTo(1.2f, 1.2f, 0f, false, true, 10.7f, 4f)
                lineTo(13.3f, 4f)
                arcTo(1.2f, 1.2f, 0f, false, true, 14.5f, 5.2f)
                lineTo(14.5f, 7f)
                moveTo(6.8f, 7f)
                lineTo(7.6f, 18f)
                arcTo(2.2f, 2.2f, 0f, false, false, 9.8f, 20f)
                lineTo(14.2f, 20f)
                arcTo(2.2f, 2.2f, 0f, false, false, 16.4f, 18f)
                lineTo(17.2f, 7f)
                moveTo(10.2f, 11f)
                lineTo(10.5f, 16.4f)
                moveTo(13.8f, 11f)
                lineTo(13.5f, 16.4f)
            }
        }
    }

    val Notes: ImageVector by lazy {
        icon("Notes", autoMirror = true) {
            strokePath(width = 2.1f) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(17f, 12f)
                moveTo(4f, 17f)
                lineTo(13f, 17f)
            }
        }
    }

    val Block: ImageVector by lazy {
        icon("Block") {
            strokePath(width = 2.0f) {
                circle(12f, 12f, 8.6f)
                moveTo(6.2f, 6.2f)
                lineTo(17.8f, 17.8f)
            }
        }
    }

    val PlayArrow: ImageVector by lazy {
        icon("PlayArrow") {
            softFilledPath(strokeWidth = 2.2f) {
                moveTo(7.6f, 5.6f)
                lineTo(18.4f, 12f)
                lineTo(7.6f, 18.4f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            strokePath(width = 3.2f) {
                moveTo(8.6f, 6.2f)
                lineTo(8.6f, 17.8f)
                moveTo(15.4f, 6.2f)
                lineTo(15.4f, 17.8f)
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            strokePath(width = 2.1f) {
                circle(10.8f, 10.8f, 6.6f)
                moveTo(15.8f, 15.8f)
                lineTo(20.2f, 20.2f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            strokePath(width = 2.0f) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 17f)
                lineTo(20f, 17f)
            }
            filledPath {
                circle(9f, 7f, 2.2f)
                circle(15.5f, 12f, 2.2f)
                circle(10.5f, 17f, 2.2f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        icon("Upload") {
            strokePath(width = 2.0f) {
                moveTo(12f, 15.5f)
                lineTo(12f, 4.5f)
                moveTo(8f, 8.5f)
                lineTo(12f, 4.5f)
                lineTo(16f, 8.5f)
                moveTo(4.5f, 15.5f)
                lineTo(4.5f, 17.5f)
                arcTo(2.5f, 2.5f, 0f, false, false, 7f, 20f)
                lineTo(17f, 20f)
                arcTo(2.5f, 2.5f, 0f, false, false, 19.5f, 17.5f)
                lineTo(19.5f, 15.5f)
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            strokePath(width = 2.0f) {
                moveTo(12f, 4.5f)
                lineTo(12f, 15.5f)
                moveTo(8f, 11.5f)
                lineTo(12f, 15.5f)
                lineTo(16f, 11.5f)
                moveTo(4.5f, 15.5f)
                lineTo(4.5f, 17.5f)
                arcTo(2.5f, 2.5f, 0f, false, false, 7f, 20f)
                lineTo(17f, 20f)
                arcTo(2.5f, 2.5f, 0f, false, false, 19.5f, 17.5f)
                lineTo(19.5f, 15.5f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        icon("Palette") {
            strokePath(width = 2.0f) {
                circle(12f, 12f, 8.5f)
            }
            filledPath {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, false, true, 12f, 20.5f)
                close()
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            strokePath(width = 2.0f) {
                moveTo(15.2f, 4.8f)
                lineTo(19.2f, 8.8f)
                lineTo(8.6f, 19.4f)
                lineTo(4.2f, 20f)
                lineTo(4.8f, 15.6f)
                close()
                moveTo(13.2f, 6.8f)
                lineTo(17.2f, 10.8f)
            }
        }
    }

    val DragHandle: ImageVector by lazy {
        icon("DragHandle") {
            filledPath {
                circle(9.2f, 6.5f, 1.4f)
                circle(14.8f, 6.5f, 1.4f)
                circle(9.2f, 12f, 1.4f)
                circle(14.8f, 12f, 1.4f)
                circle(9.2f, 17.5f, 1.4f)
                circle(14.8f, 17.5f, 1.4f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            strokePath(width = 2.0f) {
                moveTo(4.2f, 9.6f)
                lineTo(7.8f, 9.6f)
                lineTo(12.2f, 5.8f)
                lineTo(12.2f, 18.2f)
                lineTo(7.8f, 14.4f)
                lineTo(4.2f, 14.4f)
                close()
                moveTo(15.6f, 9.1f)
                arcTo(4.2f, 4.2f, 0f, false, true, 15.6f, 14.9f)
                moveTo(18.2f, 6.8f)
                arcTo(7.2f, 7.2f, 0f, false, true, 18.2f, 17.2f)
            }
        }
    }

    val Vibration: ImageVector by lazy {
        icon("Vibration") {
            strokePath(width = 2.0f) {
                roundedRect(7.5f, 4.5f, 16.5f, 19.5f, 2.5f)
            }
            strokePath(width = 2.0f) {
                moveTo(4.5f, 8.2f)
                lineTo(4.5f, 15.8f)
                moveTo(19.5f, 8.2f)
                lineTo(19.5f, 15.8f)
                moveTo(2f, 10.2f)
                lineTo(2f, 13.8f)
                moveTo(22f, 10.2f)
                lineTo(22f, 13.8f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        icon("Restore") {
            strokePath(width = 2.0f) {
                moveTo(4.6f, 7.2f)
                lineTo(4.6f, 11.4f)
                lineTo(8.8f, 11.4f)
                moveTo(5.1f, 11.1f)
                arcTo(7.4f, 7.4f, 0f, true, true, 7.2f, 17.6f)
            }
        }
    }

    val SelectMultiple: ImageVector by lazy {
        icon("SelectMultiple") {
            strokePath(width = 2.0f) {
                roundedRect(4f, 4f, 15.5f, 15.5f, 3.2f)
            }
            strokePath(width = 2.0f) {
                moveTo(7.4f, 9.9f)
                lineTo(9.4f, 11.9f)
                lineTo(12.6f, 8.1f)
                moveTo(8.5f, 19.5f)
                lineTo(16.8f, 19.5f)
                arcTo(2.7f, 2.7f, 0f, false, false, 19.5f, 16.8f)
                lineTo(19.5f, 8.5f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        icon("Sparkles") {
            softFilledPath(strokeWidth = 1.4f) {
                moveTo(12f, 3.2f)
                lineTo(13.9f, 9.1f)
                lineTo(19.8f, 11f)
                lineTo(13.9f, 12.9f)
                lineTo(12f, 18.8f)
                lineTo(10.1f, 12.9f)
                lineTo(4.2f, 11f)
                lineTo(10.1f, 9.1f)
                close()
            }
            filledPath {
                circle(18.5f, 5.5f, 1.3f)
                circle(6.0f, 17.5f, 1.1f)
            }
        }
    }

    val MoreHoriz: ImageVector by lazy {
        icon("MoreHoriz") {
            filledPath {
                circle(6f, 12f, 1.75f)
                circle(12f, 12f, 1.75f)
                circle(18f, 12f, 1.75f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        icon("Mic") {
            strokePath(width = 2.0f) {
                roundedRect(9f, 3.5f, 15f, 13.5f, 3f)
            }
            strokePath(width = 2.0f) {
                moveTo(6.2f, 11.2f)
                arcTo(5.8f, 5.8f, 0f, false, false, 17.8f, 11.2f)
                moveTo(12f, 17f)
                lineTo(12f, 20.5f)
                moveTo(9.2f, 20.5f)
                lineTo(14.8f, 20.5f)
            }
        }
    }

    val Tag: ImageVector by lazy {
        icon("Tag") {
            strokePath(width = 2.0f) {
                moveTo(9.5f, 4.5f)
                lineTo(7.5f, 19.5f)
                moveTo(16.5f, 4.5f)
                lineTo(14.5f, 19.5f)
                moveTo(4.5f, 9.2f)
                lineTo(19.5f, 9.2f)
                moveTo(3.8f, 14.8f)
                lineTo(18.8f, 14.8f)
            }
        }
    }
}
