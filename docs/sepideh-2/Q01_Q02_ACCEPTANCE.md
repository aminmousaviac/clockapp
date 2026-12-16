# Sepideh 2.0.0 — combined Q01/Q02 acceptance and owner-local signing

Requested: combined QA and signed installable APK. Source branch sepideh/v2.0.0-q01-q02, based on E03 3ea6e3fe12db5b589fdf13d4da221e652aeb7321. Release candidate versionName 2.0.0 / versionCode 24 (last published 1.4.1 / 23). Application ID ir.clockapp, minSdk 26, targetSdk 35, permanent certificate pin unchanged. No publication or tag until physical acceptance. Never commit or upload the owner key/password.

## Automated gates
- Run cumulative JVM suite, debug/release lint, release-verifier test, debug and aligned unsigned release build, check no INTERNET permission, no release debuggable flag, package/version, verify archive SHA-256. Compile and run all existing Android instrumentation tests on API 35 emulator in separate CI job, including database v1/v2→v8 and legacy imports, 100000-task capacity, recurrence, focus/habit/activity/mission, report and transfer regressions. Emulator not proof of actual upgrade or device-specific alarms.
- Owner-local sign exact aligned unsigned APK with original keystore, verify v2/v3 and SHA-256 signer equals release-signing.sha256; compare old public release certificate pin. Save APK and SHA256, do not release to store automatically.
- Record exact run outcomes; pending/failing tests are not acceptance. Do not fast-forward a failing head.

## Physical acceptance checklist (still open unless verified on physical phone)
| Gate | Expected |
|---|---|
| Upgrade from installed owner-signed 1.4.1 | no uninstall; alarms, profiles, QR, calendar, themes, music, stopwatch/timer data and widget IDs preserved |
| Locked screen / Doze / Samsung power restrictions / Android 26–35 | real alarm rings, full-screen permission guidance, snooze, dismiss, emergency and wake-check remain usable |
| Reboot before unlock, time correction, timezone and DST | no duplicate or lost due alarms; journal recovered; no double correction |
| Audio and challenge | missing file fallback; alarm preempts focus/adhan; all challenge modes and recreation; QR activation intentional |
| Planner / focus / habit | recurrence/reminder cancel, tasks and projects, clock changes, pause/resume, goal and XP idempotency |
| Widget | actual One UI and another launcher, small/large resize, config/restore, click and native chrono |
| Backup | old v1–3, encrypted v4, wrong password, corrupted/truncated file, partial restore and missing media, repeat import |
| UI / accessibility | FA/EN and RTL/LTR, large font, TalkBack, novice create alarm/task/focus/backup without help |
| Battery / workload | compare actual device idle and use with 1.4.1, no unmeasured savings claim |

Known remaining scope: full-screen task reminder, foreground-only focus sound, legacy live-history and event caps, full cross-store rollback, historical mission auto-remap, unified cross-module timeline/deletion, native Persian countdown picker. These are not claimed complete; review product acceptance before official release.

Q01/Q02 remain open for physical acceptance even if automated tests and signing succeed. No release publishing.
