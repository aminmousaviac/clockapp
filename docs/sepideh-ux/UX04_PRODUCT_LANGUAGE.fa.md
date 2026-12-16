# UX04 — زبان و ادبیات محصول
وضعیت: طراحی تکمیل؛ در انتظار تصویب یکپارچه و اجرای ماژول‌ها. مبنا 654e73bbc8125dde141eda9e82f67e1ee9895d1e، UX01–03. واژه‌نامه و قواعد در [PRODUCT_LANGUAGE.fa.md](PRODUCT_LANGUAGE.fa.md). نمونه‌های زیر متن پیشنهادی برای همان وضعیت واقعی‌اند، نه تغییر کد.
## ممیزی متن و رجیستر اصلاح
مسیرها نسبت به app/src/main/java/ir/clockapp هستند. خطوط در کامیت مبنا. متن قبلی از سورس یا خلاصه دقیق آن. شناسه‌ها ثابت برای پیگیری.
|ID / شاهد|مشکل یا متن موجود|فارسی پیشنهادی|English proposed|شرط و محل|
|---|---|---|---|---|
|L01 TodayScreen.kt:91 (feature/today)|زمان برنامه‌ریزی‌شده، نه تأیید اجرای زنگ|زمان برنامه‌ریزی‌شده؛ اجرای واقعی هنوز تأیید نشده است.|Scheduled time; delivery is not confirmed.|زیر زمان بعدی؛ هشدار اختلال جدا|
|L02 TodayScreen:93|زنگ‌های فرعی مخفی ممکن است زودتر اجرا شوند|ممکن است یکی از زنگ‌های پنهان، زودتر به صدا درآید.|A hidden smart-alarm ring may sound earlier.|فقط earlierHidden|
|L03 TodayScreen:94|یک جلسه بیدارباش فعال است|یک بیدارباش در حال اجراست.|A wake-up session is active.|فقط activeCount>0|
|L04 TodayScreen:82,101–103|اطلاعات بازنشانی نشده؛ بررسی سلامت|اطلاعات زنگ خوانده نشد. تا بررسی سلامت زنگ، به زنگ دیگری هم تکیه کن.|Couldn't read alarm data. Use a separate alarm until you check alarm health.|خطای خواندن؛ عدم reset فقط در صورت احراز، CTA بررسی سلامت زنگ|
|L05 TodayScreen:92|زمان آینده‌ای برای زنگ پیدا نشد|زنگ دیگری در زمان‌بندی آینده پیدا نشد.|No upcoming ring found.|نه «زنگی نداری» اگر جستجو محدود|
|L06 TodayScreen:152|اعداد خام، متوقف موقت|{running} تایمر فعال، {paused} تایمر در مکث|{running} running, {paused} paused|تعداد محلی، وضعیت دقیق|
|L07 AlarmScreen.kt:110 (feature/alarms)|ذخیره شد؛ مجوز زمان‌بندی را بررسی کن|زنگ ذخیره شد، اما زمان‌بندی نیاز به بررسی دارد.|Alarm saved, but scheduling needs attention.|result=false؛ CTA سلامت زنگ؛ علت مجوز تنها اگر معلوم|
|L08 AlarmScreen:113|همه خطاها: ابتدا زنگ در حال پخش را قطع کن|زنگ ذخیره نشد. دوباره تلاش کن.|Couldn't save the alarm. Try again.|catch عمومی؛ active تشخیص‌داده‌شده: ابتدا بیدارباش فعال را پایان بده|
|L09 AlarmScreen:165|لغو رد فردا|برگرداندن زنگ فردا|Restore tomorrow's alarm|override موجود؛ معکوس «فردا زنگ نزن»|
|L10 AlarmScreen:159|کپی غیرفعال ذخیره شد|کپی زنگ ساخته شد و فعلاً خاموش است.|Alarm copied and left off.|پس از write واقعی|
|L11 AlarmScreen:175,200|date.toString و alarmTime خام|{localDate} / {time} با ارقام منتخب|{localDate} / {time}|فقط display؛ offset و تقویم واقعی|
|L12 WakeGoalPicker.kt:15–16|اطراف این ساعت بیدارم کن|نزدیک این ساعت بیدارم کن|Wake me around this time|قبل و بعد؛ حالت BY_TARGET بدون زنگ بعد از هدف|
|L13 WakeGoalPicker:46|جلسه آینده در محدوده جست‌وجو…|نوبت آینده‌ای پیدا نشد. تاریخ، توقف موقت، تغییر نوبت‌ها یا اوقات شرعی را بررسی کن.|No upcoming ring found. Review the date, pause, exceptions or prayer times.|علت قطعی ادعا نشود|
|L14 WakeGoalPicker:51–52|تاریخ ISO و تعداد خام|{n} نوبت آینده · {date}؛ {elapsed} نوبت گذشته در برنامه نیست.|{n} upcoming rings · {date}; {elapsed} past rings are excluded.|plural و تاریخ محلی|
|L15 WakeGoalPicker:57|پیش‌نمایش محاسباتی، نوبت‌های مصرف‌شده|این پیش‌نمایش بر اساس تنظیمات فعلی است و اجرای زنگ را تضمین نمی‌کند. نوبت‌های گذشته، تعویق‌ها و الگوی روزهای بعد ممکن است متفاوت باشند.|This preview is based on your current settings and does not guarantee delivery. Past rings, snoozes and later daily patterns may differ.|اطلاعات ضروری حفظ|
|L16 ReadinessControls.kt:24–28,51–57 (feature/challenges)|مجوز فعالیت حرکتی داده نشده، دادن مجوز حرکت|مجوز قدم‌شماری فعال نیست؛ فعال‌سازی قدم‌شماری|Step-counting permission is off; Allow activity recognition|مجوز Android درست؛ hardware جدا|
|L17 ReadinessControls:60|جایگزینی ریاضی خاموش و هشدار|چالش جایگزین ریاضی خاموش است. پیش از اتکا به زنگ، دوربین، حسگر یا کد لازم را بررسی کن. توقف اضطراری در دسترس است.|The math alternative is off. Check the required camera, sensor or code before relying on this alarm. Emergency stop is available.|شرط نبود alternative|
|L18 ReadinessControls:91,104|مجوزهای اصلی آماده؛ تضمین نیست|مجوزهای اصلی فعال‌اند. اجرای زنگ روی گوشی را با زنگ آزمایشی بررسی کن.|Core permissions are enabled. Check delivery on your phone with a test alarm.|مجاز تنها flags واقعی؛ تضمین ندارد|
|L19 ReadinessControls:98–100|حداکثر ۱۰۰ فایل بررسی؛ جایگزین|برخی آهنگ‌ها در دسترس نیستند یا هنوز بررسی نشده‌اند (تا ۱۰۰ فایل بررسی می‌شود). / فایل انتخابی در دسترس نیست؛ صدای جایگزین استفاده می‌شود.|Some tracks are unavailable or unchecked (up to 100 files checked). / Selected audio is unavailable; the fallback sound will be used.|PARTIAL با MISSING/PERMISSION جدا|
|L20 ChallengePresentation.kt:85–95|مرحله/دور و تعداد خام|{stages} مرحله · {rounds} دور · {steps} قدم|{stages} stages · {rounds} rounds · {steps} steps|فقط فیلد مربوط به نوع؛ اعداد محلی|
|L21 ChallengePresentation:105|فقط تمرین…|این فقط تمرین است؛ زنگی تنظیم یا قطع نمی‌شود و آمار بیداری ثبت نمی‌شود.|Practice only. No alarms are scheduled or stopped, and no wake-up stats are recorded.|تمرین|
|L22 RingActivity.kt:190–191 (engine/alarm)|تعویق/قطع نوبت، فرصت خام|تعویق زنگ · {minutes} دقیقه / قطع این نوبت · {remaining} فرصت باقی|Snooze · {minutes} min / Stop this ring · {remaining} left|فقط canSkip؛ عدم تغییر command|
|L23 RingActivity:197,203–207|گزینه‌های دیگر · اضطراری|توقف اضطراری؛ فقط این نوبت قطع می‌شود. بیداری تأیید نمی‌شود و زنگ‌های بعدی باقی می‌مانند. اگر انجام چالش ممکن نیست از این گزینه استفاده کن.|Emergency stop; only this ring stops. Wakefulness is not confirmed, and future rings remain scheduled. Use this if you cannot complete the challenge.|حفظ countdown پنج ثانیه و شرط واقعی، CTA «{n} ثانیه صبر کن»/«توقف اضطراری»|
|L24 RingActivity:215–218|بیداری تأیید شد|بیداری تأیید شد؛ بررسی بعدی: {time} / بررسی دیگری تنظیم نشده است.|Wakefulness confirmed; Next check: {time} / No further checks scheduled.|فقط success واقعی|
|L25 RingService.kt:262–274|Clock App، عنوان دوزبانه و action انگلیسی|سپیده / زنگ فعال است / هنوز بیداری؟ / تایمر تمام شد / در حال بررسی زنگ…|Sepideh / Alarm is ringing / Still awake? / Timer complete / Checking alarm…|یک زبان، branch prompting/escalated جدا و دقیق؛ actionهای «باز کردن چالش»، «بیدارم»، «تعویق زنگ»، «قطع این نوبت» معادل انگلیسی؛ گیت‌ها و ID unchanged|
|L26 PlaylistAudition.kt:48–51 (feature/music)|حجم زنگ سیستم/حجم رسانه|بلندی صدای زنگ گوشی: {current} از {max}. نمونه با صدای رسانه پخش می‌شود؛ بلندی زنگ واقعی ممکن است متفاوت باشد. صدای گوشی تغییر نمی‌کند.|Phone alarm volume: {current} of {max}. The sample uses media volume; actual alarm loudness may differ. Phone volume is not changed.|نسبت واقعی و هشدار صفر|
|L27 TaskEditor.kt:120 (feature/planner)|تاریخ‌ها، مبنای یادآوری، فاصله تکرار…|مهلت انجام را انتخاب کن. / تاریخ پایان نباید پیش از شروع باشد. / فاصله تکرار را بررسی کن.|Choose a due date. / The end date cannot be before the start. / Check the repeat interval.|نمونه فقط شرط واقعی field validation؛ UX11 تعیین دقیق؛ fallback «اطلاعات مشخص‌شده را بررسی کن»|
|L28 TaskEditor:128|پیش‌نویس هنوز در دسترس است|کار ذخیره نشد. تغییراتت در همین صفحه باقی مانده‌اند.|Couldn't save the task. Your edits are still here.|فقط draft حفظ‌شده|
|L29 TaskEditor:146|صندوق ورودی|کارهای بدون فهرست|Inbox|صرفاً label برای listId null|
|L30 FocusScreen.kt:113 (feature/focus)|عملیات ناموفق؛ زنگ فعال، ذخیره و انتخاب‌ها|عملیات انجام نشد. دوباره تلاش کن.|Couldn't complete the action. Try again.|علت مشخص فقط branch معلوم؛ active: ابتدا زنگ فعال را پایان بده|
|L31 FocusScreen:167|اندروید ممکن است اعلان مرحله را با تأخیر اجرا کند|ممکن است اعلان تغییر مرحله دیر برسد، اما زمان تمرکز جداگانه اندازه‌گیری می‌شود.|Phase notifications may arrive late, but focus time is measured independently.|exact=false|
|L32 FocusScreen:178|پایان زودهنگام و تاریخچه|زمان تمرکز و استراحت ثبت‌شده، حتی با پایان زودتر، در تاریخچه می‌ماند.|Recorded focus and break time stays in history, even if you end early.|confirm finish نه delete|
|L33 MissionsScreen.kt:53–57 (feature/activity)|تعاریف محاسباتی در مسیر عادی|بیداری نزدیک ساعت هدف / انجام چالش واقعی / تکمیل کار / زمان تمرکز / ثبت عادت|Wake near your target / Complete a real challenge / Finish tasks / Focus time / Log habits|خلاصه؛ جزئیات دقیق ±۵ دقیقه، یک روز چالش، رخداد مستقل، بدون مکث، درصد روزهای واجدشرایط حفظ|
|L34 MissionsScreen:105–108|سیستم پیشرفت غیرفعال است|پیشرفت من اختیاری است. امتیازها و پیشرفت مأموریت از زمان فعال‌سازی ثبت می‌شوند.|My progress is optional. Points and mission progress start when you enable it.|CTA فعال‌سازی پیشرفت / Enable progress|
|L35 MissionsScreen:141|تغییر هدف و دوره|تغییر هدف، دوره یا روزهای مأموریت از دوره بعد اعمال می‌شود. خاموش کردن، مأموریت این دوره را رد می‌کند.|Changes to the goal, period or schedule apply next period. Turning it off declines the current period.|اثر حقیقی؛ «رد» در جزئیات، عنوان «این دوره را نمی‌خواهم»|
|L36 ActivityPreferencesPanel.kt:43–45 (feature/settings)|XP و تعداد خام|مجموع امتیاز: {xp}؛ امتیاز امروز: {today}؛ فعالیت‌های ثبت‌شده: {n}|Total XP: {xp}; Today's XP: {today}; Recorded activities: {n}|ClockFormat/گروه‌بندی|
|L37 WidgetProfileControls.kt:30–38 (feature/widget)|واقعی، لانچر و dp|اندازه گزارش‌شده گوشی / اندازه نمونه؛ پیش‌نمایش با همان طرح ویجت ساخته شده است. اندازه نوشته و حاشیه صفحه اصلی ممکن است متفاوت باشد.|Reported widget size / Sample size; The preview uses the widget's renderer. Home-screen padding and text size may differ.|فقط actual renderer؛ ابعاد دقیق در جزئیات|
|L38 WidgetProfileControls:57|اعمال الگو/کپی پیش‌نویس|تنظیمات در پیش‌نویس این ویجت کپی می‌شود. ویجت مبدأ و یادآوری‌های شرعی تغییر نمی‌کنند.|Settings are copied into this widget's draft. The source widget and prayer reminders are unchanged.|قبل Save|
|L39 PrayerTable.kt:67 (feature/prayer)|تخمینی/ناموجود/اختلاف روز|* زمان تخمینی؛ — زمان ناموجود؛ عدد علامت‌دار یعنی اختلاف روز. با جدول رسمی معتبر محل خود مقایسه کن.|* Estimated; — unavailable; a signed number indicates the day offset. Check a trusted official local timetable.|معنی علائم حفظ|
|L40 IranTimeSettings.kt:72,78|زمان مطلق، اثر تغییر|سپیده آفلاین است و نمی‌تواند اشتباه بودن ساعت واقعی گوشی را تشخیص دهد. / زنگ‌ها و یادآوری‌های آینده دوباره محاسبه می‌شوند؛ زمان‌هایی که به گذشته می‌روند ممکن است اجرا نشوند.|Sepideh is offline and cannot determine the correct time if the phone clock is wrong. / Future alarms and reminders will be recalculated; targets moved into the past may not ring.|ادامه هشدار: ویجت، ساعت گوشی/تایمر elapsed تغییر نمی‌کند، بررسی زنگ بعدی، زنگ جایگزین، توقف زنگ فعال|
|L41 BackupScreen.kt:81 (feature/backup)|خطای کلی، سقف ۲۴ MB|فایل پشتیبان ذخیره نشد. فضای آزاد و سقف ۲۴ مگابایت را بررسی کن؛ می‌توانی عکس‌ها یا تاریخچه را جدا ذخیره کنی.|Couldn't save the backup. Check free space and the 24 MB limit; try saving photos or history separately.|خطای عمومی، نه علت قطعی؛ داده مبدأ بررسی شود|
|L42 BackupScreen:110|رمز و خطر حریم|رمز فراموش‌شده قابل بازیابی نیست. / بدون رمز، هر کسی که فایل را داشته باشد می‌تواند کدها و سوابق شخصی را بخواند.|Forgotten passwords cannot be recovered. / Without a password, anyone with the file can read the codes and personal records.|branch encrypted/unencrypted|
|L43 BackupScreen:133|صوت و جلسه فعال منتقل نمی‌شود|فایل‌های صوتی، زنگ‌ها و تایمرها و جلسات تمرکز در حال اجرا و جای ویجت در صفحه اصلی منتقل نمی‌شوند. صداها را دوباره انتخاب کن؛ زنگ‌ها و یادآوری‌های جدید واردشده خاموش می‌مانند.|Audio files, active alarm/timer/focus sessions and widget placement are not transferred. Select audio again; imported alarms and new reminders remain off.|تفاوت تنظیم زنگ و اجرای فعال|
|L44 BackupScreen:149|رمز اشتباه یا فایل آسیب‌دیده|رمز درست نیست یا فایل آسیب دیده است. هنوز اطلاعاتی تغییر نکرده است.|Incorrect password or damaged file. No data has been changed.|فقط decode قبل write|
|L45 BackupScreen:217|بازیابی به‌صورت جزئی|بخشی از اطلاعات بازیابی شد. بخش‌های انجام‌شده و انجام‌نشده را ببین.|Some data was restored. Review what was and wasn't restored.|رسید بخش‌به‌بخش، نه تکرار کورکورانه|
|L46 TourGuide.kt:68 (feature/onboarding)|راهنمای اختیاری صفحه‌های واقعی|با سپیده آشنا شو؛ هر وقت خواستی راهنما را ببند. تنظیماتت تغییر نمی‌کند.|Get to know Sepideh. Close the tour anytime; your settings won't change.|فقط view-only؛ فعلاً نه|
|L47 TourGuide:48 / SpotlightTour:123|شماره مرحله خام|مرحله {current} از {total}|Step {current} of {total}|تعداد واقعی مرحله، ارقام محلی|
## ماتریس پوشش ماژول‌های بعدی
UX05 امروز: L01–06؛ UX06/07 زنگ/هوشمند L07–15 و L18–19؛ UX08 چالش/رینگ L16–25؛ UX09 ابزارهای ساعت (تایمر، کرنومتر، زمان شهر، عدد مستقل)؛ UX10 تقویم/شمارش (تاریخ/تکرار/یادآوری، ICS machine-safe)؛ UX11 L27–29 و وضعیت کار؛ UX12 عادت/هدف و استراحت؛ UX13 L30–32؛ UX14 L33–36؛ UX15 گزارش، داده خالی ≠ صفر، واحد و دوره؛ UX16 L39 و اذان/خواب؛ UX17 L37–38؛ UX18 L36/L40 و ظاهر/زبان؛ UX19 L41–45 و QR؛ UX20 L46–47؛ UX21/22 feedback/semantics؛ UX23 locale resolver/notification/format و regression؛ UX24 تست کاربر. این رجیستر نمونه‌های مستند است، نه استخراج کامل همه رشته‌ها؛ هر ماژول باید تمام متن‌های مرتبط خود را با کلید و state پوشش دهد.
## وایرفریم معنایی و تعامل
```text
زنگ ذخیره شد
زمان‌بندی نیاز به بررسی دارد.
[بررسی سلامت زنگ]
```
```text
توقف اضطراری
فقط این نوبت قطع می‌شود.
بیداری تأیید نمی‌شود و زنگ‌های بعدی باقی می‌مانند.
[انصراف] [۵ ثانیه صبر کن → توقف اضطراری]
```
```text
بخشی از اطلاعات بازیابی شد
✓ بخش‌های موفق (از رسید واقعی)
! بخش‌های ناموفق (از رسید واقعی)
[مشاهده نتیجه] [بستن]
```
ظاهر هر پیام از StatusNotice/Field/Dialog سیستم UX03؛ رنگ نقش معنایی، آیکن، متن خوانا و اقدام. CTA فقط اگر handler معتبر؛ screen reader عنوان/وضعیت/اقدام را می‌خواند، اعلان تکراری هر ثانیه ممنوع؛ countdown دیداری و دسترسی مناسب بدون مزاحمت. RTL/LTR، فونت ۲۰۰٪ و خط شکسته، بدون حذف متن ایمنی. انیمیشن پیام مطابق UX21، به هیچ عنوان تأخیر جدید روی زنگ.
## معیار پذیرش
|ID|معیار و تست پیشنهادی|
|---|---|
|PL01|همه رشته‌های authored در صفحه‌های تغییرکرده زوج FA/EN، key/params یکسان، هیچ رشته untranslated جز استثنای مستند؛ review/lint|
|PL02|واژگان مرجع در ناوبری، صفحه، اعلان، راهنما و جستجو یکسان؛ ۲۷ ID/alias قدیمی حفظ؛ FeatureSearchTest|
|PL03|ClockFormat.digits تبدیل هر سه مجموعه رقم، UI عمومی و انتخاب مستقل ساعت/ویجت؛ PersianCalendarTest + snapshot|
|PL04|زمان 00/12/18، ۱۲/۲۴، تاریخ شمسی/میلادی/هر دو، DST/منطقه/زمان ایران بدون تغییر منطق؛ JVM/physical|
|PL05|ورودی عددی FA/AR/EN و قالب اعشار/درصد/تعداد/صفر/جمع صحیح، Bidi isolation؛ تست پارامتری|
|PL06|QR/URI/UUID/HEX/version/نام کاربر/رمز/جواب تایپی/فایل ماشین‌خوان unchanged، roundtrip؛ regression|
|PL07|ذخیره موفق، ناموفق و scheduling pending متن جدا؛ وضعیت سلامت هر flag، hidden rings، خطای خواندن، no false guarantee؛ alarm tests|
|PL08|چهار عمل زنگ distinct، command و gating/تأخیر اضطراری بدون تغییر؛ RingActivity/Service test + phone|
|PL09|اعلان و اکشن در زبان درست با cold start/reboot/Direct Boot fallback، بدون blocking و تغییر channel/intent؛ physical|
|PL10|پیام‌های فرم بر اساس علت واقعی؛ unknown error بدون حدس، draft و cancel حفظ؛ instrumentation|
|PL11|پشتیبان رمز/حریم/سقف/فایل صوتی/restore جزئی و receipt صحیح؛ backup regression|
|PL12|پیشرفت opt-in، no punishment، تمرین بدون XP، دوره بعد و استراحت؛ ledger/mission tests|
|PL13|پیش‌نمایش ویجت/زنگ و صوت با برچسب نمونه/واقعی و نتیجه launcher؛ actual provider/regression|
|PL14|FA/EN، 320dp، font200، TalkBack، RTL، no clipping، اعلان معنی‌دار؛ UX22/24|
|PL15|۵ کاربر تازه‌کار، حداقل ۴ نفر بتوانند تفاوت تعویق/قطع/تأیید، نتیجه restore ناقص و زمان هدف را بدون راهنمایی توضیح دهند؛ UX24 (هدف نه نتیجه)|
## شواهد فنی و محدودیت
ClockFormat در engine/calendar/PersianCalendar.kt:49–80، تست formats در PersianCalendarTest، ClockOptions.digits مستقل؛ SettingsStore کلید language و AppLanguage پیش‌فرض EN، shortcut strings FA/EN و app_name ثابت. RingService:260–275 اعلان دوزبانه/اکشن انگلیسی، بدون تغییر channel ID؛ زبان ذخیره‌شده برای مسیر قفل/بوت باید قبل اجرا با تست ایمنی احراز شود، اگر در دسترس نبود fallback امن تک‌زبانه؛ هیچ I/O اضافه در مسیر حساس. FeatureSearchTest قبلاً UX02 خوانده شد، PersianCalendarTest خوانده شد، اجرا نشد. کدهای محلی local/cl/ct/mt پراکنده؛ registry پیشنهادی فقط لایه ارائه. هیچ تغییر runtime، نسخه، manifest، مدل، داده، امضا یا release. هیچ ادعای تکمیل ترجمه سطر به سطر یا قبولی تست دستگاه.
