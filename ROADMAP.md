# TaskMaster — Project Handoff & v2 Roadmap

## 1. Current Baseline (Commit `6ce6302` — Phase 2 Complete on `origin/master`)
- **Stack**: Kotlin 2.1, Jetpack Compose + Material 3, Jetpack Glance 1.1.1, Room (schema `v7`, exported `3.json`–`7.json`), Hilt 2.55, `minSdk = 26`, `targetSdk/compileSdk = 35`.
- **Package**: `com.suhaas.taskmaster` (100% offline-first Things 3–inspired Android task manager & focus timer).
- **Tests**: 46 / 46 unit tests passing.
- **Completed Core & Polish**:
  - 3-stage FAB → keyboard-synced Mini Floating Card → Full Task Details (unified for New & Edit).
  - Offline pure-Kotlin NLP quick-add parser (`TaskNaturalLanguageParser`).
  - Custom 43-icon soft-rounded `TaskMasterIcons` (no `material-icons-extended`) + offline-bundled **Google Sans** (SIL OFL v1.1).
  - Start/End date & time, Deadline date & time, two-step Custom Reminder date & time, Recurrence (Fixed & After Completion), Subtasks, Attachments, Areas & Projects (with 10-color + 22-emoji picker + Complete/Reopen Project archiving into Logbook).
  - Reminder notification quick actions (**Complete**, **Snooze 15m**, **Snooze 1h**).
  - Focus Timer (Pomodoro + Stopwatch) with foreground service + Daily Focus Stats in Logbook & Timer.
  - Container-level borderless drag-and-drop (`ReorderableDrag.kt`) for tasks across all views, subtasks, Area projects, and cross-Area projects in the sidebar.
  - Minimal top bar (title + single pure-white/dark `20dp` rounded `⋯` menu), Borderless Clean Cloud floating search bar + instant Global Search, Tight Floating Task Cards (`14.dp`, `1.5.dp` lift) with tactile push-in + smooth Task Details transition.
  - Settings screen (Theme, Sound & Haptics picker, 12h/24h, Start of Week, Compact Rows, Default Screen, NLP default, Confirm Delete, Pomodoro length) + Local JSON Backup & Restore.

## 2. Locked Preferences & Workflow Rules
- **Workflow**:
  - Always preview changes live on the emulator first (`./gradlew testDebugUnitTest installDebug --no-configuration-cache`).
  - **Do NOT commit, push, or package/share an APK** until the user explicitly asks.
  - Always pass `--no-configuration-cache` to Gradle (AGP 8.7.3 + Gradle 9.4.1).
  - Local environment (check paths after OS switch to Linux Mint): JDK 17+ (`JAVA_HOME`, e.g. Android Studio's `jbr`), Android SDK (`ANDROID_HOME`, `compileSdk = 35`, `minSdk = 26`), and an AVD (previously `Medium_Phone_API_37.0`).
- **Design & Scope Guardrails**:
  - Keep UI clean, borderless, simple, and free of heavy drop shadows or pill outlines.
  - Preserve compact screen density (Tight Floating Cards, `6.dp` normal / `4.dp` compact gap).
  - **Anytime** bucket stays hidden from UI/NLP; **E-Ink** theme stays hidden until revisited; **Search** stays fast standard instant search (no NLP query engine).

## 3. Approved v2 Roadmap

### Phase 1 — Micro-Delights, Bulk Control & Safety Net ✅ (Completed)
1. **Synthesized Sound & Haptic Micro-Delights** (100% pure Kotlin PCM synth — \$0, ~0 KB assets, respects Silent/Vibrate mode):
   - **Locked Default Task Complete Sound**: **Bubble Pop** (rapid double upward pitch-glide `pop-pip!`: `390→740 Hz` 60ms + `580→1180 Hz` 85ms at +52ms).
   - Settings sound picker: *Bubble Pop (default) · Warm Pop · Glass Chime · Marimba · Off* + live preview + Haptics toggle.
   - Supporting subtle cues: Subtask Tick, All Today Done rising chord, Pomodoro Singing Bowl, Task Saved, Swipe Delete, Drag Pickup.
   - Paired Android `VibrationEffect` haptics + checkbox expanding ring/particle burst + calm Today-zero celebration.
2. **Bulk Multi-Select**: Entry via top-bar `⋯` menu; batch Move to Today, Assign Area/Project, Set Priority, or Delete (with Undo).
3. **Recently Deleted (Trash)**: 30-day soft-delete recovery (Room `v7`), sidebar entry right below Logbook, one-tap Restore, Delete Forever, and Empty Trash.

### Phase 2 — Capture From Anywhere ✅ (Completed)
4. **Home Screen Widgets (Jetpack Glance)** ✅: Interactive **Today Checklist** widget (live checkboxes, Quick `+` deep link to Mini Composer, task tap to details) and compact **Daily Focus & Streak** widget, auto-synced on every task/timer change.
5. **Share-to-TaskMaster** *(Deferred / Optional)*: Intentionally kept out of system Share sheet for now; can be added anytime if needed.
6. **Voice-to-Task** ✅: Crisp Mic button in Mini Floating Composer launching Android's built-in speech recognizer (`RecognizerIntent`, zero extra permissions) straight into `TaskNaturalLanguageParser` (with spoken priority support like `"high priority"`).

### Phase 3 — Organization & Daily Ritual
7. **Tags (`@5min`, `@errands`, `@waiting`)**: Multi-tag support per task, `@tag` NLP parsing, tag filtering in lists & Search.
8. **Morning / Overdue Review Ritual**: Calm swipe/card triage for unfinished tasks from prior days (*Move to Today · Tomorrow · Someday · Done*).

### Phase 4 — Unified Calendar & Time-Blocking View
9. **Calendar View (Month/Week + Hour-by-Hour Day Timeline)**:
   - Collapsible Week strip expanding into a full Month grid with task/deadline indicators.
   - Vertical hour-by-hour Day Timeline displaying timed tasks as proportional Start → End blocks + collapsible All-Day/Untimed tray.
   - Tap empty hour slots to create time-blocked tasks; drag blocks to reschedule time and drag bottom edge to resize duration.

## 4. Confirmed Decisions
- **Sidebar placement**: Trash directly below Logbook; Calendar under Upcoming (Phase 4); Tags section below Areas & Projects (Phase 3, hidden when empty).
- **Top bar & Bulk Multi-Select**: Clean minimal top bar (title + single pure-white/dark `20dp` rounded `⋯` menu containing Select Tasks, Focus Timer, Filter by Priority, and Area/Project actions; keeps long-press dedicated to drag-and-drop).
- **Typography**: Bundled Google Sans (SIL OFL v1.1).
