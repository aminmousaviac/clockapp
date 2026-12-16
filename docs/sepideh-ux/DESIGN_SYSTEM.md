# DESIGN_SYSTEM — سپیده ۲.۱
وضعیت: مشخصات طراحی پیشنهادی، در انتظار تصویب یکپارچه. بدون تغییر اجرایی. مبنا UX01/02 و کامیت 654e73bbc8125dde141eda9e82f67e1ee9895d1e.
## 1. هویت: آرامش سپیده‌دم / Quiet Dawn
حس: آرام، دقیق، شخصی، بالغ، روشن و قابل اعتماد. ساعت و عمل اصلی نقطه کانونی؛ فضای سفید، سطوح کم‌عمق، گوشه‌های نرم، خط افق ظریف و نور گرم در تصویرسازی محدود. نه شیشه‌گرایی سراسری، نه گرادیان روی همه کارت‌ها، نه طراحی کودکانه، نه سایه سنگین یا کارت دور هر کنترل. لوگوی فعلی، هویت فروشگاه، نام «سپیده | Sepideh» و آیکن launcher حفظ. گرافیک جدید فقط در صفحه امروز/پیشرفت/معرفی اختیاری؛ بدون تغییر رنگ ثابت زنگ یا ویجت شخصی.
## 2. پالت مرجع جدید (پیشنهاد بصری، نه مهاجرت خودکار)
|Token|روشن Dawn|تیره Night Dawn|کاربرد|
|---|---|---|---|
|background|#F7F5F0|#101C1C|بستر صفحه|
|surface|#FFFFFF|#192B29|کارت کانونی، فرم|
|surfaceRaised|#EDEFE9|#233B36|انتخاب و گروه متمایز|
|onSurface|#21332E|#EEF5F0|متن اصلی|
|onSurfaceMuted|#50645B|#B2C7BD|متن ثانویه|
|primary|#236B59|#94D7BE|عمل اصلی و انتخاب|
|onPrimary|#FFFFFF|#102D24|متن/آیکن دکمه اصلی|
|outline|#78877F|#80968D|مرز معنادار و focus|
|success|#216B48|#8DD8AE|تأیید واقعی|
|warning|#8A5209|#F4C887|نیاز به توجه|
|error|#A52C35|#FFB4B1|خطا/عمل مخرب|
|info|#285D92|#A9D0FF|اطلاع|
|dawnWarm|#F4C887|#F4C887|تصویرسازی/تزئین؛ متن تیره #21332E روی آن|
حالت انتخابی: سطح raised + outline 2dp primary + check/selected semantics. خط جداکننده تزئینی می‌تواند کم‌رنگ باشد اما outline کنترل ضروری ≥3:1. وضعیت‌ها از primary جدا؛ متن + آیکن و اقدام، نه صرفاً رنگ. warm هرگز متن روشن روی زمینه سفید. خطر حذف با error و متن صریح. رنگ نمودار و مدال نقش مستقل.
## 3. کنتراست محاسبه‌شده
فرمول WCAG relative luminance sRGB (آستانه .04045، وزن .2126/.7152/.0722)، نسبت (Lmax+.05)/(Lmin+.05). کمینه روی background/surface/raised برای روشن/تیره:
|pair|روشن|تیره|
|---|---:|---:|
|متن اصلی|11.49|10.83|
|متن ثانویه|5.47|6.74|
|primary به سطح|5.46|7.27|
|outline به سطح|3.25|3.81|
|success|5.56|7.18|
|warning|5.51|7.69|
|error|6.02|7.09|
|info|5.90|7.51|
|onPrimary روی primary|6.33|8.94|
محاسبه مستقل اعداد HEX، نه تست Android یا تأیید کامل WCAG. برای custom و همه پوسته‌های قبلی، رنگ موثر پس از blend و حالت واقعی هر کنترل جداگانه تست شود. حداقل متن معمولی 4.5:1، متن بزرگ 3:1 (هدف 4.5 حتی بزرگ)، مرز/آیکن معنادار 3:1. disabled با برچسب وضعیت و خوانایی؛ متن توضیح ضروری هرگز کم‌رنگ غیرفعال. عکس زنگ نیاز به سطح خوانا دارد.
## 4. سازگاری پوسته‌ها و معماری رنگ
ClockPalette.kt: 24 انتخاب فعلی و alias SYSTEM/DARK/LIGHT/BLUE/GREEN؛ PaletteCatalog فعلی 36 مورد متمایز (24 برنامه + 12 ساعت طبق تست). همه IDها، مقادیر انتخاب‌شده، ذخیره‌ها، 100 پوسته شخصی، recent 12/favorites 48، opacity 20–100 و کدک قدیمی 3/4 فیلد حفظ. انتخاب Dawn جدید پیشنهاد opt-in یا preset سفارشی؛ تصمیم افزودن رسمی دو enum فقط در UX18/23 پس از تصویب و بررسی نسخه‌بندی؛ پیش‌فرض SYSTEM فعلی (Nordic/Midnight) و کاربران فعلی بدون تغییر اجباری. اگر preset جدید افزوده شد assertion شمارش تست‌ها با قرارداد صریح به‌روزرسانی، 24 و 36 قدیمی زیرمجموعه ثابت بمانند.
ClockTheme فعلی secondary/tertiary = primary و بیشتر containerها = surface، کنتراست مفهومی ضعیف و انتخاب فقط با مرز. پیشنهاد SepidehTokens/SemanticColors به صورت adapter روی ClockPalette، نه جایگزین ذخیره‌سازی. ابتدا نقش‌های Material3 را صریح map کن؛ derive raised/container برای legacy با blend محدود و آزمون contrast؛ اگر سطح غیرقابل تفکیک یا متن نامعتبر بود، همان surface + مرز/آیکن معتبر. SemanticInk.readable برای رنگ متن و outline اصلاح‌شده با حد 3؛ CustomPalette.resolve و ColorMath.blend و ذخیره اصلی بدون تغییر. رنگ status فعلی که fallback خنثی می‌شود همچنان متن/آیکن معنایی داشته باشد. هیچ رنگ برند ثابت در صفحه عادی خارج token. RingTheme و Widget RemoteViews مستقل؛ توکن مشترک فقط راهنمایی، نه تحمیل theme app یا Compose در widget. پیش‌نمایش، export/import، کپی قالب و تنظیم مستقل حفظ.
## 5. تایپوگرافی (Vazirmatn آفلاین)
فونت موجود Regular/Bold؛ وزن 400/700 کافی، فایل وزن تازه لازم نیست. FA/EN یک خانواده، tracking صفر فارسی، tnum برای اعداد (پشتیبانی واقعی فونت تست شود)، جهت LTR محدود به زمان/HEX/شناسه و متن ترکیبی با Bidi isolation. اندازه sp/line height sp:
|نقش|اندازه/ارتفاع|وزن|کاربرد|
|---|---|---|---|
|ClockHero|64/76|400|زمان صفحه ساعت/زنگ بعدی؛ متناسب عرض|
|TimerHero|48/60|400|تایمر و تمرکز|
|Display|36/46|400|عدد برجسته گزارش/سطح|
|PageTitle|24/34|700|عنوان|
|SectionTitle|20/29|700|گروه اصلی|
|RowTitle|16/24|700|ردیف و کارت|
|Body|15/23|400|متن عمومی|
|BodyLarge|16/25|400|فرم و متن کلیدی|
|Caption|13/20|400|توضیح|
|Label|14/21|700|دکمه|
|NavLabel|12/18|400/700|تب‌ها؛ برچسب ثابت|
تغییر به نسبت fontScale سیستم؛ نه کوچک‌کردن متن برای جا شدن. عدد بزرگ اجازه شکستن قالب ساعت با تغییر چیدمان/حالت adaptive، نه حذف ساعت یا رقم. RingClock و اندازه‌های قابل تنظیم قبلی استثنا با حفظ خوانایی و عملکرد. متن نمونه FA: ۰۶:۳۰، ۵ دقیقه؛ EN: 06:30, 5 min؛ عدد نمایشی مطابق انتخاب موجود کاربر اگر تنظیم مستقل دارد؛ ورودی اعداد فارسی/عربی normalize، شناسه و HEX دست‌نخورده. UX04 متن نهایی.
## 6. شبکه و اندازه‌ها
grid 4dp: 4,8,12,16,20,24,32,40,48. padding صفحه 16dp (کم‌عرض 12، تبلت 24)، فاصله گروه 24، درون گروه 8–12، فیلد 12–16. page max 720dp حفظ؛ فرم 600dp پیشنهادی، متن طولانی 600. hit target >=48dp، ردیف تک‌خط حداقل 56، دوخط 64–80 برحسب متن، CTA اصلی min56، دکمه ثانویه min48، آیکن 24dp (ریز 20 در تزئین). radius 8 کنترل کوچک، 12 field/row، 16 panel معمولی، 24 hero/dialog، 28 فقط بزرگ/دکمه گرد؛ حفظ Shapes موجود. elevation 0 صفحه/row، 1 سطح کانونی در صورت نیاز، 2–3 فقط overlay؛ border معنادار و فواصل اولویت دارند. نسبت تصویر ویجت واقعی، نه crop تزئینی.
عرض واقعی بعد insets: <360 تک‌ستون؛ 360–599 دو ستون فقط برای tile کوتاه در صورت policy؛ >=600 rail اختیاری فقط UX23/24 با حفظ پنج مقصد، بدنه 1/2 ستون متناسب و max 720. در این نسخه rail الزامی نیست. SepidehLayoutPolicy.columns / stackActions فعلی مبنا، در fontScale بالا 1 ستون و CTA عمودی. SafePages موجود: union native/system/IME insets، pin footer اگر available>=300*fontScale؛ در غیر این صورت footer داخل scroll؛ از double padding و CTA زیر keyboard پرهیز. landscape، split screen، display cutout، سه‌دکمه/gesture و font 200% بررسی.
## 7. مجموعه کامپوننت‌ها
|کامپوننت پیشنهادی/موجود|مشخصات و رفتار|حالت‌ها|
|---|---|---|
|RootScaffold / FullPage|عنوان start، search end، پنج تب ریشه؛ Back در فرعی؛ sticky CTA فقط امن|root/subpage/modal/keyboard|
|PrimaryButton / Secondary / TextAction|یک CTA اصلی در هر حالت؛ min56/48، بدون caps؛ loading همان عرض و disable دوباره؛ متن فعل+مفعول|normal/pressed/focus/disabled/busy|
|IconAction|24 در 48dp hit، label TalkBack و tooltip در صورت نیاز؛ خطر با confirmation|normal/focus/disabled|
|DestinationCard (row)|آیکن start 24، عنوان و خلاصه، chevron end mirrored، whole row tap، بدون کارت اضافه|min56/64; selected|
|SettingsGroup / SectionHeading|عنوان معنایی 20/16، توضیح فقط لازم، divider بین گروه‌ها|empty/content|
|TaskPanel / HeroCard|radius24، padding16/20؛ یک کانون، خلاصه و action؛ حداکثر یک hero اصلی|normal/empty/error/active|
|AlarmRow|زمان/روز/نام/وضعیت، سوئیچ مستقل، منوی مورد مستقل؛ بدون کلیک دوگانه|enabled/disabled/active/schedule issue|
|QuickTile|آیکن و متن، hit48، grid adaptive؛ action واقعی|default/selected/disabled|
|GoalChoice / CheckOption|whole-row selectable/toggleable و indicator غیرکلیک جدا؛ selected state و outline 2dp|on/off/indeterminate if meaningful|
|StatusNotice|آیکن+عنوان+یک پیام و CTA رفع؛ status به شکل متن؛ error role semantics|info/success/warning/error|
|Field / NumberField|label ثابت، placeholder نمونه، helper یا خطای نزدیک فیلد؛ keyboard مناسب، normalize digit، no truncation|empty/focus/valid/error/disabled|
|SettingLink / DisclosureSection|link با خلاصه فعلی و chevron؛ disclosure فقط توضیح کم‌اهمیت یک‌لایه، نه feature اصلی یا فرم بلند|collapsed/expanded|
|Tabs / FilterChip|label واضح و selected indicator، scroll/stack در عرض کم؛ فیلتر با clear|selected/unselected/empty|
|ProgressBar / Ring|متن مقدار/کل و semantics؛ indeterminate فقط کار نامعلوم؛ عدم نمایش 100% قبل نتیجه|zero/partial/complete/unknown|
|EmptyState / ErrorState|عنوان کوتاه، علت قابل فهم، یک CTA؛ عدم reset خودکار؛ skeleton محدود در load واقعی|empty/loading/error/retry|
|Dialog / Sheet|انتخاب کوتاه/تأیید؛ فرم طولانی full page؛ title، پیام اثر، cancel و اقدام مشخص|normal/busy/error|
|FormActions / ActionPair|حفظ API، adaptive stacked، Save فعال فقط valid و not busy؛ dirty confirm|valid/invalid/busy|
|WidgetPreview / RingPreview|native renderer موجود؛ label نمونه/واقعی؛ هیچ عمل واقعی در preview|actual/sample/unavailable|
|Medal / LevelCard|رنگ tier + icon/label؛ کسب‌شده پر، در مسیر outline و مقدار؛ detail قابل کلیک|earned/in-progress/disabled|
|ReportChart|محور و واحد و بازه، جدول/خلاصه دسترس‌پذیر، pattern/label؛ no data≠zero|loading/empty/data/error|
## 8. آیکن و تصویرسازی
Material icons موجود یا vector محلی 24x24، خط 2dp و cap گرد در مجموعه جدید، selected filled یا نشان پس‌زمینه، inactive outline؛ آیکن‌های مشابه با عنوان متمایز (alarm clock vs clock, focus vs timer). جهت chevron/back مطابق RTL، نماد ساعت/پخش/QR/جهت نمودار غیرمتنی mirror نشود. نام مقصدها UX02. هیچ فونت/آیکن شبکه‌ای. logo موجود حفظ، dawn motif خط افق و نیم‌دایره در heroهای محدود، رنگ warm فقط accent تزئینی. مدال Bronze/Silver/Gold طرح UX14؛ نه قفل برای جایزه نگرفته، نه تنبیه. تصویر پس‌زمینه دلخواه زنگ موجود حفظ.
## 9. حرکت و feedback
هدف 120ms pressed/selection، 180–220ms expand/انتقال کوتاه، 240ms dialog؛ بدون پرش/حرکت پیوسته تزئینی. animation صفر/حداقل در reduce motion و زنگ فعال؛ زمان‌سنج با tick موجود و بدون انیمیشن frame دائمی. feedback موفق فقط پس از write واقعی، خطا کنار عمل؛ haptic اختیاری مطابق سیستم و بدون صدا/لرزش ناخواسته. UX21 قرارداد دقیق.
## 10. نگاشت و پیاده‌سازی
ClockTheme.kt→token mapping/type/shape، ClockPalette.kt→adapter role derivation، ClockComponents.kt→row/heading/disclosure/spacing، SepidehComponents.kt→status/CTA/panel/choice، SepidehLayoutPolicy/SafePages→responsive و safe footer، SharedColorControls/PersonalColors/CustomPalette/SavedTheme→حفظ transaction/codec و picker accessible، feature/settings Appearance/CustomThemeEditor→preview/preset UX18، feature/ring/RingDesign و widget providers→adapter مستقل UX08/17. استفاده از Compose Material3 فعلی بدون کتابخانه و فونت اضافه. ابتدا token/primitive، سپس screen pilot (Today/Alarm)، سپس باقی؛ هیچ refactor engine، schema، version، permission، signing یا backup format در UX03. تست‌ها در سند UX03.
