# B01 — Sepideh 2.0 Design System & UX contract

Date 2026-12-15. Based on integration HEAD 7cef9c62fb06734125c790b587d1b5c1bab06354. B01 sets the visual system and interaction architecture; B02–B05 implement complete flows. No new navigation, alarm behavior, scheduling or data migration in this part. A05 is a separate PR #2. Keep existing features and identity; no web UI, new library or external assets.

## 1. Visual direction (proposed, not owner-approved final screenshots)
Quiet native Android utility: clear hierarchy, spacious but compact, purposeful accent, flat lists, one focal panel, consistent native controls. Default Midnight/Nordic and all 24 built-in palettes, legacy themes, custom colors, independent ring/clock/widget appearance, bundled Vazirmatn and logo remain. Existing stored preferences must not change. Use existing Material3 semantic roles, not hardcoded decorative colors; use accent for primary/select, textual status and contrast-safe ink (4.5:1 target for ordinary text). Use 8/12/16/24dp spacing, 48dp touch targets, 64dp selection/route rows, 720dp maximum content width. Existing 8/12/16/24/28dp radii, display numerals with tabular settings, body 15–16sp, support 13sp, label minimum 12sp. No forced text height; system font scale and RTL/LTR; adaptive action stacks. One primary action per task, no duplicate call to action; card only for meaningful grouped content. Preserve user's themes; palette contrast checks are not a complete rendered accessibility audit.

## 2. Shared implementation
- SepidehLayoutPolicy: deterministic action stacking and grid columns; ClockSpacing shares touch/content tokens. SemanticInk chooses readable status ink without changing stored color preferences.
- SepidehComponents: SettingsGroup, TaskPanel, StatusNotice, GoalChoice (full-row select semantics, indicator no extra callback), FormActions (stack when narrow/large font; disabled while busy). Reuse existing SafePages (safe system/IME insets, scroll/action pages) and DisclosureSection (named summary, saveable open state). SectionHeading has heading semantics.
- Actual More and Settings screens use shared groups. Iran time settings use GoalChoice while preserving explicit preview/confirmation and schedule change logic. Other screens adopt components in their own parts; avoid wholesale UI rewrite in B01.
- Debug-only Compose specimens for Persian RTL 320dp dark, English 390dp light, Persian 360dp large font. No engine calls; mock values/disabled save, not an actual alarm creation screen. Preview sources authored, not rendered on a device. Native screenshot and novice acceptance pending.

## 3. Information architecture for B02 (not yet a live route change)
Five root destinations: Today / Alarms / Clock / Planner / More. Persian labels امروز / زنگ‌ها / ساعت / برنامه‌ها / بیشتر. Today is a customizable summary, not an obligation to use other modules. Preserve direct entry via old routes, widget/notification links and old saved-state names (CALENDAR remains a Planner child or stable alias). Existing single-purpose alarm users can go straight to Alarms; decide first-screen default and user choice in B02, do not silently change current default now. Clock contains local/desk/world/conversion/timer/stopwatch/focus entry; Planner contains day/week/month/year, tasks/lists/habits, prayer via calendar and settings; More contains music/challenge library/insights/achievements/settings. Search is local, categorized and routes to actual available features; do not show inactive future feature links. Back returns to actual originating route including selected date, drafts and filters; root bar hidden in editing/ring/full-screen flow. Quick add only shows working targets. B02 implements routes and tests, C/F/D add modules when ready.

## 4. All-module UX matrix (simple → advanced)
| Area | Default action / first useful view | Advanced entry and required preservation | Part |
|---|---|---|---|
| Today | next alarm, today plan, resume focus, quick add | customize cards; no forced goals or account; no fabricated readiness | B02 |
| Alarm list | next actual time, toggle, add, edit | profiles/groups, forecast/conflicts, skip/pause, batch preview | B03 |
| Create alarm | choose time, one alarm or several chances, save | repeat/date/exceptions/holiday/prayer, exact slots, smart intent target/deadline/window, sound/challenges/checks | B03 |
| Ring screen | readable time, obvious stop/snooze as allowed | saved looks, audio rules, safe emergency, no bypass; preview separate | B03 |
| Challenges | choose goal/type, clear requirement and practice | math/memory/puzzle/steps/typing/QR; difficulty/rounds/sets, alternatives, separate check config; no accidental real result | B04 |
| QR | add/name code, first scan/activate, export | scan sets/COUNT/random/order; explain copying and reuse, no location verification claim | B04 |
| Music | choose tone, file or playlist, hear preview | waveform, clip, ordering, fallback, playlist maintenance; separate library saves explicit | B04 |
| Clock | glanceable time/date, next alarm optional | flip/clean/analog, colors and options, world/desk | B04 |
| World clock | city and time difference | date-aware conversion, DST ambiguity, order/delete | B04 |
| Timer | duration + start, active list | presets, volume/vibration, 20 slots, library pagination | B04 |
| Stopwatch | start/pause/lap, elapsed time | saved sessions, stats/laps/export/archive, reset confirmation | B04 |
| Planner/calendar | today and quick add title; selected day | event/task/list/project/subtask, recurrence, reminders, habit, day/week/month/year, ICS | C01–C05 |
| Prayer | next prayer, city, day | method, offsets, estimates, table, notification/audio, independent widget settings | B04/E01/W02 |
| Focus | choose mode/time, start | full cycles, phase presets, task/project, audio, pause, goals, history, alerts | F01/F02 |
| Widgets | choose family and ready style, real preview, add | per-instance settings, launcher sizes/resize, independent prayer options, safe settings placement | W01/W02 |
| Insights | readable summary, trend | original detailed metrics, filters, timeline/export, correct denominators | D04 |
| Progress | optional next mission and progress | XP, medals, daily/weekly/monthly, rest days; turn off without losing tools | D01–D03 |
| Appearance | choose theme, see preview, apply | full saved palettes, role color editing, custom ring/clock separate | B04 |
| Health | plain-language issue + corrective action | diagnostic details, permissions, battery, exact alarm, test; no claim schedule proof | B04 |
| Backup | choose backup or restore, clear included scope | sections, preview/validation, encryption, safe disabled imports and large files | B04/E02 |
| Settings | group by purpose, current summaries | behavior, Iran policy, permissions, privacy, language and all existing options | B04 |
| Guide | optional short actual-screen spotlight | back/next/skip/replay, no mutation or mandatory task, no permissions prompt | B05 |

## 5. Interaction contracts
Draft vs independent library change: save/discard only applies to the actual draft; label independent edits before navigation, no quiet side effect. On sensitive action show exact effects and explicit confirm; keep invalid input and explain repair. No unhandled failure -> empty list. No success notice until durable commit and known scheduling result; if saved but not armed, state both and suggest remedy. Warnings remain visible outside collapsed advanced settings. Preview is not an alarm/mission event. Loading/empty/error/retry/capacity/disabled states require clear copy; preserve last good data without presenting stale values as live. Native Back and accessibility order; avoid icon-only essential controls, destructive action confirmation where needed. Farsi copy concise and plain, English equivalent; no literal implementation keys. No change to schedule, active alarm, timezone or permissions via guide. Widgets: settings icon in dedicated reserved area, content tap opens related page, separate in-app manager, preview must match actual renderer; W01 verifies real sizes.

## 6. Example journeys and acceptance
Counts are user-intent actions after entering the respective creation flow (not scrolling, time picker gestures or Android permissions). Proposed targets: ordinary alarm <=3, simple smart <=4 including exact window review, task/reminder <=3, focus <=2 with ready template, widget <=3 plus launcher confirmation. Advanced options remain reachable, searchable and summarized. Record real completion time, errors, assistance, backtracking and success (target 5 novices, >=4 independently per core journey; formative, not statistical proof). Test FA/EN, dark/light/custom, 320dp/390dp/landscape/tablet, fontScale 1/1.6/2, TalkBack, keyboard and inset behavior, state restoration, no data change from preview or tour. Verify every previous feature remains accessible. Actual user screenshots and usability test deferred per owner to Q01/Q02, early alpha feedback encouraged; do not mark acceptance from source or previews alone.

## 7. Handoff
B02 uses this contract and existing ClockRoute/MainActivity, implements Today/nav/search without fake links. B03 chooses actual alarm intent/defaults and validates identical preview/scheduler slots; B04 applies across all existing modules; B05 guide/accessibility. W01 visual widget work separate. B01 four JVM policy tests authored and automatic CI pending; no build or rendering claimed yet. A05 and B01 both modify workflow/status: reconcile before merging, preserve Room schema artifact path and branch triggers. No version bump or release.
