package ir.clockapp.core.navigation

import java.util.Locale

data class FeatureEntry(val id:String,val en:String,val fa:String,val enDetail:String,val faDetail:String,
    val route:ClockRoute,val action:EntryAction?=null,val keywords:String=""){
    fun title(persian:Boolean)=if(persian)fa else en
    fun detail(persian:Boolean)=if(persian)faDetail else enDetail
}
object FeatureSearch {
    val entries=listOf(
        FeatureEntry("today","Today","امروز","Daily overview","خلاصه روز",ClockRoute.TODAY),
        FeatureEntry("new_alarm","New alarm","زنگ جدید","Open the alarm editor","ساخت بیدارباش",ClockRoute.ALARMS,EntryAction.NEW_ALARM,"add wake alarm ساعت زنگ هشدار"),
        FeatureEntry("alarms","Alarms","زنگ‌ها","Smart alarms, repeat, snooze","زنگ هوشمند، تکرار، تعویق",ClockRoute.ALARMS,keywords="smart wake deadline بیدارباش خواب"),
        FeatureEntry("profiles","Alarm profiles","پروفایل‌های زنگ","Groups and routines","گروه‌بندی و الگوهای بیدارباش",ClockRoute.PROFILES),
        FeatureEntry("clock","Clock","ساعت","Display and clock appearance","نمایش و ظاهر ساعت",ClockRoute.CLOCK,keywords="flip analog desk رومیزی عقربه"),
        FeatureEntry("world","World clock","ساعت جهانی","Cities and time conversion","شهرها و تبدیل زمان",ClockRoute.CLOCK,EntryAction.WORLD_CLOCK,"timezone time zone DST اختلاف ساعت"),
        FeatureEntry("focus","Focus studio","مرکز تمرکز","Pomodoro, deep focus, flow and session reports","پومودورو، تمرکز عمیق، تمرکز آزاد و گزارش جلسات",ClockRoute.FOCUS,EntryAction.FOCUS,"study concentration productivity focus پومودورو مطالعه تمرکز"),
        FeatureEntry("timer","Timer","تایمر","Countdown and presets","شمارش معکوس و تایمرهای پرکاربرد",ClockRoute.TIME_TOOLS,EntryAction.TIMER),
        FeatureEntry("countdown","Event countdowns","شمارش معکوس رویداد","Important dates","موعدهای مهم",ClockRoute.TIME_TOOLS,EntryAction.COUNTDOWNS,"deadline countdown bedtime sleep reminder شمارش معکوس موعد تولد خواب"),
        FeatureEntry("stopwatch","Stopwatch","کرنومتر","Laps and saved sessions","دورها و آرشیو جلسات",ClockRoute.TIME_TOOLS,EntryAction.STOPWATCH,"stop watch زمان سنج"),
        FeatureEntry("calendar","Calendar & plans","تقویم و برنامه‌ها","Day, month, year and events","روز، ماه، سال و رویدادها",ClockRoute.CALENDAR,keywords="planner agenda شمسی میلادی مناسبت تعطیلات"),
        FeatureEntry("habit_goals","Habits & goals","عادت‌ها و اهداف","Track count or time goals in Plans","ثبت هدف تعدادی یا زمانی در برنامه‌ها",ClockRoute.CALENDAR,EntryAction.HABITS,"habit goal routine عادت هدف مطالعه ورزش"),
        FeatureEntry("task","New task","کار جدید","Create a task or checklist","ساخت کار یا چک‌لیست",ClockRoute.CALENDAR,EntryAction.NEW_TASK,"todo project list checklist deadline کار پروژه فهرست وظیفه"),
        FeatureEntry("event","New event","رویداد جدید","Open today's event editor","ساخت رویداد برای امروز",ClockRoute.CALENDAR,EntryAction.NEW_EVENT,"add reminder event یادآوری جلسه تولد"),
        FeatureEntry("prayer","Prayer times","اوقات شرعی","Prayer schedule and reminders","وقت نماز و یادآوری",ClockRoute.PRAYER,keywords="اذان نماز افطار سحر صوت پخش کامل اذان adhan prayer audio"),
        FeatureEntry("widgets","My widgets","ویجت‌های من","Add or edit home-screen widgets","افزودن و ویرایش ابزارک",ClockRoute.CLOCK,EntryAction.WIDGETS,"widget ابزارک ویدجت"),
        FeatureEntry("music","Music","موسیقی","Sounds, playlists and clips","صدا، پلی‌لیست و برش آهنگ",ClockRoute.MUSIC,keywords="sound song volume آهنگ"),
        FeatureEntry("challenge","Challenges","چالش‌ها","Math, memory, steps, typing, QR","ریاضی، حافظه، قدم، تایپ، QR",ClockRoute.CHALLENGES,keywords="puzzle barcode کد کیو آر"),
        FeatureEntry("missions","My progress","پیشرفت من","Optional daily, weekly and monthly goals","هدف‌های اختیاری روزانه، هفتگی و ماهانه",ClockRoute.MISSIONS,keywords="missions مأموریت‌ها progress rewards challenge xp medals achievements level streak records ماموریت مأموریت پیشرفت امتیاز مدال دستاورد سطح استمرار رکورد"),
        FeatureEntry("history","Reports & history","آمار و گزارش‌ها","Wake-up history and activity trends","تاریخچه بیدارباش و روند فعالیت",ClockRoute.INSIGHTS,keywords="insights report statistics analytics wake history گزارش آمار تاریخچه بیدارباش روند تمرکز عادت"),
        FeatureEntry("settings","Settings","تنظیمات","Preferences, date and Iran time","تنظیمات و اصلاح ساعت ایران",ClockRoute.SETTINGS,keywords="timezone ساعت تابستانی اصلاح زمان ایران"),
        FeatureEntry("appearance","Appearance & language","ظاهر و زبان","Themes, palettes and language","پوسته، رنگ و زبان",ClockRoute.APPEARANCE,keywords="dark light theme فارسی انگلیسی"),
        FeatureEntry("ring","Alarm screen","ظاهر بیدارباش","Ring background and buttons","پس‌زمینه و دکمه‌های زنگ",ClockRoute.RING_APPEARANCE),
        FeatureEntry("behavior","Alarm behavior","رفتار زنگ","Volume buttons, QR and lock screen","دکمه صدا، QR و صفحه قفل",ClockRoute.ALARM_BEHAVIOR),
        FeatureEntry("health","Alarm health","سلامت زنگ","Permissions, battery, exact alarms","مجوزها، باتری و زنگ دقیق",ClockRoute.PERMISSIONS,keywords="permission notification battery مجوز اعلان"),
        FeatureEntry("backup","Backup & restore","پشتیبان‌گیری و بازیابی","Local export and import","خروجی و ورود اطلاعات",ClockRoute.BACKUP,keywords="backup restore encrypted password انتقال بکاپ پشتیبان رمزگذاری رمز عبور"),
        FeatureEntry("bedtime","Bedtime reminder","یادآوری خواب","Daily notification","اعلان روزانه",ClockRoute.TIME_TOOLS,keywords="sleep شب"),
        FeatureEntry("guide","Sepideh guide","راهنمای سپیده","Search topics or resume the tour","جست‌وجو یا ادامه آموزش",ClockRoute.SETTINGS,keywords="help tour آموزش راهنما"),
        FeatureEntry("ics","Calendar files","فایل تقویم","Import and export ICS","ورود و خروج ICS",ClockRoute.CALENDAR,keywords="ics انتقال تقویم"),
        FeatureEntry("tasks","Tasks","کارها","Browse tasks and projects","کارها و پروژه‌ها",ClockRoute.CALENDAR,keywords="todo فهرست"),
        FeatureEntry("about","About Sepideh","درباره سپیده","Version and privacy","نسخه و حریم خصوصی",ClockRoute.ABOUT)
    )
    fun normalize(s:String):String=s.lowercase(Locale.ROOT)
        .replace('ي','ی').replace('ى','ی').replace('ك','ک')
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"),"")
        .map{c->if(c in '۰'..'۹')('0'+(c-'۰')) else if(c in '٠'..'٩')('0'+(c-'٠')) else c}.joinToString("")
        .replace(Regex("[\\p{P}\\p{Z}\\s\\u200c\\u200d]+")," ").trim()
    fun find(query:String,persian:Boolean):List<FeatureEntry>{
        val q=normalize(query)
        if(q.isEmpty())return entries.filter{it.id in setOf("new_alarm","event","timer","focus","widgets","health")}
        val tokens=q.split(' ')
        return entries.mapNotNull{e->
            val title=normalize(e.title(persian));val all=normalize("${e.en} ${e.fa} ${e.enDetail} ${e.faDetail} ${e.keywords}")
            if(!tokens.all{all.contains(it)})null else e to (when{title==q->0;title.startsWith(q)->1;title.contains(q)->2;tokens.all{title.contains(it)}->3;else->4})
        }.sortedBy{it.second}.map{it.first}
    }
}
