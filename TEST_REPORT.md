## بازبینی رابط کاربری سپیده در ۱۷ دسامبر ۲۰۲۶

اجرای آفلاین با Gradle 8.9، جاوا ۱۷ و SDK 35 از کش وابستگی‌های محلی انجام شد. کارهای بدون تغییر می‌توانند از خروجی معتبر قبلی استفاده کنند.

```bash
bash scripts/test-release-verifier.sh
gradle --offline --no-daemon --max-workers=2 -Dorg.gradle.jvmargs="-Xmx3200m -Dfile.encoding=UTF-8" :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:lintDebug :app:lintRelease --continue
```

- آزمون اسکریپت اعتبارسنجی با گواهی آزمایشی موفق بود. امضای مالک بررسی نشد.
- ۳۳۷ آزمون واحد موفق، بدون شکست، خطا یا مورد ردشده. سه آزمون جدید نقش واقعی رنگ محتوای Material، استفاده از فاصلهٔ گزارش‌شده حتی وقتی صفر است و تعداد ستون‌ها را بررسی می‌کنند.
- ساخت Debug، Release بدون امضای انتشار و بستهٔ آزمون دستگاه موفق بود. شناسه، نسخه، حداقل SDK و هدف با aapt بررسی شدند. مجوز اینترنت وجود ندارد. بررسی zipalign موفق بود.
- بررسی Lint بدون خطا انجام شد. Debug دارای ۵۵ و Release دارای ۶۰ هشدار است.

دستگاه و شبیه‌ساز در دسترس نبودند و connectedDebugAndroidTest اجرا نشد. بررسی بصری روی گوشی همچنان لازم است.

1. در پوسته‌های روشن، تیره و قرمز سفارشی، ساعت و عنوان زنگ بعدی، عنوان زنگ خاموش و روشن، وضعیت و منوی سه‌نقطه را مقایسه کنید. خطا و حذف باید قابل تشخیص باشند.
2. در فارسی و انگلیسی با فونت عادی و ۲۰۰ درصد، همهٔ مقصدهای «بیشتر» را باز کنید و برگردید. یادآوری خواب باید به تنظیم خود ابزار برسد. بازه‌های گزارش، خروجی و راهنما را بررسی کنید.
3. در ناوبری حرکتی و سه‌دکمه‌ای، با چرخش و باز و بسته کردن صفحه‌کلید، نوار اصلی، صفحات فرعی بدون نوار، ویرایشگر زنگ، دیالوگ و دکمه‌های ثابت و پیمایشی را بررسی کنید. پایین‌ترین دکمه باید بدون برخورد با کنترل‌های اندروید لمس شود.


---

## گزارش تحویل پیشین

# گزارش آزمون نسخهٔ محلی

آزمون‌ها در لینوکس با Temurin 17، Gradle 8.9، Android SDK 35 و Build Tools نسخه‌های 34 و 35 اجرا شدند. این اجرا از کش ساخت استفاده کرد. نتیجه‌های محیط از دست رفتهٔ قبلی در شمارش منظور نشده‌اند.

```bash
bash scripts/test-release-verifier.sh
gradle --no-daemon --max-workers=2 -Dorg.gradle.jvmargs="-Xmx3200m -Dfile.encoding=UTF-8" :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:lintDebug :app:lintRelease --continue
```

|بررسی|نتیجه|
|---|---|
|اعتبارسنج انتشار|موفق با دادهٔ آزمایشی، بدون کلید مالک|
|compileDebugKotlin|موفق|
|testDebugUnitTest|موفق|
|assembleDebug|موفق|
|assembleDebugAndroidTest|موفق|
|assembleRelease|موفق|
|lintDebug|موفق|
|lintRelease|موفق|
|connectedDebugAndroidTest|اجرا نشد. دستگاه یا شبیه‌ساز فعال در دسترس نبود.|

گزارش XML برای 85 کلاس، 334 آزمون، 0 شکست، 0 خطا و 0 مورد ردشده ثبت کرد.

`BUILD SUCCESSFUL in 9m 2s`

## Lint debug

{'Warning': 55, 'Information': 1}

- Warning · ApplySharedPref · AlarmStorage.kt 34
- Warning · UnusedAttribute · AndroidManifest.xml 25
- Warning · UnusedAttribute · AndroidManifest.xml 25
- Warning · UnusedAttribute · calendar_widget_info.xml 3
- Warning · UnusedAttribute · calendar_widget_info.xml 3
- Warning · UnusedAttribute · calendar_widget_info.xml 4
- Warning · UnusedAttribute · calendar_widget_info.xml 5
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · flip_widget_info.xml 4
- Warning · UnusedAttribute · flip_widget_info.xml 4
- Warning · UnusedAttribute · flip_widget_info.xml 5
- Warning · UnusedAttribute · flip_widget_info.xml 7
- Warning · UnusedAttribute · prayer_widget_info.xml 4
- Warning · UnusedAttribute · prayer_widget_info.xml 4
- Warning · UnusedAttribute · prayer_widget_info.xml 5
- Warning · UnusedAttribute · prayer_widget_info.xml 7
- Warning · GradleDependency · build.gradle.kts 76
- Warning · GradleDependency · build.gradle.kts 82
- Warning · GradleDependency · build.gradle.kts 87
- Warning · UnsupportedChromeOsCameraSystemFeature · ChallengeReadiness.kt 32
- Warning · ModifierParameter · RingDesign.kt 80
- Warning · MutableCollectionMutableState · ChallengeRunner.kt 208
- Warning · MutableCollectionMutableState · FocusHistory.kt 141
- Warning · MutableCollectionMutableState · FocusScreen.kt 47
- Warning · MutableCollectionMutableState · PlannerSearchScreen.kt 68
- Warning · MutableCollectionMutableState · TaskBrowser.kt 46
- Warning · UnsafeProtectedBroadcastReceiver · BedtimeReceiver.kt 54
- Warning · UnsafeProtectedBroadcastReceiver · FocusScheduler.kt 112
- Warning · UnsafeProtectedBroadcastReceiver · TaskReminderScheduler.kt 234
- Warning · DataExtractionRules · AndroidManifest.xml 16
- Information · AutoboxingStateCreation · WidgetZoneControls.kt 16
- Warning · DisableBaselineAlignment · flip_widget.xml 5
- Warning · DisableBaselineAlignment · flip_widget_studio.xml 5
- Warning · NestedWeights · flip_widget.xml 6
- Warning · NestedWeights · flip_widget_studio.xml 6
- Warning · UnusedResources · vazirmatn_ofl.txt 
- Warning · SmallSp · flip_widget.xml 35
- Warning · SmallSp · flip_widget_studio.xml 35
- Warning · SmallSp · prayer_widget.xml 21
- Warning · HardcodedText · calendar_widget.xml 6
- Warning · HardcodedText · calendar_widget.xml 8
- Warning · HardcodedText · calendar_widget_studio.xml 6
- Warning · HardcodedText · calendar_widget_studio.xml 8
- Warning · HardcodedText · dashboard_widget.xml 5
- Warning · HardcodedText · dashboard_widget.xml 15
- Warning · HardcodedText · flip_widget.xml 36
- Warning · HardcodedText · flip_widget_studio.xml 36
- Warning · RtlSymmetry · flip_widget.xml 32
- Warning · RtlSymmetry · flip_widget_studio.xml 32
- Warning · RtlHardcoded · FlipWidgetProvider.kt 123
- Warning · RtlHardcoded · FlipWidgetProvider.kt 123
- Warning · RtlHardcoded · FlipWidgetProvider.kt 124
- Warning · RtlHardcoded · FlipWidgetProvider.kt 124

## Lint release

{'Warning': 60, 'Information': 1}

- Warning · ApplySharedPref · AlarmStorage.kt 34
- Warning · UnusedAttribute · AndroidManifest.xml 25
- Warning · UnusedAttribute · AndroidManifest.xml 25
- Warning · UnusedAttribute · calendar_widget_info.xml 3
- Warning · UnusedAttribute · calendar_widget_info.xml 3
- Warning · UnusedAttribute · calendar_widget_info.xml 4
- Warning · UnusedAttribute · calendar_widget_info.xml 5
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · dashboard_widget_info.xml 2
- Warning · UnusedAttribute · flip_widget_info.xml 4
- Warning · UnusedAttribute · flip_widget_info.xml 4
- Warning · UnusedAttribute · flip_widget_info.xml 5
- Warning · UnusedAttribute · flip_widget_info.xml 7
- Warning · UnusedAttribute · prayer_widget_info.xml 4
- Warning · UnusedAttribute · prayer_widget_info.xml 4
- Warning · UnusedAttribute · prayer_widget_info.xml 5
- Warning · UnusedAttribute · prayer_widget_info.xml 7
- Warning · GradleDependency · build.gradle.kts 69
- Warning · GradleDependency · build.gradle.kts 70
- Warning · GradleDependency · build.gradle.kts 71
- Warning · GradleDependency · build.gradle.kts 72
- Warning · GradleDependency · build.gradle.kts 75
- Warning · GradleDependency · build.gradle.kts 76
- Warning · GradleDependency · build.gradle.kts 81
- Warning · GradleDependency · build.gradle.kts 87
- Warning · UnsupportedChromeOsCameraSystemFeature · ChallengeReadiness.kt 32
- Warning · ModifierParameter · RingDesign.kt 80
- Warning · MutableCollectionMutableState · ChallengeRunner.kt 208
- Warning · MutableCollectionMutableState · FocusHistory.kt 141
- Warning · MutableCollectionMutableState · FocusScreen.kt 47
- Warning · MutableCollectionMutableState · PlannerSearchScreen.kt 68
- Warning · MutableCollectionMutableState · TaskBrowser.kt 46
- Warning · UnsafeProtectedBroadcastReceiver · BedtimeReceiver.kt 54
- Warning · UnsafeProtectedBroadcastReceiver · FocusScheduler.kt 112
- Warning · UnsafeProtectedBroadcastReceiver · TaskReminderScheduler.kt 234
- Warning · DataExtractionRules · AndroidManifest.xml 16
- Information · AutoboxingStateCreation · WidgetZoneControls.kt 16
- Warning · DisableBaselineAlignment · flip_widget.xml 5
- Warning · DisableBaselineAlignment · flip_widget_studio.xml 5
- Warning · NestedWeights · flip_widget.xml 6
- Warning · NestedWeights · flip_widget_studio.xml 6
- Warning · UnusedResources · vazirmatn_ofl.txt 
- Warning · SmallSp · flip_widget.xml 35
- Warning · SmallSp · flip_widget_studio.xml 35
- Warning · SmallSp · prayer_widget.xml 21
- Warning · HardcodedText · calendar_widget.xml 6
- Warning · HardcodedText · calendar_widget.xml 8
- Warning · HardcodedText · calendar_widget_studio.xml 6
- Warning · HardcodedText · calendar_widget_studio.xml 8
- Warning · HardcodedText · dashboard_widget.xml 5
- Warning · HardcodedText · dashboard_widget.xml 15
- Warning · HardcodedText · flip_widget.xml 36
- Warning · HardcodedText · flip_widget_studio.xml 36
- Warning · RtlSymmetry · flip_widget.xml 32
- Warning · RtlSymmetry · flip_widget_studio.xml 32
- Warning · RtlHardcoded · FlipWidgetProvider.kt 123
- Warning · RtlHardcoded · FlipWidgetProvider.kt 123
- Warning · RtlHardcoded · FlipWidgetProvider.kt 124
- Warning · RtlHardcoded · FlipWidgetProvider.kt 124

## کنترل APK بدون امضا

```text
package: name='ir.clockapp' versionCode='25' versionName='2.1.0' platformBuildVersionName='15' platformBuildVersionCode='35' compileSdkVersion='35' compileSdkVersionCodename='15'
sdkVersion:'26'
targetSdkVersion:'35'
No INTERNET permission
Alignment OK
3e562f0ff9b681944f42113d1fc8ddf9c8762e609485ebff43246cebeafbde0b  project/app/build/outputs/apk/release/app-release-unsigned.apk

```

## کنترل سازگاری و دامنه

- ۲۷ شناسهٔ جست‌وجوی قبلی در فهرست ۳۱ عضوی باقی مانده‌اند. task با tasks متفاوت است و اولی ساخت کار و دومی نمایش فهرست را باز می‌کند.
- مقایسه با آرشیو مبنا نشان داد Manifest، شناسه، وابستگی‌ها، فایل اثر انگشت عمومی، گردش انتشار رسمی، کد پایگاه داده و تمام فایل‌های موتور جز نمایش RingActivity ثابت مانده‌اند.
- خروجی ساختار Room نسخهٔ ۸ در SQLite خالی میزبان اجرا شد. جدول‌ها و ایندکس‌های ۲۵ موجودیت ایجاد شدند. integrity_check برابر ok بود و foreign_key_check ردیفی برنگرداند. این بررسی فقط ساختار خالی را پوشش می‌دهد.
- آزمون‌های RedesignContractTest نسبت رنگ پالت، تشخیص نوبت‌های ثبت‌شده، تفکیک خطای ذخیره از هشدار زمان‌بندی، دسته‌بندی مدال، دقت هدف زمانی، تبدیل رقم، میانبرهای جست‌وجو و محافظت از پیش‌نویس شمارش معکوس را می‌سنجند.

## موارد باز

- هشدارهای کامپایل مربوط به آیکن قدیمی و نوع nullable در فراخوانی‌های جاوا نیاز به بازبینی دارند. مشکل اولیهٔ دسترسی Gradle به مخازن با پیکربندی محلی گواهی محیط برطرف شد. تنظیمات محلی در سورس نیستند.
- اجرای آزمون دستگاه، ارتقا، ورود سرد و گرم، قفل، Doze، راه‌اندازی دوباره، سنسور، QR، صوت و تداخل زنگ و تمرکز، انتقال به گوشی دوم، نصب ویجت و SAF انجام نشده‌اند.
- TalkBack، دو زبان، تم‌های قدیمی، کنتراست عکس، بزرگ‌نمایی تا ۲۰۰ درصد، آزمون پنج کاربر و مقایسهٔ زمان فریم بازند. CI گیت‌هاب، امضای مالک و انتشار انجام نشدند.

## شمارش آزمون‌ها

|کلاس|تعداد|شکست و خطا|
|---|---|---|
|RedesignContractTest|8|0|
|AdvancedThemeTest|3|0|
|ClockPaletteTest|3|0|
|CustomPaletteTest|2|0|
|PersonalColorsTest|3|0|
|SafePagePolicyTest|2|0|
|SepidehDesignPolicyTest|4|0|
|SurfaceRolePolicyTest|2|0|
|AlarmBehaviorPreferencesTest|3|0|
|AlarmTimeTest|4|0|
|ClockRouteTest|2|0|
|FeatureSearchTest|3|0|
|HomeNavigationTest|4|0|
|SpotlightPolicyTest|5|0|
|TourPolicyTest|2|0|
|ChallengeReadinessTest|2|0|
|IntegrationHealthTest|2|0|
|IranTimePolicyTest|8|0|
|TimeModeStorageTest|3|0|
|AchievementCatalogTest|5|0|
|ActivityCatalogTest|4|0|
|MissionPolicyTest|6|0|
|AlarmJournalRecoveryTest|10|0|
|AlarmTimesTest|7|0|
|ProfileChangeTest|3|0|
|QuietPolicyTest|2|0|
|WakeCountdownTest|5|0|
|BackupCodecTest|5|0|
|BackupJsonGuardTest|2|0|
|BackupPolicyTest|2|0|
|BackupV2Test|7|0|
|HistoryMergeTest|1|0|
|TransferCryptoTest|3|0|
|CalendarWidgetPolicyTest|3|0|
|DashboardPolicyTest|4|0|
|IranHolidaysTest|3|0|
|PersianCalendarTest|4|0|
|PlannerIcsTest|6|0|
|PlannerTest|6|0|
|PrayerWidgetOptionsTest|4|0|
|RecurrencePolicyTest|5|0|
|WeekdayOrderTest|3|0|
|WidgetAppearanceTest|4|0|
|WidgetDesignPolicyTest|5|0|
|WidgetSizingTest|7|0|
|WidgetZonesTest|3|0|
|ChallengeBankTest|5|0|
|ChallengeEditingTest|5|0|
|ChallengePlaylistTest|2|0|
|ChallengeProgressTest|3|0|
|ChallengesTest|4|0|
|QrPlanTest|4|0|
|QuickChallengeTest|2|0|
|FocusPolicyTest|10|0|
|FocusReportsTest|4|0|
|HabitPolicyTest|6|0|
|InsightMathTest|7|0|
|InsightTimelineTest|1|0|
|OverviewMathTest|4|0|
|RedesignInsightsTest|1|0|
|MusicModelsTest|5|0|
|PlaylistEditingTest|5|0|
|PlaylistManagementTest|2|0|
|PlannerModelTest|4|0|
|PlannerSearchTest|2|0|
|TaskReminderPolicyTest|5|0|
|TaskViewPolicyTest|4|0|
|AdhanPolicyTest|1|0|
|PrayerEngineTest|5|0|
|PrayerNoticeTest|3|0|
|PrayerReminderEditTest|3|0|
|RingAppearanceTest|7|0|
|SkipPolicyTest|3|0|
|WakeDraftScheduleTest|6|0|
|WakePlannerTest|6|0|
|WakeSchedulingTest|5|0|
|ExtraTimePolicyTest|5|0|
|TimeToolCapacityTest|4|0|
|TimeToolLibraryTest|2|0|
|TimerMathTest|5|0|
|AlarmDraftTest|2|0|
|MathAlternativePolicyTest|1|0|
|GuideCopyTest|2|0|
|PrayerDateSelectionTest|2|0|
|TodayPolicyTest|3|0|
