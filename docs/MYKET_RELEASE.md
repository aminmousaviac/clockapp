# سپیده | بسته انتشار مایکت — 1.2.0

## مشخصات پیشنهادی
- عنوان: سپیده | ساعت و بیدارباش هوشمند
- English title: Sepideh – Smart Alarm Clock
- Package: ir.clockapp
- Version: 1.2.0 (19)
- دسته پیشنهادی: ابزارها؛ قیمت: رایگان؛ فارسی و انگلیسی؛ Android 8.0+.
- بدون حساب، بدون تبلیغات، بدون پرداخت درون‌برنامه‌ای؛ بدون مجوز اینترنت.
- پنل: https://developer.myket.ir/
- آیکون: لوگوی آبی مصوب. تصویر فروشگاه را از اصل لوگو با اندازه مورد پذیرش پنل تهیه کنید؛ بزرگ‌نمایی آیکون کوچک جای فایل اصلی را نمی‌گیرد.
- سیاست حریم خصوصی: docs/PRIVACY.md و داخل درباره سپیده. پیش از ارسال، URL عمومی پایدار و ایمیل تماس توسعه‌دهنده در پنل تعیین شود.

## توضیح کوتاه
بیدارباش هوشمند، چالش‌های بیداری، موسیقی دلخواه، ساعت و ویجت‌های قابل شخصی‌سازی؛ کاملاً آفلاین.

## توضیح کامل
سپیده به شما کمک می‌کند ساعت بیداری و تجربه شروع روز را مطابق سلیقه خود تنظیم کنید.
• زنگ معمولی و بیدارباش هوشمند با بازه زمانی، تعداد و فاصله زنگ‌ها؛ پروفایل و برنامه تکرار روزانه.
• چالش‌های ریاضی، حافظه، پازل اعداد، تایپ، قدم‌زدن و اسکن QR با تنظیم سطح و تعداد مراحل؛ ساخت QR قابل چاپ و تمرین پیش از استفاده.
• بررسی مجدد بیداری پس از قطع زنگ؛ در صورت عدم پاسخ، زنگ دوباره فعال می‌شود.
• انتخاب مستقیم آهنگ و پلی‌لیست محلی، برش بازه موسیقی با نمودار موج صوتی و پیش‌نمایش، حجم صدا و لرزش.
• شخصی‌سازی عکس پس‌زمینه، ظاهر صفحه زنگ، رنگ، فونت و ساعت.
• ساعت دیجیتال، ورقه‌ای داخل برنامه و عقربه‌ای، ویجت با تقویم شمسی و میلادی؛ قابلیت‌های بعضی ویجت‌ها به نسخه اندروید وابسته‌اند.
• تایمر، کرنومتر، ساعت جهانی و رومیزی، آمار بیداری، پشتیبان‌گیری و زبان فارسی و انگلیسی.
این برنامه آفلاین است. پیش از اتکا به زنگ، مجوزهای ضروری را فعال کنید و زنگ آزمایشی را اجرا کنید. عملکرد دستگاه، تنظیمات مصرف باتری و مجوزها بر زنگ اثر می‌گذارند.
Created ByJavad

## تصاویر واقعی لازم
1. تنظیم ساده زنگ و انتخاب موسیقی
2. نمودار بازه بیدارباش هوشمند
3. چالش‌های مستقل و تعداد دور
4. QR و تمرین
5. ویرایش موج صوتی
6. ظاهر صفحه زنگ
7. ویجت دیجیتال/عقربه‌ای
8. آمار و تم‌ها
تصاویر باید از Build نهایی روی دستگاه واقعی گرفته شوند؛ ماکاپ به عنوان تصویر واقعی منتشر نشود.

## امضای دائمی (مراحل روی دستگاه مالک)
کلید فعلی CI آزمایشی است و برای فروشگاه مجاز به استفاده در این فرایند نیست. کلید تولید را فقط مالک در محیط امن بسازد و نسخه پشتیبان رمزگذاری‌شده و آفلاین نگه دارد. رمزها/کلید را در گیت، چت، لاگ یا فایل عمومی قرار ندهید. کلید امضا برای همه به‌روزرسانی‌های همین شناسه بسته لازم است.
```bash
keytool -genkeypair -v -keystore sepideh-release.jks -alias sepideh -keyalg RSA -keysize 3072 -validity 10000
export SEPIDEH_KEYSTORE_PATH="/absolute/private/path/sepideh-release.jks"
export SEPIDEH_KEY_ALIAS="sepideh"
read -rs -p "Keystore password: " SEPIDEH_STORE_PASSWORD; echo
read -rs -p "Key password: " SEPIDEH_KEY_PASSWORD; echo
export SEPIDEH_STORE_PASSWORD SEPIDEH_KEY_PASSWORD
gradle --no-daemon :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
unset SEPIDEH_STORE_PASSWORD SEPIDEH_KEY_PASSWORD
```
Gradle 8.9, Java 17, Android SDK 35. Do not upload app-release-unsigned.apk or the CI test APK to Myket. Verify signing fingerprint and version. If test signing differs, backup, uninstall the test app, install the signed release, restore disabled copies and explicitly re-enable alarms. If same package ID is unavailable in the store, resolve ownership before changing it.

## گیت انتشار
- CI: unit tests, lintDebug, debug APK signature, release APK compile and package/Internet/debuggable check.
- Device: docs/P04_UI_ACCEPTANCE.md plus lock screen, overnight alarm, reboot before unlock, smart wake cancellation, wake check, emergency, playlist playback, backup restore, widget resize. No simulated test result counts as physical acceptance.
- Owner: permanent key and store account, actual screenshots, support contact, review current Myket requirements inside panel, upload signed release.
- After approval, publish manually. Public GitHub 1.1.2 test release remains untouched.
