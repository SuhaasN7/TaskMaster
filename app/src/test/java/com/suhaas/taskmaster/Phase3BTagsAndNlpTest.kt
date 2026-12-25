package com.suhaas.taskmaster

import com.suhaas.taskmaster.data.local.dao.TagDao
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskTagCrossRef
import com.suhaas.taskmaster.data.repository.TaskRepository
import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.NewTaskDraft
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.Tag
import com.suhaas.taskmaster.domain.model.Task
import com.suhaas.taskmaster.domain.model.TaskStatus
import com.suhaas.taskmaster.domain.nlp.AutocompleteSuggestion
import com.suhaas.taskmaster.domain.nlp.AutocompleteTriggerKind
import com.suhaas.taskmaster.domain.nlp.ComposerTokenAutocomplete
import com.suhaas.taskmaster.domain.nlp.TaskNaturalLanguageParser
import com.suhaas.taskmaster.ui.screens.TaskViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class Phase3BTagsAndNlpTest {

    private val fixedToday = LocalDate.of(2026, 12, 25)
    private val sampleAreas = listOf(
        Area(id = 1L, title = "Work"),
        Area(id = 2L, title = "Home")
    )
    private val sampleProjects = listOf(
        Project(id = 10L, title = "Goa Trip", areaId = 2L)
    )

    @Test
    fun tagNormalizationStripsHashSpacesAndSpecialChars() {
        assertEquals("errands", Tag.normalizeName("#Errands"))
        assertEquals("5min", Tag.normalizeName("  #5min  "))
        assertEquals("deep-work", Tag.normalizeName("Deep Work"))
        assertEquals("", Tag.normalizeName("   ###   "))
    }

    @Test
    fun typedAtBelongsToAndMultipleHashTagsParseCleanly() {
        val parsed = TaskNaturalLanguageParser.parse(
            input = "Book flights tomorrow 10am @Goa Trip #errands #5min #Errands",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )

        assertEquals("Book flights", parsed.cleanTitle)
        assertEquals(fixedToday.plusDays(1).toEpochDay(), parsed.scheduledDateEpochDay)
        assertEquals(10 * 60, parsed.scheduledTimeMinutes)
        assertEquals(10L, parsed.projectId)
        assertEquals(2L, parsed.areaId)
        assertEquals("Goa Trip", parsed.matchedDestinationName)
        assertEquals(listOf("errands", "5min"), parsed.tagNames)
    }

    @Test
    fun voiceSpokenAtDestinationAndHashtagKeywordsWorkWithoutClashingWithTimes() {
        val parsed = TaskNaturalLanguageParser.parse(
            input = "Buy sunscreen tomorrow at 5pm in Goa Trip hashtag errands tag 5min",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )

        assertEquals("Buy sunscreen", parsed.cleanTitle)
        assertEquals(17 * 60, parsed.scheduledTimeMinutes)
        assertEquals(10L, parsed.projectId)
        assertEquals("Goa Trip", parsed.matchedDestinationName)
        assertEquals(listOf("errands", "5min"), parsed.tagNames)

        // Ensure "at 5pm" alone never falsely triggers a destination
        val timeOnly = TaskNaturalLanguageParser.parse(
            input = "Call bank at 5pm",
            today = fixedToday,
            areas = sampleAreas,
            projects = sampleProjects
        )
        assertEquals("Call bank", timeOnly.cleanTitle)
        assertEquals(17 * 60, timeOnly.scheduledTimeMinutes)
        assertNull(timeOnly.areaId)
        assertNull(timeOnly.projectId)
    }

    @Test
    fun repositoryCreatesDeduplicatesAndAttachesTagsOnDraftSave() = runBlocking {
        val fakeTagDao = InMemoryTagDao()
        val repo = TaskRepository(
            taskDao = FakeTaskDao(),
            areaDao = FakeAreaDao(),
            projectDao = FakeProjectDao(),
            subtaskDao = FakeSubtaskDao(),
            reminderDao = FakeReminderDao(),
            attachmentDao = FakeAttachmentDao(),
            timeSessionDao = FakeTimeSessionDao(),
            tagDao = fakeTagDao
        )

        val result = repo.createTaskWithExtras(
            NewTaskDraft(
                title = "Buy coffee",
                tagNames = listOf("#Errands", "5min", "errands")
            )
        )

        val allTags = repo.getTags().first()
        assertEquals(listOf("errands", "5min"), allTags.map { it.name })
        assertEquals(2, fakeTagDao.crossRefs.count { it.taskId == result.taskId })

        // Re-adding existing tag with different casing reuses the same tag ID
        repo.addTagToTask(result.taskId, "ERRANDS")
        assertEquals(2, repo.getTags().first().size)

        // Removing tag detaches cross-ref without deleting the tag definition
        val errandsId = allTags.first { it.name == "errands" }.id
        repo.removeTagFromTask(result.taskId, errandsId)
        assertEquals(1, fakeTagDao.crossRefs.count { it.taskId == result.taskId })
    }

    @Test
    fun repositoryStandaloneTagCreateNormalizesAndDeduplicates() = runBlocking {
        val repo = TaskRepository(
            taskDao = FakeTaskDao(),
            areaDao = FakeAreaDao(),
            projectDao = FakeProjectDao(),
            subtaskDao = FakeSubtaskDao(),
            reminderDao = FakeReminderDao(),
            attachmentDao = FakeAttachmentDao(),
            timeSessionDao = FakeTimeSessionDao(),
            tagDao = InMemoryTagDao()
        )

        val firstId = repo.getOrCreateTag("  #Calls  ")
        val duplicateId = repo.getOrCreateTag("calls")
        val blankId = repo.getOrCreateTag("   ### ")

        assertEquals(firstId, duplicateId)
        assertNull(blankId)
        assertEquals(listOf("calls"), repo.getTags().first().map { it.name })
    }

    @Test
    fun todayListSortsChronologicallyByTimeThenUntimedThenCompleted() {
        val items = listOf(
            Task(id = 1L, title = "Untimed B", scheduledTimeMinutes = null, sortOrder = 2),
            Task(id = 2L, title = "Done Morning", status = TaskStatus.COMPLETED, scheduledTimeMinutes = 8 * 60),
            Task(id = 3L, title = "Evening 8pm", scheduledTimeMinutes = 20 * 60, priority = Priority.LOW),
            Task(id = 4L, title = "Morning 8am", scheduledTimeMinutes = 8 * 60, priority = Priority.LOW),
            Task(id = 5L, title = "Untimed A", scheduledTimeMinutes = null, sortOrder = 1),
            Task(id = 6L, title = "Afternoon 6pm", scheduledTimeMinutes = 18 * 60, priority = Priority.HIGH),
            Task(id = 7L, title = "Morning 9am", scheduledTimeMinutes = 9 * 60, priority = Priority.NONE),
            Task(id = 8L, title = "Done Untimed", status = TaskStatus.COMPLETED, scheduledTimeMinutes = null)
        )

        val sorted = TaskViewModel.sortTodayListByTime(items)

        assertEquals(
            listOf(
                "Morning 8am",
                "Morning 9am",
                "Afternoon 6pm",
                "Evening 8pm",
                "Untimed A",
                "Untimed B",
                "Done Morning",
                "Done Untimed"
            ),
            sorted.map { it.title }
        )
    }

    @Test
    fun autocompleteDetectsFiltersAndAppliesBelongsToTokens() {
        // Email address should NOT trigger @ autocomplete
        assertNull(
            ComposerTokenAutocomplete.detectActiveTrigger(
                text = "Email john@example.com",
                cursorIndex = "Email john@example.com".length,
                areas = sampleAreas,
                projects = sampleProjects
            )
        )

        val input = "Book flights @go"
        val trigger = ComposerTokenAutocomplete.detectActiveTrigger(
            text = input,
            cursorIndex = input.length,
            areas = sampleAreas,
            projects = sampleProjects
        )!!
        assertEquals(AutocompleteTriggerKind.BELONGS_TO, trigger.kind)
        assertEquals("go", trigger.query)

        val suggestions = ComposerTokenAutocomplete.buildSuggestions(
            trigger = trigger,
            areas = sampleAreas,
            projects = sampleProjects,
            tags = emptyList(),
            fullText = input
        )
        assertEquals(1, suggestions.size)
        val projectSuggestion = suggestions.first() as AutocompleteSuggestion.ProjectItem
        assertEquals("Goa Trip", projectSuggestion.project.title)
        assertEquals("Home", projectSuggestion.parentAreaTitle)

        val (appliedText, appliedCursor) = ComposerTokenAutocomplete.applySuggestion(
            text = input,
            trigger = trigger,
            suggestion = projectSuggestion
        )
        assertEquals("Book flights @Goa Trip ", appliedText)
        assertEquals(appliedText.length, appliedCursor)

        // Once "@Goa Trip " is completed with trailing space, popup dismisses automatically
        assertNull(
            ComposerTokenAutocomplete.detectActiveTrigger(
                text = appliedText,
                cursorIndex = appliedCursor,
                areas = sampleAreas,
                projects = sampleProjects
            )
        )
    }

    @Test
    fun autocompleteFiltersExistingTagsHidesDuplicatesAndOffersCreateNew() {
        val sampleTags = listOf(
            Tag(id = 1L, name = "errands"),
            Tag(id = 2L, name = "5min"),
            Tag(id = 3L, name = "calls")
        )

        val input = "Buy milk #errands #c"
        val trigger = ComposerTokenAutocomplete.detectActiveTrigger(
            text = input,
            cursorIndex = input.length
        )!!
        assertEquals(AutocompleteTriggerKind.TAG, trigger.kind)
        assertEquals("c", trigger.query)

        val suggestions = ComposerTokenAutocomplete.buildSuggestions(
            trigger = trigger,
            areas = sampleAreas,
            projects = sampleProjects,
            tags = sampleTags,
            fullText = input
        )
        // Should offer existing "calls" plus "+ Create #c" (and never duplicate "#errands")
        assertEquals(2, suggestions.size)
        assertEquals("calls", (suggestions[0] as AutocompleteSuggestion.ExistingTag).tag.name)
        assertEquals("c", (suggestions[1] as AutocompleteSuggestion.CreateTag).normalizedName)

        val (appliedText, appliedCursor) = ComposerTokenAutocomplete.applySuggestion(
            text = input,
            trigger = trigger,
            suggestion = suggestions[0]
        )
        assertEquals("Buy milk #errands #calls ", appliedText)
        assertEquals(appliedText.length, appliedCursor)
    }
}

private class InMemoryTagDao : TagDao {
    private var nextId = 1L
    private val tagsFlow = MutableStateFlow<List<TagEntity>>(emptyList())
    val crossRefs = mutableSetOf<TaskTagCrossRef>()

    override fun getAllTags(): Flow<List<TagEntity>> = tagsFlow
    override suspend fun getAllTagsOnce(): List<TagEntity> = tagsFlow.value
    override suspend fun findByNameIgnoreCase(name: String): TagEntity? =
        tagsFlow.value.firstOrNull { it.name.equals(name, ignoreCase = true) }

    override suspend fun insertTag(tag: TagEntity): Long {
        if (findByNameIgnoreCase(tag.name) != null) return -1L
        val assigned = tag.copy(id = nextId++)
        tagsFlow.value = tagsFlow.value + assigned
        return assigned.id
    }

    override suspend fun deleteTag(tag: TagEntity) {
        tagsFlow.value = tagsFlow.value.filterNot { it.id == tag.id }
        crossRefs.removeAll { it.tagId == tag.id }
    }

    override suspend fun insertTaskTagCrossRef(crossRef: TaskTagCrossRef) {
        crossRefs.add(crossRef)
    }

    override suspend fun deleteTaskTagCrossRef(taskId: Long, tagId: Long) {
        crossRefs.removeAll { it.taskId == taskId && it.tagId == tagId }
    }

    override suspend fun clearTagsForTask(taskId: Long) {
        crossRefs.removeAll { it.taskId == taskId }
    }
}
