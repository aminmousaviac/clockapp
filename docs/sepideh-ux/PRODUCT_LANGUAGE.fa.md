# PRODUCT_LANGUAGE.fa — زبان محصول سپیده ۲.۱
وضعیت: طراحی پیشنهادی برای تصویب یکپارچه؛ نه تغییر رشته یا رفتار اجرایی. مبنا UX01–03، کامیت 654e73bbc8125dde141eda9e82f67e1ee9895d1e.
## ۱. صدای محصول
آرام، دقیق، کوتاه، طبیعی، غیرقضاوتی و قابل اعتماد. خطاب مفرد محترمانه و فعل ساده: «انتخاب کن»، «بررسی کن»، «ذخیره کن». نه لحن اداری («می‌باشد»، «مبذول فرمایید»)، نه محاوره شکسته («بزنش»، «اوکیه»)، نه شخصیت مصنوعی («سپیده از تو ناامید شد»). انگلیسی plain language و sentence case؛ فعل روشن، بدون ترجمه تحت‌اللفظی. برند ثابت «سپیده | Sepideh»؛ شعار پیشنهادی صرفاً معرفی «آغازی آرام برای هر روز / A calm start to every day»، نه در هشدارهای ایمنی. هر عنوان ترجیحاً ۱–۴ واژه، توضیح ۱–۲ جمله، بدون سقف اجباری که هشدار ضروری حذف شود. متن دکمه فعل+هدف در صورت ابهام؛ نه «OK» برای حذف یا اعمال اثر. نقطه پایان برای جمله کامل، نه عنوان یا برچسب. ویرگول فارسی «،»، نیم‌فاصله، «ی» و «ک» فارسی در رشته authored، بدون تغییر متن واردشده کاربر. از علامت تعجب مکرر و emoji در پیام خطا و زنگ اجتناب.
## ۲. واژه‌نامه مرجع FA/EN (واحد معنایی، نه جایگزینی ماشینی)
|شناسه مفهومی|فارسی|English|تمایز یا مترادف جستجو|
|---|---|---|---|
|nav.today|امروز|Today|خانه، daily overview|
|nav.alarms|زنگ‌ها|Alarms|بیدارباش، alarm clock|
|nav.clock|ساعت|Clock|نه زنگ|
|nav.plans|برنامه‌ها|Plans|برنامه‌ریز، planner|
|nav.more|بیشتر|More|ابزارها|
|alarm.new|زنگ جدید|New alarm|افزودن زنگ|
|alarm.edit|ویرایش زنگ|Edit alarm| |
|alarm.save|ذخیره زنگ|Save alarm| |
|alarm.next|زنگ بعدی|Next alarm|زمان واقعی برنامه‌ریزی‌شده|
|alarm.target|ساعت هدف بیداری|Wake-up target|با اولین/بعدی یکی نیست|
|alarm.first|اولین زنگ|First ring|نوبت اول|
|alarm.last|آخرین زنگ|Last ring|نوبت آخر|
|alarm.single|زنگ معمولی|Single alarm|یک نوبت|
|alarm.smart|بیدارباش هوشمند|Smart wake-up|چند فرصت؛ نه سنجش خواب|
|alarm.by|تا این ساعت بیدارم کن|Wake me by this time|زنگ بعد از هدف ندارد|
|alarm.around|نزدیک این ساعت بیدارم کن|Wake me around this time|قبل و بعد|
|alarm.custom|زمان‌بندی دلخواه|Custom schedule|بازه پیشرفته|
|alarm.window|بازه بیدارباش|Wake-up window|قبل/بعد هدف|
|alarm.slot|نوبت زنگ|Ring|نه جلسه/رخداد فنی|
|alarm.chances|فرصت‌های بیداری|Wake-up chances|تعداد نوبت‌های برنامه|
|alarm.repeat|تکرار|Repeat| |
|alarm.exception|تغییر یک نوبت|Change one occurrence|استثنا در جزئیات|
|alarm.skipDate|فردا زنگ نزن|Skip tomorrow|برخلاف قطع نوبت فعال|
|alarm.skip|قطع این نوبت|Stop this ring|نوبت فعلی؛ عدم تأیید بیداری|
|alarm.snooze|تعویق زنگ|Snooze|بعداً دوباره زنگ؛ مطابق engine|
|alarm.snoozeLimit|تعداد تعویق‌های مجاز|Snooze limit|سهمیه فقط توضیح تخصصی|
|alarm.skipLimit|تعداد قطع‌های مجاز|Skip limit| |
|alarm.check|بررسی بیداری|Wake-up check|پرسش پس از تأیید، نه ردیابی خواب|
|alarm.confirm|بیدارم|I'm awake|فقط تأیید واقعی مجاز|
|alarm.emergency|توقف اضطراری|Emergency stop|نه پایان همه زنگ‌ها|
|alarm.health|سلامت زنگ|Alarm health|مجوز/صدا/باتری/زمان‌بندی|
|alarm.readiness|آمادگی زنگ|Alarm readiness|نه تضمین اجرا|
|alarm.test|زنگ آزمایشی|Test alarm|بدون امتیاز/آمار واقعی|
|alarm.profile|پروفایل زنگ|Alarm profile|گروه زنگ‌های مستقل؛ الگو مترادف جستجو نه نام داده|
|alarm.behavior|رفتار زنگ|Alarm behavior| |
|alarm.appearance|ظاهر بیدارباش|Alarm screen appearance| |
|alarm.sound|صدای زنگ|Alarm sound| |
|alarm.volume|بلندی صدای زنگ|Alarm volume|نه حجم صدا|
|alarm.ramp|افزایش تدریجی صدا|Gradual volume increase| |
|alarm.fallback|صدای جایگزین|Fallback sound| |
|alarm.preview|پیش‌نمایش بیدارباش|Alarm screen preview|شبیه‌سازی، بدون پخش زنگ واقعی|
|challenge.title|چالش بیدارباش|Wake-up challenge| |
|challenge.math|ریاضی|Math|حل عبارت|
|challenge.memory|حافظه|Memory|الگو|
|challenge.puzzle|پازل عددی|Number puzzle| |
|challenge.steps|قدم‌زدن|Steps|قدم‌شمار|
|challenge.typing|تایپ عبارت|Typing| |
|challenge.qr|کد بیدارباش (QR)|Wake-up QR code|نه رمز پشتیبان|
|challenge.single|یک چالش|Single challenge| |
|challenge.random|انتخاب تصادفی|Random selection| |
|challenge.combined|چالش‌های ترکیبی|Combined challenges| |
|challenge.round|دور|Round|تکرار در یک چالش|
|challenge.stage|مرحله|Stage|مرحله مجموعه|
|challenge.practice|تمرین چالش|Practice challenge|بدون امتیاز بیدارباش|
|challenge.set|مجموعه چالش|Challenge set|playlist چالش؛ نه موسیقی|
|challenge.activate|فعال‌سازی کد|Activate code|اسکن واقعی لازم مطابق engine|
|challenge.alternative|چالش جایگزین ریاضی|Math alternative|فقط اگر مجاز|
|clock.world|ساعت جهانی|World clock| |
|clock.convert|تبدیل ساعت شهرها|Time zone converter|اختلاف ساعت|
|clock.desk|ساعت رومیزی|Desk clock| |
|clock.face|نوع ساعت|Clock face|دیجیتال/عقربه‌ای/ورقه‌ای|
|tool.timer|تایمر|Timer| |
|tool.stopwatch|کرنومتر|Stopwatch|زمان‌سنج|
|tool.lap|دور|Lap|ثبت دور|
|tool.countdown|شمارش معکوس رویداد|Event countdown|با تایمر مستقل|
|tool.bedtime|یادآوری خواب|Bedtime reminder|زنگ بیدارباش نیست|
|tool.preset|الگو|Preset|تایمر/تمرکز؛ با پروفایل فرق دارد|
|calendar.title|تقویم|Calendar| |
|calendar.event|رویداد|Event|اتفاق زمان‌دار؛ کار نیست|
|calendar.new|رویداد جدید|New event| |
|calendar.reminder|یادآوری|Reminder|رفتار واقعی اعلان یا زنگ مطابق انتخاب|
|calendar.allDay|تمام روز|All day| |
|calendar.ics|فایل تقویم (ICS)|Calendar file (ICS)| |
|task.title|کارها|Tasks|وظیفه، todo|
|task.new|کار جدید|New task| |
|task.due|مهلت انجام|Due date| |
|task.dueTime|ساعت مهلت|Due time| |
|task.list|فهرست|List| |
|task.project|پروژه|Project|نوع داده واقعی حفظ|
|task.inbox|کارهای بدون فهرست|Inbox|نام نمایشی؛ ID تغییر نکند|
|task.subtask|زیرکار|Subtask|چک‌لیست|
|task.priority|اولویت|Priority| |
|task.open|انجام‌نشده|To do| |
|task.inProgress|در حال انجام|In progress| |
|task.completed|انجام‌شده|Completed| |
|task.cancelled|لغوشده|Cancelled| |
|task.archived|بایگانی‌شده|Archived|آرشیو، متفاوت از حذف|
|habit.title|عادت‌ها و هدف‌ها|Habits & goals| |
|habit.record|ثبت پیشرفت|Log progress| |
|habit.rest|روز استراحت|Rest day|بدون تنبیه|
|habit.reached|به هدف رسیدی|Goal reached|فقط پس از داده معتبر|
|focus.title|مرکز تمرکز|Focus|Focus studio مترادف جستجو|
|focus.start|شروع تمرکز|Start focus| |
|focus.pomodoro|پومودورو|Pomodoro| |
|focus.deep|تمرکز عمیق|Deep focus| |
|focus.flow|تمرکز آزاد|Flow focus| |
|focus.session|جلسه تمرکز|Focus session| |
|focus.break|استراحت|Break| |
|focus.pause|مکث|Pause| |
|focus.resume|ادامه|Resume| |
|focus.end|پایان جلسه|End session|نه حذف سابقه|
|focus.link|ارتباط با کار یا هدف|Link to a task or goal|اختیاری|
|progress.title|پیشرفت من|My progress| |
|progress.xp|امتیاز تجربه (XP)|Experience points (XP)|در نمایش کوتاه «امتیاز»|
|progress.level|سطح|Level| |
|progress.medal|مدال|Medal|برنزی/نقره‌ای/طلایی|
|progress.earned|کسب‌شده|Earned| |
|progress.inProgress|در مسیر|In progress|نه قفل‌شده|
|progress.mission|مأموریت|Mission|هدف انتخابی؛ اختیاری|
|progress.record|رکورد شخصی|Personal record| |
|progress.activeWeek|هفته فعال|Active week|۳ روز فعالیت دلخواه مطابق منطق فعلی|
|progress.streak|استمرار هفتگی|Active-week streak|نه جریمه روزانه|
|report.title|گزارش‌ها|Reports|آمار/تاریخچه جستجو|
|report.history|تاریخچه|History|ثبت‌های گذشته|
|report.noData|هنوز داده‌ای ثبت نشده|No records yet|نه صفر عملکرد|
|prayer.title|اوقات شرعی|Prayer times| |
|prayer.adhan|پخش اذان|Adhan playback|نه هر اعلان|
|prayer.method|روش محاسبه|Calculation method| |
|prayer.offset|اصلاح دقیقه‌ای|Minute adjustment| |
|prayer.estimated|زمان تخمینی|Estimated time| |
|prayer.unavailable|زمان ناموجود|Time unavailable|نه صفر|
|widget.title|ویجت‌ها|Widgets|ابزارک، ویجت‌های من|
|widget.gallery|گالری طرح‌ها|Design gallery| |
|widget.template|الگوی ویجت|Widget template|ذخیره الگو ≠ نصب|
|widget.preview|پیش‌نمایش|Preview|نمونه یا ابعاد گزارش‌شده گوشی|
|widget.actual|اندازه گزارش‌شده گوشی|Reported widget size|نه تضمین ظاهر لانچر|
|widget.sample|اندازه نمونه|Sample size|کوچک/متوسط/بزرگ|
|widget.add|افزودن ویجت|Add widget|درخواست/تأیید لانچر|
|widget.private|نمایش عنوان‌های شخصی|Show private titles|انتخاب صریح|
|theme.title|پوسته|Theme|تم، ظاهر|
|theme.palette|پالت رنگ|Color palette| |
|theme.custom|پوسته دلخواه|Custom theme| |
|theme.system|هماهنگ با گوشی|Follow system| |
|theme.opacity|شفافیت|Opacity|در کنترل دقیق «تیرگی کارت» اگر درصد opacity است؛ ۱۰۰٪ کاملاً مات|
|settings.title|تنظیمات|Settings| |
|settings.language|زبان برنامه|App language| |
|settings.iranTime|تنظیم ساعت ایران|Iran time settings|اصلاح منطقه زمانی، نه همگام‌سازی اینترنتی|
|settings.exact|مجوز زنگ دقیق|Exact alarm permission| |
|settings.fullscreen|نمایش زنگ روی صفحه قفل|Full-screen alarm access| |
|backup.title|پشتیبان‌گیری و بازیابی|Backup & restore|بکاپ|
|backup.create|ساخت فایل پشتیبان|Create backup| |
|backup.restore|بازیابی اطلاعات|Restore data| |
|backup.selective|انتخاب بخش‌های بازیابی|Choose what to restore| |
|backup.encrypted|محافظت با رمز عبور|Password protection| |
|backup.partial|بازیابی ناقص|Partial restore|نتیجه بخش‌به‌بخش|
|music.title|موسیقی|Music| |
|music.playlist|پلی‌لیست موسیقی|Music playlist| |
|music.clip|بازه پخش|Audio clip|برش بدون حذف فایل منبع|
|music.sample|پخش نمونه|Play sample|صدای رسانه، نه زنگ واقعی|
|guide.title|راهنمای سپیده|Sepideh guide| |
|guide.tour|آشنایی با برنامه|Guided tour|راهنمای شناور مترادف|
|guide.skip|فعلاً نه|Not now| |
|common.save|ذخیره|Save|در فرم اصلی با هدف مشخص|
|common.cancel|انصراف|Cancel| |
|common.back|بازگشت|Back| |
|common.close|بستن|Close| |
|common.retry|دوباره تلاش کن|Try again| |
|common.delete|حذف|Delete|مخرب، مفعول مشخص|
|common.archive|بایگانی|Archive| |
|common.apply|اعمال|Apply|تغییر فعلی یا پیش‌نویس باید صریح|
|common.discard|صرف‌نظر از تغییرات|Discard changes| |
|common.keepEditing|ادامه ویرایش|Keep editing| |
|common.done|تمام|Done|پس از نتیجه واقعی|
## ۳. اعداد، تاریخ، زمان و جهت
- رشته‌های authored فارسی: ۰۱۲۳۴۵۶۷۸۹؛ انگلیسی 0123456789. در ساعت/ویجت/صفحه زنگ گزینه مستقل ClockDigits و 12/24/تقویم/زبان را بر ترجیح عمومی مقدم بدان؛ هیچ migration اجباری. در UI عمومی FA فارسی، EN لاتین. ClockFormat.digits موجود ورودی لاتین/فارسی/عربی را تبدیل می‌کند؛ wrapper ProductFormat پیشنهادی فقط لایه ارائه. ورودی عددی قبل parse normalize به ASCII؛ متن کاربر، QR payload، URI، مسیر فایل، HEX، UUID، version، JSON/ICS/CSV ماشین‌خوان، رمز و جواب تایپ چالش دست‌نخورده، مگر قرارداد موجود اعتبارسنجی خودش. نمونه: نام فایل Sepideh-backup.json، نسخه 2.1.0، #236B59؛ با Bidi isolation نه تغییر محتوا. از تبدیل کل متن ترکیبی با داده کاربر اجتناب؛ فقط پارامتر عددی تولید برنامه.
- ساعت ۰۶:۳۰ (24h) و در 12h برچسب «ق.ظ»/«ب.ظ» یا «صبح»/«عصر» با حفظ معنی نیمه‌شب/ظهر؛ EN 06:30 AM/PM. انتخاب عدد و تقویم مستقل. تاریخ شمسی «چهارشنبه، ۲۵ آذر ۱۴۰۵»، کوتاه «۱۴۰۵/۰۹/۲۵»؛ میلادی برچسب صریح وقتی هر دو نمایش داده می‌شوند؛ هیچ تغییر LocalDate/zone/epoch. ساعت هدف محاسبه منطقه زمانی واقعی سپیده؛ زمان شهر و زمان دستگاه را متمایز کن.
- تعداد «۱ نوبت»، «۳ نوبت»، EN 1 ring/3 rings؛ صفر با وضعیت واقعی «زنگی تنظیم نشده» فقط اگر داده موفق و واقعاً خالی. گروه‌بندی فارسی «۱٬۲۵۰ امتیاز»، اعشار «۲٫۵ ساعت»، درصد «۶۵٪»، EN 1,250 / 2.5 / 65%. نسبت «۳ از ۵» بهتر از slash RTL؛ زمان/HEX/کد با جهت LTR محدود، متن فارسی RTL؛ خود رشته ذخیره تغییر نکند. متن صفحه‌خوان با واحد و معنی نه صرفاً علامت. شمارنده محدودیت و ثانیه اضطراری گردکردن واقعی موتور، نه محاسبه تازه یا تغییر تأخیر.
- جمع انگلیسی بر اساس عدد (zero/one/other) و فارسی اسم بعد عدد مفرد؛ از string concatenation پراکنده پرهیز. نمونه «{n} دقیقه تا زنگ بعدی» و “{n} minute(s) until the next alarm” در پیاده‌سازی plural صحیح، نه نمایش (s). فرمت locale-independent برای فایل و موتور.
## ۴. الگوی پیام‌ها
|حالت|قاعده|نمونه FA / EN|
|---|---|---|
|عنوان|اسم مقصد|زنگ‌ها / Alarms|
|CTA|فعل + مفعول|ذخیره زنگ / Save alarm|
|خالی|واقعیت + اقدام|هنوز زنگی تنظیم نکرده‌ای. / No alarms yet. + زنگ جدید / New alarm|
|در حال انجام|عمل واقعی|در حال ذخیره… / Saving…|
|موفق|نتیجه احرازشده|کار ذخیره شد. / Task saved.|
|خطای مشخص|علت معلوم + راه حل|مجوز دوربین فعال نیست. / Camera permission is off. + فعال‌سازی دوربین / Allow camera|
|خطای نامعلوم|عدم قطعیت + retry|ذخیره انجام نشد. دوباره تلاش کن. / Couldn't save. Try again.|
|خطای خواندن|عدم حذف/بازنشانی فقط اگر قرارداد تضمین می‌کند|اطلاعات زنگ خوانده نشد. / Couldn't read alarm data.|
|هشدار|اثر و اقدام|ممکن است زنگ با تأخیر اجرا شود. / The alarm may be delayed.|
|تأیید حذف|مفعول و اثر|این زنگ و زمان‌بندی آن حذف شود؟ / Delete this alarm and its schedule?|
|عمل جزئی|تعداد و بخش موفق/ناموفق|بخشی از اطلاعات بازیابی شد. / Some data was restored.|
|مجوز|هدف قبل درخواست، عدم اجبار بی‌مورد|برای اسکن کد بیدارباش، دوربین لازم است. / Camera access is needed to scan your wake-up code.|
|پیشرفت|دلگرمی بدون قضاوت|به سطح بعدی نزدیک‌تر شدی. / You're closer to the next level.|
پیام‌های «هیچ داده‌ای تغییر نکرد» فقط برای مسیر pre-write یا rollback احرازشده؛ پیام «پیش‌نویس حفظ شد» فقط اگر state واقعاً باقی است. خطاهای catch-all علت قطعی ندارند؛ «ابتدا زنگ فعال را پایان بده» تنها در branch تشخیص active، نه همه exceptionها. UI ذخیره ≠ زمان‌بندی موفق ≠ اجرای واقعی. صحت پیام از اختصار مهم‌تر.
## ۵. قرارداد متن ایمنی و حریم
پیش‌بینی زمان زنگ، وضعیت مجوز، زنگ آزمایشی و وضعیت صدا با داده واقعی. «آماده» فقط پیش‌نیازهای بررسی‌شده، نه تضمین؛ در خطاهای بازیابی زنگ از زنگ جایگزین تا بررسی استفاده شود. تعویق، قطع نوبت، تأیید بیداری، توقف اضطراری (فقط نوبت فعلی، نه تأیید، نوبت‌های بعد باقی) چهار معنای جدا. هیچ حذف هشدار قفل/باتری/زمان/چالش/QR/فایل صدا/اذان یا محدودیت آفلاین. تمرین/پیش‌نمایش نه زنگ واقعی نه امتیاز بیداری؛ در تمرین چالش عبارت نمایش‌داده‌شده به‌صورت خودکار تغییر نکند. گزارش‌های پیشرفت اختیاری، داده قبل opt-in امتیاز جدید نمی‌گیرد، خاموش کردن سوابق را پاک نمی‌کند طبق رفتار موجود؛ استراحت بخشی از برنامه؛ تغییر هدف مأموریت دوره بعد؛ اصلاح داده ممکن است رکورد/مدال تغییر دهد؛ نه ادعای مدال دائمی. پشتیبان رمز فراموش‌شده قابل بازیابی نیست، بدون رمز اطلاعات خصوصی خواندنی است، سقف ۲۴ MB، رسانه صوتی/جلسه فعال/جای ویجت منتقل نمی‌شود؛ restore انتخابی و ناقص، فعال‌سازی QR و اعلان وارداتی صریح؛ پیام وضعیت از رسید واقعی. برای اعلان صفحه قفل عنوان خصوصی جدید اضافه نشود؛ ترجیح‌های حریم ویجت حفظ.
## ۶. معماری اجرا
کد فعلی local(fa,en,ps)، cl/ct/mt و رشته‌های hardcoded؛ بدون تغییر گسترده یک‌باره. registry کلید ثابت per concept و template پارامتری، ترجمه زوج FA/EN؛ در Compose resolver با AppLanguage موجود (نه Android locale اجباری)، برای service/receiver/widget از مسیر زبان محلی موجود و fallback امن بدون blocking اجرای زنگ/Direct Boot؛ سیاست ترجمه اعلان‌های سیستم و shortcuts متناسب locale سیستم وقتی مالکیت Android است، برچسب درون برنامه مطابق AppLanguage. برای resource strings/plurals فقط وقتی context locale صحیح احراز شود؛ no global locale mutation. stable route/action/enum/notification channel ID/tag/package/file format حفظ؛ فقط label. Privacy policy و مجوز فونت بدون تغییر ادعا. جستجو FeatureSearch.normalize و ۲۷ ID قبلی، alias قدیمی (تم، آرشیو، بکاپ، مرکز تمرکز، ابزارک، playlist) همچنان قابل جستجو؛ جدا از داده‌های کاربر.
هر پارت ماژول هنگام اجرا جدول key, FA, EN, state, params, source, test اضافه کند؛ raw stringهای مانده با lint/check و review دستی استثناهای مستند (debug، ID، brand، data). فایل‌های strings.xml/shortcut_strings.xml و notification/RemoteViews و contentDescription/semantics هم پوشش داده شوند. هیچ ترجمه متن user-generated. بازنویسی تمام رشته‌ها در UX04 انجام نمی‌شود؛ طراحی معیار و نمونه آماده اجراست.
