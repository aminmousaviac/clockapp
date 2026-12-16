# UX15 — گزارش‌ها و تاریخچه
طرح پیشنهادی؛ feature/insights/{InsightsScreen,OverviewPanel,TimelinePanel}، engine/insights و HistoryArchive؛ UX09–14. P27. هیچ تغییر runtime.
## معماری
بیشتر → گزارش‌ها: دو مقصد «خلاصه جامع / Overview» و «جزئیات بیدارباش / Wake details»، میانبر تخصصی کارها/تمرکز/عادت به صفحات موجود، نه گزارش تازه با داده تکراری. پیشرفت اختیاری و گزارش مستقل. خلاصه جامع بازه ۷/۳۰/۹۰ روز کامل تا دیروز و بازه قبلی هم‌اندازه؛ عنوان بازه تاریخ صریح. چهار کارت با عدد اصلی و واحد/مخرج: بیدارباش (withinFive/knownTargets، میانه فاصله signed، confirmed/observed؛ اختلاف نسبت به قبل فقط ≥۵ هدف معلوم در هر بازه، واحد درصد)، کار (تکمیل‌های retained، recurring و قبلی)، تمرکز (actual work، completed/all، rest و قبلی)، عادت (روزهای متمایز و habit-day pairs، manual+linked یک‌بار در هر روز، rest excluded؛ نه درصد رسیدن به هدف). کارت‌ها لینک جزئیات واقعی، no aggregate productivity score.
```text
گزارش‌ها [خلاصه | بیدارباش]
[۷ روز | ۳۰ روز | ۹۰ روز]
بازه کامل تا دیروز
[بیداری نزدیک هدف: ۵ از ۷] [کارهای تکمیل‌شده]
[زمان تمرکز] [روزهای فعالیت عادت]
روند فعالیت (محور و واحد)
جست‌وجوی سوابق >
[تازه‌سازی] [خروجی CSV]
```
روند موجود bucketهای OverviewMath: نوار زمان نسبی تمرکز در همین بازه و کار/habit-day به صورت عدد، طول bucket آخر ممکن است کوتاه‌تر باشد؛ chart time with axis/units/labels، متن جدول قابل خواندن، no invented daily data. نبود منبع — «ناموجود» با اخطار partial، صفر فقط منبع سالم و مقدار صفر؛ مقایسه ناموجود نه رشد صفر. تاریخچه wake live cap 2000/source و آرشیو جدا، قبل unlock ممکن است ناقص؛ توضیح نزدیک کارت/CSV. 
## جزئیات بیدارباش
فیلتر ۷/۳۰/۹۰/همه (بازه فعلی شامل امروز)، profile/individual ID شامل نام سابقه یا حذف‌شده، refresh/export snapshot ثابت. پنج زیرتب فعلی: خلاصه، روند، موسیقی، چالش‌ها، رویدادها. خلاصه: درصد confirmed/observed فقط مخرج مثبت، legacy standalone جدا؛ within ±۵min، میانگین ساعت تأیید، mean/median signed delay، fired/snoozed/skipped/missed/timedout/emergency، check confirmed/unanswered (ممکن است هر دو یک check باشند)، normal stops not confirmed، active days/known targets. «تأیید ثبت‌شده، نه اندازه‌گیری خواب». جزئیات آماری در صفحه قابل دسترس نه accordion. روند: آخرین۳۰ تأیید با هدف، خط صفر، بالا دیر/پایین زود، مقیاس symmetric، signed text، mean alarms before confirmation و لیست متن. بدون نتیجه پزشکی یا قضاوت. موسیقی top20: آخرین track ready پیش از action، confirmed/samples/median seconds، همبستگی نه علیت. چالش: نوع، solved/unavailable/median، no fake difficulty score. پیشنهادها همان ۶ code MORE_DATA/LATE_CONFIRM/SNOOZE/CHECKS/SENSOR/emergency، optional و هیچ auto change؛ لینک به تنظیمات فقط اگر مسیر موجود. 
## تاریخچه و خروجی
TimelinePanel: روزهای ثبت‌شده اخیر (۷)، weekday summaries، streak تقویمی که نبود داده قطع می‌کند؛ با استمرار هفتگی مدال یکی نیست. جستجوی عنوان normalized و outcome filter موجود، pagination ثابت سورس، timestamp محلی و توضیح outcome؛ حفظ query/filter/offset هنگام Back. جستجوی جامع ReportDetailsPanel: منبع Tasks/Focus/Habits، عنوان یا پروژه، ۳۰ رکورد/page، تاریخ، واحد و status؛ اصلاح/حذف فقط ماژول اصلی و ID معتبر، unified timeline و حذف cross-module هنوز وجود ندارد. CSV overview و wake مستقل، CreateDocument و خروجی UTF-8/مقادیر machine-safe، snapshot فیلترها، expiry/failed/cancel/success واقعی، نه پشتیبان کامل؛ هشدار فایل دارای داده شخصی و بدون رمز. هیچ ارسال آنلاین.
## حالات و پذیرش
FA/EN «گزارش ناقص / Partial report»، «داده ناموجود / Data unavailable»، «تأیید ثبت‌شده / Recorded confirmation»، «تغییر نسبت به دوره قبل (واحد درصد) / Change vs previous (percentage points)». Loading/partial/error/empty/no match/zero/insufficient separate. chart table fallback، رنگ همراه signed label/pattern، font200، 48dp، RTL، no animate on refresh/reduce motion. 
RP01 range windows exact، RP02 4 sources/missing vs zero، RP03 wake known-target comparison gate، RP04 all wake metrics/legacy/check overlap، RP05 trend last30/zero axis، RP06 tracks/challenges association only، RP07 existing suggestions no auto-change، RP08 timeline filters/paging/streak distinction، RP09 detail search 30/source routes، RP10 CSV snapshot/cancel/error/privacy، RP11 read error/retention cap/upgrade، RP12 FA/EN/RTL/200%/TalkBack. InsightMathTest, InsightTimelineTest, RedesignInsightsTest شناسایی؛ اجرا نشده. موتور/DB/format/retention بدون تغییر؛ ریسک مخرج غلط، تاریخ today vs complete days، no data و causal claims. وابسته UX14/16/18/19/23/24.
