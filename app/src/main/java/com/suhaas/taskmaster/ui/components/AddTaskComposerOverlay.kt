package com.suhaas.taskmaster.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suhaas.taskmaster.audio.LocalFeedbackManager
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
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.domain.nlp.ActiveAutocompleteTrigger
import com.suhaas.taskmaster.domain.nlp.AutocompleteSuggestion
import com.suhaas.taskmaster.domain.nlp.AutocompleteTriggerKind
import com.suhaas.taskmaster.domain.nlp.ComposerTokenAutocomplete
import com.suhaas.taskmaster.domain.nlp.ParsedTaskInput
import com.suhaas.taskmaster.domain.nlp.ParsedTokenKind
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.screens.formatEpochDay
import com.suhaas.taskmaster.ui.screens.formatMillisDateTime
import com.suhaas.taskmaster.ui.screens.formatTimeMinutes
import com.suhaas.taskmaster.ui.theme.LocalAppPreferences
import com.suhaas.taskmaster.ui.theme.LocalIsEInkTheme
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3DeadlineRed
import com.suhaas.taskmaster.ui.theme.Things3EveningIndigo
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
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
    TAGS,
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
    defaultScheduledEpochDay: Long? = null,
    defaultScheduledTimeMinutes: Int? = null,
    defaultEndTimeMinutes: Int? = null,
    defaultAreaId: Long?,
    defaultProjectId: Long?,
    areas: List<Area>,
    projects: List<Project>,
    availableTags: List<Tag> = emptyList(),
    headingsProvider: (Long) -> Flow<List<ProjectHeading>> = { flowOf(emptyList()) },
    onCreateArea: (String, (Long) -> Unit) -> Unit = { _, _ -> },
    onCreateProject: (String, Long?, (Long) -> Unit) -> Unit = { _, _, _ -> },
    onSaveDraft: (NewTaskDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val appPrefs = LocalAppPreferences.current
    val isEInk = LocalIsEInkTheme.current
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val titleFocusRequester = remember { FocusRequester() }

    // Draft form state
    var titleFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    val titleText = titleFieldValue.text
    fun updateTitleText(newText: String) {
        titleFieldValue = TextFieldValue(newText, selection = TextRange(newText.length))
    }
    var notesText by remember { mutableStateOf("") }
    var selectedBucket by remember { mutableStateOf(defaultBucket) }
    var scheduledEpochDay by remember { mutableStateOf<Long?>(null) }
    var scheduledTimeMinutes by remember { mutableStateOf<Int?>(null) }
    var endEpochDay by remember { mutableStateOf<Long?>(null) }
    var endTimeMinutes by remember { mutableStateOf<Int?>(null) }
    var deadlineEpochDay by remember { mutableStateOf<Long?>(null) }
    var deadlineTimeMinutes by remember { mutableStateOf<Int?>(null) }
    var selectedPriority by remember { mutableStateOf(initialPriority) }
    var selectedAreaId by remember { mutableStateOf(defaultAreaId) }
    var selectedProjectId by remember { mutableStateOf(defaultProjectId) }
    var selectedHeadingId by remember { mutableStateOf<Long?>(null) }
    var recurrenceRule by remember { mutableStateOf(RecurrenceRule()) }
    var draftSubtasks by remember { mutableStateOf<List<String>>(emptyList()) }
    var newSubtaskInput by remember { mutableStateOf("") }
    var draftReminders by remember { mutableStateOf<List<DraftReminder>>(emptyList()) }
    var draftAttachments by remember { mutableStateOf<List<DraftAttachment>>(emptyList()) }
    var draftTagNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var nlpEnabled by remember(appPrefs.nlpEnabledByDefault) { mutableStateOf(appPrefs.nlpEnabledByDefault) }
    var rapidAddedCount by remember { mutableIntStateOf(0) }

    var expandedRow by remember { mutableStateOf<DetailAccordionRow?>(null) }
    var showScheduleDatePicker by remember { mutableStateOf(false) }
    var showScheduleTimePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showDeadlinePicker by remember { mutableStateOf(false) }
    var showDeadlineTimePicker by remember { mutableStateOf(false) }
    var showRecurrenceEndPicker by remember { mutableStateOf(false) }
    var showCustomReminderPicker by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var showAreaProjectPicker by remember { mutableStateOf(false) }

    val headingsForProject by remember(selectedProjectId) {
        val pid = selectedProjectId
        if (pid != null) headingsProvider(pid) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val parsedInput = remember(titleText, nlpEnabled, areas, projects, appPrefs.startOfWeek) {
        if (nlpEnabled && titleText.isNotBlank()) {
            TaskNaturalLanguageParser.parse(
                input = titleText,
                today = LocalDate.now(),
                areas = areas,
                projects = projects,
                weekStartDay = appPrefs.startOfWeek.dayOfWeek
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
        updateTitleText(parsed.cleanTitle)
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
        if (parsed.tagNames.isNotEmpty()) {
            draftTagNames = (draftTagNames + parsed.tagNames).distinct()
        }
        resolveParsedReminder(
            parsed = parsed,
            resolvedDateEpochDay = parsed.scheduledDateEpochDay ?: scheduledEpochDay,
            resolvedTimeMinutes = parsed.scheduledTimeMinutes ?: scheduledTimeMinutes
        )?.let { rem ->
            draftReminders = draftReminders + rem
        }
        nlpEnabled = false
    }

    fun resetDraft(preserveDayOnly: Boolean = false) {
        val todayEpoch = LocalDate.now().toEpochDay()
        updateTitleText("")
        notesText = ""
        val resolvedDefaultDay = defaultScheduledEpochDay ?: when (defaultBucket) {
            ScheduleBucket.TODAY, ScheduleBucket.EVENING -> todayEpoch
            ScheduleBucket.SCHEDULED -> todayEpoch + 1L
            else -> null
        }
        selectedBucket = when {
            defaultScheduledEpochDay != null && defaultScheduledEpochDay > todayEpoch -> ScheduleBucket.SCHEDULED
            defaultScheduledEpochDay != null && defaultScheduledEpochDay <= todayEpoch -> ScheduleBucket.TODAY
            else -> defaultBucket
        }
        scheduledEpochDay = resolvedDefaultDay
        scheduledTimeMinutes = if (preserveDayOnly) null else defaultScheduledTimeMinutes
        endEpochDay = if (!preserveDayOnly && defaultEndTimeMinutes != null) resolvedDefaultDay else null
        endTimeMinutes = if (preserveDayOnly) null else defaultEndTimeMinutes
        deadlineEpochDay = null
        deadlineTimeMinutes = null
        selectedPriority = initialPriority
        selectedAreaId = defaultAreaId
        selectedProjectId = defaultProjectId
        selectedHeadingId = null
        recurrenceRule = RecurrenceRule()
        draftSubtasks = emptyList()
        newSubtaskInput = ""
        draftReminders = emptyList()
        draftAttachments = emptyList()
        draftTagNames = emptyList()
        nlpEnabled = appPrefs.nlpEnabledByDefault
        expandedRow = null
        if (!preserveDayOnly) {
            rapidAddedCount = 0
        }
    }

    fun closeToFab() {
        focusManager.clearFocus()
        keyboardController?.hide()
        onStageChange(ComposerStage.FAB)
    }

    fun commitSave(keepOpenForNext: Boolean = false) {
        if (titleText.isBlank()) return
        val parsed = parsedInput?.takeIf { nlpEnabled && it.hasMatches }
        val finalTitle = parsed?.cleanTitle ?: titleText.trim()
        val finalBucket = parsed?.scheduleBucket ?: run {
            val destAssigned = (parsed?.projectId ?: selectedProjectId) != null || (parsed?.areaId ?: selectedAreaId) != null
            if (destAssigned && selectedBucket == ScheduleBucket.INBOX) ScheduleBucket.ANYTIME else selectedBucket
        }
        val finalScheduledDay = parsed?.scheduledDateEpochDay ?: scheduledEpochDay
        val finalScheduledTime = parsed?.scheduledTimeMinutes ?: scheduledTimeMinutes
        val finalEndTime = if (parsed?.scheduledTimeMinutes != null && parsed.scheduledTimeMinutes != scheduledTimeMinutes) {
            null
        } else {
            endTimeMinutes
        }
        val finalEndDay = if (finalEndTime != null) finalScheduledDay else endEpochDay
        val finalDeadlineDay = parsed?.deadlineEpochDay ?: deadlineEpochDay
        val finalDeadlineTime = deadlineTimeMinutes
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
        val finalTags = (draftTagNames + parsed?.tagNames.orEmpty())
            .map { Tag.normalizeName(it) }
            .filter { it.isNotEmpty() }
            .distinct()
        onSaveDraft(
            NewTaskDraft(
                title = finalTitle,
                notes = notesText.trim(),
                priority = finalPriority,
                scheduleBucket = finalBucket,
                scheduledDateEpochDay = finalScheduledDay,
                scheduledTimeMinutes = finalScheduledTime,
                endDateEpochDay = finalEndDay,
                endTimeMinutes = finalEndTime,
                deadlineEpochDay = finalDeadlineDay,
                deadlineTimeMinutes = finalDeadlineTime,
                areaId = finalAreaId,
                projectId = finalProjectId,
                headingId = finalHeadingId,
                recurrenceRule = finalRecurrence,
                subtasks = finalSubtasks,
                reminders = finalReminders,
                attachments = draftAttachments,
                tagNames = finalTags
            )
        )
        if (keepOpenForNext) {
            rapidAddedCount += 1
            resetDraft(preserveDayOnly = true)
            runCatching { titleFocusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            closeToFab()
        }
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

    val feedbackManager = LocalFeedbackManager.current
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                updateTitleText(mergeVoiceTranscript(titleText, spoken))
                if (appPrefs.nlpEnabledByDefault) {
                    nlpEnabled = true
                }
                feedbackManager.performLightTickHaptic()
                runCatching { titleFocusRequester.requestFocus() }
            }
        }
    }

    fun launchVoiceInput() {
        feedbackManager.performLightTickHaptic()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your task (e.g. Buy milk tomorrow @Home #errands)")
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(context, "Voice input is not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    val effectiveBucket = parsedInput?.scheduleBucket ?: selectedBucket
    val effectiveScheduledEpochDay = parsedInput?.scheduledDateEpochDay ?: scheduledEpochDay
    val effectivePriority = parsedInput?.priority ?: selectedPriority

    val activeAutocompleteTrigger = remember(titleFieldValue, nlpEnabled, stage, areas, projects) {
        if (stage == ComposerStage.FAB || !nlpEnabled) {
            null
        } else {
            ComposerTokenAutocomplete.detectActiveTrigger(
                text = titleFieldValue.text,
                cursorIndex = titleFieldValue.selection.end,
                areas = areas,
                projects = projects
            )
        }
    }
    val autocompleteSuggestions = remember(
        activeAutocompleteTrigger,
        areas,
        projects,
        availableTags,
        titleText,
        draftTagNames
    ) {
        val trigger = activeAutocompleteTrigger ?: return@remember emptyList()
        ComposerTokenAutocomplete.buildSuggestions(
            trigger = trigger,
            areas = areas,
            projects = projects,
            tags = availableTags,
            fullText = titleText,
            alreadyAttachedTagNames = draftTagNames
        )
    }

    fun onPickAutocompleteSuggestion(suggestion: AutocompleteSuggestion) {
        val trigger = activeAutocompleteTrigger ?: return
        val (updatedText, updatedCursor) = ComposerTokenAutocomplete.applySuggestion(
            text = titleFieldValue.text,
            trigger = trigger,
            suggestion = suggestion
        )
        titleFieldValue = TextFieldValue(
            text = updatedText,
            selection = TextRange(updatedCursor)
        )
        feedbackManager.performLightTickHaptic()
    }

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
            p.matchedDestinationName?.let { add("@$it") }
            if (p.tagNames.isNotEmpty()) add(p.tagNames.joinToString(" ") { "#$it" })
            p.reminderOffsetMinutesBefore?.let { add("Remind ${it}m before") }
            p.reminderRelativeFromNowMinutes?.let { add("Remind in ${it}m") }
        }.joinToString(" · ")
    }

    val extraSummaryText = remember(
        scheduledEpochDay,
        scheduledTimeMinutes,
        endTimeMinutes,
        defaultScheduledEpochDay,
        rapidAddedCount,
        selectedPriority,
        selectedAreaId,
        selectedProjectId,
        deadlineEpochDay,
        deadlineTimeMinutes,
        recurrenceRule,
        draftSubtasks,
        draftReminders,
        draftAttachments,
        draftTagNames,
        areas,
        projects
    ) {
        buildList {
            if (rapidAddedCount > 0) {
                add("$rapidAddedCount added")
            }
            if (defaultScheduledEpochDay != null && scheduledEpochDay != null) {
                val timePart = when {
                    scheduledTimeMinutes != null && endTimeMinutes != null ->
                        " · ${formatTimeMinutes(scheduledTimeMinutes!!)}–${formatTimeMinutes(endTimeMinutes!!)}"
                    scheduledTimeMinutes != null -> " · ${formatTimeMinutes(scheduledTimeMinutes!!)}"
                    else -> ""
                }
                add("${formatEpochDay(scheduledEpochDay!!)}$timePart")
            }
            if (selectedPriority != Priority.NONE) add("${selectedPriority.label} priority")
            projects.find { it.id == selectedProjectId }?.let { add(it.title) }
                ?: areas.find { it.id == selectedAreaId }?.let { add(it.title) }
            deadlineEpochDay?.let {
                val t = deadlineTimeMinutes?.let { mins -> " · ${formatTimeMinutes(mins)}" }.orEmpty()
                add("Due ${formatEpochDay(it)}$t")
            }
            if (recurrenceRule.isRecurring) add("Repeats")
            if (draftTagNames.isNotEmpty()) add(draftTagNames.joinToString(" ") { "#$it" })
            if (draftSubtasks.isNotEmpty()) add("${draftSubtasks.size} subtasks")
            if (draftReminders.isNotEmpty()) add("${draftReminders.size} reminder${if (draftReminders.size > 1) "s" else ""}")
            if (draftAttachments.isNotEmpty()) add("${draftAttachments.size} attachment${if (draftAttachments.size > 1) "s" else ""}")
        }.joinToString(" · ")
    }

    val primaryHighlightColor = MaterialTheme.colorScheme.primary
    val secondaryHighlightColor = MaterialTheme.colorScheme.secondary
    val nlpVisualTransformation = remember(parsedInput, primaryHighlightColor, secondaryHighlightColor) {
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
                                ParsedTokenKind.TAG -> secondaryHighlightColor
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
            targetValue = when {
                isEInk -> 0.dp
                visualStage == ComposerStage.FAB -> 12.dp
                visualStage == ComposerStage.MINI -> 14.dp
                else -> 0.dp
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

        val fabAmbientColor = if (visualStage == ComposerStage.FAB) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            Color.Black.copy(alpha = 0.22f)
        }
        val fabSpotColor = if (visualStage == ComposerStage.FAB) {
            Color.Black.copy(alpha = 0.48f)
        } else {
            Color.Black.copy(alpha = 0.32f)
        }
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(containerCorner),
            shadowElevation = containerElevation,
            border = if (visualStage == ComposerStage.MINI) {
                BorderStroke(
                    width = if (isEInk) 1.5.dp else 1.dp,
                    color = if (isEInk) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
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
                        Modifier.pressScale(fabInteraction, pressedScale = 0.88f)
                    } else {
                        Modifier
                    }
                )
                .shadow(
                    elevation = if (visualStage == ComposerStage.FAB && !isEInk) 14.dp else containerElevation,
                    shape = RoundedCornerShape(containerCorner),
                    ambientColor = fabAmbientColor,
                    spotColor = fabSpotColor,
                    clip = false
                )
                .then(
                    if (isFab) {
                        Modifier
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
                        // Stage 2 Top Bar (true-centered title, crisp balanced controls)
                        AnimatedVisibility(
                            visible = stage == ComposerStage.FULL,
                            enter = expandVertically(TaskMasterMotion.emphasizedTween(260)) + fadeIn(),
                            exit = shrinkVertically(TaskMasterMotion.emphasizedTween(180)) + fadeOut()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable { onStageChange(ComposerStage.MINI) }
                                ) {
                                    Icon(
                                        imageVector = TaskMasterIcons.ChevronLeft,
                                        contentDescription = "Back",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Text(
                                    text = "New Task",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.align(Alignment.Center)
                                )

                                val fullSaveInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { commitSave() },
                                    enabled = titleText.isNotBlank(),
                                    shape = CircleShape,
                                    interactionSource = fullSaveInteraction,
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .heightIn(min = 34.dp)
                                        .pressScale(fullSaveInteraction, pressedScale = 0.94f)
                                ) {
                                    Text("Save", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Shared Title + Notes Header (morphs smoothly into a matching elevated card in Stage 2)
                        val titleCardHorizontalMargin by animateDpAsState(
                            targetValue = if (visualStage == ComposerStage.FULL) 16.dp else 0.dp,
                            animationSpec = TaskMasterMotion.emphasizedTween(280),
                            label = "titleCardMarginH"
                        )
                        val titleCardBottomMargin by animateDpAsState(
                            targetValue = if (visualStage == ComposerStage.FULL) 10.dp else 0.dp,
                            animationSpec = TaskMasterMotion.emphasizedTween(280),
                            label = "titleCardMarginB"
                        )
                        val titleCardCorner by animateDpAsState(
                            targetValue = if (visualStage == ComposerStage.FULL) 18.dp else 0.dp,
                            animationSpec = TaskMasterMotion.emphasizedTween(280),
                            label = "titleCardCorner"
                        )
                        val titleCardBorderAlpha by animateFloatAsState(
                            targetValue = if (visualStage == ComposerStage.FULL) 0.65f else 0f,
                            animationSpec = TaskMasterMotion.emphasizedTween(240),
                            label = "titleCardBorder"
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(titleCardCorner),
                            border = if (titleCardBorderAlpha > 0.02f) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = titleCardBorderAlpha))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = titleCardHorizontalMargin)
                                .padding(bottom = titleCardBottomMargin)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 16.dp,
                                        vertical = if (stage == ComposerStage.FULL) 16.dp else 14.dp
                                    )
                            ) {
                                Row(
                                    verticalAlignment = if (stage == ComposerStage.FULL) Alignment.Top else Alignment.CenterVertically,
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
                                            .padding(top = if (stage == ComposerStage.FULL) 3.dp else 0.dp)
                                            .size(20.dp)
                                            .border(2.dp, ringColor, CircleShape)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    val titleFontSize = if (stage == ComposerStage.FULL) 18.sp else 16.sp
                                    val titleStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = titleFontSize,
                                        lineHeight = if (stage == ComposerStage.FULL) 24.sp else 22.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (titleText.isEmpty()) {
                                            Text(
                                                text = "New To-Do...",
                                                style = titleStyle,
                                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
                                            )
                                        }
                                        BasicTextField(
                                            value = titleFieldValue,
                                            onValueChange = { titleFieldValue = it },
                                            textStyle = titleStyle.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            visualTransformation = if (stage == ComposerStage.MINI) nlpVisualTransformation else VisualTransformation.None,
                                            singleLine = stage != ComposerStage.FULL,
                                            maxLines = if (stage == ComposerStage.FULL) 3 else 1,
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
                                    // Hide duplicate bucket pill in FULL stage since the 'When' row directly below shows it
                                    if (stage == ComposerStage.MINI) {
                                        Spacer(Modifier.width(8.dp))
                                        CurrentBucketPill(
                                            bucket = effectiveBucket,
                                            scheduledEpochDay = effectiveScheduledEpochDay,
                                            onClick = {
                                                applyParsedToManualDraft()
                                                expandedRow = DetailAccordionRow.WHEN
                                                onStageChange(ComposerStage.FULL)
                                            }
                                        )
                                    }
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
                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.68f)
                                        )
                                    }
                                    BasicTextField(
                                        value = notesText,
                                        onValueChange = { notesText = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        maxLines = if (stage == ComposerStage.FULL) 6 else 2,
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
                                // Inline @ / # autocomplete card when typing in Full Details
                                AnimatedVisibility(
                                    visible = stage == ComposerStage.FULL &&
                                        activeAutocompleteTrigger != null &&
                                        autocompleteSuggestions.isNotEmpty(),
                                    enter = expandVertically(TaskMasterMotion.emphasizedTween(180)) + fadeIn(),
                                    exit = shrinkVertically(TaskMasterMotion.emphasizedTween(140)) + fadeOut()
                                ) {
                                    val trigger = activeAutocompleteTrigger
                                    if (trigger != null && autocompleteSuggestions.isNotEmpty()) {
                                        ComposerAutocompleteCard(
                                            triggerKind = trigger.kind,
                                            suggestions = autocompleteSuggestions,
                                            maxListHeight = 200.dp,
                                            onSelect = ::onPickAutocompleteSuggestion,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                // Group 1: When · Deadline · Repeat
                                GroupedDetailsCard {
                                    val whenValue = formatScheduleRangeSummary(
                                        scheduleBucket = selectedBucket,
                                        startEpochDay = scheduledEpochDay,
                                        startTimeMinutes = scheduledTimeMinutes,
                                        endEpochDay = endEpochDay,
                                        endTimeMinutes = endTimeMinutes
                                    )
                                    val whenConfigured = scheduledEpochDay != null || scheduledTimeMinutes != null ||
                                        endEpochDay != null || endTimeMinutes != null ||
                                        selectedBucket == ScheduleBucket.TODAY ||
                                        selectedBucket == ScheduleBucket.EVENING ||
                                        selectedBucket == ScheduleBucket.SOMEDAY
                                    AccordionDetailRow(
                                        icon = bucketIcon(selectedBucket),
                                        iconTint = selectedBucket.accentColor(),
                                        label = "When",
                                        value = whenValue,
                                        valueTint = selectedBucket.accentColor(),
                                        isConfigured = whenConfigured,
                                        expanded = expandedRow == DetailAccordionRow.WHEN,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.WHEN) null else DetailAccordionRow.WHEN
                                        }
                                    ) {
                                        WhenStartEndSection(
                                            startEpochDay = scheduledEpochDay,
                                            startTimeMinutes = scheduledTimeMinutes,
                                            endEpochDay = endEpochDay,
                                            endTimeMinutes = endTimeMinutes,
                                            onPickStartDate = { showScheduleDatePicker = true },
                                            onPickStartTime = { showScheduleTimePicker = true },
                                            onPickEndDate = { showEndDatePicker = true },
                                            onPickEndTime = { showEndTimePicker = true },
                                            onClearAll = {
                                                scheduledEpochDay = null
                                                scheduledTimeMinutes = null
                                                endEpochDay = null
                                                endTimeMinutes = null
                                                selectedBucket = if (selectedAreaId != null || selectedProjectId != null) {
                                                    ScheduleBucket.ANYTIME
                                                } else {
                                                    ScheduleBucket.INBOX
                                                }
                                            }
                                        )
                                    }

                                    InsetRowDivider()

                                    val deadlineValue = buildString {
                                        val dDay = deadlineEpochDay
                                        val dTime = deadlineTimeMinutes
                                        when {
                                            dDay != null -> {
                                                append(formatEpochDay(dDay))
                                                dTime?.let { append(" · ${formatTimeMinutes(it)}") }
                                            }
                                            dTime != null -> append("Today · ${formatTimeMinutes(dTime)}")
                                            else -> append("None")
                                        }
                                    }
                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Event,
                                        iconTint = Things3DeadlineRed,
                                        label = "Deadline",
                                        value = deadlineValue,
                                        valueTint = Things3DeadlineRed,
                                        isConfigured = deadlineEpochDay != null || deadlineTimeMinutes != null,
                                        expanded = expandedRow == DetailAccordionRow.DEADLINE,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.DEADLINE) null else DetailAccordionRow.DEADLINE
                                        }
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ComposerActionPill(
                                                label = deadlineEpochDay?.let { "Date: ${formatEpochDay(it)}" } ?: "Pick Date",
                                                icon = TaskMasterIcons.DateRange,
                                                tint = Things3DeadlineRed,
                                                highlighted = deadlineEpochDay != null,
                                                onClick = { showDeadlinePicker = true }
                                            )
                                            ComposerActionPill(
                                                label = deadlineTimeMinutes?.let { formatTimeMinutes(it) } ?: "Set Time",
                                                icon = TaskMasterIcons.Schedule,
                                                tint = Things3DeadlineRed,
                                                highlighted = deadlineTimeMinutes != null,
                                                onClick = { showDeadlineTimePicker = true }
                                            )
                                            if (deadlineEpochDay != null || deadlineTimeMinutes != null) {
                                                ComposerActionPill(
                                                    label = "Clear",
                                                    icon = TaskMasterIcons.Close,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    onClick = {
                                                        deadlineEpochDay = null
                                                        deadlineTimeMinutes = null
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    InsetRowDivider()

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
                                        valueTint = Things3EveningIndigo,
                                        isConfigured = recurrenceRule.isRecurring,
                                        expanded = expandedRow == DetailAccordionRow.REPEAT,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.REPEAT) null else DetailAccordionRow.REPEAT
                                        }
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                RecurrenceMode.NONE to "Off",
                                                RecurrenceMode.FIXED_SCHEDULE to "Fixed",
                                                RecurrenceMode.AFTER_COMPLETION to "After Completion"
                                            ).forEach { (mode, label) ->
                                                ComposerPillChip(
                                                    label = label,
                                                    selected = recurrenceRule.mode == mode,
                                                    accentColor = Things3EveningIndigo,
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
                                                    }
                                                )
                                            }
                                        }
                                        AnimatedVisibility(visible = recurrenceRule.mode != RecurrenceMode.NONE) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(top = 10.dp)
                                            ) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    RecurrenceFrequency.entries.forEach { freq ->
                                                        ComposerPillChip(
                                                            label = freq.name.lowercase().replaceFirstChar { it.uppercase() },
                                                            selected = recurrenceRule.frequency == freq,
                                                            accentColor = Things3EveningIndigo,
                                                            onClick = { recurrenceRule = recurrenceRule.copy(frequency = freq) }
                                                        )
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "Every ${recurrenceRule.interval} ${intervalUnit(recurrenceRule.frequency, recurrenceRule.interval)}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    ComposerStepperButton(
                                                        symbol = "−",
                                                        enabled = recurrenceRule.interval > 1,
                                                        onClick = {
                                                            recurrenceRule = recurrenceRule.copy(
                                                                interval = (recurrenceRule.interval - 1).coerceAtLeast(1)
                                                            )
                                                        }
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    ComposerStepperButton(
                                                        symbol = "+",
                                                        enabled = recurrenceRule.interval < 365,
                                                        onClick = {
                                                            recurrenceRule = recurrenceRule.copy(
                                                                interval = (recurrenceRule.interval + 1).coerceAtMost(365)
                                                            )
                                                        }
                                                    )
                                                }
                                                if (recurrenceRule.mode == RecurrenceMode.FIXED_SCHEDULE &&
                                                    recurrenceRule.frequency == RecurrenceFrequency.WEEKLY
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        appPrefs.startOfWeek.orderedDaysOfWeek().forEach { day ->
                                                            val picked = day in recurrenceRule.daysOfWeek
                                                            WeekdayCircleBubble(
                                                                letter = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                                                selected = picked,
                                                                accentColor = Things3EveningIndigo,
                                                                onClick = {
                                                                    val updated = if (picked) recurrenceRule.daysOfWeek - day else recurrenceRule.daysOfWeek + day
                                                                    recurrenceRule = recurrenceRule.copy(daysOfWeek = updated)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    ComposerActionPill(
                                                        label = recurrenceRule.endDateEpochDay?.let { "Ends ${formatEpochDay(it)}" } ?: "Set end date",
                                                        icon = TaskMasterIcons.DateRange,
                                                        tint = Things3EveningIndigo,
                                                        highlighted = recurrenceRule.endDateEpochDay != null,
                                                        onClick = { showRecurrenceEndPicker = true }
                                                    )
                                                    if (recurrenceRule.endDateEpochDay != null) {
                                                        ComposerActionPill(
                                                            label = "Clear end",
                                                            icon = TaskMasterIcons.Close,
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            onClick = { recurrenceRule = recurrenceRule.copy(endDateEpochDay = null) }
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
                                        valueTint = selectedPriority.displayColor(),
                                        isConfigured = selectedPriority != Priority.NONE,
                                        expanded = expandedRow == DetailAccordionRow.PRIORITY,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.PRIORITY) null else DetailAccordionRow.PRIORITY
                                        }
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Priority.entries.forEach { priority ->
                                                ComposerPillChip(
                                                    label = priority.label,
                                                    selected = selectedPriority == priority,
                                                    accentColor = if (priority == Priority.NONE) MaterialTheme.colorScheme.primary else priority.displayColor(),
                                                    leadingIcon = priority.flagIcon(),
                                                    leadingIconTint = priority.displayColor(),
                                                    onClick = { selectedPriority = priority }
                                                )
                                            }
                                        }
                                    }

                                    InsetRowDivider()

                                    val todayDay = LocalDate.now().toEpochDay()
                                    val isInToday = selectedBucket == ScheduleBucket.TODAY ||
                                        (scheduledEpochDay != null && scheduledEpochDay == todayDay)
                                    val selectedProject = projects.find { it.id == selectedProjectId }
                                    val selectedArea = areas.find { it.id == (selectedProject?.areaId ?: selectedAreaId) }
                                    val hasAreaOrProject = selectedProject != null || selectedArea != null
                                    val belongsLabel = remember(selectedAreaId, selectedProjectId, selectedHeadingId, isInToday, areas, projects, headingsForProject) {
                                        val proj = projects.find { it.id == selectedProjectId }
                                        val area = areas.find { it.id == (proj?.areaId ?: selectedAreaId) }
                                        val heading = headingsForProject.find { it.id == selectedHeadingId }
                                        when {
                                            proj != null && heading != null -> "${proj.iconName?.let { "$it " } ?: ""}${proj.title} · ${heading.title}"
                                            proj != null -> "${proj.iconName?.let { "$it " } ?: ""}${proj.title}"
                                            area != null -> "${area.iconName?.let { "$it " } ?: ""}${area.title}"
                                            isInToday -> "Today"
                                            else -> "Inbox"
                                        }
                                    }
                                    val belongsAccent = when {
                                        selectedProject != null -> selectedProject.resolvedColor()
                                        selectedArea != null -> selectedArea.resolvedColor()
                                        isInToday -> Things3TodayYellow
                                        else -> Things3Blue
                                    }
                                    val belongsIcon = when {
                                        selectedProject != null -> TaskMasterIcons.ViewAgenda
                                        selectedArea != null -> TaskMasterIcons.Folder
                                        isInToday -> TaskMasterIcons.Star
                                        else -> TaskMasterIcons.Inbox
                                    }
                                    AccordionDetailRow(
                                        icon = belongsIcon,
                                        iconTint = belongsAccent,
                                        label = "Belongs To",
                                        value = belongsLabel,
                                        valueTint = belongsAccent,
                                        isConfigured = hasAreaOrProject || isInToday,
                                        expanded = expandedRow == DetailAccordionRow.BELONGS_TO,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.BELONGS_TO) null else DetailAccordionRow.BELONGS_TO
                                        }
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ComposerPillChip(
                                                label = "Inbox",
                                                selected = !hasAreaOrProject && !isInToday,
                                                accentColor = Things3Blue,
                                                leadingIcon = TaskMasterIcons.Inbox,
                                                leadingIconTint = Things3Blue,
                                                onClick = {
                                                    selectedAreaId = null
                                                    selectedProjectId = null
                                                    selectedHeadingId = null
                                                    scheduledEpochDay = null
                                                    scheduledTimeMinutes = null
                                                    endEpochDay = null
                                                    endTimeMinutes = null
                                                    selectedBucket = ScheduleBucket.INBOX
                                                }
                                            )
                                            ComposerPillChip(
                                                label = "Today",
                                                selected = isInToday,
                                                accentColor = Things3TodayYellow,
                                                leadingIcon = TaskMasterIcons.Star,
                                                leadingIconTint = Things3TodayYellow,
                                                onClick = {
                                                    selectedBucket = ScheduleBucket.TODAY
                                                    scheduledEpochDay = todayDay
                                                }
                                            )
                                            val areaProjectLabel = selectedProject?.let { "${it.iconName?.let { e -> "$e " } ?: ""}${it.title}" }
                                                ?: selectedArea?.let { "${it.iconName?.let { e -> "$e " } ?: ""}${it.title}" }
                                                ?: "Area / Project"
                                            val areaProjectTint = selectedProject?.resolvedColor()
                                                ?: selectedArea?.resolvedColor()
                                                ?: Things3AnytimeTeal
                                            val areaProjectIcon = if (selectedProject != null) TaskMasterIcons.ViewAgenda else TaskMasterIcons.Folder
                                            ComposerPillChip(
                                                label = areaProjectLabel,
                                                selected = hasAreaOrProject,
                                                accentColor = areaProjectTint,
                                                leadingIcon = if (selectedProject?.iconName != null || (selectedProject == null && selectedArea?.iconName != null)) null else areaProjectIcon,
                                                leadingIconTint = areaProjectTint,
                                                onClick = { showAreaProjectPicker = true }
                                            )
                                        }
                                        if (selectedProjectId != null && headingsForProject.isNotEmpty()) {
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "Heading",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                ComposerPillChip(
                                                    label = "No Heading",
                                                    selected = selectedHeadingId == null,
                                                    accentColor = Things3Blue,
                                                    onClick = { selectedHeadingId = null }
                                                )
                                                headingsForProject.forEach { heading ->
                                                    ComposerPillChip(
                                                        label = heading.title,
                                                        selected = selectedHeadingId == heading.id,
                                                        accentColor = Things3Blue,
                                                        onClick = { selectedHeadingId = heading.id }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    InsetRowDivider()

                                    val draftTagSummary = if (draftTagNames.isEmpty()) {
                                        "Add"
                                    } else {
                                        draftTagNames.joinToString(" ") { "#$it" }
                                    }
                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Tag,
                                        iconTint = MaterialTheme.colorScheme.secondary,
                                        label = "Tags",
                                        value = draftTagSummary,
                                        valueTint = MaterialTheme.colorScheme.secondary,
                                        isConfigured = draftTagNames.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.TAGS,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.TAGS) null else DetailAccordionRow.TAGS
                                        }
                                    ) {
                                        TagSelectorSection(
                                            availableTagNames = availableTags.map { it.name },
                                            selectedTagNames = draftTagNames,
                                            onToggleTagName = { tagName ->
                                                draftTagNames = if (tagName in draftTagNames) {
                                                    draftTagNames - tagName
                                                } else {
                                                    draftTagNames + tagName
                                                }
                                            },
                                            onCreateTagName = { tagName ->
                                                if (tagName !in draftTagNames) {
                                                    draftTagNames = draftTagNames + tagName
                                                }
                                            }
                                        )
                                    }
                                }

                                // Group 3: Reminder · Subtasks · Attachments
                                GroupedDetailsCard {
                                    val reminderSummary = when (draftReminders.size) {
                                        0 -> "None"
                                        1 -> formatMillisDateTime(draftReminders.first().triggerAtMillis)
                                        else -> "${draftReminders.size} reminders"
                                    }
                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.NotificationsActive,
                                        iconTint = Things3SomedayAmber,
                                        label = "Reminder",
                                        value = reminderSummary,
                                        valueTint = Things3SomedayAmber,
                                        isConfigured = draftReminders.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.REMINDER,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.REMINDER) null else DetailAccordionRow.REMINDER
                                        }
                                    ) {
                                        fun addReminderUnique(triggerMillis: Long, offsetBefore: Int?) {
                                            if (draftReminders.none { kotlin.math.abs(it.triggerAtMillis - triggerMillis) < 30_000L }) {
                                                draftReminders = draftReminders + DraftReminder(triggerMillis, offsetBefore)
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val timeMins = scheduledTimeMinutes
                                            if (timeMins != null) {
                                                val baseDate = scheduledEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
                                                val baseDateTime = LocalDateTime.of(
                                                    baseDate,
                                                    LocalTime.of((timeMins / 60).coerceIn(0, 23), (timeMins % 60).coerceIn(0, 59))
                                                )
                                                ComposerActionPill(
                                                    label = "At time",
                                                    tint = Things3SomedayAmber,
                                                    onClick = {
                                                        val ms = baseDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                                        addReminderUnique(ms, 0)
                                                    }
                                                )
                                                ComposerActionPill(
                                                    label = "15m before",
                                                    tint = Things3SomedayAmber,
                                                    onClick = {
                                                        val ms = baseDateTime.minusMinutes(15).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                                        addReminderUnique(ms, 15)
                                                    }
                                                )
                                                ComposerActionPill(
                                                    label = "1h before",
                                                    tint = Things3SomedayAmber,
                                                    onClick = {
                                                        val ms = baseDateTime.minusHours(1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                                        addReminderUnique(ms, 60)
                                                    }
                                                )
                                            } else {
                                                ComposerActionPill(
                                                    label = "In 15m",
                                                    tint = Things3SomedayAmber,
                                                    onClick = {
                                                        addReminderUnique(System.currentTimeMillis() + 15 * 60_000L, null)
                                                    }
                                                )
                                                ComposerActionPill(
                                                    label = "In 1h",
                                                    tint = Things3SomedayAmber,
                                                    onClick = {
                                                        addReminderUnique(System.currentTimeMillis() + 60 * 60_000L, null)
                                                    }
                                                )
                                                ComposerActionPill(
                                                    label = "Tomorrow 9 AM",
                                                    tint = Things3SomedayAmber,
                                                    onClick = {
                                                        val tomorrow9Am = LocalDateTime.of(
                                                            LocalDate.now().plusDays(1),
                                                            LocalTime.of(9, 0)
                                                        ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                                        addReminderUnique(tomorrow9Am, null)
                                                    }
                                                )
                                            }
                                            ComposerActionPill(
                                                label = "Pick Date & Time",
                                                icon = TaskMasterIcons.DateRange,
                                                tint = Things3SomedayAmber,
                                                onClick = { showCustomReminderPicker = true }
                                            )
                                        }
                                        if (draftReminders.isNotEmpty()) {
                                            Spacer(Modifier.height(10.dp))
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                draftReminders.forEachIndexed { idx, reminder ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = TaskMasterIcons.NotificationsActive,
                                                                contentDescription = null,
                                                                tint = Things3SomedayAmber,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                text = formatMillisDateTime(reminder.triggerAtMillis),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            AnimatedIconButton(
                                                                onClick = { draftReminders = draftReminders.filterIndexed { i, _ -> i != idx } },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(
                                                                    TaskMasterIcons.Close,
                                                                    contentDescription = "Remove reminder",
                                                                    tint = MaterialTheme.colorScheme.secondary,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    InsetRowDivider()

                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.Checklist,
                                        iconTint = Things3Blue,
                                        label = "Subtasks",
                                        value = if (draftSubtasks.isEmpty()) "Add" else "${draftSubtasks.size} items",
                                        valueTint = Things3Blue,
                                        isConfigured = draftSubtasks.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.SUBTASKS,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.SUBTASKS) null else DetailAccordionRow.SUBTASKS
                                        }
                                    ) {
                                        if (draftSubtasks.isNotEmpty()) {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            ) {
                                                draftSubtasks.forEachIndexed { idx, sub ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(14.dp)
                                                                    .border(1.6.dp, Things3Blue.copy(alpha = 0.75f), CircleShape)
                                                            )
                                                            Spacer(Modifier.width(10.dp))
                                                            Text(
                                                                text = sub,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            AnimatedIconButton(
                                                                onClick = { draftSubtasks = draftSubtasks.filterIndexed { i, _ -> i != idx } },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(
                                                                    TaskMasterIcons.Close,
                                                                    contentDescription = "Remove subtask",
                                                                    tint = MaterialTheme.colorScheme.secondary,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        // Clean rounded inline input (replaces heavy M3 OutlinedTextField)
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
                                                    if (newSubtaskInput.isEmpty()) {
                                                        Text(
                                                            text = "Add a subtask...",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = newSubtaskInput,
                                                        onValueChange = { newSubtaskInput = it },
                                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        ),
                                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                val canAdd = newSubtaskInput.isNotBlank()
                                                val addBg by animateColorAsState(
                                                    targetValue = if (canAdd) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                    animationSpec = TaskMasterMotion.emphasizedTween(160),
                                                    label = "subtaskAddBg"
                                                )
                                                val addTint by animateColorAsState(
                                                    targetValue = if (canAdd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
                                                    animationSpec = TaskMasterMotion.emphasizedTween(160),
                                                    label = "subtaskAddTint"
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(addBg)
                                                        .clickable(enabled = canAdd) {
                                                            draftSubtasks = draftSubtasks + newSubtaskInput.trim()
                                                            newSubtaskInput = ""
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = TaskMasterIcons.Add,
                                                        contentDescription = "Add subtask",
                                                        tint = addTint,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    InsetRowDivider()

                                    AccordionDetailRow(
                                        icon = TaskMasterIcons.AttachFile,
                                        iconTint = MaterialTheme.colorScheme.secondary,
                                        label = "Attachments",
                                        value = if (draftAttachments.isEmpty()) "File / Link" else "${draftAttachments.size} added",
                                        valueTint = MaterialTheme.colorScheme.primary,
                                        isConfigured = draftAttachments.isNotEmpty(),
                                        expanded = expandedRow == DetailAccordionRow.ATTACHMENTS,
                                        onToggle = {
                                            expandedRow = if (expandedRow == DetailAccordionRow.ATTACHMENTS) null else DetailAccordionRow.ATTACHMENTS
                                        }
                                    ) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ComposerActionPill(
                                                label = "Add File",
                                                icon = TaskMasterIcons.AttachFile,
                                                onClick = { openDocumentLauncher.launch(arrayOf("*/*")) }
                                            )
                                            ComposerActionPill(
                                                label = "Add Link",
                                                icon = TaskMasterIcons.Link,
                                                onClick = { showLinkDialog = true }
                                            )
                                        }
                                        if (draftAttachments.isNotEmpty()) {
                                            Spacer(Modifier.height(10.dp))
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                draftAttachments.forEachIndexed { idx, att ->
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            AnimatedIconButton(
                                                                onClick = { draftAttachments = draftAttachments.filterIndexed { i, _ -> i != idx } },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(
                                                                    TaskMasterIcons.Close,
                                                                    contentDescription = "Remove attachment",
                                                                    tint = MaterialTheme.colorScheme.secondary,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                    }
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                                    text = "Details",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }

                                        val micInteraction = remember { MutableInteractionSource() }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .pressScale(micInteraction, pressedScale = 0.90f)
                                                .clip(CircleShape)
                                                .clickable(
                                                    interactionSource = micInteraction,
                                                    indication = null,
                                                    onClick = { launchVoiceInput() }
                                                )
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = TaskMasterIcons.Mic,
                                                    contentDescription = "Voice to task",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AnimatedVisibility(
                                            visible = titleText.isNotBlank(),
                                            enter = fadeIn(TaskMasterMotion.emphasizedTween(160)),
                                            exit = fadeOut(TaskMasterMotion.emphasizedTween(120))
                                        ) {
                                            val nextInteraction = remember { MutableInteractionSource() }
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .pressScale(nextInteraction, pressedScale = 0.94f)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        interactionSource = nextInteraction,
                                                        indication = null,
                                                        onClick = { commitSave(keepOpenForNext = true) }
                                                    )
                                            ) {
                                                Text(
                                                    text = "+ Next",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                                )
                                            }
                                        }

                                        val saveInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = { commitSave(keepOpenForNext = false) },
                                            enabled = titleText.isNotBlank(),
                                            shape = CircleShape,
                                            interactionSource = saveInteraction,
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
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

        // Floating @Area/Project & #Tag autocomplete card positioned directly ABOVE the Mini Card
        // so the Android keyboard never covers it.
        val showMiniAutocomplete = stage == ComposerStage.MINI &&
            visualStage == ComposerStage.MINI &&
            activeAutocompleteTrigger != null &&
            autocompleteSuggestions.isNotEmpty()
        val maxPopupHeight = (maxHeight - containerBottomPadding - containerHeight - statusTop - 20.dp)
            .coerceIn(112.dp, 240.dp)

        AnimatedVisibility(
            visible = showMiniAutocomplete,
            enter = fadeIn(TaskMasterMotion.emphasizedTween(150)) +
                slideInVertically(TaskMasterMotion.emphasizedTween(170)) { it / 4 },
            exit = fadeOut(TaskMasterMotion.emphasizedTween(120)) +
                slideOutVertically(TaskMasterMotion.emphasizedTween(130)) { it / 5 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = containerEndPadding,
                    bottom = containerBottomPadding + containerHeight + 8.dp
                )
                .width(containerWidth)
        ) {
            val trigger = activeAutocompleteTrigger
            if (trigger != null && autocompleteSuggestions.isNotEmpty()) {
                ComposerAutocompleteCard(
                    triggerKind = trigger.kind,
                    suggestions = autocompleteSuggestions,
                    maxListHeight = (maxPopupHeight - 36.dp).coerceAtLeast(80.dp),
                    onSelect = ::onPickAutocompleteSuggestion,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    if (endEpochDay != null && endEpochDay!! < pickedDay) {
                        endEpochDay = pickedDay
                    }
                } else {
                    scheduledTimeMinutes = null
                    endEpochDay = null
                    endTimeMinutes = null
                    selectedBucket = if (selectedAreaId != null || selectedProjectId != null) {
                        ScheduleBucket.ANYTIME
                    } else {
                        ScheduleBucket.INBOX
                    }
                }
                showScheduleDatePicker = false
            }
        )
    }

    if (showEndDatePicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = endEpochDay ?: scheduledEpochDay,
            onDismiss = { showEndDatePicker = false },
            onConfirm = { pickedDay ->
                if (pickedDay == null) {
                    endEpochDay = null
                    endTimeMinutes = null
                } else {
                    val today = LocalDate.now().toEpochDay()
                    val startDay = scheduledEpochDay ?: minOf(today, pickedDay).also {
                        scheduledEpochDay = it
                        selectedBucket = if (it <= today) ScheduleBucket.TODAY else ScheduleBucket.SCHEDULED
                    }
                    endEpochDay = maxOf(pickedDay, startDay)
                }
                showEndDatePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        val defaultEnd = scheduledTimeMinutes?.let { (it + 60) % (24 * 60) } ?: (17 * 60)
        val initialMinutes = endTimeMinutes ?: defaultEnd
        SimpleTimePickerDialog(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { hour, minute ->
                val today = LocalDate.now().toEpochDay()
                val endMins = hour * 60 + minute
                val startDay = scheduledEpochDay ?: today.also {
                    scheduledEpochDay = it
                    selectedBucket = ScheduleBucket.TODAY
                }
                val baseEndDay = endEpochDay ?: startDay
                val startMins = scheduledTimeMinutes
                endEpochDay = if (startMins != null && baseEndDay == startDay && endMins < startMins) {
                    startDay + 1
                } else {
                    baseEndDay
                }
                endTimeMinutes = endMins
                showEndTimePicker = false
            }
        )
    }

    if (showDeadlinePicker) {
        TaskDatePickerDialog(
            initialSelectedEpochDay = deadlineEpochDay,
            onDismiss = { showDeadlinePicker = false },
            onConfirm = { pickedDay ->
                deadlineEpochDay = pickedDay
                if (pickedDay == null) {
                    deadlineTimeMinutes = null
                }
                showDeadlinePicker = false
            }
        )
    }

    if (showDeadlineTimePicker) {
        val initialMinutes = deadlineTimeMinutes ?: (17 * 60)
        SimpleTimePickerDialog(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            onDismiss = { showDeadlineTimePicker = false },
            onConfirm = { hour, minute ->
                val todayDay = LocalDate.now().toEpochDay()
                deadlineTimeMinutes = hour * 60 + minute
                if (deadlineEpochDay == null) {
                    deadlineEpochDay = todayDay
                    if (scheduledEpochDay == null) {
                        scheduledEpochDay = todayDay
                        selectedBucket = ScheduleBucket.TODAY
                    }
                }
                showDeadlineTimePicker = false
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
                val startMins = hour * 60 + minute
                scheduledTimeMinutes = startMins
                val startDay = scheduledEpochDay ?: LocalDate.now().toEpochDay().also {
                    scheduledEpochDay = it
                    selectedBucket = ScheduleBucket.TODAY
                }
                if (endTimeMinutes != null && (endEpochDay == null || endEpochDay == startDay) && endTimeMinutes!! < startMins) {
                    endEpochDay = startDay + 1
                }
                showScheduleTimePicker = false
            }
        )
    }

    if (showCustomReminderPicker) {
        CustomReminderDateTimePicker(
            initialEpochDay = scheduledEpochDay ?: deadlineEpochDay,
            onDismiss = { showCustomReminderPicker = false },
            onConfirm = { triggerMillis ->
                if (draftReminders.none { kotlin.math.abs(it.triggerAtMillis - triggerMillis) < 30_000L }) {
                    draftReminders = draftReminders + DraftReminder(triggerMillis, null)
                }
                showCustomReminderPicker = false
            }
        )
    }

    if (showAreaProjectPicker) {
        AreaProjectPickerSheet(
            areas = areas,
            projects = projects,
            selectedAreaId = selectedAreaId,
            selectedProjectId = selectedProjectId,
            onSelectNone = {
                selectedAreaId = null
                selectedProjectId = null
                selectedHeadingId = null
                if (selectedBucket == ScheduleBucket.ANYTIME) {
                    selectedBucket = ScheduleBucket.INBOX
                }
            },
            onSelectArea = { areaId ->
                selectedAreaId = areaId
                selectedProjectId = null
                selectedHeadingId = null
                if (selectedBucket == ScheduleBucket.INBOX) {
                    selectedBucket = ScheduleBucket.ANYTIME
                }
            },
            onSelectProject = { projectId, areaId ->
                selectedProjectId = projectId
                selectedAreaId = areaId
                selectedHeadingId = null
                if (selectedBucket == ScheduleBucket.INBOX) {
                    selectedBucket = ScheduleBucket.ANYTIME
                }
            },
            onCreateArea = onCreateArea,
            onCreateProject = onCreateProject,
            onDismiss = { showAreaProjectPicker = false }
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

internal fun mergeVoiceTranscript(existingTitle: String, transcript: String): String {
    val cleaned = transcript.trim().replace(Regex("\\s+"), " ")
    if (cleaned.isEmpty()) return existingTitle
    val existing = existingTitle.trim()
    if (existing.isEmpty()) {
        return cleaned.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
        }
    }
    return "$existing $cleaned"
}

@Composable
private fun ComposerAutocompleteCard(
    triggerKind: AutocompleteTriggerKind,
    suggestions: List<AutocompleteSuggestion>,
    maxListHeight: androidx.compose.ui.unit.Dp,
    onSelect: (AutocompleteSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEInk = LocalIsEInkTheme.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val containerColor = if (isLight && !isEInk) {
        Color.White
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (isEInk) {
        MaterialTheme.colorScheme.outline
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isLight) 0.55f else 0.7f)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isEInk) 0.dp else 10.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (triggerKind == AutocompleteTriggerKind.BELONGS_TO) {
                        "Projects & Areas"
                    } else {
                        "Tags"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Tap to insert",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                suggestions.forEach { item ->
                    when (item) {
                        is AutocompleteSuggestion.ProjectItem -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(item.project.resolvedColor())
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.project.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.parentAreaTitle?.let { "Project · $it" } ?: "Project",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }

                        is AutocompleteSuggestion.AreaItem -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                val emoji = item.area.iconName?.takeIf { it.isNotBlank() }
                                if (emoji != null) {
                                    Text(
                                        text = emoji,
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = TaskMasterIcons.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(16.dp)
                                    )
                                }
                                Text(
                                    text = item.area.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Area",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }

                        is AutocompleteSuggestion.ExistingTag -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = TaskMasterIcons.Tag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.tag.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is AutocompleteSuggestion.CreateTag -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = TaskMasterIcons.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Create #${item.normalizedName}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
