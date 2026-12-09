# Lift Log — Product, Design & Build Plan

Status: **v1 BUILT (2026-11-28).** Decisions in §8, build notes in §9.
Date: 2026-11-28 · Owner: you (single user) · Platform: Android (Kotlin, Jetpack Compose)

---

## 1. Product summary

A personal, offline, dark-themed strength training log. You log each set as you do it
(reps @ weight). The app shows that as a compact summary (`3×10 @ 135 lb`), keeps history
by date and by exercise, charts progress per exercise, and can export and import all data
as JSON (to Google Drive or any other location through the system file picker).

**Guiding rule:** if a feature isn't in §2, it isn't in the app. When unsure, leave it out.

### Non-goals (explicitly out)
Accounts and login · cloud sync or a backend · ads · social or sharing · routines and programs ·
workout plans or AI suggestions · body-weight tracking · cardio tracking (unless §7 says otherwise) ·
plate calculator · wearables · tablet layouts · localization.

---

## 2. Features (v1 scope)

| # | Feature | Notes |
|---|---------|-------|
| F1 | **Log sets** for an exercise on a date | reps + weight per set, added one at a time, saved immediately |
| F2 | **Set summary** | one row per weight with each set's reps: `115 lb 8 8 8`; see §4.3 |
| F3 | **Exercise library** | add, rename, recolor/category, archive. Seeded with a starter list |
| F4 | **History by date** | calendar month view + day list; tap a day to see every exercise done |
| F5 | **History per exercise** | sessions newest first, each with its summary and sets |
| F6 | **Progress chart per exercise** | metric: Max weight / Volume / Est. 1RM; range: 1M · 3M · 6M · 1Y · All |
| F7 | **Edit / delete** | any set, any day; also backfill a past date |
| F8 | **Export / import JSON** | system file picker (Drive, Downloads, etc.); versioned schema |
| F9 | **Home dashboard** | "last workout N days ago", this week's stats, quick access to recent exercises |

---

## 3. Information architecture & screens

Bottom navigation, 3 tabs plus a settings gear. No hamburger drawer, no nested tab bars.

```
┌───────────────┬───────────────┬───────────────┐
│   Home        │   History     │   Exercises   │      (gear in top bar → Settings)
└───────────────┴───────────────┴───────────────┘
```

### 3.1 Home
- Hero card: **"2 days ago · Thu, Nov 26"**, plus a compact "this week" day strip (M T W T F S S, lit on days you trained).
- Stat tiles for this week: workouts · sets · reps · volume (lb). Large condensed numerals.
- "Last workout" card: each exercise as one row with its color chip and summary (`Bench Press  7,7,6,6,6 @ 135`).
- "Recent exercises" chips: one tap opens the Log screen for that exercise.
- FAB **"+ Log"** opens the exercise picker (searchable, recent first).

### 3.2 Log exercise screen (the core screen, the one that must be excellent)
Opened from the FAB, a recent chip, or an exercise detail. Top: exercise name, category color, date chip (defaults to today; tap to backfill).

```
┌─────────────────────────────────────┐
│ ← Barbell Row            ● Back     │
│ Today, Sat Nov 28            [date] │
│                                     │
│ LAST TIME · Sun Nov 22              │
│ 5×8 @ 115 lb                        │   ← ghost reference, tap to copy
│                                     │
│    REPS              WEIGHT (lb)    │
│  [–]   8   [+]     [–]  115  [+]    │   ← big steppers, number tappable to type
│                                     │
│  ┌───────────────────────────────┐  │
│  │          ADD SET  ✓           │  │   ← full-width primary button
│  └───────────────────────────────┘  │
│                                     │
│ TODAY · 3×8 @ 115 lb                │   ← live summary
│  1   8 × 115                    ⋮   │
│  2   8 × 115                    ⋮   │   ← swipe or ⋮ to edit or delete
│  3   8 × 115                    ⋮   │
└─────────────────────────────────────┘
```
- Steppers are pre-filled from the **last set entered** (or the first set of last session when starting).
- Reps step: 1. Weight step: 5 lb (long-press steps 2.5). Tap the number to type exactly.
- Every "Add set" writes to the DB immediately. There is no "finish workout" step, so nothing is lost if the app is killed.
- Haptic tick on add; the new row animates in.

### 3.3 History
- Top: month calendar. Days with a workout get a filled dot, colored by the dominant category that day. Swipe between months.
- Below: list of workout days (newest first) as cards: date, exercise rows with summaries, and a day total (sets, volume).
- Tap a day card to open Day detail (all sets, edit or delete, "add exercise to this day").

### 3.4 Exercises
- Search field + list grouped by category (Chest, Back, Legs, Shoulders, Arms, Core, Other).
- Each row: color chip + icon, name, "last: 2d ago · 3×10 @ 135", and a tiny sparkline of the last ~8 sessions.
- FAB "+" opens the New exercise sheet: name (required, unique, case-insensitive), category (sets the color).
- Tap a row to open Exercise detail.

### 3.5 Exercise detail
- Header: name, category color, PR stats tiles: **Best weight**, **Best est. 1RM**, **Best volume session**, **Sessions**.
- Chart card: segmented metric control (Max weight · Volume · Est. 1RM) and range chips (1M · 3M · 6M · 1Y · All). Smooth line plus points with a gradient fill; tap a point for a tooltip (date, value, summary).
- History list: sessions newest first (date, summary, expandable sets).
- Primary button: "Log this exercise".
- Overflow: rename, change category, archive.

### 3.6 Settings
- Units: lb / kg.
- **Export data** → `ACTION_CREATE_DOCUMENT` → `liftlog-2026-11-28.json`.
- **Import data** → `ACTION_OPEN_DOCUMENT` → preview ("312 sets, 24 exercises, Jan 3 2025 to Nov 28 2026") → confirm.
- Import from Simple Workout Log.
- About / version.

---

## 4. Domain & data

### 4.1 Model
"Workout" is **not** a stored entity. A workout is the set of entries on a calendar day.
This removes start and finish state, which matches how you use the current app.

```kotlin
Exercise(
  id: String (UUID),
  name: String,              // unique, case-insensitive
  category: Category,        // enum → color + icon
  archived: Boolean,
  createdAt: Instant,
)

SetEntry(
  id: String (UUID),
  exerciseId: String,
  date: LocalDate,           // the "workout day" (what grouping uses)
  loggedAt: Instant,         // ordering inside a day + time display
  reps: Int,                 // ≥ 1
  weight: Double,            // in lb (or the unit stored on export); 0 = bodyweight
)
```
- UUIDs (not autoincrement) so import and merge are idempotent and IDs survive round trips.
- `date` is stored separately from `loggedAt`. That way an 11:58 PM to 12:10 AM session can be kept on one day, and backfilling is trivial.
- Weight is a `Double` because 17.5 and 2.5 lb dumbbells exist. Display drops a trailing `.0`.

### 4.2 Derived metrics (per exercise per day = a "session")
- **Max weight** = max(weight)
- **Volume** = Σ reps × weight (bodyweight sets contribute 0 unless §7 says otherwise)
- **Est. 1RM** = max over sets of Epley `w × (1 + reps/30)`; only sets with reps ≤ 12 count (above that the estimate is meaningless)
- **PR** = a session whose metric exceeds every earlier session

### 4.3 Summary formatting (F2)
One row per weight (in the order first used), followed by each set's reps in order:
- `115 lb  8 8 8 8 8`
- weights vary → a new row per weight: `135 lb  8 7 6` / `105 lb  11 10`
- weight 0 (e.g. pull-ups) → `BW  10 10 10` (display only; it's still a normal weighted set with weight 0)
- one-line form (tight spots) joins rows with ` · `: `135 lb 8 7 6 · 105 lb 11 10`

Decided (D5, revised 2026-12-08): list each set's reps; replaced the earlier `N×R @ W` groups.

### 4.4 Storage
**Room (SQLite)** with KSP: two tables, an index on `(exerciseId, date)` and on `date`.
Reactive `Flow` queries feed ViewModels. Data volume is tiny (5 years ≈ 20k rows), so all
chart math runs in Kotlin in memory. No pre-aggregation.

### 4.5 Export format (v1)
```json
{
  "app": "liftlog",
  "schemaVersion": 1,
  "exportedAt": "2026-11-28T21:30:00Z",
  "unit": "lb",
  "exercises": [{ "id": "…", "name": "Bench Press", "category": "CHEST", "archived": false, "createdAt": "…" }],
  "sets": [{ "id": "…", "exerciseId": "…", "date": "2026-11-26", "loggedAt": "…", "reps": 7, "weight": 135.0 }]
}
```
- `schemaVersion` lets future versions migrate old files.
- Import validates everything first (unknown exerciseId, reps ≤ 0, and so on) and applies in **one transaction**: all or nothing.
- Merge strategy: see Q6.

---

## 5. Visual design

**Mood:** dark, calm, "instrument panel": big confident numbers, color used for meaning and not decoration.

### 5.1 Color
| Token | Value | Use |
|-------|-------|-----|
| background | `#0D0F14` | app background (near black, slightly blue) |
| surface | `#161A22` | cards |
| surfaceHigh | `#1E2330` | sheets, pressed states |
| outline | `#2A3040` | dividers |
| textPrimary | `#F2F4F8` | |
| textSecondary | `#8A93A6` | labels, metadata |
| accent | `#FF8A3D` (warm orange) | primary actions, FAB, PR highlights, a nod to the old app's amber but more vivid |

**Category colors** (color-coding across chips, calendar dots, chart lines):
Chest `#FF6B6B` · Back `#4DABF7` · Legs `#69DB7C` · Shoulders `#FFD43B` · Arms `#B197FC` · Core `#38D9A9` · Other `#ADB5BD`.
All checked for contrast against `surface`.

### 5.2 Typography (bundled font files, so no internet needed)
- **Barlow Condensed** (SemiBold/Bold) for numbers, stat tiles and headings: athletic, compact, great for `3×10 @ 135`.
- **Inter** for body and labels, using tabular figures for set lists so columns align.

### 5.3 Shape, icons, motion
- 20 dp corner cards, 28 dp sheets, pill chips. No elevation shadows (they don't read on dark); use surface tones instead.
- Material Symbols Rounded (bundled vector icons) for UI. A small custom icon per category (dumbbell, barbell, leg, etc.).
- Motion: rows animate in on add, numbers roll on stepper change, chart draws in on first show. Keep everything under 300 ms.

### 5.4 Charts & gauges
Custom Compose `Canvas` (no chart library): full control of the look, no dependency weight.
Line plus gradient area, rounded joins, highlighted PR dots, tap tooltip, axis labels in textSecondary.
Week strip on Home. Sparklines in the exercise list. That's it.

---

## 6. Technical plan

- **Stack:** Kotlin 2.3, Compose + Material 3 (heavily themed), Navigation 3 (already in the scaffold),
  Room + KSP, kotlinx.serialization (already in the scaffold) for JSON, kotlinx-datetime or java.time
  (minSdk 24 needs core-library desugaring for java.time, so add desugaring).
- **Architecture:** single module. `data/` (Room entities, DAO, repository, JSON import/export),
  `domain/` (summary formatter, metrics, PR logic as pure functions), `ui/<screen>/` (Screen +
  ViewModel), `ui/theme/`. Manual DI (one `AppContainer`); no Hilt for an app this size.
- **Unit tests** (JVM): summary formatter, metrics/1RM/PR, JSON round trip, import validation, merge.
- **Visual verification:** `android preview render` for every screen with fake data (dense,
  empty, long names); then emulator screenshots for flows (log sets → history → chart → export).
- **Milestones**
  1. Theme, fonts, colors, nav shell, previews rendering
  2. Data layer + seed + domain logic + tests
  3. Log screen (core loop) and exercise picker
  4. Exercises list + New exercise + Exercise detail with chart
  5. History calendar + day detail + edit/delete
  6. Home dashboard
  7. Export/import (+ legacy import if wanted)
  8. Polish pass: motion, empty states, haptics, app icon

---

## 7. Adversarial review

I argued against my own plan. Each item lists the challenge, my verdict, and any question it raises.

1. **"A workout = a day" loses information.** *Challenge:* two sessions in one day merge.
   *Verdict:* acceptable. You don't do doubles, and the old app behaves the same way. Keeping `loggedAt` preserves order and time.
2. **"Google Drive" is a trap.** *Challenge:* real Drive integration needs Google sign-in, a Cloud
   project, OAuth and internet, which contradicts "no login, no internet". *Verdict:* use the system
   file picker. Drive appears there as a location if the Drive app is installed, with zero Drive code
   and no permissions. Also enable **Android Auto Backup** (`allowBackup`): the OS quietly backs up the DB
   to your Google account for free, which covers "lost phone" without any export discipline.
3. **Local-only means one lost phone wipes years of data.** *Challenge:* export only helps if you remember to run it.
   *Verdict:* Auto Backup (above). Optionally add a "last exported N days ago" hint in Settings. → Q-extras.
4. **Import can create duplicates or destroy data.** *Challenge:* merge vs replace is a real
   decision. *Verdict:* UUIDs make merge safe (same id = skip). Replace needs a confirmation. → **Q6**.
5. **You have years of history in Simple Workout Log.** *Challenge:* a new app with an empty history
   would make the graphs useless for months, which is the single biggest risk to adoption.
   *Verdict:* if you want it, I need a sample of its export file. → **Q1**.
6. **"Max weight" graphs lie.** Your screenshot shows Barbell Row "declining" because of a lighter
   high-rep day, and the regression line exaggerates it. *Verdict:* default to **Est. 1RM**, which accounts for
   reps; offer Max weight and Volume; drop the regression line. Replace date pickers with range chips.
7. **Bodyweight and cardio don't fit reps × weight.** Pull-ups and Row Machine are in your current list.
   *Verdict:* support bodyweight (weight 0 = BW, optional added weight); leave cardio out. → **Q4**.
8. **Units.** Supporting kg doubles test surface for little benefit if you only use lb. → **Q2**.
9. **Rest timer.** The old app has one. You didn't ask for it. It conflicts with "only what we need",
   but it's useful mid-set. → **Q3**.
10. **Is the Home screen bloat?** *Challenge:* History could be home. *Verdict:* keep a light Home.
    "Days since last workout" plus one-tap re-log of recent exercises is the fastest path into the core loop.
11. **Deleting an exercise with history.** Hard delete would orphan or destroy sets. *Verdict:* archive
    (hidden from picker, history and charts kept); hard delete only when it has no sets.
12. **Renaming an exercise.** IDs keep history attached. Merging two exercises (e.g. "RDL" vs "Romanian
    Deadlift") is out of scope for v1.
13. **Categories.** You didn't ask for them, but they drive color coding, which you did ask for. *Verdict:*
    a fixed category list (no custom categories) gives color without management UI.
14. **Notes per session.** The old app has them. Not requested. → Q-extras.
15. **Warm-up sets** inflate volume. *Verdict:* no warm-up flag in v1 (simplicity); log them or don't.
16. **Typing vs steppers.** Steppers are slow for big jumps (95 → 225). *Verdict:* both. The number is tappable to type.
17. **Custom Canvas charts vs a library.** More code, but the look is the product here. Libraries (Vico)
    fight custom styling. Keep custom; the math is trivial.
18. **Testing without a phone.** Previews can't test Room or file pickers. *Verdict:* emulator for those
    flows; the SAF picker on the emulator saves to local Downloads (Drive is not testable there, but same API).

---

## 8. Decisions (2026-11-28)

| # | Question | Decision | Consequence |
|---|----------|----------|-------------|
| D1 | Migrate Simple Workout Log history? | **Yes** | Build a one-off importer for its export format. **Needs a sample export file.** |
| D2 | Units | **lb + kg toggle** | Store canonically in **lb** (Double); convert on display/input; round display to 0.1. Weight step 5 lb / 2.5 kg. Export carries `unit: "lb"`. |
| D3 | Rest timer | **No** | Not built. |
| D4 | Exercise types | **Weighted only** | Single type: reps × weight. 0 weight is shown as `BW`; it contributes 0 volume and is excluded from Est. 1RM. No cardio. |
| D5 | Summary format | **Always sets×reps groups** | `2×7 @ 135, 3×6 @ 135` (consecutive identical sets grouped). |
| D6 | Import behavior | **Merge** by UUID | Existing IDs skipped, nothing deleted. A legacy import gets fresh UUIDs; re-importing the same legacy file is deduped on (exercise name, date, set order, reps, weight). |
| D7 | Starter library | **Seed ~25 common lifts** | Seeded only on first launch; name-matched with legacy import so there are no duplicate "Bench Press" entries. |
| D8 | Extras (PR badges, notes, goal ring, export reminder) | **None** (strict minimal) | Home ring shows the plain count of workouts this week (no goal). PR *stat tiles* on Exercise detail stay, since they're just the chart's maxima; no PR badges anywhere else. |


## 9. Build notes: where v1 differs from the plan above

- **Storage:** plain `SQLiteOpenHelper` (two tables), not Room. The whole dataset is held in memory as an immutable `AppData` snapshot and every write goes to SQLite on a serial IO dispatcher. This avoids KSP/annotation processing on AGP 9 and is plenty for ~10k sets.
- **minSdk 26** (was 24), so `java.time` works without desugaring.
- **One Import button** detects the file type: SQLite header → Simple Workout Log `.bak`, otherwise Lift Log JSON.
- **Legacy format** (Simple Workout Log `.bak` = SQLite): `workouts(id, date, time, exercise, type)` + `reps(date_id → workouts.id, weight, rep)`, set order = `reps.id`. Cardio rows are skipped. IDs are deterministic (UUIDv3 of the legacy row id), so re-importing the same file is a no-op. Exercise names are matched case-insensitively to existing ones (seed or user created).
- **Starter library:** seed names match the user's existing Simple Workout Log names where possible, so importing merged 19 of 25 exercises onto seeds.
- **PR dots** on the chart mark sessions that beat every earlier session (all time), not just the visible range.
- **Verified on emulator:** import of the real backup (2,093 sets / 164 workouts), logging, chart, history, kg toggle, JSON export, and re-import dedupe of both file types.

### Releases
- Public GitHub repo (made public 2026-11-29 so the app can read Releases without a token); pushing a tag `vX.Y` runs `.github/workflows/release.yml` (unit tests → signed `assembleRelease` → APK attached to a GitHub Release).
- `versionName` comes from the tag, `versionCode` from the commit count. Local builds report `dev`.
- Signing: a release keystore kept outside the repo, referenced locally by the gitignored `keystore.properties` and in CI by repo secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`. Every release must use this key or the phone refuses the update.
- Debug builds use the application ID suffix `.debug`, so they install alongside the release app.
- On the phone: the app updates itself (see §11). Obtainium is no longer needed.

## 10. v1.1 changes (2026-11-29, from first use on the phone)
- **Set summaries** are now one row per weight, with the weight in a bold accent column: `125 lb  3×8 · 2×7` / `130 lb  1×7` (replaces D5's single line, where two weights blurred together). One-line places (exercise list, chart caption) use `3×8, 2×7 @ 125 · 1×7 @ 130 lb`.
- **Muscle groups removed entirely**: no category on exercises, no filter pills, no colour coding; the calendar and charts use the accent colour. The DB keeps the old `category` column (written as ''); JSON backups no longer contain it, and older backups that do still import.
- **Home**: "This week" stats and "Quick log" removed; "Last workout" heading smaller. Tapping a week-strip day rings it and swaps the card below to that day's session, labelled "3 days ago · Thu, Nov 26" (defaults to the last workout; tap the card to open the day).
- **History**: month stat tiles and the per-day "sets · volume" text removed. **Day view**: stat tiles removed.
- **Exercise screen**: split into **History** (default) and **Graphs** tabs; the "N sessions · since" line is gone (an "Archived" note shows only when archived).
- **Log screen**: reps/weight are edited in place (tap the number: it empties with the old value as a grey hint; every valid keystroke updates the value; the number popup is gone).

## 11. In-app updates (2026-11-29)
- **Settings → App → "Check for updates"** asks GitHub's `releases/latest` API for the public repo, compares the tag with the installed `versionName`, and, when newer, offers "Update to X.Y". A tap downloads the APK into the cache and installs it through `PackageInstaller`; Android shows its own confirmation and the data stays, because every release is signed with the same key.
- **Network only on demand:** the app gets `INTERNET` and `REQUEST_INSTALL_PACKAGES` but never goes online by itself, and there's no automatic or background check. This relaxes the original "no internet" rule for this one button.
- **First update** sends you to Android's "Allow from this source" setting once; after that, Lift Log is the installer of record, and on Android 12+ later updates may not even need a confirmation (`USER_ACTION_NOT_REQUIRED`).
- Local builds (`versionName` = `dev`) show the row disabled.
- Code: `update/Updater.kt` (state machine, download, install, `InstallReceiver`).
