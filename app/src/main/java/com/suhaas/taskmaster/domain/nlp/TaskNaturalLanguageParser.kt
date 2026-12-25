package com.suhaas.taskmaster.domain.nlp

import com.suhaas.taskmaster.domain.model.Area
import com.suhaas.taskmaster.domain.model.Priority
import com.suhaas.taskmaster.domain.model.Project
import com.suhaas.taskmaster.domain.model.RecurrenceFrequency
import com.suhaas.taskmaster.domain.model.RecurrenceMode
import com.suhaas.taskmaster.domain.model.RecurrenceRule
import com.suhaas.taskmaster.domain.model.ScheduleBucket
import com.suhaas.taskmaster.domain.model.Tag
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

enum class ParsedTokenKind {
    SCHEDULE,
    DEADLINE,
    RECURRENCE,
    PRIORITY,
    DESTINATION,
    TAG,
    REMINDER
}

data class ParsedTokenSpan(
    val range: IntRange,
    val kind: ParsedTokenKind
)

data class ParsedTaskInput(
    val originalText: String,
    val cleanTitle: String,
    val scheduleBucket: ScheduleBucket? = null,
    val scheduledDateEpochDay: Long? = null,
    val scheduledTimeMinutes: Int? = null,
    val deadlineEpochDay: Long? = null,
    val priority: Priority? = null,
    val areaId: Long? = null,
    val projectId: Long? = null,
    val matchedDestinationName: String? = null,
    val tagNames: List<String> = emptyList(),
    val recurrenceRule: RecurrenceRule? = null,
    val reminderOffsetMinutesBefore: Int? = null,
    val reminderRelativeFromNowMinutes: Int? = null,
    val spans: List<ParsedTokenSpan> = emptyList()
) {
    val hasMatches: Boolean
        get() = spans.isNotEmpty()
}

/**
 * Fast, 100% offline, deterministic natural-language parser for quick task capture.
 *
 * Supported syntax examples:
 * - Dates: `today`, `tonight`, `this evening`, `tomorrow`, `tmrw`, `next fri`, `monday`, `in 3 days`, `dec 25`, `someday`
 * - Times: `at 5pm`, `9:30 am`, `at 18:30`, `morning`, `afternoon`
 * - Recurrence: `daily`, `every day`, `every 2 weeks`, `every other day`, `every mon and wed`, `every weekday`, `monthly`, `yearly`
 * - Deadlines: `due friday`, `due tomorrow`, `by dec 25`, `deadline next week`
 * - Reminders: `remind 15m before`, `remind me 1h before`, `remind in 30m`
 * - Priority: `!high`, `!med`, `!low`, `p1`, `p2`, `p3`, `!!!`, `!!`, `high priority`
 * - Belongs To (Areas / Projects): `@Work`, `@Personal`, `@Launch v1`, or spoken `at Work` / `in Launch v1`
 * - Tags: `#errands`, `#5min`, `#waiting`, or spoken `hashtag errands` / `tag 5min`
 */
object TaskNaturalLanguageParser {

    private val PRIORITY_HIGH_REGEX = Regex("""(?i)(?:(?<!\S)!!!(?!\S)|(?<!\S)!high\b|\bp1\b|\bhigh\s+priority\b)""")
    private val PRIORITY_MEDIUM_REGEX = Regex("""(?i)(?:(?<!\S)!!(?!\S)|(?<!\S)!med(?:ium)?\b|\bp2\b|\bmed(?:ium)?\s+priority\b)""")
    private val PRIORITY_LOW_REGEX = Regex("""(?i)(?:(?<!\S)!low\b|\bp3\b|\blow\s+priority\b)""")
    private val HASHTAG_TOKEN_REGEX = Regex("""(?<!\S)#([A-Za-z0-9][A-Za-z0-9_-]{0,29})(?=\s|$|[,.;!?])""")
    private val SPOKEN_TAG_REGEX = Regex("""(?i)\b(?:hashtag|tag)\s+([A-Za-z0-9][A-Za-z0-9_-]{0,29})\b""")

    private val REMIND_BEFORE_REGEX = Regex(
        """(?i)\bremind(?:\s+me)?\s+(\d+)\s*(m|min|mins|minute|minutes|h|hr|hrs|hour|hours)\s+before\b"""
    )
    private val REMIND_IN_REGEX = Regex(
        """(?i)\bremind(?:\s+me)?\s+in\s+(\d+)\s*(m|min|mins|minute|minutes|h|hr|hrs|hour|hours)\b"""
    )

    private val WEEKDAY_TOKEN = """(?:mon(?:day)?|tue(?:s(?:day)?)?|wed(?:nesday)?|thu(?:r(?:s(?:day)?)?)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?)"""
    private val MONTH_TOKEN = """(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)"""

    private val RECUR_EVERY_OTHER_REGEX = Regex("""(?i)\bevery\s+other\s+(day|week|month|year)\b""")
    private val RECUR_EVERY_N_REGEX = Regex("""(?i)\bevery\s+(\d+)\s+(days?|weeks?|months?|years?)\b""")
    private val RECUR_WEEKDAYS_REGEX = Regex("""(?i)\bevery\s+weekdays?\b""")
    private val RECUR_WEEKENDS_REGEX = Regex("""(?i)\bevery\s+weekends?\b""")
    private val RECUR_DAYS_LIST_REGEX = Regex(
        """(?i)\bevery\s+($WEEKDAY_TOKEN(?:\s*(?:,|\band\b|&)\s*$WEEKDAY_TOKEN)*)\b"""
    )
    private val RECUR_SIMPLE_REGEX = Regex("""(?i)\b(?:every\s+(day|week|month|year)|(daily|weekly|monthly|yearly))\b""")

    private val DATE_CORE_EXPR =
        """(?:today|tomorrow|tmrw|next\s+week|in\s+\d+\s+(?:days?|weeks?|months?)|(?:(?:this|next)\s+)?$WEEKDAY_TOKEN|$MONTH_TOKEN\s+\d{1,2}(?:st|nd|rd|th)?|\d{1,2}(?:st|nd|rd|th)?\s+$MONTH_TOKEN)"""

    private val DEADLINE_REGEX = Regex("""(?i)\b(?:due|deadline|by)\s+($DATE_CORE_EXPR)\b""")

    private val EVENING_REGEX = Regex("""(?i)\b(?:this\s+evening|tonight)\b""")
    private val TODAY_REGEX = Regex("""(?i)\btoday\b""")
    private val TOMORROW_REGEX = Regex("""(?i)\b(?:tomorrow|tmrw)\b""")
    private val SOMEDAY_REGEX = Regex("""(?i)\bsomeday\b""")
    private val INBOX_REGEX = Regex("""(?i)\binbox\b""")
    private val IN_RELATIVE_DATE_REGEX = Regex("""(?i)\bin\s+(\d+)\s+(days?|weeks?|months?)\b""")
    private val NEXT_WEEK_REGEX = Regex("""(?i)\bnext\s+week\b""")
    private val MONTH_DAY_REGEX = Regex("""(?i)\b(?:on\s+)?($MONTH_TOKEN)\s+(\d{1,2})(?:st|nd|rd|th)?\b""")
    private val DAY_MONTH_REGEX = Regex("""(?i)\b(?:on\s+)?(\d{1,2})(?:st|nd|rd|th)?\s+($MONTH_TOKEN)\b""")
    private val WEEKDAY_REGEX = Regex("""(?i)\b(?:on\s+)?(this\s+|next\s+)?($WEEKDAY_TOKEN)\b""")

    private val TIME_AMPM_REGEX = Regex("""(?i)\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""")
    private val TIME_24H_REGEX = Regex("""(?i)\bat\s+(\d{1,2}):(\d{2})\b""")
    private val TIME_PERIOD_REGEX = Regex("""(?i)\b(?:in\s+the\s+)?(morning|afternoon)\b""")

    private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")

    fun parse(
        input: String,
        today: LocalDate = LocalDate.now(),
        areas: List<Area> = emptyList(),
        projects: List<Project> = emptyList(),
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY
    ): ParsedTaskInput {
        if (input.isBlank()) {
            return ParsedTaskInput(originalText = input, cleanTitle = input.trim())
        }

        val used = BooleanArray(input.length)
        val spans = mutableListOf<ParsedTokenSpan>()

        fun isRangeFree(range: IntRange): Boolean {
            if (range.first < 0 || range.last >= used.size) return false
            for (i in range) {
                if (used[i]) return false
            }
            return true
        }

        fun claim(range: IntRange, kind: ParsedTokenKind): Boolean {
            if (!isRangeFree(range)) return false
            for (i in range) used[i] = true
            spans.add(ParsedTokenSpan(range = range, kind = kind))
            return true
        }

        // 1. Priority
        var priority: Priority? = null
        PRIORITY_HIGH_REGEX.find(input)?.let { m ->
            if (claim(m.range, ParsedTokenKind.PRIORITY)) priority = Priority.HIGH
        }
        if (priority == null) {
            PRIORITY_MEDIUM_REGEX.find(input)?.let { m ->
                if (claim(m.range, ParsedTokenKind.PRIORITY)) priority = Priority.MEDIUM
            }
        }
        if (priority == null) {
            PRIORITY_LOW_REGEX.find(input)?.let { m ->
                if (claim(m.range, ParsedTokenKind.PRIORITY)) priority = Priority.LOW
            }
        }

        // 2. Belongs To Destination (@Project or @Area — typed '@' or voice "at/in <Name>", longest match first)
        var areaId: Long? = null
        var projectId: Long? = null
        var matchedDestName: String? = null
        if (projects.isNotEmpty() || areas.isNotEmpty()) {
            val candidates = buildList {
                projects.forEach { p -> add(DestinationCandidate(p.title, areaId = p.areaId, projectId = p.id)) }
                areas.forEach { a -> add(DestinationCandidate(a.title, areaId = a.id, projectId = null)) }
            }.sortedByDescending { it.title.length }

            if (input.contains('@')) {
                for (candidate in candidates) {
                    val range = findAtDestinationMatch(input, candidate.title, used)
                    if (range != null && claim(range, ParsedTokenKind.DESTINATION)) {
                        areaId = candidate.areaId
                        projectId = candidate.projectId
                        matchedDestName = candidate.title
                        break
                    }
                }
            }
            if (matchedDestName == null) {
                for (candidate in candidates) {
                    val range = findSpokenDestinationMatch(input, candidate.title, used)
                    if (range != null && claim(range, ParsedTokenKind.DESTINATION)) {
                        areaId = candidate.areaId
                        projectId = candidate.projectId
                        matchedDestName = candidate.title
                        break
                    }
                }
            }
        }

        // 2.5 Tags (#errands, #5min, or spoken "hashtag errands" / "tag 5min")
        val extractedTags = LinkedHashSet<String>()
        if (input.contains('#')) {
            HASHTAG_TOKEN_REGEX.findAll(input).forEach { match ->
                val normalized = Tag.normalizeName(match.groupValues[1])
                if (normalized.isNotEmpty() && claim(match.range, ParsedTokenKind.TAG)) {
                    extractedTags.add(normalized)
                }
            }
        }
        SPOKEN_TAG_REGEX.findAll(input).forEach { match ->
            val normalized = Tag.normalizeName(match.groupValues[1])
            if (normalized.isNotEmpty() && claim(match.range, ParsedTokenKind.TAG)) {
                extractedTags.add(normalized)
            }
        }

        // 3. Reminders
        var reminderOffsetBefore: Int? = null
        var reminderRelativeFromNow: Int? = null
        REMIND_BEFORE_REGEX.find(input)?.let { m ->
            val value = m.groupValues[1].toIntOrNull()
            if (value != null && value > 0 && claim(m.range, ParsedTokenKind.REMINDER)) {
                reminderOffsetBefore = toMinutes(value, m.groupValues[2])
            }
        }
        if (reminderOffsetBefore == null) {
            REMIND_IN_REGEX.find(input)?.let { m ->
                val value = m.groupValues[1].toIntOrNull()
                if (value != null && value > 0 && claim(m.range, ParsedTokenKind.REMINDER)) {
                    reminderRelativeFromNow = toMinutes(value, m.groupValues[2])
                }
            }
        }

        // 4. Recurrence
        var recurrenceRule: RecurrenceRule? = null
        RECUR_EVERY_OTHER_REGEX.find(input)?.let { m ->
            val freq = parseFrequencyUnit(m.groupValues[1])
            if (freq != null && claim(m.range, ParsedTokenKind.RECURRENCE)) {
                recurrenceRule = RecurrenceRule(
                    mode = RecurrenceMode.FIXED_SCHEDULE,
                    frequency = freq,
                    interval = 2
                )
            }
        }
        if (recurrenceRule == null) {
            RECUR_EVERY_N_REGEX.find(input)?.let { m ->
                val interval = m.groupValues[1].toIntOrNull()?.coerceIn(1, 365)
                val freq = parseFrequencyUnit(m.groupValues[2])
                if (interval != null && freq != null && claim(m.range, ParsedTokenKind.RECURRENCE)) {
                    recurrenceRule = RecurrenceRule(
                        mode = RecurrenceMode.FIXED_SCHEDULE,
                        frequency = freq,
                        interval = interval
                    )
                }
            }
        }
        if (recurrenceRule == null) {
            RECUR_WEEKDAYS_REGEX.find(input)?.let { m ->
                if (claim(m.range, ParsedTokenKind.RECURRENCE)) {
                    recurrenceRule = RecurrenceRule(
                        mode = RecurrenceMode.FIXED_SCHEDULE,
                        frequency = RecurrenceFrequency.WEEKLY,
                        interval = 1,
                        daysOfWeek = setOf(
                            DayOfWeek.MONDAY,
                            DayOfWeek.TUESDAY,
                            DayOfWeek.WEDNESDAY,
                            DayOfWeek.THURSDAY,
                            DayOfWeek.FRIDAY
                        )
                    )
                }
            }
        }
        if (recurrenceRule == null) {
            RECUR_WEEKENDS_REGEX.find(input)?.let { m ->
                if (claim(m.range, ParsedTokenKind.RECURRENCE)) {
                    recurrenceRule = RecurrenceRule(
                        mode = RecurrenceMode.FIXED_SCHEDULE,
                        frequency = RecurrenceFrequency.WEEKLY,
                        interval = 1,
                        daysOfWeek = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
                    )
                }
            }
        }
        if (recurrenceRule == null) {
            RECUR_DAYS_LIST_REGEX.find(input)?.let { m ->
                val rawList = m.groupValues[1]
                val days = Regex("""(?i)$WEEKDAY_TOKEN""").findAll(rawList)
                    .mapNotNull { parseDayOfWeek(it.value) }
                    .toSet()
                if (days.isNotEmpty() && claim(m.range, ParsedTokenKind.RECURRENCE)) {
                    recurrenceRule = RecurrenceRule(
                        mode = RecurrenceMode.FIXED_SCHEDULE,
                        frequency = RecurrenceFrequency.WEEKLY,
                        interval = 1,
                        daysOfWeek = days
                    )
                }
            }
        }
        if (recurrenceRule == null) {
            RECUR_SIMPLE_REGEX.find(input)?.let { m ->
                val unit = m.groupValues[1].ifEmpty { m.groupValues[2] }
                val freq = parseFrequencyUnit(unit)
                if (freq != null && claim(m.range, ParsedTokenKind.RECURRENCE)) {
                    recurrenceRule = RecurrenceRule(
                        mode = RecurrenceMode.FIXED_SCHEDULE,
                        frequency = freq,
                        interval = 1
                    )
                }
            }
        }

        // 5. Deadline (`due friday`, `by dec 25`, `deadline tomorrow`)
        var deadlineEpochDay: Long? = null
        DEADLINE_REGEX.find(input)?.let { m ->
            val dateExpr = m.groupValues[1]
            val resolved = resolveDateExpression(dateExpr, today, weekStartDay)
            if (resolved != null && claim(m.range, ParsedTokenKind.DEADLINE)) {
                deadlineEpochDay = resolved.toEpochDay()
            }
        }

        // 6. Schedule Bucket / Date
        var scheduleBucket: ScheduleBucket? = null
        var scheduledDateEpochDay: Long? = null

        EVENING_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
            if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                scheduleBucket = ScheduleBucket.EVENING
                scheduledDateEpochDay = today.toEpochDay()
            }
        }
        if (scheduleBucket == null) {
            TODAY_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduleBucket = ScheduleBucket.TODAY
                    scheduledDateEpochDay = today.toEpochDay()
                }
            }
        }
        if (scheduleBucket == null) {
            TOMORROW_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduleBucket = ScheduleBucket.SCHEDULED
                    scheduledDateEpochDay = today.plusDays(1).toEpochDay()
                }
            }
        }
        if (scheduleBucket == null) {
            SOMEDAY_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduleBucket = ScheduleBucket.SOMEDAY
                }
            }
        }
        if (scheduleBucket == null) {
            INBOX_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduleBucket = ScheduleBucket.INBOX
                }
            }
        }
        if (scheduleBucket == null) {
            IN_RELATIVE_DATE_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                val amount = m.groupValues[1].toLongOrNull()
                val date = amount?.takeIf { it > 0 }?.let { addRelativeDate(today, it, m.groupValues[2]) }
                if (date != null && claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduledDateEpochDay = date.toEpochDay()
                    scheduleBucket = if (date.isAfter(today)) ScheduleBucket.SCHEDULED else ScheduleBucket.TODAY
                }
            }
        }
        if (scheduleBucket == null) {
            NEXT_WEEK_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    val nextWeekStart = today.with(TemporalAdjusters.next(weekStartDay))
                    scheduledDateEpochDay = nextWeekStart.toEpochDay()
                    scheduleBucket = ScheduleBucket.SCHEDULED
                }
            }
        }
        if (scheduleBucket == null) {
            MONTH_DAY_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                val date = resolveMonthDay(m.groupValues[1], m.groupValues[2].toIntOrNull(), today)
                if (date != null && claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduledDateEpochDay = date.toEpochDay()
                    scheduleBucket = if (date.isAfter(today)) ScheduleBucket.SCHEDULED else ScheduleBucket.TODAY
                }
            }
        }
        if (scheduleBucket == null) {
            DAY_MONTH_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                val date = resolveMonthDay(m.groupValues[2], m.groupValues[1].toIntOrNull(), today)
                if (date != null && claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduledDateEpochDay = date.toEpochDay()
                    scheduleBucket = if (date.isAfter(today)) ScheduleBucket.SCHEDULED else ScheduleBucket.TODAY
                }
            }
        }
        if (scheduleBucket == null) {
            WEEKDAY_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                val qualifier = m.groupValues[1].trim().lowercase()
                val dow = parseDayOfWeek(m.groupValues[2])
                if (dow != null && claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    val date = resolveWeekday(today, dow, forceNextWeek = qualifier == "next", weekStartDay = weekStartDay)
                    scheduledDateEpochDay = date.toEpochDay()
                    scheduleBucket = if (date.isAfter(today)) ScheduleBucket.SCHEDULED else ScheduleBucket.TODAY
                }
            }
        }

        // 7. Scheduled Time
        var scheduledTimeMinutes: Int? = null
        TIME_AMPM_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull()
            val minute = m.groupValues[2].ifEmpty { "0" }.toIntOrNull()
            val meridiem = m.groupValues[3].lowercase()
            if (rawHour != null && rawHour in 1..12 && minute != null && minute in 0..59 &&
                claim(m.range, ParsedTokenKind.SCHEDULE)
            ) {
                val hour24 = when {
                    meridiem == "am" && rawHour == 12 -> 0
                    meridiem == "pm" && rawHour != 12 -> rawHour + 12
                    else -> rawHour
                }
                scheduledTimeMinutes = hour24 * 60 + minute
            }
        }
        if (scheduledTimeMinutes == null) {
            TIME_24H_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                val hour = m.groupValues[1].toIntOrNull()
                val minute = m.groupValues[2].toIntOrNull()
                if (hour != null && hour in 0..23 && minute != null && minute in 0..59 &&
                    claim(m.range, ParsedTokenKind.SCHEDULE)
                ) {
                    scheduledTimeMinutes = hour * 60 + minute
                }
            }
        }
        if (scheduledTimeMinutes == null) {
            TIME_PERIOD_REGEX.findAll(input).firstOrNull { isRangeFree(it.range) }?.let { m ->
                if (claim(m.range, ParsedTokenKind.SCHEDULE)) {
                    scheduledTimeMinutes = when (m.groupValues[1].lowercase()) {
                        "morning" -> 9 * 60
                        "afternoon" -> 14 * 60
                        else -> null
                    }
                }
            }
        }

        // If user specified a time (e.g. "Call Sam at 5pm") without a date, schedule for Today.
        if (scheduledTimeMinutes != null && scheduleBucket == null && scheduledDateEpochDay == null) {
            scheduleBucket = ScheduleBucket.TODAY
            scheduledDateEpochDay = today.toEpochDay()
        }

        // If recurring weekly days were set without an explicit schedule date, anchor to next matching weekday.
        if (recurrenceRule?.isRecurring == true && scheduleBucket == null && scheduledDateEpochDay == null) {
            val days = recurrenceRule?.daysOfWeek.orEmpty()
            val anchorDate = if (days.isNotEmpty()) {
                (0L..6L).map { today.plusDays(it) }.firstOrNull { it.dayOfWeek in days } ?: today
            } else {
                today
            }
            scheduledDateEpochDay = anchorDate.toEpochDay()
            scheduleBucket = if (anchorDate.isAfter(today)) ScheduleBucket.SCHEDULED else ScheduleBucket.TODAY
        }

        val sortedSpans = spans.sortedBy { it.range.first }
        val stripped = buildCleanTitle(input, sortedSpans)
        val finalTitle = stripped.ifBlank { input.trim() }

        return ParsedTaskInput(
            originalText = input,
            cleanTitle = finalTitle,
            scheduleBucket = scheduleBucket,
            scheduledDateEpochDay = scheduledDateEpochDay,
            scheduledTimeMinutes = scheduledTimeMinutes,
            deadlineEpochDay = deadlineEpochDay,
            priority = priority,
            areaId = areaId,
            projectId = projectId,
            matchedDestinationName = matchedDestName,
            tagNames = extractedTags.toList(),
            recurrenceRule = recurrenceRule,
            reminderOffsetMinutesBefore = reminderOffsetBefore,
            reminderRelativeFromNowMinutes = reminderRelativeFromNow,
            spans = sortedSpans
        )
    }

    private fun buildCleanTitle(input: String, sortedSpans: List<ParsedTokenSpan>): String {
        if (sortedSpans.isEmpty()) return input.trim()
        val sb = StringBuilder(input.length)
        var cursor = 0
        for (span in sortedSpans) {
            if (span.range.first > cursor) {
                sb.append(input, cursor, span.range.first)
            }
            cursor = (span.range.last + 1).coerceAtLeast(cursor)
        }
        if (cursor < input.length) {
            sb.append(input, cursor, input.length)
        }
        return sb.toString()
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .trimEnd(',', '-', '·')
            .trim()
    }

    private data class DestinationCandidate(
        val title: String,
        val areaId: Long?,
        val projectId: Long?
    )

    private fun findAtDestinationMatch(input: String, targetTitle: String, used: BooleanArray): IntRange? {
        val trimmedTarget = targetTitle.trim()
        if (trimmedTarget.isEmpty()) return null
        val escaped = Regex.escape(trimmedTarget)
        val compactEscaped = Regex.escape(trimmedTarget.replace(" ", ""))
        val pattern = if (trimmedTarget.contains(' ')) {
            Regex("""(?i)(?<!\S)@(?:$escaped|$compactEscaped)(?=\s|$|[,.;!?])""")
        } else {
            Regex("""(?i)(?<!\S)@$escaped(?=\s|$|[,.;!?])""")
        }
        return pattern.findAll(input)
            .map { it.range }
            .firstOrNull { range -> range.all { idx -> !used[idx] } }
    }

    private fun findSpokenDestinationMatch(input: String, targetTitle: String, used: BooleanArray): IntRange? {
        val trimmedTarget = targetTitle.trim()
        if (trimmedTarget.isEmpty()) return null
        val escaped = Regex.escape(trimmedTarget)
        val pattern = Regex("""(?i)\b(?:at|in)\s+$escaped(?=\s|$|[,.;!?])""")
        return pattern.findAll(input)
            .map { it.range }
            .firstOrNull { range -> range.all { idx -> !used[idx] } }
    }

    private fun resolveDateExpression(
        expr: String,
        today: LocalDate,
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY
    ): LocalDate? {
        val cleaned = expr.trim().lowercase()
        return when {
            cleaned == "today" -> today
            cleaned == "tomorrow" || cleaned == "tmrw" -> today.plusDays(1)
            cleaned == "next week" -> today.with(TemporalAdjusters.next(weekStartDay))
            else -> {
                IN_RELATIVE_DATE_REGEX.matchEntire(cleaned)?.let { m ->
                    val amount = m.groupValues[1].toLongOrNull() ?: return null
                    return addRelativeDate(today, amount, m.groupValues[2])
                }
                MONTH_DAY_REGEX.matchEntire(cleaned)?.let { m ->
                    return resolveMonthDay(m.groupValues[1], m.groupValues[2].toIntOrNull(), today)
                }
                DAY_MONTH_REGEX.matchEntire(cleaned)?.let { m ->
                    return resolveMonthDay(m.groupValues[2], m.groupValues[1].toIntOrNull(), today)
                }
                WEEKDAY_REGEX.matchEntire(cleaned)?.let { m ->
                    val qualifier = m.groupValues[1].trim().lowercase()
                    val dow = parseDayOfWeek(m.groupValues[2]) ?: return null
                    return resolveWeekday(today, dow, forceNextWeek = qualifier == "next", weekStartDay = weekStartDay)
                }
                null
            }
        }
    }

    private fun addRelativeDate(today: LocalDate, amount: Long, unitRaw: String): LocalDate? {
        val unit = unitRaw.lowercase()
        return when {
            unit.startsWith("day") -> today.plusDays(amount)
            unit.startsWith("week") -> today.plusWeeks(amount)
            unit.startsWith("month") -> today.plusMonths(amount)
            else -> null
        }
    }

    private fun resolveWeekday(
        today: LocalDate,
        target: DayOfWeek,
        forceNextWeek: Boolean,
        weekStartDay: DayOfWeek = DayOfWeek.MONDAY
    ): LocalDate {
        val next = today.with(TemporalAdjusters.next(target))
        if (!forceNextWeek) return next
        val startOfNextWeek = today.with(TemporalAdjusters.next(weekStartDay))
        return startOfNextWeek.with(TemporalAdjusters.nextOrSame(target))
    }

    private fun resolveMonthDay(monthRaw: String, day: Int?, today: LocalDate): LocalDate? {
        if (day == null || day !in 1..31) return null
        val month = parseMonth(monthRaw) ?: return null
        val candidateYear = today.year
        val maxDayThisYear = month.length(LocalDate.of(candidateYear, 1, 1).isLeapYear)
        if (day > maxDayThisYear) return null
        val candidate = LocalDate.of(candidateYear, month, day)
        return if (candidate.isBefore(today)) {
            val nextYear = candidateYear + 1
            val maxDayNextYear = month.length(LocalDate.of(nextYear, 1, 1).isLeapYear)
            if (day <= maxDayNextYear) LocalDate.of(nextYear, month, day) else null
        } else {
            candidate
        }
    }

    private fun toMinutes(amount: Int, unitRaw: String): Int =
        if (unitRaw.lowercase().startsWith("h")) amount * 60 else amount

    private fun parseFrequencyUnit(raw: String): RecurrenceFrequency? = when (raw.lowercase()) {
        "day", "days", "daily" -> RecurrenceFrequency.DAILY
        "week", "weeks", "weekly" -> RecurrenceFrequency.WEEKLY
        "month", "months", "monthly" -> RecurrenceFrequency.MONTHLY
        "year", "years", "yearly" -> RecurrenceFrequency.YEARLY
        else -> null
    }

    private fun parseDayOfWeek(raw: String): DayOfWeek? = when {
        raw.startsWith("mon", ignoreCase = true) -> DayOfWeek.MONDAY
        raw.startsWith("tue", ignoreCase = true) -> DayOfWeek.TUESDAY
        raw.startsWith("wed", ignoreCase = true) -> DayOfWeek.WEDNESDAY
        raw.startsWith("thu", ignoreCase = true) -> DayOfWeek.THURSDAY
        raw.startsWith("fri", ignoreCase = true) -> DayOfWeek.FRIDAY
        raw.startsWith("sat", ignoreCase = true) -> DayOfWeek.SATURDAY
        raw.startsWith("sun", ignoreCase = true) -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseMonth(raw: String): Month? = when {
        raw.startsWith("jan", ignoreCase = true) -> Month.JANUARY
        raw.startsWith("feb", ignoreCase = true) -> Month.FEBRUARY
        raw.startsWith("mar", ignoreCase = true) -> Month.MARCH
        raw.startsWith("apr", ignoreCase = true) -> Month.APRIL
        raw.equals("may", ignoreCase = true) -> Month.MAY
        raw.startsWith("jun", ignoreCase = true) -> Month.JUNE
        raw.startsWith("jul", ignoreCase = true) -> Month.JULY
        raw.startsWith("aug", ignoreCase = true) -> Month.AUGUST
        raw.startsWith("sep", ignoreCase = true) -> Month.SEPTEMBER
        raw.startsWith("oct", ignoreCase = true) -> Month.OCTOBER
        raw.startsWith("nov", ignoreCase = true) -> Month.NOVEMBER
        raw.startsWith("dec", ignoreCase = true) -> Month.DECEMBER
        else -> null
    }
}
