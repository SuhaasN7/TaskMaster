package com.suhaas.taskmaster.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.ui.components.ComposerPillChip
import com.suhaas.taskmaster.ui.components.SwipeableTaskRow
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3DeadlineRed

private enum class SearchFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    HIGH_PRIORITY("High Priority"),
    WITH_DEADLINE("With Deadline")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchOverlay(
    allTasks: List<Task>,
    areas: List<Area>,
    projects: List<Project>,
    tags: List<Tag> = emptyList(),
    onDismiss: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onOpenArea: (Long) -> Unit,
    onOpenProject: (Long) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    onSetPriority: (Task, Priority) -> Unit,
    onStartTaskFocus: (Task) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isEInk = LocalIsEInkTheme.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    var selectedTagId by remember { mutableStateOf<Long?>(null) }

    fun closeSearch() {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDismiss()
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    BackHandler(onBack = ::closeSearch)

    val trimmed = query.trim()
    val normalizedTagQuery = trimmed.removePrefix("#").trim()
    val hasQueryOrFilter = trimmed.isNotEmpty() || filter != SearchFilter.ALL || selectedTagId != null

    val matchingAreas = remember(trimmed, areas) {
        if (trimmed.isEmpty()) emptyList()
        else areas.filter { it.title.contains(trimmed, ignoreCase = true) }
    }
    val matchingProjects = remember(trimmed, projects) {
        if (trimmed.isEmpty()) emptyList()
        else projects.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.notes.contains(trimmed, ignoreCase = true)
        }
    }

    val matchingTasks = remember(trimmed, normalizedTagQuery, filter, selectedTagId, allTasks) {
        if (!hasQueryOrFilter) return@remember emptyList()
        allTasks.filter { task ->
            if (selectedTagId != null && task.tags.none { it.id == selectedTagId }) {
                return@filter false
            }
            val matchesFilter = when (filter) {
                SearchFilter.ALL -> true
                SearchFilter.ACTIVE -> task.status == TaskStatus.OPEN
                SearchFilter.COMPLETED -> task.status != TaskStatus.OPEN
                SearchFilter.HIGH_PRIORITY -> task.priority == Priority.HIGH && task.status == TaskStatus.OPEN
                SearchFilter.WITH_DEADLINE -> task.deadlineEpochDay != null && task.status == TaskStatus.OPEN
            }
            if (!matchesFilter) return@filter false
            if (trimmed.isEmpty()) return@filter true
            task.title.contains(trimmed, ignoreCase = true) ||
                task.notes.contains(trimmed, ignoreCase = true) ||
                task.subtasks.any { it.title.contains(trimmed, ignoreCase = true) } ||
                (task.project?.title?.contains(trimmed, ignoreCase = true) == true) ||
                (task.area?.title?.contains(trimmed, ignoreCase = true) == true) ||
                (normalizedTagQuery.isNotEmpty() && task.tags.any { it.name.contains(normalizedTagQuery, ignoreCase = true) })
        }
    }

    val activeMatches = remember(matchingTasks) { matchingTasks.filter { it.status == TaskStatus.OPEN } }
    val completedMatches = remember(matchingTasks) { matchingTasks.filter { it.status != TaskStatus.OPEN } }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Top Search Bar Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { closeSearch() }
                ) {
                    Icon(
                        imageVector = TaskMasterIcons.ChevronLeft,
                        contentDescription = "Close search",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    border = BorderStroke(
                        width = if (isEInk) 1.25.dp else 1.dp,
                        color = if (isEInk) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search tasks, notes, projects...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                        if (query.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { query = "" }
                            ) {
                                Icon(
                                    imageVector = TaskMasterIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Filter Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SearchFilter.entries.forEach { item ->
                    val accent = when {
                        isEInk -> MaterialTheme.colorScheme.primary
                        item == SearchFilter.HIGH_PRIORITY -> PriorityHighColor
                        item == SearchFilter.WITH_DEADLINE -> Things3DeadlineRed
                        else -> Things3Blue
                    }
                    ComposerPillChip(
                        label = item.label,
                        selected = filter == item,
                        accentColor = accent,
                        onClick = { filter = item }
                    )
                }
            }

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    tags.forEach { tag ->
                        val active = selectedTagId == tag.id
                        ComposerPillChip(
                            label = "#${tag.name}",
                            selected = active,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onClick = { selectedTagId = if (active) null else tag.id }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            if (!hasQueryOrFilter) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = TaskMasterIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Find anything instantly",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Type a keyword or pick a quick filter above",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            } else if (matchingAreas.isEmpty() && matchingProjects.isEmpty() && matchingTasks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No matches found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Try a different keyword or filter",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (matchingAreas.isNotEmpty() || matchingProjects.isNotEmpty()) {
                        item(key = "header_groups") {
                            Text(
                                text = "Areas & Projects",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(matchingAreas, key = { "area_${it.id}" }) { area ->
                            val tint = if (isEInk) MaterialTheme.colorScheme.primary else Things3AnytimeTeal
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isEInk) 1.25.dp else 1.dp,
                                    color = if (isEInk) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        closeSearch()
                                        onOpenArea(area.id)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tint.copy(alpha = 0.13f))
                                    ) {
                                        Icon(TaskMasterIcons.Folder, null, tint = tint, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = area.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Area",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        items(matchingProjects, key = { "proj_${it.id}" }) { project ->
                            val tint = if (isEInk) MaterialTheme.colorScheme.primary else Things3Blue
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isEInk) 1.25.dp else 1.dp,
                                    color = if (isEInk) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        closeSearch()
                                        onOpenProject(project.id)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tint.copy(alpha = 0.13f))
                                    ) {
                                        Icon(TaskMasterIcons.ViewAgenda, null, tint = tint, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = project.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (project.status == TaskStatus.COMPLETED) "Completed" else "Project",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }

                    if (activeMatches.isNotEmpty()) {
                        item(key = "header_active") {
                            Text(
                                text = "Tasks (${activeMatches.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(activeMatches, key = { "task_${it.id}" }) { task ->
                            SwipeableTaskRow(
                                task = task,
                                onTaskClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onOpenTask(task)
                                },
                                onToggleComplete = { onToggleComplete(task) },
                                onSelectPriority = { p -> onSetPriority(task, p) },
                                onStartFocus = {
                                    closeSearch()
                                    onStartTaskFocus(task)
                                },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }

                    if (completedMatches.isNotEmpty()) {
                        item(key = "header_completed") {
                            Text(
                                text = "Completed (${completedMatches.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(completedMatches, key = { "done_${it.id}" }) { task ->
                            SwipeableTaskRow(
                                task = task,
                                onTaskClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onOpenTask(task)
                                },
                                onToggleComplete = { onToggleComplete(task) },
                                onSelectPriority = { p -> onSetPriority(task, p) },
                                onStartFocus = {
                                    closeSearch()
                                    onStartTaskFocus(task)
                                },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            }
        }
    }
}
