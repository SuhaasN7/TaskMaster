package com.suhaas.taskmaster.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.ui.components.AnimatedIconButton
import com.suhaas.taskmaster.ui.components.RollingCountContent
import com.suhaas.taskmaster.ui.components.resolvedColor
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3Blue
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onMenuClick: () -> Unit,
    viewModel: TaskViewModel = hiltViewModel()
) {
    val trashedTasks by viewModel.trashedTasks.collectAsStateWithLifecycle()
    val appPrefs = LocalAppPreferences.current
    val isEInk = LocalIsEInkTheme.current
    val snackbarHostState = LocalSnackbarHostState.current

    var showEmptyConfirm by remember { mutableStateOf(false) }
    var pendingPermanentDelete by remember { mutableStateOf<Task?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(hostState = snackbarHostState)
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = TaskMasterIcons.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(22.dp)
                        )
                        Text(
                            text = "Trash",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    AnimatedIconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = TaskMasterIcons.Menu,
                            contentDescription = "Open menu"
                        )
                    }
                },
                actions = {
                    if (trashedTasks.isNotEmpty()) {
                        TextButton(
                            onClick = { showEmptyConfirm = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = if (isEInk) MaterialTheme.colorScheme.primary else PriorityHighColor
                            )
                        ) {
                            Text("Empty", fontWeight = FontWeight.Medium)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = trashedTasks.isEmpty(),
            transitionSpec = {
                fadeIn(TaskMasterMotion.emphasizedTween(220))
                    .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(150)))
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            label = "trashContent"
        ) { isEmpty ->
            if (isEmpty) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = TaskMasterIcons.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Trash is empty",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Deleted tasks stay here for 30 days",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                val nowMillis = remember(trashedTasks) { System.currentTimeMillis() }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(if (appPrefs.compactTaskRows) 4.dp else 6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "trash_retention_banner") {
                        Text(
                            text = "Items in Trash are permanently removed after 30 days.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }

                    items(
                        items = trashedTasks,
                        key = { it.id }
                    ) { task ->
                        TrashedTaskCard(
                            task = task,
                            daysRemaining = computeDaysRemainingInTrash(task.deletedAt, nowMillis),
                            compact = appPrefs.compactTaskRows,
                            onRestore = { viewModel.restoreTask(task) },
                            onPermanentDelete = { pendingPermanentDelete = task },
                            modifier = Modifier.animateItem(
                                fadeInSpec = TaskMasterMotion.emphasizedTween(200),
                                placementSpec = TaskMasterMotion.ItemPlacementSpring,
                                fadeOutSpec = TaskMasterMotion.emphasizedTween(160)
                            )
                        )
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text("Empty Trash?") },
            text = {
                Text(
                    "Permanently delete ${trashedTasks.size} ${if (trashedTasks.size == 1) "task" else "tasks"}? This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyConfirm = false
                        viewModel.emptyTrash()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = PriorityHighColor)
                ) {
                    Text("Empty Trash", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingPermanentDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPermanentDelete = null },
            title = { Text("Delete Forever?") },
            text = { Text("\"${target.title}\" will be permanently deleted and cannot be recovered.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingPermanentDelete = null
                        viewModel.permanentlyDeleteTask(target)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = PriorityHighColor)
                ) {
                    Text("Delete Forever", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermanentDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

internal fun computeDaysRemainingInTrash(
    deletedAtMillis: Long?,
    nowMillis: Long = System.currentTimeMillis()
): Int {
    if (deletedAtMillis == null) return TaskViewModel.TRASH_RETENTION_DAYS.toInt()
    val elapsed = (nowMillis - deletedAtMillis).coerceAtLeast(0L)
    val remaining = (TaskViewModel.TRASH_RETENTION_MILLIS - elapsed).coerceAtLeast(0L)
    return ceil(remaining.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceIn(0, 30)
}

@Composable
private fun TrashedTaskCard(
    task: Task,
    daysRemaining: Int,
    compact: Boolean,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEInk = LocalIsEInkTheme.current
    val restoreTint = if (isEInk) MaterialTheme.colorScheme.primary else Things3Blue
    val remainingLabel = when (daysRemaining) {
        0 -> "Expires today"
        1 -> "1 day left"
        else -> "$daysRemaining days left"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = if (isEInk) 0.dp else 1.5.dp,
        border = if (isEInk) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 11.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = remainingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (daysRemaining <= 3 && !isEInk) PriorityHighColor else MaterialTheme.colorScheme.secondary
                    )
                    val originLabel = task.project?.title ?: task.area?.title
                    if (originLabel != null) {
                        val originTint = task.project?.resolvedColor()
                            ?: task.area?.resolvedColor()
                            ?: MaterialTheme.colorScheme.secondary
                        Text(
                            text = "· $originLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = originTint.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // One-tap Restore pill (borderless subtle tint)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(restoreTint.copy(alpha = 0.11f))
                    .clickable(onClick = onRestore)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = TaskMasterIcons.Restore,
                    contentDescription = "Restore task",
                    tint = restoreTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Restore",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = restoreTint
                )
            }

            Spacer(Modifier.width(4.dp))

            AnimatedIconButton(
                onClick = onPermanentDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = TaskMasterIcons.Delete,
                    contentDescription = "Delete forever",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
