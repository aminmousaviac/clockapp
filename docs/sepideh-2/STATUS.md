# Sepideh 2.0 | وضعیت زنده توسعه

آخرین ثبت: 2026-12-15. این فایل نقطه شروع هر چت جدید و مرجع وضعیت کار است. وضعیت واقعی را با HEAD، diff و CI تطبیق دهید.

- مخزن: aminmousaviac/clockapp
- شاخه یکپارچه توسعه: sepideh/v2.0.0
- مبنای قطعی سورس: v1.4.1 / 33e590ffeff9ba782af819cc7fd2b75ba297a665
- main با fast-forward بدون force از b9a5666 به کامیت دقیق v1.4.1 منتقل شد. شاخه sepideh/v1.4.0 همان مبناست؛ شاخه publish/sepideh-1.4.1-signed فقط توزیع APK است.
- وضعیت: A01 تا E02 دارای CI موفق و ادغام؛ E03 و Q01/Q02 در شاخه کاری؛ CI و پذیرش دستگاه باقی. بدون انتشار رسمی.
- پیشرفت: 25/28 دارای CI موفق (89.29%)؛ E03 دارای پیاده‌سازی بخش اصلی (26/28، 92.86%)؛ تأیید دقیق CI باقی.
- تصمیم قطعی مالک: UX ساده در همه بخش‌ها (حتی تغییر منطق کاربری)، امکانات جدید کامل، Focus حرفه‌ای، برنامه‌ریز جامع، ویجت‌های تقویم و شرعی بازطراحی بنیادی و جایگاه تنظیمات اصلاح شود، دستاورد اختیاری، راهنمای شناور غیرعملیاتی، اصلاح زمان ایران با تأیید، آفلاین بودن.

## ادامه دقیق از این نقطه

A01 تا B03 ادغام شدند. CIهای [A05 ترکیبی](https://github.com/aminmousaviac/clockapp/actions/runs/49608387752)، [B01](https://github.com/aminmousaviac/clockapp/actions/runs/49608250651)، [B02](https://github.com/aminmousaviac/clockapp/actions/runs/49609887287) و [B03](https://github.com/aminmousaviac/clockapp/actions/runs/49610991505) موفق بودند. شاخه یکپارچه با fast-forward بدون force به 105f4a62fbd5eac92c1fde7e3ce7759ceca0224c منتقل شد. B04: [شاخه کاری](https://github.com/aminmousaviac/clockapp/tree/sepideh/v2.0.0-b04-modules)، مستند B04_MODULE_UX.md در همان شاخه؛ نتیجه CI و diff بررسی و پس از موفقیت ادغام شود. B05: [مستند](B05_SPOTLIGHT_TOUR.md)، [شاخه کاری](https://github.com/aminmousaviac/clockapp/tree/sepideh/v2.0.0-b05-tour). راهنمای شناور هفت صفحه واقعی، ذخیره مرحله، ادامه/بازپخش، توقف هنگام زنگ یا ورود خارجی، راهنمای متنی و نکات زمینه‌ای حفظ شدند. B04 با CI موفق ادغام شد. B05: رفع خطای compile در 07de9fd؛ CI جدید 49621630176. C01: [مستند](C01_PLANNER_DATA.md)، شاخه sepideh/v2.0.0-c01-planner، Room v3 و مهاجرت تراکنشی رویداد، CRUD و صفحه‌بندی کارها/فهرست‌ها. پس از CI و بررسی، ادغام؛ C02 موتور تکرار/یادآوری، C03 رابط کارها/پروژه‌ها و ارتقای مقیاس رویداد، E02 پشتیبان کامل. فعلاً رابط قدیمی تقویم سقف 500 رویداد دارد. Focus هنوز موجود نیست و نباید در تور به صورت نمایشی اضافه شود؛ F02 و D04 و C03 متن و مرحله‌های مرتبط را تکمیل کنند. schema واقعی Room از artifact استخراج و ثبت شود؛ آزمون مهاجرت واقعی در Q01. C01/C02 مدل کامل برنامه‌ریز؛ W01/W02 بازطراحی ویجت؛ D04 آمار کامل و ساده؛ E02 پشتیبان کامل و رمزنگاری. R02–R05 و R07/R09 از نظر پذیرش دستگاه/خطا و کارهای تکمیلی هنوز باز هستند.

## 28-part checklist

| Part | Status | Deliverable |
|---|---|---|
| A01 | VERIFIED | Branch, documentation, inventory, version/CI contract |
| A02 | CI VERIFIED / runtime acceptance pending | Alarm journal recovery, transactional profile save |
| A03 | MERGED / CI VERIFIED; runtime acceptance pending | Time provider, Iran timezone, holidays |
| A04 | CI VERIFIED / runtime acceptance pending | Conflicts, challenge lifecycle, audio resilience |
| A05 | CI VERIFIED / merged; migration/schema acceptance pending | Storage architecture, migration, capacity |
| B01 | MERGED / CI VERIFIED; UX acceptance pending | Design system and all user journeys |
| B02 | MERGED / CI VERIFIED; UX acceptance pending | Today, navigation, search, quick actions |
| B03 | MERGED / CI VERIFIED; UX acceptance pending | Alarm creation, smart presets, ring UX |
| B04 | MERGED / CI VERIFIED; UX acceptance pending | Other existing modules and settings UX |
| B05 | MERGED / CI VERIFIED; UX acceptance pending | Floating feature tour and accessibility |
| C01 | MERGED / CI VERIFIED; migration/device acceptance pending | Planner data, tasks, events, lists |
| C02 | CORE MERGED / CI VERIFIED; full-alarm integration open | Recurrence, reminders and scheduling |
| C03 | CORE MERGED / CI VERIFIED; event scale and device acceptance open | Planner UI and views |
| C04 | MERGED / CI VERIFIED; Focus linkage F02 | Habits, goals and tracking |
| C05 | CORE MERGED / CI VERIFIED; bounded ICS subset and scale acceptance open | Search, archive, filters, ICS |
| F01 | CORE MERGED / CI VERIFIED; runtime acceptance open | Full focus session engine |
| F02 | CORE MERGED / CI VERIFIED; background audio and runtime acceptance open | Focus UX, history, audio, tasks and goals |
| W01 | CORE MERGED / CI VERIFIED; launcher and visual acceptance open | Visual redesign: clock/calendar/prayer widget gallery |
| W02 | CORE MERGED / CI VERIFIED; launcher, scale and actions acceptance open | New planner/focus widgets, per-instance settings and migration |
| D01 | CORE MERGED / CI VERIFIED; restore and runtime acceptance open | Event ledger and scoring |
| D02 | CORE MERGED / CI VERIFIED; cycle and runtime acceptance open | Missions |
| D03 | CORE MERGED / CI VERIFIED; notification and device acceptance open | Achievements, medals, streaks |
| D04 | CORE MERGED / CI VERIFIED; long-term history, timeline, scale and device acceptance open | Simplified analytics and reports |
| E01 | CORE MERGED / CI VERIFIED; device acceptance open | Prayer audio and other agreed extras |
| E02 | CORE MERGED / CI VERIFIED; device, cross-store and scale acceptance open | Complete backup and restoration |
| E03 | CORE IMPLEMENTED / CI pending; physical UX, battery and integration acceptance open | Integration, performance, UX review |
| Q01 | IN PROGRESS / cumulative verification and emulator configured | Regression, migration, security, test APK |
| Q02 | IN PROGRESS / version and owner signing preparation; physical acceptance open | Physical device/novice acceptance, signing, release |

Note: 5+5+5+2+2+4+3+2 = 28. Blueprint provides detailed gates and dependencies; this table summarizes the status only. Tentative internal milestones: after A alpha.1, after B alpha.2, after C/F alpha.3, after W alpha.4, after D beta.1, after E beta.2, after Q01 RC.1, after Q02 2.0.0. Verify versionCode monotonicity and sign/test strategy before builds.

## checkpoint format (append/update after each part)

- Date / part / state (TODO, IN PROGRESS, CODE COMPLETE, VERIFIED, BLOCKED, ACCEPTED)
- Branch / PR / commit link; exact source base or parent
- Completed work / changed files / decisions
- Tests run (command, result, CI link); not run and why
- UX acceptance and baseline regression checks
- Remaining risks / blockers / owner decisions needed
- Next precise action

## prompt for a new ChatGPT/Codex conversation

روی مخزن https://github.com/aminmousaviac/clockapp و شاخه sepideh/v2.0.0 ادامه توسعه سپیده ۲ را انجام بده. ابتدا AGENTS.md، docs/sepideh-2/STATUS.md، MASTER_BLUEPRINT.fa.md و BASELINE.md را در همان شاخه کامل بخوان و با HEAD و CI واقعی تطبیق بده. از اولین پارت ناتمام و آخرین checkpoint ادامه بده، نه از ابتدا؛ تغییرات انجام‌شده را تکرار نکن. سادگی UX در همه بخش‌ها، تکمیل واقعی امکانات، پایداری زنگ، آفلاین بودن، حفظ امضا و داده الزامی است. نتیجه و تست و مانده‌کار را در STATUS.md ثبت کن و بدون تأیید مالک انتشار رسمی انجام نده.

## B05 CI correction
CI 49621085109 failed compiling SpotlightTour.kt: Box scope hides BoxWithConstraints maxHeight. Capture cardMaxHeight before the inner Box. Retry required; no acceptance claimed.

## C01 CI correction
B05 corrected run 49621630176 succeeded and integration fast-forwarded to 07de9fd. C01 run 49622550807 compiled and ran JVM tests but lint reported ProduceStateDoesNotAssignValue. Replaced both calendar load producers with explicit state and LaunchedEffect. Re-run required; instrumentation still pending.

## C02 checkpoint
C01 corrected run 49624023795 passed; integration advanced to 480e4ce774f6c6db3c95579a4476632b513e9806. C02 branch sepideh/v2.0.0-c02-schedule, see C02_PLANNER_SCHEDULE.md. After CI, fix defects, preserve recurrence/notification rules and review full-alarm integration before claiming full C02 acceptance. C03 uses PlannerRepository and occurrenceRange; do not expose unsupported FULL_ALARM or claim all reminders deliver on Android. E02 full task backup pending.

## C03 checkpoint
C02 corrected backup version test at ed0ba1a2fbf80d9ab03e42dbffc5d9f77f2f29e2. C03 branch sepideh/v2.0.0-c03-planner-ui. See [C03_PLANNER_UI.md](C03_PLANNER_UI.md). Verify C02 and C03 CI before integration. Actual task/list editor, bounded views, occurrence actions/history, calendar day/week, Today and notification deep links. C04 habits/goals, C05 advanced search/filter/ICS/bulk; E02 task backup. Do not mark C02 full alarm or C03 legacy event scale complete; no device/novice acceptance yet.

C02 corrected CI 49628584648 succeeded; integration moved without force to ed0ba1a2fbf80d9ab03e42dbffc5d9f77f2f29e2. C03 first run 49630026211 started; follow branch HEAD for latest run. C03 PR #10.

C03 first run 49630026211 failed KSP parsing TaskBrowser.kt occurrence pagination arguments. Explicit named boolean expressions applied; rerun required.

## C04 checkpoint
C04 branch sepideh/v2.0.0-c04-habits based on C03 corrected 80b7453b5d06ef11bb7c2b8be96a05710bf92711. See [C04_HABITS.md](C04_HABITS.md). Room v5, count/time daily/weekly/monthly goals, selected days, manual and explicit completed-task contributions, rest, archive and recent history. Focus contribution API only until F02; D01 later activity ledger; E02 full backup. Check C03/C04 CI and fix before integration. C02 full alarm and C03 legacy event scale remain open; no device acceptance.

## C05 checkpoint
C03 corrected CI 49630391731 succeeded; integration fast-forwarded to 80b7453b5d06ef11bb7c2b8be96a05710bf92711. C05 based on C04 bfa64f86e99e007ff6520124b2a495cd068d9d6b. Branch sepideh/v2.0.0-c05-search-ics; see C05_SEARCH_ICS.md. Verify C04/C05 CI before integration. Search title/notes/tag/checklist/list, global ordering and filters, bounded selection and atomic bulk changes, event search, ICS preview and disabled import. Unsupported conversion explicitly reported; no full backup, full-screen alarms, multi-day calendar or full-scale event support claim. Next F01 focus engine, then F02 UI/goal linkage; E02 full backup, E03/Q01 performance and device acceptance.

## F01 checkpoint
C04 and C05 CI successful, integration fast-forwarded to db9a1ec0df42fa76432133c13096440cc298b735. F01 branch sepideh/v2.0.0-f01-focus-engine; see [F01_FOCUS_ENGINE.md](F01_FOCUS_ENGINE.md). Pure monotonic state machine, presets, Room v6 single active slot and history, elapsed alarm boundary, silent notification, wake priority hook. CI and runtime tests pending. F02 must connect actual UI, user-selected audio, direct notification entry, history edit/delete, task/project/habit records and health warning. No placeholder Focus entry. E02 backup and D01 ledger pending.

## F02 checkpoint
F01 CI 49635532463 passed and integration fast-forwarded to ad2d6d5c3cfc767f41d18fb71216a1e591b25bd2. F02 branch sepideh/v2.0.0-f02-focus-studio; see [F02_FOCUS_STUDIO.md](F02_FOCUS_STUDIO.md). Real Focus UI, navigation, presets, history edit/delete/CSV, reports, explicit task/project/goal links and atomic completion-day goal credit, foreground local audio priority. CI and real device verification pending. Audio in background and closed-screen audible boundary remain open; no guarantee of exact delivery. W01 next after CI check; W02 real focus widget; D01 ledger, E02 full backup, E03/Q01 integration. Do not mark prior open gates accepted.

## W01 checkpoint
F02 CI 49638216936 succeeded and integration advanced to acac9176050ccc2bb8e50527d4b3f13e3c25eb33. W01 branch sepideh/v2.0.0-w01-widget-design; see [W01_WIDGET_DESIGN.md](W01_WIDGET_DESIGN.md). Three opt-in Studio layouts, gallery and four visual themes, old snapshots remain Classic, control visibility by actual size and font scale, calendar day markers and prayer time hierarchy. CI and device visual checks pending. W02 new planner/focus widgets, independent prayer calculation, action/migration and launcher checks. No release or claim of physical acceptance.

## W02 checkpoint
W01 CI 49640151075 succeeded; integration fast-forwarded to 99cd59963ace48ed73efa93e45aa6454053445c2. W02 branch sepideh/v2.0.0-w02-widget-actions; see W02_WIDGET_ACTIONS.md. Five dashboard modes, full independent prayer snapshot, native previews and manager/copy/templates, bounded data reads, focus commands and host ID restore handling. CI and device tests pending; task/goal editing opens app, countdown civil days only, launcher touch/resize/restore and query scale unverified. Next D01 ledger, not scoring before reliable events. No official release.

## D01 checkpoint
W02 initial run 49642537814 failed Kotlin pagination parser; fix 9ba8a7a4ff1f1952e46f0d8c815faf6f90fa6c73; run 49643121911 failed companion data reference, fixed 92306bc5ff05c29b89c34e86197d96a6b2cdcb52; run 49643538597 pending at checkpoint. D01 based on corrected W02, separate branch sepideh/v2.0.0-d01-activity-ledger. See D01_ACTIVITY_LEDGER.md. Room v7, idempotent event+XP, opt-in and summary, transactional task/focus/manual habit hooks, asynchronous confirmed-wake evidence. No historical XP. Mission/levels D02/D03; complete backup/import E02. Do not fast-forward until exact CI verified. No official release.

## D02 checkpoint
W02 corrected CI 49643538597 passed; integration advanced to 92306bc5ff05c29b89c34e86197d96a6b2cdcb52. D01 CI 49644324193 passed; integration advanced to b089d8c9f4e333aecedf3045a7b3d69427555aee. D02 branch sepideh/v2.0.0-d02-missions. See D02_MISSIONS.md. Five opt-in categories and daily/weekly/monthly choices, immutable period zone/bounds/target, scheduled weekdays and rest dates, decline, actual source ledger queries, current board/history and Today entry. Habit mission is percent of manual practice days, not percent of actual quantity goal. Mission completion no extra XP yet. CI and device tests pending, E02 full backup, D03 achievements/levels/notifications next. No official release.

## D03 checkpoint
D02 CI 49647532290 succeeded and integration advanced without force to 3ffa92171f34e5a2fa9ac5bb76eb6b8ce4b119fc. D03 branch sepideh/v2.0.0-d03-achievements, [PR #19](https://github.com/aminmousaviac/clockapp/pull/19); see [D03_ACHIEVEMENTS.md](D03_ACHIEVEMENTS.md). Derived v1 18 medals and level from active D01 ledger, flexible 3-day weeks, personal records, compact bilingual progress UI, optional silent deduplicated local alerts on main UI refresh. No new schema or XP. Five JVM tests and one Room instrumentation test authored, CI and physical acceptance pending; notification restore markers E02, schedule integration and scale open. Verify exact D03 CI before fast-forward. Next D04 after verification; no release.

## D04 checkpoint
D04 branch sepideh/v2.0.0-d04-analytics, [PR #20](https://github.com/aminmousaviac/clockapp/pull/20), based on D03 3f86be797dde9a3aff8548149d29d564e2164924. D03 CI 49649918395 pending at initial checkpoint. See [D04_ANALYTICS.md](D04_ANALYTICS.md). Unified independent reports on actual source data, 7/30/90 completed days and equal previous period, existing detailed wake report preserved, bounded trend, searchable paged task/focus/habit details and aggregate CSV. Four JVM tests and one Room instrumentation test authored; CI/real device pending. Long-term wake history and unified timeline/deletion still open; do not claim full acceptance. Verify both exact CI runs before integration, then E01. No official release.

## E01 checkpoint
Stacked branch sepideh/v2.0.0-e01-extras based on D04 6f8b3de899b8243c011c72d5d9aa90e0b153dd5f; user approved continuing while prior tests run. [E01_EXTRAS.md](E01_EXTRAS.md). Optional local adhan service, alarm preemption, countdown CRUD, quiet daily bedtime, launcher shortcuts and Today/search entries. Five JVM tests authored; CI and physical acceptance pending. E02 next; verify exact D03/D04/E01 CI before integration. No release.

## E02 checkpoint
E01 original CI 49652596417 failed MissingTranslation lint; corrected E01 57b6adaf903f10fbefce3c4755cc7c9354761cd7, rerun 49654374363. E02 stacked branch sepideh/v2.0.0-e02-backup; [E02_BACKUP.md](E02_BACKUP.md). V4 optional encryption, explicit selection and preview, atomic validated Room library merge, inert history archive, extras, old v1–3 decode, safe core receipt. Four JVM and three instrumentation tests authored; CI/device acceptance pending. See limitations in document; E03 next. No release.

## E03 checkpoint
E02 CI 49656098354 passed; integration advanced to d9362976b9839931c2897e538696e4ceb874d8a1. E03 branch sepideh/v2.0.0-e03-integration; see [E03_INTEGRATION.md](E03_INTEGRATION.md). Today preferences and bounded reads, lifecycle-aware UI ticks, dashboard snapshot reuse, reward scan coalescing, indexed report and paged timeline, streaming CSV, same-origin history dedup, safer portable media/JSON, restore UX and missing mission source recovery. First CI cancelled; second 49727591355 failed positional KSP comparison, corrected in final checkpoint. Five JVM and one instrumentation test authored. Verify exact final CI, then integrate and proceed Q01; device/performance/release gates remain open. No release.

## Q01/Q02 checkpoint
User requested combined QA and signed APK. Branch sepideh/v2.0.0-q01-q02; versionName 2.0.0, versionCode 24, unchanged package/signature pin and offline contract. See [Q01_Q02_ACCEPTANCE.md](Q01_Q02_ACCEPTANCE.md). Exact CI, owner-local signing and physical upgrade checks must be verified separately; no official release.
