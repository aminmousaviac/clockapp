package ir.clockapp

import android.Manifest
import android.app.NotificationManager
import android.provider.Settings
import ir.clockapp.engine.alarm.RingService
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import android.media.AudioManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.*
import ir.clockapp.feature.onboarding.*
import ir.clockapp.core.model.*
import ir.clockapp.core.permissions.*
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.feature.alarms.AlarmScreen
import ir.clockapp.feature.profiles.ProfileScreen
import ir.clockapp.feature.challenges.ChallengeTools
import ir.clockapp.feature.clock.ClockScreen
import ir.clockapp.feature.prayer.PrayerScreen
import ir.clockapp.feature.calendar.CalendarScreen
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.prayer.PrayerStore
import ir.clockapp.feature.widget.PrayerWidgetProvider
import ir.clockapp.feature.tools.TimeTools
import ir.clockapp.feature.insights.InsightsScreen
import ir.clockapp.feature.backup.BackupScreen
import ir.clockapp.feature.music.MusicScreen
import ir.clockapp.feature.music.MusicDraftModel
import androidx.lifecycle.ViewModelProvider
import ir.clockapp.engine.music.MusicPreviewGate
import ir.clockapp.feature.settings.AppearanceScreen
import ir.clockapp.feature.settings.GeneralSettingsScreen
import ir.clockapp.feature.settings.AlarmBehaviorScreen
import ir.clockapp.feature.ring.RingAppearanceScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var health by mutableStateOf(AlarmHealth(false,false,false,false))
    private var clockRequest by mutableIntStateOf(0)
    private var prayerRequest by mutableIntStateOf(0)
    private var calendarRequest by mutableIntStateOf(0)
    private var healthRefresh by mutableIntStateOf(0)
    override fun onResume(){
        super.onResume()
        refreshHealth()
    }
    private fun refreshHealth(){
        health=AlarmHealthCheck.read(this)
        healthRefresh++
        runCatching { AlarmEngine.reconcile(this) }.onFailure{android.util.Log.w("SepidehHealth","Alarm reconcile failed",it)}
        runCatching { PrayerReminderScheduler.reschedule(this) }.onFailure{android.util.Log.w("SepidehHealth","Prayer scheduling failed",it)}
        runCatching { PrayerWidgetProvider.refreshAll(this) }.onFailure{android.util.Log.w("SepidehHealth","Prayer widget refresh failed",it)}
        runCatching { ir.clockapp.engine.calendar.PlannerReminderScheduler.refresh(this) }.onFailure{android.util.Log.w("SepidehHealth","Calendar scheduling failed",it)}
        runCatching { ir.clockapp.feature.widget.CalendarWidgetProvider.refreshAll(this) }.onFailure{android.util.Log.w("SepidehHealth","Calendar widget refresh failed",it)}
    }
    override fun onStop(){MusicPreviewGate.stop();super.onStop()}
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent);setIntent(intent)
        if(intent.getBooleanExtra("open_clock",false))clockRequest++
        if(intent.getBooleanExtra("open_prayer",false))prayerRequest++
        if(intent.getBooleanExtra("open_calendar",false))calendarRequest++
    }
    private fun openSetting(intent:Intent){
        try{startActivity(intent)}catch(_:Exception){
            try{startActivity(AlarmHealthCheck.appIntent(this))}
            catch(_:Exception){Toast.makeText(this,"Open Android Settings manually",Toast.LENGTH_LONG).show()}
        }
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RingService.ensureChannels(this)
        val store=(application as ClockApplication).settings
        val musicDraft=ViewModelProvider(this)[MusicDraftModel::class.java]
        setContent{
            val settings by store.values.collectAsState(initial=AppSettings())
            val tourStatus by store.tourStatus.collectAsState(initial=null as TourStatus?)
            val custom by store.customPalette.collectAsState(initial=null)
            val scope=rememberCoroutineScope()
            val fa=settings.language==AppLanguage.FA
            var routeName by rememberSaveable{mutableStateOf(if(intent.getBooleanExtra("open_calendar",false))ClockRoute.CALENDAR.name else if(intent.getBooleanExtra("open_prayer",false))ClockRoute.PRAYER.name else if(intent.getBooleanExtra("open_clock",false))ClockRoute.CLOCK.name else ClockRoute.ALARMS.name)}
            var calendarDate by rememberSaveable{mutableStateOf(intent.getStringExtra("calendar_date"))}
            var prayerDate by rememberSaveable{mutableStateOf<String?>(null)}
            var permissionOrigin by rememberSaveable{mutableStateOf(ClockRoute.SETTINGS.name)}
            var settingsOrigin by rememberSaveable{mutableStateOf(ClockRoute.MORE.name)}
            var aboutOrigin by rememberSaveable{mutableStateOf(ClockRoute.SETTINGS.name)}
            val route=runCatching{ClockRoute.valueOf(routeName)}.getOrDefault(ClockRoute.ALARMS)
            fun go(r:ClockRoute){routeName=r.name}
            var tourIndex by rememberSaveable{mutableIntStateOf(-1)}
            var tourOrigin by rememberSaveable{mutableStateOf(ClockRoute.ALARMS.name)}
            var releaseOpen by rememberSaveable{mutableStateOf(false)}
            var offerHandled by rememberSaveable{mutableStateOf(false)}
            val step=TourPolicy.step(tourIndex)
            fun startTour(){
                tourOrigin=route.name;releaseOpen=false;tourIndex=0;go(TourStep.ALARM.route)
            }
            fun endTour(){
                tourIndex=-1
                go(runCatching{ClockRoute.valueOf(tourOrigin)}.getOrDefault(ClockRoute.ALARMS))
                scope.launch{
                    runCatching{store.completeTour(BuildConfig.VERSION_CODE)}.onFailure{
                        Toast.makeText(this@MainActivity,local(fa,"Could not save guide status","ذخیره وضعیت راهنما ناموفق بود"),Toast.LENGTH_SHORT).show()
                    }
                }
            }
            fun changeStep(delta:Int){
                val next=TourPolicy.step(tourIndex+delta)
                if(next==null){if(delta>0)endTour()}else{tourIndex=next.ordinal;go(next.route)}
            }
            LaunchedEffect(settings.setupSeen,tourStatus){
                val status=tourStatus?:return@LaunchedEffect
                if(!offerHandled&&step==null){
                    when(TourPolicy.offer(status.setupSeen,status,BuildConfig.VERSION_CODE)){
                        TourOffer.FIRST->{offerHandled=true;startTour()}
                        TourOffer.UPDATE->{offerHandled=true;releaseOpen=true}
                        TourOffer.NONE->Unit
                    }
                }
            }
            fun dismissRelease(){
                releaseOpen=false
                scope.launch{
                    runCatching{store.acknowledgeRelease(BuildConfig.VERSION_CODE)}.onFailure{
                        Toast.makeText(this@MainActivity,local(fa,"Could not save update status","ذخیره وضعیت معرفی نسخه ناموفق بود"),Toast.LENGTH_SHORT).show()
                    }
                }
            }
            fun back(){
                go(if(route==ClockRoute.PERMISSIONS)runCatching{ClockRoute.valueOf(permissionOrigin)}.getOrDefault(ClockRoute.SETTINGS)
                    else if(route==ClockRoute.SETTINGS)runCatching{ClockRoute.valueOf(settingsOrigin)}.getOrDefault(ClockRoute.MORE)
                    else if(route==ClockRoute.ABOUT)runCatching{ClockRoute.valueOf(aboutOrigin)}.getOrDefault(ClockRoute.SETTINGS)
                    else route.parent?:ClockRoute.ALARMS)
            }
            fun openPreferences(from:ClockRoute){settingsOrigin=from.name;go(ClockRoute.SETTINGS)}
            fun permissions(from:ClockRoute){permissionOrigin=from.name;go(ClockRoute.PERMISSIONS)}
            LaunchedEffect(clockRequest){if(clockRequest>0)go(ClockRoute.CLOCK)}
            LaunchedEffect(prayerRequest){if(prayerRequest>0){prayerDate=null;go(ClockRoute.PRAYER)}}
            LaunchedEffect(calendarRequest){if(calendarRequest>0){calendarDate=intent.getStringExtra("calendar_date");go(ClockRoute.CALENDAR)}}
            LaunchedEffect(fa,settings.setupSeen){if(settings.setupSeen&&PrayerStore.language(this@MainActivity,fa)){PrayerWidgetProvider.refreshAll(this@MainActivity);ir.clockapp.feature.widget.CalendarWidgetProvider.refreshAll(this@MainActivity)}}
            val notifications=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){refreshHealth()}
            val requestNotification={
                if(Build.VERSION.SDK_INT>=33&&!health.notifications&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                else openSetting(AlarmHealthCheck.notificationIntent(this@MainActivity))
            }
            ClockTheme(settings.theme,custom){
                CompositionLocalProvider(LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    val setup=!settings.setupSeen
                    val musicEditing=!setup&&route==ClockRoute.MUSIC&&musicDraft.editing
                    val holder=rememberSaveableStateHolder()
                    BackHandler(enabled=!setup&&route!=ClockRoute.ALARMS){back()}
                    if(!setup&&releaseOpen&&step==null)ReleaseGuide(fa,BuildConfig.VERSION_NAME,onTour={startTour()},onDismiss={dismissRelease()})
                    TourScope(step?.takeIf{it.route==route},fa){
                    Scaffold(
                        containerColor=MaterialTheme.colorScheme.background,
                        contentWindowInsets=sepidehSystemInsets(),
                        topBar={
                            if(musicEditing)Spacer(Modifier.windowInsetsPadding(sepidehSystemInsets().only(WindowInsetsSides.Top)))else Surface(color=MaterialTheme.colorScheme.background){
                                Row(Modifier.fillMaxWidth().windowInsetsPadding(sepidehSystemInsets().only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal)).padding(horizontal=16.dp,vertical=8.dp),
                                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                    if(!setup&&route.parent!=null)IconButton(onClick={back()}){
                                        Icon(Icons.Default.ArrowBack,contentDescription=local(fa,"Back","بازگشت"),
                                            modifier=if(fa)Modifier.rtlMirror()else Modifier)
                                    }
                                    if(setup||route in ClockRoute.tabs)Image(painterResource(R.drawable.sepideh_logo),contentDescription=null,modifier=Modifier.size(42.dp).clip(MaterialTheme.shapes.medium))
                                    Column(Modifier.weight(1f)){
                                        Text(if(setup)"سپیده | Sepideh" else routeTitle(route,fa),style=MaterialTheme.typography.titleLarge)
                                        if(!setup&&route in ClockRoute.tabs)Text("سپیده | Sepideh",style=MaterialTheme.typography.labelSmall,
                                            color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if(!setup&&route in ClockRoute.tabs)IconButton(onClick={openPreferences(route)}){
                                        Icon(Icons.Default.Settings,contentDescription=local(fa,"Settings","تنظیمات"))
                                    }
                                }
                            }
                        },
                        bottomBar={
                            Column{
                            if(!setup&&step!=null)TourCoach(fa,step,route==step.route,{go(step.route)},{changeStep(-1)},{changeStep(1)},{endTour()})
                            if(!setup&&!musicEditing)NavigationBar(containerColor=MaterialTheme.colorScheme.surface,windowInsets=sepidehSystemInsets().only(WindowInsetsSides.Bottom+WindowInsetsSides.Horizontal)){
                                ClockRoute.tabs.forEach{tab->
                                    NavigationBarItem(selected=route.tab==tab,onClick={go(tab)},
                                        icon={Icon(when(tab){ClockRoute.ALARMS->Icons.Default.Notifications;ClockRoute.CLOCK->Icons.Default.DateRange;ClockRoute.MUSIC->Icons.Default.PlayArrow;else->Icons.Default.MoreVert},contentDescription=null)},
                                        label={Text(routeTitle(tab,fa),maxLines=1)})
                                }
                            }
                            if(!setup&&musicEditing&&step!=null)Spacer(Modifier.windowInsetsPadding(sepidehSystemInsets().only(WindowInsetsSides.Bottom)))
                            }
                        }
                    ){padding->
                        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).sepidehSafeContent(),contentAlignment=Alignment.TopCenter){
                            holder.SaveableStateProvider(if(setup)"setup" else route.name){
                                val scroll=rememberScrollState()
                                val base=Modifier.widthIn(max=ClockSpacing.contentMax).fillMaxWidth().fillMaxHeight()
                                Column((if(!setup&&route==ClockRoute.MUSIC)base else base.verticalScroll(scroll)).padding(horizontal=16.dp,vertical=12.dp),
                                    verticalArrangement=Arrangement.spacedBy(if(route==ClockRoute.MUSIC)8.dp else 16.dp)){
                                    if(setup){
                                        SectionHeading(local(fa,"Make mornings yours","صبح را به سبک خودت شروع کن"),
                                            local(fa,"Choose your language and enable essential alarm permissions.","زبان را انتخاب کن و مجوزهای ضروری زنگ را فعال کن."))
                                        LanguageOptions(fa){scope.launch{store.language(it)}}
                                        Permissions(fa,health,requestNotification)
                                        Button(onClick={scope.launch{store.finishSetup();go(ClockRoute.ALARMS)}},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                                            Text(local(fa,"Continue to app","ورود به برنامه"))
                                        }
                                        CreatorCredit()
                                    }else when(route){
                                        ClockRoute.ALARMS->AlarmScreen(fa,health.exact,health.notifications,health.fullscreen,
                                            onProfiles={go(ClockRoute.PROFILES)},onPermissions={permissions(ClockRoute.ALARMS)})
                                        ClockRoute.PROFILES->ProfileScreen(fa){go(ClockRoute.ALARMS)}
                                        ClockRoute.CLOCK->{
                                            DestinationCard(local(fa,"Timer & stopwatch","تایمر و کرنومتر"),
                                                local(fa,"Countdown, laps and elapsed time","شمارش معکوس، دورها و زمان سپری‌شده"),Icons.Default.DateRange){go(ClockRoute.TIME_TOOLS)}
                                            DestinationCard(local(fa,"Prayer times","اوقات شرعی"),
                                                local(fa,"Offline calculation, city and method","محاسبه آفلاین، انتخاب شهر و روش"),Icons.Default.DateRange){prayerDate=null;go(ClockRoute.PRAYER)}
                                            DestinationCard(local(fa,"Persian calendar","تقویم شمسی"),
                                                local(fa,"Iranian holidays and selected occasions","تعطیلات ایران و مناسبت‌های منتخب"),Icons.Default.DateRange){calendarDate=null;go(ClockRoute.CALENDAR)}
                                            ClockScreen(fa)
                                            CreatorCredit()

                                        }
                                        ClockRoute.TIME_TOOLS->TimeTools(fa)
                                        ClockRoute.PRAYER->PrayerScreen(fa,prayerDate?.let{runCatching{java.time.LocalDate.parse(it)}.getOrNull()})
                                        ClockRoute.CALENDAR->CalendarScreen(fa,calendarDate?.let{runCatching{java.time.LocalDate.parse(it)}.getOrNull()}){date->calendarDate=date.toString();prayerDate=date.toString();go(ClockRoute.PRAYER)}
                                        ClockRoute.MUSIC->MusicScreen(fa,musicDraft)
                                        ClockRoute.MORE->{
                                            SectionHeading(local(fa,"Make it yours","بیشتر"),local(fa,"Tools, insights and preferences","ابزارها، آمار و تنظیمات"))
                                            DestinationCard(local(fa,"Challenges & QR","چالش‌ها و QR"),local(fa,"Practice, create and activate codes","تمرین چالش، ساخت و فعال‌سازی کد"),Icons.Default.Build){go(ClockRoute.CHALLENGES)}
                                            DestinationCard(local(fa,"Wake-up insights","آمار بیدارباش"),local(fa,"Review your recorded wake-up history","بررسی تاریخچه بیدارباش"),Icons.Default.Info){go(ClockRoute.INSIGHTS)}
                                            DestinationCard(local(fa,"Settings","تنظیمات"),local(fa,"General, appearance, permissions and backup","عمومی، ظاهر، مجوزها و پشتیبان‌گیری"),Icons.Default.Settings){openPreferences(ClockRoute.MORE)}
                                            CreatorCredit()
                                        }
                                        ClockRoute.CHALLENGES->ChallengeTools(fa)
                                        ClockRoute.INSIGHTS->InsightsScreen(fa)
                                        ClockRoute.SETTINGS->{
                                            SectionHeading(local(fa,"Preferences","تنظیمات برنامه"),local(fa,"Personalize Sepideh without changing existing alarms.","سپیده را بدون تغییر زنگ‌های فعلی شخصی‌سازی کن."))
                                            DestinationCard(local(fa,"General settings","تنظیمات عمومی"),local(fa,"Language and app preferences","زبان و تنظیمات کلی برنامه"),Icons.Default.Settings){go(ClockRoute.GENERAL)}
                                            DestinationCard(local(fa,"Appearance & language","ظاهر و زبان"),local(fa,"Themes and interface language","پوسته‌ها و زبان رابط"),Icons.Default.Settings){go(ClockRoute.APPEARANCE)}
                                            DestinationCard(local(fa,"Alarm screen","ظاهر صفحه بیدارباش"),local(fa,"Background, clock and button design","تصویر، ساعت و طراحی دکمه‌ها"),Icons.Default.Notifications){go(ClockRoute.RING_APPEARANCE)}
                                            DestinationCard(local(fa,"Alarm health","سلامت زنگ"),local(fa,"Permissions and test alarm","مجوزها و زنگ آزمایشی"),Icons.Default.Notifications){permissions(ClockRoute.SETTINGS)}
                                            DestinationCard(local(fa,"Backup & restore","پشتیبان‌گیری و بازیابی"),local(fa,"Save or import your configuration","ذخیره یا بازیابی تنظیمات"),Icons.Default.Build){go(ClockRoute.BACKUP)}
                                            DestinationCard(local(fa,"About Sepideh","درباره سپیده"),local(fa,"Version, privacy policy and credits","نسخه، سیاست حریم خصوصی و سازنده"),Icons.Default.Info){aboutOrigin=ClockRoute.SETTINGS.name;go(ClockRoute.ABOUT)}
                                            CreatorCredit()
                                        }
                                        ClockRoute.GENERAL->GeneralSettingsScreen(fa, onLanguage={scope.launch{store.language(it)}},onAlarmHealth={permissions(ClockRoute.GENERAL)},onAbout={aboutOrigin=ClockRoute.GENERAL.name;go(ClockRoute.ABOUT)},onAlarmBehavior={go(ClockRoute.ALARM_BEHAVIOR)},onTour={startTour()},onWhatsNew={releaseOpen=true})
                                        ClockRoute.ALARM_BEHAVIOR->AlarmBehaviorScreen(fa)
                                        ClockRoute.APPEARANCE->AppearanceScreen(fa,settings.theme,{scope.launch{store.theme(it)}},{scope.launch{store.language(it)}},custom,{scope.launch{store.custom(it)}})
                                        ClockRoute.RING_APPEARANCE->RingAppearanceScreen(fa)
                                        ClockRoute.PERMISSIONS->Permissions(fa,health,requestNotification)
                                        ClockRoute.BACKUP->BackupScreen(fa)
                                        ClockRoute.ABOUT->{
                                            Image(painterResource(R.drawable.sepideh_logo),contentDescription=null,modifier=Modifier.size(96.dp).clip(MaterialTheme.shapes.large))
                                            SectionHeading("سپیده | Sepideh",BuildConfig.VERSION_NAME)
                                            Text(local(fa,"An offline clock and smart alarm.","ساعت و بیدارباش هوشمند آفلاین."))
                                            Text(local(fa,"Typeface: Vazirmatn (SIL Open Font License 1.1).","فونت: وزیرمتن، با مجوز SIL Open Font License 1.1."))
                                            CreatorCredit()
                                            HorizontalDivider()
                                            Text(local(fa,"Privacy policy","سیاست حریم خصوصی"),style=MaterialTheme.typography.titleLarge)
                                            Text(androidx.compose.ui.res.stringResource(if(fa)R.string.privacy_policy_fa else R.string.privacy_policy_en),style=MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    if(setup||route!=ClockRoute.MUSIC)Spacer(Modifier.height(16.dp))
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
    @Composable private fun Permissions(fa:Boolean,health:AlarmHealth,requestNotification:()->Unit){
        SectionHeading(local(fa,"Alarm health","سلامت زنگ"),local(fa,"Check your device permissions before relying on an alarm.","قبل از اتکا به زنگ، مجوزهای گوشی را بررسی کن."))
        PermissionRow(fa,local(fa,"Exact alarms","زنگ دقیق"),health.exact){openSetting(AlarmHealthCheck.exactIntent(this))}
        PermissionRow(fa,local(fa,"Notifications","اعلان‌ها"),health.notifications,requestNotification)
        PermissionRow(fa,local(fa,"Full-screen alarm","نمایش تمام‌صفحه"),health.fullscreen){openSetting(AlarmHealthCheck.fullScreenIntent(this))}
        val notificationManager=getSystemService(NotificationManager::class.java)
        // Re-read the channel on return even if the global permission flags have not changed.
        val wakeChannelReady=remember(healthRefresh){notificationManager.getNotificationChannel(RingService.CHECK_CHANNEL)?.importance?.let{it>=NotificationManager.IMPORTANCE_HIGH}==true}
        PermissionRow(fa,local(fa,"Wake-check pop-up channel","کانال پیام بررسی بیداری"),health.notifications&&wakeChannelReady){
            openSetting(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName).putExtra(Settings.EXTRA_CHANNEL_ID,RingService.CHECK_CHANNEL))
        }
        Text(local(fa,"Allow high-priority wake-check pop-ups. If the prompt is hidden, the audible fallback still runs when the response expires.","نمایش پیام بررسی بیداری را مجاز کن. اگر پیام نمایش داده نشود، پس از پایان مهلت زنگ صوتی اجرا می‌شود."),style=MaterialTheme.typography.bodySmall)
        PermissionRow(fa,local(fa,"Battery exemption (optional)","معافیت باتری (اختیاری)"),health.batteryUnrestricted){openSetting(AlarmHealthCheck.batteryIntent())}
        Text(local(fa,"Samsung: review Battery > Background usage limits and remove Sepideh from Deep sleeping apps.","سامسونگ: در تنظیمات باتری، سپیده را از فهرست خواب عمیق خارج کن."),style=MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick={refreshHealth()},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Recheck","بررسی دوباره"))}
        if(getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM)==0)
            Text(local(fa,"Device alarm volume is zero.","حجم صدای زنگ گوشی صفر است."),color=MaterialTheme.colorScheme.error)
        var message by rememberSaveable{mutableStateOf("")}
        Button(enabled=health.exact,onClick={
            message=if(runCatching{AlarmEngine.test(this)}.getOrDefault(false))
                local(fa,"Test alarm scheduled in 15 seconds. You can lock your phone.","زنگ آزمایشی برای ۱۵ ثانیه دیگر تنظیم شد؛ می‌توانی گوشی را قفل کنی.")
            else local(fa,"Could not schedule test alarm.","تنظیم زنگ آزمایشی ناموفق بود.")
        },modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Test alarm (15 s)","زنگ آزمایشی (۱۵ ثانیه)"))}
        OutlinedButton(enabled=health.exact,onClick={
            message=if(runCatching{AlarmEngine.test(this,true)}.getOrDefault(false))
                local(fa,"Wake check in 15 seconds; 30 seconds to respond. Lock your phone to test.","بررسی بیداری ۱۵ ثانیه دیگر؛ ۳۰ ثانیه مهلت پاسخ. برای آزمون گوشی را قفل کن.")
            else local(fa,"Could not schedule wake-check test.","تنظیم آزمون بررسی بیداری ناموفق بود.")
        },modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Test wake-up check","آزمون بررسی بیداری"))}
        if(message.isNotBlank())Text(message)
        ir.clockapp.feature.settings.IntegrationDiagnostics(fa)
    }
}
private fun Modifier.rtlMirror():Modifier=this.then(Modifier.graphicsLayer{scaleX=-1f})
private fun routeTitle(r:ClockRoute,fa:Boolean)=when(r){
    ClockRoute.ALARMS->local(fa,"Alarms","زنگ‌ها")
    ClockRoute.CLOCK->local(fa,"Clock","ساعت")
    ClockRoute.MUSIC->local(fa,"Music","موسیقی")
    ClockRoute.MORE->local(fa,"More","بیشتر")
    ClockRoute.PROFILES->local(fa,"Profiles","پروفایل‌ها")
    ClockRoute.TIME_TOOLS->local(fa,"Time tools","ابزارهای زمان")
    ClockRoute.PRAYER->local(fa,"Prayer times","اوقات شرعی")
    ClockRoute.CALENDAR->local(fa,"Persian calendar","تقویم شمسی")
    ClockRoute.CHALLENGES->local(fa,"Challenges","چالش‌ها")
    ClockRoute.INSIGHTS->local(fa,"Insights","آمار")
    ClockRoute.SETTINGS->local(fa,"Settings","تنظیمات")
    ClockRoute.GENERAL->local(fa,"General settings","تنظیمات عمومی")
    ClockRoute.ALARM_BEHAVIOR->local(fa,"Alarm behavior","رفتار بیدارباش")
    ClockRoute.APPEARANCE->local(fa,"Appearance","ظاهر")
    ClockRoute.RING_APPEARANCE->local(fa,"Alarm screen","ظاهر صفحه بیدارباش")
    ClockRoute.PERMISSIONS->local(fa,"Alarm health","سلامت زنگ")
    ClockRoute.BACKUP->local(fa,"Backup","پشتیبان‌گیری")
    ClockRoute.ABOUT->local(fa,"About Sepideh","درباره سپیده")
}
@Composable fun LanguageOptions(fa:Boolean,onChange:(AppLanguage)->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=!fa,onClick={onChange(AppLanguage.EN)},label={Text("English")})
        FilterChip(selected=fa,onClick={onChange(AppLanguage.FA)},label={Text("فارسی")})
    }
}
@Composable private fun PermissionRow(fa:Boolean,label:String,granted:Boolean,onClick:()->Unit){
    OutlinedCard(onClick=onClick,modifier=Modifier.fillMaxWidth().heightIn(min=64.dp)){
        Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Column(Modifier.weight(1f)){
                Text(label,style=MaterialTheme.typography.titleMedium)
                Text(if(granted)local(fa,"Granted","فعال")else local(fa,"Not granted","غیرفعال"),
                    color=if(granted)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
            Icon(Icons.Default.Settings,contentDescription=local(fa,"Open settings","باز کردن تنظیمات"))
        }
    }
}
