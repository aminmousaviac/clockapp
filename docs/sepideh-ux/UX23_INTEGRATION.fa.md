# UX23 — یکپارچه‌سازی و قرارداد اجرای طراحی
فقط طراحی. مبنا UX01–22، AGENTS.md، MainActivity (state holder، intentها و onResume/onStop)، NAVIGATION_MAP، P01–P37، CI و Q01_Q02_ACCEPTANCE. اسناد مادر MASTER_UX_BLUEPRINT.fa.md و IMPLEMENTATION_ROADMAP.md مرجع اجرای مشروط هستند.
## اولویت‌ها و حل تعارض
۱ امنیت، داده، آفلاین و عملکرد واقعی زنگ مقدم بر ظاهر و سرعت توسعه. ۲ سورس/تست و مدل واقعی بر عدد یا فرض مثال طراحی مقدم؛ هر اختلاف ثبت و سند قبل تغییر اصلاح شود. ۳ قرارداد UX02 ناوبری، UX03 tokens، UX04 copy، UX21/22 مشترک؛ هر پارت module owner و context. ۴ هیچ redesign engine یا schema، مگر ضرورت مستقل تاییدشده و migration test. ۵ ذخیره فوری موجود (پوسته، زبان، رفتار، پیشرفت) در برابر draft (زنگ/فرم/ویجت/بازیابی) برچسب صریح؛ library مستقل cancel نمی‌شود. 
## cross-module contracts
Today/Alarm → nextAt/snoozeAt/hidden/health actual؛ هیچ خوانش پیش‌بینی به عنوان delivery. Calendar/Planner → تاریخ و occurrence stable key؛ Focus/Habit/XP → source and dedup، completed definition vs occurrence، no synthetic credit؛ Reports → source snapshot/partial و window متفاوت؛ Prayer/Widget → setting independent و no change reminders؛ Backup → receipt و disabled imports/QR/relink؛ Search/Guide → route only و no implicit execution؛ Ring precedence → pause preview/tour/focus audio، no blocking. 
|گلوگاه|تصمیم|
|---|---|
|۵ تب و مسیرهای قبلی|root IDs و aliases ثابت؛ تغییر parent منطقی contextual origin، intent priority و consume once تست شود|
|۲۴ پوسته و ۳۶ preset|حفظ، Dawn opt-in proposal؛ افزودن preset رسمی پس از بررسی codec و تصویب|
|مرکز تمرکز|جلسه واحد، sound foreground-only؛ هیچ وعده background audio|
|ویجت|۴ provider و ۵ dashboard type، ۱۳ طرح gallery؛ template ≠ installed، preview native|
|نسخه|2.0.0/24 در design branch unchanged؛ 2.1.0 و code>24 (پیشنهاد25 فقط پس از بررسی نسخه توزیع‌شده) در release candidate پس از gate|
|قابلیت‌های باز 2.0|full-screen task reminder، foreground sound، caps، cross-store rollback، mission historical remap، unified timeline/deletion، native Persian countdown picker؛ حذف/ادعای تکمیل ممنوع، هر گسترش نیاز تصمیم مستقل|
## نقشه اجرای یکپارچه
گروه‌های I0–I6 در roadmap؛ shared adapter برای theme/typography/navigation/format/state، pilot Today/Alarm پیش از rollout؛ اجرای vertical slice با تست و diff، نه big bang. reuse existing state/engine؛ هیچ fake button/preview. در code phase هر کنترل mapping source/handler و P-ID، test ID و actual outcome ثبت؛ تمام stringهای صفحه FA/EN کامل و review. برای cross-module smoke سناریو S1–S8 در acceptance. 
## CI و checkpoint
ci.yml فعلی branch allowlist شامل 2.1 UX نیست، device-regression فقط q01-q02؛ پس از approval در I0 افزودن branch candidate/task pattern محدود و device gate برای candidate با بررسی workflow security، workflow_dispatch مجاز برای QA؛ official-release untouched. بدون private key. baseline tests در exact base و candidate با ابزار Java17/Gradle8.9/SDK35، failure triage قبل ادامه حساس. STATUS per checkpoint exact SHA از git history، actual test command/result/run link، blocker و next. CI green≠physical. 
## پذیرش
IN01 route/extras/cold-warm/back/dirty; IN02 cross-module S1–S8; IN03 P01–37 mapping و no feature removed; IN04 data/schema/ID/manifest invariant; IN05 locale/theme/preview separation; IN06 CI branch+emulator gate actual; IN07 performance baseline/after no new background; IN08 version/signing/offline release controls; IN09 master+roadmap+handoff coherent and source discrepancies logged. هیچ runtime/workflow تغییر نکرده؛ آزمون‌ها اجرا نشده‌اند. 
