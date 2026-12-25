package com.suhaas.taskmaster.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue

/**
 * Shared visual primitives for the unified Task Details page (used both when creating a task
 * in Stage 2 of [AddTaskComposerOverlay] and when editing an existing task in [TaskDetailSheet]).
 */
@Composable
internal fun GroupedDetailsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    val isEInk = LocalIsEInkTheme.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isEInk) 1.25.dp else 1.dp,
            color = if (isEInk) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun InsetRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp),
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

@Composable
internal fun AccordionDetailRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    valueTint: Color = MaterialTheme.colorScheme.primary,
    isConfigured: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    expandedContent: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = TaskMasterMotion.emphasizedTween(220),
        label = "accordionChevron"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconTint.copy(alpha = 0.13f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isConfigured) FontWeight.Medium else FontWeight.Normal,
                color = if (isConfigured) valueTint else MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = TaskMasterIcons.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(17.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(TaskMasterMotion.emphasizedTween(240)) + fadeIn(),
            exit = shrinkVertically(TaskMasterMotion.emphasizedTween(180)) + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                content = expandedContent
            )
        }
    }
}

@Composable
internal fun ComposerPillChip(
    label: String,
    selected: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = accentColor,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "pillText"
    )
    Surface(
        color = bgColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accentColor else leadingIconTint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun ComposerActionPill(
    label: String,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val bgColor = if (highlighted) tint.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    val borderColor = if (highlighted) tint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
    Surface(
        color = bgColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .pressScale(interaction, pressedScale = 0.95f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = if (highlighted) tint else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun ComposerStepperButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = CircleShape,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.9f else 0.4f)
        ),
        modifier = Modifier
            .size(32.dp)
            .pressScale(interaction, pressedScale = 0.9f)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
internal fun WeekdayCircleBubble(
    letter: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.surface,
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "weekdayBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = TaskMasterMotion.emphasizedTween(160),
        label = "weekdayText"
    )
    Surface(
        color = bgColor,
        shape = CircleShape,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        modifier = Modifier
            .size(34.dp)
            .pressScale(interaction, pressedScale = 0.9f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letter,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}

internal fun bucketIcon(bucket: ScheduleBucket): ImageVector = when (bucket) {
    ScheduleBucket.INBOX -> TaskMasterIcons.Inbox
    ScheduleBucket.TODAY -> TaskMasterIcons.Star
    ScheduleBucket.EVENING -> TaskMasterIcons.NightsStay
    ScheduleBucket.SCHEDULED -> TaskMasterIcons.DateRange
    ScheduleBucket.ANYTIME -> TaskMasterIcons.Layers
    ScheduleBucket.SOMEDAY -> TaskMasterIcons.Archive
}

internal fun formatScheduleRangeSummary(
    scheduleBucket: ScheduleBucket,
    startEpochDay: Long?,
    startTimeMinutes: Int?,
    endEpochDay: Long?,
    endTimeMinutes: Int?,
    fallbackBucketLabel: Boolean = true
): String {
    val effectiveStartDay = startEpochDay ?: if (startTimeMinutes != null || endTimeMinutes != null) {
        java.time.LocalDate.now().toEpochDay()
    } else {
        null
    }
    if (effectiveStartDay == null && endEpochDay == null) {
        if (!fallbackBucketLabel) return ""
        return when (scheduleBucket) {
            ScheduleBucket.TODAY -> "Today"
            ScheduleBucket.EVENING -> "This Evening"
            ScheduleBucket.SOMEDAY -> "Someday"
            else -> "No date"
        }
    }
    val sDay = effectiveStartDay ?: endEpochDay!!
    val eDay = endEpochDay
    val isMultiDay = eDay != null && eDay != sDay

    return if (!isMultiDay) {
        val dateText = formatEpochDay(sDay)
        when {
            startTimeMinutes != null && endTimeMinutes != null ->
                "$dateText · ${formatTimeMinutes(startTimeMinutes)} – ${formatTimeMinutes(endTimeMinutes)}"
            startTimeMinutes != null ->
                "$dateText · ${formatTimeMinutes(startTimeMinutes)}"
            endTimeMinutes != null ->
                "$dateText · until ${formatTimeMinutes(endTimeMinutes)}"
            else -> dateText
        }
    } else {
        val startPart = buildString {
            append(formatEpochDay(sDay))
            startTimeMinutes?.let { append(", ${formatTimeMinutes(it)}") }
        }
        val endPart = buildString {
            append(formatEpochDay(eDay!!))
            endTimeMinutes?.let { append(", ${formatTimeMinutes(it)}") }
        }
        "$startPart – $endPart"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WhenStartEndSection(
    startEpochDay: Long?,
    startTimeMinutes: Int?,
    endEpochDay: Long?,
    endTimeMinutes: Int?,
    onPickStartDate: () -> Unit,
    onPickStartTime: () -> Unit,
    onPickEndDate: () -> Unit,
    onPickEndTime: () -> Unit,
    onClearAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Start Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Start",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.width(44.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                ComposerActionPill(
                    label = startEpochDay?.let { formatEpochDay(it) } ?: "Pick Date",
                    icon = TaskMasterIcons.DateRange,
                    highlighted = startEpochDay != null,
                    onClick = onPickStartDate
                )
                ComposerActionPill(
                    label = startTimeMinutes?.let { formatTimeMinutes(it) } ?: "Set Time",
                    icon = TaskMasterIcons.Schedule,
                    highlighted = startTimeMinutes != null,
                    onClick = onPickStartTime
                )
            }
        }

        // End Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "End",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.width(44.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                ComposerActionPill(
                    label = endEpochDay?.let { formatEpochDay(it) } ?: "Pick Date",
                    icon = TaskMasterIcons.DateRange,
                    highlighted = endEpochDay != null,
                    onClick = onPickEndDate
                )
                ComposerActionPill(
                    label = endTimeMinutes?.let { formatTimeMinutes(it) } ?: "Set Time",
                    icon = TaskMasterIcons.Schedule,
                    highlighted = endTimeMinutes != null,
                    onClick = onPickEndTime
                )
            }
        }

        if (startEpochDay != null || startTimeMinutes != null || endEpochDay != null || endTimeMinutes != null) {
            Row(modifier = Modifier.padding(start = 44.dp)) {
                ComposerActionPill(
                    label = "Clear",
                    icon = TaskMasterIcons.Close,
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onClearAll
                )
            }
        }
    }
}

private enum class PickerCreateMode {
    NONE,
    AREA,
    PROJECT
}

/**
 * Clean bottom sheet for browsing existing Areas & Projects (hierarchically grouped),
 * detaching a task from its Area/Project, or creating a new Area/Project inline with
 * instant auto-selection.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AreaProjectPickerSheet(
    areas: List<Area>,
    projects: List<Project>,
    selectedAreaId: Long?,
    selectedProjectId: Long?,
    onSelectNone: () -> Unit,
    onSelectArea: (Long) -> Unit,
    onSelectProject: (projectId: Long, areaId: Long?) -> Unit,
    onCreateArea: (title: String, onCreated: (Long) -> Unit) -> Unit,
    onCreateProject: (title: String, areaId: Long?, onCreated: (Long) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var createMode by remember { mutableStateOf(PickerCreateMode.NONE) }
    var newName by remember { mutableStateOf("") }
    var newProjectParentAreaId by remember { mutableStateOf<Long?>(selectedAreaId) }
    val createFocusRequester = remember { FocusRequester() }

    LaunchedEffect(createMode) {
        if (createMode != PickerCreateMode.NONE) {
            runCatching { createFocusRequester.requestFocus() }
        }
    }

    val projectsByArea = remember(projects) { projects.groupBy { it.areaId } }
    val standaloneProjects = remember(projectsByArea) { projectsByArea[null].orEmpty() }

    fun submitCreate() {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        when (createMode) {
            PickerCreateMode.AREA -> {
                onCreateArea(trimmed) { createdId ->
                    onSelectArea(createdId)
                    onDismiss()
                }
            }
            PickerCreateMode.PROJECT -> {
                val parentId = newProjectParentAreaId
                onCreateProject(trimmed, parentId) { createdId ->
                    onSelectProject(createdId, parentId)
                    onDismiss()
                }
            }
            PickerCreateMode.NONE -> Unit
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            // Sheet Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Move to Area or Project",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = TaskMasterIcons.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Scrollable Areas & Projects list
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (selectedAreaId != null || selectedProjectId != null) {
                    PickerRowItem(
                        icon = TaskMasterIcons.Close,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        label = "No Area / Project",
                        selected = false,
                        indented = false,
                        onClick = {
                            onSelectNone()
                            onDismiss()
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }

                if (areas.isEmpty() && projects.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Text(
                            text = "No Areas or Projects yet — create one below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    areas.forEach { area ->
                        val areaSelected = selectedAreaId == area.id && selectedProjectId == null
                        PickerRowItem(
                            icon = TaskMasterIcons.Folder,
                            emoji = area.iconName,
                            iconTint = area.resolvedColor(),
                            label = area.title,
                            selected = areaSelected,
                            indented = false,
                            onClick = {
                                onSelectArea(area.id)
                                onDismiss()
                            }
                        )
                        projectsByArea[area.id].orEmpty().forEach { project ->
                            PickerRowItem(
                                icon = TaskMasterIcons.ViewAgenda,
                                emoji = project.iconName,
                                iconTint = project.resolvedColor(),
                                label = project.title,
                                selected = selectedProjectId == project.id,
                                indented = true,
                                onClick = {
                                    onSelectProject(project.id, project.areaId)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    if (standaloneProjects.isNotEmpty()) {
                        if (areas.isNotEmpty()) {
                            Text(
                                text = "Projects",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 4.dp)
                            )
                        }
                        standaloneProjects.forEach { project ->
                            PickerRowItem(
                                icon = TaskMasterIcons.ViewAgenda,
                                emoji = project.iconName,
                                iconTint = project.resolvedColor(),
                                label = project.title,
                                selected = selectedProjectId == project.id,
                                indented = false,
                                onClick = {
                                    onSelectProject(project.id, null)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(12.dp))

            // Inline Create Form OR + New Area / + New Project footer
            if (createMode != PickerCreateMode.NONE) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (newName.isEmpty()) {
                                    Text(
                                        text = if (createMode == PickerCreateMode.AREA) "New Area name..." else "New Project name...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                    )
                                }
                                BasicTextField(
                                    value = newName,
                                    onValueChange = { newName = it },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitCreate() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(createFocusRequester)
                                )
                            }
                        }

                        Button(
                            onClick = { submitCreate() },
                            enabled = newName.isNotBlank(),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (createMode == PickerCreateMode.AREA) Things3AnytimeTeal else Things3Blue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Text("Add", fontWeight = FontWeight.SemiBold)
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    createMode = PickerCreateMode.NONE
                                    newName = ""
                                }
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.Close,
                                contentDescription = "Cancel",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Optional Parent Area selector when creating a Project
                    if (createMode == PickerCreateMode.PROJECT && areas.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Inside Area (optional)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ComposerPillChip(
                                    label = "None",
                                    selected = newProjectParentAreaId == null,
                                    accentColor = Things3Blue,
                                    onClick = { newProjectParentAreaId = null }
                                )
                                areas.forEach { area ->
                                    ComposerPillChip(
                                        label = area.title,
                                        selected = newProjectParentAreaId == area.id,
                                        accentColor = Things3AnytimeTeal,
                                        leadingIcon = TaskMasterIcons.Folder,
                                        leadingIconTint = Things3AnytimeTeal,
                                        onClick = { newProjectParentAreaId = area.id }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Things3AnytimeTeal.copy(alpha = 0.12f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Things3AnytimeTeal.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                newName = ""
                                createMode = PickerCreateMode.AREA
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.Add,
                                contentDescription = null,
                                tint = Things3AnytimeTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "New Area",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Things3AnytimeTeal
                            )
                        }
                    }

                    Surface(
                        color = Things3Blue.copy(alpha = 0.12f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Things3Blue.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                newName = ""
                                newProjectParentAreaId = selectedAreaId
                                createMode = PickerCreateMode.PROJECT
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.Add,
                                contentDescription = null,
                                tint = Things3Blue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "New Project",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Things3Blue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRowItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    selected: Boolean,
    indented: Boolean,
    emoji: String? = null,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(
                start = if (indented) 36.dp else 10.dp,
                end = 10.dp,
                top = 9.dp,
                bottom = 9.dp
            )
    ) {
        EntityGlyph(
            emoji = emoji,
            fallbackIcon = icon,
            tint = iconTint,
            size = 16.dp,
            badgeSize = 28.dp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected || !indented) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = TaskMasterIcons.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Two-step Date -> Time picker for scheduling a reminder on any calendar date and time.
 */
@Composable
internal fun CustomReminderDateTimePicker(
    initialEpochDay: Long?,
    onDismiss: () -> Unit,
    onConfirm: (triggerAtMillis: Long) -> Unit
) {
    val todayDay = remember { java.time.LocalDate.now().toEpochDay() }
    var pickedEpochDay by remember { mutableStateOf<Long?>(null) }

    val activeDay = pickedEpochDay
    if (activeDay == null) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = initialEpochDay ?: todayDay,
            confirmLabel = "Next",
            onDismiss = onDismiss,
            onConfirm = { chosenDay ->
                pickedEpochDay = chosenDay ?: todayDay
            }
        )
    } else {
        val defaultTime = remember(activeDay) {
            if (activeDay == todayDay) {
                java.time.LocalTime.now().plusHours(1)
            } else {
                java.time.LocalTime.of(9, 0)
            }
        }
        SimpleTimePickerDialog(
            title = "Remind · ${formatEpochDay(activeDay)}",
            initialHour = defaultTime.hour,
            initialMinute = defaultTime.minute,
            confirmLabel = "Set",
            dismissLabel = "Back",
            onDismiss = { pickedEpochDay = null },
            onConfirm = { hour, minute ->
                val triggerMillis = java.time.LocalDateTime.of(
                    java.time.LocalDate.ofEpochDay(activeDay),
                    java.time.LocalTime.of(hour, minute)
                ).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                onConfirm(triggerMillis)
            }
        )
    }
}

/**
 * Clean colorless tag selector + inline creator shared by Task Details and Full Composer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagSelectorSection(
    availableTagNames: List<String>,
    selectedTagNames: List<String>,
    onToggleTagName: (String) -> Unit,
    onCreateTagName: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val allDistinctNames = remember(availableTagNames, selectedTagNames) {
        (selectedTagNames + availableTagNames)
            .map { Tag.normalizeName(it) }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    val selectedSet = remember(selectedTagNames) {
        selectedTagNames.map { Tag.normalizeName(it) }.toSet()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (allDistinctNames.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allDistinctNames.forEach { tagName ->
                    val isSelected = tagName in selectedSet
                    ComposerPillChip(
                        label = "#$tagName",
                        selected = isSelected,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = { onToggleTagName(tagName) }
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "Add a tag (e.g. errands, 5min)...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = {
                                val normalized = Tag.normalizeName(inputText)
                                if (normalized.isNotEmpty()) {
                                    onCreateTagName(normalized)
                                    inputText = ""
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val normalizedPreview = Tag.normalizeName(inputText)
                val canAdd = normalizedPreview.isNotEmpty()
                val addBg = if (canAdd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                val addTint = if (canAdd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(addBg)
                        .clickable(enabled = canAdd) {
                            onCreateTagName(normalizedPreview)
                            inputText = ""
                        }
                ) {
                    Icon(
                        imageVector = TaskMasterIcons.Add,
                        contentDescription = "Add tag",
                        tint = addTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
