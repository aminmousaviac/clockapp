## بازبینی رابط کاربری سپیده در ۱۷ دسامبر ۲۰۲۶

اصلاح رنگ کارت زنگ‌ها، پنل بیشتر، تنظیمات، خلاصه گزارش‌ها و حاشیهٔ پویا در سورس محلی اعمال شد. آزمون تعاملی دستگاه و تأیید نهایی مالک باز است. گزارش آزمون و دستور ادغام در ریشهٔ پروژه قرار دارند.

---

## گزارش تحویل پیشین

# وضعیت سپیده ۲.۱.۰
شاخه طراحی: sepideh/v2.1.0-ux؛ مبنا 654e73bbc8125dde141eda9e82f67e1ee9895d1e.
UX01: STRUCTURAL AUDIT COMPLETE — مرور ساختاری ۸۵ فایل feature، رجیستر شواهد A01–A33 (A01–11 در UX_AUDIT و A12–33 در UX01_AUDIT.fa.md)، قراردادهای P01–P37، شمارش ۹۲ فایل تست، معیار و ریسک ثبت شد. این وضعیت فقط برای ممیزی ساختاری است؛ بررسی خط‌به‌خط همه موتور/تست و پذیرش فیزیکی انجام نشده. جزئیات کنترل و state هر ماژول پیش از طراحی پارت مربوط و آزمون واقعی در UX24 تکمیل شود.
UX02: DESIGN COMPLETE / pending integrated approval — معماری پنج مقصد، مالک/میانبر همه خانواده‌ها، نگاشت route و alias، Back/state/intent، جستجو، وایرفریم معنایی و N01–N15 ثبت شد. مستندات [معماری](INFORMATION_ARCHITECTURE.md)، [نقشه](NAVIGATION_MAP.md)، [پارت UX02](UX02_INFORMATION_ARCHITECTURE.fa.md). تست‌های مرتبط خوانده شدند ولی اجرا نشدند. هیچ تغییر runtime.
UX03: DESIGN COMPLETE / pending integrated approval — هویت Quiet Dawn، دو پالت مرجع با محاسبه کنتراست، نقش‌های معنایی، تایپوگرافی، grid، کامپوننت‌ها، حالت‌ها و DS01–DS12 ثبت شد. 24 پوسته/36 preset قبلی، custom و تنظیم مستقل ویجت/زنگ حفظ؛ preset جدید صرفاً پیشنهاد. [سیستم طراحی](DESIGN_SYSTEM.md)، [پارت UX03](UX03_DESIGN_SYSTEM.fa.md). شش تست طراحی خوانده شدند ولی اجرا نشدند؛ هیچ تغییر runtime.
UX04: DESIGN COMPLETE / pending integrated approval — واژه‌نامه دوزبانه، لحن محصول، فرمت اعداد/تاریخ/زمان و Bidi، 47 مورد اصلاح مستند متن واقعی، پیام ایمنی و اعلان، قرارداد حفظ داده و PL01–PL15 ثبت شد. [زبان محصول](PRODUCT_LANGUAGE.fa.md)، [پارت UX04](UX04_PRODUCT_LANGUAGE.fa.md). ترجمه خط‌به‌خط هنگام اجرای هر ماژول تکمیل شود؛ تست قالب‌بندی خوانده شد ولی اجرا نشد.
UX05: DESIGN COMPLETE / pending integrated approval — [امروز](UX05_TODAY.fa.md): ترتیب اطلاعات، وضعیت واقعی زنگ، میانبر، ترجیح‌ها و T01–T10.
UX06: DESIGN COMPLETE / pending integrated approval — [زنگ‌ها](UX06_ALARMS.fa.md): editor سه تصمیم، همه فیلدهای موجود، مدیریت گروهی/پروفایل، صدای مستقل، gate ذخیره و A06-01–12.
UX07: DESIGN COMPLETE / pending integrated approval — [بیدارباش هوشمند](UX07_SMART_WAKE.fa.md): preset واقعی 3/5/7، timeline، custom و check، SW01–12.
UX08: DESIGN COMPLETE / pending integrated approval — [چالش‌ها و رینگ](UX08_CHALLENGES_RING.fa.md): 6 چالش، 3 mode، 6 QR mode، تمرین، appearance، emergency و CH01–13.
از این checkpoint پارت‌های مرتبط به صورت گروهی طراحی می‌شوند (درخواست مالک)، با حفظ سند و معیار مستقل برای هر پارت. UX05–08 در این نوبت تکمیل طراحی؛ تست‌ها شناسایی شدند، اجرا نشدند. هیچ runtime تغییر نکرده.
UX09: DESIGN COMPLETE / pending integrated approval — [ساعت و ابزار زمان](UX09_CLOCK_TIME_TOOLS.fa.md): ساعت/شخصی‌سازی، تایمر مستقل، کرنومتر/بایگانی، شهرها و تبدیل زمان؛ CT01–12.
UX10: DESIGN COMPLETE / pending integrated approval — [تقویم و شمارش](UX10_CALENDAR_EVENTS_COUNTDOWN.fa.md): پنج نما، رویداد/تکرار، یادآوری، زنگ تاریخ‌دار، ICS و countdown؛ CA01–12.
UX11: DESIGN COMPLETE / pending integrated approval — [کارها و پروژه‌ها](UX11_TASKS_PROJECTS.fa.md): ثبت سریع، 9 نما، تکرار/رخداد، چک‌لیست، فهرست، جستجو/گروهی؛ TP01–13.
UX12: DESIGN COMPLETE / pending integrated approval — [عادت‌ها](UX12_HABITS_GOALS.fa.md): هدف تعدادی/زمانی، دوره، روز استراحت، ثبت و پیوند منابع؛ HG01–12.
UX13: DESIGN COMPLETE / pending integrated approval — [تمرکز](UX13_FOCUS.fa.md): جلسه واحد، 5 الگوی آماده، چرخه دلخواه، وضعیت‌ها، اولویت زنگ، صوت فقط صفحه visible، تاریخچه/گزارش؛ FO01–14.
UX09–13 در این نوبت تکمیل طراحی؛ 63 معیار پذیرش جدید، تست‌ها شناسایی شدند ولی اجرا نشدند. هیچ runtime تغییر نکرده.
UX14: DESIGN COMPLETE / pending integrated approval — [پیشرفت و مدال](UX14_PROGRESS_ACHIEVEMENTS.fa.md): سطح و XP واقعی، 18 مدال، 5 مأموریت، رکوردها و opt-in؛ PR01–14.
UX15: DESIGN COMPLETE / pending integrated approval — [گزارش‌ها](UX15_REPORTS.fa.md): خلاصه چهار منبع، جزئیات بیداری، نمودار/فیلتر/تاریخچه و CSV، داده ناموجود؛ RP01–12.
UX16: DESIGN COMPLETE / pending integrated approval — [شرعی و خواب](UX16_PRAYER_BEDTIME.fa.md): 9 وقت، 7 روش، محاسبه و یادآوری مستقل، اذان، جدول و خواب؛ PT01–13.
UX17: DESIGN COMPLETE / pending integrated approval — [ویجت‌ها](UX17_WIDGETS.fa.md): 4 provider، 13 طرح gallery، 5 نوع dashboard، preview native، pin و template، حریم و ID؛ WG01–15.
UX14–17 در این نوبت تکمیل طراحی؛ 54 معیار پذیرش جدید؛ تست‌ها شناسایی شدند ولی اجرا نشدند. هیچ runtime تغییر نکرده.
UX18: DESIGN COMPLETE / pending integrated approval — [تنظیمات و شخصی‌سازی](UX18_SETTINGS_PERSONALIZATION.fa.md): معماری تنظیمات، پوسته، سلامت، زمان ایران، ظاهر زنگ و کتابخانه موسیقی؛ ST01–14.
UX19: DESIGN COMPLETE / pending integrated approval — [پشتیبان و انتقال](UX19_BACKUP_TRANSFER.fa.md): انتخاب بخش، رمز، review، نتیجه جزئی، receipt و بازیابی گوشی جدید؛ BK01–15.
UX20: DESIGN COMPLETE / pending integrated approval — [شروع و راهنما](UX20_ONBOARDING_GUIDE.fa.md): شروع اختیاری، 7 مرحله tour واقعی، راهنمای مرجع، upgrade و release copy مشروط؛ ON01–12.
UX18–20 در این نوبت تکمیل طراحی؛ 41 معیار پذیرش جدید؛ تست‌ها شناسایی شدند ولی اجرا نشدند. هیچ runtime تغییر نکرده.
UX21: DESIGN COMPLETE / pending integrated approval — [حرکت](UX21_MOTION.fa.md): motion tokens و reduce motion، alarm preemption و feedback؛ MO01–08.
UX22: DESIGN COMPLETE / pending integrated approval — [دسترس‌پذیری](UX22_ACCESSIBILITY.fa.md): 48dp، RTL/EN/FA، font200، TalkBack، insets و launcher؛ AC01–12.
UX23: DESIGN COMPLETE / pending integrated approval — [یکپارچه‌سازی](UX23_INTEGRATION.fa.md): قراردادهای cross-module و CI gap، roadmap I0–I6؛ IN01–09.
UX24: QA PLAN COMPLETE / TESTS NOT RUN / ACCEPTANCE OPEN — [پذیرش](UX24_ACCEPTANCE_RELEASE.fa.md): baseline، CI، device/upgrade، novice و signing/release gates؛ QA01–12.
## جمع‌بندی طراحی
24/24 سند پارت و 14 سند مشترک؛ 288 شناسه معیار پذیرش UX02–24 و 37 قرارداد حفظ قابلیت UX01؛ هیچ معیار اجرایی PASS اعلام نشده. [سند مادر](MASTER_UX_BLUEPRINT.fa.md)، [جریان‌ها](USER_FLOWS.md)، [الگوهای تعامل](INTERACTION_PATTERNS.md)، [پذیرش](ACCEPTANCE_CRITERIA.md)، [نقشه راه](IMPLEMENTATION_ROADMAP.md)، [پرامپت تحویل](HANDOFF_PROMPT.fa.md). مرحله طراحی آماده بررسی یکپارچه؛ هنوز تایید مالک دریافت نشده. گام بعد پس از تصویب صریح: I0 (شاخه اجرا، baseline و CI). مانع شناخته‌شده: CI push allowlist شامل شاخه 2.1 نیست؛ device-regression فقط شاخه Q01/Q02. workflow فعلی تغییر نکرد. هیچ build، test run، APK signing، tag یا انتشار جدید انجام نشده. هیچ تغییر اجرایی یا انتشار انجام نشده؛ تا تصویب طراحی کدنویسی ممنوع.
گزارش مالک: نصب 2.0.0 روی گوشی و 323 JVM /22 Android موفق؛ مستقلاً بازاجرا یا احراز نشده. مستند قبلی پذیرش فیزیکی را باز می‌داند.
مستند اصلی: [UX01_AUDIT.fa.md](UX01_AUDIT.fa.md). اسکیل اختصاصی UX/Compose در فهرست قابل دسترس یافت نشد.

## اجرای ۲.۱ — checkpoint
مالک طراحی را برای اجرا تصویب کرد. شاخه اجرایی sepideh/v2.1.0. I0: CI allowlist/device gate تنظیم شد؛ اجرای تجمعی 49820237047 روی 9d0623f هر دو job verify و device-regression موفق. I1: surface roles، typography، Today shortcuts، alarm editor dedicated pages و navigation/context/external priority در 45d6bef ثبت شد؛ CI این تغییر جدید هنوز تأیید نشده. I1 همچنان OPEN برای بررسی تست و پوشش باقی‌مانده. I2–I6 باز. نسخه 2.0.0/24، امضا و موتور و schema بدون تغییر؛ پذیرش فیزیکی و انتشار انجام نشده.

I1 pilot follow-up bf753c3: dedicated challenge entry, focus ordering, live region; CI pending at checkpoint. I2 OPEN: baefce1 first presentation slice in WakeGoalPicker, ChallengeSettings, ClockScreen, TimeTools, RingActivity (copy only), PlaylistAudition. Full ring layout, challenge interaction and time tool redesign, SW/CH/CT coverage and physical smoke remain. No engine behavior/schema/signing changes. No acceptance or release claimed.

I2 second slice f56444c: shared ring layout compact header, localized wake prompt, challenge progress surface, active timer priority and dial, stopwatch localized lap displays. Prior I1/I2 CI runs cancelled; cumulative build and regression not yet verified. I2 remains OPEN pending full acceptance and remaining UX07–09 coverage.

I3 OPEN (owner requested parallel progress): 122e166 first presentation slice in PlannerScreen, TaskEditor, CalendarScreen, HabitsScreen, FocusScreen. Remaining UX10–13: event/ICS flows, task browser and project management, habit detail and focus presets/history, acceptance tests. I2 remains open; cumulative CI and physical acceptance not verified. No repository/schema changes.

I3 second slice d13a667: TaskBrowser, PlannerLists, PlannerEditor, HabitDetail, FocusHistory, FocusPresetEditor presentation and copy. I3 remains OPEN: full UX10–13 interaction redesign, ICS, tests and acceptance not complete. No persistence or scheduling changes.

Parallel branch sepideh/v2.1.0-next from 6ae3364: I3 ICS preview readability and localized counts; I4 initial achievement overview and prayer widget discovery. Main branch CI 49828502590 device-regression succeeded, verify still running at checkpoint. Parallel changes not yet tested or merged. I3/I4 remain OPEN.

Parallel checkpoint: I4 goals/medals tabs, installed widget selection and preview, gallery size labels; I5 guide route and backup copy correction, backup scope visibility and progress preferences. No tests requested until final integration. All remain open; reports, deeper widget and settings interactions, and preservation review outstanding.

I1 follow-up: alarm list now prioritizes next alarm and saved alarms, explicit no-upcoming state, direct tools and dedicated forecast/management entry, localized alarm row status and times, bulk selection count/clear, conflict truncation disclosure. Existing engine calls preserved. I1 remains pending full acceptance and shared navigation/accessibility audit; no tests run per owner request.

## تحویل محلی پس از 07ecbc8

وضعیت هر مرحله در [گزارش اجرا](../../IMPLEMENTATION_REPORT.md)، [ماتریس](../../FEATURE_COVERAGE_MATRIX.md)، [آزمون‌ها](../../TEST_REPORT.md) و [تحویل ادغام](../../INTEGRATION_HANDOFF.md) آمده است. پذیرش فیزیکی و مجوز انتشار بازند.
