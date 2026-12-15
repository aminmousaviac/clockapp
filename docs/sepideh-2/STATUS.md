# Sepideh 2.0 | وضعیت زنده توسعه

آخرین ثبت: 2026-12-15. این فایل نقطه شروع هر چت جدید و مرجع وضعیت کار است. وضعیت واقعی را با HEAD، diff و CI تطبیق دهید.

- مخزن: aminmousaviac/clockapp
- شاخه یکپارچه توسعه: sepideh/v2.0.0
- مبنای قطعی سورس: v1.4.1 / 33e590ffeff9ba782af819cc7fd2b75ba297a665
- main با fast-forward بدون force از b9a5666 به کامیت دقیق v1.4.1 منتقل شد. شاخه sepideh/v1.4.0 همان مبناست؛ شاخه publish/sepideh-1.4.1-signed فقط توزیع APK است.
- وضعیت: A01 تأیید کامل؛ A02/A04 در CI ترکیبی 49604216208 موفق، A03 در CI 49605535332 موفق و PR #1 ادغام شد. پذیرش واقعی خرابی حافظه/Direct Boot/دستگاه به Q01/Q02 منتقل شده است. A05 در CI 49606831711 موفق شد و با حفظ تغییرات A03 ادغام می‌شود؛ B01 روی PR #3 پیاده‌سازی و CI 49608250651 در حال اجراست. انتشار رسمی انجام نشده است.
- پیشرفت: 5/28 پارت دارای پیاده‌سازی و CI موفق (17.86%)؛ B01 دارای پیاده‌سازی در شاخه کاری؛ 1/28 تأیید کامل.
- تصمیم قطعی مالک: UX ساده در همه بخش‌ها (حتی تغییر منطق کاربری)، امکانات جدید کامل، Focus حرفه‌ای، برنامه‌ریز جامع، ویجت‌های تقویم و شرعی بازطراحی بنیادی و جایگاه تنظیمات اصلاح شود، دستاورد اختیاری، راهنمای شناور غیرعملیاتی، اصلاح زمان ایران با تأیید، آفلاین بودن.

## ادامه دقیق از این نقطه

A01 تکمیل شد. A02/A04: [CI موفق](https://github.com/aminmousaviac/clockapp/actions/runs/49604216208)، [A02](A02_ALARM_RELIABILITY.md)، [A04](A04_RING_RESILIENCE.md). A03: [CI موفق](https://github.com/aminmousaviac/clockapp/actions/runs/49605535332)، [PR #1 ادغام‌شده](https://github.com/aminmousaviac/clockapp/pull/1)، [مستند](A03_TIME_POLICY.md). A05: [PR #2](https://github.com/aminmousaviac/clockapp/pull/2)، [مستند شاخه کاری](https://github.com/aminmousaviac/clockapp/blob/sepideh/v2.0.0-a05-data/docs/sepideh-2/A05_DATA_FOUNDATION.md)، [CI](https://github.com/aminmousaviac/clockapp/actions/runs/49606831711). CI A05 موفق؛ ادغام با حفظ تغییرات A03 در همین کامیت انجام می‌شود. schema واقعی Room از artifact استخراج و ثبت شود؛ آزمون واقعی مهاجرت و ظرفیت در Q01. C01 مالک مهاجرت کامل تقویم و مدل برنامه‌ریز است. B01: [PR #3](https://github.com/aminmousaviac/clockapp/pull/3)، [سند طراحی](https://github.com/aminmousaviac/clockapp/blob/sepideh/v2.0.0-b01-design/docs/sepideh-2/B01_DESIGN_SYSTEM.md)، [CI](https://github.com/aminmousaviac/clockapp/actions/runs/49608250651). قبل از ادغام B01، CI را بررسی و تغییرات مشترک workflow/status را با A05 سازگار کنید. B02 در شاخه sepideh/v2.0.0-b02-today: [مستند](B02_TODAY_NAVIGATION.md)، صفحه امروز، پنج مقصد، جست‌وجو و دسترسی سریع واقعی؛ شامل هر دو مبنای A05/B01. CI و ادغام پس از بررسی. B03 در شاخه sepideh/v2.0.0-b03-alarms: [مستند](B03_ALARM_UX.md)، سه هدف ساده، الگوهای دقیق، پیش‌نمایش موتور مشترک، کنترل‌های پیشرفته و متن‌های روشن اجرا/ذخیره. CI و پذیرش دستگاه باقی؛ B04 بازطراحی سایر امکانات. B01 CI موفق؛ B02 و CI ترکیبی A05 در زمان شروع B03 هنوز جاری بودند. R02–R05 و R07/R09 از نظر پذیرش دستگاه/خطا و کارهای تکمیلی هنوز باز هستند.

## 28-part checklist

| Part | Status | Deliverable |
|---|---|---|
| A01 | VERIFIED | Branch, documentation, inventory, version/CI contract |
| A02 | CI VERIFIED / runtime acceptance pending | Alarm journal recovery, transactional profile save |
| A03 | MERGED / CI VERIFIED; runtime acceptance pending | Time provider, Iran timezone, holidays |
| A04 | CI VERIFIED / runtime acceptance pending | Conflicts, challenge lifecycle, audio resilience |
| A05 | CI VERIFIED / merged; migration/schema acceptance pending | Storage architecture, migration, capacity |
| B01 | IMPLEMENTED ON TASK BRANCH / CI pending | Design system and all user journeys |
| B02 | IMPLEMENTED ON TASK BRANCH / CI pending | Today, navigation, search, quick actions |
| B03 | IMPLEMENTED ON TASK BRANCH / CI pending | Alarm creation, smart presets, ring UX |
| B04 | TODO | Other existing modules and settings UX |
| B05 | TODO | Floating feature tour and accessibility |
| C01 | TODO | Planner data, tasks, events, lists |
| C02 | TODO | Recurrence, reminders and scheduling |
| C03 | TODO | Planner UI and views |
| C04 | TODO | Habits, goals and tracking |
| C05 | TODO | Search, archive, filters, ICS |
| F01 | TODO | Full focus session engine |
| F02 | TODO | Focus UX, history, audio, tasks and goals |
| W01 | TODO | Visual redesign: clock/calendar/prayer widget gallery |
| W02 | TODO | New planner/focus widgets, per-instance settings and migration |
| D01 | TODO | Event ledger and scoring |
| D02 | TODO | Missions |
| D03 | TODO | Achievements, medals, streaks |
| D04 | TODO | Simplified analytics and reports |
| E01 | TODO | Prayer audio and other agreed extras |
| E02 | TODO | Complete backup and restoration |
| E03 | TODO | Integration, performance, UX review |
| Q01 | TODO | Regression, migration, security, test APK |
| Q02 | TODO | Physical device/novice acceptance, signing, release |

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
