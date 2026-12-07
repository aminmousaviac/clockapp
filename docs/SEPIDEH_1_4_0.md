# Sepideh 1.4.0
Development branch sepideh/v1.4.0 from signed 1.3.0 candidate source. App ID and permanent signing pin unchanged. Version code 22. No publication before explicit acceptance.
- F01 implemented candidate: common touch HSV plane/hue strip, accessible sliders, HEX, shared recent/favorite colors (12/48), named palette library based on existing saved themes with optional portable ink, unified 24 app + 12 distinct legacy clock palette variants, shared fields in app custom theme, clock/clock widgets, ring appearance and profile colors. Existing target-specific opacity remains separate; no implicit changes to existing colors or layouts. Personal palettes copy compatible roles, not layouts, background images, or widget transparency. Optional backup fields and duplicate-safe theme import. Prayer widget and calendar event integration use shared components when their own settings/data models are added in F02/F03. F01 aggregate CI passed (47898187903); physical touch/device acceptance pending.
- F02 implemented candidate: app-internal widget manager, per-instance names, clock/prayer copy & named templates, actual launcher-reported native previews, independently configurable prayer city/method, four layouts and shared color controls, display options and single non-wakeup refresh across widget zones. Portable template backup; physical launcher acceptance pending.
- F03 calendar/planner and calendar widget.
- F04 alarm scheduling and calendar/prayer integration.
- F05 ring preview, greetings, challenges and permissions.
- F06 time tools and prayer tables/notifications.
- F07 music, audio and insights.
- F08 integration, backup, diagnostics, signed functionality candidate.
- D01–D05 navigation/design, alarms, time/calendar/widgets, settings/music/challenges/insights, descriptive onboarding and accessibility.
- Q01 automated/device acceptance candidate. Q02 fixes and owner-approved publication.
F01 acceptance: tap/drag plane and hue; slider accessibility; invalid HEX disables Apply; cancel preserves target; favorites persist and can be removed, recent capped; applying palette from another screen copies only compatible roles; old 1.3.0 colors and saved themes untouched on upgrade; widget and ring contrast handling unchanged; test actual launcher/phone.
