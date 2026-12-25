# TaskMaster — Project Handoff & v2 Roadmap

## 1. Current Baseline (Phase 3 Complete on `origin/master`)
- **Stack**: Kotlin 2.1, Jetpack Compose + Material 3, Jetpack Glance 1.1.1, Room (schema `v8`, exported `3.json`–`8.json`), Hilt 2.55, `minSdk = 26`, `targetSdk/compileSdk = 35`.
- **Package**: `com.suhaas.taskmaster` (100% offline-first Things 3–inspired Android task manager & focus timer).
- **Tests**: 65 / 65 unit tests passing.
- **Completed Core & Polish**:
  - 3-stage FAB → keyboard-synced Mini Floating Card (with rapid-fire `+ Next`) → Full Task Details (unified for New & Edit).
  - Offline pure-Kotlin NLP quick-add parser (`TaskNaturalLanguageParser`) supporting dates, times, priorities, `@Area/Project`, and `#tags` (both typed and spoken via Voice-to-Task), plus live floating `@` / `#` autocomplete cards above the Mini Composer.
  - Custom soft-rounded `TaskMasterIcons` (no `material-icons-extended`) + offline-bundled **Google Sans** (SIL OFL v1.1) tuned with **Bold** screen titles, **Medium** task titles/nav/metadata, and **Regular** notes.
  - Start/End date & time, Deadline date & time, two-step Custom Reminder date & time, Recurrence (Fixed & After Completion), Subtasks, Attachments, **Projects** (10-color + emoji picker, Complete/Reopen archiving into Logbook), **Areas** (colorless, emoji-only), and **Tags** (colorless `#tag` pills, dedicated **Manage Tags** screen).
  - Reminder notification quick actions (**Complete**, **Snooze 15m**, **Snooze 1h**).
  - Focus Timer (Pomodoro + Stopwatch) with foreground service, ascending `5m · 15m · 25m · Custom (1–180m)` presets, theme-adaptive 3D **Split-Flap (Flip Clock)** ↔ **Ring** Watch-Slide toggle, gentle singing-bowl chime + 1-tap break flow, and Daily Focus Stats in Logbook & Timer.
  - Container-level borderless drag-and-drop (`ReorderableDrag.kt`) for tasks across all views, subtasks, Area projects, and cross-Area projects in the sidebar.
  - Minimal top bar (title + `List | Timeline` switch on Today + single pure-white/dark `20dp` rounded `⋯` menu), Borderless Clean Cloud floating search bar + instant Global Search (including `#tag` filtering), Tight Floating Task Cards (`14.dp`, `1.5.dp` lift) with tappable `High / Med / Low` priority pills and check circles preserving their original color.
  - Clean 4-step interactive onboarding tutorial (re-openable anytime from Settings).
  - Settings screen (Theme, Sound & Haptics picker, 12h/24h, Start of Week, Compact Rows, Default Screen, NLP default, Confirm Delete, Pomodoro length, Replay Tutorial) + Local JSON Backup & Restore (including tags).

## 2. Locked Preferences & Workflow Rules
- **Workflow**:
  - Always preview changes live on the emulator first (`./gradlew testDebugUnitTest installDebug --no-configuration-cache`).
  - **Do NOT commit, push, or package/share an APK** until the user explicitly asks.
  - Always pass `--no-configuration-cache` and `JAVA_OPTS="-Djava.net.preferIPv4Stack=true"` to Gradle (AGP 8.7.3 + Gradle 9.4.1).
  - Local environment (Linux Mint 27): `JAVA_HOME=/home/sai/Apps/android-studio/jbr`, `ANDROID_HOME=/home/sai/Android/Sdk`, `compileSdk = 35`, `minSdk = 26`, AVD `Medium_Phone_API_37.0`.
- **Design & Scope Guardrails**:
  - Keep UI clean, borderless, simple, and free of heavy drop shadows or pill outlines.
  - **Projects ONLY** carry accent color (drives Project badge, checkbox ring, and Timeline spine dot); **Areas** (emoji-only) and **`#Tags`** stay colorless.
  - Preserve compact screen density (Tight Floating Cards, `6.dp` normal / `4.dp` compact gap).
  - **Anytime** bucket stays hidden from UI/NLP; **E-Ink** theme stays hidden until revisited; **Search** stays fast standard instant search (no NLP query engine).

## 3. Approved v2 Roadmap

### Phase 1 — Micro-Delights, Bulk Control & Safety Net ✅ (Completed)
1. **Synthesized Sound & Haptic Micro-Delights** (100% pure Kotlin PCM synth — \$0, ~0 KB assets, respects Silent/Vibrate mode):
   - **Locked Default Task Complete Sound**: **Bubble Pop** (rapid double upward pitch-glide `pop-pip!`).
   - Settings sound picker: *Bubble Pop (default) · Warm Pop · Glass Chime · Marimba · Off* + live preview + Haptics toggle.
   - Paired Android `VibrationEffect` haptics + checkbox expanding ring/particle burst + calm Today-zero celebration.
2. **Bulk Multi-Select**: Entry via top-bar `⋯` menu; batch Move to Today, Assign Area/Project, Set Priority, or Delete (with Undo).
3. **Recently Deleted (Trash)**: 30-day soft-delete recovery (Room `v7`), sidebar entry right below Logbook, one-tap Restore, Delete Forever, and Empty Trash.

### Phase 2 — Capture From Anywhere ✅ (Completed)
4. **Home Screen Widgets (Jetpack Glance)** ✅: Interactive **Today Checklist** widget (live checkboxes, Quick `+` deep link to Mini Composer, task tap to details) and compact **Daily Focus & Streak** widget, auto-synced on every task/timer change.
5. **Share-to-TaskMaster** *(Deferred / Optional)*: Intentionally kept out of system Share sheet for now; can be added anytime if needed.
6. **Voice-to-Task** ✅: Crisp Mic button in Mini Floating Composer launching Android's built-in speech recognizer (`RecognizerIntent`, zero extra permissions) straight into `TaskNaturalLanguageParser`.

### Phase 3 — Daily Planner, Organization & Rituals ✅ (Completed)
7. **Phase 3A — Today `List ↔ Timeline` Minimal Pulse Spine & Overdue Review** ✅:
   - One-tap Watch-Slide switch between chronological **List** view (ordered strictly by time) and **Timeline** view with live `Up Now · Focus Xm` card (pre-loads remaining minutes into Focus Timer), free-time gap `+ Plan` pills, collapsible `Unscheduled` tray with `+ Time`, and `‹ Today ›` day switcher + DatePicker.
   - Quiet Overdue Review banner & triage sheet (*Today · Tomorrow · Someday · Done*).
   - Project-only colors, colorless emoji Areas, and tappable `High / Med / Low` priority pills.
8. **Phase 3B — `@BelongsTo`, Colorless `#Tags`, Live Autocomplete & 4-Step Tutorial** ✅:
   - Room `v8` Tags schema + migration (`7 → 8`) + JSON Backup/Restore support.
   - Typed & spoken `@Area/Project` and `#tag` NLP parsing + live floating `@` / `#` autocomplete cards above the Mini Composer.
   - Single **`Manage Tags`** row in the sidebar (create, delete, or tap any tag to view its tasks) + `#tag` search.
   - Concise 4-step interactive onboarding tutorial.

### Phase 4 — Unified Calendar & Time-Blocking View *(Next — after 3-day daily run)*
9. **Calendar View (Month/Week + Hour-by-Hour Day Timeline)**:
   - Collapsible Week strip expanding into a full Month grid with task/deadline indicators.
   - Vertical hour-by-hour Day Timeline displaying timed tasks as proportional Start → End blocks + collapsible All-Day/Untimed tray.
   - Tap empty hour slots to create time-blocked tasks; drag blocks to reschedule time and drag bottom edge to resize duration.

## 4. Confirmed Decisions
- **Sidebar placement**: Trash directly below Logbook; Calendar under Upcoming (Phase 4); single **Manage Tags** row directly above Settings (no expanded Tags list in sidebar).
- **Top bar & Bulk Multi-Select**: Clean minimal top bar (title + `List | Timeline` pill on Today + single pure-white/dark `20dp` rounded `⋯` menu).
- **Typography**: Bundled Google Sans (SIL OFL v1.1) — Bold headers, Medium primary titles/nav/metadata, Regular notes.
