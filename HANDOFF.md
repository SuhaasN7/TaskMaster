# TaskMaster — Session Handoff & UI/UX Redesign Notes

> **How to resume on Linux Mint:** Open this repo in Antigravity and say:
> *"Read `HANDOFF.md` and let's continue polishing the Add Task 3-stage composer before implementing it."*

---

## 1. Completed & Verified Work (Committed in This Repo)

All core reliability, data-safety, reminder, timer, dark-mode, and build issues identified during the full app audit have been fixed and verified:

- **Database safety & transactions**:
  - Exported Room v3 schema to `app/schemas/com.suhaas.taskmaster.data.local.TaskMasterDatabase/3.json` (`exportSchema = true`).
  - Replaced blanket `.fallbackToDestructiveMigration()` with `.fallbackToDestructiveMigrationFrom(1, 2)` in `DatabaseModule.kt`.
  - Added `DatabaseTransactionRunner` (`RoomDatabase.withTransaction`) for atomic recurring task completion and full task restoration.
  - Guarded recurring task completion with `TaskDao.hasExistingRecurrenceSuccessor(...)` so unchecking and re-checking never creates duplicates.
- **Destructive action safeguards**:
  - Confirmation dialogs before deleting Areas and Projects (`ThingsGroupScreens.kt`).
  - Full-graph Undo Snackbar on task deletion (restores task + subtasks + reminders + attachments + time sessions and reschedules future alarms).
- **Reminders lifecycle**:
  - `ReminderReceiver` (`@AndroidEntryPoint`) uses `goAsync()`, marks reminders `isTriggered = true`, skips notifications for completed/canceled/deleted tasks, and uses the latest task title/notes + monochrome vector icon (`res/drawable/ic_notification.xml`).
  - `BootReceiver` reschedules active future reminders for open tasks on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, and `TIMEZONE_CHANGED`.
  - `TaskViewModel` cancels/reschedules reminders on complete, reopen, cancel, edit, delete, and restore.
  - `AlarmReminderScheduler` uses `setExactAndAllowWhileIdle` when permitted with safe fallback to `setAndAllowWhileIdle`.
- **Focus Timer reliability**:
  - Wall-clock elapsed computation on `TimeSession` (`computeElapsedSeconds`, `isPomodoroExpired`, `remainingMillis`) backed by injectable `ClockProvider` — survives backgrounding and process death.
  - `FocusTimerService` (`specialUse` foreground service) displays an ongoing native chronometer notification with Pause/Finish actions and fires a high-priority alert when a Pomodoro finishes in the background.
- **UI/UX & Build fixes**:
  - Automatic midnight rollover in `TaskViewModel` (`currentEpochDay` + `Lifecycle.Event.ON_RESUME` refresh).
  - Fixed `TaskListScreen` empty-state animation & `ProjectScreen` hiding headings when task count is 0.
  - Normalized link attachment URLs (`https://`) and added failure Toast in `TaskDetailSheet.kt`.
  - Complete neutral slate Things 3 Dark Mode (`Color.kt`, `Theme.kt`), `enableEdgeToEdge()`, `FocusTimerSheet` full expansion (`skipPartiallyExpanded = true`), and `MiniTimerBar` navigation-bar inset handling.
  - Upgraded Hilt `2.52 -> 2.55` for Kotlin 2.1 metadata compatibility, removed unused dependencies (`datastore`, `splashscreen`), enabled R8 + resource shrinking with enum keep rules (`keepRules/rules.keep`), and verified **19/19 unit tests**, `assembleDebug`, `lintVitalRelease`, `assembleRelease`, and live emulator smoke tests.

---

## 2. UI/UX Overhaul Progress

- **App Icon (Concept D — Task Bars + Focus Crest)**: Completed and wired into `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` (Android 13+ Material You themed icon), `mipmap-anydpi/`, and all 5 legacy WebP mipmap densities (`mdpi`–`xxxhdpi`).
- **Custom Rounded UI Icons (`TaskMasterIcons.kt`)**: Replaced all 35 legacy Material 2 `Icons.Rounded.*` / `Icons.Outlined.*` glyphs across all 10 UI files (and `ic_notification.xml`) with custom crisp 24dp rounded-stroke / soft-corner Compose `ImageVector` icons (`StrokeCap.Round`, `StrokeJoin.Round`, `4dp` rounded corners) matching the design previews, and removed the heavy `material-icons-extended` dependency.
- **3-Stage Progressive FAB Composer (`AddTaskComposerOverlay.kt`)**: Implemented and wired into `TaskListScreen` and all task screens:
  - **Stage 0 (`+` FAB)** → morphs smoothly into **Stage 1 (Mini Floating Card)** riding above the keyboard (`imePadding()`) with `Title`, tiny current-bucket pill (`Inbox` / `★ Today`), `Notes`, `＋ Add details`, and `Save`.
  - **Stage 1 → Stage 2 (Full-Screen Composer)** → dismisses keyboard and expands into heading-free Style A grouped cards (`When`, `Deadline`, `Repeat` · `Priority`, `Belongs To` · `Reminder`, `Subtasks`, `Attachments`) with smooth inline accordion expand and `‹ Mini` / `Save` top bar.
  - Native Android **Back gesture (`BackHandler`)** steps smoothly `Full → Mini → FAB`.
  - Saving atomically creates the task + subtasks + reminders + attachments via `TaskRepository.createTaskWithExtras` and schedules future reminders in `TaskViewModel.addTaskDraft`.
- **Offline Natural Language Task Parser (`TaskNaturalLanguageParser.kt`)**:
  - 100% offline, zero-dependency pure-Kotlin parser wired into `AddTaskComposerOverlay.kt` with live color-coded token highlighting (`VisualTransformation`), live bucket/priority preview, quiet summary strip with a `"Keep text"` literal escape hatch, seamless handoff to Stage 2 on `＋ Add details`, and 10 unit tests (`TaskNaturalLanguageParserTest.kt`, **30/30** total unit tests passing).
  - Supports dates/buckets (`today`, `tonight`, `this evening`, `tomorrow`/`tmrw`, `in N days/weeks/months`, `next week`, weekdays, `dec 25` / `25 dec`, `someday`, `anytime`, `inbox`), times (`5pm`, `9:30 am`, `at 18:30`, `morning`, `afternoon`), recurrence (`daily`, `every 2 weeks`, `every other day`, `every mon and wed`, `every weekday`/`weekend`, `monthly`, `yearly`), deadlines (`due`/`by`/`deadline <date>`), reminders (`remind 15m before`, `remind in 30m`), priorities (`!high`/`p1`/`!!!`, `!med`/`p2`/`!!`, `!low`/`p3`), and `#Project` / `#Area` matching.
- **Next UI/UX areas to polish**: Unifying `TaskDetailSheet` (editing existing tasks) with the clean Style A grouped design, task row polish, and Area/Project emoji picker.
