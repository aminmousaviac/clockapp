# Clock App 1.1.0 — Redesign
Develop on redesign/v1.1.0, preserving the installed 1.0.0 release and main. User decision: test definitions per milestone; execute compile/tests/lint/APK at R08 only; no intermediate installs. Do not publish intermediate builds. User-approved scope:
| Part | Scope | State |
|---|---|---|
| R01 | Midnight design system, twelve palettes, typography, four-tab shell, settings destinations and creator credit | Source implementation |
| R02 | Unified regular/smart alarm editor incl one-shot; multi-schedule profiles; direct editing, data migration, shared skip/snooze budget (default 3), last alarm challenge | Source implementation; validation deferred |
| R03 | Independent ring appearance incl gallery image, positioning, dimming; wake confirmation and reliable silent wake-check escalation, safe emergency exit with explicit friction | Source implementation; validation deferred |
| R04 | Full-screen track selection and waveform editing; Persian weekday order | Source implementation; validation deferred |
| R05 | Progressive challenge setup; inline QR creation, PDF, activation, selection, practice | Source implementation; validation deferred |
| R06 | Responsive widget margins, palettes, localized next alarm, in-app flip animation, clock tools | Source implementation; validation deferred |
| R07 | Insights, accessibility, backup migration, custom app theme | Source implementation; validation deferred |
| R08 | Integrated verification, permanent signing, public APK-only release repo/private source repo, device acceptance | CI initiated; release and device acceptance pending |
Constraints: preserve existing features, no new network permission; validate migrations and alarm reliability; do not make an alarm impossible to escape. Emergency stop stays reachable and logged; does not confirm wakefulness. Normal skip/snooze consumes a persisted session-level shared allowance; last alarm requires challenge if configured. Wake-check prompt on lock screen with response timeout and audible escalation; test permissions and OEM restrictions. Creator credit exactly "Created ByJavad" on quiet secondary surfaces. 
