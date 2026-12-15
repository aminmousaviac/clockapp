# Sepideh v1.4.1 — baseline and regression contract

This is an inventory from the prior source/release audit, not a claim that every line or device behavior was tested. A01 must reconcile against tag source and tests; later parts must not silently regress the listed behaviors.

## Release and source
- Tag: [v1.4.1](https://github.com/aminmousaviac/clockapp/tree/v1.4.1), source commit 33e590ffeff9ba782af819cc7fd2b75ba297a665. [Release](https://github.com/aminmousaviac/clockapp/releases/tag/v1.4.1), published 2026-12-08 19:04:57 UTC; APK 12,551,988 bytes; SHA256 9654abb4bdce267c406cc538c7bfe136c75bdd617c4ce5eb1777e5f3f3e2a6dc. Prior [CI](https://github.com/aminmousaviac/clockapp/actions/runs/48016265988) and [verification job](https://github.com/aminmousaviac/clockapp/actions/runs/48016265988/job/147306087046) succeeded for that release, not v2.
- Package ir.clockapp, versionCode 23, minSdk 26, compile/target 35, Kotlin, Compose Material3, Java 17. Verify current Gradle config. Owner signature must match existing APK for upgrade. Do not commit credentials.
- Primary code root app/src/main/java/ir/clockapp; engine and feature packages. Read MainActivity.kt, core/navigation/ClockRoute.kt and relevant source. Existing docs include SEPIDEH_1_4_0.md, SEPIDEH_1_3_0.md, Q02_DEVICE_FEEDBACK.md, INTEGRATION_F08.md, DESIGN_D01–D05, WAKE_SCHEDULING_F04, RING_READINESS_F05, MUSIC_INSIGHTS_F07, CALENDAR_F03, PRAYER_ENGINE (verify exact extensions).
- main was historical 1.0.0; A01 fast-forwarded main to exact v1.4.1 source without force; sepideh/v1.4.0 is tag source; publish/sepideh-1.4.1-signed contains distribution workflow/chunks. Do not develop off distribution.

## Existing functionality to preserve

### Navigation / appearance
Four tabs Alarms, Clock, Calendar, More; music, challenge library, wake history, settings; appearance, ring, behavior, health, backup, guide, About. Offline bilingual FA/EN, RTL/LTR, Vazirmatn, optional guide. 24 app themes plus 12 legacy clock palettes, custom HSV/HEX, recent/favorite colors, saved themes, system theme, role copy, contrast.

### Alarms and scheduling
One-shot, dated, recurring weekdays; optional name, enabled state, music or built-in sound, volume 1–100 (default 100), ramp 0–120s (30), vibration, snooze 1–30m (5), timeout 1–120m (15), default time 06:30; profiles with independent alarm definitions and copied common settings; duplicate disabled; skip tomorrow, pause, exceptions, bulk shift ±180m; holidays normal/skip/alternate and optional Friday; prayer-specific city/method snapshots and offsets ±180m; unavailable prayer time not silently substituted, estimation opt-in; forecast 7/14/30 days and overlap/5-min warning. AlarmManager exact, device-protected journal, foreground service, full-screen intents, reboot recovery, queue and same-session coalescing.
Smart wake before/after 0–180m (15/15), count 1–30 (7 including target), min gap 1–60 (2), max min–60 (5), automatic proportion/manual split, stable daily seed with varyDaily option, hide secondary false, skip limit 0–10 (3) shared with snooze; final slot cannot skip; final with challenge cannot snooze. 85% feasible span; elapsed-minute spacing. Not physiological sleep tracking. WakeCheck 0–5, delay 1–60m (5), response 15–300s (60), silent prompt/optional vibration then audio escalation; own or main challenge; successful wake closes session/cancels remaining slots and schedules next check.
Ring customization alarm > profile > global: digital/flip/minimal, position/font/size/colors, private gallery image, dim/zoom/pan/blur, compact/stacked, date/track/time/label, greeting, saved looks, preview separate from real practice. Volume actions system/mute 15s/next/snooze, QR quiet opt-in; emergency stop 5s does not confirm awake.

### Challenges / QR
Math, memory (3–5 grid), solvable 8 puzzle, steps (5–200), typing FA/EN, QR; difficulty 1–4, rounds 1–5, none/single/random/combined, practice isolated, prompt history, reusable library and alarm snapshot with explicit update, independent main/check challenge. QR local UUID, first valid scan activates, rename preserves token, A4 PDF 40/70/100/150mm, CameraX/ZXing/torch, ONE/ANY/RANDOM/ALL ordered/ALL_UNORDERED/COUNT distinct; duplicate scans no progress; copied QR is accepted, not location proof. Math alternate QR/steps off by default in v1.4.1.

### Clock and tools
Flip/clean/analog, analog themes including Minimal/Classic/AMOLED, Persian/Gregorian/both, digits FA/Latin, date style, 12/24, seconds, optional next alarm, colors/opacity/spacing/corners/margins/animation, desk mode. World city IANA search/reorder/delete and day difference; DST/date-aware converter. Up to 20 timers, 1s–99:59:59, name/volume/vibration, pause/resume/reset/rename, 50 presets. Stopwatch monotonic, lap fastest/slowest/average, archive 100, laps 500, share, stops on reboot.

### Calendar and events
Gregorian 1900–2200 range, solar/Gregorian, estimated tabular lunar, month/year/agenda/date jump, Iranian holidays 1400–1406 (automatic skip 1405–1406 only), personal events, dated alarms, selected-day prayer. Categories general/birthday/anniversary/meeting/note; title150 notes2000, optional start/end/all-day, color; none/daily/weekly/monthly/yearly, solar/Gregorian, short month clamp/skip, until, exceptions 730, max 5 reminders lead 0–10080m, 500 events, occurrence edit/remove. Full planner expands these limits without data loss.

### Prayer
Offline approximate astronomical calculation, 61 cities including 31 Iranian capitals, manual coordinates/IANA. Methods Tehran 17.7/14 (Maghrib 4.5, midnight to Fajr), Jafari 16/14 (Maghrib4), MWL18/17, ISNA15/15, Egypt19.5/17.5, Karachi18/18, Makkah Fajr18.5 and 90min after Maghrib (optional Ramadan120). Nine events imsak/fajr/sunrise/dhuhr/asr/sunset/maghrib/isha/midnight; standard/Hanafi asr; imsak0–30, offset per event ±60; high latitude none/middle/seventh/angle; polar unavailable default or estimated. Daily/weekly/monthly, jump, countdown, reminders per event default/silent/custom Android notification sound. No full adhan playback in baseline, no GPS/network; authoritative comparison required.

### Widgets
Native RemoteViews clock TextClock (not animated flip); analog API31+, older world fallback digital, primary/secondary zones, tiles/unified/minimal, alignment, digits70–100%, color/opacity. Calendar DATE/MONTH/AGENDA/WEEK/AUTO, month threshold150x160dp and week140x86 adjusted by font, prev/next/today, highlight current day, holiday/personal markers (personal off default), secondary and lunar dates. Prayer COMBINED/NEXT/TABLE/CLOCK, independent city/method partially, language/digits, date/city/countdown, events, colors/opacity/corner0–32/padding2–16/scale70–120. Per-instance configs, copy/template, native preview, launcher pin/delete. Preserve IDs and configuration across upgrade. v2 redesign visual layouts and settings location especially calendar/prayer, not just colors.

### Music
Local MediaStore title/artist/album/folder/duration, search/filter/batch; playlists, waveform drag/zoom and precise preview; FULL/FIRST/MIDDLE/RANDOM/CUSTOM default60s, per-song/global; sequential/shuffle/shuffle-no-repeat, repeat/next end; duplicate/merge/audit/replace/remove/reset cursor/linked alarms; watchdog fallback when missing/unplayable. Focus audio must yield to alarms.

### Insights and backup
Wake-confirmation rate, median delay, ±5min, skips/snooze/emergency, challenge/music, daily/weekday, filter/searchable timeline, CSV, local rule-based suggestions, alarm/challenge events capped2000 each. Not sleep physiology. Backup JSON v1/v2 10MiB, photos max100, selected sections alarms/profiles/challenges/QR/music metadata/clock/appearance/photos/widget templates/calendar/prayer/behavior/timer presets/stopwatch archive. Excludes media audio, wake history, active timers/stopwatch. Imported alarms disabled, QR inactive, event notices disabled, prayer notices opt-in; missing music retained for repair; not encrypted; merge may create copies and is not fully transactional. Diagnostics aggregate counts do not prove an alarm rang.

## Audit register — resolve all in v2
| ID | Finding to verify | Part |
|---|---|---|
| R01 | main outdated; resolved by A01 fast-forward and integration branch policy | A01 — resolved |
| R02 | AlarmStorage.read strict JSON and no sufficient last-known-good recovery; malformed record may block journal | A02 |
| R03 | AlarmEngine.saveProfile multiple sequential writes/reconciliation risk partial state | A02 |
| R04 | WakeSchedule.conflicts ignores same profile ID even if distinct overlapping sessions/dates | A04 |
| R05 | ChallengeRunner step progress remember not saveable; recreation can reset | A04 |
| R06 | Wake history absent from backup | E02 |
| R07 | HolidayRule.applies limited years 1405–1406; make coverage explicit/versioned | A03 |
| R08 | PlannerEvent all-day default 540min (09:00) needs explicit configurable behavior | C02 |
| R09 | TimeToolLibrary hard caps and merges exceeding caps; capacity management | A05/E02 |
| R10 | PrayerWidgetOptions.settings inherits global params and clears offsets on city/method change; independent mode | E01/W02 |
| R11 | Editor ring/music separate saves not undone by discard; make draft vs independent actions explicit | B03/B04 |
| R12 | Large AlarmScreen, MusicScreen, AlarmEngine, MainActivity, ClockScreen, ChallengeRunner, RingService responsibilities; refactor only as needed | A05/B03/B04/E03 |

## Minimum physical and automated regression gate
Locked screen, exact alarm, Doze/Samsung battery, revoked permissions and clear remediation, reboot/Direct Boot, DST/timezone and Iran correction including midnight and no double correction, cancel smart remaining slots, overlapping sessions including same alarm, wake-check and emergency, all challenges/QR modes/recreation, missing music fallback, simultaneous timers, stopwatch and focus monotonic time, repeat calendar and reminder cancellation, widget resize/interaction/pin/restore across launchers, backup legacy/invalid/large/missing media, upgrade owner-signed 1.4.1 without data loss, FA/EN/RTL/LTR/large text/TalkBack, corrupted storage recovery. No claims of physical test before evidence.

See [A01 foundation](A01_FOUNDATION.md) for verified source-tree counts, build/version/branch policy and CI status.
