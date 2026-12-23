package com.suhaas.taskmaster.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.audio.LocalFeedbackManager
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.theme.GoogleSansFontFamily
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3EveningIndigo
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import com.suhaas.taskmaster.ui.theme.Things3SomedayAmber
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val TUTORIAL_PAGE_COUNT = 5

@Composable
fun AppTutorialOverlay(
    hasExistingTasks: Boolean = false,
    onAddStarterTasks: () -> Unit = {},
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { TUTORIAL_PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == TUTORIAL_PAGE_COUNT - 1
    var addStarterTasks by remember(hasExistingTasks) { mutableStateOf(!hasExistingTasks) }

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: step indicator + Skip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} of $TUTORIAL_PAGE_COUNT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                AnimatedVisibility(
                    visible = !isLastPage,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    TextButton(onClick = onFinish) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Swipeable interactive pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 6.dp)
                ) {
                    when (page) {
                        0 -> InteractiveWelcomeSlide()
                        1 -> InteractiveSmartAddSlide()
                        2 -> InteractiveAreasProjectsSlide()
                        3 -> InteractiveFocusTimerSlide()
                        4 -> InteractiveGesturesAndFinishSlide(
                            addStarterTasks = addStarterTasks,
                            onToggleStarterTasks = { addStarterTasks = it }
                        )
                    }
                }
            }

            // Bottom dots + Back / Next / Get Started
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(top = 8.dp, bottom = 18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(TUTORIAL_PAGE_COUNT) { idx ->
                        val selected = idx == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (selected) 24.dp else 7.dp,
                            animationSpec = TaskMasterMotion.emphasizedTween(220),
                            label = "tutorialDotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) {
                                Things3Blue
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            animationSpec = TaskMasterMotion.emphasizedTween(220),
                            label = "tutorialDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (pagerState.currentPage > 0) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Back",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isLastPage) {
                                if (addStarterTasks) {
                                    onAddStarterTasks()
                                }
                                onFinish()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Things3Blue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isLastPage) "Get Started" else "Next",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// --- SLIDE 1: What TaskMaster Does (Interactive Checkoff with real sound + burst) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveWelcomeSlide() {
    val feedback = LocalFeedbackManager.current
    var demoChecked by remember { mutableStateOf(false) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(demoChecked) {
        if (demoChecked) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(420))
        }
    }

    val checkScale by animateFloatAsState(
        targetValue = if (demoChecked) 1f else 0.92f,
        animationSpec = TaskMasterMotion.BouncySpringFloat,
        label = "demoCheckScale"
    )

    TutorialVisualCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Things3Blue.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = TaskMasterIcons.CheckCircle,
                    contentDescription = null,
                    tint = Things3Blue,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TaskMaster",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Calm, private daily planner",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            TutorialBadgePill("TRY IT", Things3Blue)
        }

        Spacer(Modifier.height(14.dp))

        // Real interactive mini-task row
        Surface(
            color = if (demoChecked) {
                Things3LogbookGreen.copy(alpha = 0.10f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
            },
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (demoChecked) Things3LogbookGreen.copy(alpha = 0.35f) else Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    val next = !demoChecked
                    demoChecked = next
                    if (next) {
                        feedback.playCue(SoundCue.TASK_COMPLETE)
                    } else {
                        feedback.performLightTickHaptic()
                    }
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(30.dp)
                ) {
                    if (demoChecked && burstProgress.value < 1f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * (0.38f + 0.25f * burstProgress.value)
                            drawCircle(
                                color = Things3LogbookGreen.copy(alpha = (1f - burstProgress.value) * 0.55f),
                                radius = r,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            }
                            .clip(CircleShape)
                            .background(if (demoChecked) Things3LogbookGreen else Color.Transparent)
                            .border(
                                width = 2.dp,
                                color = if (demoChecked) Things3LogbookGreen else Things3Blue,
                                shape = CircleShape
                            )
                    ) {
                        if (demoChecked) {
                            Icon(
                                imageVector = TaskMasterIcons.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Take a quick 5-minute walk",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (demoChecked) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (demoChecked) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text(
                        text = if (demoChecked) {
                            "Nice! That's how finishing feels."
                        } else {
                            "Tap the circle to complete me"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (demoChecked) Things3LogbookGreen else Things3Blue
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TutorialBadgePill("100% Offline", Things3LogbookGreen)
            TutorialBadgePill("Zero Ads", Things3Blue)
            TutorialBadgePill("Private on Device", Things3EveningIndigo)
        }
    }

    Spacer(Modifier.height(22.dp))

    SlideHeader(
        title = "What TaskMaster Does",
        subtitle = "One calm place for everything on your plate — capture tasks fast, organize your day, and finish with focus."
    )
}

// --- SLIDE 2: Add & Plan Tasks (Live Smart Parser + 4 Smart Lists) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveSmartAddSlide() {
    val feedback = LocalFeedbackManager.current
    val samples = remember {
        listOf(
            "Gym tomorrow 7am !high",
            "Call Mom today 6pm",
            "Learn guitar someday"
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val activeInput = samples[selectedIdx]
    val parsed = remember(activeInput) { TaskNaturalLanguageParser.parse(activeInput) }

    val bucketInfo = remember(parsed.scheduleBucket, parsed.scheduledDateEpochDay) {
        when {
            parsed.scheduleBucket == ScheduleBucket.SOMEDAY -> Triple("Someday", TaskMasterIcons.Archive, Things3SomedayAmber)
            parsed.scheduleBucket == ScheduleBucket.TODAY -> Triple("Today", TaskMasterIcons.Star, Things3TodayYellow)
            parsed.scheduledDateEpochDay != null -> Triple("Upcoming", TaskMasterIcons.DateRange, PriorityHighColor)
            else -> Triple("Inbox", TaskMasterIcons.Inbox, Things3Blue)
        }
    }

    TutorialVisualCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "TAP AN EXAMPLE TO TEST SMART ADD",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = TaskMasterIcons.Mic,
                contentDescription = null,
                tint = Things3Blue,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            samples.forEachIndexed { idx, sample ->
                val isSelected = idx == selectedIdx
                Surface(
                    color = if (isSelected) Things3Blue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedIdx = idx
                            feedback.performLightTickHaptic()
                        }
                ) {
                    Text(
                        text = sample,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Live parsed output card
        AnimatedContent(
            targetState = Triple(parsed, bucketInfo, activeInput),
            transitionSpec = {
                (fadeIn(TaskMasterMotion.emphasizedTween(180)) + scaleIn(initialScale = 0.97f))
                    .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(120)))
            },
            label = "smartParsePreview"
        ) { (result, bucket, _) ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = result.cleanTitle.ifBlank { result.originalText },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TutorialChip(
                            icon = bucket.second,
                            label = "List: ${bucket.first}",
                            tint = bucket.third
                        )
                        result.scheduledDateEpochDay?.let { day ->
                            TutorialChip(
                                icon = TaskMasterIcons.DateRange,
                                label = formatEpochDay(day),
                                tint = PriorityHighColor
                            )
                        }
                        result.scheduledTimeMinutes?.let { mins ->
                            TutorialChip(
                                icon = TaskMasterIcons.Schedule,
                                label = formatTimeMinutes(mins),
                                tint = Things3Blue
                            )
                        }
                        val parsedPriority = result.priority
                        if (parsedPriority != null && parsedPriority != Priority.NONE) {
                            TutorialChip(
                                icon = TaskMasterIcons.Flag,
                                label = parsedPriority.label,
                                tint = PriorityHighColor
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Inbox = quick dump · Today = now · Upcoming = dated · Someday = later",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }

    Spacer(Modifier.height(22.dp))

    SlideHeader(
        title = "Type or Speak — Auto-Sorted",
        subtitle = "Tap + anywhere to add tasks by typing or tapping the Mic. Dates, times, and priority are detected and filed into the right list."
    )
}

// --- SLIDE 3: Areas vs. Projects (Interactive Hierarchy Visualizer) ---

private data class SortExample(
    val taskTitle: String,
    val areaName: String,
    val areaTint: Color,
    val projectName: String?,
    val reason: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveAreasProjectsSlide() {
    val feedback = LocalFeedbackManager.current
    val examples = remember {
        listOf(
            SortExample(
                taskTitle = "Book flight tickets",
                areaName = "Personal",
                areaTint = Things3EveningIndigo,
                projectName = "Plan Goa Trip",
                reason = "Part of a specific goal with a finish line → put it inside a Project."
            ),
            SortExample(
                taskTitle = "Pay electricity bill",
                areaName = "Home",
                areaTint = Things3AnytimeTeal,
                projectName = null,
                reason = "Ongoing household responsibility with no end date → put it right in an Area."
            ),
            SortExample(
                taskTitle = "Design launch deck",
                areaName = "Work",
                areaTint = Things3Blue,
                projectName = "App v1 Launch",
                reason = "Multi-step deliverable → track inside a Project, then Complete & archive to Logbook."
            )
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = examples[selectedIdx]

    TutorialVisualCard {
        // Side-by-side simple definitions
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DefinitionTile(
                icon = TaskMasterIcons.Folder,
                tint = Things3EveningIndigo,
                title = "Area",
                desc = "Ongoing life pillar\n(Work, Home, Health)",
                modifier = Modifier.weight(1f)
            )
            DefinitionTile(
                icon = TaskMasterIcons.Checklist,
                tint = Things3Blue,
                title = "Project",
                desc = "Goal with a finish line\n(Archives when done)",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "TAP A TASK TO SEE WHERE IT BELONGS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            examples.forEachIndexed { idx, ex ->
                val selected = idx == selectedIdx
                Surface(
                    color = if (selected) ex.areaTint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedIdx = idx
                            feedback.performLightTickHaptic()
                        }
                ) {
                    Text(
                        text = ex.taskTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Animated hierarchy preview
        AnimatedContent(
            targetState = active,
            transitionSpec = {
                fadeIn(TaskMasterMotion.emphasizedTween(180))
                    .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(120)))
            },
            label = "areaProjectHierarchy"
        ) { item ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    // Level 1: Area
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = TaskMasterIcons.Folder,
                            contentDescription = null,
                            tint = item.areaTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${item.areaName} (Area)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = item.areaTint
                        )
                    }
                    // Level 2: Optional Project
                    if (item.projectName != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 18.dp)
                        ) {
                            Icon(
                                imageVector = TaskMasterIcons.Checklist,
                                contentDescription = null,
                                tint = Things3Blue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${item.projectName} (Project)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Things3Blue
                            )
                        }
                    }
                    // Level 3: Task
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = if (item.projectName != null) 36.dp else 18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .border(1.6.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = item.taskTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(22.dp))

    SlideHeader(
        title = "Areas vs. Projects",
        subtitle = "Open the sidebar to create Areas for life pillars and Projects for finishable goals — and drag projects straight into Areas."
    )
}

// --- SLIDE 4: Focus Timer (Live Interactive Mini-Timer) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveFocusTimerSlide() {
    val feedback = LocalFeedbackManager.current
    val presets = remember { listOf(5 to "5m", 15 to "15m", 25 to "25m", 10 to "Custom 10m") }
    var selectedPresetIdx by remember { mutableIntStateOf(2) } // 25m
    val totalSeconds = presets[selectedPresetIdx].first * 60
    var remainingSeconds by remember(selectedPresetIdx) { mutableIntStateOf(totalSeconds) }
    var isRunning by remember(selectedPresetIdx) { mutableStateOf(false) }

    LaunchedEffect(isRunning, selectedPresetIdx) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds == 0) {
                isRunning = false
                feedback.playCue(SoundCue.POMODORO_COMPLETE)
            }
        }
    }

    val accent = if (selectedPresetIdx == 0 || selectedPresetIdx == 1) Things3AnytimeTeal else Things3PomodoroCoral
    val progress by animateFloatAsState(
        targetValue = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 1f,
        animationSpec = TaskMasterMotion.emphasizedTween(300),
        label = "demoTimerProgress"
    )

    TutorialVisualCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = TaskMasterIcons.Schedule,
                contentDescription = null,
                tint = Things3Blue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Tap any task's clock icon",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TutorialBadgePill("TRY TIMER", accent)
        }

        Spacer(Modifier.height(10.dp))

        // Ascending preset chips + Custom
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            presets.forEachIndexed { idx, (_, label) ->
                val selected = idx == selectedPresetIdx
                Surface(
                    color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedPresetIdx = idx
                            isRunning = false
                            feedback.performLightTickHaptic()
                        }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Live mini circular timer + play/pause button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(116.dp)
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(
                        width = (size.width - stroke).coerceAtLeast(0f),
                        height = (size.height - stroke).coerceAtLeast(0f)
                    )
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatDurationTimer(remainingSeconds),
                        style = TextStyle(
                            fontFamily = GoogleSansFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isRunning) "Focusing" else "Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }

            Spacer(Modifier.width(20.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        isRunning = !isRunning
                        feedback.performLightTickHaptic()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) TaskMasterIcons.Pause else TaskMasterIcons.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isRunning) "Pause" else "Start",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Pomodoro · Custom · Stopwatch\nChime + 1-tap Break when done",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }

    Spacer(Modifier.height(22.dp))

    SlideHeader(
        title = "Focus Timer Built In",
        subtitle = "Tap the clock icon on any task to open the timer ready when you are. Set any custom duration, hear a gentle chime, and start breaks in 1 tap."
    )
}

// --- SLIDE 5: Everyday Gestures (Live Swipe-to-Trash + Undo + Starter Tasks Toggle) ---

@Composable
private fun InteractiveGesturesAndFinishSlide(
    addStarterTasks: Boolean,
    onToggleStarterTasks: (Boolean) -> Unit
) {
    val feedback = LocalFeedbackManager.current
    var isTrashed by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    TutorialVisualCard {
        Text(
            text = "TRY SWIPING LEFT TO DELETE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary
        )
        Spacer(Modifier.height(8.dp))

        AnimatedContent(
            targetState = isTrashed,
            transitionSpec = {
                (fadeIn(TaskMasterMotion.emphasizedTween(180)) + scaleIn(initialScale = 0.96f))
                    .togetherWith(fadeOut(TaskMasterMotion.emphasizedTween(140)) + scaleOut(targetScale = 0.96f))
            },
            label = "swipeDemoState"
        ) { trashed ->
            if (!trashed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PriorityHighColor.copy(alpha = 0.16f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Delete,
                            contentDescription = null,
                            tint = PriorityHighColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Trash",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PriorityHighColor
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                            .draggable(
                                orientation = Orientation.Horizontal,
                                state = rememberDraggableState { delta ->
                                    dragOffsetX = (dragOffsetX + delta).coerceIn(-240f, 0f)
                                },
                                onDragStopped = {
                                    if (dragOffsetX < -95f) {
                                        isTrashed = true
                                        dragOffsetX = 0f
                                        feedback.playCue(SoundCue.SWIPE_DELETE)
                                    } else {
                                        dragOffsetX = 0f
                                    }
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .border(1.8.dp, Things3Blue, CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "← Swipe me left to test Trash",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = TaskMasterIcons.Delete,
                                contentDescription = "Move demo task to Trash",
                                tint = PriorityHighColor.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        isTrashed = true
                                        dragOffsetX = 0f
                                        feedback.playCue(SoundCue.SWIPE_DELETE)
                                    }
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = TaskMasterIcons.Restore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Kept safely in Trash for 30 days",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                isTrashed = false
                                feedback.performLightTickHaptic()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Things3TodayYellow
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            TutorialListRow(
                icon = TaskMasterIcons.MoreHoriz,
                tint = Things3Blue,
                title = "Top-right ⋯ menu",
                desc = "Bulk Select, Priority Filter & Focus Timer"
            )
            TutorialListRow(
                icon = TaskMasterIcons.Star,
                tint = Things3TodayYellow,
                title = "Home Screen Widgets",
                desc = "Check off Today tasks & view daily focus live"
            )
            TutorialListRow(
                icon = TaskMasterIcons.Settings,
                tint = Things3AnytimeTeal,
                title = "Settings & Replay",
                desc = "Theme, sounds, JSON backup & Quick Tutorial"
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    // Opt-in Starter Practice Tasks toggle
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (addStarterTasks) Things3Blue.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggleStarterTasks(!addStarterTasks) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Checkbox(
                checked = addStarterTasks,
                onCheckedChange = onToggleStarterTasks,
                colors = CheckboxDefaults.colors(checkedColor = Things3Blue)
            )
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add 3 practice tasks to Inbox",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Try the clock timer, drag-to-reorder & swipe Undo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    SlideHeader(
        title = "You're All Set!",
        subtitle = "Replay this guide anytime from Settings → Quick Tutorial."
    )
}

@Composable
private fun DefinitionTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.09f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tint
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun TutorialVisualCard(
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SlideHeader(
    title: String,
    subtitle: String
) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.secondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun TutorialListRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun TutorialBadgePill(
    label: String,
    tint: Color
) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TutorialChip(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = tint
            )
        }
    }
}
