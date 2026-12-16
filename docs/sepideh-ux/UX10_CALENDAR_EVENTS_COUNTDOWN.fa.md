# UX10 — تقویم، رویداد و شمارش معکوس
طرح پیشنهادی؛ سورس CalendarScreen.kt:38–275، PlannerEditor.kt:28–168، PlannerScreen.kt، PlannerIcsScreen.kt:28–133، ExtraTimePanel.kt:21–90، engine/calendar/RecurrencePolicy/PlannerModels، engine/tools/ExtraTimePolicy. P22/P21؛ L39/41.
## ساختار و صفحه
برنامه‌ها → تقویم، با مالکیت انتخاب تاریخ و حفظ زیرتب. سربرگ ماه/سال و قبلی/بعدی، امروز، انتخاب تاریخ، سوییچ شمسی/میلادی، انتخاب نما (ماه/سال/دستور کار «برنامه پیش‌رو»/روز/هفته؛ هر پنج موجود). تقویم ماهی grid 7 ستون با today و selected جدا، تعطیل با label و dot معنی‌دار، نمایش مناسب در 320dp/200%: هفته افقی قابل اسکرول با حداقل 48dp یا حالت فهرست روز accessible، بدون حذف تقویم. انتخاب روز → کارت تاریخ شمسی/میلادی و قمری تقریبی، مناسبت‌ها/تعطیلات و پوشش؛ بخش رویدادهای شخصی، کارهای همان روز و زنگ‌های برنامه‌ریزی‌شده؛ CTA رویداد جدید؛ لینک اوقات شرعی همان تاریخ و زنگ تاریخ‌دار فقط future/today و journal سالم؛ Countdown و ICS و ویجت از لینک‌های مستقیم. 
```text
برنامه‌ها  [کارها | تقویم | عادت‌ها]
مرکز تمرکز >
‹ آذر ۱۴۰۵ ›   امروز   [ماه ▾]
[شمسی] [میلادی] [انتخاب تاریخ]
    ش ی د س چ پ ج
    تقویم ماهی / روز منتخب
۲۵ آذر   مناسبت / قمری تقریبی
[+ رویداد جدید] [اوقات شرعی]
رویدادها  | کارهای این روز | زنگ‌ها
[ساخت زنگ برای این تاریخ]
[شمارش معکوس] [فایل تقویم] [ویجت]
```
سال: ۱۲ ماه و خلاصه موجود؛ روز/هفته حسب view؛ agenda 30 روز از selected date، جستجوی عنوان/یادداشت و حداکثر 150 مورد فعلی، سقف شفاف؛ جستجوی کامل در UX11. داده تعطیلات 1400–1406 و مناسبت ثابت منتخب طبق سورس، خارج پوشش «اطلاعات کامل موجود نیست»، نه روز کاری قطعی؛ قمری تخمینی. زنگ‌های نمایش‌داده‌شده هدف برنامه‌اند، نه تضمین اجرا/همه نوبت‌های هوشمند، hidden/closed policy محفوظ؛ خطای زنگ جدا از رویداد. 
## رویداد جدید / ویرایش
صفحه full-screen: عنوان (≤150)، تاریخ، دسته EVENT/BIRTHDAY/ANNIVERSARY/MEETING/NOTE، تمام‌روز switch، شروع و پایان اختیاری همان روز (end>start)، CTA Save. ردیف مستقیم «تکرار»، «یادآوری»، «یادداشت و رنگ» با خلاصه فعلی و صفحات اختصاصی. تکرار: none/daily/weekly/monthly/yearly، interval 1–365، weekdays (none=روز اولیه)، شمسی/میلادی basis، short month last day/skip، nth weekday 1..5/-1/0، until اختیاری >= date؛ حفظ validation RecurrencePolicy و exception IDs. تغییر date ممکن است until قدیمی/استثناهای قبل از تاریخ را حذف کند طبق کد؛ اثر قبل save توضیح داده شود، نه reset بی‌صدا. Date picker موجود انتخاب شمسی/میلادی و ورودی year/month/day، 1900–2200 Gregorian؛ انتخاب تقویم نمایش مستقل از recurrence basis. یادداشت≤2000 و رنگ شخصی. 
یادآوری: صرفاً اعلان (نه زنگ/چالش)، فعال/غیرفعال، تا 20 lead یکتا 0–10080min، ساعت مبنای تمام‌روز، افزودن/حذف، مجوز notification و تنظیم گوشی، exact unavailable → ممکن است دیر برسد. حفظ داده reminders هنگام خاموشی، no automatic grant؛ write نتیجه واقعی. 
رویداد تکراری: sheet با «فقط همین رخداد» و «کل مجموعه تکرار» و cancel؛ فقط رخداد → همان exception و copy nonrecurring با UUID موجود، delete occurrence فقط exception skip؛ حذف کل سری اثر صریح. هیچ تبدیل به یک رویداد بی‌هشدار. Back/dirty حفظ draft و origin/date؛ Save busy، read/write/error/scheduling attention متمایز؛ no reset.
## شمارش معکوس
مسیر اصلی تقویم، میانبر ساعت و امروز؛ مالک همان ExtraTimeStore. کارت عنوان و باقی‌مانده روز/ساعت/دقیقه و تاریخ/ساعت، ordered policy، موعد رسیده جدا (بدون منفی جعلی)، Today فقط یک خلاصه و لینک مدیریت؛ افزودن عنوان≤100، تاریخ 1900–2200، ساعت، نام/ویرایش/حذف، سقف MAX_COUNTDOWNS موجود (قبل اجرا ثابت خوانده شود). پیش‌فرض فردا 00:00 مثل فعلی. انتخاب تاریخ فعلی Android Gregorian با نمایش تبدیل شمسی؛ محدودیت صریح، بهبود با PlannerDatePicker مشترک فقط بعد آزمون تبدیل؛ عدم تغییر zone/target. «این شمارش زنگی ایجاد نمی‌کند / This countdown does not create an alarm» همیشه نزدیک Save؛ برای زنگ جدا مسیر موجود، بدون ایجاد خودکار. 
## فایل ICS
صفحه مستقل: ورود → انتخاب فایل → بررسی سازگاری و تعداد آماده/تکراری/ناسازگار → preview پنج نمونه و گزارش صفحه‌بندی 20 → تأیید → رسید واقعی. بدون فعال‌سازی زنگ/یادآوری، no overwrite، duplicates skipped. خروجی → checkbox کارهای قابل تبدیل → آماده‌سازی → گزارش → ذخیره فایل. فایل بدون رمز و پشتیبان کامل نیست؛ سقف 4 MiB، 2000 component و storage calendar 500 تعریف؛ time civil local، تکرار/چندروزه/تنظیمات خاص ممکن است منتقل نشوند؛ هیچ وعده export کامل. Cancel پیش از write، error no false success؛ URI/file data machine-safe UX04. 
## پذیرش
CA01 پنج نما و date state، CA02 شمسی/میلادی/قمری تقریبی و پوشش تعطیلات، CA03 grid RTL/EN/200% و TalkBack، CA04 event allDay/start/end/category/notes/color roundtrip، CA05 recurrence تمام حالت‌ها/interval/short/nth/until، CA06 series vs occurrence edit/delete و exception preservation، CA07 reminder 20/10080/permission و notification-only، CA08 زنگ تاریخ‌دار و هدف vs real delivery/عدم اتکا هنگام error، CA09 date range و countdown order/passed/no alarm، CA10 ICS preview/limits/duplicates/no overwrite/no activation، CA11 read/write/pending و dirty/back/return prayer date، CA12 upgrade/ID/data invariance. PlannerIcsTest/PlannerTest/RecurrencePolicyTest/PersianCalendarTest/ExtraTimePolicyTest شناسایی؛ اجرا نشده. UI labels New event/Save event/Only this occurrence/Entire series/Event countdown/Date reached. Tokens UX03، motion فقط تغییر نما و reduce motion؛ خطر تغییر معنای recurrence/holiday یا ایجاد alarm ناخواسته. فایل‌های محتمل CalendarScreen/PlannerEditor/PlannerIcsScreen/ExtraTimePanel/navigation؛ موتور و format/DB بدون تغییر؛ UX06/11/16/17/19/23/24.
