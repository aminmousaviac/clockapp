## بازبینی رابط کاربری سپیده در ۱۷ دسامبر ۲۰۲۶

شناسه‌های زیر فقط مربوط به بازبینی جاری‌اند. شمارهٔ خطوط جدول قبلی مربوط به بستهٔ پیشین است.

|شناسه|وضعیت|فایل و شاهد|آزمون|باقی‌مانده|
|---|---|---|---|---|
|UI-1 / UX03، UX06|پیاده‌سازی|ClockTheme.kt و AlarmScreen.kt، نقش مستقل خطا و رنگ محتوای کارت|UiRevisionTest، رنگ‌های پیش‌فرض و سفارشی|مرور بصری پوستهٔ قرمز و تیره|
|UI-2 / UX02، UX15، UX16، UX18|پیاده‌سازی|MoreScreen.kt و MainActivity.kt، مسیر مستقیم خواب و ابزارها، GeneralSettingsScreen.kt، InsightsScreen.kt و OverviewPanel.kt|UiRevisionTest، عرض و فونت|بازگشت از همهٔ مقصدها و خوانش فارسی و انگلیسی|
|UI-3 / UX22، UX23|پیاده‌سازی|SafePages.kt و MainActivity.kt، حاشیهٔ پنجرهٔ فعلی و مصرف فاصلهٔ Scaffold|SafePagePolicyTest و UiRevisionTest، سیاست لبه و دکمه|چرخش، ناوبری سه‌دکمه‌ای و حرکتی، دیالوگ و صفحه‌کلید روی گوشی|

---

## گزارش تحویل پیشین

# ماتریس پوشش سپیده ۲.۱
مبنای محلی 07ecbc85d354d061a37b856b0bccab13391586a0 به‌اضافهٔ تغییرات گزارش ادغام. مسیرهای کوتاه نسبت به app/src/main/java/ir/clockapp هستند. «ویرایش» یعنی فایل مرتبط تغییر کرده، «پایه» یعنی پیاده‌سازی قبلی باقی است. هیچ‌یک به معنی پذیرش کامل معیار نیست. شاهد، محل بازبینی در نسخهٔ تحویلی است. موفقیت تست مرتبط فقط اجرای کلاس واحد را نشان می‌دهد. شواهد ساخت در TEST_REPORT.md آمده‌اند.

## UX01_AUDIT.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|A01|چالش زیر تنظیمات بیشتر و سپس بخش داخلی — UX06/08: ردیف مستقیم چالش با وضعیت و ورود اختصاصی؛ بدون بازکردن بیشتر|ویرایش|`feature/alarms/AlarmScreen.kt`|`L421 ,Icons.Default.Settings){detail="challenge"}`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A02|بازبینی زمان‌بندی و تغییر پیش‌نمایش هنگام ذخیره — UX07: نمایش اولین/آخرین زمان و علت تغییر؛ حفظ کنترل اعتبار و هشدار واقعی|ویرایش|`feature/alarms/AlarmScreen.kt`|`L75 @Composable fun AlarmScreen(fa:Boolean,exact:Boolean,notificationReady:Boolean,fullScreenR`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A03|هشدار عدم تضمین اجرا حتی کنار زمان برنامه‌ریزی؛ تراکم متن — UX05: وضعیت آمادگی کوتاه، هشدار عملی در صورت مشکل؛ حفظ اطلاع زنگ فرعی مخفی|ویرایش|`feature/today/TodayScreen.kt`|`L38 @Composable internal fun TodayScreen(fa:Boolean,health:AlarmHealth,refresh:Int,prefs:HomeP`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A04|مدال‌ها پشت بازشونده، متن و پیشرفت عددی — UX14: هویت سطح، گالری ۱۸ مدال، جزئیات و وضعیت هر مدال|ویرایش|`feature/activity/AchievementsPanel.kt`|`L65 if(section==1)MedalCollection(fa,s.medals)`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A05|تعاریف محاسباتی در مسیر عادی — UX14: هدف کوتاه، جزئیات محاسبه در صفحه مأموریت؛ حفظ استراحت|ویرایش|`feature/activity/MissionsScreen.kt`|`L113 .forEachIndexed{i,title->Tab(selected=section==i,onClick={section=i},text={Text(title)})}`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A06|گالری به الگو ذخیره می‌شود و کاربر باید جداگانه اعمال کند؛ پیش‌نمایش بازشونده — UX17: انتخاب طرح→پیش‌نمایش→اعمال یا افزودن؛ تأیید لانچر و عدم ادعای نصب قبل از آن|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L27 class WidgetManagerActivity:ComponentActivity(){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A07|نمایش dp و توضیح رندر فنی — UX17: اندازه کوچک/متوسط/بزرگ، پیش‌نمایش واقعی|پایه|`feature/widget/WidgetGallery.kt`|`L59 @Composable internal fun WidgetGallery(fa:Boolean,base:WidgetTemplate,onClose:()->Unit,app`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A08|تمرکز زیر ساعت، مأموریت زیر بیشتر، برنامه‌ریز زیر تقویم؛ احتمال ناسازگاری مدل ذهنی — UX02: آزمون دسته‌بندی و حفظ مسیرهای قدیمی/deep link|ویرایش|`MainActivity.kt`|`L71 class MainActivity : ComponentActivity() {`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A09|زبان و ظاهر مشترک؛ مسیر تنظیمات شرعی در تاریخ و ساعت — UX18: دسته‌بندی بر اساس قصد کاربر و جستجو|پایه|`feature/settings/GeneralSettingsScreen.kt`|`L16 @Composable fun SettingsDirectory(fa:Boolean,onRoute:(ClockRoute)->Unit,onTour:()->Unit,on`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A10|پیام خطای عمومی چندعلتی و اتصال برنامه در disclosure — UX13: علت و اقدام مشخص، انتخاب کار اختیاری؛ شروع سریع|ویرایش|`feature/focus/FocusScreen.kt`|`L28 @Composable fun FocusScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A11|خطای جمعی تاریخ/مبنای یادآوری/فاصله/محدودیت — UX11: خطای کنار فیلد و حفظ پیش‌نویس|ویرایش|`feature/planner/TaskEditor.kt`|`L115 val pendingItem=subTitle.isNotBlank() ∣∣ editingSub!=null`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A12|تغییر گروهی، نام و استثنا، تعداد فرصت، همه زمان‌ها، اولین زنگ، هدف و زنگ زودتر — مدیریت و ویرایش پیشرفته از ساخت ساده جدا؛ UX06/07|ویرایش|`feature/alarms/AdvancedScheduling.kt`|`L141 val report=applyAlarmBatch(targets){p->`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A13|منبع صدا، پیش‌نویس، نمونه و صدای سیستم — نمونه صوت رسانه با اجرای زنگ اشتباه نشود؛ UX06|پایه|`feature/alarms/AlarmSoundPicker.kt`|`L82 if(open)AlarmSoundPicker(fa,alarmId,playlistId,builtIn,lists,onClose={open=false},onChoose`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A14|ریاضی، حافظه، پازل، قدم، تایپ، QR؛ حالت ترکیبی، جزئیات، لغو، جایگزین مجاز — چالش اصلی یک ورود مستقیم؛ تنظیم حرفه‌ای صفحه مستقل؛ UX08|ویرایش|`feature/challenges/ChallengeSettings.kt`|`L23 @Composable fun ChallengeSettings(fa:Boolean,value:ChallengeConfig,onChange:(ChallengeConf`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A15|تمرین مستقل بدون تاریخچه، مجموعه، نام/حذف، QR ثابت/هرکدام/تصادفی/همه مرتب یا نامرتب/تعداد، ساخت/چاپ/اسکن/فعال‌سازی، مجوز و fallback — پیش‌نیاز در زمان انتخاب و تمرین؛ اقدام عملی؛ UX08/19|پایه|`feature/challenges/ChallengePlaylists.kt`|`L20 @Composable internal fun ChallengeChoice(fa:Boolean,value:ChallengeConfig,onClose:()->Unit`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A16|گروه زنگ، تنظیم مستقل، ظاهر، نام، منبع اشتراک، حذف — تفاوت پروفایل و زنگ مستقل روشن؛ UX06|ویرایش|`feature/profiles/ProfileScreen.kt`|`L107 feedback=applyAlarmBatch(members){p->AlarmEngine.saveProfile(c,p.copy(alarm=p.alarm.copy(e`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A17|۱۲/۲۴، ثانیه، تاریخ، صفحه ساعت، رنگ، فاصله/شفافیت/حرکت، رومیزی، شهرها و تبدیل زمان — ساعت به‌جای فهرست طولانی؛ سفارشی‌سازی جدا، ابزارهای پرکاربرد مستقیم؛ UX09|ویرایش|`feature/clock/ClockScreen.kt`|`L238 @Composable fun ClockScreen(fa:Boolean,onTimeTools:()->Unit,openWorld:Boolean=false,onEntr`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A18|تایمر همزمان، صدا، الگو، نام و حذف، کرنومتر/دور/ذخیره/آرشیو، شمارش معکوس، یادآوری خواب — شروع سریع، وضعیت فعال و تاریخچه مستقیم؛ خواب در مسیر مناسب؛ UX09/10/16|ویرایش|`feature/tools/TimeTools.kt`|`L37 @Composable fun TimeTools(fa:Boolean,requestedTab:Int?=null,onEntryConsumed:()->Unit={},on`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A19|گزینه‌های تقویم، رفتن به تاریخ، رویداد/تکرار/روزهای سفارشی/رنگ/یادداشت/یادآوری، ویرایش/حذف رخداد، ICS ورود/خروج و پیش‌نمایش — ردیف مستقیم یادآوری و تکرار، تفکیک رخداد/سری؛ UX10|ویرایش|`feature/calendar/CalendarScreen.kt`|`L40 @Composable fun CalendarScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A20|کار/تقویم/عادت، فهرست/پروژه، آرشیو بدون آرشیو کار، وضعیت/اولویت/موعد/زیرکار/یادآوری/تکرار/استثنا، فیلتر/مرتب‌سازی/گروهی — سازمان‌دهی و مدیریت جدا از ثبت سریع؛ اثر حذف/آرشیو شفاف؛ UX11|ویرایش|`feature/planner/PlannerScreen.kt`|`L21 @Composable fun PlannerScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean=`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A21|عادت یا هدف، آرشیو، برنامه روزها، ماه شمسی، روز استراحت، روند، ثبت دستی/حذف ثبت، مدیریت، پیوند کار — ثبت امروز در دسترس، مدیریت و سابقه جدا؛ استراحت غیرتنبیهی؛ UX12|ویرایش|`feature/habits/HabitsScreen.kt`|`L52 @Composable internal fun HabitsScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A22|شروع، الگو/چرخه/استراحت پایانی، انتقال خودکار، مکث زنگ، صدا/لرزش، پیوند کار/پروژه/هدف و برچسب، پایان/ویرایش/حذف/روند — تمرکز روی شمارنده و شروع؛ ساخت چرخه و پیوندها صفحات ثانویه؛ UX13|ویرایش|`feature/focus/FocusScreen.kt`|`L28 @Composable fun FocusScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A23|فعال‌سازی، اعلان، XP و سطح، ۱۸ مدال، رکورد و مأموریت اختیاری — گالری، جزئیات و هویت بصری؛ عدد فارسی و یک نام؛ UX14؛ قرارداد فعلی XP بدون تغییر|ویرایش|`feature/activity/AchievementsPanel.kt`|`L34 @Composable internal fun AchievementsPanel(fa:Boolean,section:Int,select:(Int)->Unit){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|A24|فیلتر زنگ و خروجی، بخش‌ها، خلاصه ۴ ماژول، روند، جستجوی فعالیت، تفکیک روز/هفته، پیشنهاد — خلاصه قابل فهم، تحلیل و فیلتر جدا؛ عدم القای نتیجه از داده ناقص؛ UX15|ویرایش|`feature/insights/InsightsScreen.kt`|`L39 @Composable fun InsightsScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A25|تاریخ، شهر/روش، عصر/عرض/امساک/اصلاح دقیقه، جدول ۷ روز/ماه شمسی یا میلادی، اشتراک، اعلان/اذان/لرزش/یادآوری زودتر — عمل اصلی در صفحه شرعی، محاسبات تخصصی و صدا جدا؛ حفظ تخمین/ناموجود؛ UX16|ویرایش|`feature/prayer/PrayerScreen.kt`|`L60 @Composable fun PrayerScreen(fa:Boolean,initialDate:LocalDate?=null){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|A26|گالری، قالب، نصب/ویرایش، رندر واقعی، چیدمان/هم‌ترازی/اندازه اعداد، شهر مستقل/ساعت دوم، تاریخ شهر و زنگ زمان دستگاه — گالری مرکزی با اندازه انسانی و مسیر مستقیم اعمال؛ UX17|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L27 class WidgetManagerActivity:ComponentActivity(){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A27|چیدمان و رنگ، محاسبه شرعی مستقل، شهر و offset، حریم عنوان خصوصی، دکمه تنظیم، فیلتر فهرست/هدف، کپی/قالب، ابعاد واقعی/نمونه — یک الگوی مشترک تنظیم بدون یکی‌کردن تنظیم مستقل؛ UX17|ویرایش|`feature/widget/CalendarWidgetConfigActivity.kt`|`L35 class CalendarWidgetConfigActivity:ComponentActivity(){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A28|پوسته آماده/ذخیره/نام/حذف/بازنشانی، پالت سفارشی، رفتار زنگ، سیاست زمان ایران، سلامت و عیب‌یابی — تفکیک ظاهر و زبان، زمان، رفتار، سلامت؛ خطا با اقدام؛ UX18|ویرایش|`feature/settings/AppearanceScreen.kt`|`L28 @Composable fun AppearanceScreen(fa:Boolean,current:AppTheme,onTheme:(AppTheme)->Unit,onLa`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A29|هدف ظاهر سراسری/پروفایل/زنگ، ظاهر ذخیره، رنگ/عکس/ساعت/دکمه/متن، خوشامد ارثی/پیش‌فرض/دلخواه/مخفی، پیش‌نمایش — گالری و پیش‌نمایش مستقیم، تفکیک شبیه‌سازی و اجرای واقعی؛ UX08/18|پایه|`feature/ring/RingAppearanceScreen.kt`|`L31 @Composable fun RingAppearanceScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A30|رمز، انتخاب core/library/history/photo، زیرمجموعه، بررسی محتوا، restore انتخابی، فعال‌سازی صریح اعلان مذهبی — صفحات مرحله‌ای و خلاصه اثر، خطا/لغو/عدم تغییر خاموش؛ UX19|ویرایش|`feature/backup/BackupScreen.kt`|`L26 sectionName(fa:Boolean,s:LibrarySection)=when(s){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|A31|کتابخانه، فیلتر، چندانتخاب، پیش‌نویس، برش، تغییر ترتیب و گروهی، ادغام و نگهداری، حذف بدون حذف فایل منبع — ساده‌سازی انتخاب صدا بدون حذف ابزار حرفه‌ای؛ UX06/13/18|پایه|`feature/music/MusicScreen.kt`|`L78 mposable fun ColumnScope.MusicScreen(fa:Boolean,vm:MusicDraftModel,onSaved:((Playlist)->Un`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A32|معرفی، راهنمای مرجع، تور قدمی، قبلی/بعدی/رد، بدون تغییر داده، hint — شروع اختیاری، متن کوتاه، عدم مسدودکردن زنگ؛ UX20|پایه|`feature/onboarding/SpotlightTour.kt`|`L80 @Composable internal fun SpotlightTour(fa:Boolean,anchors:SpotlightAnchors,onPrevious:()->`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|A33|خانه قابل انتخاب، زمان/وضعیت زنگ، پنهان‌بودن فرصت‌ها، کار/رویداد/عادت، میانبر، جستجو، بازگشت و ورود خارجی — مرکز کارهای امروز، حفظ origin/deep link و جستجوی دو زبانه؛ UX02/05|ویرایش|`feature/today/TodayScreen.kt`|`L115 TodayShortcuts(fa,onRoute,onAction)`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P01|زنگ و پروفایل و زمان‌بندی مقایسه خروجی زمان‌بندی قبل/بعد برای ورودی یکسان؛ ارتقا بدون حذف|ویرایش|`feature/alarms/AlarmScreen.kt`|`L75 @Composable fun AlarmScreen(fa:Boolean,exact:Boolean,notificationReady:Boolean,fullScreenR`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|
|P02|چالش و QR و تعویق تمرین بدون XP؛ حفظ تنظیم و شناسه؛ خروج اضطراری؛ قفل و بازسازی|پایه|`feature/challenges/ChallengeRunner.kt`|`L46 fun ChallengeRunner(fa:Boolean,config:ChallengeConfig,onComplete:()->Unit,onStage:(Challen`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|P03|صوت و ظاهر پخش و fallback؛ حفظ فایل/پلی‌لیست/پوسته|پایه|`feature/ring/RingDesign.kt`|`L41 @Composable fun RingTheme(o:RingAppearance,content:@Composable ()->Unit){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P04|ساعت و ابزارها زمان و تایمر فعال پس از بازسازی؛ تاریخچه حفظ|ویرایش|`feature/tools/TimeTools.kt`|`L37 @Composable fun TimeTools(fa:Boolean,requestedTab:Int?=null,onEntryConsumed:()->Unit={},on`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P05|تقویم و برنامه‌ریز شناسه، تکرار، استثنا، تکمیل و یادآوری یکسان|ویرایش|`feature/calendar/CalendarScreen.kt`|`L40 @Composable fun CalendarScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P06|عادت و تمرکز ثبت بدون تکرار، توقف/ادامه، تاریخچه|ویرایش|`feature/habits/HabitsScreen.kt`|`L52 @Composable internal fun HabitsScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P07|امتیاز و مدال snapshot یکسان برای ledger یکسان؛ opt-in و عدم جریمه|ویرایش|`feature/activity/AchievementsPanel.kt`|`L41 var snapshot by remember{mutableStateOf<AchievementSnapshot?>(null)}`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P08|گزارش مقایسه جمع‌ها و خروجی، فیلتر|ویرایش|`feature/insights/InsightsScreen.kt`|`L39 @Composable fun InsightsScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P09|شرعی و خواب موقعیت، روش، offset، صدا و اعلان حفظ|ویرایش|`feature/prayer/PrayerScreen.kt`|`L193 ailPage(local(fa,"Minute offsets","اصلاح دقیقه‌ای"),local(fa,"${s.offsets.count{it.value!=`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|P10|ویجت شناسه نصب‌شده و تنظیم هر نمونه؛ resize و کلیک|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L27 class WidgetManagerActivity:ComponentActivity(){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P11|تنظیمات و انتقال بازیابی انتخابی و رمز غلط؛ عدم حذف خاموش؛ نسخه قدیمی|ویرایش|`feature/backup/BackupScreen.kt`|`L32 @Composable fun BackupScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P12|ناوبری و راهنما deep link، back، جستجو و ورود بدون تور اجباری|ویرایش|`MainActivity.kt`|`L71 class MainActivity : ComponentActivity() {`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P13|دسترس‌پذیری FA/EN، RTL/LTR، فونت بزرگ، TalkBack، لمس 48dp|پایه|`core/designsystem/SafePages.kt`|`L31 @Composable fun sepidehSystemInsets(dialog:Boolean=false):WindowInsets {`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|P14|انتشار آفلاین، امضای ثابت، ir.clockapp، ارتقای 1.4.1 و 2.0.0، آزمون واقعی|ویرایش|`app/build.gradle.kts`|`versionCode = 25`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|
|P15|تغییر گروهی، نام و استثنا، تعداد فرصت، همه زمان‌ها، اولین زنگ، هدف و زنگ زودتر — مدیریت و ویرایش پیشرفته از ساخت ساده جدا؛ UX06/07|ویرایش|`feature/alarms/AdvancedScheduling.kt`|`L24 @Composable internal fun ScheduleRules(fa:Boolean,days:Int,holiday:HolidayRule,prayer:Pray`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P16|منبع صدا، پیش‌نویس، نمونه و صدای سیستم — نمونه صوت رسانه با اجرای زنگ اشتباه نشود؛ UX06|پایه|`feature/alarms/AlarmSoundPicker.kt`|`L82 if(open)AlarmSoundPicker(fa,alarmId,playlistId,builtIn,lists,onClose={open=false},onChoose`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P17|ریاضی، حافظه، پازل، قدم، تایپ، QR؛ حالت ترکیبی، جزئیات، لغو، جایگزین مجاز — چالش اصلی یک ورود مستقیم؛ تنظیم حرفه‌ای صفحه مستقل؛ UX08|ویرایش|`feature/challenges/ChallengeSettings.kt`|`L23 @Composable fun ChallengeSettings(fa:Boolean,value:ChallengeConfig,onChange:(ChallengeConf`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P18|تمرین مستقل بدون تاریخچه، مجموعه، نام/حذف، QR ثابت/هرکدام/تصادفی/همه مرتب یا نامرتب/تعداد، ساخت/چاپ/اسکن/فعال‌سازی، مجوز و fallback — پیش‌نیاز در زمان انتخاب و تمرین؛ اقدام عملی؛ UX08/19|پایه|`feature/challenges/ChallengePlaylists.kt`|`L20 @Composable internal fun ChallengeChoice(fa:Boolean,value:ChallengeConfig,onClose:()->Unit`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P19|گروه زنگ، تنظیم مستقل، ظاهر، نام، منبع اشتراک، حذف — تفاوت پروفایل و زنگ مستقل روشن؛ UX06|ویرایش|`feature/profiles/ProfileScreen.kt`|`L22 @Composable fun ProfileScreen(fa:Boolean,onBack:()->Unit){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P20|۱۲/۲۴، ثانیه، تاریخ، صفحه ساعت، رنگ، فاصله/شفافیت/حرکت، رومیزی، شهرها و تبدیل زمان — ساعت به‌جای فهرست طولانی؛ سفارشی‌سازی جدا، ابزارهای پرکاربرد مستقیم؛ UX09|ویرایش|`feature/clock/ClockScreen.kt`|`L238 @Composable fun ClockScreen(fa:Boolean,onTimeTools:()->Unit,openWorld:Boolean=false,onEntr`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P21|تایمر همزمان، صدا، الگو، نام و حذف، کرنومتر/دور/ذخیره/آرشیو، شمارش معکوس، یادآوری خواب — شروع سریع، وضعیت فعال و تاریخچه مستقیم؛ خواب در مسیر مناسب؛ UX09/10/16|ویرایش|`feature/tools/TimeTools.kt`|`L37 @Composable fun TimeTools(fa:Boolean,requestedTab:Int?=null,onEntryConsumed:()->Unit={},on`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P22|گزینه‌های تقویم، رفتن به تاریخ، رویداد/تکرار/روزهای سفارشی/رنگ/یادداشت/یادآوری، ویرایش/حذف رخداد، ICS ورود/خروج و پیش‌نمایش — ردیف مستقیم یادآوری و تکرار، تفکیک رخداد/سری؛ UX10|ویرایش|`feature/calendar/CalendarScreen.kt`|`L40 @Composable fun CalendarScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P23|کار/تقویم/عادت، فهرست/پروژه، آرشیو بدون آرشیو کار، وضعیت/اولویت/موعد/زیرکار/یادآوری/تکرار/استثنا، فیلتر/مرتب‌سازی/گروهی — سازمان‌دهی و مدیریت جدا از ثبت سریع؛ اثر حذف/آرشیو شفاف؛ UX11|ویرایش|`feature/planner/PlannerScreen.kt`|`L21 @Composable fun PlannerScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean=`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P24|عادت یا هدف، آرشیو، برنامه روزها، ماه شمسی، روز استراحت، روند، ثبت دستی/حذف ثبت، مدیریت، پیوند کار — ثبت امروز در دسترس، مدیریت و سابقه جدا؛ استراحت غیرتنبیهی؛ UX12|ویرایش|`feature/habits/HabitsScreen.kt`|`L52 @Composable internal fun HabitsScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P25|شروع، الگو/چرخه/استراحت پایانی، انتقال خودکار، مکث زنگ، صدا/لرزش، پیوند کار/پروژه/هدف و برچسب، پایان/ویرایش/حذف/روند — تمرکز روی شمارنده و شروع؛ ساخت چرخه و پیوندها صفحات ثانویه؛ UX13|ویرایش|`feature/focus/FocusScreen.kt`|`L28 @Composable fun FocusScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P26|فعال‌سازی، اعلان، XP و سطح، ۱۸ مدال، رکورد و مأموریت اختیاری — گالری، جزئیات و هویت بصری؛ عدد فارسی و یک نام؛ UX14؛ قرارداد فعلی XP بدون تغییر|ویرایش|`feature/activity/AchievementsPanel.kt`|`L34 @Composable internal fun AchievementsPanel(fa:Boolean,section:Int,select:(Int)->Unit){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|P27|فیلتر زنگ و خروجی، بخش‌ها، خلاصه ۴ ماژول، روند، جستجوی فعالیت، تفکیک روز/هفته، پیشنهاد — خلاصه قابل فهم، تحلیل و فیلتر جدا؛ عدم القای نتیجه از داده ناقص؛ UX15|ویرایش|`feature/insights/InsightsScreen.kt`|`L39 @Composable fun InsightsScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P28|تاریخ، شهر/روش، عصر/عرض/امساک/اصلاح دقیقه، جدول ۷ روز/ماه شمسی یا میلادی، اشتراک، اعلان/اذان/لرزش/یادآوری زودتر — عمل اصلی در صفحه شرعی، محاسبات تخصصی و صدا جدا؛ حفظ تخمین/ناموجود؛ UX16|ویرایش|`feature/prayer/PrayerScreen.kt`|`L60 @Composable fun PrayerScreen(fa:Boolean,initialDate:LocalDate?=null){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|P29|گالری، قالب، نصب/ویرایش، رندر واقعی، چیدمان/هم‌ترازی/اندازه اعداد، شهر مستقل/ساعت دوم، تاریخ شهر و زنگ زمان دستگاه — گالری مرکزی با اندازه انسانی و مسیر مستقیم اعمال؛ UX17|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L27 class WidgetManagerActivity:ComponentActivity(){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P30|چیدمان و رنگ، محاسبه شرعی مستقل، شهر و offset، حریم عنوان خصوصی، دکمه تنظیم، فیلتر فهرست/هدف، کپی/قالب، ابعاد واقعی/نمونه — یک الگوی مشترک تنظیم بدون یکی‌کردن تنظیم مستقل؛ UX17|ویرایش|`feature/widget/CalendarWidgetConfigActivity.kt`|`L35 class CalendarWidgetConfigActivity:ComponentActivity(){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P31|RemoteViews، کلیک‌ها، resize، شناسه و restore طبق پیاده‌سازی هر provider، refresh، سازگاری لانچر — پیش‌نمایش واقعی ولی نه تضمین padding/ابعاد؛ UX17/23|پایه|`feature/widget/DashboardWidgetProvider.kt`|`L92 =31&&sizes.isNotEmpty()->RemoteViews(sizes.associateWith{render(c,id,o,data,it.width,it.he`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P32|پوسته آماده/ذخیره/نام/حذف/بازنشانی، پالت سفارشی، رفتار زنگ، سیاست زمان ایران، سلامت و عیب‌یابی — تفکیک ظاهر و زبان، زمان، رفتار، سلامت؛ خطا با اقدام؛ UX18|ویرایش|`feature/settings/AppearanceScreen.kt`|`L28 @Composable fun AppearanceScreen(fa:Boolean,current:AppTheme,onTheme:(AppTheme)->Unit,onLa`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P33|هدف ظاهر سراسری/پروفایل/زنگ، ظاهر ذخیره، رنگ/عکس/ساعت/دکمه/متن، خوشامد ارثی/پیش‌فرض/دلخواه/مخفی، پیش‌نمایش — گالری و پیش‌نمایش مستقیم، تفکیک شبیه‌سازی و اجرای واقعی؛ UX08/18|پایه|`feature/ring/RingAppearanceScreen.kt`|`L31 @Composable fun RingAppearanceScreen(fa:Boolean){`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P34|رمز، انتخاب core/library/history/photo، زیرمجموعه، بررسی محتوا، restore انتخابی، فعال‌سازی صریح اعلان مذهبی — صفحات مرحله‌ای و خلاصه اثر، خطا/لغو/عدم تغییر خاموش؛ UX19|ویرایش|`feature/backup/BackupScreen.kt`|`L26 sectionName(fa:Boolean,s:LibrarySection)=when(s){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|P35|کتابخانه، فیلتر، چندانتخاب، پیش‌نویس، برش، تغییر ترتیب و گروهی، ادغام و نگهداری، حذف بدون حذف فایل منبع — ساده‌سازی انتخاب صدا بدون حذف ابزار حرفه‌ای؛ UX06/13/18|پایه|`feature/music/MusicScreen.kt`|`L78 mposable fun ColumnScope.MusicScreen(fa:Boolean,vm:MusicDraftModel,onSaved:((Playlist)->Un`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P36|معرفی، راهنمای مرجع، تور قدمی، قبلی/بعدی/رد، بدون تغییر داده، hint — شروع اختیاری، متن کوتاه، عدم مسدودکردن زنگ؛ UX20|پایه|`feature/onboarding/SpotlightTour.kt`|`L80 @Composable internal fun SpotlightTour(fa:Boolean,anchors:SpotlightAnchors,onPrevious:()->`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|
|P37|خانه قابل انتخاب، زمان/وضعیت زنگ، پنهان‌بودن فرصت‌ها، کار/رویداد/عادت، میانبر، جستجو، بازگشت و ورود خارجی — مرکز کارهای امروز، حفظ origin/deep link و جستجوی دو زبانه؛ UX02/05|ویرایش|`feature/today/TodayScreen.kt`|`L38 @Composable internal fun TodayScreen(fa:Boolean,health:AlarmHealth,refresh:Int,prefs:HomeP`|پذیرش اجرا نشد|بازآزمایی مسیر و دادهٔ قبلی|

## UX02_INFORMATION_ARCHITECTURE.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|N01|پنج تب در FA/EN با ترتیب درست و عنوان؛ هر تب ریشه یکتا، همه routeها به root معتبر، cycle صفر|پایه|`core/navigation/ClockRoute.kt`|`L4 enum class ClockRoute {`|ClockRouteTest ✓|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N02|GENERAL→SETTINGS و route نامعتبر→ALARMS؛ ذخیره HomePreferences قدیمی حفظ، cold بدون intent ریشه انتخابی|پایه|`core/navigation/HomeNavigation.kt`|`L29 s{it==route}?:ClockRoute.SETTINGS`|HomeNavigationTest ✓|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N03|از Today زنگ جدید با یک ورود؛ از ویرایش زنگ چالش مستقیم و Back همان draft؛ هیچ زنگ اضافه قبل Save|ویرایش|`feature/alarms/AlarmScreen.kt`|`L421 ,Icons.Default.Settings){detail="challenge"}`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N04|از Today، Plans، Clock، Search و widget همان FocusSession؛ هیچ شروع تکراری یا خودکار|ویرایش|`feature/focus/FocusScreen.kt`|`L154 ilPage(local(fa,"Link to plans (optional)","اتصال به برنامه‌ها (اختیاری)")){`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N05|از More/Clock/Today و تنظیمات همان WidgetManager و ID، لغو/بازگشت به origin؛ عدم تغییر ویجت نصب‌شده با بازکردن گالری|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L35 val clocks=remember(revision){FlipWidgetProvider.ids(c).sorted()}`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N06|از تقویم تاریخ انتخابی→شرعی همان تاریخ→Back همان زیرتب/تاریخ/scroll؛ ورود از بیشتر تاریخ جاری|ویرایش|`feature/calendar/CalendarScreen.kt`|`L40 ntryConsumed:()->Unit={},onPrayer:(LocalDate)->Unit,onTasksForDate:((LocalDate)->Unit)?=nu`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N07|از هر سه مبدا سلامت→Android Settings→بازخوانی و Back مبدا؛ state زنگ دست‌نخورده|پایه|`core/permissions/AlarmHealth.kt`|`L28 Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packag`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N08|همه ۱۰ EntryAction یک‌بار در rotate/process recreate؛ payload مستقل از مقصد نامربوط؛ cold/warm extras مطابق resolver|ویرایش|`MainActivity.kt`|`L184 fun consumeEntry(){pendingAction=null;plannerTaskId=null}`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N09|در editor dirty، back و intent خارجی موجب از بین رفتن draft نشود؛ زنگ واقعی بدون تأخیر یا دخالت tour|ویرایش|`core/designsystem/DetailPage.kt`|`L22 @Composable internal fun HoldExternalNavigation() {`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N10|جستجو ۲۷ ID قدیمی و alias، فارسی/عربی/انگلیسی، نتیجه دقیق، no duplicates/placeholder؛ جدیدها فقط پس از اتصال واقعی|ویرایش|`core/navigation/FeatureSearch.kt`|`L40 FeatureEntry("ics","Calendar files","فایل تقویم","Import and export ICS","ورود و خروج ICS"`|RedesignContractTest ✓|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N11|از هر root غیر پیش‌فرض Back به ریشه منتخب؛ از ریشه منتخب به سیستم؛ مسیر contextual به origin؛ بدون cycle و Back دوگانه|پایه|`core/navigation/HomeNavigation.kt`|`L28 fun back(route:ClockRoute,origin:ClockRoute?,permissionOrigin:ClockRoute?,prefs:HomePrefer`|HomeNavigationTest ✓|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N12|همه قابلیت P01–P37 حداقل یک مسیر واقعی؛ P0 زنگ و داده و امضا و offline بدون تغییر|پایه|`core/navigation/ClockRoute.kt`|`L4 enum class ClockRoute {`|ClockRouteTest ✓|ورود از هر مبدأ، بازگشت و بازسازی فرایند|
|N13|TalkBack/فونت ۲۰۰٪/عرض کم/RTL/تیره روشن/کاهش حرکت؛ هیچ مقصد خارج دسترس یا قطع برچسب|پایه|`core/designsystem/SafePages.kt`|`L31 @Composable fun sepidehSystemInsets(dialog:Boolean=false):WindowInsets {`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|N14|کاربر تازه‌کار ۴ از ۵ نفر برای یافتن چالش، تمرکز، ویجت، مدال، پشتیبان بدون راهنمایی؛ ثبت تعداد ورود و زمان|باز|`core/navigation/FeatureSearch.kt`|`L10 object FeatureSearch {`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|N15|راهنمای هفت گام، resume/skip، وقفه زنگ و ورود خارجی؛ هیچ draft/عمل واقعی در تور|پایه|`feature/onboarding/SpotlightTour.kt`|`L80 @Composable internal fun SpotlightTour(fa:Boolean,anchors:SpotlightAnchors,onPrevious:()->`|پذیرش اجرا نشد|ورود از هر مبدأ، بازگشت و بازسازی فرایند|

## UX03_DESIGN_SYSTEM.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|DS01|تمام 24 ID پوسته قدیمی و alias حل شوند؛ 36 preset قدیمی موجود، custom/saved/recent/favorites roundtrip بدون تغییر؛ انتخاب قبلی حفظ|پایه|`core/designsystem/ClockPalette.kt`|`L7 data class ClockPalette(val theme:AppTheme,val title:String,val faTitle:String,val dark:Bo`|ClockPaletteTest ✓|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS02|همه زوج‌های متن/سطح و CTA در پالت مرجع حداقل 4.5:1، outline و آیکن معنادار حداقل 3:1|ویرایش|`core/designsystem/Dawn.kt`|`L10 ght->base.copy(onSurface=0xFF21332E,muted=0xFF50645B,outline=0xFF78877F,error=0xFFA52C35,o`|RedesignContractTest ✓|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS03|تمام پوسته‌های legacy و custom با opacity 20/50/100 و نمونه‌های حدی، contrast رنگ موثر و selected/focus/error|پایه|`core/designsystem/SurfaceRoles.kt`|`L10 ClockPalettes.contrast(p.onSurface,bg)>=4.5 &&`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|DS04|هر صفحه عادی از semantic token؛ hardcode فقط artwork/preview مستقل مستند؛ بررسی بصری hierarchy|ویرایش|`core/designsystem/ClockTheme.kt`|`L37 @Composable fun ClockTheme(theme:AppTheme,custom:CustomPalette?=null,content:@Composable (`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS05|48dp hit، label TalkBack، heading، selected state، error/disabled علت، هیچ اطلاعاتی فقط با رنگ|پایه|`core/designsystem/SepidehComponents.kt`|`L44 ing,message:String,actionLabel:String?=null,onAction:(()->Unit)?=null){`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|DS06|FA/EN، فونت 1/1.3/1.5/2، 320/360/411/600/720dp، landscape، کیبورد، 3-button/gesture؛ بدون clipping و unreachable CTA|پایه|`core/designsystem/SafePages.kt`|`L27 he navigation bar (three-button navigation included), and merge native`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS07|رنگ/زبان/پوسته در تغییر و recreation حفظ، Cancel بدون write، theme preview مطابق effective color|ویرایش|`feature/settings/AppearanceScreen.kt`|`L101 ng=null}){Text(local(fa,"Cancel","انصراف"))}})`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS08|زنگ واقعی و preview: متن عکس خوانا، دکمه و emergency قابل دسترسی؛ رفتار واقعی و تنظیم مستقل ثابت|پایه|`feature/ring/RingDesign.kt`|`L41 @Composable fun RingTheme(o:RingAppearance,content:@Composable ()->Unit){`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS09|ویجت actual renderer، اندازه/ID و تنظیم مستقل؛ gallery preview sample label، no fake render|پایه|`feature/widget/WidgetGallery.kt`|`L84 cal(fa,"Sample preview · actual size depends on launcher","پیش‌نمایش نمونه؛ اندازه نصب‌شده`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS10|دکمه busy و بازخورد واقعی، no duplicate writes، خطا draft را نگه دارد|ویرایش|`core/designsystem/DetailPage.kt`|`L71 @Composable internal fun DraftExit(fa:Boolean,valid:Boolean,save:()->Unit,discard:()->Unit`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS11|Motion کوتاه، reduce motion، no timer drift یا کار background اضافه|ویرایش|`feature/clock/ClockScreen.kt`|`L150 .animation.ValueAnimator.areAnimatorsEnabled()∣∣o.animationMs==0∣∣o.face==ClockFaceStyle.C`|پذیرش اجرا نشد|پوستهٔ حدی، فونت بزرگ و کنتراست مؤثر|
|DS12|پنج تب و فرم‌ها در تمام تم‌ها بدون حذف مسیر، P01–P37 حفظ؛ logo و offline/font local|ویرایش|`MainActivity.kt`|`L446 Text(local(fa,"An offline clock and smart alarm.","ساعت و بیدارباش هوشمند آفلاین."))`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|

## UX04_PRODUCT_LANGUAGE.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|PL01|همه رشته‌های authored در صفحه‌های تغییرکرده زوج FA/EN، key/params یکسان، هیچ رشته untranslated جز استثنای مستند؛ review/lint|پایه|`core/designsystem/ClockComponents.kt`|`L34 fun local(fa:Boolean,en:String,ps:String)=if(fa)ps else en`|پذیرش اجرا نشد|کنترل متن، ارقام و جهت در هر دو زبان|
|PL02|واژگان مرجع در ناوبری، صفحه، اعلان، راهنما و جستجو یکسان؛ ۲۷ ID/alias قدیمی حفظ؛ FeatureSearchTest|پایه|`core/navigation/ClockRoute.kt`|`L4 enum class ClockRoute {`|ClockRouteTest ✓|آزمون دستگاه و ثبت رفتار واقعی|
|PL03|ClockFormat.digits تبدیل هر سه مجموعه رقم، UI عمومی و انتخاب مستقل ساعت/ویجت؛ PersianCalendarTest + snapshot|ویرایش|`core/designsystem/DetailPage.kt`|`L84 internal fun displayNumbers(label:String,fa:Boolean)=ir.clockapp.engine.calendar.ClockForm`|RedesignContractTest ✓|کنترل متن، ارقام و جهت در هر دو زبان|
|PL04|زمان 00/12/18، ۱۲/۲۴، تاریخ شمسی/میلادی/هر دو، DST/منطقه/زمان ایران بدون تغییر منطق؛ JVM/physical|پایه|`core/time/AppTime.kt`|`L15 internal object AppTime {`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|PL05|ورودی عددی FA/AR/EN و قالب اعشار/درصد/تعداد/صفر/جمع صحیح، Bidi isolation؛ تست پارامتری|پایه|`engine/calendar/ClockOptions.kt`|`L11 data class ClockOptions(`|پذیرش اجرا نشد|کنترل متن، ارقام و جهت در هر دو زبان|
|PL06|QR/URI/UUID/HEX/version/نام کاربر/رمز/جواب تایپی/فایل ماشین‌خوان unchanged، roundtrip؛ regression|پایه|`engine/challenge/QrPlan.kt`|`L6 data class QrPlan(val ids:List<String>,val required:Int,val ordered:Boolean=false){`|QrPlanTest ✓|کنترل متن، ارقام و جهت در هر دو زبان|
|PL07|ذخیره موفق، ناموفق و scheduling pending متن جدا؛ وضعیت سلامت هر flag، hidden rings، خطای خواندن، no false guarantee؛ alarm tests|ویرایش|`feature/alarms/AlarmScreen.kt`|`L86 ata was not reset. Alarm scheduling cannot be guaranteed until recovery succeeds. Use anot`|پذیرش اجرا نشد|کنترل متن، ارقام و جهت در هر دو زبان|
|PL08|چهار عمل زنگ distinct، command و gating/تأخیر اضطراری بدون تغییر؛ RingActivity/Service test + phone|ویرایش|`engine/alarm/RingActivity.kt`|`L141 var emergency by remember{mutableStateOf(false)}`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|PL09|اعلان و اکشن در زبان درست با cold start/reboot/Direct Boot fallback، بدون blocking و تغییر channel/intent؛ physical|پایه|`engine/alarm/RingService.kt`|`L46 private var notificationId=NOTIFICATION`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|PL10|پیام‌های فرم بر اساس علت واقعی؛ unknown error بدون حدس، draft و cancel حفظ؛ instrumentation|ویرایش|`feature/planner/TaskEditor.kt`|`L95 var error by rememberSaveable{mutableStateOf("")}`|پذیرش اجرا نشد|کنترل متن، ارقام و جهت در هر دو زبان|
|PL11|پشتیبان رمز/حریم/سقف/فایل صوتی/restore جزئی و receipt صحیح؛ backup regression|ویرایش|`feature/backup/BackupScreen.kt`|`L25 ransferExportOptions,val password:CharArray?)`|پذیرش اجرا نشد|کنترل متن، ارقام و جهت در هر دو زبان|
|PL12|پیشرفت opt-in، no punishment، تمرین بدون XP، دوره بعد و استراحت؛ ledger/mission tests|ویرایش|`feature/activity/AchievementsPanel.kt`|`L34 @Composable internal fun AchievementsPanel(fa:Boolean,section:Int,select:(Int)->Unit){`|پذیرش اجرا نشد|کنترل متن، ارقام و جهت در هر دو زبان|
|PL13|پیش‌نمایش ویجت/زنگ و صوت با برچسب نمونه/واقعی و نتیجه launcher؛ actual provider/regression|پایه|`feature/widget/WidgetGallery.kt`|`L78 t.clock!=null->WidgetLivePreview(draft.clock,w,h,m)`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|PL14|FA/EN، 320dp، font200، TalkBack، RTL، no clipping، اعلان معنی‌دار؛ UX22/24|پایه|`core/designsystem/SafePages.kt`|`L31 @Composable fun sepidehSystemInsets(dialog:Boolean=false):WindowInsets {`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|PL15|۵ کاربر تازه‌کار، حداقل ۴ نفر بتوانند تفاوت تعویق/قطع/تأیید، نتیجه restore ناقص و زمان هدف را بدون راهنمایی توضیح دهند؛ UX24 (هدف نه نتیجه)|باز|`feature/onboarding/TourGuide.kt`|`L29 P->GuideCopy(t("Backup & restore","پشتیبان‌گیری و بازیابی"),t("More → Settings → Backup & `|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|

## UX05_TODAY.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|T01|TodayPolicyTest: next/snooze/hidden/check/test/timer و active counts همان|ویرایش|`feature/today/TodayPolicy.kt`|`L28 val visible=slots.filter{it.alarm.profileId !in hiddenProfiles∣∣it.alarm.offsetMinutes==0∣`|RedesignContractTest ✓|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|
|T02|خطای خواندن و pending/permission بدون تضمین|ویرایش|`feature/today/TodayScreen.kt`|`L35  title:String?,val policyPending:Boolean)`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|T03|حداکثر ۳ خلاصه و لینک همه/تاریخ درست|ویرایش|`feature/today/TodayScreen.kt`|`L38 @Composable internal fun TodayScreen(fa:Boolean,health:AlarmHealth,refresh:Int,prefs:HomeP`|پذیرش اجرا نشد|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|
|T04|شش ترجیح roundtrip و cancel|ویرایش|`feature/today/TodayScreen.kt`|`L163 if(prefs!=null)HomeCustomization(fa,prefs,onPreferences)`|پذیرش اجرا نشد|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|
|T05|focus/timer فعال حفظ و میانبر یک بار|ویرایش|`feature/today/TodayScreen.kt`|`L114 if(prefs?.showFocus!=false)FocusTodayCard(fa){onAction(EntryAction.FOCUS)}`|پذیرش اجرا نشد|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|
|T06|هیچ write با دیدن Today و planner load نه هر tick|ویرایش|`feature/today/TodayScreen.kt`|`L35 larmSummary(val overview:TodayAlarmOverview,val title:String?,val policyPending:Boolean)`|پذیرش اجرا نشد|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|
|T07|RTL/EN/320dp/200% و TalkBack|ویرایش|`feature/today/TodayScreen.kt`|`L38 @Composable internal fun TodayScreen(fa:Boolean,health:AlarmHealth,refresh:Int,prefs:HomeP`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|T08|زنگ/چالش/تایمر در ۱ ورود از Today، آزمون تازه‌کار UX24|ویرایش|`feature/today/TodayScreen.kt`|`L115 TodayShortcuts(fa,onRoute,onAction)`|پذیرش اجرا نشد|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|
|T09|process/reboot/تغییر روز/زمان ایران/منطقه و refresh|پایه|`core/time/AppTime.kt`|`L54 ion may be retried after process death or before first unlock. */`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|T10|اختیاری progress بدون فعال‌سازی|ویرایش|`feature/today/TodayScreen.kt`|`L162 if(prefs?.showProgress!=false)ir.clockapp.feature.activity.MissionTodaySummary(fa){onRoute`|پذیرش اجرا نشد|تغییر روز و تطبیق کارت‌ها با دادهٔ ذخیره‌شده|

## UX06_ALARMS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|A06-01|simple ۳ تصمیم|ویرایش|`feature/alarms/AlarmScreen.kt`|`L294 var simpleChanged by rememberSaveable(initial.id){mutableStateOf(false)}`|پذیرش اجرا نشد|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-02|حفظ تمام فیلد و roundtrip legacy|پایه|`feature/alarms/AlarmDraft.kt`|`L6 internal fun alarmDraftName(name:String,fa:Boolean)=name.trim().ifBlank{if(fa)"زنگ"else"Al`|AlarmDraftTest ✓|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-03|date/one-shot/holiday/prayer/exception و warning|ویرایش|`feature/alarms/AdvancedScheduling.kt`|`L24 ules(fa:Boolean,days:Int,holiday:HolidayRule,prayer:PrayerWakeRule?,onHoliday:(HolidayRule`|پذیرش اجرا نشد|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-04|fresh review|پایه|`engine/smartwake/WakeDraftSchedule.kt`|`L32 r's offsets. Save uses a fresh UUID. */`|WakeDraftScheduleTest ✓|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-05|readiness سه عمل|پایه|`feature/challenges/ReadinessControls.kt`|`L40 le internal fun ChallengeReadinessControls(fa:Boolean,cfg:ChallengeConfig){`|پذیرش اجرا نشد|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-06|shared allowance و ranges|پایه|`engine/alarm/QuietPolicy.kt`|`L6 object QuietPolicy {`|QuietPolicyTest ✓|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-07|copy/group/bulk receipt|بخشی|`feature/alarms/AlarmBatch.kt`|`L9 internal fun <T> applyAlarmBatch(items:List<T>,save:(T)->Boolean):AlarmBatch{`|RedesignContractTest ✓|رسید جزئی کپی و حذف پروفایل|
|A06-08|preview stop و cancel مستقل|پایه|`feature/alarms/AlarmSoundPicker.kt`|`L47 ect(Unit){onDispose{MusicPreviewGate.unregister(stopper);stop()}}`|پذیرش اجرا نشد|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-09|alarm active/lock/reboot/Doze/permission و upgrade|پایه|`engine/alarm/AlarmReceiver.kt`|`L9 class AlarmReceiver : BroadcastReceiver() {`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|
|A06-10|dirty/recreate/RTL/200%|ویرایش|`feature/alarms/AlarmScreen.kt`|`L383 if(discard)DraftExit(fa,valid,{discard=false;save()},{discard=false;onCancel()},{discard=f`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|A06-11|countdown first vs target و hidden|پایه|`engine/alarm/WakeCountdown.kt`|`L4 data class WakeCountdown(val firstAt:Long,val targetAt:Long?,val otherEarlierAt:Long?){`|WakeCountdownTest ✓|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|
|A06-12|conflict فقط هشدار|پایه|`engine/smartwake/WakeScheduling.kt`|`L54 fun conflicts(rows:List<WakeScheduleRow>,thresholdMinutes:Int=5):List<WakeConflict>{`|WakeSchedulingTest ✓|ذخیره، بازخوانی و تطبیق با زمان‌بندی واقعی|

## UX07_SMART_WAKE.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|SW01|سه هدف و 3 preset مطابق WakeGoals|ویرایش|`feature/alarms/WakeGoalPicker.kt`|`L24 al selected=current?.let(WakeGoals::matchingPreset)`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW02|custom/seed/hide/legacy roundtrip|پایه|`engine/smartwake/WakeStore.kt`|`L34 skipLimit",3),p.optLong("legacyId").takeIf{it>0},p.optBoolean("dateLocked",false),WakeSche`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW03|ranges و infeasible|پایه|`engine/smartwake/WakeModels.kt`|`L42 fun session(date:LocalDate)=if(alarm.days==0) "$id/$generation/$date" else "$id/$date"`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW04|first/target/last/count/date/DST/elapsed/closed|پایه|`engine/smartwake/WakeDraftSchedule.kt`|`L27 eturn WakePreset.entries.firstOrNull{window(g,it)==w}`|WakeDraftScheduleTest ✓|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW05|preview refresh gate|ویرایش|`feature/alarms/AlarmScreen.kt`|`L345 if(fresh!=preview){previewRefresh=at;reviewError=true;return}`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW06|BY_TARGET no initial ring after target و استثنای snooze/check|پایه|`engine/smartwake/WakeModels.kt`|`L45 fun targetInstant(date:LocalDate,device:ZoneId):java.time.Instant?{`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW07|budget 0–10 و final challenge/check gating|پایه|`engine/alarm/QuietPolicy.kt`|`L6 object QuietPolicy {`|QuietPolicyTest ✓|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW08|checks count/delay/response و fallback/challenge|ویرایش|`feature/alarms/AlarmScreen.kt`|`L237 if(p.checks.count>0)Text(alarmDigits(local(fa,"Wake checks: ${p.checks.count}","بررسی بیدا`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW09|آزمون و تمرین بدون XP|ویرایش|`feature/alarms/AlarmScreen.kt`|`L75 @Composable fun AlarmScreen(fa:Boolean,exact:Boolean,notificationReady:Boolean,fullScreenR`|پذیرش اجرا نشد|مقایسهٔ نوبت‌های پیش‌نمایش و اجرا، با تغییر روز|
|SW10|permission/channel hidden و audible fallback واقعی روی lock|پایه|`engine/alarm/RingService.kt`|`L106 top or check exact alarm permission.", android.widget.Toast.LENGTH_LONG).show()`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|SW11|RTL/EN/200% و حفظ پیش‌نویس|ویرایش|`feature/alarms/WakeGoalPicker.kt`|`L14 @Composable internal fun WakeGoalPicker(fa:Boolean,goal:WakeGoal,onGoal:(WakeGoal)->Unit){`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|SW12|no engine/ID changes|بررسی محلی|`engine/smartwake/WakeScheduling.kt`|`WakeScheduling.kt · بدون تغییر`|گزارش آزمون|تکرار مستقل در CI|

## UX08_CHALLENGES_RING.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|CH01|هر 6 نوع و mode/round/difficulty/grid/steps/QR bounds|ویرایش|`feature/challenges/ChallengeSettings.kt`|`L83 اد کل مراحل تصادفی"),cfg.rounds,1,5){cfg=cfg.copy(rounds=it)}`|پذیرش اجرا نشد|تمرین و اجرای واقعی روی دستگاه قفل|
|CH02|legacy sequence و source copy/update|پایه|`engine/challenge/ChallengePlaylist.kt`|`L7 e(config.enabled&&config.sourcePlaylistId==null)`|ChallengePlaylistTest ✓|تمرین و اجرای واقعی روی دستگاه قفل|
|CH03|QR شش روش/duplicate/order/active/permission/torch|پایه|`feature/challenges/QrWorkspace.kt`|`L69 Mode.RANDOM,QrMode.ALL_UNORDERED,QrMode.ALL,QrMode.COUNT).forEach{option->`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|CH04|sensor/QR fallback gating و invalid save|پایه|`core/permissions/ChallengeReadiness.kt`|`L12 ss ChallengeIssue{MOTION_SENSOR,MOTION_PERMISSION,CAMERA_HARDWARE,CAMERA_PERMISSION,QR_TAR`|ChallengeReadinessTest ✓|تمرین و اجرای واقعی روی دستگاه قفل|
|CH05|تمرین/preview no schedule/XP/history|پایه|`feature/challenges/ChallengeRunner.kt`|`L46 (Boolean)->Unit={},visualPreview:Boolean=false){`|پذیرش اجرا نشد|تمرین و اجرای واقعی روی دستگاه قفل|
|CH06|dirty/back و library مستقل|ویرایش|`feature/challenges/ChallengeSettings.kt`|`L172 ockapp.core.designsystem.DraftExit(fa,valid,{discard=false;onSave(ChallengeEditing.normali`|پذیرش اجرا نشد|تمرین و اجرای واقعی روی دستگاه قفل|
|CH07|ringing/lock/reboot/Doze/queue/quiet و چهار عمل دقیق|پایه|`engine/alarm/RingService.kt`|`L263 تأیید کن" else "Alarm is ringing · زنگ فعال است")`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|CH08|final challenge و shared allowance|پایه|`engine/alarm/QuietPolicy.kt`|`L6 object QuietPolicy {`|QuietPolicyTest ✓|تمرین و اجرای واقعی روی دستگاه قفل|
|CH09|emergency 5s و no wake confirm/future remain|ویرایش|`engine/alarm/RingActivity.kt`|`L205 enabled=WakePromptPolicy.emergencyReady(confirmAt,elapsed),onClick={emergency=false;comple`|پذیرش اجرا نشد|تمرین و اجرای واقعی روی دستگاه قفل|
|CH10|wake check prompt/timeout/audio/next check|ویرایش|`engine/alarm/RingActivity.kt`|`L135 val ms=if(spec.checkIndex<=0)0L else if(visual.token==current.token)`|پذیرش اجرا نشد|تمرین و اجرای واقعی روی دستگاه قفل|
|CH11|appearance inheritance/photo/size/preview/old settings|پایه|`feature/ring/RingDesign.kt`|`L41 able fun RingTheme(o:RingAppearance,content:@Composable ()->Unit){`|پذیرش اجرا نشد|تمرین و اجرای واقعی روی دستگاه قفل|
|CH12|FA/EN notification/RTL/font200/TalkBack|ویرایش|`engine/alarm/RingActivity.kt`|`L41 class RingActivity : ComponentActivity() {`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|CH13|real device six challenges + upgrade|پایه|`feature/challenges/ChallengeRunner.kt`|`L107 Button(onClick={if(Challenges.number(answer)==q.answer)done()else wrong=true},enabled=answ`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX09_CLOCK_TIME_TOOLS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|CT01|سه نوع ساعت و همه ClockOptions roundtrip|پایه|`engine/calendar/ClockOptions.kt`|`L11 data class ClockOptions(`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT02|حفظ theme/palette/opacity/animation و cancel/reset|پایه|`feature/clock/ClockCustomization.kt`|`L23 ه ناموفق"),color=MaterialTheme.colorScheme.error)`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT03|date/digits/12–24 مستقل و next hidden policy|ویرایش|`feature/clock/ClockScreen.kt`|`L89 .hour(z.hour,o.twelve),o.digits)`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT04|timer valid bounds و 20 slots|پایه|`engine/tools/TimerMath.kt`|`L4 object TimerMath{`|TimerMathTest ✓|تداوم زمان و بازیابی بعد از خروج|
|CT05|concurrent/pause/resume/repeat/rename/remove و reboot/queue|ویرایش|`feature/tools/TimeTools.kt`|`L115 ل شمارش");left>0->cl(fa,"Paused","متوقف موقت");else->cl(fa,"Completed","پایان یافته")})`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|CT06|preset 1000 و page/copy/load/start تفکیک|ویرایش|`feature/tools/TimeTools.kt`|`L149 var presetsOpen by rememberSaveable{mutableStateOf(false)}`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT07|stopwatch elapsed/lap/reset/reboot و archive 500/10000|پایه|`feature/tools/StopwatchArchive.kt`|`L19 @Composable internal fun StopwatchArchive(fa:Boolean,state:StopwatchState,total:Long){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|CT08|share و error بدون reset|پایه|`feature/tools/StopwatchArchive.kt`|`L49 fun share(r:StopwatchRecord){`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT09|60 zone/add/reorder/remove و IANA ID|پایه|`engine/calendar/WidgetZones.kt`|`L10 object WidgetZones {`|WidgetZonesTest ✓|تداوم زمان و بازیابی بعد از خروج|
|CT10|DST gap/overlap/swap/Iran و تاریخ|پایه|`feature/clock/WorldTimeConverter.kt`|`L54 solution==ZoneResolution.OVERLAP){`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT11|deep link و Back origin|ویرایش|`MainActivity.kt`|`L144 var permissionOrigin by rememberSaveable{mutableStateOf(ClockRoute.SETTINGS.name)}`|پذیرش اجرا نشد|تداوم زمان و بازیابی بعد از خروج|
|CT12|RTL/EN/200%/TalkBack و real device|ویرایش|`feature/clock/ClockScreen.kt`|`L238 @Composable fun ClockScreen(fa:Boolean,onTimeTools:()->Unit,openWorld:Boolean=false,onEntr`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|

## UX10_CALENDAR_EVENTS_COUNTDOWN.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|CA01|پنج نما و date state|ویرایش|`feature/calendar/CalendarScreen.kt`|`L43 able(initialDate){mutableStateOf((initialDate?.coerceIn(PlannerDates.min,PlannerDates.max)`|پذیرش اجرا نشد|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA02|شمسی/میلادی/قمری تقریبی و پوشش تعطیلات|پایه|`engine/calendar/PersianCalendar.kt`|`L7 object PersianCalendar {`|PersianCalendarTest ✓|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA03|grid RTL/EN/200% و TalkBack|ویرایش|`feature/calendar/CalendarScreen.kt`|`L258 val gridWidth=maxOf(maxWidth, (336*androidx.compose.ui.platform.LocalDensity.current.fontS`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|CA04|event allDay/start/end/category/notes/color roundtrip|ویرایش|`feature/calendar/PlannerEditor.kt`|`L28 internal fun eventCategory(c:EventCategory,fa:Boolean)=when(c){`|پذیرش اجرا نشد|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA05|recurrence تمام حالت‌ها/interval/short/nth/until|پایه|`engine/calendar/RecurrencePolicy.kt`|`L9 data class RecurrenceRule(val repeat:EventRepeat=EventRepeat.NONE,val interval:Int=1,`|RecurrencePolicyTest ✓|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA06|series vs occurrence edit/delete و exception preservation|ویرایش|`feature/calendar/CalendarScreen.kt`|`L243 rStore.save(c,value)else PlannerStore.exception(c,x.first,x.second,value.copy(repeat=Event`|پذیرش اجرا نشد|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA07|reminder 20/10080/permission و notification-only|پایه|`engine/calendar/PlannerReminderReceiver.kt`|`L14 object PlannerReminderScheduler{`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|CA08|زنگ تاریخ‌دار و هدف vs real delivery/عدم اتکا هنگام error|ویرایش|`feature/calendar/CalendarScreen.kt`|`L111 StatusNotice(NoticeKind.ERROR,local(fa,"Calendar data unavailable","اطلاعات تقویم در دسترس`|پذیرش اجرا نشد|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA09|date range و countdown order/passed/no alarm|ویرایش|`feature/tools/ExtraTimePanel.kt`|`L85 if(!current.matchesCountdownDraft(editId,originalTitle,originalDay,originalMinute)){`|RedesignContractTest ✓|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA10|ICS preview/limits/duplicates/no overwrite/no activation|پایه|`feature/planner/PlannerIcsScreen.kt`|`L35 utableStateOf<PlannerIcs.Preview?>(null)}`|پذیرش اجرا نشد|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA11|read/write/pending و dirty/back/return prayer date|ویرایش|`feature/calendar/PlannerEditor.kt`|`L181 if(exiting)DraftExit(fa,valid&&!busy,{exiting=false;saveEvent()},{exiting=false;onClose()}`|پذیرش اجرا نشد|بازخوانی تاریخ و استثناها پس از ویرایش یا لغو|
|CA12|upgrade/ID/data invariance|پایه|`engine/calendar/PlannerStore.kt`|`L50 object PlannerStore{`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX11_TASKS_PROJECTS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|TP01|۹ نما/anchor/date/pagination|پایه|`engine/planner/TaskViewPolicy.kt`|`L13 nding that an old series anchor is its next due date. */`|TaskViewPolicyTest ✓|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP02|ثبت فقط عنوان و حفظ context|ویرایش|`feature/planner/TaskEditor.kt`|`L101 fun draft():TaskDetails{`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP03|تمام فیلدها و حدود|ویرایش|`feature/planner/TaskEditor.kt`|`L58 @Composable internal fun TaskEditor(fa:Boolean,initial:TaskDetails,isNew:Boolean,onClose:(`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP04|تکرار/exception و تفاوت series/occurrence|پایه|`engine/planner/PlannerRepository.kt`|`L300 putEvent(dao,old.copy(exceptions=old.exceptions+date))`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP05|checklist IDs/order/status|ویرایش|`feature/planner/TaskEditor.kt`|`L141 or cancel the unfinished checklist item.","در چک‌لیست، زیرکار ناتمام را ذخیره یا لغو کن.")`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP06|reminders عادی/مهم و FULL_ALARM unsupported|پایه|`engine/planner/TaskReminderPolicy.kt`|`L50 .mode==ReminderMode.FULL_ALARM∣∣!occurrence(d,date))return null`|TaskReminderPolicyTest ✓|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP07|list archive/delete/inbox و limit|پایه|`feature/planner/PlannerLists.kt`|`L40 if(item.archivedAt!=null)local(fa," · Archived"," · آرشیوشده")else "",selected==item.id,{o`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP08|copy off/rename/move/reopen/delete|پایه|`feature/planner/TaskBrowser.kt`|`L119 fun reopen(row:TaskViewRow){mutate({PlannerRepository.setStatus(c,row.task.id,TaskStatus.O`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP09|search/filter/sort و bulk 100|ویرایش|`feature/planner/PlannerSearchScreen.kt`|`L27 private fun scopeTitle(s:SearchScope,fa:Boolean)=when(s){`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP10|پیوند عادت/تمرکز بدون credit تکراری|پایه|`engine/habits/HabitRepository.kt`|`L15 object HabitRepository{`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP11|dirty/cancel/error/recreate/no reset|ویرایش|`feature/planner/TaskEditor.kt`|`L266 if(discard)DraftExit(fa,valid&&!busy,{discard=false;saveTask()},{discard=false;onClose()},`|پذیرش اجرا نشد|یک نوبت و کل مجموعه با بازخوانی و لغو|
|TP12|FA/EN/TalkBack/200% و بازگشت Today/Calendar|ویرایش|`feature/planner/PlannerScreen.kt`|`L68 ring();taskView=TaskView.TODAY.name;viewSerial++;tab=0`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|TP13|upgrade/DB invariance و task notification on phone|پایه|`core/database/ClockDatabase.kt`|`L112 enabled INTEGER NOT NULL,notifications INTEGER NOT NULL,enabledSince INTEGER NOT NULL)")`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX12_HABITS_GOALS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|HG01|count/time units/target limits|ویرایش|`feature/habits/HabitsScreen.kt`|`L142 target=habitTarget(initial,HabitUnit.valueOf(unit),target),`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG02|DAY/WEEK/MONTH و شمسی/میلادی|پایه|`engine/habits/HabitModels.kt`|`L8  GoalPeriod { DAY, WEEK, MONTH }`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG03|eligibility و rest بدون حذف/تغییر target اشتباه|پایه|`engine/habits/HabitModels.kt`|`L10 g,val unit:HabitUnit,val target:Int,`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG04|quick add و manual total مستقل|پایه|`feature/habits/HabitDetail.kt`|`L35 var manual by remember{mutableIntStateOf(0)}`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG05|past/date bounds و no future|پایه|`feature/habits/HabitDetail.kt`|`L24 @Composable internal fun HabitDetail(fa:Boolean,id:String,initialDate:LocalDate,onClose:()`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG06|تغییر هدف/برنامه بدون دستکاری entries و unit legacy review|ویرایش|`feature/habits/HabitsScreen.kt`|`L142 target=habitTarget(initial,HabitUnit.valueOf(unit),target),`|RedesignContractTest ✓|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG07|تاریخچه 7/30 و pagination/previous period|پایه|`feature/habits/HabitDetail.kt`|`L33 var previous by remember{mutableStateOf<HabitSummary?>(null)}`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG08|pause/archive/delete/restore semantics|پایه|`engine/habits/HabitRepository.kt`|`L34 c:Context,date:LocalDate,archived:Boolean=false,offset:Int=0):PlannerPage<HabitSummary> = `|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG09|task completion occurrence dedup|پایه|`engine/habits/HabitRepository.kt`|`L88 tId:String,taskId:String,occurrence:LocalDate?){access(c){db,dao->`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG10|focus credit و source removal|پایه|`engine/habits/HabitRepository.kt`|`L59 re(e.source!=HabitSource.FOCUS∣∣h.unit==HabitUnit.TIME∣∣e.amount in 0..1)`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG11|no reward fabricated/error/draft/roundtrip|ویرایش|`feature/habits/HabitsScreen.kt`|`L63 var error by rememberSaveable{mutableStateOf("")}`|پذیرش اجرا نشد|جمع دستی و پیوندی در مرز دوره و روز استراحت|
|HG12|FA/EN/200%/TalkBack و Today routing|ویرایش|`feature/habits/HabitsScreen.kt`|`L45 item.today.rest->local(fa,"Rest day","روز استراحت")`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|

## UX13_FOCUS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|FO01|پنج preset و defaults/phase count/final break|پایه|`engine/focus/FocusModels.kt`|`L15 data class FocusPreset(val id:String,val title:String,val kind:FocusKind,val phases:List<F`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO02|custom constraints 120/7d/first work/rounds|ویرایش|`feature/focus/FocusPresetEditor.kt`|`L28 FocusKind.CUSTOM->local(fa,"Custom cycle","چرخه اختصاصی")`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO03|FLOW reminder/count-up|پایه|`engine/focus/FocusModels.kt`|`L61 l reason:PauseReason,val count:Int)`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO04|auto advance vs manual waiting|پایه|`engine/focus/FocusRepository.kt`|`L88 else FocusPolicy.advance(s,clock)`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO05|elapsed/reboot/checkpoint/wall change|پایه|`engine/focus/FocusRepository.kt`|`L31 )=FocusClock(SystemClock.elapsedRealtime(),System.currentTimeMillis().coerceAtLeast(0),Tim`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|FO06|single session و entry no auto-start|ویرایش|`feature/focus/FocusScreen.kt`|`L138 عنوان جلسه (اختیاری)"))},singleLine=true,modifier=Modifier.fillMaxWidth())`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO07|alarm priority PAUSE/CONTINUE/resume guard|پایه|`engine/focus/FocusRepository.kt`|`L45 * Alarm callbacks never hold the wake engine monitor while entering Room. */`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO08|foreground-only audio/cue و URI/permission|پایه|`engine/focus/FocusAudio.kt`|`L10 lobal volume changes, no foreground media service, no auto restart on focus loss. */`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|FO09|finish early/history real time و no fake credit|پایه|`engine/focus/FocusRepository.kt`|`L78 chMilli(requireNotNull(s.finishedAt))`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO10|link/task/project/habit/tags و dedup/delete/edit semantics|پایه|`feature/focus/FocusLinkFields.kt`|`L26 var projectName by remember{mutableStateOf<String?>(null)}`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO11|CSV cap/pagination/report range|پایه|`engine/focus/FocusReports.kt`|`L7 data class FocusReport(val totalMs:Long,val restMs:Long,val completed:Int,val incomplete:I`|FocusReportsTest ✓|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO12|save vs use preset و snapshot/duplicate/delete|ویرایش|`feature/focus/FocusPresetEditor.kt`|`L76 fun savePreset(){`|پذیرش اجرا نشد|وقفه با زنگ و تطبیق تاریخچه و زمان واقعی|
|FO13|RTL/EN/200%/TalkBack/notification و real phone|ویرایش|`feature/focus/FocusScreen.kt`|`L165 Kind.ATTENTION,local(fa,"Notifications disabled","اعلان‌ها غیرفعال‌اند"),`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|FO14|failure/dirty/recreate/upgrade/no engine change|ویرایش|`feature/focus/FocusScreen.kt`|`L31 val alarmRev by AlarmEngine.revision.collectAsState()`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX14_PROGRESS_ACHIEVEMENTS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|PR01|همه XP و caps و onTime|پایه|`engine/activity/ActivityModels.kt`|`L27 fun dailyCap(kind:ActivityKind)=when(kind){`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR02|opt-in/off/re-enable/dedup/revoke|پایه|`engine/activity/ActivityRepository.kt`|`L35  fun configure(c:Context,enabled:Boolean,notifications:Boolean)=withContext(Dispatchers.IO`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR03|level boundaries|پایه|`engine/activity/AchievementModels.kt`|`L28 fun level(xp:Long):LevelProgress{`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR04|18 medals IDs/targets/revoke|پایه|`engine/activity/AchievementModels.kt`|`L18  level:LevelProgress,val medals:List<Medal>,val records:PersonalRecords)`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR05|هفته شنبه و ۳ روز/جریان باز|پایه|`engine/activity/AchievementModels.kt`|`L22 fun targets(metric:AchievementMetric):List<Long> = when(metric){`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR06|گالری و detail بدون تاریخ جعلی|ویرایش|`feature/activity/AchievementsPanel.kt`|`L89 @Composable private fun MedalCollection(fa:Boolean,medals:List<Medal>){`|RedesignContractTest ✓|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR07|پنج mission limits/source/cycle|پایه|`engine/activity/MissionModels.kt`|`L7 enum class MissionCycle { DAY, WEEK, MONTH }`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR08|eligible/rest/target/decline|پایه|`engine/activity/MissionRepository.kt`|`L56 hMilli(),p.endAt,now+1,p.declinedAt?:Long.MAX_VALUE)`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR09|تغییر آینده و zone snapshot|پایه|`engine/activity/MissionRepository.kt`|`L16 object MissionRepository{`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR10|تاریخچه pagination/limit|ویرایش|`feature/activity/MissionsScreen.kt`|`L59 @Composable internal fun MissionsScreen(fa:Boolean){`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR11|notification baseline/seen/no repeat|پایه|`engine/activity/AchievementAlerts.kt`|`L42 nager=c.getSystemService(NotificationManager::class.java)?:return@withLock`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR12|Today summary/off/error و no fake credit|ویرایش|`feature/today/TodayScreen.kt`|`L35 larmSummary(val overview:TodayAlarmOverview,val title:String?,val policyPending:Boolean)`|پذیرش اجرا نشد|تطبیق دفتر امتیاز قبل و بعد از حذف منبع|
|PR13|FA/EN/RTL/200%/TalkBack/motion/priority alarm|ویرایش|`feature/activity/AchievementsPanel.kt`|`L122 e challenges during real alarms. Practice does not count.","چالش زنگ واقعی را انجام بده. ت`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|PR14|upgrade و مدل ثابت|پایه|`core/database/ClockDatabase.kt`|`L33 abstract class ClockDatabase : RoomDatabase() {`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX15_REPORTS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|RP01|range windows exact|پایه|`engine/insights/InsightMath.kt`|`L20 object InsightMath {`|InsightMathTest ✓|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP02|4 sources/missing vs zero|پایه|`engine/insights/OverviewRepository.kt`|`L17 object OverviewRepository{`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP03|wake known-target comparison gate|پایه|`engine/insights/InsightMath.kt`|`L15 onfirmedSessions:Int,val knownTargets:Int,`|InsightMathTest ✓|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP04|all wake metrics/legacy/check overlap|پایه|`engine/insights/InsightMath.kt`|`L19 val skipped:Int=0,val legacyConfirmed:Int=0,val withinFive:Int=0,val medianDelay:Double?=n`|InsightMathTest ✓|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP05|trend last30/zero axis|ویرایش|`feature/insights/OverviewPanel.kt`|`L112 Group(local(fa,"Activity trend","روند فعالیت")){`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP06|tracks/challenges association only|ویرایش|`feature/insights/InsightsScreen.kt`|`L167 r.tracks.take(20).forEach{v->Metric(v.title,"${v.confirmed}/${v.samples} · "+(v.medianSeco`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP07|existing suggestions no auto-change|ویرایش|`feature/insights/InsightsScreen.kt`|`L177 DisclosureSection(cl(fa,"Suggestions","پیشنهادها"),cl(fa,"${r.suggestions.size} suggestion`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP08|timeline filters/paging/streak distinction|پایه|`feature/insights/TimelinePanel.kt`|`L22 @Composable internal fun TimelinePanel(fa:Boolean,rows:List<TimelineItem>,report:InsightRe`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP09|detail search 30/source routes|ویرایش|`feature/insights/InsightsScreen.kt`|`L40 var detailed by rememberSaveable{mutableStateOf(false)}`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP10|CSV snapshot/cancel/error/privacy|پایه|`engine/insights/InsightExport.kt`|`L4 object InsightExport{`|پذیرش اجرا نشد|تطبیق دادهٔ ناقص و بازه با جمع‌ها و خروجی|
|RP11|read error/retention cap/upgrade|پایه|`engine/insights/OverviewRepository.kt`|`L17 object OverviewRepository{`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|
|RP12|FA/EN/RTL/200%/TalkBack|ویرایش|`feature/insights/InsightsScreen.kt`|`L39 @Composable fun InsightsScreen(fa:Boolean){`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|

## UX16_PRAYER_BEDTIME.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|PT01|۹ وقت و کیفیت و zone/day offset|پایه|`engine/prayer/PrayerEngine.kt`|`L7 d, never by fixed device offset.`|PrayerEngineTest ✓|کنترل مرز روز، شهر و زمان ناموجود|
|PT02|next from now مستقل selected date|ویرایش|`feature/prayer/PrayerScreen.kt`|`L67 var selectedDate by rememberSaveable(initialDate){mutableStateOf(initialDate?.toString())}`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT03|شهر/مختصات/zone و هفت روش|ویرایش|`feature/prayer/PrayerScreen.kt`|`L60 @Composable fun PrayerScreen(fa:Boolean,initialDate:LocalDate?=null){`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT04|همه قواعد عصر/عرض/قطبی/offset/رمضان|پایه|`engine/prayer/PrayerEngine.kt`|`L7 d, never by fixed device offset.`|PrayerEngineTest ✓|کنترل مرز روز، شهر و زمان ناموجود|
|PT05|draft save/refresh/cancel و اصلاحات|ویرایش|`feature/prayer/PrayerScreen.kt`|`L128 ing{PrayerWidgetProvider.refreshAll(c)}.isSuccess`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT06|reminder before/at و legacy lead و sound|پایه|`feature/prayer/PrayerReminderSettings.kt`|`L27 sable internal fun PrayerReminderSettings(fa:Boolean,onClose:()->Unit){`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT07|estimated/exact/notification/late gate|پایه|`engine/prayer/PrayerReminderReceiver.kt`|`L71 ore" else "")+(if(notice.estimated)if(fa)" · تخمینی" else " · estimated" else "")`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT08|adhan URI/volume/events/fallback/15min|پایه|`engine/prayer/AdhanPlaybackService.kt`|`L14 class AdhanPlaybackService:Service(){`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT09|alarm/silent/DND/stop|پایه|`engine/prayer/AdhanPlaybackService.kt`|`L22 AlarmEngine.state(c).active.isEmpty()&&`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT10|table/share و کیفیت|پایه|`feature/prayer/PrayerTable.kt`|`L22 sable internal fun PrayerTable(fa:Boolean,s:PrayerSettings,initial:LocalDate,close:()->Uni`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT11|bedtime minute/enable/lastDate/late|پایه|`engine/tools/BedtimeReceiver.kt`|`L14 object BedtimeScheduler{`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT12|widget/calender context و no scheduler change|پایه|`feature/widget/PrayerWidgetProvider.kt`|`L22 class PrayerWidgetProvider:AppWidgetProvider(){`|پذیرش اجرا نشد|کنترل مرز روز، شهر و زمان ناموجود|
|PT13|RTL/EN/200%/TalkBack و physical|ویرایش|`feature/prayer/PrayerScreen.kt`|`L60 @Composable fun PrayerScreen(fa:Boolean,initialDate:LocalDate?=null){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|

## UX17_WIDGETS.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|WG01|4 providers/kind/5 dashboard variants|پایه|`engine/calendar/WidgetDesignPolicy.kt`|`L7 object WidgetDesignPolicy{`|WidgetDesignPolicyTest ✓|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG02|gallery 13 designs و 4 themes actual preview|پایه|`feature/widget/WidgetGallery.kt`|`L25 private data class GalleryChoice(val title:String,val detail:String,val theme:WidgetTheme)`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG03|actual/sample dimensions و no fake preview|پایه|`feature/widget/WidgetProfileControls.kt`|`L23 val actual=remember(id){WidgetBounds.reported(c,id)}`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG04|pin accepted vs installed/unsupported|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L79 if(m.isRequestPinAppWidgetSupported){`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG05|edit hidden config و exact ID/result/cancel|ویرایش|`feature/widget/WidgetConfigActivity.kt`|`L27 class WidgetConfigActivity:ComponentActivity(){`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG06|templates/copy/legacy/delete effects|پایه|`engine/calendar/WidgetProfiles.kt`|`L66 fun templates(c:Context)=runCatching{WidgetTemplateCodec.decode(JSONArray(prefs(c).getStri`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG07|clock options/zones/Android fallback|پایه|`feature/widget/WidgetZoneControls.kt`|`L15 fun WidgetZoneControls(o:ClockOptions,fa:Boolean=o.fa,change:(ClockOptions)->Unit){`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG08|prayer independent/settings/no notification mutation|پایه|`feature/widget/IndependentPrayerControls.kt`|`L19  internal fun IndependentPrayerControls(fa:Boolean,s:PrayerSettings,change:(PrayerSettings`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG09|calendar layouts/date navigation/private|پایه|`feature/widget/CalendarWidgetProvider.kt`|`L19 class CalendarWidgetProvider:AppWidgetProvider(){`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG10|dashboard filters/rows/countdown civil/no alarm|پایه|`feature/widget/DashboardWidgetProvider.kt`|`L25 class DashboardWidgetProvider:AppWidgetProvider(){`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG11|focus controls snapshot/no link/alarm priority/small open|پایه|`feature/widget/DashboardWidgetProvider.kt`|`L47 l.Log.w("SepidehWidget","Focus action unavailable",it)}`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG12|provider resize/reboot/restore/delete/refresh|پایه|`feature/widget/WidgetRefresh.kt`|`L12 ll;runCatching{FlipWidgetProvider.refreshAll(app)}.onFailure{android.util.Log.w("SepidehWi`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|WG13|privacy defaults and preview inert|پایه|`feature/widget/WidgetGallery.kt`|`L78 t.clock!=null->WidgetLivePreview(draft.clock,w,h,m)`|پذیرش اجرا نشد|پیش‌نمایش و نصب، تغییر اندازه و حفظ شناسه|
|WG14|FA/EN/RTL/200%/TalkBack launcher device|ویرایش|`feature/widget/WidgetManagerActivity.kt`|`L83 nfirm the widget in your launcher, then refresh.","افزودن ویجت را در صفحه اصلی تأیید کن، س`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|WG15|existing IDs/settings/upgrade/signature unchanged|پایه|`engine/calendar/WidgetProfiles.kt`|`L36 object WidgetProfiles{`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX18_SETTINGS_PERSONALIZATION.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|ST01|همه routeها و alias/return origin|ویرایش|`MainActivity.kt`|`L74 private fun externalRoute(i:Intent)=HomeNavigation.external(`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST02|زبان/RTL و حفظ مستقل locale|ویرایش|`MainActivity.kt`|`L71 class MainActivity : ComponentActivity() {`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|ST03|تمام theme ID/custom/saved/recent/favorites roundtrip|ویرایش|`feature/settings/AppearanceScreen.kt`|`L28 en(fa:Boolean,current:AppTheme,onTheme:(AppTheme)->Unit,onLanguage:(AppLanguage)->Unit,cus`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST04|preview/opacity/HEX/Cancel/reset|پایه|`feature/settings/CustomThemeEditor.kt`|`L40 Text(local(fa,"Live preview","پیش‌نمایش زنده"),style=MaterialTheme.typography.labelLarge)`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST05|alarm behavior چهار key action و QR quiet/restore/alternative gate|پایه|`feature/settings/AlarmBehaviorScreen.kt`|`L17 @Composable fun AlarmBehaviorScreen(fa:Boolean){`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST06|permissions/test alarm/read error و no guarantee|پایه|`core/permissions/AlarmHealth.kt`|`L12 data class AlarmHealth(`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|ST07|diagnostics inspect vs repair و share counts|پایه|`feature/settings/IntegrationDiagnostics.kt`|`L17  internal fun IntegrationDiagnostics(fa:Boolean){`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST08|time policy review/pending/reconcile/elapsed|پایه|`feature/settings/IranTimeSettings.kt`|`L53 h()){Text(local(fa,"Time policy","تنظیم ساعت"))}`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST09|scope ring/inheritance/photo cleanup/preview|پایه|`feature/ring/RingAppearanceScreen.kt`|`L62 earanceEditor(fa:Boolean,scopeKey:String,groupKey:String?=null){`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST10|music search/select/order/clip/waveform/preview gate|پایه|`feature/music/FullClipEditor.kt`|`L51  remember{mutableStateOf<MusicPlayer?>(null)}`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST11|merge/audit/relink/fallback/cancel|ویرایش|`feature/music/PlaylistTools.kt`|`L88 spatchers.IO){MusicStore.saveIfUnchanged(c,initial,snapshot)}`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST12|opt-in/rewards/notifications و no reset|پایه|`feature/settings/ActivityPreferencesPanel.kt`|`L39 p(local(fa,"Progress and rewards","پیشرفت و دستاوردها")){`|پذیرش اجرا نشد|ذخیره، لغو و بازگشت به تنظیم قبلی|
|ST13|FA/EN/320dp/font200/TalkBack/light/dark|پایه|`feature/settings/GeneralSettingsScreen.kt`|`L17 ifier.fillMaxWidth().spotlightAnchor(SpotlightStep.PERSONALIZE)){`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|ST14|upgrade و حفظ data/IDs|پایه|`core/preferences/SettingsStore.kt`|`L19 class SettingsStore(context: Context) {`|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX19_BACKUP_TRANSFER.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|BK01|legacy/transfer v4 decode/format compatibility|پایه|`engine/backup/BackupCodec.kt`|`L110 val legacyIds=data.alarms.mapNotNull{it.sourceId}`|BackupCodecTest ✓|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK02|full default و selection validity|ویرایش|`feature/backup/BackupScreen.kt`|`L111 "),cl(fa,"Full backup by default","پشتیبان کامل به‌صورت پیش‌فرض")){`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK03|encryption default/8..128/repeat/clear/no log|پایه|`engine/backup/TransferCrypto.kt`|`L24 finally{spec.clearPassword()}`|TransferCryptoTest ✓|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK04|unencrypted privacy warning|ویرایش|`feature/backup/BackupScreen.kt`|`L110 زیابی نیست.")else cl(fa,"Unencrypted file. QR codes and personal records are readable by a`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK05|bounded 24MiB و no silent truncation/SAF cancel|پایه|`engine/backup/BackupManager.kt`|`L100 ontext(Dispatchers.IO+NonCancellable){`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK06|wrong password/corrupt pre-write|پایه|`engine/backup/BackupManager.kt`|`L73 ns:TransferExportOptions,password:CharArray?)=operation.withLock{withContext(Dispatchers.I`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK07|restore default switches/dependencies/counts|ویرایش|`feature/backup/BackupScreen.kt`|`L59 fun review(value:TransferPackage){`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK08|library identical/conflicting IDs و history merge|پایه|`engine/backup/TransferPackage.kt`|`L11 val core:BackupData?,val library:JSONObject?=null,val history:JSONObject?=null,val extras:`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK09|disabled alarms/reminders و explicit adhan/time correction|پایه|`engine/backup/BackupManager.kt`|`L177 runCatching{AlarmEngine.importDisabledAlarm(c,a.spec,a.label,a.playlist?.let{playlistMap[i`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK10|partial receipt/retry/no duplicate/1000 cap|پایه|`engine/backup/CoreRestoreReceipt.kt`|`L8 ately does not pretend a partial restore succeeded. */`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK11|relink unique/missing QR/photo|ویرایش|`feature/backup/BackupScreen.kt`|`L131 ,"Allow music access for relinking","مجوز موسیقی برای بازیابی آهنگ‌ها"))}`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK12|no active session/audio/launcher placement promise|ویرایش|`feature/backup/BackupScreen.kt`|`L134 Text(cl(fa,"Audio files, active alarm/timer/focus sessions and launcher placement are not `|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|BK13|process death/busy/back/cancel/result|ویرایش|`feature/backup/BackupScreen.kt`|`L80 }catch(e:CancellationException){throw e}`|پذیرش اجرا نشد|مقایسهٔ قبل و بعد با فایل قدیمی، تکراری و ناقص|
|BK14|FA/EN/RTL/font200/TalkBack|ویرایش|`feature/backup/BackupScreen.kt`|`L32 @Composable fun BackupScreen(fa:Boolean){`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|BK15|upgrade/physical old and new phone restore|پایه|`engine/backup/BackupManager.kt`|`L33 data class RestoreResult(val alarms:Int,val profiles:Int,val playlists:Int,val qr:Int,val `|پذیرش اجرا نشد|ارتقا و مقایسهٔ داده و شناسه|

## UX20_ONBOARDING_GUIDE.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|ON01|fresh/upgrade/version flags و default nav حفظ|پایه|`core/navigation/TourPolicy.kt`|`L13 oolean,status:TourStatus,version:Int):TourOffer=when{`|TourPolicyTest ✓|ارتقا و مقایسهٔ داده و شناسه|
|ON02|skip/dismiss/resume/restart/finish 7 IDs|پایه|`core/navigation/SpotlightPolicy.kt`|`L13 fun start(saved:String?,restart:Boolean=false)=if(restart)entries.first()else restore(save`|SpotlightPolicyTest ✓|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON03|route anchors واقعی/absent fallback|پایه|`feature/onboarding/SpotlightTour.kt`|`L36 internal class SpotlightAnchors(val step:SpotlightStep){`|پذیرش اجرا نشد|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON04|no EntryAction/write/auto start/permissions|ویرایش|`MainActivity.kt`|`L139 tra("open_habits",false))EntryAction.HABITS.name else null)}`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|ON05|alarm/intent precedence و origin|ویرایش|`MainActivity.kt`|`L146 val spotlightStep=SpotlightStep.restore(spotlightName)`|پذیرش اجرا نشد|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON06|guide topics/search FA/EN و مسیر درست|ویرایش|`feature/onboarding/TourGuide.kt`|`L15 internal data class GuideCopy(val title:String,val path:String,val description:String)`|پذیرش اجرا نشد|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON07|context hint persisted|پایه|`core/navigation/TourPolicy.kt`|`L12 object TourPolicy{`|TourPolicyTest ✓|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON08|release copy فقط feature verified|ویرایش|`feature/onboarding/TourGuide.kt`|`L72 @Composable fun ReleaseGuide(fa:Boolean,version:String,onTour:()->Unit,onDismiss:()->Unit)`|پذیرش اجرا نشد|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON09|no automatic theme/language/opt-in|ویرایش|`MainActivity.kt`|`L322 ClockTheme(settings.theme,custom){`|پذیرش اجرا نشد|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON10|font200/320dp/RTL/TalkBack/reduce motion|پایه|`feature/onboarding/SpotlightTour.kt`|`L80 @Composable internal fun SpotlightTour(fa:Boolean,anchors:SpotlightAnchors,onPrevious:()->`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|ON11|process death/back/deep link|ویرایش|`MainActivity.kt`|`L71 class MainActivity : ComponentActivity() {`|پذیرش اجرا نشد|نصب تازه، رد کردن و ادامه پس از وقفه|
|ON12|upgrade واقعی و 5 novice test (حداقل 4 بتوانند ساخت زنگ و یافتن چالش/ویجت/راهنما بدون کمک انجام دهند؛ هدف نه نتیجه)|باز|`feature/onboarding/SpotlightTour.kt`|`L80 @Composable internal fun SpotlightTour(fa:Boolean,anchors:SpotlightAnchors,onPrevious:()->`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|

## UX21_MOTION.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|MO01|duration policy و reduce motion (از جمله flip)|ویرایش|`feature/clock/ClockScreen.kt`|`L150 .animation.ValueAnimator.areAnimatorsEnabled()∣∣o.animationMs==0∣∣o.face==ClockFaceStyle.C`|پذیرش اجرا نشد|حرکت خاموش، بازسازی و تداخل زنگ|
|MO02|no runtime timer drift با rapid navigation/background|پایه|`engine/tools/TimerMath.kt`|`L4 object TimerMath{`|TimerMathTest ✓|حرکت خاموش، بازسازی و تداخل زنگ|
|MO03|no duplicate mutation و feedback پس از write|ویرایش|`feature/alarms/AlarmBatch.kt`|`L14 val scheduled=save(item)`|پذیرش اجرا نشد|حرکت خاموش، بازسازی و تداخل زنگ|
|MO04|alarm preemption و no extra delay|پایه|`engine/alarm/RingService.kt`|`L31 vate lateinit var audio: AlarmAudio`|پذیرش اجرا نشد|حرکت خاموش، بازسازی و تداخل زنگ|
|MO05|no replay medal/guide on recreation|پایه|`core/navigation/SpotlightPolicy.kt`|`L12 fun restore(name:String?):SpotlightStep?=entries.firstOrNull{it.name==name}`|SpotlightPolicyTest ✓|حرکت خاموش، بازسازی و تداخل زنگ|
|MO06|preview audio stop/lifecycle|پایه|`feature/music/PlaylistAudition.kt`|`L28 Text(mt(fa,"Preview uses media volume and is limited to 30 seconds; actual alarms use alar`|پذیرش اجرا نشد|حرکت خاموش، بازسازی و تداخل زنگ|
|MO07|focus/scroll/RTL و no motion blocker|ویرایش|`core/designsystem/DetailPage.kt`|`L62 ScrollActionPage(Modifier.weight(1f),actions={`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|MO08|بررسی frame timing روی گوشی و عدم اضافه کردن wake lock/job|ویرایش|`feature/clock/ClockScreen.kt`|`L238 @Composable fun ClockScreen(fa:Boolean,onTimeTools:()->Unit,openWorld:Boolean=false,onEntr`|پذیرش اجرا نشد|حرکت خاموش، بازسازی و تداخل زنگ|

## UX22_ACCESSIBILITY.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|AC01|48dp hit و بدون overlap|ویرایش|`core/designsystem/DetailPage.kt`|`L44 er=Modifier.heightIn(min=48.dp)){Text(local(fa,"Back","بازگشت"))}`|پذیرش اجرا نشد|دستگاه کوچک، بزرگ‌نمایی و خوانش صفحه|
|AC02|headings/labels/role/state/error|ویرایش|`core/designsystem/DetailPage.kt`|`L45 ier.weight(1f).semantics{heading()},style=MaterialTheme.typography.titleLarge)`|پذیرش اجرا نشد|دستگاه کوچک، بزرگ‌نمایی و خوانش صفحه|
|AC03|focus order/restore/modal/Back|ویرایش|`core/designsystem/DetailPage.kt`|`L55 @Composable internal fun DetailPage(title:String,summary:String="",content:@Composable Col`|پذیرش اجرا نشد|دستگاه کوچک، بزرگ‌نمایی و خوانش صفحه|
|AC04|5 widths×4 scales×2 language (pairwise برای صفحات عادی، تمام critical ترکیبات narrow/200/FA+EN و landscape)|پایه|`core/designsystem/SafePages.kt`|`L31 @Composable fun sepidehSystemInsets(dialog:Boolean=false):WindowInsets {`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|AC05|insets و keyboard/footer|پایه|`core/designsystem/SafePages.kt`|`L26 rt zero/consumed Compose insets. Keep a conservative`|پذیرش اجرا نشد|دستگاه کوچک، بزرگ‌نمایی و خوانش صفحه|
|AC06|RTL/Bidi/digits/user content|ویرایش|`core/designsystem/DetailPage.kt`|`L84 internal fun displayNumbers(label:String,fa:Boolean)=ir.clockapp.engine.calendar.ClockForm`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|AC07|24 palettes/custom/photo contrast|ویرایش|`core/designsystem/Dawn.kt`|`L4 val light=CustomPalette(0xFFF7F5F0,0xFFFFFFFF,0xFF236B59)`|پذیرش اجرا نشد|گوشی، دو زبان، فونت بزرگ و دسترس‌پذیری|
|AC08|chart/calendar/gesture alternatives|ویرایش|`feature/calendar/CalendarScreen.kt`|`L40 @Composable fun CalendarScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean`|پذیرش اجرا نشد|دستگاه کوچک، بزرگ‌نمایی و خوانش صفحه|
|AC09|ring/challenge/QR/emergency physical|ویرایش|`engine/alarm/RingActivity.kt`|`L138 ,prompting){if(prompting)ChallengeConfig()else ChallengeStore.forAlarm(this@RingActivity,s`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|AC10|widget remoteviews و launcher|پایه|`feature/widget/WidgetGallery.kt`|`L19 private fun themeName(t:WidgetTheme,fa:Boolean)=when(t){`|پذیرش اجرا نشد|آزمون دستگاه و ثبت رفتار واقعی|
|AC11|reduce motion/talkback/no tick spam|ویرایش|`feature/clock/ClockScreen.kt`|`L238 @Composable fun ClockScreen(fa:Boolean,onTimeTools:()->Unit,openWorld:Boolean=false,onEntr`|پذیرش اجرا نشد|دستگاه کوچک، بزرگ‌نمایی و خوانش صفحه|
|AC12|novice tests و hardware keyboard/Android accessibility scanner|باز|`core/designsystem/SafePages.kt`|`L31 @Composable fun sepidehSystemInsets(dialog:Boolean=false):WindowInsets {`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|

## UX23_INTEGRATION.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|IN01|route/extras/cold-warm/back/dirty|ویرایش|`MainActivity.kt`|`L139 var pendingAction by rememberSaveable{mutableStateOf<String?>(if(externalRoute(intent)==Cl`|پذیرش اجرا نشد|بازآزمایی بین‌بخشی در CI و دستگاه|
|IN02|cross-module S1–S8|ویرایش|`MainActivity.kt`|`L71 class MainActivity : ComponentActivity() {`|پذیرش اجرا نشد|بازآزمایی بین‌بخشی در CI و دستگاه|
|IN03|P01–37 mapping و no feature removed|ویرایش|`core/navigation/FeatureSearch.kt`|`L5 data class FeatureEntry(val id:String,val en:String,val fa:String,val enDetail:String,val `|FeatureSearchTest ✓|بازآزمایی بین‌بخشی در CI و دستگاه|
|IN04|data/schema/ID/manifest invariant|بررسی محلی|`core/database/ClockDatabase.kt`|`Room v8 · 25 entities`|گزارش آزمون|تکرار مستقل در CI|
|IN05|locale/theme/preview separation|ویرایش|`core/designsystem/ClockTheme.kt`|`L37 @Composable fun ClockTheme(theme:AppTheme,custom:CustomPalette?=null,content:@Composable (`|پذیرش اجرا نشد|بازآزمایی بین‌بخشی در CI و دستگاه|
|IN06|CI branch+emulator gate actual|بخشی|`.github/workflows/ci.yml`|`sepideh/v2.1.0-next`|گزارش آزمون|CI و شبیه‌ساز|
|IN07|performance baseline/after no new background|باز|`MainActivity.kt`|`L255 al origin=trail.substringAfterLast('/').takeIf{it.isNotBlank()}?.let{ClockRoute.restore(it`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|IN08|version/signing/offline release controls|ویرایش|`app/build.gradle.kts`|`versionCode = 25`|پذیرش اجرا نشد|بازآزمایی بین‌بخشی در CI و دستگاه|
|IN09|master+roadmap+handoff coherent and source discrepancies logged|ویرایش|`IMPLEMENTATION_REPORT.md`|`I0–I6`|پذیرش اجرا نشد|بازآزمایی بین‌بخشی در CI و دستگاه|

## UX24_ACCEPTANCE_RELEASE.fa

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|QA01|baseline evidence|بررسی محلی|`IMPLEMENTATION_REPORT.md`|`I0–I6`|گزارش آزمون|تکرار مستقل در CI|
|QA02|full cumulative tests/lint/build|بررسی محلی|`TEST_REPORT.md`|`Gradle`|گزارش آزمون|تکرار مستقل در CI|
|QA03|instrumentation/DB migration|باز|`core/database/ClockDatabase.kt`|`L29 RecordEntity::class, DataMigrationEntity::class,`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA04|physical alarm reliability|باز|`engine/alarm/RingService.kt`|`L31 vate lateinit var audio: AlarmAudio`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA05|upgrade both paths/cert/data|باز|`app/build.gradle.kts`|`versionCode = 25`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA06|widget/backup/QR/audio|باز|`feature/backup/BackupScreen.kt`|`L133 ists and QR, appearance, widget templates, calendar, tasks, habits, focus history, time to`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA07|usability targets و failure log|باز|`TEST_REPORT.md`|`Gradle`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA08|accessibility/locale/themes|باز|`TEST_REPORT.md`|`Gradle`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA09|performance baseline and no regression critical|باز|`TEST_REPORT.md`|`Gradle`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA10|known limitations accepted by owner and no P0/P1 open|باز|`IMPLEMENTATION_REPORT.md`|`I0–I6`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|QA11|verified signed artifact and hash|خارج از تحویل سورس|`app/build.gradle.kts`|`versionCode = 25`|اجرا نشد|فقط نزد مالک|
|QA12|explicit publication approval|خارج از تحویل سورس|`IMPLEMENTATION_REPORT.md`|`I0–I6`|اجرا نشد|فقط نزد مالک|

## سناریوهای مشترک

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|S1|ساخت alarm ساده از Today و ring locked، back draft/health/schedule|باز|`feature/alarms/AlarmScreen.kt`|`L60 internal fun alarmTime(a:AlarmSpec)=String.format(Locale.ROOT,"%02d:%02d",a.hour,a.minute)`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S2|smart/challenge/QR/music missing fallback و emergency و wake check|باز|`engine/alarm/RingActivity.kt`|`L138 ,prompting){if(prompting)ChallengeConfig()else ChallengeStore.forAlarm(this@RingActivity,s`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S3|task recurring→occurrence→habit/XP/report بدون duplicate و edit/delete|باز|`engine/planner/PlannerRepository.kt`|`L161 val recurring=db.plannerSchedule().rule(t.id)?.rule()?.repeat?.let{it!=EventRepeat.NONE}?:`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S4|focus→alarm preempt→resume/finish→habit/ledger/report|باز|`engine/focus/FocusRepository.kt`|`L23 data class FocusPage<T>(val items:List<T>,val total:Int,val offset:Int)`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S5|calendar date→prayer→dated alarm و time correction|باز|`feature/calendar/CalendarScreen.kt`|`L40 @Composable fun CalendarScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S6|widget gallery/template/install/edit/resize و private/active focus click|باز|`feature/widget/WidgetManagerActivity.kt`|`L27 class WidgetManagerActivity:ComponentActivity(){`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S7|backup encrypted→new device review/partial receipt→QR/relink/disabled alarms/health|باز|`feature/backup/BackupScreen.kt`|`L32 @Composable fun BackupScreen(fa:Boolean){`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|S8|upgrade 1.4.1/2.0 با owner cert، FA/EN/theme/IDs/guide/back/intent و بدون حذف.|باز|`app/build.gradle.kts`|`versionCode = 25`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|

## دروازه‌های تحویل

|شناسه|معیار یا موضوع ممیزی|وضعیت|فایل|شاهد یا محل بررسی|آزمون|باقی‌مانده|
|---|---|---|---|---|---|---|
|G0|design signoff و scope exceptions|باز|`IMPLEMENTATION_REPORT.md`|`I0–I6`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|G1|baseline actual tests و CI branch|بخشی|`.github/workflows/ci.yml`|`sepideh/v2.1.0-next`|گزارش آزمون|CI و شبیه‌ساز|
|G2|per slice tests و P coverage|بخشی|`TEST_REPORT.md`|`Gradle`|گزارش آزمون|CI و شبیه‌ساز|
|G3|cumulative unit/lint/build/emulator، no P0/P1|بخشی|`TEST_REPORT.md`|`Gradle`|گزارش آزمون|CI و شبیه‌ساز|
|G4|physical QA و 5 novice tests و upgrade، compare performance|باز|`TEST_REPORT.md`|`Gradle`|اجرا نشد|ثبت شواهد سناریو یا تأیید مسئول|
|G5|owner-local sign exact APK/verify cert/hash/no INTERNET/package/version|خارج از تحویل سورس|`app/build.gradle.kts`|`versionCode = 25`|اجرا نشد|فقط نزد مالک|
|G6|explicit release approval|خارج از تحویل سورس|`IMPLEMENTATION_REPORT.md`|`I0–I6`|اجرا نشد|فقط نزد مالک|
