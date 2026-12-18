package com.suhaas.taskmaster.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.AttachmentType
import com.suhaas.taskmaster.domain.model.DraftAttachment
import com.suhaas.taskmaster.domain.model.DraftReminder
import com.suhaas.taskmaster.domain.model.NewTaskDraft
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.ProjectHeading
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.nlp.ParsedTaskInput
import com.suhaas.taskmaster.domain.nlp.ParsedTokenKind
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatMillisDateTime
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3DeadlineRed
import com.suhaas.taskmaster.ui.theme.Things3EveningIndigo
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

enum class ComposerStage {
    FAB,
    MINI,
    FULL
}

private enum class DetailAccordionRow {
    WHEN,
    DEADLINE,
    REPEAT,
    PRIORITY,
    BELONGS_TO,
    REMINDER,
    SUBTASKS,
    ATTACHMENTS
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddTaskComposerOverlay(
    stage: ComposerStage,
    onStageChange: (ComposerStage) -> Unit,
    initialPriority: Priority,
    defaultBucket: ScheduleBucket,
    defaultAreaId: Long?,
    defaultProjectId: Long?,
    areas: List<Area>,
    projects: List<Project>,
    headingsProvider: (Long) -> Flow<List<ProjectHeading>> = { flowOf(emptyList()) },
    onSaveDraft: (NewTaskDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val titleFocusRequester = remember { FocusRequester() }

    // Draft form state
    var titleText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var selectedBucket by remember { mutableStateOf(defaultBucket) }
    var scheduledEpochDay by remember { mutableStateOf<Long?>(null) }
    var scheduledTimeMinutes by remember { mutableStateOf<Int?>(null) }
    var deadlineEpochDay by remember { mutableStateOf<Long?>(null) }
    var selectedPriority by remember { mutableStateOf(initialPriority) }
    var selectedAreaId by remember { mutableStateOf(defaultAreaId) }
    var selectedProjectId by remember { mutableStateOf(defaultProjectId) }
    var selectedHeadingId by remember { mutableStateOf<Long?>(null) }
    var recurrenceRule by remember { mutableStateOf(RecurrenceRule()) }
    var draftSubtasks by remember { mutableStateOf<List<String>>(emptyList()) }
    var newSubtaskInput by remember { mutableStateOf("") }
    var draftReminders by remember { mutableStateOf<List<DraftReminder>>(emptyList()) }
    var draftAttachments by remember { mutableStateOf<List<DraftAttachment>>(emptyList()) }
    var nlpEnabled by remember { mutableStateOf(true) }

    var expandedRow by remember { mutableStateOf<DetailAccordionRow?>(null) }
    var showScheduleDatePicker by remember { mutableStateOf(false) }
    var showScheduleTimePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var showRecurrenceEndPicker by remember { mutableStateOf(false) }
    var showCustomReminderPicker by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }

    val headingsForProject by remember(selectedProjectId) {
        val pid = selectedProjectId
        if (pid != null) headingsProvider(pid) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val parsedInput = remember(titleText, nlpEnabled, areas, projects) {
        if (nlpEnabled && titleText.isNotBlank()) {
            TaskNaturalLanguageParser.parse(
                input = titleText,
                today = LocalDate.now(),
                areas = areas,
                projects = projects
            )
        } else {
            null
        }
    }

    fun resolveParsedReminder(
        parsed: ParsedTaskInput,
        resolvedDateEpochDay: Long?,
        resolvedTimeMinutes: Int?
    ): DraftReminder? {
        val nowMillis = System.currentTimeMillis()
        parsed.reminderRelativeFromNowMinutes?.let { mins ->
            return DraftReminder(
                triggerAtMillis = nowMillis + mins * 60_000L,
                offsetMinutesBefore = null
            )
        }
        parsed.reminderOffsetMinutesBefore?.let { offsetMins ->
            val baseDate = resolvedDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
            val baseTime = resolvedTimeMinutes?.let {
                LocalTime.of((it / 60).coerceIn(0, 23), (it % 60).coerceIn(0, 59))
            } ?: LocalTime.of(9, 0)
            val triggerMillis = LocalDateTime.of(baseDate, baseTime)
                .minusMinutes(offsetMins.toLong())
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            return DraftReminder(
                triggerAtMillis = triggerMillis,
                offsetMinutesBefore = offsetMins
            )
        }
        return null
    }

    fun applyParsedToManualDraft() {
        val parsed = parsedInput ?: return
        if (!parsed.hasMatches) return
        titleText = parsed.cleanTitle
        parsed.scheduleBucket?.let { selectedBucket = it }
        parsed.scheduledDateEpochDay?.let { scheduledEpochDay = it }
        parsed.scheduledTimeMinutes?.let { scheduledTimeMinutes = it }
        parsed.deadlineEpochDay?.let { deadlineEpochDay = it }
        parsed.priority?.let { selectedPriority = it }
        if (parsed.projectId != null) {
            selectedProjectId = parsed.projectId
            selectedAreaId = parsed.areaId
            selectedHeadingId = null
            if (parsed.scheduleBucket == null && selectedBucket == ScheduleBucket.INBOX) {
                selectedBucket = ScheduleBucket.ANYTIME
            }
        } else if (parsed.areaId != null) {
            selectedAreaId = parsed.areaId
            selectedProjectId = null
            selectedHeadingId = null
            if (parsed.scheduleBucket == null && selectedBucket == ScheduleBucket.INBOX) {
                selectedBucket = ScheduleBucket.ANYTIME
            }
        }
        parsed.recurrenceRule?.let { recurrenceRule = it }
        resolveParsedReminder(
            parsed = parsed,
            resolvedDateEpochDay = parsed.scheduledDateEpochDay ?: scheduledEpochDay,
            resolvedTimeMinutes = parsed.scheduledTimeMinutes ?: scheduledTimeMinutes
        )?.let { rem ->
            draftReminders = draftReminders + rem
        }
        nlpEnabled = false
    }

    fun resetDraft() {
        titleText = ""
        notesText = ""
        selectedBucket = defaultBucket
        scheduledEpochDay = when (defaultBucket) {
            ScheduleBucket.TODAY, ScheduleBucket.EVENING -> LocalDate.now().toEpochDay()
            ScheduleBucket.SCHEDULED -> LocalDate.now().plusDays(1).toEpochDay()
            else -> null
        }
        scheduledTimeMinutes = null
        deadlineEpochDay = null
        selectedPriority = initialPriority
        selectedAreaId = defaultAreaId
        selectedProjectId = defaultProjectId
        selectedHeadingId = null
        recurrenceRule = RecurrenceRule()
        draftSubtasks = emptyList()
        newSubtaskInput = ""
        draftReminders = emptyList()
        draftAttachments = emptyList()
        nlpEnabled = true
        expandedRow = null
    }

    fun closeToFab() {
        focusManager.clearFocus()
        keyboardController?.hide()
        onStageChange(ComposerStage.FAB)
    }

    fun commitSave() {
        if (titleText.isBlank()) return
        val parsed = parsedInput?.takeIf { nlpEnabled && it.hasMatches }
        val finalTitle = parsed?.cleanTitle ?: titleText.trim()
        val finalBucket = parsed?.scheduleBucket ?: run {
            val destAssigned = (parsed?.projectId ?: selectedProjectId) != null || (parsed?.areaId ?: selectedAreaId) != null
            if (destAssigned && selectedBucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else selectedBucket
        }
        val finalScheduledDay = parsed?.scheduledDateEpochDay ?: scheduledEpochDay
        val finalScheduledTime = parsed?.scheduledTimeMinutes ?: scheduledTimeMinutes
        val finalDeadlineDay = parsed?.deadlineEpochDay ?: deadlineEpochDay
        val finalPriority = parsed?.priority ?: selectedPriority
        val finalProjectId = parsed?.projectId ?: if (parsed?.areaId != null) null else selectedProjectId
        val finalAreaId = when {
            parsed?.projectId != null -> parsed.areaId
            parsed?.areaId != null -> parsed.areaId
            else -> selectedAreaId
        }
        val finalHeadingId = if (finalProjectId == selectedProjectId) selectedHeadingId else null
        val finalRecurrence = parsed?.recurrenceRule ?: recurrenceRule
        val parsedReminder = parsed?.let {
            resolveParsedReminder(it, finalScheduledDay, finalScheduledTime)
        }
        val finalReminders = if (parsedReminder != null) draftReminders + parsedReminder else draftReminders

        val pendingSubtask = newSubtaskInput.trim()
        val finalSubtasks = if (pendingSubtask.isNotEmpty()) draftSubtasks + pendingSubtask else draftSubtasks
        onSaveDraft(
            NewTaskDraft(
                title = finalTitle,
                notes = notesText.trim(),
                priority = finalPriority,
                scheduleBucket = finalBucket,
                scheduledDateEpochDay = finalScheduledDay,
                scheduledTimeMinutes = finalScheduledTime,
                deadlineEpochDay = finalDeadlineDay,
                areaId = finalAreaId,
                projectId = finalProjectId,
                headingId = finalHeadingId,
                recurrenceRule = finalRecurrence,
                subtasks = finalSubtasks,
                reminders = finalReminders,
                attachments = draftAttachments
            )
        )
        closeToFab()
    }

    // Synchronize FAB -> MINI visual morph with the first frame of the keyboard rising so the
    // mini card and keyboard appear together in one fluid motion (with a short fallback timeout
    // in case a hardware keyboard is connected and no soft IME appears).
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density)

    var previousStage by remember { mutableStateOf(stage) }
    var miniVisualReady by remember { mutableStateOf(stage != ComposerStage.FAB) }

    LaunchedEffect(stage) {
        when (stage) {
            ComposerStage.FAB -> {
                miniVisualReady = false
                focusManager.clearFocus()
                keyboardController?.hide()
                delay(280L)
                if (stage == ComposerStage.FAB) {
                    resetDraft()
                }
            }
            ComposerStage.MINI -> {
                val comingFromFab = previousStage == ComposerStage.FAB
                if (comingFromFab) {
                    resetDraft()
                    miniVisualReady = false
                } else {
                    miniVisualReady = true
                }
                // Wait a single frame for BasicTextField to attach, then immediately focus & show IME
                withFrameNanos { }
                runCatching { titleFocusRequester.requestFocus() }
                keyboardController?.show()
                if (comingFromFab) {
                    delay(150L)
                    miniVisualReady = true
                }
            }
            ComposerStage.FULL -> {
                miniVisualReady = true
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }
        previousStage = stage
    }

    LaunchedEffect(stage, imeBottomPx) {
        if (stage == ComposerStage.MINI && !miniVisualReady && imeBottomPx > 0) {
            miniVisualReady = true
        }
    }

    val visualStage = if (stage == ComposerStage.MINI && !miniVisualReady) {
        ComposerStage.FAB
    } else {
        stage
    }

    // Native Android Back gesture: FULL -> MINI -> FAB
    BackHandler(enabled = stage != ComposerStage.FAB) {
        when (stage) {
            ComposerStage.FULL -> onStageChange(ComposerStage.MINI)
            ComposerStage.MINI -> closeToFab()
            ComposerStage.FAB -> Unit
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider did not grant persistable permission; keep URI anyway.
            }
            val meta = queryAttachmentMetadata(context, uri)
            draftAttachments = draftAttachments + DraftAttachment(
                type = meta.type,
                uri = uri.toString(),
                displayName = meta.name,
                mimeType = meta.mimeType,
                sizeBytes = meta.sizeBytes
            )
        }
    }

    val effectiveBucket = parsedInput?.scheduleBucket ?: selectedBucket
    val effectiveScheduledEpochDay = parsedInput?.scheduledDateEpochDay ?: scheduledEpochDay
    val effectivePriority = parsedInput?.priority ?: selectedPriority

    val nlpSummaryText = remember(parsedInput) {
        val p = parsedInput?.takeIf { it.hasMatches } ?: return@remember ""
        buildList {
            p.scheduledDateEpochDay?.let { add(formatEpochDay(it)) }
                ?: p.scheduleBucket?.let { add(it.displayLabel()) }
            p.scheduledTimeMinutes?.let { add(formatTimeMinutes(it)) }
            p.deadlineEpochDay?.let { add("Due ${formatEpochDay(it)}") }
            p.recurrenceRule?.takeIf { it.isRecurring }?.let { rule ->
                val freq = rule.frequency?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Repeats"
                add(if (rule.interval == 1) freq else "Every ${rule.interval} ${intervalUnit(rule.frequency, rule.interval)}")
            }
            p.priority?.let { add("${it.label} priority") }
            p.matchedDestinationName?.let { add(it) }
            p.reminderOffsetMinutesBefore?.let { add("Remind ${it}m before") }
            p.reminderRelativeFromNowMinutes?.let { add("Remind in ${it}m") }
        }.joinToString(" · ")
    }

    val extraSummaryText = remember(
        selectedPriority,
        selectedAreaId,
        selectedProjectId,
        deadlineEpochDay,
        recurrenceRule,
        draftSubtasks,
        draftReminders,
        draftAttachments,
        areas,
        projects
    ) {
        buildList {
            if (selectedPriority != Priority.NONE) add("${selectedPriority.label} priority")
            projects.find { it.id == selectedProjectId }?.let { add(it.title) }
                ?: areas.find { it.id == selectedAreaId }?.let { add(it.title) }
            deadlineEpochDay?.let { add("Due ${formatEpochDay(it)}") }
            if (recurrenceRule.isRecurring) add("Repeats")
            if (draftSubtasks.isNotEmpty()) add("${draftSubtasks.size} subtasks")
            if (draftReminders.isNotEmpty()) add("${draftReminders.size} reminder${if (draftReminders.size > 1) "s" else ""}")
            if (draftAttachments.isNotEmpty()) add("${draftAttachments.size} attachment${if (draftAttachments.size > 1) "s" else ""}")
        }.joinToString(" · ")
    }

    val primaryHighlightColor = MaterialTheme.colorScheme.primary
    val nlpVisualTransformation = remember(parsedInput, primaryHighlightColor) {
        val spans = parsedInput?.spans.orEmpty()
        if (spans.isEmpty()) {
            VisualTransformation.None
        } else {
            VisualTransformation { text ->
                val highlighted = buildAnnotatedString {
                    append(text.text)
                    spans.forEach { span ->
                        val start = span.range.first.coerceIn(0, text.text.length)
                        val endExclusive = (span.range.last + 1).coerceIn(start, text.text.length)
                        if (endExclusive > start) {
                            val color = when (span.kind) {
                                ParsedTokenKind.SCHEDULE -> primaryHighlightColor
                                ParsedTokenKind.DEADLINE -> Things3DeadlineRed
                                ParsedTokenKind.RECURRENCE -> Things3EveningIndigo
                                ParsedTokenKind.PRIORITY -> Things3DeadlineRed
                                ParsedTokenKind.DESTINATION -> Things3AnytimeTeal
                                ParsedTokenKind.REMINDER -> Things3SomedayAmber
                            }
                            addStyle(
                                style = SpanStyle(
                                    color = color,
                                    background = color.copy(alpha = 0.14f),
                                    fontWeight = FontWeight.SemiBold
                                ),
                                start = start,
                                end = endExclusive
                            )
                        }
                    }
                }
                TransformedText(highlighted, OffsetMapping.Identity)
            }
        }
    }

    val scrimAlpha by animateFloatAsState(
        targetValue = when (visualStage) {
            ComposerStage.FAB -> 0f
            ComposerStage.MINI -> 0.50f
            ComposerStage.FULL -> 0.65f
        },
        animationSpec = TaskMasterMotion.emphasizedTween(280),
        label = "composerScrimAlpha"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val navBarBottom = with(density) { navBarBottomPx.toDp() }
        val imeBottom = with(density) { imeBottomPx.toDp() }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // Dimmed backdrop scrim (tap outside in MINI stage to collapse back to FAB)
        if (scrimAlpha > 0.01f) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .then(
                        if (stage == ComposerStage.MINI) {
                            Modifier.clickable(
                                interactionSource = scrimInteraction,
                                indication = null,
                                onClick = { closeToFab() }
                            )
                        } else {
                            Modifier
                        }
                    )
            )
        }

        val hasMiniSummaryRow = nlpSummaryText.isNotEmpty() || extraSummaryText.isNotEmpty()
        val desiredMiniHeight = if (hasMiniSummaryRow) 216.dp else 188.dp
        val maxSafeMiniHeight = (maxHeight - imeBottom - statusTop - 28.dp).coerceAtLeast(164.dp)
        val resolvedMiniHeight = desiredMiniHeight.coerceAtMost(maxSafeMiniHeight)

        val morphDurationMs = if (visualStage == ComposerStage.FULL || previousStage == ComposerStage.FULL) 320 else 280
        val containerWidth by animateDpAsState(
            targetValue = when (visualStage) {
                ComposerStage.FAB -> 56.dp
                ComposerStage.MINI -> (maxWidth - 24.dp).coerceAtLeast(240.dp)
                ComposerStage.FULL -> maxWidth
            },
            animationSpec = TaskMasterMotion.emphasizedTween(morphDurationMs),
            label = "composerWidth"
        )
        val containerHeight by animateDpAsState(
            targetValue = when (visualStage) {
                ComposerStage.FAB -> 56.dp
                ComposerStage.MINI -> resolvedMiniHeight
                ComposerStage.FULL -> maxHeight
            },
            animationSpec = TaskMasterMotion.emphasizedTween(morphDurationMs),
            label = "composerHeight"
        )
        val containerEndPadding by animateDpAsState(
            targetValue = when (visualStage) {
                ComposerStage.FAB -> 16.dp
                ComposerStage.MINI -> 12.dp
                ComposerStage.FULL -> 0.dp
            },
            animationSpec = TaskMasterMotion.emphasizedTween(morphDurationMs),
            label = "composerEndPad"
        )
        // Drive IME bottom offset directly (no double-animation lag!) so the mini card stays
        // frame-locked 12dp above the rising/falling soft keyboard, while smoothly interpolating
        // to 0dp when expanding to FULL screen.
        val fullProgress by animateFloatAsState(
            targetValue = if (visualStage == ComposerStage.FULL) 1f else 0f,
            animationSpec = TaskMasterMotion.emphasizedTween(320),
            label = "composerFullProgress"
        )
        val liveImeAdjustedBottom = maxOf(16.dp + navBarBottom, 12.dp + imeBottom)
        val containerBottomPadding = lerp(liveImeAdjustedBottom, 0.dp, fullProgress)

        val containerCorner by animateDpAsState(
            targetValue = when (visualStage) {
                ComposerStage.FAB -> 28.dp
                ComposerStage.MINI -> 22.dp
                ComposerStage.FULL -> 0.dp
            },
            animationSpec = TaskMasterMotion.emphasizedTween(morphDurationMs),
            label = "composerCorner"
        )
        val containerColor by animateColorAsState(
            targetValue = when (visualStage) {
                ComposerStage.FAB -> MaterialTheme.colorScheme.primary
                ComposerStage.MINI -> MaterialTheme.colorScheme.surface
                ComposerStage.FULL -> MaterialTheme.colorScheme.background
            },
            animationSpec = TaskMasterMotion.emphasizedTween(260),
            label = "composerBg"
        )
        val containerElevation by animateDpAsState(
            targetValue = when (visualStage) {
                ComposerStage.FAB -> 6.dp
                ComposerStage.MINI -> 14.dp
                ComposerStage.FULL -> 0.dp
            },
            animationSpec = TaskMasterMotion.emphasizedTween(260),
            label = "composerElev"
        )
        val plusAlpha by animateFloatAsState(
            targetValue = if (visualStage == ComposerStage.FAB) 1f else 0f,
            animationSpec = TaskMasterMotion.emphasizedTween(130),
            label = "fabPlusAlpha"
        )
        val plusRotation by animateFloatAsState(
            targetValue = if (visualStage == ComposerStage.FAB) 0f else 90f,
            animationSpec = TaskMasterMotion.emphasizedTween(220),
            label = "fabPlusRot"
        )
        val contentAlpha by animateFloatAsState(
            targetValue = if (visualStage == ComposerStage.FAB) 0f else 1f,
            animationSpec = TaskMasterMotion.emphasizedTween(200),
            label = "composerContentAlpha"
        )

        val fabInteraction = remember { MutableInteractionSource() }
        val isFab = stage == ComposerStage.FAB

        Surface(
            color = containerColor,
            shape = RoundedCornerShape(containerCorner),
            shadowElevation = containerElevation,
            border = if (visualStage == ComposerStage.MINI) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            } else {
                null
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = containerEndPadding, bottom = containerBottomPadding)
                .width(containerWidth)
                .height(containerHeight)
                .then(
                    if (isFab) {
                        Modifier
                            .pressScale(fabInteraction, pressedScale = 0.88f)
                            .clip(RoundedCornerShape(containerCorner))
                            .clickable(
                                interactionSource = fabInteraction,
                                indication = null,
                                onClick = { onStageChange(ComposerStage.MINI) }
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Stage 0: Circular FAB '+' icon
                if (plusAlpha > 0.01f) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = plusAlpha
                                rotationZ = plusRotation
                            }
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Add,
                            contentDescription = "Add task",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Stage 1 (Mini Floating Card) & Stage 2 (Full-Screen Composer)
                if (stage != ComposerStage.FAB) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = contentAlpha }
                    ) {
                        // Stage 2 Top Bar
                        AnimatedVisibility(
                            visible = stage == ComposerStage.FULL,
                            enter = expandVertically(TaskMasterMotion.emphasizedTween(260)) + fadeIn(),
                            exit = shrinkVertically(TaskMasterMotion.emphasizedTween(180)) + fadeOut()
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    TextButton(onClick = { onStageChange(ComposerStage.MINI) }) {
                                        Icon(
                                            imageVector = TaskMasterIcons.ChevronLeft,
                                            contentDescription = "Back to mini card",
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text("Mini")
                                    }
                                    Text(
                                        text = "New Task",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Button(
                                        onClick = { commitSave() },
                                        enabled = titleText.isNotBlank(),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("Save", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        // Shared Title + Tiny Current Bucket Pill + Notes (anchored seamlessly across Stage 1 & 2)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val ringColor by animateColorAsState(
                                    targetValue = if (effectivePriority == Priority.NONE) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        effectivePriority.displayColor()
                                    },
                                    animationSpec = TaskMasterMotion.emphasizedTween(180),
                                    label = "composerRingColor"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .border(2.dp, ringColor, CircleShape)
                                )
                                Spacer(Modifier.width(12.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (titleText.isEmpty()) {
                                        Text(
                                            text = "New To-Do...",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f)
                                        )
                                    }
                                    BasicTextField(
                                        value = titleText,
                                        onValueChange = { titleText = it },
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        visualTransformation = if (stage == ComposerStage.MINI) nlpVisualTransformation else VisualTransformation.None,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = if (stage == ComposerStage.MINI) ImeAction.Done else ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (stage == ComposerStage.MINI && titleText.isNotBlank()) {
                                                    commitSave()
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(titleFocusRequester)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                CurrentBucketPill(
                                    bucket = effectiveBucket,
                                    scheduledEpochDay = effectiveScheduledEpochDay,
                                    onClick = {
                                        applyParsedToManualDraft()
                                        expandedRow = DetailAccordionRow.WHEN
                                        if (stage == ComposerStage.MINI) {
                                            onStageChange(ComposerStage.FULL)
                                        }
                                    }
                                )
                            }

                            // Notes input aligned under title
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 32.dp)
                            ) {
                                if (notesText.isEmpty()) {
                                    Text(
                                        text = "Add notes...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                    )
                                }
                                BasicTextField(
                                    value = notesText,
                                    onValueChange = { notesText = it },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    maxLines = if (stage == ComposerStage.FULL) 5 else 2,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (stage == ComposerStage.MINI && nlpSummaryText.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 32.dp, top = 2.dp)
                                ) {
                                    Text(
                                        text = nlpSummaryText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Keep text",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { nlpEnabled = false }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (stage == ComposerStage.MINI && extraSummaryText.isNotEmpty()) {
                                Text(
                                    text = extraSummaryText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 32.dp, top = 2.dp)
                                )
                            }
                        }

                        // Stage 2 Heading-Free Style A Grouped Cards (scrolls cleanly with IME support)
                        AnimatedVisibility(
                            visible = stage == ComposerStage.FULL,
                            enter = fadeIn(TaskMasterMotion.emphasizedTween(260)),
                            exit = fadeOut(TaskMasterMotion.emphasizedTween(120)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .imePadding()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 4.dp, bottom = 28.dp)
                            ) {
                                // Group 1: When · Deadline · Repeat
                                GroupedDetailsCard {
                                    val whenValue = buildString {
                                        append(
                                            scheduledEpochDay?.let { formatEpochDay(it) }
                                                ?: selectedBucket.displayLabel()
                                        )
                                        scheduledTimeMinutes?.let { append(" · ${formatTimeMinutes(it)}") }
                                    }
                                    AccordionDetailRow(
                                        icon = bucketIcon(selectedBucket),
                                        iconTint = selectedBucket.accentColor(),
                                        label = "When",
                                        value = whenValue,
                                        isConfigured = selectedBucket != ScheduleBucket.INBOX || scheduledEpochDay != null || scheduledTimeMinutes != null,
                                        expanded = expandedRow == DetailAccordionRow.WHEN,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.WHEN) null else DetailAccordionRow.WHEN
                                        }
                                    ) {
                                        val todayDay = LocalDate.now().toEpochDay()
                                        val tomorrowDay = todayDay + 1
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                ScheduleBucket.INBOX to null,
                                                ScheduleBucket.TODAY to todayDay,
                                                ScheduleBucket.EVENING to todayDay,
                                                ScheduleBucket.SCHEDULED to tomorrowDay,
                                                ScheduleBucket.ANYTIME to null,
                                                ScheduleBucket.SOMEDAY to null
                                            ).forEach { (bucket, day) ->
                                                val label = if (bucket == ScheduleBucket.SCHEDULED) "Tomorrow" else bucket.displayLabel()
                                                val selected = if (bucket == ScheduleBucket.SCHEDULED) {
                                                    selectedBucket == ScheduleBucket.SCHEDULED && scheduledEpochDay == tomorrowDay
                                                } else {
                                                    selectedBucket == bucket && (day == null || scheduledEpochDay == day)
                                                }
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        selectedBucket = bucket
                                                        scheduledEpochDay = day
                                                    },
                                                    label = { Text(label) }
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AssistChip(
                                                onClick = { showScheduleDatePicker = true },
                                                label = { Text(scheduledEpochDay?.let { "Date: ${formatEpochDay(it)}" } ?: "Pick Date") },
                                                leadingIcon = { Icon(TaskMasterIcons.DateRange, null, Modifier.size(16.dp)) }
                                            )
                                            AssistChip(
                                                onClick = { showScheduleTimePicker = true },
                                                label = { Text(scheduledTimeMinutes?.let { formatTimeMinutes(it) } ?: "Set Time") },
                                                leadingIcon = { Icon(TaskMasterIcons.Schedule, null, Modifier.size(16.dp)) }
                                            )
                                            if (scheduledTimeMinutes != null) {
                                                AssistChip(
                                                    onClick = { scheduledTimeMinutes = null },
                                                    label = { Text("Clear time") }
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Event,
                                        iconTint = Things3DeadlineRed,
                                        label = "Deadline",
                                        value = deadlineEpochDay?.let { formatEpochDay(it) } ?: "None",
                                        isConfigured = deadlineEpochDay != null,
                                        expanded = expandedRow == DetailAccordionRow.DEADLINE,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.DEADLINE) null else DetailAccordionRow.DEADLINE
                                        }
                                    ) {
                                        val todayDay = LocalDate.now().toEpochDay()
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                "None" to null,
                                                "Today" to todayDay,
                                                "Tomorrow" to (todayDay + 1),
                                                "Next Week" to (todayDay + 7)
                                            ).forEach { (label, day) ->
                                                FilterChip(
                                                    selected = deadlineEpochDay == day,
                                                    onClick = { deadlineEpochDay = day },
                                                    label = { Text(label) }
                                                )
                                            }
                                            AssistChip(
                                                onClick = { showDeadlinePicker = true },
                                                label = { Text("Pick Date") },
                                                leadingIcon = { Icon(TaskMasterIcons.DateRange, null, Modifier.size(16.dp)) }
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    val repeatSummary = if (!recurrenceRule.isRecurring) {
                                        "Off"
                                    } else {
                                        val freq = recurrenceRule.frequency?.name?.lowercase()
                                            ?.replaceFirstChar { it.uppercase() } ?: "Daily"
                                        if (recurrenceRule.interval == 1) freq else "Every ${recurrenceRule.interval} ${intervalUnit(recurrenceRule.frequency, recurrenceRule.interval)}"
                                    }
                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Repeat,
                                        iconTint = Things3EveningIndigo,
                                        label = "Repeat",
                                        value = repeatSummary,
                                        isConfigured = recurrenceRule.isRecurring,
                                        expanded = expandedRow == DetailAccordionRow.REPEAT,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.REPEAT) null else DetailAccordionRow.REPEAT
                                        }
                                    ) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(
                                                RecurrenceMode.NONE to "Off",
                                                RecurrenceMode.FIXED_SCHEDULE to "Fixed",
                                                RecurrenceMode.AFTER_COMPLETION to "After Completion"
                                            ).forEach { (mode, label) ->
                                                FilterChip(
                                                    selected = recurrenceRule.mode == mode,
                                                    onClick = {
                                                        recurrenceRule = if (mode == RecurrenceMode.NONE) {
                                                            RecurrenceRule()
                                                        } else {
                                                            recurrenceRule.copy(
                                                                mode = mode,
                                                                frequency = recurrenceRule.frequency ?: RecurrenceFrequency.DAILY,
                                                                interval = recurrenceRule.interval.coerceAtLeast(1)
                                                            )
                                                        }
                                                    },
                                                    label = { Text(label) }
                                                )
                                            }
                                        }
                                        AnimatedVisibility(visible = recurrenceRule.mode != RecurrenceMode.NONE) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(top = 8.dp)
                                            ) {
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    RecurrenceFrequency.entries.forEach { freq ->
                                                        FilterChip(
                                                            selected = recurrenceRule.frequency == freq,
                                                            onClick = { recurrenceRule = recurrenceRule.copy(frequency = freq) },
                                                            label = { Text(freq.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                                        )
                                                    }
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "Every ${recurrenceRule.interval} ${intervalUnit(recurrenceRule.frequency, recurrenceRule.interval)}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    OutlinedButton(
                                                        onClick = {
                                                            recurrenceRule = recurrenceRule.copy(
                                                                interval = (recurrenceRule.interval - 1).coerceAtLeast(1)
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                    ) { Text("-") }
                                                    Spacer(Modifier.width(6.dp))
                                                    OutlinedButton(
                                                        onClick = {
                                                            recurrenceRule = recurrenceRule.copy(
                                                                interval = (recurrenceRule.interval + 1).coerceAtMost(365)
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                    ) { Text("+") }
                                                }
                                                if (recurrenceRule.mode == RecurrenceMode.FIXED_SCHEDULE &&
                                                    recurrenceRule.frequency == RecurrenceFrequency.WEEKLY
                                                ) {
                                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        DayOfWeek.entries.forEach { day ->
                                                            val picked = day in recurrenceRule.daysOfWeek
                                                            FilterChip(
                                                                selected = picked,
                                                                onClick = {
                                                                    val updated = if (picked) recurrenceRule.daysOfWeek - day else recurrenceRule.daysOfWeek + day
                                                                    recurrenceRule = recurrenceRule.copy(daysOfWeek = updated)
                                                                },
                                                                label = {
                                                                    Text(day.getDisplayName(TextStyle.NARROW, Locale.getDefault()))
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    AssistChip(
                                                        onClick = { showRecurrenceEndPicker = true },
                                                        label = {
                                                            Text(recurrenceRule.endDateEpochDay?.let { "Ends ${formatEpochDay(it)}" } ?: "No end date")
                                                        }
                                                    )
                                                    if (recurrenceRule.endDateEpochDay != null) {
                                                        AssistChip(
                                                            onClick = { recurrenceRule = recurrenceRule.copy(endDateEpochDay = null) },
                                                            label = { Text("Clear end") }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Group 2: Priority · Belongs To
                                GroupedDetailsCard {
                                    AccordionDetailRow(
                                        icon = selectedPriority.flagIcon(),
                                        iconTint = selectedPriority.displayColor(),
                                        label = "Priority",
                                        value = selectedPriority.label,
                                        isConfigured = selectedPriority != Priority.NONE,
                                        expanded = expandedRow == DetailAccordionRow.PRIORITY,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.PRIORITY) null else DetailAccordionRow.PRIORITY
                                        }
                                    ) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Priority.entries.forEach { priority ->
                                                FilterChip(
                                                    selected = selectedPriority == priority,
                                                    onClick = { selectedPriority = priority },
                                                    label = { Text(priority.label) },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = priority.flagIcon(),
                                                            contentDescription = null,
                                                            tint = priority.displayColor(),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    val belongsLabel = remember(selectedAreaId, selectedProjectId, selectedHeadingId, areas, projects, headingsForProject) {
                                        val proj = projects.find { it.id == selectedProjectId }
                                        val area = areas.find { it.id == (proj?.areaId ?: selectedAreaId) }
                                        val heading = headingsForProject.find { it.id == selectedHeadingId }
                                        when {
                                            proj != null && heading != null -> "${proj.title} · ${heading.title}"
                                            proj != null -> proj.title
                                            area != null -> area.title
                                            else -> "Inbox"
                                        }
                                    }
                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Folder,
                                        iconTint = Things3AnytimeTeal,
                                        label = "Belongs To",
                                        value = belongsLabel,
                                        isConfigured = selectedAreaId != null || selectedProjectId != null,
                                        expanded = expandedRow == DetailAccordionRow.BELONGS_TO,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.BELONGS_TO) null else DetailAccordionRow.BELONGS_TO
                                        }
                                    ) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(
                                                selected = selectedAreaId == null && selectedProjectId == null,
                                                onClick = {
                                                    selectedAreaId = null
                                                    selectedProjectId = null
                                                    selectedHeadingId = null
                                                },
                                                label = { Text("Inbox") }
                                            )
                                            areas.forEach { area ->
                                                FilterChip(
                                                    selected = selectedAreaId == area.id && selectedProjectId == null,
                                                    onClick = {
                                                        selectedAreaId = area.id
                                                        selectedProjectId = null
                                                        selectedHeadingId = null
                                                        if (selectedBucket == ScheduleBucket.INBOX) {
                                                            selectedBucket = ScheduleBucket.ANYTIME
                                                        }
                                                    },
                                                    label = { Text(area.title) }
                                                )
                                            }
                                            projects.forEach { project ->
                                                FilterChip(
                                                    selected = selectedProjectId == project.id,
                                                    onClick = {
                                                        selectedProjectId = project.id
                                                        selectedAreaId = project.areaId
                                                        selectedHeadingId = null
                                                        if (selectedBucket == ScheduleBucket.INBOX) {
                                                            selectedBucket = ScheduleBucket.ANYTIME
                                                        }
                                                    },
                                                    label = { Text(project.title) }
                                                )
                                            }
                                        }
                                        if (selectedProjectId != null && headingsForProject.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FilterChip(
                                                    selected = selectedHeadingId == null,
                                                    onClick = { selectedHeadingId = null },
                                                    label = { Text("No Heading") }
                                                )
                                                headingsForProject.forEach { heading ->
                                                    FilterChip(
                                                        selected = selectedHeadingId == heading.id,
                                                        onClick = { selectedHeadingId = heading.id },
                                                        label = { Text(heading.title) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Group 3: Reminder · Subtasks · Attachments
                                GroupedDetailsCard {
                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.NotificationsActive,
                                        iconTint = Things3SomedayAmber,
                                        label = "Reminder",
                                        value = if (draftReminders.isEmpty()) "None" else "${draftReminders.size} set",
                                        isConfigured = draftReminders.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.REMINDER,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.REMINDER) null else DetailAccordionRow.REMINDER
                                        }
                                    ) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AssistChip(
                                                onClick = {
                                                    draftReminders = draftReminders + DraftReminder(
                                                        triggerAtMillis = System.currentTimeMillis() + 15 * 60_000L,
                                                        offsetMinutesBefore = 15
                                                    )
                                                },
                                                label = { Text("In 15m") }
                                            )
                                            AssistChip(
                                                onClick = {
                                                    draftReminders = draftReminders + DraftReminder(
                                                        triggerAtMillis = System.currentTimeMillis() + 60 * 60_000L,
                                                        offsetMinutesBefore = 60
                                                    )
                                                },
                                                label = { Text("In 1h") }
                                            )
                                            AssistChip(
                                                onClick = {
                                                    val tomorrow9Am = LocalDateTime.of(
                                                        LocalDate.now().plusDays(1),
                                                        LocalTime.of(9, 0)
                                                    ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                                    draftReminders = draftReminders + DraftReminder(tomorrow9Am, null)
                                                },
                                                label = { Text("Tomorrow 9 AM") }
                                            )
                                            AssistChip(
                                                onClick = { showCustomReminderPicker = true },
                                                label = { Text("Custom time") }
                                            )
                                        }
                                        draftReminders.forEachIndexed { idx, reminder ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = TaskMasterIcons.NotificationsActive,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = formatMillisDateTime(reminder.triggerAtMillis),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                AnimatedIconButton(
                                                    onClick = { draftReminders = draftReminders.filterIndexed { i, _ -> i != idx } },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(TaskMasterIcons.Close, contentDescription = "Remove reminder", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Checklist,
                                        iconTint = Things3Blue,
                                        label = "Subtasks",
                                        value = if (draftSubtasks.isEmpty()) "Add" else "${draftSubtasks.size} items",
                                        isConfigured = draftSubtasks.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.SUBTASKS,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.SUBTASKS) null else DetailAccordionRow.SUBTASKS
                                        }
                                    ) {
                                        draftSubtasks.forEachIndexed { idx, sub ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = sub,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                AnimatedIconButton(
                                                    onClick = { draftSubtasks = draftSubtasks.filterIndexed { i, _ -> i != idx } },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(TaskMasterIcons.Close, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 6.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = newSubtaskInput,
                                                onValueChange = { newSubtaskInput = it },
                                                placeholder = { Text("New subtask") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(
                                                    capitalization = KeyboardCapitalization.Sentences,
                                                    imeAction = ImeAction.Done
                                                ),
                                                keyboardActions = KeyboardActions(
                                                    onDone = {
                                                        if (newSubtaskInput.isNotBlank()) {
                                                            draftSubtasks = draftSubtasks + newSubtaskInput.trim()
                                                            newSubtaskInput = ""
                                                        }
                                                    }
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            AnimatedIconButton(
                                                onClick = {
                                                    if (newSubtaskInput.isNotBlank()) {
                                                        draftSubtasks = draftSubtasks + newSubtaskInput.trim()
                                                        newSubtaskInput = ""
                                                    }
                                                }
                                            ) {
                                                Icon(TaskMasterIcons.Add, contentDescription = "Add subtask")
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.AttachFile,
                                        iconTint = MaterialTheme.colorScheme.secondary,
                                        label = "Attachments",
                                        value = if (draftAttachments.isEmpty()) "File / Link" else "${draftAttachments.size} added",
                                        isConfigured = draftAttachments.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.ATTACHMENTS,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.ATTACHMENTS) null else DetailAccordionRow.ATTACHMENTS
                                        }
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { openDocumentLauncher.launch(arrayOf("*/*")) }) {
                                                Icon(TaskMasterIcons.AttachFile, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Add File")
                                            }
                                            OutlinedButton(onClick = { showLinkDialog = true }) {
                                                Icon(TaskMasterIcons.Link, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Add Link")
                                            }
                                        }
                                        draftAttachments.forEachIndexed { idx, att ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when (att.type) {
                                                        AttachmentType.IMAGE -> TaskMasterIcons.Image
                                                        AttachmentType.AUDIO -> TaskMasterIcons.AudioFile
                                                        AttachmentType.LINK -> TaskMasterIcons.Link
                                                        AttachmentType.FILE -> TaskMasterIcons.AttachFile
                                                    },
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = att.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                AnimatedIconButton(
                                                    onClick = { draftAttachments = draftAttachments.filterIndexed { i, _ -> i != idx } },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(TaskMasterIcons.Close, contentDescription = "Remove attachment", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (stage == ComposerStage.MINI) {
                            Spacer(Modifier.weight(1f))
                        }

                        // Stage 1 Compact Footer: '+ Add details' + 'Save'
                        AnimatedVisibility(
                            visible = stage == ComposerStage.MINI,
                            enter = fadeIn(TaskMasterMotion.emphasizedTween(200)),
                            exit = fadeOut(TaskMasterMotion.emphasizedTween(100))
                        ) {
                            Column {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    val detailsInteraction = remember { MutableInteractionSource() }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .pressScale(detailsInteraction, pressedScale = 0.94f)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = detailsInteraction,
                                                indication = null,
                                                onClick = {
                                                    applyParsedToManualDraft()
                                                    onStageChange(ComposerStage.FULL)
                                                }
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = TaskMasterIcons.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Add details",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    val saveInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = { commitSave() },
                                        enabled = titleText.isNotBlank(),
                                        shape = CircleShape,
                                        interactionSource = saveInteraction,
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.pressScale(saveInteraction, pressedScale = 0.94f)
                                    ) {
                                        Text("Save", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Pickers for Stage 2
    if (showScheduleDatePicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = scheduledEpochDay,
            onDismiss = { showScheduleDatePicker = false },
            onConfirm = { pickedDay ->
                scheduledEpochDay = pickedDay
                if (pickedDay != null) {
                    val today = LocalDate.now().toEpochDay()
                    selectedBucket = if (pickedDay <= today) ScheduleBucket.TODAY else ScheduleBucket.SCHEDULED
                }
                showScheduleDatePicker = false
            }
        )
    }

    if (showDeadlinePicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = deadlineEpochDay,
            onDismiss = { showDeadlinePicker = false },
            onConfirm = { pickedDay ->
                deadlineEpochDay = pickedDay
                showDeadlinePicker = false
            }
        )
    }

    if (showRecurrenceEndPicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = recurrenceRule.endDateEpochDay,
            onDismiss = { showRecurrenceEndPicker = false },
            onConfirm = { pickedDay ->
                recurrenceRule = recurrenceRule.copy(endDateEpochDay = pickedDay)
                showRecurrenceEndPicker = false
            }
        )
    }

    if (showScheduleTimePicker) {
        val initialMinutes = scheduledTimeMinutes ?: (9 * 60)
        SimpleTimePickerDialog(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            onDismiss = { showScheduleTimePicker = false },
            onConfirm = { hour, minute ->
                scheduledTimeMinutes = hour * 60 + minute
                showScheduleTimePicker = false
            }
        )
    }

    if (showCustomReminderPicker) {
        val nowPlus1 = LocalTime.now().plusHours(1)
        SimpleTimePickerDialog(
            initialHour = nowPlus1.hour,
            initialMinute = nowPlus1.minute,
            onDismiss = { showCustomReminderPicker = false },
            onConfirm = { hour, minute ->
                val baseDate = scheduledEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
                var candidate = LocalDateTime.of(baseDate, LocalTime.of(hour, minute))
                if (candidate.isBefore(LocalDateTime.now())) {
                    candidate = candidate.plusDays(1)
                }
                val triggerMillis = candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                draftReminders = draftReminders + DraftReminder(triggerMillis, null)
                showCustomReminderPicker = false
            }
        )
    }

    if (showLinkDialog) {
        var urlText by remember { mutableStateOf("") }
        var labelText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Add Link Attachment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        label = { Text("URL (https://...)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Display name (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (urlText.isNotBlank()) {
                            val normalizedUrl = normalizeAttachmentUrl(urlText)
                            draftAttachments = draftAttachments + DraftAttachment(
                                type = AttachmentType.LINK,
                                uri = normalizedUrl,
                                displayName = labelText.trim().ifBlank { urlText.trim() }
                            )
                            showLinkDialog = false
                        }
                    },
                    enabled = urlText.isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CurrentBucketPill(
    bucket: ScheduleBucket,
    scheduledEpochDay: Long?,
    onClick: () -> Unit
) {
    val accent = bucket.accentColor()
    val label = if (bucket == ScheduleBucket.SCHEDULED && scheduledEpochDay != null) {
        formatEpochDay(scheduledEpochDay)
    } else {
        bucket.displayLabel()
    }
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = bucketIcon(bucket),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GroupedDetailsCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun AccordionDetailRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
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
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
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
                color = if (isConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = TaskMasterIcons.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .size(18.dp)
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
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                content = expandedContent
            )
        }
    }
}

private fun bucketIcon(bucket: ScheduleBucket): ImageVector = when (bucket) {
    ScheduleBucket.INBOX -> TaskMasterIcons.Inbox
    ScheduleBucket.TODAY -> TaskMasterIcons.Star
    ScheduleBucket.EVENING -> TaskMasterIcons.NightsStay
    ScheduleBucket.SCHEDULED -> TaskMasterIcons.DateRange
    ScheduleBucket.ANYTIME -> TaskMasterIcons.Layers
    ScheduleBucket.SOMEDAY -> TaskMasterIcons.Archive
}
