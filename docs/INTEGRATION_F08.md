# F08 integration and phase-one acceptance

## Implemented
- Backup uses canonical clock codec including analog style, world zones, widget digit scale, alignment and digital layout. Encode/decode validation before writing the destination; 10 MiB overall, 100 photo count and existing byte limits. Old format versions 1/2 accepted; no format bump.
- One mutex for export/restore. Select core objects independently of appearance, prayer, behavior, calendar and time tools; appearance defaults off. Imported alarms disabled, QR inactive, event reminders disabled; prayer notices enabled only by explicit selection. Warning: changing general prayer settings recalculates existing notices. Restore begins only after explicit confirmation. Non-cancellable restore within current process protects against ordinary UI disposal, not process death or power loss. Section-specific errors reported, independent appearance steps, no silent overflow of legacy widget templates. This is merge/replace-by-section, not a fully transactional database or rollback. Repeated core restore makes new copies.
- Unmatched music metadata retained with new synthetic unlinked URIs, never trust source-device URIs. Unique local metadata match only. Unlinked entries are excluded from actual playlist selection, repair via F07. Existing files are not copied.
- Diagnostics in alarm health: permissions, zero alarm volume, journal IDs and references, near-term forecast missing slots, playlist links, challenge requirements, readable module state, registered timer/widget/slot counts. Separate explicit refresh of alarm/notification/widget subsystems; independent failures. Share only aggregate counts/codes and API level. No labels, QR tokens, location, URIs or personal events in report. No telemetry or new permission.
- Clock widget refresh coalesced on main handler, prayer/calendar refresh synchronized, resume isolates subsystem failures. Retention of consumed profile slots based on the profile schedule zone. No new repeating background service.

## Cumulative acceptance matrix (not executed yet)
| Area | Required acceptance |
|---|---|
| Upgrade | Install signed version 1.4.0 over existing 1.3.0 without uninstall/clear data; confirm alarms, music, challenges, colors, existing widget IDs and history retained |
| F01 | Touch HSV, HEX validation, saved palettes, role mapping, RTL, old themes |
| F02 | Clock and prayer widget sizes, independent options, previews, copy, templates, launcher resize, deletion, midnight and next event |
| F03 | Iranian annual source comparison, leap/month/day selection, personal recurrence and exceptions, reminders across midnight, dated alarm, privacy default of calendar widget |
| F04 | One-shot and recurring targets, holiday exceptions, unknown year, prayer city/offset and DST, closed sessions, duplicate disabled, conflicts, bulk actions |
| F05 | Full-window real-device comparison, greeting inheritance, check/escalation, QR and step permissions, denied hardware and fallback, lock screen/keyboard/rotation |
| F06 | Concurrent timers, pause/resume/reboot, simultaneous ring queue, stopwatch archive, DST converter, prayer timetable and notice channels |
| F07 | Playlist merge, unreadable file and replacement, sound sample cancellation, fallback after prepare stall, history accounting |
| F08 | Export/read roundtrip, optional sections, old backup, missing media retained and repairable, full library and oversized file, interrupted restore, diagnostic counts, no private information shared |
| Reliability | Boot/locked boot/unlock, timezone and manual clock changes, alarm exact permission revocation/regrant, battery saver/Doze/Samsung restrictions, disabled notices, no unintended active alarms |
| Build | Final branch compile/unit tests/lint, signed aligned release APK, unchanged application ID and permanent signing cert, version 1.4.0 code 22, no INTERNET permission |
| Publication | No official release until explicit owner approval and physical acceptance |

## Known limitations
- All new changes after F01 require cumulative compiler/lint/unit verification. Physical timing, OEM widgets, lock-screen, audio playback and battery behavior unverified.
- Backup not encrypted; excludes audio contents, wake history, active timers and active stopwatch state. Diagnostic counts do not guarantee an alarm is scheduled in Android or audible. No automated battery exemption or repair of corrupt journal.
- Historical holiday source verification, complete adhan playback, and launcher countdown transition under deep sleep remain separate limitations. No signed APK produced in this part, per deferred build decision.
- D01–D05 will redesign navigation, hierarchy, settings, descriptive guidance and accessibility; do not infer UI redesign is complete.
