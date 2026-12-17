## بازبینی رابط کاربری سپیده در ۱۷ دسامبر ۲۰۲۶

مبنای مستقیم این نوبت ZIP تحویل قبلی با SHA-256 زیر است.

`34366d7e47c2499a7ea7726d1480eef3374c980e062c2ecc48628b60e58ae5dc`

این بسته را در پوشه‌ای مستقل باز کنید. اگر تحویل قبلی ادغام شده، فقط اختلاف زیر را نسبت به آن روی شاخهٔ تازه اعمال کنید. در صورت تغییر هم‌زمان از ادغام سه‌طرفه استفاده کنید. تنظیمات امضا و نسخهٔ جاری مخزن مالک را حفظ کنید. قبل از انتشار شمارهٔ نسخه را با نسخهٔ نصب‌شده مقایسه کنید. شناسه، نسخهٔ محلی 2.1.0 (25)، وابستگی‌ها، مجوزها و ساختار ذخیره‌سازی تغییر نکرده‌اند. حذف و مهاجرت نداریم. فرمان‌ها و آزمون گوشی در TEST_REPORT.md هستند.

### جدید

- `app/src/main/java/ir/clockapp/feature/settings/MoreScreen.kt`
- `app/src/test/java/ir/clockapp/core/designsystem/UiRevisionTest.kt`

### ویرایش‌شده

- `app/src/main/java/ir/clockapp/MainActivity.kt`
- `app/src/main/java/ir/clockapp/core/designsystem/ClockTheme.kt`
- `app/src/main/java/ir/clockapp/core/designsystem/SafePages.kt`
- `app/src/main/java/ir/clockapp/feature/alarms/AlarmScreen.kt`
- `app/src/main/java/ir/clockapp/feature/insights/InsightsScreen.kt`
- `app/src/main/java/ir/clockapp/feature/insights/OverviewPanel.kt`
- `app/src/main/java/ir/clockapp/feature/onboarding/TourGuide.kt`
- `app/src/main/java/ir/clockapp/feature/settings/GeneralSettingsScreen.kt`
- `IMPLEMENTATION_REPORT.md`
- `FEATURE_COVERAGE_MATRIX.md`
- `INTEGRATION_HANDOFF.md`
- `TEST_REPORT.md`
- `docs/sepideh-ux/STATUS.md`

---

## گزارش تحویل پیشین

# تحویل ادغام ۲.۱.۰

مخزن [aminmousaviac/clockapp](https://github.com/aminmousaviac/clockapp)، شاخه `sepideh/v2.1.0-next` و [کامیت 07ecbc85d354d061a37b856b0bccab13391586a0](https://github.com/aminmousaviac/clockapp/commit/07ecbc85d354d061a37b856b0bccab13391586a0). تغییرات محلی‌اند. آرشیو شامل تاریخچهٔ گیت نیست.

1. در checkout تمیز، وضعیت را با فرمان‌های زیر بررسی کنید. اگر نوک شاخه تغییر کرده، اختلاف‌ها را با مبنا مرور و روی شاخهٔ کار جداگانه ادغام سه‌طرفه کنید.
2. آرشیو را بیرون از مخزن باز کنید. محتوای پوشهٔ Sepideh-2.1.0 متناظر با ریشهٔ مخزن است. فقط فایل‌های فهرست‌شده را با مسیر نسبی، از جمله گردش CI، وارد کنید.
3. فایل‌های جدید را نیز در بررسی تفاوت‌ها لحاظ کنید. نسخهٔ Gradle، گزارش‌ها، فهرست تغییرات، خطاهای خواندن داده و هشدارهای TEST_REPORT را بررسی کنید. گردش رسمی انتشار را فعال نکنید.

```bash
git status --short
git fetch origin sepideh/v2.1.0-next
git rev-parse FETCH_HEAD
git worktree add -b review/sepideh-2.1 ../sepideh-review 07ecbc85d354d061a37b856b0bccab13391586a0
cd ../sepideh-review
# Copy the listed paths from the extracted archive here.
git add -N -- .
git diff --stat
git diff --check
git status --short
```

## ساخت

JDK 17، Gradle 8.9 نصب‌شده و Android SDK با platforms;android-35 و build-tools;35.0.0 و 34.0.0 در دسترس باشند. مخزن مرجع Wrapper ندارد. برای اولین دریافت وابستگی‌ها به مخازن ساخت یا کش آماده نیاز است. اجرای برنامه وابستگی شبکه ندارد. همهٔ متغیرهای امضای SEPIDEH را برای ساخت بدون امضا تنظیم‌نشده نگه دارید.

```bash
bash scripts/test-release-verifier.sh
gradle --no-daemon --max-workers=1 :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug
gradle --no-daemon --max-workers=1 :app:assembleRelease
gradle --no-daemon --max-workers=1 :app:assembleDebugAndroidTest
# Use a test device with disposable data.
gradle --no-daemon --max-workers=1 :app:connectedDebugAndroidTest
```

## سازگاری و آزمون تلفن

- وابستگی‌ها، شناسه، Manifest، مجوزها، امضای مرجع، Room نسخه ۸، Migrationها، کدک پشتیبان و موتور زمان‌بندی تغییر نکردند. مهاجرت تازه لازم نیست. نسخه ۲.۱.۰ با کد ۲۵ برای توسعه است. پیش از هر امضا کد نصب‌های خصوصی را کنترل کنید.
- APK دیباگ را روی نصب اصلی با گواهی دیگر نصب نکنید. برای ارتقا از ۱.۴.۱ و ۲.۰ فقط در محیط مالک با گواهی یکسان و دادهٔ آزمایشی اقدام شود. قبل و بعد، دفعات زنگ، شناسه‌ها، استثناها، ترجیحات، تاریخچه‌ها، پوسته، QR و ویجت‌ها مقایسه شوند.
- S1 و S2 را با دستگاه قفل، راه‌اندازی دوباره، Doze، مشکل مجوز، تعویق، سنسور، QR، خروج اضطراری و فایل صوتی گمشده بسنجید. فعال‌بودن تمرکز یا آموزش نباید رسیدن زنگ واقعی را به تأخیر اندازد.
- S3 تا S5 را با تغییر یک نوبت تکرار، ثبت دستی و خودکار عادت، تداخل تمرکز و زنگ، تغییر منطقه و بازگشت از شرعی بازتولید کنید. امتیاز و تاریخچه دوبار ثبت نشوند.
- در S6 تا S8، لغو و نصب واقعی لانچر، تغییر اندازه، انتقال رمزدار با رمز غلط، نمونهٔ قدیمی، شکست جزئی، فایل ازدست‌رفته، عدم فعال‌سازی زنگ واردشده و پیوند دوباره را بسنجید.
- پس از انتقال مجاز، گردش Android CI روی شاخه next بررسی شود. شرط اجرای device-regression را کنترل کنید. برای هر آزمون SHA ادغام، دستگاه، API، زبان، فونت، نتیجهٔ مورد انتظار، نتیجهٔ واقعی و شاهد بدون اطلاعات حساس ثبت شود. ماتریس را به‌روز کنید.

## فایل‌های جدید (8)

- `FEATURE_COVERAGE_MATRIX.md`
- `IMPLEMENTATION_REPORT.md`
- `INTEGRATION_HANDOFF.md`
- `TEST_REPORT.md`
- `app/src/main/java/ir/clockapp/core/designsystem/Dawn.kt`
- `app/src/main/java/ir/clockapp/core/designsystem/DetailPage.kt`
- `app/src/main/java/ir/clockapp/feature/alarms/AlarmBatch.kt`
- `app/src/test/java/ir/clockapp/RedesignContractTest.kt`

## فایل‌های تغییرکرده (42)

- `.github/workflows/ci.yml`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/ir/clockapp/MainActivity.kt`
- `app/src/main/java/ir/clockapp/core/designsystem/ClockTheme.kt`
- `app/src/main/java/ir/clockapp/core/navigation/FeatureSearch.kt`
- `app/src/main/java/ir/clockapp/engine/alarm/RingActivity.kt`
- `app/src/main/java/ir/clockapp/feature/activity/AchievementsPanel.kt`
- `app/src/main/java/ir/clockapp/feature/activity/MissionsScreen.kt`
- `app/src/main/java/ir/clockapp/feature/alarms/AdvancedScheduling.kt`
- `app/src/main/java/ir/clockapp/feature/alarms/AlarmScreen.kt`
- `app/src/main/java/ir/clockapp/feature/alarms/WakeGoalPicker.kt`
- `app/src/main/java/ir/clockapp/feature/backup/BackupScreen.kt`
- `app/src/main/java/ir/clockapp/feature/calendar/CalendarScreen.kt`
- `app/src/main/java/ir/clockapp/feature/calendar/PlannerEditor.kt`
- `app/src/main/java/ir/clockapp/feature/challenges/ChallengePresentation.kt`
- `app/src/main/java/ir/clockapp/feature/challenges/ChallengeSettings.kt`
- `app/src/main/java/ir/clockapp/feature/clock/ClockScreen.kt`
- `app/src/main/java/ir/clockapp/feature/focus/FocusPresetEditor.kt`
- `app/src/main/java/ir/clockapp/feature/focus/FocusScreen.kt`
- `app/src/main/java/ir/clockapp/feature/habits/HabitsScreen.kt`
- `app/src/main/java/ir/clockapp/feature/insights/InsightsScreen.kt`
- `app/src/main/java/ir/clockapp/feature/insights/OverviewPanel.kt`
- `app/src/main/java/ir/clockapp/feature/music/PlaylistTools.kt`
- `app/src/main/java/ir/clockapp/feature/onboarding/TourGuide.kt`
- `app/src/main/java/ir/clockapp/feature/planner/PlannerScreen.kt`
- `app/src/main/java/ir/clockapp/feature/planner/PlannerSearchScreen.kt`
- `app/src/main/java/ir/clockapp/feature/planner/TaskEditor.kt`
- `app/src/main/java/ir/clockapp/feature/prayer/PrayerScreen.kt`
- `app/src/main/java/ir/clockapp/feature/profiles/ProfileScreen.kt`
- `app/src/main/java/ir/clockapp/feature/settings/AppearanceScreen.kt`
- `app/src/main/java/ir/clockapp/feature/today/FeatureSearchDialog.kt`
- `app/src/main/java/ir/clockapp/feature/today/TodayPolicy.kt`
- `app/src/main/java/ir/clockapp/feature/today/TodayScreen.kt`
- `app/src/main/java/ir/clockapp/feature/tools/ExtraTimePanel.kt`
- `app/src/main/java/ir/clockapp/feature/tools/TimeTools.kt`
- `app/src/main/java/ir/clockapp/feature/widget/CalendarWidgetConfigActivity.kt`
- `app/src/main/java/ir/clockapp/feature/widget/DashboardConfigActivity.kt`
- `app/src/main/java/ir/clockapp/feature/widget/PrayerWidgetConfigActivity.kt`
- `app/src/main/java/ir/clockapp/feature/widget/WidgetConfigActivity.kt`
- `app/src/main/java/ir/clockapp/feature/widget/WidgetManagerActivity.kt`
- `docs/sepideh-ux/STATUS.md`

## فایل‌های حذف‌شده

هیچ‌کدام. هر ۴۹۳ مسیر مبنا حفظ شده است.
