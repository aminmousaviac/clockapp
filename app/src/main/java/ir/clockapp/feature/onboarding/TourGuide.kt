package ir.clockapp.feature.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.*
import ir.clockapp.feature.challenges.ChallengeFullPage

internal data class GuideCopy(val title:String,val path:String,val description:String)
internal fun guideCopy(topic:GuideTopic,fa:Boolean):GuideCopy{
    fun t(en:String,ps:String)=local(fa,en,ps)
    return when(topic){
        GuideTopic.ALARMS->GuideCopy(t("Alarms","زنگ‌ها"),t("Alarms → Add alarm","زنگ‌ها ← افزودن زنگ"),t("A regular alarm needs a time. Repeat days, name and sound are optional. The switch beside each saved alarm controls whether it rings. Its menu includes copying, skipping tomorrow when applicable, and deleting.","برای یک زنگ معمولی، تعیین ساعت کافی است. تکرار، نام و صدا اختیاری‌اند. کلید کنار هر زنگ وضعیت فعال بودن آن را نشان می‌دهد. منوی همان زنگ برای کپی، رد زنگ فردا در صورت امکان و حذف است."))
        GuideTopic.SMART->GuideCopy(t("Smart wake-up","بیدارباش هوشمند"),t("Alarms → Add or edit alarm → Wake-up goal / Wake checks / Schedule","زنگ‌ها ← افزودن یا ویرایش ← هدف بیدارباش / بررسی بیداری / زمان‌بندی"),t("Smart wake-up distributes alarms around a target time. The editor shows the proposed schedule. Open Wake checks or Schedule directly for verification, holiday rules, prayer-relative repeating alarms and temporary pauses.","بیدارباش هوشمند چند زنگ را در بازه‌ای نزدیک ساعت هدف تنظیم می‌کند. پیش‌نمایش، زمان‌بندی پیشنهادی را نشان می‌دهد. بررسی مجدد بیداری و زمان‌بندی مستقیماً در ویرایش زنگ در دسترس‌اند؛ قواعد تعطیلات، زنگ وابسته به اوقات شرعی و توقف موقت را همان‌جا تنظیم کن."))
        GuideTopic.CHALLENGES->GuideCopy(t("Challenges","چالش‌ها"),t("Alarms → Challenges; alarm editor → Challenge","زنگ‌ها ← چالش‌ها؛ ویرایش زنگ ← چالش"),t("Math, memory, puzzles, steps, typing and QR are available. Practice never rings or changes an alarm. Saved sets can be reused. QR codes become available after a matching activation scan; camera or motion permission is needed for applicable tasks.","ریاضی، حافظه، پازل، قدم‌زدن، تایپ و QR در دسترس‌اند. تمرین، زنگی تنظیم یا قطع نمی‌کند. مجموعه‌های ذخیره‌شده قابل استفاده مجددند. کد QR پس از اسکن فعال‌سازی قابل انتخاب است؛ چالش‌های مربوط به دوربین یا حرکت به مجوز آن نیاز دارند."))
        GuideTopic.MUSIC->GuideCopy(t("Music","موسیقی"),t("More → Music; alarm editor → Alarm sound","بیشتر ← موسیقی؛ ویرایش زنگ ← صدای زنگ"),t("A playlist uses audio stored on the phone. Playback order and clip ranges are optional. The preview plays a sample; file checks help repair missing tracks. Alarms use a fallback sound when assigned media is unavailable.","پلی‌لیست از آهنگ‌های روی گوشی ساخته می‌شود. ترتیب پخش و بازه آهنگ اختیاری‌اند. پخش نمونه برای شنیدن صداست و بررسی فایل‌ها به جایگزینی آهنگ ناموجود کمک می‌کند. در صورت نبود فایل، زنگ از صدای جایگزین استفاده می‌کند."))
        GuideTopic.CLOCK_WIDGET->GuideCopy(t("Clock & widgets","ساعت و ویجت‌ها"),t("Clock → Personalize / My widgets","ساعت ← شخصی‌سازی / ویجت‌های من"),t("The clock supports digital, flip and analog faces. The widget manager covers clock, prayer and calendar widgets; each installed widget has its own appearance and options. Adding and removing widgets is controlled by the phone's launcher.","ساعت با نمایش دیجیتال، ورقه‌ای و عقربه‌ای در دسترس است. مرکز ویجت‌ها شامل ساعت، اوقات شرعی و تقویم است؛ هر ویجت نصب‌شده تنظیمات و ظاهر خودش را دارد. افزودن و حذف ویجت به امکانات صفحه اصلی گوشی بستگی دارد."))
        GuideTopic.TIME_TOOLS->GuideCopy(t("Time tools","ابزارهای زمان"),t("Clock → Timer & stopwatch / World clock","ساعت ← تایمر و کرنومتر / ساعت جهانی"),t("Several timers can run independently. Common durations can be saved. The stopwatch records laps and saved sessions. World clock displays other cities and converts time between zones.","چند تایمر می‌توانند مستقل از هم اجرا شوند و زمان‌های پرکاربرد قابل ذخیره‌اند. کرنومتر زمان دورها و جلسات ذخیره‌شده را نگه می‌دارد. ساعت جهانی، زمان شهرهای دیگر و تبدیل ساعت میان مناطق زمانی را نشان می‌دهد."))
        GuideTopic.CALENDAR->GuideCopy(t("Calendar & events","تقویم و رویدادها"),t("Plans","برنامه‌ها"),t("Plans includes tasks, projects, checklists, date filters, and count/time habits with optional rest days. The calendar has day, week, month, year and agenda views. A selected date shows personal events, occasions and planned alarms. Events support recurring dates and optional reminders. Published holiday coverage is indicated in calendar options.","برنامه‌ها شامل کارها، پروژه‌ها، چک‌لیست، فیلترهای زمانی و عادت‌های تعدادی یا زمانی با روز استراحت است. تقویم نماهای روز، هفته، ماه، سال و دستور کار دارد. تاریخ انتخاب‌شده، رویدادها، مناسبت‌ها و زنگ‌های آن روز را نشان می‌دهد. رویدادها می‌توانند تکرار و یادآوری داشته باشند. پوشش تعطیلات منتشرشده در گزینه‌های تقویم مشخص است."))
        GuideTopic.PRAYER->GuideCopy(t("Prayer times","اوقات شرعی"),t("More → Prayer times","بیشتر ← اوقات شرعی"),t("Prayer times are calculated offline for the selected city and method. The timetable and reminders are separate options. Estimated or unavailable times are marked; calculations may differ from local published times.","اوقات شرعی بر اساس شهر و روش انتخاب‌شده، آفلاین محاسبه می‌شوند. جدول اوقات و یادآوری‌ها گزینه‌های جداگانه‌اند. زمان‌های برآوردی یا ناموجود مشخص می‌شوند و ممکن است محاسبات با اوقات منتشرشده محلی تفاوت داشته باشند."))
        GuideTopic.PERSONALIZE->GuideCopy(t("Appearance & behavior","ظاهر و رفتار زنگ"),t("More → Settings","بیشتر ← تنظیمات"),t("App language and theme are separate from the alarm screen. Alarm appearance can apply to all alarms, a profile or an individual alarm. Alarm behavior includes QR quiet time, volume keys and lock-screen recovery.","زبان و پوسته برنامه مستقل از ظاهر بیدارباش‌اند. ظاهر بیدارباش می‌تواند برای همه زنگ‌ها، یک پروفایل یا یک زنگ اختصاصی باشد. رفتار زنگ شامل فرصت بی‌صدای QR، دکمه‌های صدا و بازیابی صفحه قفل است."))
        GuideTopic.HEALTH->GuideCopy(t("Alarm health","سلامت زنگ"),t("More → Settings → Alarm health","بیشتر ← تنظیمات ← سلامت زنگ"),t("Exact alarm, notification and full-screen permissions affect alarm delivery. Battery restrictions may also interfere. The test alarm checks actual behavior on this phone; diagnostics alone cannot guarantee ringing.","مجوز زنگ دقیق، اعلان و نمایش تمام‌صفحه بر اجرای زنگ اثر دارند. محدودیت باتری نیز ممکن است مانع شود. زنگ آزمایشی برای بررسی رفتار واقعی گوشی است؛ عیب‌یابی به‌تنهایی تضمین پخش زنگ نیست."))
        GuideTopic.BACKUP->GuideCopy(t("Backup & restore","پشتیبان‌گیری و بازیابی"),t("More → Settings → Backup & restore","بیشتر ← تنظیمات ← پشتیبان‌گیری و بازیابی"),t("Backup files are local and can be password protected. Choose the data to include, including supported history. Restore is selective; imported alarms are disabled and QR codes need activation again. Audio files themselves are not included.","فایل پشتیبان محلی است و می‌تواند با رمز محافظت شود. اطلاعات مورد نیاز، از جمله تاریخچه قابل انتقال را انتخاب کن. بازیابی انتخابی است؛ زنگ‌های واردشده غیرفعال‌اند و QR به فعال‌سازی مجدد نیاز دارد. خود فایل‌های صوتی منتقل نمی‌شوند."))
        GuideTopic.HISTORY->GuideCopy(t("Wake-up history","تاریخچه بیدارباش"),t("More → Reports → Wake details","بیشتر ← گزارش‌ها ← جزئیات بیدارباش"),t("History summarizes recorded confirmations, timing, music and challenges. It is not a measurement of sleep. Filters and CSV export are available; suggestions never change alarms automatically.","تاریخچه، تأییدهای ثبت‌شده، زمان‌بندی، موسیقی و چالش‌ها را خلاصه می‌کند؛ اندازه‌گیری خواب نیست. فیلتر و خروجی CSV در دسترس‌اند و پیشنهادها خودکار زنگ‌ها را تغییر نمی‌دهند."))
    }
}
/** Match both Persian and Arabic keyboard variants, including half-spaces. */
private fun guideSearchKey(s:String)=s.trim().replace('ي','ی').replace('ك','ک').replace('\u200c',' ').replace(Regex("\\s+")," ")
internal fun guideMatches(copy:GuideCopy,query:String):Boolean{
    val q=guideSearchKey(query)
    return q.isBlank()||listOf(copy.title,copy.path,copy.description).any{guideSearchKey(it).contains(q,ignoreCase=true)}
}
@Composable fun AppGuide(fa:Boolean,onClose:()->Unit,onOpen:(ClockRoute)->Unit,resume:SpotlightStep?=null,onTour:(Boolean)->Unit={}){
    var query by rememberSaveable{mutableStateOf("")}
    val topics=GuideTopic.entries.map{it to guideCopy(it,fa)}.filter{(_,copy)->guideMatches(copy,query)}
    ChallengeFullPage(local(fa,"Sepideh guide","راهنمای سپیده"),fa,onClose){
        ScrollActionPage(Modifier.weight(1f),actions={
            NeoOutlinedButton(onClick=onClose,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Close guide","بستن راهنما"))}
        }){
            TaskPanel(local(fa,"Guided tour","راهنمای شناور"),local(fa,"Explore seven real screens without changing data.","هفت صفحه واقعی را بدون تغییر اطلاعات ببین.")){
                NeoButton(onClick={onTour(false)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                    Text(if(resume==null)local(fa,"Start tour","شروع راهنمای شناور")else local(fa,"Continue from step ${resume.number}","ادامه از مرحله ${resume.number}"))
                }
                if(resume!=null)NeoOutlinedButton(onClick={onTour(true)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Start again","شروع از ابتدا"))}
            }
            SectionHeading(local(fa,"Reference guide","راهنمای متنی"))
            Text(local(fa,"Explore any topic. No tasks to complete and no settings are changed by the guide.","راهنما برای آشنایی با امکانات سپیده است؛ مرحله اجباری ندارد و تنظیمات را تغییر نمی‌دهد."),style=MaterialTheme.typography.bodyMedium)
            OutlinedTextField(query,{query=it.take(100)},singleLine=true,label={Text(local(fa,"Search guide","جست‌وجو در راهنما"))},modifier=Modifier.fillMaxWidth())
            if(topics.isEmpty())Text(local(fa,"No matching topics.","موضوعی پیدا نشد."))
            topics.forEach{(topic,copy)->key(topic.name){
                DisclosureSection(copy.title,copy.path,initiallyOpen=query.isNotBlank()){
                    Text(copy.description,style=MaterialTheme.typography.bodyMedium)
                    TextButton(onClick={onOpen(topic.route)},modifier=Modifier.heightIn(min=48.dp)){Text(local(fa,"Open section","رفتن به این بخش"))}
                }
                HorizontalDivider()
            }}
        }
    }
}
@Composable fun GuideOffer(fa:Boolean,onOpen:()->Unit,onDismiss:()->Unit){
    AlertDialog(onDismissRequest=onDismiss,title={Text(local(fa,"Welcome to Sepideh","به سپیده خوش آمدی"))},
        text={Text(local(fa,"Take an optional visual tour of the real app. Skip anytime or reopen the guide in Settings.","با یک راهنمای اختیاری، صفحه‌های واقعی برنامه را ببین. هر زمان می‌توانی رد کنی یا از تنظیمات دوباره باز کنی."))},
        confirmButton={TextButton(onClick=onOpen){Text(local(fa,"Start tour","شروع راهنمای شناور"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(local(fa,"Not now","فعلاً نه"))}})
}
@Composable fun ReleaseGuide(fa:Boolean,version:String,onTour:()->Unit,onDismiss:()->Unit){
    AlertDialog(onDismissRequest=onDismiss,title={Text(local(fa,"What's new in Sepideh $version","تازه‌های سپیده $version"))},
        text={Column(Modifier.heightIn(max=320.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            val items=if(version.startsWith("2.1"))listOf(
                local(fa,"Choose Quiet Dawn in Appearance.","پوسته سپیده آرام را در ظاهر انتخاب کن."),
                local(fa,"Find tasks, calendar files and bedtime reminders in search.","کارها، فایل تقویم و یادآوری خواب را در جست‌وجو پیدا کن."),
                local(fa,"Review medals and records separately in My progress.","مدال‌ها و رکوردها را جداگانه در پیشرفت من ببین."),
                local(fa,"Review selected data before restoring a backup.","قبل از بازیابی، داده‌های انتخابی را بازبینی کن.")
            )else if(version.startsWith("2.0"))listOf(
                local(fa,"A simpler Today overview with customizable shortcuts and essential alarm health guidance.","صفحه امروز با خلاصه ساده‌تر، میانبرهای قابل شخصی‌سازی و راهنمای سلامت زنگ."),
                local(fa,"Tasks, projects, checklists, recurring plans, habits and personal calendar.","کارها، پروژه‌ها، چک‌لیست، برنامه‌های تکرارشونده، عادت‌ها و تقویم شخصی."),
                local(fa,"Focus studio with Pomodoro, flexible sessions, presets and session history.","مرکز تمرکز با پومودورو، جلسات انعطاف‌پذیر، الگوها و تاریخچه تمرکز."),
                local(fa,"New widget layouts and planner, habit, countdown and focus widgets.","چیدمان‌های جدید ویجت و ویجت‌های برنامه‌ریز، عادت، شمارش معکوس و تمرکز."),
                local(fa,"Optional missions, medals and activity reports; no penalties for resting.","مأموریت‌ها، مدال‌ها و گزارش فعالیت اختیاری؛ بدون جریمه برای استراحت."),
                local(fa,"Local adhan, bedtime reminders and event countdowns.","پخش محلی اذان، یادآوری خواب و شمارش معکوس رویدادها."),
                local(fa,"Password-protected portable backups and selective restore. Existing alarms remain local.","پشتیبان قابل انتقال با رمز عبور و بازیابی انتخابی؛ زنگ‌های موجود محلی باقی می‌مانند.")
            )else if(version.startsWith("1.4"))listOf(
                local(fa,"Four main tabs and simpler alarm and playlist editors.","چهار بخش اصلی و ساخت ساده‌تر زنگ و پلی‌لیست."),
                local(fa,"Personal calendar events, recurring schedules and dated alarms.","رویدادهای شخصی، برنامه‌های تکرارشونده و زنگ تاریخ‌دار."),
                local(fa,"Independent clock, prayer and calendar widgets in one manager.","مدیریت یکپارچه ویجت‌های ساعت، اوقات شرعی و تقویم با تنظیمات مستقل."),
                local(fa,"Multiple timers, stopwatch archives and world-time conversion.","چند تایمر مستقل، آرشیو کرنومتر و تبدیل ساعت جهانی."),
                local(fa,"Expanded prayer timetable, custom colors and alarm screen options.","جدول اوقات شرعی، رنگ‌های اختصاصی و تنظیمات بیشتر ظاهر بیدارباش."),
                local(fa,"Selective backup, file repair, wake history and local diagnostics.","بازیابی انتخابی، اصلاح فایل‌های موسیقی، تاریخچه بیدارباش و عیب‌یابی محلی.")
            )else listOf(local(fa,"Clock, alarms, challenges and settings are described in the guide.","ساعت، زنگ‌ها، چالش‌ها و تنظیمات در راهنمای سپیده توضیح داده شده‌اند."))
            items.forEach{Text("• "+it,style=MaterialTheme.typography.bodyMedium)}
        }},
        confirmButton={TextButton(onClick=onTour){Text(local(fa,"Start tour","شروع راهنمای شناور"))}},
        dismissButton={TextButton(onClick=onDismiss){Text(local(fa,"Close","بستن"))}})
}
