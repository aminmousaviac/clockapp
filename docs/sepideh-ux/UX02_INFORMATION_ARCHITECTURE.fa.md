# UX02 — معماری اطلاعات و ناوبری
نسخه طراحی ۲.۱.۰؛ مبنا 654e73bbc8125dde141eda9e82f67e1ee9895d1e. وضعیت طراحی این پارت: آماده بازبینی یکپارچه؛ هیچ کد اجرایی تغییر نکرده.
## شواهد و مسائل
ClockRoute.kt: ۲۱ enum، پنج root، GENERAL alias، parent و tab ثابت؛ FOCUS زیر CLOCK، PRAYER زیر CALENDAR، CHALLENGES زیر MORE. HomeNavigation.kt: ۱۰ EntryAction و HomePreferences.startToday=false، origin و permissionOrigin. FeatureSearch.kt: ۲۷ شناسه، normalize دو زبان. MainActivity.kt:99–105 warm flags؛ 134–145 cold flags/payload؛ 161–195 go/trail/action؛ 255–277 back/search/external؛ 299–337 top/bottom و SaveableStateHolder؛ 355–405 مقصدها. TodayScreen.kt:97–168 ورودی‌های موجود؛ 174–202 ترجیحات. GeneralSettingsScreen.kt: تنظیم عمومی، appearance/language، رفتار/سلامت زنگ، شرعی/ایران، پیشرفت، backup/help. SpotlightPolicy.kt: هفت شناسه ثابت و route نمایشی، نه EntryAction. شواهد مکمل UX01 A08/A09/A26/A33 و P12/P29/P37.
مشکلات: تمرکز زیر ساعت تنها والد منطقی؛ ویجت از ساعت/تقویم/شرعی/خانه بدون directory واحد در بیشتر؛ چالش از بیشتر یا تنظیمات تودرتوی زنگ؛ پیشرفت/مأموریت در more با هویت ضعیف؛ Back بر اساس trail route نه تمام context؛ چند intent warm مستقل؛ open_habits وابسته به payload همراه. موارد اخیر ریسک ایستا نه باگ قطعی.
## تصمیم‌ها
[INFORMATION_ARCHITECTURE.md](INFORMATION_ARCHITECTURE.md) مالک همه قابلیت‌ها و مسیرهای ثانویه؛ [NAVIGATION_MAP.md](NAVIGATION_MAP.md) شناسه‌ها، alias، Back، state، deep link، جستجو. پنج تب فعلی حفظ؛ برنامه‌ها مالک تمرکز (میانبر ساعت باقی)؛ چالش در زنگ‌ها و بیشتر؛ ویجت و پیشرفت در بالای بیشتر؛ شرعی مالک بیشتر و زمینه تقویم؛ شمارش معکوس مالک منطقی تقویم و دسترسی ساعت؛ خواب مالک زنگ‌ها. این تصمیم‌ها طراحی‌اند و UX05–20 جزئیات را تکمیل می‌کنند. حداقل تغییر معماری: حفظ route enum و مدل؛ wrapper/زیرمقصد اگر لازم؛ عدم تعویض Navigation framework بدون دلیل. پیش‌فرض شروع زنگ‌ها و انتخاب کاربر قبلی حفظ.
## وایرفریم معنایی (FA، نه پیکسل نهایی)
هر کادر زیر از بالا به پایین؛ نوار پایین FA از راست امروز→زنگ‌ها→ساعت→برنامه‌ها→بیشتر؛ EN معکوس بصری. آیکن جستجو سمت end؛ سربرگ عنوان سمت start. علامت > پیوند صفحه مستقل، نه accordion.
```text
امروز
[تاریخ / جستجو]
[زنگ بعدی | وضعیت آمادگی] [زنگ جدید]
[کار جدید] [تمرکز] [تایمر] [رویداد جدید]
[برنامه امروز: کار / رویداد] > همه
[عادت‌های امروز] > همه
[فعال: تمرکز یا تایمر] (در صورت وجود، بالاتر)
[پیشرفت من] [شمارش معکوس] (اختیاری)
تنظیم صفحه امروز >
------------------- پنج تب
زنگ‌ها
[زنگ بعدی / وضعیت] [ + زنگ ]
[فهرست زنگ‌ها: ساعت، تکرار، وضعیت، سوییچ، منوی مورد]
[پروفایل‌ها] [چالش‌ها] [یادآوری خواب]
مدیریت گروهی >   سلامت زنگ >
------------------- پنج تب
ساعت
[ساعت بزرگ / تاریخ]
[تایمر] [کرنومتر] [ساعت جهانی]
[مرکز تمرکز] [شمارش معکوس] [ساعت رومیزی]
شخصی‌سازی ساعت >   ویجت‌ها >
------------------- پنج تب
برنامه‌ها
[کارها | تقویم | عادت‌ها]
[مرکز تمرکز >] (مستقل از زیرتب)
[CTA متناسب با زیرتب]
[محتوا؛ فیلتر و فهرست / تاریخ / ثبت عادت]
------------------- پنج تب
بیشتر
[پیشرفت من >] (سطح و پیشرفت واقعی یا اختیاری خاموش)
[ویجت‌ها >] [اوقات شرعی >] [گزارش‌ها >]
[چالش‌ها >] [موسیقی >] [یادآوری خواب >]
[تنظیمات >] [پشتیبان‌گیری >] [راهنما >]
------------------- پنج تب
```
ویرایش زنگ: عنوان و Back، زمان بزرگ، تکرار/تاریخ، حالت یک‌زنگ یا هوشمند، ردیف چالش (بدون/نوع)، ردیف صدا (منبع)، تنظیمات اختصاصی با نام روشن؛ CTA ثابت «ذخیره زنگ / Save alarm». جزئیات UX06–08؛ ناوبری هیچ write قبل Save. ویرایشگر کار/رویداد/عادت/الگو و backup wizard نیز تمام‌صفحه؛ bottom bar مخفی؛ Back حفظ draft.
## زبان و آیکن
|FA|EN|نشان معنایی|
|---|---|---|
|امروز|Today|home|
|زنگ‌ها|Alarms|alarm clock (نه notification generic)|
|ساعت|Clock|clock|
|برنامه‌ها|Plans|calendar/checklist|
|بیشتر|More|grid/ellipsis|
|پیشرفت من|My progress|medal|
|مرکز تمرکز|Focus|focus/timer distinct|
|ویجت‌ها|Widgets|widgets/grid|
|چالش‌ها|Challenges|puzzle|
|گزارش‌ها|Reports|chart|
|سلامت زنگ|Alarm health|shield/check|
|یادآوری خواب|Bedtime reminder|moon|
|جست‌وجوی امکانات|Find a feature|search|
برچسب همیشه قابل خواندن، آیکن تنها جای عنوان مقصد نباشد؛ back auto-mirror؛ ساعت/عدد و نمودار با جهت معنایی مناسب. واژگان نهایی UX04، آیکن نهایی UX03.
## حالت‌ها و تعاملات
Root selected/unselected با متن و state semantic، نه رنگ تنها؛ loading و empty در خود مقصد؛ unavailable/error با Retry و پیام بدون reset؛ پیشرفت خاموش→دعوت اختیاری، نه اجبار؛ permission نقص→وضعیت و CTA زمینه‌ای؛ مقصد حذف‌شده→مالک و پیام؛ launcher عدم پذیرش→راهنمای افزودن دستی؛ جستجو خالی→پیشنهاد، no results→بدون جعل. فرم dirty→حفظ/لغو/ذخیره؛ active alarm→اولویت RingActivity، tour و preview قطع/مکث. هیچ toast موفقیت قبل نتیجه ذخیره. انتقال مختصر و جهت سازگار، reduce motion بدون حرکت اجباری؛ UX21 جزئیات. روشن/تیره از semantic tokens، 48dp hit area، font 200%، RTL/LTR، TalkBack ترتیب معنایی، system insets؛ در فضای کم label wrap/چیدمان مناسب بدون حذف مقصد؛ UX03/22 نهایی.
## معیار پذیرش و تست
|ID|سناریو و نتیجه قابل مشاهده|نوع|
|---|---|---|
|N01|پنج تب در FA/EN با ترتیب درست و عنوان؛ هر تب ریشه یکتا، همه routeها به root معتبر، cycle صفر|JVM ClockRouteTest + UI|
|N02|GENERAL→SETTINGS و route نامعتبر→ALARMS؛ ذخیره HomePreferences قدیمی حفظ، cold بدون intent ریشه انتخابی|JVM HomeNavigationTest|
|N03|از Today زنگ جدید با یک ورود؛ از ویرایش زنگ چالش مستقیم و Back همان draft؛ هیچ زنگ اضافه قبل Save|UI + regression alarm|
|N04|از Today، Plans، Clock، Search و widget همان FocusSession؛ هیچ شروع تکراری یا خودکار|JVM/Android|
|N05|از More/Clock/Today و تنظیمات همان WidgetManager و ID، لغو/بازگشت به origin؛ عدم تغییر ویجت نصب‌شده با بازکردن گالری|Android + launcher|
|N06|از تقویم تاریخ انتخابی→شرعی همان تاریخ→Back همان زیرتب/تاریخ/scroll؛ ورود از بیشتر تاریخ جاری|UI|
|N07|از هر سه مبدا سلامت→Android Settings→بازخوانی و Back مبدا؛ state زنگ دست‌نخورده|Android|
|N08|همه ۱۰ EntryAction یک‌بار در rotate/process recreate؛ payload مستقل از مقصد نامربوط؛ cold/warm extras مطابق resolver|JVM + instrumentation|
|N09|در editor dirty، back و intent خارجی موجب از بین رفتن draft نشود؛ زنگ واقعی بدون تأخیر یا دخالت tour|Android + physical|
|N10|جستجو ۲۷ ID قدیمی و alias، فارسی/عربی/انگلیسی، نتیجه دقیق، no duplicates/placeholder؛ جدیدها فقط پس از اتصال واقعی|FeatureSearchTest|
|N11|از هر root غیر پیش‌فرض Back به ریشه منتخب؛ از ریشه منتخب به سیستم؛ مسیر contextual به origin؛ بدون cycle و Back دوگانه|HomeNavigationTest + UI|
|N12|همه قابلیت P01–P37 حداقل یک مسیر واقعی؛ P0 زنگ و داده و امضا و offline بدون تغییر|review + regression|
|N13|TalkBack/فونت ۲۰۰٪/عرض کم/RTL/تیره روشن/کاهش حرکت؛ هیچ مقصد خارج دسترس یا قطع برچسب|UI/physical|
|N14|کاربر تازه‌کار ۴ از ۵ نفر برای یافتن چالش، تمرکز، ویجت، مدال، پشتیبان بدون راهنمایی؛ ثبت تعداد ورود و زمان|UX24|
|N15|راهنمای هفت گام، resume/skip، وقفه زنگ و ورود خارجی؛ هیچ draft/عمل واقعی در تور|SpotlightPolicyTest/TourPolicyTest + UI|
آزمون‌های فعلی شناسایی و سه مورد ClockRouteTest، HomeNavigationTest، FeatureSearchTest خوانده شدند. assertions والد قدیمی FOCUS/PRAYER/CHALLENGES بعد تصویب تغییر باید آگاهانه به قرارداد جدید تبدیل شوند، نه حذف. تست‌های SpotlightPolicyTest، TourPolicyTest، TodayPolicyTest و providerهای ویجت مرتبط؛ اجرا نشده. هیچ ادعای قبولی.
## مرز پیاده‌سازی و وابستگی
UX03 توکن/آیکن/چیدمان، UX04 copy، UX05 خانه، UX06–20 صفحات، UX21/22 حرکت/دسترسی، UX23 اتصال و route/intent regression، UX24 پذیرش. فایل‌های محتمل در اجرا: MainActivity, core/navigation/{ClockRoute,HomeNavigation,FeatureSearch,SpotlightPolicy,TourPolicy}, feature/today, clock, alarms, planner, settings, widget, onboarding؛ تغییر manifest/provider/engine فقط ضرورت جداگانه و تایید. داده، signature, applicationId, version, alarm scheduler, QR semantics, backup formats, XP ledger دست‌نخورده. ریسک: تغییر parent در تست قدیمی، مسیرهای origin تودرتو، warm intent رقابتی، stale action، state leak بین draft، launcher متفاوت، طول برچسب و duplicate actions. راهکارها N01–15. هیچ تغییر runtime تا تصویب طراحی.
