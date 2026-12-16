# UX13 — مرکز تمرکز و پومودورو
طرح پیشنهادی؛ شواهد FocusScreen.kt:28–254، FocusPresetEditor.kt:24–168، FocusHistory.kt:27–223، FocusLinkFields.kt:22–109، engine/focus/FocusModels.kt، UX01–12. P25، L30–32. بدون تغییر runtime.
## مدل واقعی و محدودیت
یک active FocusSession و preset snapshot، RUNNING/PAUSED/COMPLETED/ABANDONED، pause reason MANUAL/NEXT_PHASE/ALARM/REBOOT. phase WORK/SHORT_BREAK/LONG_BREAK، max120، اول WORK، مدت هر phase 1s..24h، مجموع≤7 روز؛ FLOW تنها WORK بدون duration و optional reminder 1min..24h. پیش‌فرض پومودورو 25/5/15، 4 دور، long every4 و finalBreak=true، auto=false (انتظار اقدام)، عمیق 45/50/90، آزاد. UI فعلی quick pomodoro/deep50/flow. موتور elapsed clock و checkpoint هر 15s یا boundary در visible، UI projection 250ms؛ هیچ countdown جدید مبتنی بر کاهش عدد. reboot مکث آخرین نقطه ذخیره‌شده؛ clock تغییر دیواری بر زمان اندازه‌گیری اثر نگذارد. صوت و cue/vibration فقط وقتی صفحه Focus visible و tab=0 و not muted/alarmActive طبق سورس؛ جلسه در پس‌زمینه ادامه دارد، notification delay/permission محدودیت واقعی. زنگ بیدارباش اولویت صوتی و start در alarmActive ممنوع؛ PAUSE/CONTINUE موجود، resume نیاز نبود زنگ فعال. 
## معماری و صفحه اصلی
ورودی از امروز، برنامه‌ها، ساعت، ویجت، جستجو → همان مرکز تمرکز/جلسه واحد؛ شروع خودکار ممنوع. زیرتب‌های موجود تمرکز/الگوها/تاریخچه/گزارش (برچسب کوتاه و قابل wrap). حالت بدون جلسه:
```text
مرکز تمرکز                 بازگشت
[تمرکز | الگوها | تاریخچه | گزارش]
           ۲۵:۰۰
      پومودورو · نمونه زمان الگوی منتخب
[پومودورو] [عمیق ۵۰] [آزاد]
عنوان جلسه (اختیاری)
تنظیم الگو >   همه الگوها >
ارتباط با کار یا هدف (اختیاری) >
[شروع تمرکز]
آخرین جلسه > (اگر موجود)
```
Hero مقدار اولین WORK یا شمارش آزاد 00:00 از preset، نه session active یا پیش‌بینی زمان واقعی؛ summary تعداد فاز و مجموع دقیق. شروع فقط repository و عنوان اختیاری≤150 یا label preset، حفظ selected preset/links/tags؛ busy و error، disable هنگام alarmActive با دلیل، read error loading جدا. permission notice در محل مربوط: اعلان‌ها غیرفعال → کنترل اعلان در دسترس نیست؛ exact unavailable → ممکن است اعلان مرحله دیر برسد اما اندازه‌گیری مستقل. 
حالت active:
```text
جلسه: مطالعه          مرحله ۱ از ۸
        ۱۸:۴۲
      تمرکز   /   در حال اجرا
      [پیشرفت مرحله]
تمرکز ثبت‌شده · استراحت ثبت‌شده
[مکث یا ادامه]    [پایان جلسه]
[بی‌صدا کردن] (اگر صوت)
مرحله بعدی و وضعیت واقعی
```
فعال، مکث دستی، زنگ، reboot، next phase waiting با label جدا؛ CONTINUE هنگام زنگ به معنی صوت همزمان نیست؛ دکمه resume تا نبود alarm فعال. FLOW شمارش افزایشی بدون progress جعلی و reminder اختیاری. پایان زودهنگام confirm «زمان ثبت‌شده در تاریخچه می‌ماند»، نه delete؛ نتیجه از history واقعی پس از پایان، کامل/زودهنگام، focus/rest و interruptions و goal credit اگر واقعی. عدم ادعای سنجش توجه ذهنی. پس از پایان و در مراجعه دوباره، آخرین جلسه لینک detail. 
## الگوها و ساخت چرخه
گالری ready 5 preset موجود (پومودورو، عمیق 45/50/90، آزاد)، saved list pagination50؛ Use فقط انتخاب، Customize/Edit، Duplicate new ID، Delete الگو با حفظ snapshot تاریخچه. الگوی اختصاصی صفحه مستقل با نام≤150، preview sequence قابل فهم (رنگ و label focus/rest)، دو عمل متفاوت «استفاده از الگو» (برگشت به setup بدون write library) و «ذخیره الگو» (write جدا)، Cancel حفظ وضعیت prior. 
پومودورو builder: work/short/long 1..1440min، rounds و longEvery 1..60، finalBreak switch، Apply cycle و خلاصه total/phase count؛ اعتبارسنجی model max7d/120؛ اگر phaseهای custom ویرایش شده‌اند تغییر builder با هشدار اثر. CUSTOM: فهرست مرحله با kind و duration، افزودن/ویرایش/حذف (اول WORK و حداقل یک)، move up مطابق کنترل موجود و accessible، repeat pattern 1..60 و total<=120؛ نمایش مرحله اول و مجموع؛ no silent reordering. FLOW: break reminder اختیاری خالی=off، 1..1440min. Auto advance switch و شرح انتظار در حالت خاموش. 
صدا و زنگ: pause for alarms (PAUSE/CONTINUE)، انتخاب فایل محلی content URI با مجوز پایدار یا خطای روشن، جایگزینی/حذف، volume 0–100، cue و vibrate؛ توضیح صریح «صدا و لرزش فقط وقتی صفحه تمرکز باز است؛ جلسه در پس‌زمینه ادامه دارد.» هیچ background audio جدید در طراحی. پیش‌نمایش صوت فقط اگر مسیر واقعی موجود و alarm priority، عدم افزودن fake playback. 
## ارتباط با برنامه‌ها
صفحه optional: انتخاب کار از picker جستجو/صفحه‌بندی، پروژه یا فهرست، هدف فعال، tags≤20 هرکدام50؛ no link/null و unavailable ID جدا. حفظ FocusLink snapshot و نام واقعی. هدف زمانی ثانیه focus، هدف تعدادی یک جلسه کامل، روز پایان اگر eligible؛ اعتبار منبع dedup در repository، نه UI. در detail امکان تکمیل کار مرتبط غیرتکراری با confirm، سری تکراری فقط مسیر تکمیل رخداد در Plans؛ حذف focus history سهم هدف آن را حذف می‌کند اما کار اصلی باقی؛ ویرایش title/task/project/tags زمان اندازه‌گیری و سهم اولیه goal را تغییر نمی‌دهد.
## تاریخچه و گزارش
History list تاریخ پایان، عنوان، status complete/early, focus/rest، pagination50 و export CSV حداکثر 10,000 (بدون truncation مخفی)، نام فایل ثابت و قالب machine-readable. detail: actual focus/rest, interruptions، phase history، goal credited یا no active credit، مرتبط task/estimate، edit/delete تایید؛ حذف session و contribution مطابق repository، no promises cross-module rollback. Reports امروز/۷/۳۰ روز، مجموع focus، complete/incomplete، میانگین، rest، interruptions، سری روزانه و breakdown task/project (top10 موجود و نام unavailable)، نمودار ساده با واحد و متن/جدول؛ no data vs 0، measured session not attention. مسیر اصلی گزارش ماژول حفظ و پیوند به گزارش کلی UX15 بدون ادغام مصنوعی داده.
## متن و دسترسی
«شروع تمرکز / Start focus»، «تمرکز آزاد / Free focus»، «مکث برای زنگ / Paused for alarm»، «مرحله بعد آماده است / Next phase is ready»، «پایان زودهنگام / Ended early»، «صدای انتخابی در دسترس نیست؛ جلسه بی‌صدا ادامه دارد / Sound unavailable; focus continues silently». Unknown error «عملیات انجام نشد»، علت دقیق فقط branch معلوم. 48dp، font200، tnum، RTL، TalkBack مقدار و phase بدون announce هر tick، progress خواندنی، safe actions landscape؛ motion 180ms محدود و reduce motion؛ no frame animation اضافی یا wake lock جدید. 
## پذیرش
FO01 پنج preset و defaults/phase count/final break، FO02 custom constraints 120/7d/first work/rounds، FO03 FLOW reminder/count-up، FO04 auto advance vs manual waiting، FO05 elapsed/reboot/checkpoint/wall change، FO06 single session و entry no auto-start، FO07 alarm priority PAUSE/CONTINUE/resume guard، FO08 foreground-only audio/cue و URI/permission، FO09 finish early/history real time و no fake credit، FO10 link/task/project/habit/tags و dedup/delete/edit semantics، FO11 CSV cap/pagination/report range، FO12 save vs use preset و snapshot/duplicate/delete، FO13 RTL/EN/200%/TalkBack/notification و real phone، FO14 failure/dirty/recreate/upgrade/no engine change. FocusPolicyTest, FocusReportsTest, HabitPolicyTest, TaskReminderPolicyTest شناسایی؛ اجرا نشده. فایل‌های محتمل FocusScreen/PresetEditor/History/LinkFields/navigation/Today؛ موتور FocusPolicy/Scheduler/Audio، DB، notification action و IDs بدون تغییر مگر ضرورت جداگانه تاییدشده. وابستگی UX11/12/14/15/17/18/21/23/24؛ ریسک timer drift، اولویت زنگ، وعده صوت پس‌زمینه، duplicate credit و حذف داده.
