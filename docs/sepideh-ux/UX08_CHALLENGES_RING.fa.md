# UX08 — چالش بیدارباش و صفحه زنگ
طرح پیشنهادی بر پایه UX01–07؛ بدون runtime. شواهد feature/challenges/{ChallengeSettings,ChallengePresentation,ChallengeRunner,ChallengePlaylists,ChallengeTools,QrWorkspace,QrScanner,ReadinessControls,MathAlternativePolicy}. engine/challenge/ChallengeModels.kt، feature/ring/{RingDesign,RingAppearanceScreen,RingPreview,GreetingControls} و engine/alarm/{RingActivity,RingService}. P17/P18/P33، L16–25.
## مسیرها و معماری
ویرایش زنگ → ردیف مستقیم «چالش بیدارباش» → صفحه انتخاب؛ زنگ‌ها/بیشتر → «چالش‌ها» → سه بخش تمرین، مجموعه‌های من، کدهای بیدارباش؛ همان داده‌ها. در بررسی بیداری ورودی جدا با label «چالش پس از بررسی بی‌پاسخ» و اگر none ارث چالش اصلی (نه الزاماً بدون چالش). هیچ write یا XP در تمرین/preview؛ QR library و ذخیره مجموعه مستقل از draft، اخطار قبل ساخت و در cancel.
```text
بازگشت      چالش بیدارباش
[بدون چالش] / [مجموعه آماده >]
حالت: [یک چالش] [تصادفی] [ترکیبی]
[ریاضی] [حافظه] [پازل عددی]
[قدم‌زدن] [تایپ عبارت] [کد QR]
انتخاب‌شده: ریاضی · متوسط · ۲ مسئله [تنظیم >]
[ترتیب مراحل] فقط ترکیبی
[آمادگی / خلاصه تعداد واقعی مراحل]
[تمرین با همین تنظیمات] [اعمال چالش]
```
نوع‌ها با تصویر vector محلی ساده و شرح واقعی، selected state متن+outline؛ هیچ چالش جدید اضافه نمی‌شود. mode SINGLE یک نوع و تکرار نوع، RANDOM هر مرحله انتخاب تصادفی از مجموعه و rounds مشترک 1–5، COMBINED ترتیب موجود با حرکت بالا/پایین accessible؛ حفظ semantics قدیمی ChallengeConfig.sequence: در نبود roundsByKind دورها به ترتیب تکرار کل kinds، در وجود map دورهای هر kind پشت سر هم؛ UI preview ترتیب را از sequence قرارداد موجود (برای RANDOM تعداد/نوع احتمالی نه sequence قطعی) بگیرد؛ تغییر map تنها اقدام آگاهانه. حفظ difficulty/rounds سراسری fallback و per-kind map، sourcePlaylistId و stale copy؛ نمایش «نسخه تازه مجموعه در دسترس است» و اعمال فقط صریح؛ تغییر مجموعه منبع به معنای تغییر خودکار زنگ نیست. انتخاب none فقط اگر !requireEnabled.
## تنظیم اختصاصی چالش
|نوع|فیلد و رفتار حفظ|طرح صفحه|
|---|---|---|
|ریاضی|difficulty 1–4، rounds 1–5 (غیرrandom)، مثال ChallengeBank و پاسخ signed|سطح آسان/متوسط/سخت/خیلی سخت، تعداد مسئله، مثال واقعی از bank بدون ثبت history، تمرین|
|حافظه|difficulty 1–4، grid 3–5، memorySeconds 0(auto) یا 1–15، rounds|نمونه grid، مدت خودکار یا ثانیه، تعداد دور؛ pattern واقعی فقط runner|
|پازل عددی|difficulty 1–4، rounds؛ 3×3 solvable و حرکت مجاز engine|پیش‌نمایش برد، سطح، دور|
|قدم‌زدن|steps 5–200، rounds، sensor/permission؛ slider و stepper 5 موجود|عدد بزرگ و واحد، وضعیت حسگر، مجوز، هشدار مسیر امن|
|تایپ عبارت|difficulty 1–4، rounds، phrase bank FA/EN و normalize موجود|نمونه عبارت واقعی، تعداد و سطح؛ متن عیناً تایپ|
|QR|qrIds، qrMode شش حالت، qrCount 1–100 مطابق model و valid active، rounds|انتخاب کد و روش اسکن، خلاصه پیش‌نیاز، ورود workspace|
هر نوع منتخب ردیف خلاصه و صفحه اختصاصی، Back به انتخاب و Apply فقط draft؛ اگر invalid دکمه اعمال غیرفعال و علت نزدیک فیلد. RANDOM تعداد کل مراحل و تنظیم difficulty هر نوع؛ per-kind rounds مخفی چون غیرموثر در random، داده موجود حفظ مگر model normalize صریح. COMBINED reordering با دکمه قابل دسترس (drag فقط اختیاری)، summary taskCount واقعی؛ mismatch old/new هشدار. سطح و نمونه نباید ادعای زمان حل کند. QR و steps readiness واقعی و math alternative فقط اگر policy فعال و نوع مجاز.
## QR workspace و مجموعه‌ها
QR gallery: نام مکان، وضعیت فعال/نیاز فعال‌سازی، انتخاب‌ها و تعداد کافی، ساخت نام و token موجود، چاپ/اشتراک فایل، اسکن برای فعال‌سازی، تغییر نام/حذف با اثر بر چالش‌های ارجاع‌دهنده؛ هیچ نمایش QR خصوصی در گزارش یا widget. روش ONE ثابت، ANY یکی به انتخاب کاربر، RANDOM انتخاب سپیده، ALL_UNORDERED همه یک بار هر ترتیب، ALL همه به ترتیب، COUNT تعداد متفاوت از منتخب؛ انتخاب ordered list با حرکت، شمار لازم، valid توسط ChallengeEditing/QrPlan نه محاسبه UI؛ scan تکراری یا نامجاز خطای کوتاه، torch فقط hardware، مجوز دوربین و unavailable، fallback مجاز. کد ایجادشده پس از cancel draft باقی می‌ماند؛ import نیاز فعال‌سازی مجدد طبق UX19. حفظ token/ID و codec.
مجموعه‌ها: فهرست نام و نوع و مراحل، انتخاب/ساخت/ویرایش/rename/delete/practice، copy snapshot به زنگ با خلاصه، نه link live؛ پیش‌فرض حذف source وابستگی existing copy را پاک نکند مگر منطق موجود صریح؛ verify قبل اجرا. Practice واقعی با sensor/camera و validation و no wake history؛ visual preview سخت‌افزار placeholder صریح و دکمه مرحله بعد فقط شبیه‌سازی، نه bypass در alarm واقعی.
## صفحه زنگ واقعی
```text
[نام زنگ / تاریخ / موسیقی اگر فعال]
             ۰۶:۳۰
      [صبح بخیر / پیام دلخواه]
[وضعیت: فرصت‌ها / بررسی بیداری / صف]
[عمل اصلی متناسب با وضعیت: بیدارم / شروع چالش / قطع تایمر]
[تعویق زنگ] [قطع این نوبت] فقط اگر engine اجازه
[توقف اضطراری] قابل کشف، نه CTA غالب
```
همان RingActivity/Service و gating: challenge نوبت نهایی طبق engine، no skip برای check و final challenge؛ هیچ افزودن دکمه «قطع همه»؛ timer/test semantics جدا؛ pending prompt بی‌صدا، timeout audible، state success فقط بعد تأیید واقعی و next check اگر موجود. چالش صفحه اصلی: عنوان، «مرحله {i} از {n}»، پیشرفت عددی، کنترل یک کار. ریاضی input عدد و تغییر علامت و retry؛ حافظه وضعیت نمایش/بازسازی، 48dp grid و TalkBack state؛ پازل برد 3×3 و شمار حرکت، جهت برد ثابت معنایی نه mirror شماره؛ تایپ عبارت با keyboard و normalize موجود؛ steps شمار و هشدار امن؛ QR scanner frame/torch/scan progress و کد لازم/خطا. حفظ retry/reset pattern موجود و عدم تغییر تعداد مراحل یا تاریخچه. alternative فقط QR/steps با policy و confirmation؛ جایگزین ریاضی همچنان حل واقعی. quiet window QR/موقت و شمارش از engine؛ توقف/بازگشت از challenge نباید alarm را گم کند. اضطراری title و متن L23، تأخیر 5 ثانیه existing، صرفاً current ring بدون confirm wake و future باقی؛ دکمه در 200% و landscape قابل دسترسی، بدون مخفی پشت accordion. notification actionها همان command/visibility و متن FA/EN UX04؛ privacy public موجود را گسترش نده.
## ظاهر و پیش‌نمایش
تنظیم appearance مستقل عمومی/گروه/زنگ موجود و inheritance؛ رنگ و عکس/dim، clock type/size, button shape/size/text, date/label/title/remaining/track, greeting default/custom/hidden/inherit، saved looks/apply/delete/reset و preview واقعی RingDesign؛ متن عکس backing خوانا، هیچ تغییر خودکار پوسته یا ظاهر قبلی. preview modes alarm/smart/challenge/check و sample واضح، بدون play/schedule/history/XP، سخت‌افزار placeholder؛ تمرین واقعی جدا. New alarm پیش از save ظاهر عمومی/گروه و greeting draft؛ appearance اختصاصی بعد save. UX18 جزئیات gallery. 
## حالت‌ها و متن
بدون چالش/No challenge؛ انتخاب تصادفی/Random selection؛ ترکیبی/Combined challenges؛ مرحله/Stage و دور/Round؛ تمرین چالش/Practice challenge؛ «عبارت یکسان نیست؛ دوباره تلاش کن»/The phrase doesn't match. Try again؛ «کد بیدارباش در دسترس نیست»/Wake-up code unavailable؛ «توقف اضطراری»/Emergency stop. Loading/error/permission/sensor/QR inactive/invalid/selected/success/preview/active/ringing/escalated جدا؛ متن خطا بدون سرزنش. 48dp hit، font200، RTL، focus order، numeric and Bidi، رنگ تنها نشان نباشد؛ کاهش حرکت و بدون انیمیشن مسدودکننده زنگ؛ صدای واقعی وابسته engine و preview gate. 
## پذیرش
CH01 هر 6 نوع و mode/round/difficulty/grid/steps/QR bounds؛ CH02 legacy sequence و source copy/update؛ CH03 QR شش روش/duplicate/order/active/permission/torch؛ CH04 sensor/QR fallback gating و invalid save؛ CH05 تمرین/preview no schedule/XP/history؛ CH06 dirty/back و library مستقل؛ CH07 ringing/lock/reboot/Doze/queue/quiet و چهار عمل دقیق؛ CH08 final challenge و shared allowance؛ CH09 emergency 5s و no wake confirm/future remain؛ CH10 wake check prompt/timeout/audio/next check؛ CH11 appearance inheritance/photo/size/preview/old settings؛ CH12 FA/EN notification/RTL/font200/TalkBack؛ CH13 real device six challenges + upgrade. ChallengeBankTest, ChallengeEditingTest, ChallengePlaylistTest, ChallengeProgressTest, ChallengesTest, QrPlanTest, QuickChallengeTest, ChallengeReadinessTest, RingAppearanceTest, SkipPolicyTest شناسایی؛ اجرا نشده. فایل‌های محتمل feature/challenges/ring, AlarmScreen, UI labels RingActivity/Service بعد approval و جدا با gate؛ هیچ تغییر engine semantics/permission/channel ID/model/signature. ریسک اصلی bypass، fake preview، QR leak، lost sequence، lock safety. وابستگی UX06/07/14/18/19/22/23/24.
