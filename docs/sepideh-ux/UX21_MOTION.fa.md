# UX21 — حرکت و بازخورد
طراحی، نه اجرا. شواهد: ClockScreen.kt:72–80,149–170,232 (clockNow و Animatable و گزینه 0/250/440/700)، MainActivity.onStop:98 (stop preview/focus audio و pause tour)، SpotlightTour.kt:123–131، SafePages.kt. UX03/04/05–20.
## قرارداد
حرکت برای توضیح تغییر حالت، نه نمایش تزئینی مستمر. منطق زمان/صدا/ذخیره از حرکت مستقل. زمان‌ها از state واقعی؛ موفقیت فقط بعد پاسخ write؛ failure draft را حفظ می‌کند اگر واقعاً حفظ شده. هیچ animation یا delay قبل dispatch زنگ/توقف اضطراری/تعویق/مجوز. انیمیشن خارج صفحه dispose، لغو سریع با تغییر مقصد، عدم اجرای مجدد پس از recreation. از امکانات Material3/Compose موجود و یک policy سبک استفاده شود؛ بدون کتابخانه/سرویس جدید. 
|تعامل|طول پیشنهادی|رفتار|
|---|---|---|
|press/ripple|80–120ms|بازخورد محلی، action فوری|
|selected chip/toggle|120–160ms|check و رنگ/outline، state حقیقی|
|گسترش توضیح کوتاه|180–220ms|بدون nested accordion یا جابه‌جایی ناخواسته focus|
|تغییر مقصد/زیرتب|160–200ms|fade کوتاه، بدون slide تمام صفحه در RTL؛ Back فوری|
|dialog/sheet|180–240ms|focus/IME محفوظ و cancel صریح|
|progress پس از ثبت|160–200ms|از مقدار واقعی قبل به بعد، بدون fake loading|
|مدال جدید|حداکثر 400ms یک بار|فقط transition واقعی، opt-in، بی‌صدا، بدون confetti اجباری|
|clock flip|0/250/440/700ms فعلی|حفظ مقدار کاربر، در کاهش حرکت snap|
|ring/active timer/check|0ms اضافی|dispatch/controls فوری؛ شمارش واقعی|
reduce motion: ترجیح Android animator duration scale صفر و Compose motion duration scale؛ API دقیق با نسخه Compose موجود بررسی، از setting جدید غیرضروری پرهیز. motion تزئینی صفر، حتی اگر clock flip ذخیره 700 است مقدار ذخیره تغییر نکند؛ feedback با متن/آیکن؛ هیچ pulse تکرارشونده. در مقیاس غیرصفر احترام به سیستم، duration اعلام‌شده پایه است نه ضمانت. Haptic فقط action صریح غیرحساس و تنظیم سیستم، پیش‌فرض عدم افزودن لرزش تازه؛ صوت نمونه فقط مسیر موجود، alarm preemption.
## جریان‌ها
Save → busy واقعی و منع double tap → success/error؛ بدون تاخیر مصنوعی و snackbar مزاحم زنگ. انتخاب گالری → preview draft → apply؛ cancel بدون write (library مستقل مستثنا). alarm active → قطع انیمیشن/preview/tour و ring؛ back draft پس از اتمام با state معتبر. Timer/focus update از elapsed/deadline موجود، نه animation progress source. QR scan/steps status از engine؛ shake خطا یا flash ممنوع، متن روشن. گزارش و نمودار با refresh بدون scroll jump، هیچ count-up جعلی. Guided tour فقط highlight واقعی و fallback.
## پذیرش
MO01 duration policy و reduce motion (از جمله flip)، MO02 no runtime timer drift با rapid navigation/background، MO03 no duplicate mutation و feedback پس از write، MO04 alarm preemption و no extra delay، MO05 no replay medal/guide on recreation، MO06 preview audio stop/lifecycle، MO07 focus/scroll/RTL و no motion blocker، MO08 بررسی frame timing روی گوشی و عدم اضافه کردن wake lock/job. تست‌های Clock/Focus/Alarm/Tour و ابزار profiler در UX24؛ اجرا نشده. فایل محتمل core/designsystem، ClockScreen، feature/activity/onboarding و UI؛ engine/permissions/data ثابت. وابستگی UX22/23/24؛ خطر motion-induced nausea، جابه‌جایی focus، battery و delay.
