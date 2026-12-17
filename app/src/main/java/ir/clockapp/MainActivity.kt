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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import ir.clockapp.feature.planner.PlannerScreen
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.prayer.PrayerStore
import ir.clockapp.feature.widget.PrayerWidgetProvider
import ir.clockapp.feature.tools.TimeTools
import ir.clockapp.feature.focus.FocusScreen
import ir.clockapp.feature.insights.InsightsScreen
import ir.clockapp.feature.backup.BackupScreen
import ir.clockapp.feature.music.MusicScreen
import ir.clockapp.feature.music.MusicDraftModel
import androidx.lifecycle.ViewModelProvider
import ir.clockapp.engine.music.MusicPreviewGate
import ir.clockapp.feature.settings.AppearanceScreen
import ir.clockapp.feature.settings.SettingsDirectory
import ir.clockapp.feature.activity.MissionsScreen
import ir.clockapp.feature.settings.AlarmBehaviorScreen
import ir.clockapp.feature.ring.RingAppearanceScreen
import ir.clockapp.feature.today.TodayScreen
import ir.clockapp.feature.today.FeatureSearchDialog
import ir.clockapp.core.time.AppTime
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var health by mutableStateOf(AlarmHealth(false,false,false,false))
    private var externalRequest by mutableIntStateOf(0)
    private fun externalRoute(i:Intent)=HomeNavigation.external(
        i.getBooleanExtra("open_today",false),i.getBooleanExtra("open_focus",false),
        i.getBooleanExtra("open_calendar",false),i.getBooleanExtra("open_prayer",false),
        i.getBooleanExtra("open_clock",false),i.getBooleanExtra("open_habits",false))
    private var calendarRequest by mutableIntStateOf(0)
    private var healthRefresh by mutableIntStateOf(0)
    private var spotlightStopRequest by mutableIntStateOf(0)
    override fun onResume(){
        super.onResume()
        refreshHealth()
    }
    private fun refreshHealth(){
        health=AlarmHealthCheck.read(this)
        healthRefresh++
        runCatching { AlarmEngine.reconcile(this) }.onFailure{android.util.Log.w("SepidehHealth","Alarm reconcile failed",it)}
        runCatching { ir.clockapp.engine.tools.BedtimeScheduler.reschedule(this) }.onFailure{android.util.Log.w("SepidehHealth","Bedtime scheduling failed",it)}
        runCatching { PrayerReminderScheduler.reschedule(this) }.onFailure{android.util.Log.w("SepidehHealth","Prayer scheduling failed",it)}
        runCatching { PrayerWidgetProvider.refreshAll(this) }.onFailure{android.util.Log.w("SepidehHealth","Prayer widget refresh failed",it)}
        ir.clockapp.engine.planner.TaskReminderScheduler.request(this)
        ir.clockapp.engine.focus.FocusScheduler.request(this)
        ir.clockapp.engine.activity.ActivityRepository.requestWake(this)
        ir.clockapp.feature.widget.DashboardWidgetProvider.enqueue(this)
        runCatching { ir.clockapp.engine.calendar.PlannerReminderScheduler.refresh(this) }.onFailure{android.util.Log.w("SepidehHealth","Calendar scheduling failed",it)}
        runCatching { ir.clockapp.feature.widget.CalendarWidgetProvider.refreshAll(this) }.onFailure{android.util.Log.w("SepidehHealth","Calendar widget refresh failed",it)}
    }
    override fun onStop(){spotlightStopRequest++;MusicPreviewGate.stop();ir.clockapp.engine.focus.FocusAudio.stop();ir.clockapp.engine.focus.FocusScheduler.request(this);super.onStop()}
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent);setIntent(intent)
        val target=externalRoute(intent)
        if(target!=null){

            externalRequest++
        }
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
            val homePrefs by store.homePreferences.collectAsState(initial=null as HomePreferences?)
            val scope=rememberCoroutineScope()
            val fa=settings.language==AppLanguage.FA
            val rewardRevision by ir.clockapp.engine.activity.ActivityRepository.revision.collectAsState()
            val rewardPlanner by ir.clockapp.engine.planner.PlannerRepository.revision.collectAsState()
            val rewardFocus by ir.clockapp.engine.focus.FocusRepository.revision.collectAsState()
            LaunchedEffect(rewardRevision,rewardPlanner,rewardFocus,healthRefresh,fa){
                try{ir.clockapp.engine.activity.AchievementAlerts.refresh(this@MainActivity,fa)}
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){android.util.Log.w("SepidehAchievement","Optional alert unavailable",e)}
            }
            val externalLaunch=externalRoute(intent)!=null
            var routeName by rememberSaveable{mutableStateOf((externalRoute(intent)?:ClockRoute.ALARMS).name)}
            var startupHandled by rememberSaveable{mutableStateOf(false)}
            var trail by rememberSaveable{mutableStateOf("")}
            var pendingAction by rememberSaveable{mutableStateOf<String?>(if(externalRoute(intent)==ClockRoute.CALENDAR&&intent.getBooleanExtra("open_habits",false))EntryAction.HABITS.name else null)}
            var searchOpen by rememberSaveable{mutableStateOf(false)}
            var calendarDate by rememberSaveable{mutableStateOf(intent.getStringExtra("calendar_date")?.takeIf{externalLaunch && externalRoute(intent)==ClockRoute.CALENDAR})}
            var plannerTaskId by rememberSaveable{mutableStateOf(intent.getStringExtra("planner_task_id")?.takeIf{externalRoute(intent)==ClockRoute.CALENDAR})}
            var prayerDate by rememberSaveable{mutableStateOf<String?>(null)}
            var permissionOrigin by rememberSaveable{mutableStateOf(ClockRoute.SETTINGS.name)}
            var spotlightName by rememberSaveable{mutableStateOf<String?>(null)}
            val spotlightStep=SpotlightStep.restore(spotlightName)
            val anchors=remember(spotlightStep){spotlightStep?.let{SpotlightAnchors(it)}}
            val route=spotlightStep?.route?:ClockRoute.restore(routeName)
            val screenAction=if(spotlightStep==null)pendingAction else null
            val spotlightMusic=remember(spotlightStep){if(spotlightStep==SpotlightStep.MUSIC)MusicDraftModel()else null}
            val guideWriteLock=remember{kotlinx.coroutines.sync.Mutex()}
            fun saveSpotlight(step:SpotlightStep?){
                scope.launch{
                    guideWriteLock.lock()
                    try{store.saveSpotlight(step,BuildConfig.VERSION_CODE)}
                    catch(e:kotlinx.coroutines.CancellationException){throw e}
                    catch(_:Exception){Toast.makeText(this@MainActivity,local(fa,"Could not save guide progress","ذخیره پیشرفت راهنما ناموفق بود"),Toast.LENGTH_SHORT).show()}
                    finally{guideWriteLock.unlock()}
                }
            }
            fun go(r:ClockRoute,contextual:Boolean=false,reset:Boolean=false){
                val from=ClockRoute.restore(routeName);val target=r.canonical
                startupHandled=true
                pendingAction=null
                plannerTaskId=null
                if(reset)trail=""
                else if(target!=from){
                    val old=trail.split('/').filter{it.isNotBlank()}
                    trail=when{
                        old.lastOrNull()==target.name->old.dropLast(1).joinToString("/")
                        contextual||target.parent==from->(old+from.name).takeLast(8).joinToString("/")
                        else->""
                    }
                }
                routeName=target.name
            }
            LaunchedEffect(homePrefs){
                val p=homePrefs?:return@LaunchedEffect
                if(!startupHandled&&spotlightStep==null){
                    startupHandled=true
                    if(!externalLaunch&&routeName==ClockRoute.ALARMS.name&&p.startToday)routeName=ClockRoute.TODAY.name
                }
            }
            fun consumeEntry(){pendingAction=null;plannerTaskId=null}
            fun openAction(action:EntryAction){
                if(action==EntryAction.WIDGETS){
                    runCatching{ir.clockapp.feature.widget.openWidgetManager(this@MainActivity,fa)}
                        .onFailure{Toast.makeText(this@MainActivity,local(fa,"Could not open widgets","بازکردن ویجت‌ها ناموفق بود"),Toast.LENGTH_SHORT).show()}
                    return
                }
                if(action==EntryAction.NEW_EVENT)calendarDate=AppTime.localDate().toString()
                if(action==EntryAction.NEW_TASK||action==EntryAction.HABITS){calendarDate=null;plannerTaskId=null}
                go(action.route,contextual=true)
                pendingAction=action.name
            }
            var guideOpen by rememberSaveable{mutableStateOf(false)}
            var firstOffer by rememberSaveable{mutableStateOf(false)}
            var releaseOpen by rememberSaveable{mutableStateOf(false)}
            var offerHandled by rememberSaveable{mutableStateOf(false)}
            var setupSaving by remember{mutableStateOf(false)}
            var setupError by rememberSaveable{mutableStateOf(false)}
            fun acknowledgeGuide(){
                scope.launch{
                    runCatching{store.completeTour(BuildConfig.VERSION_CODE)}.onFailure{
                        Toast.makeText(this@MainActivity,local(fa,"Could not save guide status","ذخیره وضعیت راهنما ناموفق بود"),Toast.LENGTH_SHORT).show()
                    }
                }
            }
            fun startGuide(){
                firstOffer=false;releaseOpen=false;guideOpen=true
            }
            fun beginSpotlight(restart:Boolean=false){
                val active=runCatching{AlarmEngine.state(this@MainActivity).active.isNotEmpty()}.getOrDefault(true)
                if(active){
                    Toast.makeText(this@MainActivity,local(fa,"Finish the active alarm before starting the guide.","پیش از شروع راهنما، زنگ فعال را پایان بده."),Toast.LENGTH_SHORT).show()
                    return
                }
                val step=SpotlightStep.start(tourStatus?.spotlightNext,restart)
                firstOffer=false;releaseOpen=false;guideOpen=false;searchOpen=false
                spotlightName=step.name
                saveSpotlight(step)
            }
            fun advanceSpotlight(step:SpotlightStep?){
                spotlightName=step?.name
                saveSpotlight(step)
            }
            fun pauseSpotlight(){
                // Cursor was saved on entry to this step; keep the original route/trail/draft.
                spotlightName=null
            }
            val alarmRevision by AlarmEngine.revision.collectAsState()
            LaunchedEffect(spotlightName,alarmRevision){
                if(spotlightName!=null&&runCatching{AlarmEngine.state(this@MainActivity).active.isNotEmpty()}.getOrDefault(true))pauseSpotlight()
            }
            LaunchedEffect(spotlightStopRequest){if(spotlightStopRequest>0)pauseSpotlight()}
            fun dismissFirst(){firstOffer=false;acknowledgeGuide()}
            fun dismissRelease(){
                releaseOpen=false
                scope.launch{
                    runCatching{store.acknowledgeRelease(BuildConfig.VERSION_CODE)}.onFailure{
                        Toast.makeText(this@MainActivity,local(fa,"Could not save update status","ذخیره وضعیت معرفی نسخه ناموفق بود"),Toast.LENGTH_SHORT).show()
                    }
                }
            }
            LaunchedEffect(settings.setupSeen,tourStatus){
                val status=tourStatus?:return@LaunchedEffect
                if(settings.setupSeen&&!offerHandled&&!guideOpen&&spotlightStep==null&&!externalLaunch){
                    when(TourPolicy.offer(status.setupSeen,status,BuildConfig.VERSION_CODE)){
                        TourOffer.FIRST->{offerHandled=true;firstOffer=true}
                        TourOffer.UPDATE->{offerHandled=true;releaseOpen=true}
                        TourOffer.NONE->Unit
                    }
                }
            }
            val origin=trail.substringAfterLast('/').takeIf{it.isNotBlank()}?.let{ClockRoute.restore(it)}
            val backTarget=HomeNavigation.back(route,origin,ClockRoute.restore(permissionOrigin),homePrefs?:HomePreferences())
            fun back(){
                val target=backTarget?:return
                val parts=trail.split('/').filter{it.isNotBlank()}
                trail=if(parts.lastOrNull()==target.name)parts.dropLast(1).joinToString("/")else ""
                pendingAction=null
                routeName=target.name
            }
            fun permissions(from:ClockRoute){permissionOrigin=from.name;go(ClockRoute.PERMISSIONS,contextual=true)}
            fun openSearchResult(entry:FeatureEntry){
                searchOpen=false
                when(entry.id){
                    "bedtime" -> {go(ClockRoute.TIME_TOOLS,contextual=true);pendingAction="BEDTIME";return}
                    "guide" -> {startGuide();return}
                    "tasks","ics","calendar" -> {
                        calendarDate=null
                        go(ClockRoute.CALENDAR,contextual=true)
                        pendingAction=entry.id
                        return
                    }
                }
                val action=entry.action
                if(action!=null)openAction(action)
                else if(entry.route==ClockRoute.PERMISSIONS)permissions(route)
                else {if(entry.route==ClockRoute.PRAYER)prayerDate=null;go(entry.route,contextual=true)}
            }
            fun closeGuideForExternalEntry(){pauseSpotlight();guideOpen=false;firstOffer=false;releaseOpen=false;searchOpen=false;offerHandled=true}
            val openPages=remember{mutableIntStateOf(0)}
            var waitingRoute by rememberSaveable{mutableStateOf<String?>(null)}
            var waitingTask by rememberSaveable{mutableStateOf<String?>(null)}
            var waitingDate by rememberSaveable{mutableStateOf<String?>(null)}
            var waitingHabits by rememberSaveable{mutableStateOf(false)}
            LaunchedEffect(externalRequest){
                if(externalRequest>0){
                    val target=externalRoute(intent)?:return@LaunchedEffect
                    closeGuideForExternalEntry()
                    waitingRoute=target.name
                    waitingDate=intent.getStringExtra("calendar_date")
                    waitingTask=intent.getStringExtra("planner_task_id")
                    waitingHabits=intent.getBooleanExtra("open_habits",false)
                }
            }
            val blocked=openPages.intValue>0 || (route==ClockRoute.MUSIC && musicDraft.editing)
            LaunchedEffect(waitingRoute,blocked){
                val target=waitingRoute?.let{ClockRoute.restore(it)}?:return@LaunchedEffect
                if(blocked || openPages.intValue>0)return@LaunchedEffect
                go(target,reset=true)
                if(target==ClockRoute.PRAYER)prayerDate=null
                if(target==ClockRoute.CALENDAR){
                    calendarRequest++
                    calendarDate=waitingDate
                    plannerTaskId=waitingTask
                    if(waitingHabits)pendingAction=EntryAction.HABITS.name
                }
                waitingRoute=null
                waitingDate=null
                waitingTask=null
                waitingHabits=false
            }
            LaunchedEffect(fa,settings.setupSeen){if(settings.setupSeen&&PrayerStore.language(this@MainActivity,fa)){PrayerWidgetProvider.refreshAll(this@MainActivity);ir.clockapp.feature.widget.CalendarWidgetProvider.refreshAll(this@MainActivity);ir.clockapp.feature.widget.DashboardWidgetProvider.enqueue(this@MainActivity)}}
            val notifications=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){refreshHealth()}
            val requestNotification={
                if(Build.VERSION.SDK_INT>=33&&!health.notifications&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                else openSetting(AlarmHealthCheck.notificationIntent(this@MainActivity))
            }
            ClockTheme(settings.theme,custom){
                CompositionLocalProvider(LocalOpenPages provides openPages,LocalLayoutDirection provides if(fa)LayoutDirection.Rtl else LayoutDirection.Ltr){
                    val setup=!settings.setupSeen
                    val musicEditing=!setup&&spotlightStep==null&&route==ClockRoute.MUSIC&&musicDraft.editing
                    val holder=rememberSaveableStateHolder()
                    BackHandler(enabled=!setup&&spotlightStep==null&&!musicEditing&&backTarget!=null){back()}
                    if(!setup&&!musicEditing&&searchOpen)FeatureSearchDialog(fa,{searchOpen=false},::openSearchResult)
                    if(!setup&&firstOffer&&!guideOpen)GuideOffer(fa,onOpen={beginSpotlight()},onDismiss={dismissFirst()})
                    if(!setup&&releaseOpen&&!guideOpen)ReleaseGuide(fa,BuildConfig.VERSION_NAME,onTour={beginSpotlight()},onDismiss={dismissRelease()})
                    if(!setup&&guideOpen)AppGuide(fa,onClose={guideOpen=false},onOpen={target->guideOpen=false;if(target==ClockRoute.PERMISSIONS)permissions(ClockRoute.SETTINGS)else{if(target==ClockRoute.PRAYER)prayerDate=null;go(target)}},resume=SpotlightStep.restore(tourStatus?.spotlightNext),onTour={restart->beginSpotlight(restart)})
                    CompositionLocalProvider(LocalSpotlight provides anchors){
                    Scaffold(
                        containerColor=MaterialTheme.colorScheme.background,
                        contentWindowInsets=sepidehSystemInsets(),
                        topBar={
                            if(musicEditing)Spacer(Modifier.windowInsetsPadding(sepidehSystemInsets().only(WindowInsetsSides.Top)))else Surface(color=MaterialTheme.colorScheme.background){
                                Row(Modifier.fillMaxWidth().windowInsetsPadding(sepidehSystemInsets().only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal)).padding(horizontal=16.dp,vertical=8.dp),
                                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                    if(!setup&&(route.parent!=null||origin!=null))IconButton(onClick={back()}){
                                        Icon(Icons.Default.ArrowBack,contentDescription=local(fa,"Back","بازگشت"),
                                            modifier=if(fa)Modifier.rtlMirror()else Modifier)
                                    }
                                    if(setup||route==ClockRoute.ALARMS||route==ClockRoute.TODAY)Image(painterResource(R.drawable.sepideh_logo),contentDescription=null,modifier=Modifier.size(32.dp).clip(MaterialTheme.shapes.small))
                                    Text(if(setup)"سپیده | Sepideh" else routeTitle(route,fa),style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f).spotlightAnchor().semantics{heading()})
                                    if(!setup&&route.isRoot)IconButton(onClick={searchOpen=true}){
                                        Icon(Icons.Default.Search,contentDescription=local(fa,"Find a feature","جست‌وجوی امکانات"))
                                    }
                                }
                            }
                        },
                        bottomBar={

                            if(!setup&&!musicEditing&&route.isRoot)NavigationBar(containerColor=MaterialTheme.colorScheme.surface,windowInsets=sepidehSystemInsets().only(WindowInsetsSides.Bottom+WindowInsetsSides.Horizontal)){
                                ClockRoute.tabs.forEach{tab->
                                    NavigationBarItem(selected=route.tab==tab,onClick={go(tab,reset=true)},
                                        icon={
                                            if(tab==ClockRoute.CLOCK)Icon(painterResource(R.drawable.ic_nav_clock),contentDescription=null)
                                            else Icon(when(tab){ClockRoute.TODAY->Icons.Default.Home;ClockRoute.ALARMS->Icons.Default.Notifications;ClockRoute.CALENDAR->Icons.Default.DateRange;else->Icons.Default.MoreVert},contentDescription=null)
                                        },
                                        label={Text(routeTitle(tab,fa),maxLines=1)},
                                        colors=NavigationBarItemDefaults.colors(selectedIconColor=MaterialTheme.colorScheme.onPrimary,indicatorColor=MaterialTheme.colorScheme.primary,
                                            selectedTextColor=MaterialTheme.colorScheme.primary,unselectedIconColor=MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor=MaterialTheme.colorScheme.onSurfaceVariant))
                                }
                            }
                        }
                    ){padding->
                        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).sepidehSafeContent(),contentAlignment=Alignment.TopCenter){
                            holder.SaveableStateProvider(if(setup)"setup" else spotlightStep?.let{"spotlight:"+it.name}?:route.name){
                                val scroll=rememberScrollState()
                                val base=Modifier.widthIn(max=ClockSpacing.contentMax).fillMaxWidth().fillMaxHeight()
                                Column((if(!setup&&route==ClockRoute.MUSIC)base else base.verticalScroll(scroll)).padding(horizontal=ClockSpacing.medium,vertical=ClockSpacing.section),
                                    verticalArrangement=Arrangement.spacedBy(if(route==ClockRoute.MUSIC)ClockSpacing.small else ClockSpacing.section)){
                                    if(setup){
                                        SectionHeading(local(fa,"Welcome","خوش آمدی"),local(fa,"Language and alarm permissions can also be changed later in Settings.","زبان و مجوزهای زنگ بعداً هم از تنظیمات قابل تغییرند."))
                                        LanguageOptions(fa){scope.launch{store.language(it)}}
                                        Permissions(fa,health,requestNotification,initialSetup=true)
                                        if(setupError)Text(local(fa,"Could not save setup. Try again.","ذخیره تنظیمات اولیه ناموفق بود؛ دوباره تلاش کن."),color=MaterialTheme.colorScheme.error)
                                        Button(enabled=!setupSaving,onClick={
                                            setupSaving=true;setupError=false
                                            scope.launch{
                                                try{store.finishSetup();go(ClockRoute.ALARMS)}
                                                catch(e:kotlinx.coroutines.CancellationException){throw e}
                                                catch(_:Exception){setupError=true}
                                                finally{setupSaving=false}
                                            }
                                        },modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                                            Text(local(fa,"Continue to app","ورود به برنامه"))
                                        }
                                        CreatorCredit()
                                    }else when(route){
                                        ClockRoute.TODAY->TodayScreen(fa,health,healthRefresh,homePrefs,store::saveHome,
                                            onRoute={go(it,contextual=true)},onAction=::openAction,
                                            onCalendarToday={calendarDate=AppTime.localDate().toString();go(ClockRoute.CALENDAR,contextual=true)},
                                            onHealth={permissions(ClockRoute.TODAY)})
                                        ClockRoute.ALARMS->AlarmScreen(fa,health.exact,health.notifications,health.fullscreen,
                                            onProfiles={go(ClockRoute.PROFILES)},onPermissions={permissions(ClockRoute.ALARMS)},
                                            openNew=screenAction==EntryAction.NEW_ALARM.name,onEntryConsumed=::consumeEntry,onChallenges={go(ClockRoute.CHALLENGES,contextual=true)})
                                        ClockRoute.PROFILES->ProfileScreen(fa){go(ClockRoute.ALARMS)}
                                        ClockRoute.CLOCK->ClockScreen(fa,onTimeTools={openAction(EntryAction.TIMER)},onFocus={go(ClockRoute.FOCUS,contextual=true)},
                                            openWorld=screenAction==EntryAction.WORLD_CLOCK.name,onEntryConsumed=::consumeEntry)
                                        ClockRoute.FOCUS->{LaunchedEffect(screenAction){if(screenAction==EntryAction.FOCUS.name)consumeEntry()};FocusScreen(fa)}
                                        ClockRoute.TIME_TOOLS->TimeTools(fa,onFocus={go(ClockRoute.FOCUS,contextual=true)},requestedTab=when(screenAction){
                                            EntryAction.TIMER.name->0;EntryAction.STOPWATCH.name->1
                                            EntryAction.COUNTDOWNS.name->2;"BEDTIME"->3;else->null
                                        },onEntryConsumed=::consumeEntry)
                                        ClockRoute.PRAYER->PrayerScreen(fa,prayerDate?.let{runCatching{java.time.LocalDate.parse(it)}.getOrNull()})
                                        ClockRoute.CALENDAR->PlannerScreen(fa,(if(spotlightStep==null)calendarDate else null)?.let{runCatching{java.time.LocalDate.parse(it)}.getOrNull()},
                                            openNewEvent=screenAction==EntryAction.NEW_EVENT.name,openNewTask=screenAction==EntryAction.NEW_TASK.name,openHabits=screenAction==EntryAction.HABITS.name,
                                            entryTaskId=if(spotlightStep==null)plannerTaskId else null,entrySerial=calendarRequest,requestedSection=screenAction,onCountdown={openAction(EntryAction.COUNTDOWNS)},onEntryConsumed=::consumeEntry,onFocus={go(ClockRoute.FOCUS,contextual=true)}){date->
                                            calendarDate=date.toString();prayerDate=date.toString();go(ClockRoute.PRAYER,contextual=true)
                                        }
                                        ClockRoute.MUSIC->MusicScreen(fa,spotlightMusic?:musicDraft)
                                        ClockRoute.MORE->{
                                            DestinationCard(local(fa,"My progress","پیشرفت من"),local(fa,"Optional levels, medals and goals","سطح، مدال و هدف‌های اختیاری"),Icons.Default.Info){go(ClockRoute.MISSIONS)}
                                            SettingsGroup(local(fa,"Tools & history","ابزارها و تاریخچه")){
                                                DestinationCard(local(fa,"Prayer times","اوقات شرعی"),local(fa,"Prayer schedule and reminders","جدول اوقات شرعی و یادآوری‌ها"),Icons.Default.DateRange){prayerDate=null;go(ClockRoute.PRAYER)}
                                                DestinationCard(local(fa,"Widgets","ویجت‌ها"),local(fa,"Gallery and installed widgets","گالری و ویجت‌های نصب‌شده"),Icons.Default.Settings){openAction(EntryAction.WIDGETS)}
                                                DestinationCard(local(fa,"Music","موسیقی"),local(fa,"Alarm sounds and playlists","صدای زنگ و پلی‌لیست‌ها"),Icons.Default.PlayArrow){go(ClockRoute.MUSIC)}
                                                DestinationCard(local(fa,"Challenges","چالش‌ها"),local(fa,"Practice and QR codes","تمرین و کدهای QR"),Icons.Default.Build){go(ClockRoute.CHALLENGES,contextual=true)}
                                                DestinationCard(local(fa,"Reports & history","آمار و گزارش‌ها"),local(fa,"Wake, tasks, focus and habits","بیدارباش، کارها، تمرکز و عادت‌ها"),Icons.Default.Info){go(ClockRoute.INSIGHTS)}
                                            }
                                            HorizontalDivider()
                                            SettingsGroup(local(fa,"App preferences","تنظیمات برنامه")){
                                                DestinationCard(local(fa,"Bedtime reminder","یادآوری خواب"),local(fa,"Daily notification","اعلان روزانه"),Icons.Default.DateRange){go(ClockRoute.TIME_TOOLS,contextual=true);pendingAction="BEDTIME"}
                                                DestinationCard(local(fa,"Backup & restore","پشتیبان‌گیری و بازیابی"),local(fa,"Transfer local data","انتقال اطلاعات محلی"),Icons.Default.Build){go(ClockRoute.BACKUP,contextual=true)}
                                                DestinationCard(local(fa,"Sepideh guide","راهنمای سپیده"),local(fa,"Search or resume the tour","جست‌وجو یا ادامه آموزش"),Icons.Default.Info){startGuide()}
                                                DestinationCard(local(fa,"Settings","تنظیمات"),local(fa,"Appearance, alarms, backup and help","ظاهر، زنگ، پشتیبان‌گیری و راهنما"),Icons.Default.Settings){go(ClockRoute.SETTINGS)}
                                            }
                                        }
                                        ClockRoute.CHALLENGES->ChallengeTools(fa)
                                        ClockRoute.INSIGHTS->InsightsScreen(fa)
                                        ClockRoute.MISSIONS->MissionsScreen(fa)
                                        ClockRoute.SETTINGS,ClockRoute.GENERAL->SettingsDirectory(fa,
                                            onRoute={r->if(r==ClockRoute.PERMISSIONS)permissions(ClockRoute.SETTINGS)else {if(r==ClockRoute.PRAYER)prayerDate=null;go(r,contextual=true)}},
                                            onTour={startGuide()},onWhatsNew={releaseOpen=true})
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
                    if(!setup&&anchors!=null)key(anchors.step){
                        SpotlightTour(fa,anchors,onPrevious={anchors.step.previous?.let{advanceSpotlight(it)}},
                            onNext={advanceSpotlight(anchors.step.next)},onExit={pauseSpotlight()})
                    }
                }
            }
        }
    }
    @Composable private fun Permissions(fa:Boolean,health:AlarmHealth,requestNotification:()->Unit,initialSetup:Boolean=false){
        val missing=listOf(health.exact,health.notifications,health.fullscreen).count{!it}
        StatusNotice(if(missing==0)NoticeKind.SUCCESS else NoticeKind.ATTENTION,
            if(missing==0)local(fa,"Required permissions granted","مجوزهای ضروری فعال‌اند")else local(fa,"$missing permission(s) need attention","$missing مجوز نیاز به بررسی دارد"),
            local(fa,"Permissions alone do not guarantee ringing. Use a test alarm and review device restrictions.","مجوزها به‌تنهایی تضمین اجرای زنگ نیستند؛ زنگ آزمایشی و محدودیت‌های گوشی را بررسی کن."))
        SectionHeading(local(fa,"Required permissions","مجوزهای ضروری"))
        PermissionRow(fa,local(fa,"Exact alarms","زنگ دقیق"),health.exact){openSetting(AlarmHealthCheck.exactIntent(this))}
        PermissionRow(fa,local(fa,"Notifications","اعلان‌ها"),health.notifications,requestNotification)
        PermissionRow(fa,local(fa,"Full-screen alarm","نمایش تمام‌صفحه"),health.fullscreen){openSetting(AlarmHealthCheck.fullScreenIntent(this))}
        if(initialSetup){
            if(!health.exact||!health.notifications||!health.fullscreen)Text(local(fa,"Missing permissions may prevent alarms from appearing or ringing correctly.","نبود مجوزها ممکن است مانع نمایش یا اجرای درست زنگ شود."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodyMedium)
            return
        }
        val notificationManager=getSystemService(NotificationManager::class.java)
        // Re-read the channel on return even if the global permission flags have not changed.
        val wakeChannelReady=remember(healthRefresh){notificationManager.getNotificationChannel(RingService.CHECK_CHANNEL)?.importance?.let{it>=NotificationManager.IMPORTANCE_HIGH}==true}
        ir.clockapp.core.designsystem.DisclosureSection(local(fa,"Wake-check notifications","اعلان بررسی بیداری"),if(health.notifications&&wakeChannelReady)local(fa,"Ready","آماده")else local(fa,"Needs attention","نیاز به بررسی")){
        PermissionRow(fa,local(fa,"Wake-check pop-up channel","کانال پیام بررسی بیداری"),health.notifications&&wakeChannelReady){
            openSetting(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName).putExtra(Settings.EXTRA_CHANNEL_ID,RingService.CHECK_CHANNEL))
        }
        Text(local(fa,"Allow high-priority wake-check pop-ups. If the prompt is hidden, the audible fallback still runs when the response expires.","نمایش پیام بررسی بیداری را مجاز کن. اگر پیام نمایش داده نشود، پس از پایان مهلت زنگ صوتی اجرا می‌شود."),style=MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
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
        ir.clockapp.core.designsystem.DisclosureSection(local(fa,"Advanced tests","آزمون‌های بیشتر")){
        OutlinedButton(enabled=health.exact,onClick={
            message=if(runCatching{AlarmEngine.test(this@MainActivity,true)}.getOrDefault(false))
                local(fa,"Wake check in 15 seconds; 30 seconds to respond. Lock your phone to test.","بررسی بیداری ۱۵ ثانیه دیگر؛ ۳۰ ثانیه مهلت پاسخ. برای آزمون گوشی را قفل کن.")
            else local(fa,"Could not schedule wake-check test.","تنظیم آزمون بررسی بیداری ناموفق بود.")
        },modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(local(fa,"Test wake-up check","آزمون بررسی بیداری"))}
        }
        if(message.isNotBlank())Text(message)
        ir.clockapp.feature.settings.IntegrationDiagnostics(fa)
    }
}
private fun Modifier.rtlMirror():Modifier=this.then(Modifier.graphicsLayer{scaleX=-1f})
private fun routeTitle(r:ClockRoute,fa:Boolean)=when(r){
    ClockRoute.TODAY->local(fa,"Today","امروز")
    ClockRoute.ALARMS->local(fa,"Alarms","زنگ‌ها")
    ClockRoute.CLOCK->local(fa,"Clock","ساعت")
    ClockRoute.MUSIC->local(fa,"Music","موسیقی")
    ClockRoute.MORE->local(fa,"More","بیشتر")
    ClockRoute.PROFILES->local(fa,"Profiles","پروفایل‌ها")
    ClockRoute.TIME_TOOLS->local(fa,"Time tools","ابزارهای زمان")
    ClockRoute.FOCUS->local(fa,"Focus studio","مرکز تمرکز")
    ClockRoute.PRAYER->local(fa,"Prayer times","اوقات شرعی")
    ClockRoute.CALENDAR->local(fa,"Plans","برنامه‌ها")
    ClockRoute.CHALLENGES->local(fa,"Challenges","چالش‌ها")
    ClockRoute.INSIGHTS->local(fa,"Reports & history","آمار و گزارش‌ها")
    ClockRoute.MISSIONS->local(fa,"My progress","پیشرفت من")
    ClockRoute.SETTINGS->local(fa,"Settings","تنظیمات")
    ClockRoute.GENERAL->local(fa,"General settings","تنظیمات عمومی")
    ClockRoute.ALARM_BEHAVIOR->local(fa,"Alarm behavior","رفتار بیدارباش")
    ClockRoute.APPEARANCE->local(fa,"Appearance & language","ظاهر و زبان")
    ClockRoute.RING_APPEARANCE->local(fa,"Alarm screen","ظاهر صفحه بیدارباش")
    ClockRoute.PERMISSIONS->local(fa,"Alarm health","سلامت زنگ")
    ClockRoute.BACKUP->local(fa,"Backup & restore","پشتیبان‌گیری و بازیابی")
    ClockRoute.ABOUT->local(fa,"About Sepideh","درباره سپیده")
}
@Composable fun LanguageOptions(fa:Boolean,onChange:(AppLanguage)->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(selected=!fa,onClick={onChange(AppLanguage.EN)},label={Text("English")})
        FilterChip(selected=fa,onClick={onChange(AppLanguage.FA)},label={Text("فارسی")})
    }
}
@Composable private fun PermissionRow(fa:Boolean,label:String,granted:Boolean,onClick:()->Unit){
    Surface(onClick=onClick,modifier=Modifier.fillMaxWidth().heightIn(min=64.dp),color=MaterialTheme.colorScheme.background){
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
