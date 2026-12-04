# Clock App 1.0.0 device acceptance
This is a test candidate. Keep the system clock as a backup until all critical tests pass. Do not rely on an unverified overnight alarm.
1. Install the APK from the repository Releases test prerelease (or Actions artifact ZIP). Allow installation from this source temporarily; disable afterward. App ID ir.clockapp. Android 8+.
2. Setup: language Persian/English, exact alarms, notifications, full-screen permission, Samsung battery restrictions, alarm stream volume. Run 15-second test with screen locked.
3. Regular alarm: set 2 minutes ahead, lock screen, dismiss, repeat with Snooze and app swiped away. Test selected weekday and cancellation. Check vibration and ramp.
4. Music: grant audio permission, select 50 or more songs, default first 60 seconds, override one clip, preview, attach to alarm; try shuffle and missing-file fallback.
5. Smart profile: target 10 minutes ahead, before/after 5 min, count 5, gap 1–3 min; inspect preview. Confirm awake and verify remainder cancelled only for that session. Test wake-check escalation and next-day schedule.
6. Challenges: math, memory, puzzle, steps, typing, QR; practice first. Print PDF and activate QR, reject wrong QR, verify emergency stop. Test camera and motion permissions.
7. Clock: widget resize and settings, time/date formats, seconds, desk mode, world clock, timer while locked, stopwatch laps/background.
8. Insights: verify recorded events, CSV export; backup JSON, import disabled copies, QR reactivation and playlist relinking.
9. Critical reliability: controlled daytime reboot tests before/after unlock; overnight screen-off/Doze test with independent system backup alarm; test missing audio, volume and notification settings. Force-stop and powered-off device are not supported.
10. Feedback: record device model, Android/One UI version, APK release tag, exact steps, expected/actual result and screenshots if safe. Never include personal QR tokens or backup files in public reports.
Signing: test APK uses debug key (cached in CI, may expire). This is not a permanent production signing solution. Preserve settings JSON before reinstall/update; a different signature requires uninstall and may lose app-local data. Permanent release signing requires a securely held key.
