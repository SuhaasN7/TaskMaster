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

## 2. Current Work-in-Progress: UI/UX Overhaul (Do NOT Implement Yet — Needs Final Polish First)

We started redesigning the app's UI/UX, beginning with the **Add New Task (`+` FAB) flow** (replacing the current basic `AlertDialog` in `TaskRowComponents.kt`).

### Agreed Winning Concept: **3-Stage Progressive Container Transform**
Interactive HTML prototype saved at: [`docs/prototypes/add_task_3stage_morph.html`](docs/prototypes/add_task_3stage_morph.html)

1. **Stage 0 — Circular `+` FAB** (bottom-right).
2. **Stage 1 — Compact Mini Floating Window (Quick Capture, Keyboard UP)**:
   - Tapping `+` morphs the circular FAB itself into a small, calm, rounded floating card riding cleanly above the soft keyboard (`imePadding()`), while the task list behind dims/scales back slightly (`~0.96`).
   - Contains **only** what's needed for fast capture:
     - `Title` (auto-focused)
     - `Notes`
     - Quiet 1-line summary (only if details were already added)
     - **2 clear labeled buttons**: **`＋ Add details`** (left) and **`Save`** (right).
3. **Stage 2 — Full-Screen Task Details Composer (Keyboard DOWN)**:
   - Tapping **`＋ Add details`** dismisses the keyboard and smoothly expands that **exact same floating window** into a full-screen composer (`borderRadius` smoothly transitions from `20.dp -> 0.dp`).
   - `Title` and `Notes` stay seamlessly anchored at the top while spacious, clearly labeled detail controls appear below (`When` + time, `Priority`, `Belongs To` Area/Project/Heading, `Subtasks`, `Deadline`, `Repeat`, `Reminder`, `Attachments`).
   - Top bar offers **`‹ Collapse`** (shrinks back to Stage 1 Mini Floating Card) and **`Save`** (saves task and collapses back into the `+` FAB).

### Design Principles Agreed With User
- **Super easy to understand at a glance**: Avoid cryptic bare icons without text labels (e.g., users shouldn't have to guess what bare icons mean). Every option should be clearly labeled in plain English.
- **Keyboard-first ergonomics**: Never cram multi-layer badges, tabs, and popovers into a tiny card while the soft keyboard is taking 35–40% of the screen.
- **No clutter**: Keep Stage 1 whisper-clean for the ~80% of quick tasks; use Stage 2 full-screen for rich multi-field tasks.

### Next Steps When Resuming
1. Finish polishing the **Stage 2 full-screen details layout** (exact grouping, inline pickers vs. rows, micro-interactions, and visual consistency with editing an existing task in `TaskDetailSheet.kt`).
2. Confirm final polish with the user (via quick interactive prototype if helpful).
3. Implement the 3-stage FAB composer in Jetpack Compose (including supporting full initial task fields — subtasks, reminders, attachments, deadline, recurrence, scheduled time — when creating a new task in `TaskRepository` / `TaskViewModel`).
4. Continue tackling broader UI/UX polish across the rest of the app (task rows, navigation drawer, screens, etc.).
