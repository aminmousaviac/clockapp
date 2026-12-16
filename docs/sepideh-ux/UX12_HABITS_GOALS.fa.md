# UX12 — عادت‌ها و هدف‌ها
طرح پیشنهادی؛ مبنا UX01–11؛ HabitsScreen.kt:26–177، HabitDetail.kt:24–178، engine/habits/HabitModels.kt:10–50 و HabitRepository. P24، UX04 L33–36.
## مدل واقعی و معنای هدف
COUNT تعداد و TIME مدت به ثانیه؛ target 1..100000 یا 1..31*86400s، UI زمان به دقیقه با حفظ مقادیر قدیمی/دقت ثانیه، تبدیل فقط در مرز UI. DAY/WEEK/MONTH: هفته شنبه تا جمعه حتی EN، ماه شمسی یا میلادی مستقل از زبان. target کل دوره است، نه ضرب روزها؛ eligible days روزهای برنامه از start و بدون rest؛ sum فقط تا تاریخ انتخابی و eligible؛ اگر هیچ روز واجدشرایط نیست target=0 و reached=false، نه 100%. روز استراحت ثبت‌ها را نگه می‌دارد اما در محاسبه کنار می‌گذارد؛ هدف دوره در صورت وجود روز واجدشرایط کم نمی‌شود. pause/archive جلوی ثبت جدید؛ canRecord: not paused/archived، date<=today، scheduled، not rest. تغییر هدف/برنامه محاسبه نمایش را تغییر می‌دهد، نه اصل ثبت‌ها. 
## صفحه اصلی
برنامه‌ها → عادت‌ها، CTA «عادت یا هدف جدید»، بخش امروز و مدیریت عادت‌های بایگانی‌شده از لینک مستقیم، نه سوییچ مبهم. کارت فعال: نام، مقدار امروز با واحد، هدف دوره و مقدار واقعی، نوار درصد فقط target>0، دوره و وضعیت متنی؛ «+۱ بار» یا «+۵ دقیقه» سریع طبق UI فعلی فقط eligible؛ پس از ثبت موفق refresh و feedback، no fake increment; لینک جزئیات و تاریخچه. اگر rest/unscheduled/paused/archived، action غیرفعال با دلیل؛ هدف reached به معنای ممنوعیت ثبت بیشتر نیست (طبق canRecord). صفحه امروز تنها خلاصه خواندنی و لینک تا اتصال UX23. pagination50 و داده‌های ناموجود جدا.
```text
عادت‌ها و هدف‌ها       بایگانی >
[+ عادت یا هدف جدید]
مطالعه     هدف هفتگی
امروز ۲۵ دقیقه
۱۲۰ از ۱۸۰ دقیقه  [████░]
[+۵ دقیقه] [جزئیات]
پیاده‌روی   روز استراحت
[ثبت غیرفعال: روز استراحت] [جزئیات]
```
## ساخت / ویرایش
عنوان≤150، نوع «تعداد دفعات / Number of times» یا «مدت‌زمان / Time» با مثال، مقدار target مثبت، دوره روز/هفته/ماه، روزهای هفته حداقل یک انتخاب mask1..127، تاریخ شروع، ماه شمسی/میلادی فقط برای monthly. فیلدهای زمان minute طبق editor موجود و مدل seconds؛ اگر تغییر نوع مقدار پیش‌فرض را تغییر می‌دهد preview و توضیح قبل اعمال، نه تغییر ثبت تاریخی یا مهاجرت خودکار. حفظ قرارداد فعلی تغییر unit موجود در صورت مجاز بودن repository؛ اگر داده قدیمی ناسازگار، در اجرا باید بررسی و warning دقیق شود؛ قابلیت حذف نشود. نام، نوع و هدف در فرم اصلی؛ «روزهای برنامه» و تقویم در صفحه کوتاه؛ Save/Cancel/dirty و error field. نمونه «هدف هفتگی: مجموع ۱۸۰ دقیقه از شنبه تا جمعه»، نه هدف هر روز. 
## جزئیات و تاریخچه
header نام و وضعیت، CTA ثبت پیشرفت (برای روز انتخاب‌شده و canRecord)، ویرایش هدف. انتخاب امروز یا گذشته (future رد)، مقدار روز، مقدار دستی جدا از منابع کار/تمرکز، دوره فعلی و قبلی. dialog «تنظیم پیشرفت دستی» مقدار کل manual روز را جایگزین می‌کند، نه افزودن به مجموع همه منابع؛ دکمه + سریع در صفحه اصلی اثر افزایشی فعلی؛ عدم تبدیل واحد به اشتباه. Rest day switch فقط scheduled و <=today، توضیح حفظ entry/عدم احتساب؛ no penalty. روند 7/30 روز، bar با مقدار و واحد و rest/unscheduled label، دسترسی متنی؛ صفر داده با unavailable فرق دارد. «ثبت‌های این روز» list source MANUAL/TASK/FOCUS و amount، pagination50، حذف یک ثبت با تایید فقط contribution نه task/session اصلی؛ مدیریت در منوی مستقل pause/resume، archive/restore، delete habit/history/rest days با پیشنهاد حفظ از طریق archive، رسید واقعی. 
## پیوند با کار و تمرکز
RecordTaskHabitDialog از کار تکمیل‌شده یا رخداد کامل: انتخاب هدف COUNT فعال واجد شرایط و pagination، یک بار در روز واقعی تکمیل، taskId+occurrence stable key و dedup در repository؛ عدم اعطای خودکار امتیاز برای checkbox، خطای eligibility مشخص/unknown. تمرکز مرتبط: TIME مقدار ثانیه ثبت‌شده، COUNT یک جلسه کامل، روز پایان اگر eligible؛ توضیح در UX13؛ حذف entry اثر فقط habit و تغییر source رفتار واقعی repository. عدم بازسازی خودکار امتیاز و نمره پزشکی یا ارزیابی اخلاقی.
## کپی، حالات، دسترسی
«ثبت پیشرفت / Log progress»، «روز استراحت / Rest day»، «امروز در برنامه نیست / Not scheduled today»، «به هدف رسیدی / Goal reached»، «هیچ روز برنامه‌ریزی‌شده‌ای در این دوره نیست / No scheduled days this period»، «تغییر هدف، محاسبه پیشرفت را تغییر می‌دهد؛ ثبت‌ها باقی می‌مانند». Loading/failed/empty/disabled/busy/archived/paused/rest/zero target/over target هرکدام جدا. 48dp و font200، RTL، نمودار متن و pattern، درصد بدون رنگ تنها، اعداد محلی، reduce motion، no confetti اجباری؛ animation progress پس از write واقعی و با کاهش حرکت. 
## پذیرش
HG01 count/time units/target limits، HG02 DAY/WEEK/MONTH و شمسی/میلادی، HG03 eligibility و rest بدون حذف/تغییر target اشتباه، HG04 quick add و manual total مستقل، HG05 past/date bounds و no future، HG06 تغییر هدف/برنامه بدون دستکاری entries و unit legacy review، HG07 تاریخچه 7/30 و pagination/previous period، HG08 pause/archive/delete/restore semantics، HG09 task completion occurrence dedup، HG10 focus credit و source removal، HG11 no reward fabricated/error/draft/roundtrip، HG12 FA/EN/200%/TalkBack و Today routing. HabitPolicyTest و مدل‌ها/FocusPolicyTest مرتبط شناسایی؛ اجرا نشده. فایل‌های محتمل HabitsScreen/HabitDetail/Today/FocusLinkFields؛ repository/DB/XP semantics ثابت، وابسته UX11/13/14/15/17/23/24. ریسک confusion count vs minutes و rest target/duplicate credit و تاریخ واقعی پایان.
