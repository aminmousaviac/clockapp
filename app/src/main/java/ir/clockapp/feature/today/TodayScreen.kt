package ir.clockapp.feature.today

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.*
import ir.clockapp.core.permissions.AlarmHealth
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.time.TimeModeStore
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.habits.HabitRepository
import ir.clockapp.engine.habits.HabitSummary
import ir.clockapp.engine.focus.*
import ir.clockapp.feature.focus.focusDuration
import ir.clockapp.feature.clock.clockNow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class AlarmSummary(val overview:TodayAlarmOverview,val title:String?,val policyPending:Boolean)
private data class TodayData(val events:List<PlannerEvent>?,val tasks:TaskViewPage?,val habits:List<HabitSummary>?)

@Composable internal fun TodayScreen(fa:Boolean,health:AlarmHealth,refresh:Int,prefs:HomePreferences?,
    onPreferences:suspend (HomePreferences)->Unit,onRoute:(ClockRoute)->Unit,onAction:(EntryAction)->Unit,
    onCalendarToday:()->Unit,onHealth:()->Unit){
    val c=LocalContext.current
    val now=clockNow(false)
    val today=Instant.ofEpochMilli(now).atZone(AppTime.localZone(Instant.ofEpochMilli(now))).toLocalDate()
    val alarmRevision by AlarmEngine.revision.collectAsState()
    val plannerRevision by PlannerStore.revision.collectAsState()
    var retry by remember{mutableIntStateOf(0)}
    var data by remember{mutableStateOf<TodayData?>(null)}
    var alarmState by remember{mutableStateOf<AlarmSummary?>(null)}
    var alarmLoading by remember{mutableStateOf(true)}
    // Alarm freshness has its own lifecycle. A minute tick must not re-read planner and habit records.
    LaunchedEffect(now,alarmRevision,refresh,retry){
        alarmLoading=true;alarmState=null
        alarmState=withContext(Dispatchers.IO){runCatching{
                val s=AlarmEngine.state(c)
                val profiles=AlarmEngine.profiles(c)
                val hidden=profiles.filter{it.window.hideSecondary}.map{it.id}.toSet()
                val overview=TodayPolicy.alarms(s,hidden,System.currentTimeMillis())
                val a=overview.next?.alarm
                val name=a?.let{slot->profiles.firstOrNull{it.id==slot.profileId||it.legacyAlarmId==slot.id}?.title
                    ?:AlarmEngine.label(c,slot.id).takeIf{it.isNotBlank()}}
                AlarmSummary(overview,name,TimeModeStore.pending(c)!=null)
            }.getOrNull()}
        alarmLoading=false
    }
    LaunchedEffect(today,plannerRevision,refresh,retry,prefs?.showEvents){
        data=null
        data=withContext(Dispatchers.IO){
            val events=if(prefs?.showEvents==false)emptyList()else runCatching{PlannerPolicy.day(PlannerStore.events(c),today)}.getOrNull()
            val tasks=if(prefs?.showEvents==false)TaskViewPage(emptyList(),null)else runCatching{PlannerRepository.browse(c,TaskView.TODAY,today,limit=3)}.getOrNull()
            val habits=if(prefs?.showEvents==false)emptyList()else runCatching{HabitRepository.activeSummary(c,today,3)}.getOrNull()
            TodayData(events,tasks,habits)
        }
    }
    val digits=if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN
    Text(ClockFormat.date(today,if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.FULL,digits,fa),
        style=MaterialTheme.typography.titleLarge)
    val alarm=alarmState
    val overview=alarm?.overview
    if(!health.exact||!health.notifications||!health.fullscreen||alarm?.policyPending==true)
        StatusNotice(NoticeKind.ATTENTION,local(fa,"Alarm health needs attention","سلامت زنگ نیاز به بررسی دارد"),
            local(fa,"Review permissions and pending schedule changes. The displayed time is not a guarantee of delivery.","مجوزها و تغییرات ناتمام زمان‌بندی را بررسی کن. ساعت نمایشی تضمین اجرای زنگ نیست."),
            local(fa,"Review","بررسی"),onHealth)
    TaskPanel(local(fa,"Next alarm","زنگ بعدی")){
        when{
            alarmLoading->LinearProgressIndicator(Modifier.fillMaxWidth())
            alarm==null->StatusNotice(NoticeKind.ERROR,local(fa,"Alarm information unavailable","اطلاعات زنگ در دسترس نیست"),
                local(fa,"Could not read alarm data. Use a separate alarm until you check alarm health.","اطلاعات زنگ خوانده نشد. تا بررسی سلامت زنگ، به زنگ دیگری هم تکیه کن."),
                local(fa,"Check alarm health","بررسی سلامت زنگ"),onHealth)
            else->{
                val next=alarm.overview.next
                if(next!=null){
                    Text(next.label(fa),style=MaterialTheme.typography.labelLarge)
                    val z=Instant.ofEpochMilli(next.at).atZone(AppTime.localZone(Instant.ofEpochMilli(next.at)))
                    Text(ClockFormat.digits(z.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)),digits),style=MaterialTheme.typography.displayMedium)
                    Text(ClockFormat.date(z.toLocalDate(),if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,digits,fa))
                    alarm.title?.let{Text(it,style=MaterialTheme.typography.bodyMedium)}
                    Text(local(fa,"Scheduled time; delivery is not confirmed.","زمان برنامه‌ریزی‌شده؛ اجرای واقعی هنوز تأیید نشده است."),style=MaterialTheme.typography.bodySmall)
                }else if(!alarm.overview.earlierHidden)Text(local(fa,"No upcoming alarm slot found.","زمان آینده‌ای برای زنگ پیدا نشد."))
                if(alarm.overview.earlierHidden)Text(local(fa,"Hidden smart-alarm slots may ring earlier.","زنگ‌های فرعی مخفی ممکن است زودتر اجرا شوند."),style=MaterialTheme.typography.bodyMedium)
                if(alarm.overview.activeCount>0)Text(local(fa,"A wake-up session is active.","یک بیدارباش در حال اجراست."),style=MaterialTheme.typography.bodyMedium)
            }
        }
        Button(onClick={onAction(EntryAction.NEW_ALARM)},modifier=Modifier.fillMaxWidth().heightIn(min=56.dp)){Text(local(fa,"New alarm","زنگ جدید"))}
        TextButton(onClick={onRoute(ClockRoute.ALARMS)}){Text(local(fa,"All alarms","همه زنگ‌ها"))}
    }
    if(!alarmLoading&&alarm==null||data?.let{it.events==null||it.tasks==null||it.habits==null}==true)
        TextButton(onClick={retry++}){Text(local(fa,"Refresh information","به‌روزرسانی اطلاعات"))}
    if(prefs?.showTimers!=false&&overview!=null&&(overview.runningTimers+overview.pausedTimers)>0){
        SettingsGroup(local(fa,"Timers","تایمرها")){
            Text(ClockFormat.digits(local(fa,"${overview.runningTimers} running · ${overview.pausedTimers} paused","${overview.runningTimers} تایمر فعال · ${overview.pausedTimers} تایمر در مکث"),digits))
            TextButton(onClick={onAction(EntryAction.TIMER)}){Text(local(fa,"Manage timers","مدیریت تایمرها"))}
        }
    }
    if(prefs?.showFocus!=false)FocusTodayCard(fa){onAction(EntryAction.FOCUS)}
    TodayShortcuts(fa,onRoute,onAction)
    TextButton(onClick={onRoute(ClockRoute.CHALLENGES)}){Text(local(fa,"Practice a challenge","تمرین چالش"))}
    if(prefs?.showEvents!=false){
        SettingsGroup(local(fa,"Today’s plans","برنامه امروز")){
            val events=data?.events
            when{
                data==null->LinearProgressIndicator(Modifier.fillMaxWidth())
                events==null->StatusNotice(NoticeKind.ERROR,local(fa,"Calendar unavailable","تقویم در دسترس نیست"),
                    local(fa,"Could not read saved events.","خواندن رویدادهای ذخیره‌شده ناموفق بود."))
                events.isEmpty()->Text(local(fa,"No personal events today.","برای امروز رویداد شخصی ثبت نشده است."),style=MaterialTheme.typography.bodyMedium)
                else->{
                    events.take(3).forEach{e->
                        Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            val at=e.startMinute?.let{ClockFormat.digits(String.format(Locale.ROOT,"%02d:%02d",it/60,it%60),digits)}
                                ?:local(fa,"All day","تمام روز")
                            Text(at,style=MaterialTheme.typography.labelLarge)
                            Text(e.title,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if(events.size>3)Text(ClockFormat.digits(local(fa,"${events.size-3} more events","${events.size-3} رویداد دیگر"),digits),style=MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider()
            Text(local(fa,"Today's tasks","کارهای امروز"),style=MaterialTheme.typography.titleSmall)
            val tasks=data?.tasks
            when{
                data==null->LinearProgressIndicator(Modifier.fillMaxWidth())
                tasks==null->Text(local(fa,"Could not read saved tasks.","خواندن کارهای ذخیره‌شده ناموفق بود."))
                tasks.rows.isEmpty()->Text(local(fa,"No unfinished tasks today.","کار انجام‌نشده‌ای برای امروز نیست."))
                else->tasks.rows.forEach{row->Text(row.task.title)}
            }
            if(tasks?.nextCursor!=null)Text(local(fa,"More tasks in Plans","کارهای بیشتر در برنامه‌ها"),style=MaterialTheme.typography.bodySmall)
            TextButton(onClick=onCalendarToday){Text(local(fa,"Open today's calendar","تقویم امروز"))}
            val habits=data?.habits
            if(!habits.isNullOrEmpty()){
                HorizontalDivider()
                Text(local(fa,"Habit goals","اهداف عادت‌ها"),style=MaterialTheme.typography.titleSmall)
                habits.forEach{item->
                    Text(item.habit.title,style=MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(progress={item.progress.ratio},modifier=Modifier.fillMaxWidth())
                    Text(if(item.today.rest)local(fa,"Rest day","روز استراحت")else if(item.progress.reached)local(fa,"Goal reached","هدف محقق شد")else local(fa,"Recorded progress","پیشرفت ثبت‌شده"),style=MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick={onAction(EntryAction.HABITS)}){Text(local(fa,"All habits","همه عادت‌ها"))}
            }else if(data!=null&&habits==null)Text(local(fa,"Habit progress unavailable.","پیشرفت عادت‌ها در دسترس نیست."),style=MaterialTheme.typography.bodySmall)
        }
    }
    if(prefs?.showCountdowns!=false)ir.clockapp.feature.tools.CountdownPanel(fa,compact=true,onManage={onAction(EntryAction.COUNTDOWNS)})
    if(prefs?.showProgress!=false)ir.clockapp.feature.activity.MissionTodaySummary(fa){onRoute(ClockRoute.MISSIONS)}
    if(prefs!=null)HomeCustomization(fa,prefs,onPreferences)
}

@Composable private fun TodayShortcuts(fa:Boolean,onRoute:(ClockRoute)->Unit,onAction:(EntryAction)->Unit){
    SettingsGroup(local(fa,"Quick actions","دسترسی سریع")){
        val actions=listOf(
            local(fa,"New task","کار جدید") to EntryAction.NEW_TASK,
            local(fa,"Focus","تمرکز") to EntryAction.FOCUS,
            local(fa,"Timer","تایمر") to EntryAction.TIMER,
            local(fa,"New event","رویداد جدید") to EntryAction.NEW_EVENT
        )
        BoxWithConstraints(Modifier.fillMaxWidth()){
            val columns=SepidehLayoutPolicy.columns(maxWidth.value,LocalDensity.current.fontScale)
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                actions.chunked(columns).forEach{items->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        items.forEach{(label,action)->
                            OutlinedButton(onClick={onAction(action)},modifier=Modifier.weight(1f).heightIn(min=48.dp)){Text(label)}
                        }
                        repeat(columns-items.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
        TextButton(onClick={onAction(EntryAction.STOPWATCH)}){Text(local(fa,"Stopwatch","کرنومتر"))}
        TextButton(onClick={onAction(EntryAction.COUNTDOWNS)}){Text(local(fa,"Countdowns & bedtime","شمارش معکوس و یادآوری خواب"))}
        TextButton(onClick={onRoute(ClockRoute.PRAYER)}){Text(local(fa,"Prayer times","اوقات شرعی"))}
        TextButton(onClick={onAction(EntryAction.WIDGETS)}){Text(local(fa,"Widgets","ویجت‌ها"))}
    }
}

@Composable private fun HomeCustomization(fa:Boolean,prefs:HomePreferences,onSave:suspend (HomePreferences)->Unit){
    val scope=rememberCoroutineScope()
    var open by rememberSaveable{mutableStateOf(false)}
    var start by rememberSaveable{mutableStateOf(prefs.startToday)}
    var events by rememberSaveable{mutableStateOf(prefs.showEvents)}
    var timers by rememberSaveable{mutableStateOf(prefs.showTimers)}
    var focus by rememberSaveable{mutableStateOf(prefs.showFocus)}
    var countdowns by rememberSaveable{mutableStateOf(prefs.showCountdowns)}
    var progress by rememberSaveable{mutableStateOf(prefs.showProgress)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf(false)}
    TextButton(onClick={start=prefs.startToday;events=prefs.showEvents;timers=prefs.showTimers;focus=prefs.showFocus;countdowns=prefs.showCountdowns;progress=prefs.showProgress;error=false;open=true}){
        Text(local(fa,"Customize Today","شخصی‌سازی امروز"))
    }
    if(open)AlertDialog(onDismissRequest={if(!busy)open=false},title={Text(local(fa,"Customize Today","شخصی‌سازی امروز"))},text={
        Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            HomeToggle(local(fa,"Open Today when launching Sepideh","شروع سپیده از صفحه امروز"),start,{start=it},!busy)
            HomeToggle(local(fa,"Show today’s plans (events, tasks and habits)","نمایش برنامه امروز (رویدادها، کارها و عادت‌ها)"),events,{events=it},!busy)
            HomeToggle(local(fa,"Show active timers","نمایش تایمرهای فعال"),timers,{timers=it},!busy)
            HomeToggle(local(fa,"Show focus","نمایش تمرکز"),focus,{focus=it},!busy)
            HomeToggle(local(fa,"Show countdowns","نمایش شمارش معکوس"),countdowns,{countdowns=it},!busy)
            HomeToggle(local(fa,"Show missions","نمایش مأموریت‌ها"),progress,{progress=it},!busy)
            Text(local(fa,"The next-alarm summary and safety warnings stay visible.","خلاصه زنگ بعدی و هشدارهای ایمنی همیشه نمایش داده می‌شوند."),style=MaterialTheme.typography.bodySmall)
            if(error)Text(local(fa,"Could not save. Try again.","ذخیره ناموفق بود؛ دوباره تلاش کن."),color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={TextButton(enabled=!busy,onClick={
        busy=true;error=false
        scope.launch{
            try{onSave(HomePreferences(start,events,timers,focus,countdowns,progress));open=false}
            catch(e:CancellationException){throw e}
            catch(_:Exception){error=true}
            finally{busy=false}
        }
    }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(enabled=!busy,onClick={open=false}){Text(local(fa,"Cancel","انصراف"))}})
}
@Composable private fun HomeToggle(title:String,value:Boolean,onChange:(Boolean)->Unit,enabled:Boolean){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
        Text(title,Modifier.weight(1f));Switch(value,onChange,enabled=enabled)
    }
}

@Composable private fun FocusTodayCard(fa:Boolean,onOpen:()->Unit){
    val c=LocalContext.current
    val revision by FocusRepository.revision.collectAsState()
    var session by remember{mutableStateOf<FocusSession?>(null)}
    var failed by remember{mutableStateOf(false)}
    val now=clockNow(false)
    LaunchedEffect(revision){
        try{session=FocusRepository.snapshot(c);failed=false}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    SettingsGroup(local(fa,"Focus","تمرکز")){
        if(failed)Text(local(fa,"Focus status unavailable.","وضعیت تمرکز در دسترس نیست."))
        session?.let{s->
            val elapsed=remember(now,revision){android.os.SystemClock.elapsedRealtime()}
            val live=FocusPolicy.advance(s,remember(now,revision){FocusRepository.now(c)}.copy(elapsed=elapsed.coerceAtLeast(0)))
            Text(s.title,style=MaterialTheme.typography.titleMedium)
            Text((if(live.status==FocusStatus.PAUSED)local(fa,"Paused","مکث")else local(fa,"Active session","جلسه فعال"))+" · "+
                focusDuration(live.current.durationMs?.minus(live.phaseMs)?:live.phaseMs,fa),style=MaterialTheme.typography.bodySmall)
        }
        Button(onClick=onOpen,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(if(session==null)local(fa,"Start focus","شروع تمرکز")else local(fa,"Open active session","بازکردن جلسه فعال"))}
    }
}
