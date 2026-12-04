# Changelog
## 1.1.1 — Sepideh
Selected purple dawn alarm icon and Persian name, app header and About branding, widget date layout without duplicate weekday, seamless live time tiles, safe full-screen QR actions and preview seek controls directly beneath the waveform. In-app flip animation remains; no fake clock animation in the launcher. Verification pending.

## 1.1.0-r07 — Insights, custom theme and backup v2
Tabbed wake-up dashboard, median and ±5-minute metrics, skip/emergency attribution, rule-based suggestions, adaptive KPI cards, custom HEX palette with contrast correction, portable ring appearance/photo and widget styles, safe disabled-copy restore with v1 compatibility. Build and tests deferred.

## 1.1.0-r06 — Clock, widget and time tools
Responsive widget sizing with Android 12+ size mappings, aspect-correct rounded tiles, adaptive labels, 12 palettes, gaps/corners/margins, clean/flip styles, preview sizes, controllable in-app flip animation, clock customization draft, world clock and time tool improvements. Backward-compatible clock options. Home widget retains native live TextClock, not custom flip animation. Tests/build deferred.

## 1.1.0-r05 — Challenge experience and QR workspace
Full-screen challenge selection and progressive settings, explicit no-challenge/single/random/combined modes, ordered challenges, QR creation/print/activation/selection from alarm editor, shared QR manager with rename, practice without wake events, improved task progress, larger controls and camera frame/retry/torch. Existing challenge model and QR tokens preserved. Tests/build deferred.

## 1.1.0-r04 — Music experience and weekday order
Dedicated full-screen track picker, playback settings, review and clip editor; lazy searchable lists, filters, batch editing, actual waveform drag handles and zoom, precise time entry, preview playhead, rotation-retained playlist draft. Persian Saturday-first repeat presentation and localized next-alarm weekday. Existing scheduling masks and playback engine retained. Tests/build deferred.

## 1.1.0-r03 — Ring screen and wake checks
Independent ring appearance, gallery images in private storage, global/profile/alarm overrides, preview, safe contrast, three clock styles, wake-check countdown with silent acknowledgment, audible escalation and challenge fallback, next-check confirmation receipt, test wake-check, emergency delay and event logging. Build and tests deferred.

## 1.1.0-r02 — Unified alarms
Independent regular/smart definitions, one-shot scheduling, multi-schedule groups, direct edit and next-date override, shared persisted skip/snooze budget, backward-compatible storage and backup. CI manual; execution deferred to R08.

## 1.1.0-r01 — design system and navigation
Twelve semantic themes, system mapping and legacy compatibility, local Vazirmatn typography, four-tab navigation, independent settings destinations, onboarding, reusable cards, creator credit. No alarm engine changes; legacy editors remain until their milestones. CI branch only, no interim public release.

## 1.0.0 — P08 device-test candidate
Enable automated compilation, JVM unit tests, Android lint, signature verification, APK artifact and GitHub test prerelease. Device acceptance remains pending. Debug signed; not a production release.

## 0.7.0 — P07 source implementation
Wake-up statistics and delay chart, music and challenge observations, local rule-based suggestions, CSV export, validated versioned JSON configuration backup and disabled-copy restore. Build/tests deferred to P08.

## 0.6.0 — P06 source implementation
Animated split-flap clock and desk mode, home-screen resizable widgets, independent settings and colors, Persian/Gregorian calendars, world time zones, timer and stopwatch/laps. Build and tests deferred.

## 0.5.0 — P05 source implementation
Six challenge types, configurable difficulty/rounds, random and combined sequencing, QR creation/PDF/first scan activation, per-alarm/profile/check settings, ring service gating, emergency stop and local stage history. Build/test execution deferred.

## 0.4.0 — P04 source implementation
Smart wake window planner, custom gaps and counts, daily deterministic randomization, profiles with independent sound/settings/weekday and temporary date overrides, session confirmation/cancellation, timed wake checks and logging. Source only; CI manual.

## 0.3.0 — P03 source implementation
Local music library, group filtering and selection, playlists, per-track and bulk clips, waveform decode, preview, persistent shuffle, sequential mode, repeat/next, alarm sound binding, media permission and fallback. Build/test execution deferred.

## 0.2.0 — P02 source implementation
Exact one-shot and recurring scheduling, alarm CRUD, persistent occurrence journal, snooze, alarm playback and fallback, lock screen, notification controls, vibration and ramp, boot recovery, permission checks, test alarm and scheduling unit tests. CI manual; build and runtime verification deferred.

## 0.1.0 — P01 foundation
Project configuration, local model/database/preferences, bilingual shell, themes, permissions and documentation. No active alarm scheduling yet. CI and device status must be checked separately.
