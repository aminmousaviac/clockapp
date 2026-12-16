# UX20 — شروع کار، راهنما و تازه‌های نسخه
طرح پیشنهادی سپیده ۲.۱؛ مبنا feature/onboarding/{TourGuide,SpotlightTour}، core/navigation/{SpotlightPolicy,TourPolicy}، MainActivity و SettingsStore؛ UX01–19. P36، L46–47. بدون runtime.
## اصل
تجربه شروع اختیاری، کوتاه و واقعی؛ بدون حساب، اینترنت، درخواست یکجای مجوز، ایجاد داده نمونه یا فعال‌سازی پاداش. تازه‌نصب default ALARMS و startToday preference موجود حفظ. زبان اولیه طبق AppLanguage موجود (EN default فعلی)، انتخاب زبان در welcome فقط اگر resolver/route واقعی و بدون تغییر default قبلی تصویب شود؛ برای upgrade هیچ تغییر زبان یا theme خودکار. کاربر از اولین صفحه قادر به ایجاد زنگ است، tour اجباری نیست.
```text
سپیده | Sepideh
آغازی آرام برای هر روز
با امکانات برنامه آشنا شو یا مستقیم شروع کن.
[آشنایی با برنامه]
[فعلاً نه]
```
GuideOffer همان gating TourPolicy و flags موجود: یک پیشنهاد قابل رد، حفظ dismissed/resume/restart/version markers. Fresh vs upgrade جدا؛ اگر alarm active یا entry intent/permission/restore flow در جریان است راهنما مزاحم نشود، defer با policy موجود، هیچ اقدام زمان‌دار را block نکند. نسخه نصب‌شده و previously seen version واقعی؛ نه reset marker برای نمایش تبلیغی.
## تور واقعی ۷ مرحله
شناسه‌های ثابت SMART, CHALLENGES, CLOCK_WIDGET, CALENDAR, MUSIC, HISTORY, PERSONALIZE و مسیرهای ClockRoute موجود حفظ. بدون EntryAction (طبق SpotlightPolicy). تغییر فقط copy و anchor روی کنترل قابل مشاهده در UX جدید؛ هیچ کلیک خودکار/ایجاد draft/شروع timer یا focus/ذخیره/فعال‌سازی. 
|مرحله|هدف/anchor پیشنهادی|FA / EN|
|---|---|---|
|1 SMART|صفحه زنگ‌ها، CTA زنگ جدید|چطور می‌خواهی بیدار شوی؟ / Choose how to wake up؛ یک نوبت یا چند فرصت، زمان‌ها را قبل ذخیره مرور کن.|
|2 CHALLENGES|گالری چالش‌ها و تمرین|چالش بیدارباش / Wake-up challenges؛ انواع چالش را بدون تغییر زنگ تمرین کن.|
|3 CLOCK_WIDGET|ساعت، لینک ویجت‌ها|ساعت و ویجت‌های تو / Your clock and widgets؛ ظاهر را شخصی کن؛ نصب به launcher وابسته است.|
|4 CALENDAR|برنامه‌ها و زیرتب‌ها|برنامه روزها / Plan your days؛ کار فقط عنوان لازم دارد؛ تقویم و عادت‌ها و تمرکز در برنامه‌ها.|
|5 MUSIC|پلی‌لیست‌ها، new playlist|با موسیقی بیدار شو / Wake to your music؛ فایل گوشی و بازه پخش، ذخیره جدا.|
|6 HISTORY|گزارش‌ها و جزئیات|بیدارباش خودت را بشناس / Understand your wake-ups؛ گزارش ثبت واقعی، نه اندازه‌گیری خواب؛ پیشرفت اختیاری در بیشتر.|
|7 PERSONALIZE|directory تنظیمات|سپیده را مطابق سلیقه‌ات کن / Make Sepideh yours؛ پوسته/زبان، سلامت، پشتیبان و راهنما.|
Overlay با focus highlight واقعی، کارت stage n/7، progress، Next/Previous/Finish و «فعلاً رد کن» همه در safe area. Placement از SpotlightPlacement با فضای بالا/پایین، اگر anchor offscreen/ناموجود، پیام «این مرحله صفحه را معرفی می‌کند؛ کنترل در دید نیست»، بدون fake rectangle، scroll فقط اگر واقعی و بدون action. Target click blocked view-only؛ Back/skip خروج و resume marker، Finish complete marker، restart صریح. Preserve origin navigation و pending deep link؛ خروج از راهنما برگشت به مسیر مناسب بدون گم‌شدن editor، alarm priority. در 320dp/font200 اگر overlay کارت جا نمی‌شود full-page accessible معرفی همان مقصد و Next/Previous؛ عدم اسکرول غیرقابل دسترس.
## راهنمای مرجع
Settings/More → AppGuide، جستجو query≤100 و guideSearchKey FA normalization، موضوعات GuideTopic و route موجود حفظ، مسیر breadcrumb طبق UX02 جدید و aliases قدیمی جستجو؛ کارت عنوان، توضیح کوتاه، مسیر واقعی و «رفتن به این بخش». برای featureهای جدید 2.0 موجود (Today, Planner, Habits, Focus, Progress, Widgets, Backup) پوشش توضیح در موضوعات موجود یا topic تازه با ID پایدار فقط در UX23، نه حذف topic. لینک route باید view-only باشد و نه EntryAction؛ جستجو no match، reset query و بازگشت. «ادامه از مرحله n»/«شروع از ابتدا» مطابق saved marker، تور و guide text مستقل؛ ContextHint dismissal ID ثابت، فقط در محل نیاز، تک‌بار و «متوجه شدم»، بدون overlayهای پی‌درپی. 
## تازه‌های نسخه و انتقال از ۲.۰
ReleaseGuide branch نسخه باید برای 2.1.0 متن مخصوص فقط بعد اجرای واقعی داشته باشد؛ سند فعلی 2.0/1.x copy را حفظ. پیشنهاد متن پس از تایید: «ساخت ساده‌تر زنگ و دسترسی مستقیم به چالش‌ها»، «صفحه امروز و ابزارهای زمان منسجم‌تر»، «برنامه‌ها، عادت‌ها و تمرکز با مسیر روشن»، «مدال‌ها و گالری ویجت‌ها قابل کشف‌تر»، «تنظیمات و بازیابی شفاف‌تر». هر claim با acceptance واقعی مرتبط، موارد انجام‌نشده حذف یا label محدودیت؛ نه ادعای قابلیت جدید صرفاً redesign. «داده‌ها و تنظیمات قبلی حفظ می‌شوند» فقط بعد upgrade test و با عدم انتقال active session در backup متمایز. نسخه واقعی از build، package/signature/versionCode تا تصویب unchanged. 
Upgrade welcome بدون الزام tour، لینک «سلامت زنگ و زنگ بعدی را بررسی کن»، هشدار فقط در صورت flag معلوم یا guide توصیه عمومی نه alarm defect. permissions در لحظه نیاز و pre-explanation، skip tour مجوز را تغییر نمی‌دهد. راهنمای انتقال UX19: فایل و رمز، relink/QR، review و test. 
## زبان، حرکت، پذیرش
FA/EN مطابق UX04: «آشنایی با برنامه / Guided tour»، «ادامه از مرحله ... / Continue from step ...»، «فقط معرفی؛ زنگ یا تنظیماتی تغییر نمی‌کند / View only. No alarm or setting changes»، «تازه‌های نسخه / What's new». progress مرحله واقعی و ارقام locale، 48dp، RTL/EN، TalkBack heading/step/controls، focus داخل overlay و return، no announce تکراری؛ reduced motion و transition 180ms max، fallback full page، contrast dark/light/custom. 
ON01 fresh/upgrade/version flags و default nav حفظ؛ ON02 skip/dismiss/resume/restart/finish 7 IDs؛ ON03 route anchors واقعی/absent fallback؛ ON04 no EntryAction/write/auto start/permissions؛ ON05 alarm/intent precedence و origin؛ ON06 guide topics/search FA/EN و مسیر درست؛ ON07 context hint persisted، ON08 release copy فقط feature verified؛ ON09 no automatic theme/language/opt-in؛ ON10 font200/320dp/RTL/TalkBack/reduce motion؛ ON11 process death/back/deep link؛ ON12 upgrade واقعی و 5 novice test (حداقل 4 بتوانند ساخت زنگ و یافتن چالش/ویجت/راهنما بدون کمک انجام دهند؛ هدف نه نتیجه). SpotlightPolicyTest, TourPolicyTest, GuideCopyTest شناسایی؛ اجرا نشده. هیچ تغییر runtime/DB/marker format/signature/release. UX21–24 وابسته؛ ریسک stale anchor، blocking alarm و ادعای release نامعتبر.
