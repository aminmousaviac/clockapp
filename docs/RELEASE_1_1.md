# Clock App 1.1.0 — verification and release
R08 candidate, versionCode 16. Run JVM tests, Android lint and assembleDebug with SDK35/JDK17/Gradle8.9, verify APK signature and SHA256, retain verification reports. CI runs on redesign/v1.1.0; main remains v1.0.0. No automatic publishing. The debug test key cache is reused from v1.0.0 when available; compatible upgrade is not guaranteed. Back up before installing. Never commit signing keys or passwords. Permanent signing requires a securely retained user-owned keystore and CI secrets; do not generate a disposable production identity. 
Repository separation: source currently public; owner must create public clockapp-releases (README only), then change clockapp visibility to private. Do not copy source/commit history, test reports, signing materials, user photos/QR or backup data to release repository. Public releases contain APK, checksum and concise release notes. Owner can download artifact ZIP, extract APK/checksum and upload to public releases. Source privacy change does not retract existing public copies. Production release only after verified build and phone acceptance.
## Acceptance checklist
- Install/update on Samsung, preserve data or restore disabled copies if signature mismatch. Retain independent system backup alarm.
- Persian RTL, Saturday-first days and each saved mask, dark/light/custom theme, font scaling, narrow screens, creator credit.
- Regular one-shot/repeat, independent smart window, multiple schedules per profile, date-only edits, old data migration, reboot, lock screen, shared skip/snooze budget, challenge on final slot, safe emergency exit.
- Wake-check silent prompt (15s test), acknowledge before timeout, ignore to escalate, challenge, next check after confirmation, notifications denied and OEM restrictions.
- Ring appearance global/group/alarm priority, gallery photo, crop, contrast, pre-unlock fallback.
- Music selection, bulk changes, real waveform, exact range, preview interrupts during alarm, unavailable files.
- Six challenges, combined/random, QR PDF print and matching scan, camera permission/torch, step sensor fallback.
- Widget resize 2x2/3x2/4x2, live time, locale and rollover; in-app flip only; timer and stopwatch, world clocks.
- Analytics event attribution, old/new backup, custom theme and photos; check import disables schedules, QR reactivation, media relinking.
- Daytime restart and controlled overnight Doze with independent backup. System force-stop and powered-off device unsupported.
