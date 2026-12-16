# نقشه ناوبری و قرارداد route | UX02
طرح، نه تغییر کد. نام routeهای موجود حفظ و alias فقط برای مقصد منطقی جدید تعریف شود.
## نگاشت route موجود
|شناسه موجود|تب منطقی|والد پیش‌فرض/یادداشت|
|---|---|---|
|TODAY|TODAY|root|
|ALARMS|ALARMS|root|
|CLOCK|CLOCK|root|
|CALENDAR|CALENDAR (برنامه‌ها)|root؛ زیرتب‌ها حفظ|
|MORE|MORE|root|
|PROFILES|ALARMS|ALARMS|
|CHALLENGES|ALARMS (پیشنهاد)|ALARMS؛ ورودی MORE و ویرایش زنگ با origin|
|TIME_TOOLS|CLOCK|CLOCK؛ TIMER/STOPWATCH/COUNTDOWNS زیرمقصد|
|FOCUS|CALENDAR (پیشنهاد)|CALENDAR؛ ورودی CLOCK/TODAY حفظ|
|PRAYER|MORE (پیشنهاد)|MORE؛ تقویم/تنظیمات با origin و تاریخ|
|MUSIC|MORE|MORE؛ ویرایش صوت contextual|
|MISSIONS|MORE|MORE؛ عنوان پیشرفت من|
|INSIGHTS|MORE|MORE|
|SETTINGS|MORE|MORE|
|GENERAL|MORE|alias SETTINGS؛ نام ذخیره‌شده قدیمی معتبر|
|APPEARANCE|MORE|SETTINGS؛ زیرمقصد زبان/ظاهر|
|RING_APPEARANCE|MORE|SETTINGS؛ زمینه زنگ/پروفایل مستقل|
|PERMISSIONS|MORE|SETTINGS؛ origin مجوز اولویت|
|BACKUP|MORE|SETTINGS|
|ABOUT|MORE|SETTINGS|
|ALARM_BEHAVIOR|MORE|SETTINGS|
|WIDGETS (شناسه پیشنهادی UI)|MORE|WidgetManagerActivity موجود؛ wrapper در صورت نیاز؛ نه تغییر provider/intent فعلی|
|BEDTIME (زیرمقصد پیشنهادی)|ALARMS|همان ExtraTimePanel/ذخیره موجود، نه کپی داده|
جداسازی مالک منطقی شمارش معکوس از route TIME_TOOLS فعلی با زیرمقصد یا wrapper؛ تا پیاده‌سازی قرارداد EntryAction.COUNTDOWNS حفظ. تغییر route در UX23 بعد تصویب و با تست.
## نمودار (ترتیب معنایی)
```mermaid
flowchart TD
  T[امروز] --> N[زنگ جدید]
  T --> F[تمرکز]
  T --> P[کار یا رویداد جدید]
  A[زنگ‌ها] --> N
  A --> R[پروفایل و مدیریت]
  A --> C[چالش‌ها و QR]
  A --> B[خواب]
  N --> S[هوشمند / صدا / چالش / ظاهر]
  K[ساعت] --> W[جهانی و تبدیل]
  K --> X[تایمر و کرنومتر]
  K --> F
  L[برنامه‌ها] --> P
  L --> H[عادت‌ها]
  L --> F
  L --> D[تقویم و شمارش]
  M[بیشتر] --> G[پیشرفت من]
  M --> V[ویجت‌ها]
  M --> Q[اوقات شرعی]
  M --> I[گزارش‌ها]
  M --> C
  M --> U[موسیقی]
  M --> Z[تنظیمات]
  Z --> Y[پشتیبان / ظاهر / زبان / سلامت / راهنما]
```
## قرارداد Back و state
۱. overlay و دیالوگ/جستجو اول بسته؛ فرم تغییرکرده از هر مسیر خروج، Save/Discard/Continue (ذخیره/صرف‌نظر/ادامه ویرایش) فقط اگر dirty. Back در پیش‌نمایش، QR، picker یا برش به همان draft، نه خروج از کل فرم. در عملیات غیرقابل لغو، وضعیت و راه خروج صریح؛ زنگ واقعی همیشه مقدم.
۲. ورودی contextual از امروز/جستجو/تقویم/تنظیمات: origin دقیق شامل route، زیرتب، تاریخ، scroll و ID لازم؛ بازگشت همان context. ورود معمولی از تب مالک: parent. در صورت invalid/deleted ID، صفحه مالک + پیام قابل اقدام؛ هیچ رکورد یا draft جعلی.
۳. تب اصلی به تب دیگر: stack مستقل یا snapshot ریشه؛ بدون افزودن تاریخچه چرخش تب‌ها؛ حفظ زیرتب/فیلتر/scroll، editor تمام‌صفحه بدون bottom bar؛ بازگشت از ریشه غیر پیش‌فرض به ریشه منتخب و از آن به سیستم. لمس دوباره تب: بدون حذف draft یا شروع مجدد؛ در ریشه می‌تواند اسکرول بالای صفحه فقط اگر کاربر دوباره لمس کند (تست UX24). bottom bar فقط پنج ریشه، مانند فعلی؛ صفحه فرعی back واضح.
۴. مجوز از زنگ/امروز/تنظیمات به origin همان درخواست برمی‌گردد؛ Android Settings بازگشت→بازخوانی health و پیام وضعیت واقعی. preview نباید پخش/زمان‌بندی واقعی یا ثبت XP ایجاد کند.
۵. حفظ rememberSaveableStateHolder و state key ثابت؛ کلید جدید شامل stable destination ID و instance/draft ID، نه متن ترجمه یا index. از دست رفتن process با draft قابل بازیابی مطابق امکانات فعلی، هیچ داده ساختگی؛ ورودی خارجی در حالت draft dirty ابتدا مقصد pending را نگه دارد و پس از پایان/لغو باز کند. زنگ فعال استثنا: بی‌درنگ ring activity، draft محفوظ؛ هشدار و UI روی زنگ نیاید.
۶. trail فعلی string تا ۸ مورد است؛ پیشنهادی context stack نوع‌دار با cap قابل تست و dedup، بدون loop، no force rewrite؛ fallback والد منطقی سپس ریشه منتخب. musicDraft ViewModel و pauseSpotlight حفظ شوند.
## ورودی مستقیم (legacy contract)
EntryAction.NEW_ALARM → editor جدید فقط یک بار؛ NEW_EVENT → امروز یا تاریخ صریح انتخابی؛ NEW_TASK → editor عنوان؛ HABITS → زیرتب عادت؛ FOCUS → صفحه جاری (جلسه فعال اگر موجود؛ شروع خودکار ممنوع)؛ TIMER/STOPWATCH/COUNTDOWNS → زیرمقصد دقیق؛ WORLD_CLOCK → جهانی؛ WIDGETS → Activity مدیر موجود. همه نام‌ها ثابت، مصرف فقط بعد دریافت موفق و یک‌بار در recreation.
Intentهای MainActivity: open_today, open_focus, open_clock, open_prayer, open_calendar, open_habits, calendar_date, planner_task_id. اولویت فعلی cold: today > focus > calendar > prayer > clock؛ warm چند LaunchedEffect ممکن است رقابت کنند (ریسک کد، نه باگ بازتولیدشده). یک resolver با همان اولویت هر دو حالت، payload فقط برای مقصد مرتبط، اعتبار تاریخ/ID، open_habits تنها هم به برنامه‌ها/عادت برود (در کد فعلی pendingAction مستقل از route است). عدم بازنویسی shortcut/widget/provider extras. launch خارجی راهنما را pause کند و origin مصنوعی نداشته باشد؛ back به مالک/ریشه یا سیستم طبق قرارداد. مسیرهای alarm/notification مستقل engine/RingActivity بدون تغییر.
## جستجو
آیکن جستجو در هر پنج ریشه ثابت و header فرعی فهرستی اگر نیاز؛ نه فرم یا زنگ فعال. جستجوی امکانات جدا از جستجوی داده کار/رویداد؛ فارسی/انگلیسی همزمان، normalize ی/ک، نیم‌فاصله، اعراب، ارقام؛ exact > prefix > title contains > token title > alias؛ فقط قابلیت واقعی. حفظ ۲۷ شناسه موجود؛ افزودن شناسه مستقل برای کارها، تقویم، عادت، شمارش، خواب، QR، مدال، ویجت گالری، زبان، ظاهر، زمان ایران، سلامت، راهنما، فهرست/پروژه، ICS، ظاهر زنگ، آرشیو کرنومتر، تنظیم امروز. «QR» دو نتیجه متمایز کد بیدارباش/انتقال فقط اگر قابلیت انتقال QR واقعاً موجود باشد؛ پشتیبان فایل به عنوان QR معرفی نشود. جستجو: عنوان، توضیح کوتاه، breadcrumb مالک (مثلاً زنگ‌ها › چالش‌ها). نتیجه مستقیم نه بازکردن بیش‌تر. بدون نتیجه: متن ساده و پیشنهاد واژه/گروه، نه قابلیت ساختگی. نتایج با TalkBack قابل خواندن؛ query روی back حفظ اگر کاربر خواست دوباره جستجو کند.
