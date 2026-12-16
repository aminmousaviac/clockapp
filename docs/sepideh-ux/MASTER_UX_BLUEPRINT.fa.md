# سپیده ۲.۱ — سند مادر بازطراحی
وضعیت: طراحی پیشنهادی کامل ۲۴ پارت، در انتظار تصویب یکپارچه مالک. مبنا 2.0.0/24، ir.clockapp، commit 654e73bbc8125dde141eda9e82f67e1ee9895d1e، شاخه sepideh/v2.1.0-ux. این سند هیچ مجوز اجرا یا انتشار نیست.
## هدف و اصول
سپیده تصمیم کاربر را ساده کند: زنگ عادی سه تصمیم، ابزارها قابل کشف، تنظیم تخصصی در صفحه اختصاصی، آرامش و اعتماد. حفظ همه امکانات و تنظیمات، آفلاین، بدون حساب/شبکه، قابلیت اطمینان زنگ و داده و امضا مقدم بر ظاهر. هیچ mock به جای feature یا حذف قابلیت. اندازه‌گیری موفقیت طبق پذیرش، نه ادعای پیشرفت عملکردی. 
## اسناد الزامی
[ممیزی](UX_AUDIT.md)، [موجودی](FEATURE_INVENTORY.md)، [ماتریس حفظ P01–P37](FEATURE_PRESERVATION_MATRIX.md)، [معماری](INFORMATION_ARCHITECTURE.md)، [ناوبری](NAVIGATION_MAP.md)، [سیستم طراحی](DESIGN_SYSTEM.md)، [زبان](PRODUCT_LANGUAGE.fa.md)، [جریان‌ها](USER_FLOWS.md)، [الگوهای تعامل](INTERACTION_PATTERNS.md)، [پذیرش](ACCEPTANCE_CRITERIA.md)، [نقشه اجرا](IMPLEMENTATION_ROADMAP.md)، [وضعیت](STATUS.md)، [تحویل](HANDOFF_PROMPT.fa.md).
## تصمیم‌های کلیدی
۵ تب با شناسه‌های فعلی: امروز، زنگ‌ها، ساعت، برنامه‌ها (CALENDAR)، بیشتر. مالک Focus برنامه‌ها، Challenges زنگ‌ها، Prayer بیشتر؛ میانبرهای قبلی محفوظ. Today opt-in default قبلی حفظ؛ root state و context back، ورودی خارجی one-shot. Quiet Dawn سبز آرام/طلایی سپیده‌دم، Vazirmatn، سطح خلوت، 48dp touch و font200؛ همه 24 پوسته/36 preset و ظاهر مستقل حفظ. دو پالت Dawn پیشنهاد اختیاری نه جایگزین پیش‌فرض. زبان FA/EN کوتاه و دقیق، اعداد مستقل clock/widget، داده و QR/رمز unchanged. 
ویرایش زنگ ساعت+تکرار+ذخیره، چالش/صدا/هوشمند مستقیم؛ preview و health بدون تضمین delivery، هیچ تغییر موتور. گزارش و XP اختیاری، 18 مدال و 5 مأموریت موجود، بدون جریمه یا رتبه‌بندی. 4 provider و 13 gallery designs و 5 dashboard types، native preview و template/install جدا. پشتیبان local v4 و legacy، رمز اختیاری، نتیجه جزئی صادقانه. راهنما اختیاری هفت مرحله بدون write.
## رجیستر پارت‌ها
|پارت|سند جزئی|
|---|---|
|01|[ممیزی ساختاری](UX01_AUDIT.fa.md)|
|02|[معماری اطلاعات](UX02_INFORMATION_ARCHITECTURE.fa.md)|
|03|[سیستم طراحی](UX03_DESIGN_SYSTEM.fa.md)|
|04|[زبان محصول](UX04_PRODUCT_LANGUAGE.fa.md)|
|05|[امروز](UX05_TODAY.fa.md)|
|06|[زنگ‌ها](UX06_ALARMS.fa.md)|
|07|[هوشمند](UX07_SMART_WAKE.fa.md)|
|08|[چالش و رینگ](UX08_CHALLENGES_RING.fa.md)|
|09|[ساعت](UX09_CLOCK_TIME_TOOLS.fa.md)|
|10|[تقویم](UX10_CALENDAR_EVENTS_COUNTDOWN.fa.md)|
|11|[کارها](UX11_TASKS_PROJECTS.fa.md)|
|12|[عادت](UX12_HABITS_GOALS.fa.md)|
|13|[تمرکز](UX13_FOCUS.fa.md)|
|14|[پیشرفت](UX14_PROGRESS_ACHIEVEMENTS.fa.md)|
|15|[گزارش](UX15_REPORTS.fa.md)|
|16|[شرعی و خواب](UX16_PRAYER_BEDTIME.fa.md)|
|17|[ویجت](UX17_WIDGETS.fa.md)|
|18|[تنظیمات](UX18_SETTINGS_PERSONALIZATION.fa.md)|
|19|[پشتیبان](UX19_BACKUP_TRANSFER.fa.md)|
|20|[راهنما](UX20_ONBOARDING_GUIDE.fa.md)|
|21|[حرکت](UX21_MOTION.fa.md)|
|22|[دسترس‌پذیری](UX22_ACCESSIBILITY.fa.md)|
|23|[یکپارچه‌سازی](UX23_INTEGRATION.fa.md)|
|24|[پذیرش و انتشار](UX24_ACCEPTANCE_RELEASE.fa.md)|
## حدود و تصمیم مالک
سورس و رفتار واقعی مقدم بر مثال سند؛ اعداد/حدود نامطمئن قبل اجرا با مدل و تست تطبیق و اصلاح مستند شود. هیچ claim آزمون قبولی. موارد باز 2.0 (full-screen task reminder، صوت تمرکز فقط foreground، محدودیت history، rollback cross-store، remap مأموریت گذشته، timeline یکپارچه، picker بومی countdown) در UX23/24 ثبت؛ رفع آنها scope جداست، نه حذف یا ادعای تکمیل. تصویب طراحی، اجرای کد، پذیرش دستگاه و انتشار چهار gate جدا. پس از تأیید طراحی شروع I0؛ انتشار فقط تایید صریح جداگانه. مالک گزارش نصب 2.0 و 323/22 tests داده، مستقل احراز نشده.
