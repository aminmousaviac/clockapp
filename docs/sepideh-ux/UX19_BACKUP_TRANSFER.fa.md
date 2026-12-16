# UX19 — پشتیبان‌گیری، بازیابی و انتقال اطلاعات
طراحی پیشنهادی سپیده ۲.۱، بدون تغییر runtime. مبنا feature/backup/BackupScreen.kt:25–241، engine/backup/{BackupCodec,BackupPolicy,TransferPackage,TransferCrypto,CoreRestoreReceipt,BackupManager,RoomTransfer,HistoryArchive}، Q01_Q02_ACCEPTANCE و UX01–18. P34، L41–45.
## اصل و مدل
فایل محلی با انتخاب Android SAF؛ نه حساب/فضای ابری/انتقال مستقیم شبکه. TransferPackage format sepideh-transfer version4 و JSON قدیمی با decode موجود. سقف payload 24 MiB (24×1024²)، MAX_FILE overhead128؛ verified bytes و decode قبل destination در مسیر موجود. encryption اختیاری پیش‌فرض روشن، AES/GCM با PBKDF2-HMAC-SHA256 600000 iteration در سورس، رمز8..128 نویسه و تکرار برابر؛ بدون recovery، بدون تبدیل ارقام رمز، password/bytes transient، zeroize arrays طبق مسیر موجود؛ عدم saveable/log/clipboard خودکار. طراحی قرار نیست الگوریتم رمز یا format تغییر دهد. 
## صفحه اصلی
دو کارت اصلی و یک راهنمای انتقال: «ساخت فایل پشتیبان»، «بازیابی از فایل»؛ کارت کوچک «چه چیزهایی منتقل می‌شوند؟» به صفحه کوتاه، اطلاعات مهم بالا. لینک مجوز موسیقی و راهنمای QR به مسیر واقعی، بدون ادعای انتقال QR از طریق اسکن فایل. QR بیدارباش/QRهای تنظیمات در صورت وجود مسیر مستقل قبلی فقط طبق مدل واقعی؛ هیچ قابلیت انتقال QR جدید یا اسکن backup کامل اختراع نشود.
```text
پشتیبان‌گیری و بازیابی
[ساخت فایل پشتیبان]  فایل تحت کنترل تو
[بازیابی از فایل]    بررسی پیش از اعمال
چه چیزهایی منتقل می‌شوند؟ >
راهنمای انتقال به گوشی جدید >
مجوز موسیقی (در صورت نیاز) >
```
## ایجاد فایل: جریان ۳ مرحله
۱ انتخاب اطلاعات: full default (core/library/history/photos همه true). core زنگ، تنظیمات، extras؛ library با ۴ زیرگروه PLANS/FOCUS/PROGRESS/TIME_TOOLS؛ history recorded wake و photos فقط core. انتخاب همه یا سفارشی با checklist مستقیم و parent state derived، حداقل یک بخش معتبر؛ parent library بدون انتخاب زیربخش کافی نیست. توضیح سقف 24MiB و پیشنهاد خروجی جدا در حجم بالا؛ هیچ تخمین دقیق حجم اگر محاسبه موجود نیست، بدون truncation. 
۲ محافظت: encrypted default true و توضیح «رمز فراموش‌شده قابل بازیابی نیست»؛ اگر خاموش، warning «هر دارنده فایل می‌تواند کدها و سوابق شخصی را بخواند»، بدون اجبار رمز. ورودی password+repeat، show toggle، 8..128، password keyboard، clear on cancel/submit. 
۳ انتخاب فایل مقصد SAF و export؛ label «در حال ساخت فایل؛ صفحه را نبند»، indeterminate واقعی، back guard و busy single action. Cancel file picker no success، error expiry/IO/limit مشخص فقط اگر معلوم، retry با انتخاب و رمز تازه؛ موفق پس از write واقعی، «فایل پشتیبان ذخیره شد؛ فایل و رمز را جدا و امن نگه دار»؛ no share auto. 
## بازیابی: review پیش از write
۱ فایل انتخابی JSON/text/octet-stream طبق قرارداد، read bounded و decode، نوع encrypted تشخیص existing magic و password prompt در حافظه. Wrong password or damaged file → هیچ داده تغییر نکرد فقط قبل write؛ retry، Cancel clear bytes. unsupported/corrupt/limit واقعی؛ no attempt repair. Process recreation اگر pending bytes lost، درخواست انتخاب مجدد؛ نه ذخیره رمز یا payload حساس در bundle.
۲ صفحه بررسی تمام‌صفحه به جای dialog بلند، عنوان «چه چیزهایی بازیابی شوند؟»؛ نمایش فقط بخش‌های حاضر و count واقعی، پیش‌فرض فعلی حفظ:
|بخش|پیش‌فرض|اثر|
|---|---|---|
|زنگ‌ها/پروفایل/پلی‌لیست/چالش/QR|در صورت core|کپی با ID mapping و disabled، QR نیاز فعال‌سازی، media relink|
|رویدادهای شخصی core|اگر موجود|طبق merge و reminder disabled|
|ابزار زمان core|اگر preset/record موجود|طبق merge|
|library چهار بخش|هر section دارای count>0|existing identical skip، conflict ID import منتخب را متوقف می‌کند|
|history|اگر count>0|merge retained، شمار واقعی|
|extras (countdown/bedtime/home)|اگر موجود|اعمال تنظیمات انتخابی طبق مدل|
|ظاهر، پوسته، ساعت جهانی|خاموش|تغییر تنظیمات منتخب|
|رفتار زنگ|خاموش|تغییر رفتار موجود|
|شهر/محاسبه شرعی|خاموش|recalculate reminders موجود؛ imported notices جدا|
|فعال‌سازی اعلان شرعی وارداتی|خاموش|فقط اگر prayer selected و notice حاضر|
|اصلاح ساعت مبدأ|خاموش|فقط extras و timeMode موجود، ممکن است reschedule existing alarms|
انتخاب parent با اثر child (prayer off notices=false، extras off timeMode=false). نشان «حفظ تنظیمات فعلی» و «به‌روزرسانی تنظیمات»؛ قبل save وابستگی PLANS برای FOCUS/PROGRESS و mission source unavailable و historical period unchanged. توضیح clear عدم انتقال صوت/active alarm/timer/focus و launcher placement؛ تصاویر فقط اگر included و قابل دسترس. هیچ auto-enable imported alarms/new reminders. 
۳ تایید و اجرا: summary selected بخش‌ها و اثر تنظیمات، «بازیابی انتخابی»؛ busy و جلوگیری دوباره، no fake percent. حفظ ترتیب اجرایی موجود (library/history/extras/core بر اساس BackupScreen/manager، قبل اجرا بررسی transaction contracts). عملیات cross-store اتمیک نیست؛ بخش‌های موفق با failed دیگر ممکن است باقی بمانند، core durable receipt key SHA256 منطقی با complete=false قبل شروع و ID mappings، ظرفیت receipt1000؛ retry همان core پس از interruption no duplicate و needsReview. هیچ rollback سراسری یا retry کورکورانه، هیچ حذف receipt برای bypass. 
۴ صفحه نتیجه: «بازیابی انجام شد» فقط همه بخش‌های انتخابی موفق و receipt معتبر؛ «بخشی از اطلاعات بازیابی شد» اگر failure/needsReview؛ «بازیابی انجام نشد» فقط عدم write احرازشده. فهرست per-section inserted/unchanged/failed/unknown، alarm/profile/playlist/QR count، missingTracks/missingImages، earlier partial needs review، skipped duplicate. اگر نتیجه از source نامعلوم است «نتیجه نیاز به بررسی دارد» نه عدد ساختگی. CTA «بررسی زنگ‌ها»، «اتصال دوباره آهنگ‌ها»، «فعال‌سازی کدهای بیدارباش»، «بررسی سلامت زنگ»، «مشاهده نتیجه» فقط اگر handler معتبر. 
```text
بخشی از اطلاعات بازیابی شد
✓ کتابخانه: ... اضافه / ... بدون تغییر
✓ تاریخچه: ... رکورد
! زنگ‌ها: نیازمند بررسی
! ... آهنگ نیازمند اتصال دوباره
[بررسی زنگ‌ها] [بستن]
```
## راهنمای گوشی جدید
پشتیبان را در دستگاه مبدأ بساز، فایل را خودت منتقل کن (بدون ارسال به سپیده)، رمز را جدا نگه دار؛ در مقصد مرور و انتخاب، review receipt، مجوز صوت و relink با fingerprint title/artist/album/folder/duration فقط match یکتا، URI مبدأ trusted نیست، unresolved repairable؛ QR دوباره اسکن و فعال، زنگ‌های وارداتی خاموش تا بررسی زمان و readiness، برای اتکا تست واقعی و زنگ جایگزین تا تایید. Widget template جدا از نصب launcher. زمان و شهر جدید را بررسی کن؛ گزینه source time mode خودکار فعال نشود. mission source unavailable انتخاب آینده نه remap گذشته. هیچ وعده حفظ active state یا بازگرداندن رمز.
## حالات/دسترسی
empty selection، encrypted locked، password invalid/mismatch، read/error/unsupported/cap/expired، SAF canceled، busy، conflict، partial/complete، unavailable source جدا. UX04 FA/EN «ساخت فایل پشتیبان / Create backup»، «بررسی و بازیابی / Review and restore»، «رمز عبور / Password»، «بازیابی انتخابی / Restore selected»، «بخش‌های بازیابی‌نشده / Not restored». 48dp، font200، RTL، counts local، رمز/فایل machine-safe، status announcement once، no animation روی busy حساس. 
## پذیرش
BK01 legacy/transfer v4 decode/format compatibility؛ BK02 full default و selection validity؛ BK03 encryption default/8..128/repeat/clear/no log؛ BK04 unencrypted privacy warning؛ BK05 bounded 24MiB و no silent truncation/SAF cancel؛ BK06 wrong password/corrupt pre-write؛ BK07 restore default switches/dependencies/counts؛ BK08 library identical/conflicting IDs و history merge؛ BK09 disabled alarms/reminders و explicit adhan/time correction؛ BK10 partial receipt/retry/no duplicate/1000 cap؛ BK11 relink unique/missing QR/photo؛ BK12 no active session/audio/launcher placement promise؛ BK13 process death/busy/back/cancel/result؛ BK14 FA/EN/RTL/font200/TalkBack؛ BK15 upgrade/physical old and new phone restore. BackupCodecTest, BackupJsonGuardTest, BackupPolicyTest, BackupV2Test, HistoryMergeTest, TransferCryptoTest شناسایی؛ اجرا نشده. هیچ تغییر الگوریتم رمز/format/DB/IDs/signature. ریسک افشای رمز/داده، duplicate restore، false success و scheduling effects. وابسته UX06/08/14/16–18/20/23/24.
