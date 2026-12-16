# UX03 — سیستم طراحی و هویت بصری
مبنا 654e73bbc8125dde141eda9e82f67e1ee9895d1e، UX01 و UX02. وضعیت: طراحی آماده بررسی یکپارچه، نه پیاده‌سازی. مشخصات اجرایی کامل در [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).
## شواهد سورس
- ClockTheme.kt:52 خط؛ Vazirmatn Regular/Bold، typography Material3، shapes 8/12/16/24/28؛ secondary/tertiary هم‌رنگ primary و surfaceContainerها عمدتاً برابر surface. مشکل: سلسله‌مراتب کم‌رنگ، انتخاب کم‌تفاوت؛ رفع با نقش‌های معنایی و adapter.
- ClockPalette.kt:64؛ 24 پوسته و alias، تابع کنتراست. CustomPalette.kt:23؛ opacity و fallback خوانایی، ColorMath.kt:28؛ blend و HSV. حفظ قراردادها.
- ClockComponents.kt:93؛ spacing، DestinationCard ردیفی، DisclosureSection با state، heading. SepidehComponents.kt:124؛ SettingsGroup، TaskPanel، StatusNotice، GoalChoice، FormActions، CheckOption، ActionPair؛ اجزای مفید موجود، نه بازنویسی همه. رنگ هشدار/موفقیت در StatusNotice ممکن است به ink عادی fallback کند؛ آیکن و متن الزامی.
- SepidehLayoutPolicy.kt:22؛ target 48، max720 و محاسبه columns/stack، SemanticInk. SafePages.kt:132؛ native insets و footer adaptive. حفظ و تکمیل.
- PersonalColors.kt:49؛ PaletteCatalog، hex، favorites/recent. SavedTheme.kt:21؛ کدک و حد 100. SharedColorControls.kt:201؛ picker transactional و رنگ ذخیره‌شده. هیچ داده از بین نرود.
- AppearanceScreen.kt:126 و CustomThemeEditor.kt:76؛ انتخاب آماده فوری، preview و حفظ ذخیره‌ها. RingDesign.kt:195؛ RingTheme و backing عکس و رنگ/اندازه مستقل. WidgetPalettes.kt و Widget providers؛ پالت/رندر مستقل. فایل‌های فونت regular/bold و ic_nav_clock موجود.
- موارد UX01 A04/A07/A11/A23/A26/A28/A29؛ A01 disclosure و P13/P32/P33/P31.
## تصمیم طراحی
Quiet Dawn: سبز آرام و طلایی افق، فضای خلوت، typography بزرگ ساعت، کارت کانونی نه کارت‌سازی همه‌جا، Material3 و Vazirmatn موجود. دو پالت مرجع روشن/تیره در DESIGN_SYSTEM، انتخابی نه تحمیل. لوگو، launcher icon، 24 پوسته و تنظیمات کاربر ثابت. هیچ کتابخانه جدید یا دانلود فونت/تصویر لازم نیست. کنتراست دو پالت با محاسبه مستقل بررسی شد؛ بدترین متن معمولی 5.46 روشن، 6.74 تیره، مرز 3.25/3.81، CTA 6.33/8.94. این اعداد فقط روی ترکیب‌های جدول هستند، نه ادعای تست UI یا همه پوسته‌ها. تصمیم نهایی اضافه شدن preset جدید به UX18/23 منوط به تایید است.
## نمونه ترکیب (وایرفریم مشخصات، نه تصویر اپ ساخته‌شده)
```text
امروز                                     [جستجو 48]
چهارشنبه، ۲۵ آذر                         Caption 13
╭─────────────────────────────────────╮  surface / radius24
│ زنگ بعدی                    وضعیت آمادگی │  RowTitle 16
│             ۰۶:۳۰                  │  ClockHero 64
│             فردا                   │  Body 15
│             [ + زنگ جدید ]          │  CTA56 / radius16
╰─────────────────────────────────────╯
      [کار] [تمرکز] [تایمر] [رویداد]       QuickTile adaptive
برنامه امروز                              SectionTitle 20
   ○ عنوان کار                    موعد    Row64
   ──────────────────────────────────
   ○ عنوان کار                    موعد
[تب‌های پنج‌گانه]                           NavLabel12
```
```text
ویرایش زنگ                              [بازگشت]
             ۰۶:۳۰                      زمان 64؛ picker واضح
تکرار                                   هر روز  >
حالت بیدارباش                           یک زنگ >
چالش بیدارباش                           بدون چالش >
صدا                                     صدای انتخابی >
[هشدار فقط اگر نیاز؛ عنوان+متن+اقدام]
              [ذخیره زنگ]                 CTA56 امن
```
نمونه حالت خطا: «زنگ نیاز به بررسی دارد / Alarm needs attention»، «مجوز زنگ دقیق فعال نیست / Exact alarm permission is off»، «بررسی مجوز / Review permission». از کلمه «آماده» فقط برای پیش‌نیاز واقعاً بررسی‌شده، نه تضمین اجرا. نمونه فرم: «نام زنگ / Alarm name»، خطا کنار همان فیلد؛ «ذخیره زنگ / Save alarm» و «ادامه ویرایش / Keep editing». زبان نهایی UX04.
## قرارداد تعامل
شکل‌ها، رنگ و نوع کامپوننت نباید معنی عملیات را عوض کنند. یک CTA اصلی در هر حالت؛ انتخاب ساده با ردیف کامل؛ Back/Cancel حفظ draft طبق UX02؛ دکمه ذخیره busy/disabled با علت و بدون تکرار عملیات؛ spinner فقط در عملیات واقعی. اطلاعات تخصصی در SettingLink و صفحه اختصاصی، نه nested disclosure. حالت‌های empty/loading/error/disabled/active/selected/pressed/focus در هر کامپوننت. انیمیشن کوتاه و کاهش حرکت؛ UX21. RTL/LTR، font200، TalkBack، تبلت/landscape/insets و کنتراست UX22؛ داده/آفلاین/موتور/امضا حفظ.
## معیار پذیرش اجرایی
|ID|معیار|تست|
|---|---|---|
|DS01|تمام 24 ID پوسته قدیمی و alias حل شوند؛ 36 preset قدیمی موجود، custom/saved/recent/favorites roundtrip بدون تغییر؛ انتخاب قبلی حفظ|ClockPaletteTest/PersonalColorsTest/AdvancedThemeTest|
|DS02|همه زوج‌های متن/سطح و CTA در پالت مرجع حداقل 4.5:1، outline و آیکن معنادار حداقل 3:1|JVM token contrast|
|DS03|تمام پوسته‌های legacy و custom با opacity 20/50/100 و نمونه‌های حدی، contrast رنگ موثر و selected/focus/error|CustomPaletteTest/SepidehDesignPolicyTest + UI|
|DS04|هر صفحه عادی از semantic token؛ hardcode فقط artwork/preview مستقل مستند؛ بررسی بصری hierarchy|review/snapshot|
|DS05|48dp hit، label TalkBack، heading، selected state، error/disabled علت، هیچ اطلاعاتی فقط با رنگ|Compose semantics + UX22|
|DS06|FA/EN، فونت 1/1.3/1.5/2، 320/360/411/600/720dp، landscape، کیبورد، 3-button/gesture؛ بدون clipping و unreachable CTA|SafePagePolicyTest + device|
|DS07|رنگ/زبان/پوسته در تغییر و recreation حفظ، Cancel بدون write، theme preview مطابق effective color|instrumentation|
|DS08|زنگ واقعی و preview: متن عکس خوانا، دکمه و emergency قابل دسترسی؛ رفتار واقعی و تنظیم مستقل ثابت|RingAppearanceTest + physical|
|DS09|ویجت actual renderer، اندازه/ID و تنظیم مستقل؛ gallery preview sample label، no fake render|WidgetAppearanceTest/WidgetDesignPolicyTest + launcher|
|DS10|دکمه busy و بازخورد واقعی، no duplicate writes، خطا draft را نگه دارد|UI + regression|
|DS11|Motion کوتاه، reduce motion، no timer drift یا کار background اضافه|UX21/23|
|DS12|پنج تب و فرم‌ها در تمام تم‌ها بدون حذف مسیر، P01–P37 حفظ؛ logo و offline/font local|UX23/24|
شش تست اصلی ClockPaletteTest, CustomPaletteTest, SepidehDesignPolicyTest, SafePagePolicyTest, AdvancedThemeTest, PersonalColorsTest خوانده شدند؛ اجرا نشده. RingAppearanceTest و Widget tests شناسایی شدند؛ نه ادعای قبولی. آزمون بصری روی گوشی هنوز باز است.
## وابستگی و ریسک
UX04 واژگان، UX05–20 مصرف token/component، UX14 مدال و گزارش، UX17 رندر native، UX18 انتخاب پوسته، UX21/22 حرکت/دسترسی، UX23 اجرای یکپارچه، UX24 پذیرش. ریسک‌ها: کنتراست legacy/custom بعد blend، تفاوت شکل قدیمی/جدید، فونت tabular واقعی، insets و keyboard، رنگ عکس زنگ، widget launcher، افزایش تعداد پوسته و تست‌های count، semantic رنگ و accessibility. کنترل ریسک DS01–12. هیچ تغییر runtime، داده، manifest، version یا signing در این پارت.
