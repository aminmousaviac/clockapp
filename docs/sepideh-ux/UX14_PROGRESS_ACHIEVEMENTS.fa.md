# UX14 — پیشرفت من، سطح، مدال و مأموریت
طرح پیشنهادی برای ۲.۱؛ بدون تغییر runtime. مبنا UX01–13 و engine/activity/{ActivityModels,AchievementModels,MissionModels,ActivityRepository,AchievementAlerts,MissionRepository} و feature/activity/{AchievementsPanel,MissionsScreen}. P26، L33–36.
## قرارداد امتیاز واقعی
ActivityCatalog v1 حفظ: بیداری معتبر نزدیک هدف ±۵ دقیقه ۱۰ و سایر تأییدهای واجدشرایط ۵ (سقف روزانه۱۰)، چالش واقعی۳ (سقف۳)، کار تکمیل‌شده۵ (سقف۳۰)، تمرکز یک امتیاز به ازای ۵ دقیقه واقعی هر رخداد حداکثر۱۲ (سقف۲۴)، عادت با مقدار مثبت۳ (سقف۱۵). مجموع سقف روزانه ۸۲؛ نه هدف اجباری. روز رخداد در اولین ثبت ثابت، کلید sourceId/occurrenceId و dedup/revoke حفظ. تمرین، زنگ آزمایشی، استراحت، توقف عادی و بیداری زودتر پاداش اضافه ندارند. opt-in پیش‌فرض خاموش، notifications خاموش؛ فعال‌سازی مجدد enabledSince تازه، سابقه قبل opt-in امتیاز جدید نمی‌آورد. گزارش‌ها مستقل از opt-in. سقف ledger 500000، no deletion/reset خودکار. سطح ۱ از صفر، سطح۲ از۱۰۰، سطح۳ از۳۰۰، سطح۴ از۶۰۰، بعد بر اساس AchievementCatalog.level؛ UI از LevelProgress واقعی، نه محاسبه موازی. correction می‌تواند امتیاز/سطح/مدال تغییر دهد؛ پاداش تکمیل مأموریت جداگانه وجود ندارد.
## معماری و صفحه اصلی
بیشتر → پیشرفت من، Today خلاصه اختیاری؛ چهار مقصد مستقیم «مسیر من»، «مدال‌ها»، «مأموریت‌ها»، «رکوردها و تاریخچه مأموریت». هویت شخصی محلی بدون حساب، عکس/نام کاربری اجباری یا داده جدید؛ نشان سطح با نقش سپیده‌دم و عنوان «پیشرفت من»، نام سطح عددی (بدون لقب رتبه‌ای ساختگی). Hero: نشان بزرگ سطح، مجموع XP، XP امروز از summary، نوار دقیق xp-start / next-start و باقی‌مانده، ۱۸ مدال و تعداد کسب‌شده، لینک مشاهده همه؛ هفته فعال ۳ روز دلخواه شنبه تا جمعه، مقدار واقعی weekDays از رکورد، بدون نمایش نقشه هفت روز تیک‌خورده مگر data واقعی روزها بازیابی شود. رکورد فعلی و بهترین استمرار هفتگی، بهترین روز کار/تمرکز، روزها و هفته‌های فعال و بیشترین روز فعال در هفته. هیچ رتبه‌بندی دیگر کاربران. پیشرفت خاموش: دعوت بدون اجبار و توضیح شروع ثبت؛ اگر UI فعلی سابقه را نشان نمی‌دهد آن را به عنوان صفر یا پاک‌شده معرفی نکن؛ لینک تنظیمات، بدون auto enable. 
```text
پیشرفت من                 تنظیمات
       ◉ نشان سطح ۳
       ۴۲۰ امتیاز (نمونه)
       ۱۲۰ از ۳۰۰ تا سطح بعد
       [████░░░] ۱۸۰ امتیاز باقی
 [مدال‌ها: ۴ از ۱۸] [هفته: ۲ از ۳ روز]
 مأموریت‌های من >      رکوردها >
 گالری مدال‌ها >       تاریخچه مأموریت >
```
## گالری مدال‌ها
۶ خانواده ×۳ سطح از catalog v1؛ آیکن vector محلی با silhouette مشترک سپیده، نماد متفاوت خانواده، قاب برنزی (#B7794E)، نقره‌ای (#AAB7C2)، طلایی (#D9AB50) فقط تزئین و متن از semantic ink. کسب‌شده رنگی با check؛ در مسیر outline و نماد کامل کم‌رنگ با label/مقدار؛ نه قفل یا محو ناخوانا. کارت قابل لمس → detail تمام‌صفحه/صفحه کوتاه شامل عنوان، tier، مقدار/هدف، درصد clamp، توضیح منبع، اقدام مرتبط (بازکردن زنگ/کار/تمرکز/عادت؛ بدون اجرای خودکار). زمان کسب‌شدن فقط اگر داده واقعی موجود؛ مدل Medal timestamp ندارد، تاریخ ساختگی ممنوع. فیلتر همه/کسب‌شده/در مسیر با count واقعی؛ ۲ ستون یا تک‌ستون font200. پیش‌نمایش مدال جدید با sample label. 
|خانواده FA / EN|آیکن|برنز/نقره/طلا|
|---|---|---|
|بیداری نزدیک هدف / On-target wake days|طلوع|۱/۷/۳۰ روز|
|چالش واقعی / Real challenge days|پازل|۱/۷/۳۰ روز|
|کارهای تکمیل‌شده / Completed tasks|تیک|۵/۲۵/۱۰۰ کار|
|زمان تمرکز / Focus minutes|حلقه ساعت|۲۵/۳۰۰/۱۵۰۰ دقیقه|
|روزهای فعالیت عادت / Habit practice days|برگ|۱/۷/۳۰ روز|
|هفته‌های فعال / Active weeks|تقویم|۱/۴/۱۲ هفته|
شناسه v1:metric:tier محفوظ. موشن کسب مدال فقط transition معتبر از snapshot و foreground، نه هر بار بازکردن؛ بدون ادعای اعلان جدید، replay یا امتیاز اضافه؛ اعلان موجود opt-in و seen/baseline و channel حفظ، reduce motion خاموش، زنگ مقدم.
## مأموریت‌ها
پنج کارت مستقل، فهرست فعال با پیشرفت و دوره و وضعیت؛ انتخاب هدف از گالری و editor مستقل. WAKE_DAYS پیش‌فرض هفته۵ (حد روز/هفته/ماه ۱/۷/۳۱)، CHALLENGE_DAYS هفته۳ همان حد، TASKS روز۳ (۲۰/۱۰۰/۴۰۰)، FOCUS_MINUTES روز۲۵ (۲۴۰/۱۶۸۰/۷۴۴۰)، HABIT_PERCENT ماه۸۰٪ (۱..۱۰۰). دوره روز/هفته/ماه، ماه شمسی یا میلادی، weekdays حداقل یک، optional source زنگ/عادت فقط برای metric مربوط و source موجود. توضیح محاسبه دقیق: WAKE روز تأیید نزدیک هدف، challenge روز واقعی، task رخداد مستقل، focus مجموع ms work بدون مکث و استراحت، habit درصد روزهای واجدشرایط با ثبت دستی (نه مقدار هدف). eligible از زمان قبول و weekdays/rest؛ WAKE/CHALLENGE target min(goal,eligible)، HABIT ceil(eligible*percent/100)، سایر target ثابت مگر eligible=0. وضعیت REST/REACHED/IN_PROGRESS/ENDED/DECLINED/NOT_STARTED مطابق policy. نمایش rest بدون جریمه؛ تنظیم روزهای استراحت فقط امروز تا پایان دوره طبق repository، گذشته ممنوع؛ decline «این دوره را نمی‌خواهم» با اثر باقی ماندن فعالیت/XP، در همین دوره دوباره پیشنهاد نشود؛ تغییر هدف/دوره/روزها/منبع برای دوره بعد، snapshot و zone frozen؛ no retroactive or missed periods. ظرفیت 50000 و history 20/page، source حذف‌شده با پیام و انتخاب آینده. board ممکن است دوره را ایجاد کند طبق منطق موجود؛ ادعای صفحه همیشه بدون write نکن. 
## رکوردها، حالات و دسترسی
تاریخچه مأموریت جدا از گزارش؛ تاریخچه عمومی ledger قابل افزودن فقط اگر اتصال واقعی در UX23 تصویب شود، فعلاً تاریخچه مأموریت و گزارش‌های موجود؛ هیچ timestamp مدال یا نام فعالیت خصوصی از ledger اختراع نشود. خاموش/خالی/loading/error/limit/active/rest/reached/declined/ended و source missing جدا. متن «در مسیر / In progress»، «به هدف رسیدی / Goal reached»، «سه روز دلخواه کافی است / Any three days count»، «امتیازها از فعالیت واقعی به دست می‌آیند / Points come from real activity». هیچ تنبیه، قفل امکانات، رقابت یا فشار streak. 48dp hit، font200، TalkBack tier/value/target، RTL و ارقام UX04، رنگ تنها نشان نباشد. 
## پذیرش
PR01 همه XP و caps و onTime، PR02 opt-in/off/re-enable/dedup/revoke، PR03 level boundaries، PR04 18 medals IDs/targets/revoke، PR05 هفته شنبه و ۳ روز/جریان باز، PR06 گالری و detail بدون تاریخ جعلی، PR07 پنج mission limits/source/cycle، PR08 eligible/rest/target/decline، PR09 تغییر آینده و zone snapshot، PR10 تاریخچه pagination/limit، PR11 notification baseline/seen/no repeat، PR12 Today summary/off/error و no fake credit، PR13 FA/EN/RTL/200%/TalkBack/motion/priority alarm، PR14 upgrade و مدل ثابت. ActivityCatalogTest, AchievementCatalogTest, MissionPolicyTest شناسایی؛ اجرا نشده. فایل محتمل AchievementsPanel/MissionsScreen/Today/ActivityPreferencesPanel و navigation؛ engine/DB/ledger/schema unchanged. وابسته UX15/18/21–24.
