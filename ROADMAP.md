# TaskMaster — Project Handoff & v2 Roadmap

> **Single Source of Truth for New Chats:** Read this file first when starting a fresh conversation. It contains the full architecture baseline, build/emulator environment, every locked UI/UX rule, completed phases, and what's next.

## 1. Current Baseline (Phase 3 Complete — Commit `cf912c6` on `origin/master`)
- **Stack**: Kotlin 2.1, Jetpack Compose + Material 3, Jetpack Glance 1.1.1, Room (schema `v8`, exported `3.json`–`8.json`), Hilt 2.55, `minSdk = 26`, `targetSdk/compileSdk = 35`.
- **Package**: `com.suhaas.taskmaster` (100% offline-first Things 3–inspired Android task manager, daily planner & focus timer).
- **Tests**: **65 / 65** unit tests passing (`./gradlew testDebugUnitTest --no-configuration-cache`).
- **Completed Core & Polish**:
  - **3-stage Composer**: FAB → keyboard-synced Mini Floating Card (with Voice mic + rapid-fire `+ Next`) → Full Task Details (unified for New & Edit).
  - **Offline NLP & Live Autocomplete**: `TaskNaturalLanguageParser` supports dates, times, deadlines, recurrence, reminders, priorities, `@Area/Project`, and `#tags` (both typed and spoken via Voice-to-Task), plus a floating `@` / `#` autocomplete card (`ComposerTokenAutocomplete`) popping above the Mini Card (and inline in Full Details).
  - **Typography & Icons**: Custom soft-rounded `TaskMasterIcons` (no `material-icons-extended`) + offline-bundled **Google Sans** (SIL OFL v1.1): **Bold (700)** screen titles, **SemiBold (600)** section/sheet headers, **Medium (500)** task titles/sidebar/timestamps, **Regular (400)** notes & hints.
  - **Organization**: Start/End date & time, Deadline date & time, two-step Custom Reminder date & time, Recurrence (Fixed & After Completion), Subtasks, Attachments, **Projects** (10-color + emoji picker, Complete/Reopen archiving into Logbook), **Areas** (colorless, emoji-only), and **Tags** (colorless `#tag` pills, dedicated **Manage Tags** screen).
  - **Notifications**: Reminder quick actions (**Complete**, **Snooze 15m**, **Snooze 1h**), `BootReceiver` rescheduling, atomic Room transactions.
  - **Focus Timer**: Foreground service + Daily Focus Stats in Logbook & Timer, ascending `5m · 15m · 25m · Custom (1–180m)` presets (no "Short/Long/Focus" word labels), fixed-height sheet with smooth Watch-Slide switch between **Ring** and theme-adaptive 3D **Split-Flap (Flip Clock)** (`Google Sans` + `tnum`), gentle singing-bowl chime + 1-tap `Start 5m Break` / `Back to Focus`. Tapping the clock icon on a task row opens the timer in **Ready** state (never auto-starts).
  - **Drag & Drop**: Container-level borderless drag-and-drop (`ReorderableDrag.kt`) for tasks, subtasks, Area projects, and cross-Area projects in the sidebar.
  - **Onboarding & Settings**: Clean 4-step interactive tutorial (re-openable anytime from Settings), Settings screen (Theme, Sound & Haptics picker, 12h/24h, Start of Week, Compact Rows, Default Screen, NLP default, Confirm Delete, Pomodoro length, Replay Tutorial), and Local JSON Backup & Restore (including tags).

## 2. Environment & Workflow Rules
- **Machine**: Laptop running **Linux Mint 27** (`sai`), `/dev/kvm` enabled, original debug keystore at `~/.android/debug.keystore` (upgrades phone installs without data loss).
- **Paths & Gradle**:
  - `JAVA_HOME=/home/sai/Apps/android-studio/jbr`
  - `ANDROID_HOME=/home/sai/Android/Sdk`
  - AVD: `Medium_Phone_API_37.0`
  - Always pass `--no-configuration-cache` and `JAVA_OPTS="-Djava.net.preferIPv4Stack=true"` to `./gradlew` (AGP 8.7.3 + Gradle 9.4.1 + IPv6 timeout workaround).
- **Workflow**:
  - Always verify UI/UX changes live on the emulator first (`./gradlew testDebugUnitTest installDebug --no-configuration-cache`).
  - **Never commit, push, or export an APK** until the user explicitly asks.
  - When exporting an APK, always include **date and time** in the filename (e.g. `app/build/outputs/apk/debug/TaskMaster_YYYY-MM-DD_HH-MM.apk`).
  - Be direct and brutally honest during brainstorming; show interactive visual previews before implementing major UI changes when helpful.

## 3. Locked UI / UX Guardrails (Do Not Regress!)
- **Color Hierarchy**:
  - **Projects ONLY** carry accent color (drives Project badge, checkbox ring, and Timeline spine dot).
  - **Areas** are colorless (keep emoji picker, keep color picker hidden).
  - **`#Tags`** are colorless subtle neutral pills.
- **Check-off Behavior**:
  - Checking off a task keeps the check circle in its **own original color** (never forced green), fills with a tick + smooth left-to-right animated strike-through on the title, with zero page blink.
- **Priority**:
  - Shown as a tappable soft-tinted `High / Med / Low` pill on task cards (gray outline flag icon stays removed).
- **Top Bar & Menus**:
  - Minimal top bar: title (+ `List | Timeline` Watch-Slide toggle on Today) + single pure-white (light) / dark `20.dp` rounded `⋯` overflow menu. No task count badge in the top bar.
- **Sidebar Order**:
  - Inbox · Today · Upcoming · *(Phase 4: Calendar)* · Someday · Logbook · Trash · Focus Timer · Areas & Projects · single **`Manage Tags`** row (no expanded Tags list in sidebar) · Settings.
- **Today View**:
  - **List view** sorts strictly chronologically by time (open timed ascending → open untimed → completed at bottom).
  - **Timeline view** (Minimal Pulse Spine) hides the redundant clock icon on the live `Up Now` card (since `Focus Xm` is already shown).
- **Card Density & Hidden Scope**:
  - Tight Floating Cards (`14.dp` corners, `1.5.dp` lift, `6.dp` normal / `4.dp` compact gap), clean borderless feel.
  - **Anytime** bucket stays hidden from UI/NLP; **E-Ink** theme stays hidden; **Search** stays fast standard instant search; **Share-to-TaskMaster** stays deferred unless asked.

## 4. Approved v2 Roadmap

### Phase 1 — Micro-Delights, Bulk Control & Safety Net ✅ (Completed)
1. **Synthesized Sound & Haptic Micro-Delights** (100% pure Kotlin PCM synth — \$0, ~0 KB assets, respects Silent/Vibrate mode):
   - **Locked Default Task Complete Sound**: **Bubble Pop** (`390→740 Hz` + `580→1180 Hz`).
   - Settings sound picker: *Bubble Pop (default) · Warm Pop · Glass Chime · Marimba · Off* + live preview + Haptics toggle.
   - Paired Android `VibrationEffect` haptics + checkbox burst + calm Today-zero celebration.
2. **Bulk Multi-Select**: Entry via top-bar `⋯` menu; batch Move to Today, Assign Area/Project, Set Priority, or Delete (with Undo).
3. **Recently Deleted (Trash)**: 30-day soft-delete recovery (Room `v7`), sidebar entry directly below Logbook, Restore, Delete Forever, Empty Trash.

### Phase 2 — Capture From Anywhere ✅ (Completed)
4. **Home Screen Widgets (Jetpack Glance)** ✅: Interactive **Today Checklist** widget (live checkboxes, Quick `+` deep link to Mini Composer, task tap to details) and compact **Daily Focus & Streak** widget, auto-synced on every task/timer change.
5. **Share-to-TaskMaster** *(Deferred)*: Kept out of system Share sheet for now.
6. **Voice-to-Task** ✅: Mic button in Mini Floating Composer (`RecognizerIntent`, zero extra permissions) feeding straight into `TaskNaturalLanguageParser`.

### Phase 3 — Daily Planner, Organization & Rituals ✅ (Completed)
7. **Phase 3A — Today `List ↔ Timeline` Minimal Pulse Spine & Overdue Review** ✅:
   - One-tap Watch-Slide switch between time-sorted **List** view and **Timeline** view with live `Up Now · Focus Xm` card (pre-loads remaining minutes into Focus Timer), free-time gap `+ Plan` pills, collapsible `Unscheduled` tray with `+ Time`, and `‹ Today ›` day switcher + DatePicker.
   - Quiet Overdue Review banner & triage sheet (*Today · Tomorrow · Someday · Done*).
   - Project-only colors, colorless emoji Areas, tappable `High / Med / Low` priority pills.
8. **Phase 3B — `@BelongsTo`, Colorless `#Tags`, Live Autocomplete & 4-Step Tutorial** ✅:
   - Room `v8` Tags schema + migration (`7 → 8`) + JSON Backup/Restore support.
   - Typed & spoken `@Area/Project` and `#tag` NLP parsing + live floating `@` / `#` autocomplete cards above the Mini Composer.
   - Single **`Manage Tags`** row in the sidebar (create, delete, or tap any tag to view its tasks) + `#tag` search.
   - Clean 4-step interactive tutorial + sharper Google Sans weight hierarchy.

### Phase 4 — Unified Calendar & Time-Blocking View *(Next — after 3-day daily run)*
9. **Calendar View (Month/Week + Hour-by-Hour Day Timeline)**:
   - Sidebar entry under Upcoming.
   - Collapsible Week strip expanding into a full Month grid with task/deadline indicators.
   - Vertical hour-by-hour Day Timeline displaying timed tasks as proportional Start → End blocks + collapsible All-Day/Untimed tray.
   - Tap empty hour slots to create time-blocked tasks; drag blocks to reschedule time and drag bottom edge to resize duration.
