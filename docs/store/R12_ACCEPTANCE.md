# R12 — Myket submission gates, 1.2.1
Verified source commit 06bfeed423dc22086c3df0d987590b58b56a2ce4, run 47483895523.
PASS: unit tests, lintDebug, debug APK verification, unsigned release build, package ir.clockapp/versionCode 20/versionName 1.2.1, absence of INTERNET permission, signing verifier mock rejection tests.
NOT RUN: physical acceptance, permanent signing, real upgrade, store review. Do not equate unit tests with these gates.

## Device acceptance (use a spare alarm until reliability is established)
- Back up existing test app before changing APK. Existing debug fingerprints differ; 1.2.1 CI test signer SHA256 afcfef423c7d384381cb38d568206ddba94db166b4b077f75f3c3da5fc8a58cd. Never promise direct upgrade from v1.2.0 debug.
- Samsung: enable three-button navigation. Alarm > sound > new playlist > select six tracks > scroll to bottom; Continue button must be entirely above Android navigation. Test single song, search, clip editor, review and save, both gesture and three-button navigation, keyboard open/closed, large fonts and landscape.
- Select and configure challenges, including 5×5 memory, typing and QR. All actions visible or scroll-reachable. See docs/P04_UI_ACCEPTANCE.md.
- Save regular alarms today/tomorrow, repeating alarm, smart window spanning midnight and disabled alarm. Countdown matches first actual slot; target separate; no popup for disabled/failed schedule. Check other earlier alarms.
- Verify locked screen, reboot before unlock, overnight alarm, music fallback, snooze, challenge gate, wake-check confirmation and emergency stop. Test permissions disabled and restored.
- Verify analog/digital widgets, resize, time/date, multiple instances, backup/restore (disabled copies), language and themes.
- Owner: generate original production key on trusted device using scripts/init-release-key.sh; back it up, commit only public pin; scripts/build-release.sh builds verified non-debuggable APK. Follow docs/R11_SIGNING.md. Do not submit a debug/unsigned APK.
- Verify update from first official signed baseline to a higher versionCode using same certificate; preserve alarms, data and settings. Do not uninstall in the upgrade test.
- Capture actual screenshots from final signed app, no personal music titles/QR tokens/notifications. Suggested sequence in docs/MYKET_RELEASE.md. Retrieve original approved blue logo; don't claim 512px source is available unless verified.
- Enter actual support contact, review current asset constraints and agreement in https://developer.myket.ir/. Public docs URL could not be fully fetched on 2026-12-05; no unverified sizes or approval time claims.
- Paste Persian/English listing and permission explanations. Privacy link is version-pinned public source; if repo becomes private, publish an independent public policy URL first.
- Submit only after all gates pass, review store response, then publish manually.

## Status
Materials prepared. Permanent key, real-device tests, final screenshots and store account submission are owner-dependent and remain open.
