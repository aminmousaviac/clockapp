# Sepideh — Android design system
D01: native Android utility app. Quiet, familiar, readable. One task per screen. Derived from the existing Midnight system and manual adaptation of [Ponytail](https://github.com/DietrichGebert/ponytail), [Humanizer](https://github.com/blader/humanizer), and [Hallmark app-screen/redesign guidance](https://github.com/Nutlope/hallmark). No web scaffold, CSS, external fonts, new library or skill runtime.

## Foundation
- Single source of truth: ClockPalette.kt (existing themes and custom palettes), ClockTheme.kt (Material3 semantic roles and Vazirmatn), ClockComponents.kt (shared spacing, destination rows, headings), SafePages.kt (window/IME insets, scroll/action layouts).
- Preserve all theme IDs, user palettes, clock, widget and ring appearance data. Default surfaces and text use semantic theme roles. Accent for selected control and primary action; error also has text. Preserve independent custom appearance where requested.
- Bundled Vazirmatn, no tracked labels. Title large 22sp (Material default), list title 16sp, section label 14sp, body 15–16sp, supporting text 13sp, smallest 12sp. Large clock numerals retain tabular features. Respect system font scaling and RTL. No forced text heights.
- 8/12/16/24dp spacing; minimum 48dp touch target, destination rows 64dp minimum, max body width 720dp. Existing radius tokens retained. Prefer flat rows with plain icons, optional second line, meaningful separators, one containment layer. Native press/focus/disabled states. Use existing Material controls; no decorative transitions or invented icon library. A clock vector uses theme tint.
- One primary action for each task. Required fields and useful defaults visible; advanced settings collapsed or in a named secondary section. Never hide an existing enabled option without a summary or clear route back to it. Keep permission and safety warnings actionable. Preserve cancellation and destructive confirmation.

## Navigation
Four roots: Alarms (default), Clock, Calendar, More. Root bar only on root screens; secondary screens have one Back action. Existing route names retained; legacy GENERAL redirects to SETTINGS. Clock and calendar notification/widget links preserved.
- Alarms → Profiles/routines; contextual Alarm health returns to Alarms.
- Clock → timer/stopwatch, world clock, desk clock, clock appearance, My widgets (one shared manager; all three widget providers). Widget addition from manager or launcher. Contextual widget links open same manager.
- Calendar → prayer times for selected day; Back returns to Calendar. Calendar date retained while visiting prayer.
- More → Music, Challenges, Wake-up history, Settings.
- Settings → Appearance & language, Alarm screen, Alarm behavior, Alarm health, Backup & restore, Guide, What's new, About. No duplicate General settings directory. Language appears in Appearance and initial setup only; privacy and credits in About. Guide and release offer preserved; D05 replaces the step coach with a searchable descriptive topic directory.
- Brand logo retained on Alarms and setup; creator credit remains in setup/About. No repeated brand subtitle on every root.
- Stable saved routes, state holder, normal Back, contextual permission return, notification entry paths, RTL, and safe insets. No new navigation framework.

## Copy and review
Plain Persian and English labels name the destination/action; optional help describes what changes. Avoid generic marketing, filler and repetitive subtitles. Keep factual warnings, consent, privacy policy and limits. D02–D05 refine individual screens; D05 shares accessible disclosure headers and keeps native guide optional. Do not claim a visual audit without rendered screens.

## Acceptance
Preserve feature reachability and existing alarm scheduling/storage; no engine/store changes in D01. Verify saved GENERAL migration, tab/parent consistency, child Back, music draft cancellation, calendar-to-prayer return, cold/warm widget and notification launches, guide target and navigation. Native screenshots on 320dp, typical phone, landscape, large font and both RTL/LTR; inspect contrast with light/dark/custom themes, focus, selected tab, IME and system navigation. No new dependency. Build/test/device review deferred by owner to cumulative QA. Hallmark's web sloplint cannot validate Compose, so use native screenshot/device inspection in QA.

## D05 final source pass
Independent guide topics, no overlay or forced navigation. Explicit links only. Shared disclosure state announcements, selected-date border and semantics, labeled color and reorder controls, RTL/LTR full-window editor layout. Native accessibility, contrast, large fonts and compact calendar targets remain Q01 acceptance checks.

## Sepideh 2.0 / B01
For v2, the governing product UX contract is [B01_DESIGN_SYSTEM.md](../../docs/sepideh-2/B01_DESIGN_SYSTEM.md). Existing D01–D05 guidance applies where not superseded; five-root navigation is proposed for B02, not active in B01. Existing palette IDs remain stable. New shared components and layout policy live in core/designsystem. Do not treat debug previews as actual device screenshots.
