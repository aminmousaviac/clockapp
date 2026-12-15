# Sepideh 2.0 | وضعیت زنده توسعه

آخرین ثبت: 2026-12-15. این فایل نقطه شروع هر چت جدید و مرجع وضعیت کار است. وضعیت واقعی را با HEAD، diff و CI تطبیق دهید.

- مخزن: aminmousaviac/clockapp
- شاخه یکپارچه توسعه: sepideh/v2.0.0
- مبنای قطعی سورس: v1.4.1 / 33e590ffeff9ba782af819cc7fd2b75ba297a665
- main با fast-forward بدون force از b9a5666 به کامیت دقیق v1.4.1 منتقل شد. شاخه sepideh/v1.4.0 همان مبناست؛ شاخه publish/sepideh-1.4.1-signed فقط توزیع APK است.
- وضعیت: A01 زیرساخت و مستندات تکمیل (CODE COMPLETE)، تأیید CI تازه در انتظار بررسی. هیچ تغییر کد اپ یا انتشار رسمی انجام نشده است.
- پیشرفت: 1/28 پارت از نظر تحویل زیرساخت؛ 0/28 از نظر پذیرش CI تازه.
- تصمیم قطعی مالک: UX ساده در همه بخش‌ها (حتی تغییر منطق کاربری)، امکانات جدید کامل، Focus حرفه‌ای، برنامه‌ریز جامع، ویجت‌های تقویم و شرعی بازطراحی بنیادی و جایگاه تنظیمات اصلاح شود، دستاورد اختیاری، راهنمای شناور غیرعملیاتی، اصلاح زمان ایران با تأیید، آفلاین بودن.

## ادامه دقیق از این نقطه

A01: مرجع اجرایی [A01_FOUNDATION.md](A01_FOUNDATION.md). ابتدا وضعیت CI شاخه sepideh/v2.0.0 را برای آخرین HEAD اصلاح‌شده A01 (نه اجرای قدیمی 49594010506) بررسی و نتیجه واقعی ثبت کنید؛ در صورت شکست رفع کنید. سپس A02: بررسی AlarmStorage و AlarmEngine و ذخیره پروفایل/چالش، طراحی بازیابی آخرین نسخه معتبر و تراکنش قابل بازگشت بدون حذف داده، تست خرابی و بازیابی، حفظ Direct Boot و زمان‌بندی. R01 بسته از نظر fast-forward؛ R02–R12 باز.

## 28-part checklist

| Part | Status | Deliverable |
|---|---|---|
| A01 | CODE COMPLETE / CI pending | Branch, documentation, inventory, version/CI contract |
| A02 | TODO | Alarm journal recovery, transactional profile save |
| A03 | TODO | Time provider, Iran timezone, holidays |
| A04 | TODO | Conflicts, challenge lifecycle, audio resilience |
| A05 | TODO | Storage architecture, migration, capacity |
| B01 | TODO | Design system and all user journeys |
| B02 | TODO | Today, navigation, search, quick actions |
| B03 | TODO | Alarm creation, smart presets, ring UX |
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
