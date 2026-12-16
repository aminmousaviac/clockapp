# UX16 — اوقات شرعی، اذان و یادآوری خواب
طراحی پیشنهادی سپیده ۲.۱؛ بدون تغییر کد اجرایی. مبنا feature/prayer/{PrayerScreen,PrayerDateSelection,PrayerReminderSettings,PrayerTable}، engine/prayer/{PrayerModels,PrayerEngine,PrayerNotices,PrayerReminderEdit,PrayerReminderReceiver,AdhanPlaybackService}، feature/tools/ExtraTimePanel و engine/tools/ExtraTimePolicy. P28، L39–40.
## صفحه اوقات شرعی
مسیر بیشتر → اوقات شرعی؛ تقویم با تاریخ انتخابی، امروز و تنظیمات/ویجت میانبر. سربرگ شهر و روش محاسبه و تغییر، کارت وقت بعدی واقعی از اکنون (نه تاریخ انتخاب‌شده) با نام/ساعت/کیفیت و منطقه زمانی؛ اگر شهر با دستگاه متفاوت است label روشن. زیر کارت انتخاب روز (قبلی/امروز/بعدی و تاریخ)، جدول ۹ وقت: امساک، صبح، طلوع، ظهر، عصر، غروب، مغرب، عشا، نیمه‌شب شرعی. زمان ناموجود — و تخمینی با متن/نشان؛ offset روز مثبت/منفی حفظ. وقت بعدی در جدول فقط اگر واقعاً همان تاریخ. هیچ شمارش زنده ساختگی: در صورت اضافه شدن نمایش باقی‌مانده از instant موجود و clock واقعی، نه scheduler جدید. لینک‌های مستقیم «یادآوری‌ها»، «جدول اوقات»، «ویجت‌ها»، «تنظیم محاسبه»؛ بدون accordion تو در تو.
```text
اوقات شرعی              شهر و روش >
تهران · روش تهران
وقت بعدی از اکنون: اذان مغرب  ۱۷:۱۲
[قبلی] چهارشنبه، ۲۵ آذر [بعدی] [امروز]
امساک         ۰۵:...
اذان صبح      ۰۵:...
... ۹ ردیف با وضعیت محاسبه
[یادآوری‌ها] [جدول اوقات]
ویجت‌های اوقات شرعی >
```
زمان‌ها در وایرفریم صرفاً مثال، نه اوقات معتبر. متن ثابت «زمان‌ها محاسبات نجومی‌اند؛ ممکن است با جدول رسمی محل متفاوت باشند. برای عمل شرعی با مرجع معتبر محل مقایسه کن.» نمایش estimated/unavailable و day offset در جدول و share نیز حفظ.
## تنظیمات محاسبه
صفحه مستقل با جستجوی شهرهای bundled FA/EN (بدون درخواست مکان/GPS)، عنوان و IANA zone؛ مختصات دستی latitude -90..90 longitude -180..180، finite و timezone معتبر؛ امکان انتخاب zone دستگاه. هفت روش TEHRAN/JAFARI/MWL/ISNA/EGYPT/KARACHI/MAKKAH، شرح روش تهران 17.7/14/4.5 و نیمه شب sunset→next Fajr طبق مدل، روش‌های دیگر ممکن است تا sunrise؛ روش مکه 90 یا 120 دقیقه رمضان فقط انتخاب دستی. جزئیات مستقل: عصر shadow استاندارد1/حنفی2؛ highLatitude NONE/MIDDLE/SEVENTH/ANGLE؛ polar unavailable یا estimate ±48.5° با برچسب، نه حکم شرعی؛ امساک0..30 دقیقه، offset هر وقت ±60 و reset. تغییر شهر/روش اثر اصلاحات قبلی طبق save فعلی بررسی و قبل اعمال شفاف؛ هیچ حفظ/حذف خاموش ناسازگار. پیش‌نمایش یک روز از draft با همان engine و کیفیت، بدون زمان‌بندی یا تغییر ویجت تا Save؛ پس از write و refresh وضعیت جدا (ذخیره شد/زمان‌بندی یا ویجت نیاز بررسی). Cancel فقط draft، Back به تاریخ قبلی. تنظیم مستقل ایران UX18 حفظ.
## یادآوری و اذان
صفحه یادآوری با ۹ ردیف، هر ردیف خلاصه «خاموش / در وقت / N دقیقه قبل / هر دو»، ویرایش صفحه کوتاه: سوییچ در وقت، پیش از وقت1..60 دقیقه، صدای DEFAULT/SILENT/CUSTOM channel طبق مدل. legacy lead=0 و migration semantics در PrayerReminderEdit حفظ؛ حالت جدید قبل و هنگام مستقل. گزینه estimated پیش‌فرض off، یادآوری بیش از۱۰ دقیقه دیر شده replay نشود. اعلان Android و exact alarm بررسی، CTA اجازه/تنظیم کانال/بررسی دوباره، no auto grant. صدای اعلان سفارشی با انتخاب Android و کنترل DND/volume/duration توسط سیستم. 
پخش کامل اذان صفحه مستقل: فایل محلی content URI با مجوز persist و خطای دسترسی، تغییر/حذف فایل (پاک کردن انتخاب، نه فایل اصلی)، انتخاب فقط ADHAN_EVENTS موجود و وقت اصلی فعال، volume 0..100، لرزش شروع، preview فقط اگر مسیر واقعی مجاز موجود؛ هیچ پخش کامل برای lead. شرط fullAudio و gates engine حفظ: زنگ فعال، silent/DND، background restrictions مانع، اعلان معمولی fallback، max15min و no replay، action توقف و اولویت alarm. متن «پخش کامل ممکن است توسط اندروید محدود شود» نه تضمین. Disable all فقط draft PrayerNoticeConfig تا Save؛ تأیید اثر خاموشی، هیچ تغییر prayer-based alarms مستقل. 
## جدول و خواب
جدول ۷ روز/ماه و شمسی/میلادی، افقی scroll با header date، ۹ ستون و علامت estimated/unavailable/day offset، label شهر/روش/بازه؛ share متن موجود، بدون اطلاعات خصوصی اضافه، نتیجه share واقعی؛ accessible روز به روز جایگزین جدول عریض، نه حذف ستون. 
یادآوری خواب: زنگ‌ها → «یادآوری خواب» (میانبر بیشتر/ساعت) همان BedtimeConfig و ذخیره مستقل. کارت ساعت انتخابی، enabled، وضعیت اعلان/مجوز، «در ساعت انتخاب‌شده یادآوری می‌کند؛ زنگ بیدارباش ایجاد نمی‌شود». پیش‌فرض خاموش 22:30؛ minute0..1439، civil time و lastDate و due <=600s حفظ، no replay late، هیچ پایش خواب. ذخیره با پیام موفق/خطا واقعی و Back. 
## حالات، زبان و معیار
Loading/error/estimated/unavailable/date in past/permission/disabled/refresh failed و no upcoming متمایز. FA/EN Prayer times / اوقات شرعی، Calculation settings / تنظیم محاسبه، Full adhan playback / پخش کامل اذان، Remind before / یادآوری پیش از وقت، Bedtime reminder / یادآوری خواب. DS03/UX04، 48dp، font200، RTL، signed numbers و accessible table، بدون motion دائم. 
PT01 ۹ وقت و کیفیت و zone/day offset؛ PT02 next from now مستقل selected date؛ PT03 شهر/مختصات/zone و هفت روش؛ PT04 همه قواعد عصر/عرض/قطبی/offset/رمضان؛ PT05 draft save/refresh/cancel و اصلاحات؛ PT06 reminder before/at و legacy lead و sound؛ PT07 estimated/exact/notification/late gate؛ PT08 adhan URI/volume/events/fallback/15min؛ PT09 alarm/silent/DND/stop؛ PT10 table/share و کیفیت؛ PT11 bedtime minute/enable/lastDate/late؛ PT12 widget/calender context و no scheduler change؛ PT13 RTL/EN/200%/TalkBack و physical. PrayerEngineTest, PrayerNoticeTest, PrayerReminderEditTest, AdhanPolicyTest, PrayerDateSelectionTest شناسایی؛ اجرا نشده. خطر محاسبه نادرست، وعده فقهی، تداخل زنگ، replay. engine/DB/IDs/manifest ثابت، وابستگی UX06/10/17/18/23/24.
