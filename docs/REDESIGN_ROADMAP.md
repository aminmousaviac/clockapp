# Clock App 1.1.0 — Redesign
Develop on redesign/v1.1.0, preserving the installed 1.0.0 release and main. Automated checks per milestone; no user installation required before R08. Do not publish intermediate builds. User-approved scope:
| Part | Scope | State |
|---|---|---|
| R01 | Midnight design system, twelve palettes, typography, four-tab shell, settings destinations and creator credit | Source implementation, CI pending |
| R02 | Unified regular/smart alarm editor incl one-shot; multi-schedule profiles; direct editing, data migration, shared skip/snooze budget (default 3), last alarm challenge | Pending |
| R03 | Independent ring appearance incl gallery image, positioning, dimming; wake confirmation and reliable silent wake-check escalation, safe emergency exit with explicit friction | Pending |
| R04 | Full-screen track selection and waveform editing | Pending |
| R05 | Progressive challenge setup; inline QR creation, PDF, activation, selection, practice | Pending |
| R06 | Responsive widget margins, palettes, localized next alarm, flip animation feasibility, clock tools | Pending |
| R07 | Insights, accessibility, backup migration, custom app theme | Pending |
| R08 | Integrated verification, permanent signing, public APK-only release repo/private source repo, device acceptance | Pending |
Constraints: preserve existing features, no new network permission; validate migrations and alarm reliability; do not make an alarm impossible to escape. Emergency stop stays reachable and logged; does not confirm wakefulness. Normal skip/snooze consumes a persisted session-level shared allowance; last alarm requires challenge if configured. Wake-check prompt on lock screen with response timeout and audible escalation; test permissions and OEM restrictions. Creator credit exactly "Created ByJavad" on quiet secondary surfaces. 
