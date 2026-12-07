# Sepideh 1.3.0 development roadmap

Development branch sepideh/v1.3.0, based on 1.2.1 including permanent certificate pin and official release workflow. Application ID ir.clockapp unchanged. versionCode 21, versionName 1.3.0. No official release until U12 and owner signing setup. Do not distribute unsigned or debug builds as official updates.

- U01 implemented: remove privacy text from Clock, move complete bilingual policy to About Sepideh, add General settings with working language, alarm-health and About links and explicit back navigation. Device-protected alarm behavior preferences schema prepared with validated defaults, independent of existing settings, no new permission or alarm-engine changes. U06 will expose and apply behavior options; no inert switches in U01. Existing backup format unchanged; future behavior settings backup integration deferred to U12.
- U02 implemented: per-widget IANA primary/secondary zones, local default for existing widgets, Persian/English search, real native TextClock zone support, primary-city date, earliest midnight refresh, API31+ world analog / older digital fallback, resize-aware secondary row. Next alarm stays device-local. Backup uses existing ClockOptions JSON. Device and CI validation pending.
- U03 implemented: twelve extra widget-only color palettes, tiled/unified/minimal digital styles, start/center/end alignment for unified and minimal, adaptive 70–100% digit scale, same native RemoteViews renderer for live preview at three sizes without clickable intents, existing JSON-compatible defaults and palette/round-trip/sizing tests. Device/launcher verification pending. U08 remains the separate whole-app color picker stage.
- U04 implemented: bilingual setup steps and scan-mode explanations; fixed legacy ONE and ordered ALL remain compatible, plus ANY, random, unordered all and N distinct selected targets. Count is additive in existing JSON and saveable state. Per-stage seeded choice, distinct scan progress, missing-target math fallback and unit tests. Camera/device and CI verification pending. QR silence remains U06.
- U05 implemented: local reusable challenge library (create/edit/rename/duplicate/delete/practice), three-way selection for alarms and wake checks, full config snapshots with optional source ID and explicit per-alarm update after review/save. Existing alarms never silently change; deletion preserves snapshots. Additive backup field and restored ID mapping, tests included. CI/device validation pending.
- U06 pending: opt-in bounded QR vibration-only grace, volume keys subject to skip policy, lock-screen restoration best effort with Samsung tests.
- U07 pending: skippable interactive six-step tour, replay from settings, versioned onboarding.
- U08 pending: palettes, color picker, custom themes, independent surfaces.
- U09 pending: real full-page ring preview, image crop and appearance.
- U10 pending: offline prayer-time engine, cities, methods, offsets and polar handling.
- U11 pending: Persian calendar, verified annual official holidays, prayer-time widgets and reminders.
- U12 pending: migration, backup, battery, device acceptance and official signed release.

U01 acceptance: privacy full text visible only in About, both locales; navigate from Settings and General to About and back; Alarm health returns to General; language persists; existing alarms and profiles untouched, no automatic scheduling side effects; CI unit tests/lint/build and physical device checks separately. 
