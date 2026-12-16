# UX09 — ساعت، تایمر، کرنومتر و ساعت جهانی
طرح پیشنهادی برای ۲.۱؛ بدون تغییر runtime. مبنا UX01–08 و سورس feature/clock/{ClockScreen,ClockCustomization,DeskClockActivity,WorldTimeConverter}، feature/tools/{TimeTools,StopwatchArchive}، engine/tools/{TimerMath,TimeToolModels}؛ P20/P21/P29.
## ساعت: صفحه اصلی
کانون دید ساعت انتخابی کاربر (ورقه‌ای/دیجیتال/عقربه‌ای) و تاریخ/زنگ بعدی طبق ClockOptions؛ هیچ تعویض اجباری ظاهر. زیر آن سه tile «تایمر / Timer»، «کرنومتر / Stopwatch»، «ساعت جهانی / World clock» با EntryAction موجود؛ سپس تمرکز، شمارش معکوس، ساعت رومیزی، ویجت‌ها و شخصی‌سازی. ابزارها از هر مبدأ همان state را باز می‌کنند؛ حفظ TIME_TOOLS و requestedTab/consume once. ساعت رومیزی Activity موجود و کنترل خروج Android، نه نصب ویجت. 
```text
ساعت                          جستجو
           ۱۲:۴۸
       تاریخ / زنگ بعدی
[تایمر] [کرنومتر] [ساعت جهانی]
[مرکز تمرکز] [شمارش] [رومیزی]
شخصی‌سازی ساعت >
ویجت‌ها >
پنج تب
```
## شخصی‌سازی ساعت
صفحه full-screen با preview واقعی FlipFace (showNext=false فعلی) و CTA «ذخیره ساعت». گروه‌های لینک مستقل یا بخش‌های کوتاه بدون disclosure تودرتو: تاریخ/زمان (شمسی/میلادی/هر دو؛ کامل/کوتاه؛ رقم LATIN/PERSIAN مستقل؛ زبان تاریخ؛ ۱۲/۲۴؛ ثانیه؛ تاریخ؛ زنگ بعدی)، نوع ساعت (FLIP/CLEAN/ANALOG؛ همه analogStyle موجود؛ قید widget/Android قدیمی و ثانیه)، رنگ‌ها (پالت مشترک و ذخیره‌شده، رنگ ارقام/پنل/پس‌زمینه؛ contrast اصلاح‌شده)، چیدمان/حرکت (opacity 0–100، gap 2–12، corner 0–24، margin 2–12، animation 0/250/440/700 فقط FLIP غیر ویجت). پیش‌نمایش live از draft، نه تغییر فوری. بازنشانی فقط draft طبق ClockOptions(fa=o.fa)، Save بعد write، cancel/dirty مطابق UX02. حفظ تنظیم مستقل تاریخ و اعداد حتی در تغییر زبان عمومی؛ ویجت TextClock محدودیت زبان سیستم دارد. در transparent خوانایی وابسته wallpaper؛ هشدار و نمونه واقعی. reduce motion در UI و ارزیابی گزینه انیمیشن بدون تغییر پنهانی مقدار ذخیره. 
## تایمر
```text
تایمر
[تایمر جدید]     [الگوهای ذخیره‌شده]
        ۰۰ : ۲۵ : ۰۰
      ساعت / دقیقه / ثانیه
 [زمان‌های آماده واقعی موجود]
 [نام و صدا/لرزش >]
        [شروع تایمر]
تایمرهای من: زمان باقیمانده / وضعیت
 [مکث یا ادامه/تکرار] [منوی حذف/نام]
```
وقتی تایمر فعال هست، لیست و وضعیت جاری در بالا و «تایمر جدید» به فرم سریع؛ اگر خالی فرم مستقیم. 0–99h، 0–59m/s، duration>0 و 1,000..359,999,000ms؛ ارقام ورودی normalize؛ quick durations همان موجود؛ volume 1–100 و vibrate، نام اختیاری 100 حرف. شروع فقط AlarmEngine.startTimer و ID پایدار؛ حداکثر 20 slot (شامل پایان‌یافته؛ حذف لازم، نه حذف خودکار). کارت تایمر: progress باقیمانده واقعی، زمان، running/paused/ringing/completed؛ مکث، ادامه با remaining، تکرار از مدت اولیه، تغییر نام، توقف و حذف با confirm (سایر تایمرها ثابت). زنگ فعال واقعی precedence؛ نه افزودن دکمه متوقف‌کننده همه. تایمرهای همزمان مستقل، اعلان همزمان به ترتیب موتور، بازیابی reboot بر مبنای deadline ذخیره؛ UI timer از elapsed/deadline موجود، نه tick شمارشی. 
الگوها: صفحه جدا با جستجوی بصری فقط اگر implementation واقعی (فعلاً pagination)، لیست نام و مدت/صدا/لرزش، بارگذاری در draft (بدون شروع)، شروع مستقیم، تغییر نام/حذف، ذخیره تنظیم فعلی با نام؛ limit 1000، page size موجود TimeToolLibrary، read error retry و بدون reset. هیچ شروع خودکار با انتخاب preset مگر دکمه Start صریح. خطاهای exact/limits فقط در branch معلوم. 
## کرنومتر و بایگانی
زمان درشت با صدم ثانیه مطابق TimerMath؛ Start/Pause/Resume و Lap فقط اگر running و ظرفیت؛ Reset با تأیید حذف دورهای جاری، نه بایگانی. جدول شماره دور، split و total، سریع‌ترین/کندترین فقط اگر مقایسه معتبر؛ متن نه رنگ تنها؛ میانگین دور. ذخیره جلسه فقط paused و total>0، نام≤100، حداکثر 500 lap در record، limit 10,000 record؛ نام/زمان/دورها و جزئیات کامل، اشتراک همه دورها با share فعلی، حذف یک جلسه با تأیید، pagination. بعد reboot توقف در آخرین checkpoint؛ بستن app در همان boot ادامه. هیچ ثبت اجباری بعد پایان. 
## ساعت جهانی
فهرست شهرهای موجود در world_clock_v1 zones، defaults فعلی تهران/برلین/نیویورک/توکیو برای تازه‌نصب، حداکثر 60، افزودن با جستجوی شهر یا IANA zone، عدم تکرار، حذف و ترتیب بالا/پایین accessible؛ حفظ ID و ترتیب. هر ردیف زمان محلی شهر با format کاربر، تاریخ، UTC offset، اختلاف با زمان محلی سپیده، دیروز/فردا اگر لازم؛ بدون پرچم یا حدس کشور. شهرهای بدون عنوان فارسی فعلاً ID قابل خواندن، ترجمه فقط dictionary تاییدشده. 
تبدیل زمان صفحه مستقل: مبدأ/مقصد با favorite zones و search، تاریخ و ساعت مبدأ، «اکنون»، swap حفظ instant حاصل، نتیجه تاریخ و ساعت و اختلاف روز؛ DST gap shifted forward و overlap انتخاب اولین/دومین occurrence با توضیح، قواعد آفلاین Android و سیاست ایران. نه API آنلاین؛ خطای zone invalid به انتخاب مجدد. 
## حالت، دسترسی و کپی
نمایش ساعت/تایمر با tnum و فرمت مستقل؛ progress دارای متن؛ 48dp hit، font200، RTL، landscape و safe footer؛ ساعت رومیزی full-screen با خروج قابل دسترس. لحن: «در حال شمارش / Running»، «مکث / Paused»، «زمان تمام شد / Time is up»، «زمان دور / Lap time»، «جلسه ذخیره شد / Session saved» پس از write. empty/loading/error/capacity/permission و stale جدا. Motion محدود، tick از engine؛ توقف animation روی reduce motion؛ preview بدون تغییر زنگ.
## پذیرش و ریسک
CT01 سه نوع ساعت و همه ClockOptions roundtrip؛ CT02 حفظ theme/palette/opacity/animation و cancel/reset؛ CT03 date/digits/12–24 مستقل و next hidden policy؛ CT04 timer valid bounds و 20 slots؛ CT05 concurrent/pause/resume/repeat/rename/remove و reboot/queue؛ CT06 preset 1000 و page/copy/load/start تفکیک؛ CT07 stopwatch elapsed/lap/reset/reboot و archive 500/10000؛ CT08 share و error بدون reset؛ CT09 60 zone/add/reorder/remove و IANA ID؛ CT10 DST gap/overlap/swap/Iran و تاریخ؛ CT11 deep link و Back origin؛ CT12 RTL/EN/200%/TalkBack و real device. TimerMathTest، ClockPaletteTest و تست‌های time-zone/zone policy مرتبط در پیاده‌سازی؛ شناسایی و مرور مدل، تست اجرا نشده. فایل‌های محتمل ClockScreen/Customization/WorldTimeConverter/TimeTools/StopwatchArchive/navigation. ریسک tick drift و تغییر state قدیمی، timer alarm safety و widget locale. موتور/DB/manifest/signature بدون تغییر؛ وابسته UX10/13/16/17/18/23/24.
