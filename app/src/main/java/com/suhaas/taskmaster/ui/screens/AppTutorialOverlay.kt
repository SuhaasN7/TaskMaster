package com.suhaas.taskmaster.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.audio.LocalFeedbackManager
import com.suhaas.taskmaster.audio.SoundCue
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.components.AnimatedStrikeTitle
import com.suhaas.taskmaster.ui.components.CircularCheckbox
import com.suhaas.taskmaster.ui.components.PriorityPill
import com.suhaas.taskmaster.ui.components.TagPill
import com.suhaas.taskmaster.ui.icons.TaskMasterIcons
import com.suhaas.taskmaster.ui.theme.GoogleSansFontFamily
import com.suhaas.taskmaster.ui.theme.PriorityHighColor
import com.suhaas.taskmaster.ui.theme.TaskMasterMotion
import com.suhaas.taskmaster.ui.theme.Things3AnytimeTeal
import com.suhaas.taskmaster.ui.theme.Things3Blue
import com.suhaas.taskmaster.ui.theme.Things3LogbookGreen
import com.suhaas.taskmaster.ui.theme.Things3PomodoroCoral
import com.suhaas.taskmaster.ui.theme.Things3TodayYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TUTORIAL_PAGE_COUNT = 4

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
            // Minimal top bar: page count + Skip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / $TUTORIAL_PAGE_COUNT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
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

            // 4 crisp, to-the-point slides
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
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    when (page) {
                        0 -> QuickCaptureSlide()
                        1 -> AreasAndProjectsSlide()
                        2 -> TimelineAndFocusSlide()
                        3 -> ReadyToGoSlide(
                            addStarterTasks = addStarterTasks,
                            onToggleStarterTasks = { addStarterTasks = it }
                        )
                    }
                }
            }

            // Bottom indicator + Back / Next / Get Started
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(TUTORIAL_PAGE_COUNT) { idx ->
                        val selected = idx == pagerState.currentPage
                        val width by animateDpAsState(
                            targetValue = if (selected) 22.dp else 7.dp,
                            animationSpec = TaskMasterMotion.emphasizedTween(200),
                            label = "tutDotW"
                        )
                        val color by animateColorAsState(
                            targetValue = if (selected) Things3Blue else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = TaskMasterMotion.emphasizedTween(200),
                            label = "tutDotC"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (pagerState.currentPage > 0) {
                        TextButton(
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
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
                                if (addStarterTasks) onAddStarterTasks()
                                onFinish()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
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

// --- SLIDE 1: Type or Speak with @ and # ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickCaptureSlide() {
    val feedback = LocalFeedbackManager.current
    val demoAreas = remember { listOf(Area(id = 1, title = "Home")) }
    val demoProjects = remember { listOf(Project(id = 2, title = "Goa Trip")) }
    val examples = remember {
        listOf(
            "Book flights tomorrow 10am @Goa Trip #errands",
            "Pay bill Friday !high @Home #5min"
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val parsed = remember(selectedIdx) {
        TaskNaturalLanguageParser.parse(
            input = examples[selectedIdx],
            areas = demoAreas,
            projects = demoProjects
        )
    }

    CleanCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "TAP TO PREVIEW SMART ADD",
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

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            examples.forEachIndexed { idx, text ->
                val active = idx == selectedIdx
                Surface(
                    color = if (active) Things3Blue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedIdx = idx
                            feedback.performLightTickHaptic()
                        }
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = parsed,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "nlpDemo"
        ) { res ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = res.cleanTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        res.priority?.let { PriorityPill(priority = it) }
                        res.tagNames.forEach { TagPill(name = it) }
                        res.matchedDestinationName?.let {
                            MiniMetaChip("@$it", Things3AnytimeTeal)
                        }
                        res.scheduledDateEpochDay?.let {
                            MiniMetaChip(formatEpochDay(it), Things3Blue)
                        }
                        res.scheduledTimeMinutes?.let {
                            MiniMetaChip(formatTimeMinutes(it), Things3Blue)
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(26.dp))

    CleanSlideHeader(
        title = "Type or Speak Naturally",
        subtitle = "Tap + anywhere to add tasks. Use @ for Areas/Projects, # for tags, and + Next to jot down multiple tasks fast."
    )
}

// --- SLIDE 2: Areas vs Projects ---

@Composable
private fun AreasAndProjectsSlide() {
    val feedback = LocalFeedbackManager.current
    var showProjectExample by remember { mutableStateOf(true) }

    CleanCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = if (!showProjectExample) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(12.dp),
                border = if (!showProjectExample) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        showProjectExample = false
                        feedback.performLightTickHaptic()
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("🏠 Area", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Ongoing life pillar (Work, Home, Health)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Surface(
                color = if (showProjectExample) {
                    Things3AnytimeTeal.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(12.dp),
                border = if (showProjectExample) BorderStroke(1.dp, Things3AnytimeTeal.copy(alpha = 0.55f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        showProjectExample = true
                        feedback.performLightTickHaptic()
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "✈️ Project",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Things3AnytimeTeal
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Colored goal with a finish line",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = showProjectExample,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "areaVsProjDemo"
        ) { isProj ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isProj) Things3AnytimeTeal else Things3Blue)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isProj) "Book flight tickets" else "Pay electricity bill",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isProj) {
                                "✈️ Goa Trip · Project color appears on Timeline"
                            } else {
                                "🏠 Home · Ongoing task with no finish line"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isProj) Things3AnytimeTeal else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(26.dp))

    CleanSlideHeader(
        title = "Areas & Colored Projects",
        subtitle = "Keep ongoing areas clean with emojis, and use colored Projects for goals — they archive neatly into Logbook when complete."
    )
}

// --- SLIDE 3: Today Timeline + Split-Flap Focus Timer ---

@Composable
private fun TimelineAndFocusSlide() {
    val feedback = LocalFeedbackManager.current
    var demoDone by remember { mutableStateOf(false) }
    var timerRunning by remember { mutableStateOf(false) }
    var demoSeconds by remember { mutableIntStateOf(25 * 60) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && demoSeconds > 0) {
            delay(1000L)
            demoSeconds -= 1
        }
    }

    val formatted = formatDurationTimer(demoSeconds)
    val digits = formatted.replace(":", "")

    CleanCard {
        // Mini timeline card with real Bubble Pop checkoff
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(46.dp)) {
                Text(
                    text = "2:00 PM",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Things3PomodoroCoral
                )
                Text(
                    text = "1h",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Things3PomodoroCoral)
            )
            Spacer(Modifier.width(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    CircularCheckbox(
                        checked = demoDone,
                        onCheckedChange = {
                            demoDone = !demoDone
                            if (demoDone) feedback.playCue(SoundCue.TASK_COMPLETE)
                            else feedback.performLightTickHaptic()
                        },
                        uncheckedBorderColor = Things3Blue,
                        checkedFillColor = Things3Blue
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedStrikeTitle(
                            text = "Deep work sprint",
                            completed = demoDone
                        )
                        Text(
                            text = if (demoDone) "Completed!" else "Tap circle or try timer below",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Compact Split-Flap mini-timer preview
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (digits.length >= 4) {
                    MiniFlapTile(digits[0])
                    MiniFlapTile(digits[1])
                    Text(
                        text = ":",
                        style = TextStyle(fontFamily = GoogleSansFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    MiniFlapTile(digits[2])
                    MiniFlapTile(digits[3])
                }
            }
            Button(
                onClick = {
                    timerRunning = !timerRunning
                    feedback.performLightTickHaptic()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Things3PomodoroCoral,
                    contentColor = Color.White
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (timerRunning) TaskMasterIcons.Pause else TaskMasterIcons.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (timerRunning) "Pause" else "Try Flip",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    Spacer(Modifier.height(26.dp))

    CleanSlideHeader(
        title = "Timeline & Split-Flap Focus",
        subtitle = "Switch Today between List and Timeline in one tap, and tap any task's clock to launch your Ring or Split-Flap Focus Timer."
    )
}

@Composable
private fun MiniFlapTile(ch: Char) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.size(width = 28.dp, height = 38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = ch.toString(),
                style = TextStyle(
                    fontFamily = GoogleSansFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            )
        }
    }
}

// --- SLIDE 4: Essentials & Ready ---

@Composable
private fun ReadyToGoSlide(
    addStarterTasks: Boolean,
    onToggleStarterTasks: (Boolean) -> Unit
) {
    CleanCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CompactTipRow(
                icon = TaskMasterIcons.Delete,
                tint = PriorityHighColor,
                title = "Swipe left to Trash",
                subtitle = "Kept safely for 30 days with instant Undo"
            )
            CompactTipRow(
                icon = TaskMasterIcons.Star,
                tint = Things3TodayYellow,
                title = "Home Screen Widgets",
                subtitle = "Check off Today's list live from your home screen"
            )
            CompactTipRow(
                icon = TaskMasterIcons.Settings,
                tint = Things3LogbookGreen,
                title = "100% Offline & Private",
                subtitle = "Theme, sounds & JSON backup in Settings"
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (addStarterTasks) Things3Blue.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggleStarterTasks(!addStarterTasks) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Checkbox(
                checked = addStarterTasks,
                onCheckedChange = onToggleStarterTasks,
                colors = CheckboxDefaults.colors(checkedColor = Things3Blue)
            )
            Text(
                text = "Add 3 starter practice tasks to Inbox",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    Spacer(Modifier.height(20.dp))

    CleanSlideHeader(
        title = "You're Ready",
        subtitle = "Clean, fast, and completely yours."
    )
}

@Composable
private fun CleanCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun CleanSlideHeader(title: String, subtitle: String) {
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
        textAlign = TextAlign.Center
    )
}

@Composable
private fun CompactTipRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.13f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniMetaChip(label: String, tint: Color) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = tint,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}
