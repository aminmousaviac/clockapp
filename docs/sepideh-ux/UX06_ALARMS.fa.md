# UX06 — ساخت، ویرایش و مدیریت زنگ‌ها
طراحی پیشنهادی؛ مبنا UX01–04 و سورس AlarmScreen.kt:56–556، AlarmDraft.kt، AlarmSoundPicker.kt:34–125، AdvancedScheduling.kt:24–129، ProfileScreen.kt:22–146، WakeCountdownNotice.kt. P01/P15/P16/P19/P32/P33. هیچ تغییر runtime.
## صفحه زنگ‌ها
بالا ساعت بعدی/وضعیت سلامت، CTA ثابت «+ زنگ جدید»؛ فهرست مستقل از گروه، ردیف هر زنگ: زمان یا نام وقت شرعی و offset، نام، تکرار/تاریخ، نشان هوشمند/چالش اگر فعال، وضعیت روشن/خاموش/توقف یا نوبت فعال با داده واقعی، سوییچ مستقل، منوی سه نقطه. لمس متن و ساعت→ویرایش؛ سوییچ→همان save engine و نتیجه؛ منو→ویرایش، کپی (خاموش)، فردا زنگ نزن/برگرداندن، ویرایش نوبت بعد (فقط تاریخ/کل برنامه)، حذف با اثر. گزینه‌های ناسازگار غیرفعال با علت. حفظ منطق consumed one-shot/rearm و fixed date، legacyAlarmId، group ID، schedule IDs. «پروفایل‌ها»، «چالش‌ها»، «یادآوری خواب»، «برنامه آینده و تداخل»، «مدیریت گروهی»، «سلامت زنگ» لینک مستقیم. هیچ انبوه کارت بی‌معنی.
## ویرایشگر ساده
```text
بازگشت       زنگ جدید / ویرایش زنگ
           ۰۶:۳۰ [انتخاب ساعت]
تکرار / تاریخ                 یک‌بار >
حالت بیدارباش                 معمولی >
چالش بیدارباش                 بدون چالش >
صدای زنگ                      صدای گوشی > [نمونه]
[نام زنگ] اختیاری
[پیش‌نمایش کوتاه زمان واقعی محاسبه‌شده]
تنظیمات اختصاصی (همه لینک مستقیم، نه accordion)
  صدا و تعویق >
  بررسی بیداری >
  برنامه و پروفایل >
  ظاهر و خوشامدگویی >
  آمادگی زنگ >
[ذخیره زنگ] footer امن
```
زنگ معمولی فقط ساعت، تکرار، ذخیره (۳ تصمیم، سایر پیش‌فرض موجود). حالت جدید از همان initial WakeProfile و default موجود؛ تغییر preset بدون اقدام کاربر ممنوع. نام inline اختیاری با 100 char، default «زنگ»؛ هیچ الزام نام. حالت fixed date و prayer time عنوان و picker مطابق رفتار؛ اگر فقط نوبت بعد ویرایش می‌شود lock تاریخ حفظ. انتخاب تکرار sheet/صفحه کوتاه: یک‌بار نزدیک‌ترین نوبت، هر روز، روزهای هفته، تاریخ مشخص؛ Saturday start FA مطابق WeekdayOrder، EN ترتیب موجود؛ ۷ روز wrap، full label TalkBack. انتخاب تاریخ خاص شمسی/میلادی مطابق capability؛ جایگزینی DatePicker بدون تست تبدیل ممنوع. اگر days=0 باعث حذف holiday/prayer rules در save می‌شود هشدار صریح قبل تأیید؛ بدون حذف خاموش. سوییچ فعال در صفحه برنامه و پیش‌نمایش خلاصه خاموش.
## صفحات فرعی و نگاشت فیلد
|صفحه|تمام فیلدها/عمل|اثر|
|---|---|---|
|حالت بیدارباش|SINGLE/BY_TARGET/AROUND_TARGET/CUSTOM؛ preset و پیشرفته UX07|draft window/seed|
|چالش|انتخاب و تنظیم/تمرین UX08|challenge draft، QR library مستقل|
|صدای زنگ|صدای پیش‌فرض گوشی، داخلی سپیده، آهنگ گوشی، پلی‌لیست موجود/جدید، sample|playlistId/builtInTone؛ ذخیره کتابخانه مستقل؛ لغو زنگ آن را حذف نمی‌کند|
|صدا و تعویق|builtIn fallback، volume 1–100، ramp 0–120s، vibrate، snooze 1–30min، timeout 1–120min، shared skip/snooze 0–10؛ AlarmSoundSample|همان AlarmSpec و skipLimit؛ stepper و slider عدددار، واحد و حد، عدم تغییر volume سیستم|
|بررسی بیداری|on/off، 1–5 بررسی، فاصله 1–60min، پاسخ 15–300s، challenge مستقل یا fallback چالش اصلی، تمرین، آزمون 15s|UX07/08؛ آزمون واقعی مجزا|
|برنامه و پروفایل|enabled، group فقط اگر مجاز، holiday normal/skip/alternate + Friday/time، prayer event/offset/city snapshot/estimated، توقف تا تاریخ inclusive، استثنا date skip/time/edit/remove|همان model؛ یک‌بار قواعد تکرار ندارد|
|ظاهر و خوشامدگویی|ارثی/پیش‌فرض/دلخواه/مخفی، title/message، preview، ظاهر اختصاصی زنگ ذخیره‌شده|greeting draft؛ ظاهر جداگانه ذخیره می‌شود؛ new alarm قبل save فقط preview عمومی/گروه|
|آمادگی|exact/notification/fullscreen/battery, challenge sensor/camera/QR, audio readable/fallback، بررسی دوباره و مجوز|هیچ auto grant؛ بررسی پیش‌نیاز نه تضمین|
تمام صفحات draft shared initial.id و stateSaver؛ Back به همان editor و scroll، «اعمال» فقط draft؛ Cancel تغییرات همان زیرصفحه را لغو کند اگر پیاده‌سازی snapshot ممکن باشد، بدون برگشت write مستقل. تغییرات QR/موسیقی/ظاهر مستقل با هشدار پیش از ذخیره و در discard dialog. preview media با 15s AlarmSoundCard و 30s audition مطابق مسیر موجود؛ stop on leaving/ringing؛ alarm volume متفاوت. MusicScreen/FullClipEditor/PlaylistTools همه امکانات کتابخانه، search/filter/multiselect/clip/wave/order/merge/audit و اجازه دسترسی حفظ؛ UX18 جزئیات عمومی موسیقی.
## ذخیره و ایمنی
valid plan و future fixed date اگر enabled، fresh preview با timestamp واقعی پیش از save؛ اگر تغییر کرد refresh+review و دوباره save، نه bypass. readiness warnings دقیق با ۳ عمل «بررسی آمادگی»، «ذخیره خاموش»، «ذخیره با وجود هشدار» و توضیح fallback محدود. disabled save معتبر طبق منطق. Save فقط یک بار، loading، نتیجه موفق کامل/ذخیره ولی زمان‌بندی نیاز بررسی/ناموفق؛ error draft حفظ. wake countdown notice بعد موفق، زمان تا اولین زنگ، target، زنگ دیگر زودتر، کوتاهی زمان و edit؛ محاسبه موجود حفظ. dirty Back → صرف‌نظر/ادامه؛ اثر write مستقل باقی. no fake confirmation.
## مدیریت پیشرفته
برنامه آینده 7/14/30 روز، تداخل همپوشانی/فاصله ≤5min هشدار نه لغو، لینک هر زنگ و همه slots با toggle، سقف نمایش 100 و conflict 20 فعلی صریح؛ تعطیلات coverage هشدار و unknown normal. مدیریت گروهی full page: انتخاب/همه، نوع روشن/خاموش/shift ±180min/توقف تا تاریخ/لغو توقف، preview دامنه، تأیید و receipt شمار موفق/خطا/نیاز بررسی؛ عبور ساعت ثابت از نیمه‌شب رد و offset شرعی در حد، استثناها حفظ. هیچ rollback جعلی.
پروفایل: کارت گروه نام/آیکن/رنگ/تعداد برنامه؛ detail هر برنامه مستقل، افزودن، کپی خاموش، همه روشن/خاموش، ظاهر گروه، تغییر نام/آیکن/رنگ، حذف گروه با تعداد و اثر، کپی گروه خاموش؛ اعمال مشترک از زنگ مرجع فقط sound/challenge/check/skip نه time/day/window، نتیجه واقعی. حفظ source IDs و رفتار group. اگر action فعلی نتیجه جزئی دارد گزارش جدا.
## حالت‌ها، متن، تست
FA/EN UX04 L07–11,L18–19,L26؛ New alarm, Save alarm, Repeat, Wake-up challenge, Alarm sound, Save disabled, Review readiness؛ empty/no alarm، active/recovery/error/disabled/permission و pending جدا. DS tokens، 48dp hit، toggle label و state، 200% و RTL، زمان بزرگ responsive، pinned footer SafePages، بدون animation که اجرا را عقب اندازد.
A06-01 simple ۳ تصمیم، A06-02 حفظ تمام فیلد و roundtrip legacy، A06-03 date/one-shot/holiday/prayer/exception و warning، A06-04 fresh review، A06-05 readiness سه عمل، A06-06 shared allowance و ranges، A06-07 copy/group/bulk receipt، A06-08 preview stop و cancel مستقل، A06-09 alarm active/lock/reboot/Doze/permission و upgrade، A06-10 dirty/recreate/RTL/200%، A06-11 countdown first vs target و hidden، A06-12 conflict فقط هشدار. AlarmDraftTest, AlarmTimesTest, WakeCountdownTest, AlarmJournalRecoveryTest, WakeDraftScheduleTest, AlarmBehaviorPreferencesTest شناسایی؛ اجرا نشده. فایل‌های محتمل AlarmScreen, AdvancedScheduling, ProfileScreen, AlarmSoundPicker, WakeCountdownNotice, shared components؛ engine/model/schema/signature/manifest بدون تغییر؛ UX07/08/18/23 وابسته. ریسک اصلی false promise و حذف state/independent write.
