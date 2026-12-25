package com.suhaas.taskmaster.domain.nlp

import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.Tag

enum class AutocompleteTriggerKind {
    BELONGS_TO,
    TAG
}

data class ActiveAutocompleteTrigger(
    val kind: AutocompleteTriggerKind,
    val query: String,
    val startIndex: Int,
    val endIndex: Int
)

sealed class AutocompleteSuggestion {
    data class ProjectItem(
        val project: Project,
        val parentAreaTitle: String?
    ) : AutocompleteSuggestion()

    data class AreaItem(
        val area: Area
    ) : AutocompleteSuggestion()

    data class ExistingTag(
        val tag: Tag
    ) : AutocompleteSuggestion()

    data class CreateTag(
        val normalizedName: String
    ) : AutocompleteSuggestion()
}

object ComposerTokenAutocomplete {

    private val hashTagTokenRegex = Regex("""(?:^|\s)#([A-Za-z0-9][A-Za-z0-9_-]*)""")

    fun detectActiveTrigger(
        text: String,
        cursorIndex: Int,
        areas: List<Area> = emptyList(),
        projects: List<Project> = emptyList()
    ): ActiveAutocompleteTrigger? {
        if (text.isEmpty()) return null
        val safeCursor = cursorIndex.coerceIn(0, text.length)
        val beforeCursor = text.substring(0, safeCursor)

        // Check active '#' token first (no spaces allowed inside a tag token)
        val lastHash = beforeCursor.lastIndexOf('#')
        val lastAt = beforeCursor.lastIndexOf('@')

        if (lastHash > lastAt && lastHash >= 0) {
            val precededByBoundary = lastHash == 0 || beforeCursor[lastHash - 1].isWhitespace()
            if (precededByBoundary) {
                val query = beforeCursor.substring(lastHash + 1)
                if (query.none { it.isWhitespace() || it == '#' || it == '@' }) {
                    return ActiveAutocompleteTrigger(
                        kind = AutocompleteTriggerKind.TAG,
                        query = query,
                        startIndex = lastHash,
                        endIndex = safeCursor
                    )
                }
            }
        }

        if (lastAt >= 0) {
            val precededByBoundary = lastAt == 0 || beforeCursor[lastAt - 1].isWhitespace()
            if (precededByBoundary) {
                val query = beforeCursor.substring(lastAt + 1)
                if (query.contains('#') || query.contains('@') || query.contains('\n')) {
                    return null
                }
                // If the user already typed a space after an exact known Area/Project name,
                // dismiss the popup so they can keep typing the rest of the task smoothly.
                if (query.contains(' ')) {
                    val beforeTrailingSpace = query.trimEnd()
                    val knownNames = (projects.map { it.title } + areas.map { it.title })
                    val exactAlreadyCompleted = query.endsWith(' ') &&
                        knownNames.any { it.equals(beforeTrailingSpace, ignoreCase = true) }
                    if (exactAlreadyCompleted) return null

                    // Allow multi-word matching only while at least one project/area still matches
                    val trimmed = query.trim().lowercase()
                    val hasMultiWordCandidate = knownNames.any {
                        it.lowercase().startsWith(trimmed) || it.lowercase().contains(trimmed)
                    }
                    if (!hasMultiWordCandidate) return null
                }
                return ActiveAutocompleteTrigger(
                    kind = AutocompleteTriggerKind.BELONGS_TO,
                    query = query,
                    startIndex = lastAt,
                    endIndex = safeCursor
                )
            }
        }

        return null
    }

    fun buildSuggestions(
        trigger: ActiveAutocompleteTrigger,
        areas: List<Area>,
        projects: List<Project>,
        tags: List<Tag>,
        fullText: String,
        alreadyAttachedTagNames: List<String> = emptyList()
    ): List<AutocompleteSuggestion> {
        val q = trigger.query.trim().lowercase()
        return when (trigger.kind) {
            AutocompleteTriggerKind.BELONGS_TO -> {
                val areaById = areas.associateBy { it.id }
                val matchingProjects = projects
                    .filter { q.isEmpty() || it.title.lowercase().contains(q) }
                    .sortedWith(
                        compareByDescending<Project> { q.isNotEmpty() && it.title.lowercase().startsWith(q) }
                            .thenBy { it.title.lowercase() }
                    )
                    .map { project ->
                        AutocompleteSuggestion.ProjectItem(
                            project = project,
                            parentAreaTitle = project.areaId?.let { areaById[it]?.title }
                        )
                    }
                val matchingAreas = areas
                    .filter { q.isEmpty() || it.title.lowercase().contains(q) }
                    .sortedWith(
                        compareByDescending<Area> { q.isNotEmpty() && it.title.lowercase().startsWith(q) }
                            .thenBy { it.title.lowercase() }
                    )
                    .map { AutocompleteSuggestion.AreaItem(it) }

                matchingProjects + matchingAreas
            }

            AutocompleteTriggerKind.TAG -> {
                // Collect tags already present outside the currently edited trigger span
                val textWithoutTrigger = buildString {
                    append(fullText.substring(0, trigger.startIndex.coerceIn(0, fullText.length)))
                    append(' ')
                    append(fullText.substring(trigger.endIndex.coerceIn(0, fullText.length)))
                }
                val usedInText = hashTagTokenRegex.findAll(textWithoutTrigger)
                    .map { Tag.normalizeName(it.groupValues[1]) }
                    .filter { it.isNotEmpty() }
                    .toSet()
                val usedNames = usedInText + alreadyAttachedTagNames.map { Tag.normalizeName(it) }

                val matchingExisting = tags
                    .filter { tag ->
                        val norm = tag.name.lowercase()
                        norm !in usedNames && (q.isEmpty() || norm.contains(q))
                    }
                    .sortedWith(
                        compareByDescending<Tag> { q.isNotEmpty() && it.name.lowercase().startsWith(q) }
                            .thenBy { it.name.lowercase() }
                    )
                    .map { AutocompleteSuggestion.ExistingTag(it) }

                val normalizedNew = Tag.normalizeName(trigger.query)
                val exactTagExists = tags.any { it.name.equals(normalizedNew, ignoreCase = true) }
                val canCreate = normalizedNew.isNotEmpty() && !exactTagExists && normalizedNew !in usedNames

                if (canCreate) {
                    matchingExisting + AutocompleteSuggestion.CreateTag(normalizedNew)
                } else {
                    matchingExisting
                }
            }
        }
    }

    fun applySuggestion(
        text: String,
        trigger: ActiveAutocompleteTrigger,
        suggestion: AutocompleteSuggestion
    ): Pair<String, Int> {
        val safeStart = trigger.startIndex.coerceIn(0, text.length)
        val safeEnd = trigger.endIndex.coerceIn(safeStart, text.length)
        val token = when (suggestion) {
            is AutocompleteSuggestion.ProjectItem -> "@${suggestion.project.title}"
            is AutocompleteSuggestion.AreaItem -> "@${suggestion.area.title}"
            is AutocompleteSuggestion.ExistingTag -> "#${suggestion.tag.name}"
            is AutocompleteSuggestion.CreateTag -> "#${suggestion.normalizedName}"
        }
        val suffix = text.substring(safeEnd)
        val needsTrailingSpace = suffix.isEmpty() || !suffix.first().isWhitespace()
        val insertion = if (needsTrailingSpace) "$token " else token
        val newText = text.substring(0, safeStart) + insertion + suffix
        val newCursor = safeStart + token.length + 1 // right after the trailing space
        return newText to newCursor.coerceAtMost(newText.length)
    }
}
