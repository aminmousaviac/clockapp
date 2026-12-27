package ir.clockapp.feature.today

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import java.util.UUID
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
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
private data class TodayData(val events:List<PlannerEvent>?,val tasks:List<TaskViewRow>?,val overdue:Set<String>,val habits:List<HabitSummary>?)

/** The home page answers two things: when will I be woken, and what is left to do today. */
@Composable internal fun TodayScreen(fa:Boolean,health:AlarmHealth,refresh:Int,prefs:HomePreferences?,
    onPreferences:suspend (HomePreferences)->Unit,onRoute:(ClockRoute)->Unit,onAction:(EntryAction)->Unit,
    onCalendarToday:()->Unit,onHealth:()->Unit){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    val now=clockNow(false)
    val today=Instant.ofEpochMilli(now).atZone(AppTime.localZone(Instant.ofEpochMilli(now))).toLocalDate()
    val alarmRevision by AlarmEngine.revision.collectAsState()
    val plannerRevision by PlannerStore.revision.collectAsState()
    val taskRevision by PlannerRepository.revision.collectAsState()
    var retry by remember{mutableIntStateOf(0)}
    var data by remember{mutableStateOf<TodayData?>(null)}
    var alarm by remember{mutableStateOf<AlarmSummary?>(null)}
    var alarmFailed by remember{mutableStateOf(false)}
    var quick by rememberSaveable{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    // The previous values stay on screen while fresh ones load, so nothing flickers each minute.
    LaunchedEffect(now,alarmRevision,refresh,retry){
        val fresh=withContext(Dispatchers.IO){runCatching{
            val s=AlarmEngine.state(c)
            val profiles=AlarmEngine.profiles(c)
            val hidden=profiles.filter{it.window.hideSecondary}.map{it.id}.toSet()
            val overview=TodayPolicy.alarms(s,hidden,System.currentTimeMillis())
            val a=overview.next?.alarm
            val name=a?.let{slot->profiles.firstOrNull{it.id==slot.profileId||it.legacyAlarmId==slot.id}?.title
                ?:AlarmEngine.label(c,slot.id).takeIf{it.isNotBlank()}}
            AlarmSummary(overview,name,TimeModeStore.pending(c)!=null)
        }.getOrNull()}
        alarm=fresh;alarmFailed=fresh==null
    }
    LaunchedEffect(today,plannerRevision,taskRevision,refresh,retry,prefs?.showEvents){
        data=withContext(Dispatchers.IO){
            if(prefs?.showEvents==false)TodayData(emptyList(),emptyList(),emptySet(),emptyList())else{
                val events=runCatching{PlannerPolicy.day(PlannerStore.events(c),today)}.getOrNull()
                val late=runCatching{PlannerRepository.browse(c,TaskView.OVERDUE,today,limit=3).rows}.getOrNull().orEmpty()
                val due=runCatching{PlannerRepository.browse(c,TaskView.TODAY,today,limit=8).rows}.getOrNull()
                val lateIds=late.map{it.task.id}.toSet()
                val tasks=due?.let{rows->late+rows.filter{it.task.id !in lateIds}}
                TodayData(events,tasks,lateIds,runCatching{HabitRepository.activeSummary(c,today,3)}.getOrNull())
            }
        }
    }
    fun change(block:suspend ()->Unit){
        if(busy)return
        busy=true;message=""
        scope.launch{
            try{block()}
            catch(e:CancellationException){throw e}
            catch(_:Exception){message=local(fa,"Could not save changes. Try again.","ذخیره تغییرات ناموفق بود؛ دوباره تلاش کن.")}
            finally{busy=false}
        }
    }
    fun done(row:TaskViewRow){
        change{
            if(row.recurring)PlannerRepository.setOccurrence(c,row.task.id,TaskOccurrenceOverride(requireNotNull(row.occurrence),TaskOccurrenceStatus.COMPLETED,changedAt=System.currentTimeMillis()))
            else PlannerRepository.setStatus(c,row.task.id,TaskStatus.COMPLETED)
            Unit
        }
    }
    fun add(){
        val name=quick.trim()
        if(name.isEmpty())return
        val task=PlannerTask(UUID.randomUUID().toString(),name,dueDate=today,createdAt=System.currentTimeMillis())
        change{PlannerRepository.saveTask(c,TaskDetails(task));quick=""}
    }
    val digits=if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN
    Text(ClockFormat.date(today,if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.FULL,digits,fa),
        style=MaterialTheme.typography.titleLarge)
    if(!health.exact||!health.notifications||!health.fullscreen||alarm?.policyPending==true)
        StatusNotice(NoticeKind.ATTENTION,local(fa,"Alarms may not ring","شاید زنگ‌ها درست نزنن"),
            local(fa,"A permission or a schedule change needs you.","یک مجوز یا تغییر زمان‌بندی نیاز به رسیدگی داره."),
            local(fa,"Fix","درستش کن"),onHealth)

    // Next alarm
    NeoCard(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.primary,contentColor=MaterialTheme.colorScheme.onPrimary,onClick={onRoute(ClockRoute.ALARMS)}){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(local(fa,"Next alarm","زنگ بعدی"),style=MaterialTheme.typography.labelLarge)
            val summary=alarm
            val next=summary?.overview?.next
            when{
                alarmFailed->{
                    Text(local(fa,"Could not read alarms. Set a backup alarm.","زنگ‌ها خونده نشدن؛ یک زنگ پشتیبان بذار."),style=MaterialTheme.typography.titleMedium)
                    NeoOutlinedButton(onClick=onHealth){Text(local(fa,"Check","بررسی"))}
                }
                summary==null->LinearProgressIndicator(Modifier.fillMaxWidth())
                next==null->Text(if(summary.overview.earlierHidden)local(fa,"A hidden early ring is scheduled.","یک زنگ فرعی مخفی در راهه.")else local(fa,"No alarm set","زنگی تنظیم نشده"),style=MaterialTheme.typography.headlineSmall)
                else->{
                    val zone=Instant.ofEpochMilli(next.at).atZone(AppTime.localZone(Instant.ofEpochMilli(next.at)))
                    Text(ClockFormat.digits(zone.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)),digits),style=MaterialTheme.typography.displayLarge)
                    val minutes=((next.at-now)/60_000L).coerceAtLeast(0L)
                    val left=when{
                        minutes>=1440->local(fa,"in ${minutes/1440} d ${minutes%1440/60} h","${minutes/1440} روز و ${minutes%1440/60} ساعت دیگه")
                        minutes>=60->local(fa,"in ${minutes/60} h ${minutes%60} min","${minutes/60} ساعت و ${minutes%60} دقیقه دیگه")
                        else->local(fa,"in ${minutes} min","${minutes} دقیقه دیگه")
                    }
                    Text(ClockFormat.digits(left,digits),style=MaterialTheme.typography.titleMedium)
                    summary.title?.let{Text(it,style=MaterialTheme.typography.bodyMedium)}
                    if(summary.overview.earlierHidden)Text(local(fa,"It may ring earlier.","ممکنه زودتر هم زنگ بزنه."),style=MaterialTheme.typography.bodySmall)
                }
            }
            if((summary?.overview?.activeCount?:0)>0)Text(local(fa,"A wake-up is running now.","یک بیدارباش همین الان فعاله."),style=MaterialTheme.typography.titleSmall)
            NeoOutlinedButton(onClick={onAction(EntryAction.NEW_ALARM)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"New alarm","زنگ جدید"))}
        }
    }

    // Things that are running right now
    val overview=alarm?.overview
    if(prefs?.showTimers!=false&&overview!=null&&(overview.runningTimers+overview.pausedTimers)>0){
        NeoCard(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.secondaryContainer,onClick={onAction(EntryAction.TIMER)}){
            Text(ClockFormat.digits(local(fa,"Timers: ${overview.runningTimers} running, ${overview.pausedTimers} paused","تایمر: ${overview.runningTimers} فعال، ${overview.pausedTimers} در مکث"),digits),
                Modifier.padding(14.dp),style=MaterialTheme.typography.titleMedium)
        }
    }
    if(prefs?.showFocus!=false)RunningFocus(fa){onAction(EntryAction.FOCUS)}

    // Today: events first, then a tickable list
    if(prefs?.showEvents!=false){
        NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(local(fa,"Today","کارهای امروز"),style=MaterialTheme.typography.titleLarge)
                val loaded=data
                if(loaded==null)LinearProgressIndicator(Modifier.fillMaxWidth())
                else{
                    val events=loaded.events
                    if(events==null)Text(local(fa,"Calendar unavailable.","تقویم در دسترس نیست."),color=MaterialTheme.colorScheme.error)
                    else events.take(4).forEach{e->
                        val at=e.startMinute?.let{ClockFormat.digits(String.format(Locale.ROOT,"%02d:%02d",it/60,it%60),digits)}?:local(fa,"All day","تمام روز")
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            Text(at,style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
                            Text(e.title,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if(!events.isNullOrEmpty())HorizontalDivider()
                    val tasks=loaded.tasks
                    if(tasks==null)Text(local(fa,"Could not read tasks.","کارها خونده نشدن."),color=MaterialTheme.colorScheme.error)
                    else if(tasks.isEmpty())Text(local(fa,"Nothing left for today.","برای امروز کاری نمونده."),style=MaterialTheme.typography.bodyMedium)
                    else tasks.forEach{row->key(row.task.id){
                        Row(Modifier.fillMaxWidth().clickable{onRoute(ClockRoute.CALENDAR)},verticalAlignment=Alignment.CenterVertically){
                            Checkbox(false,onCheckedChange={done(row)},enabled=!busy&&(!row.recurring||row.occurrence!=null))
                            Text(row.task.title,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge)
                            if(row.task.id in loaded.overdue)Text(local(fa,"Late","عقب‌افتاده"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.error)
                        }
                    }}
                }
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    OutlinedTextField(quick,{quick=it.take(150)},placeholder={Text(local(fa,"New task…","کار جدید…"))},singleLine=true,
                        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={add()}),modifier=Modifier.weight(1f))
                    NeoButton(onClick={add()},enabled=quick.isNotBlank()&&!busy){Text(local(fa,"Add","افزودن"))}
                }
                if(message.isNotBlank())Text(message,color=MaterialTheme.colorScheme.error)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    TextButton(onClick=onCalendarToday){Text(local(fa,"Calendar","تقویم"))}
                    TextButton(onClick={onAction(EntryAction.NEW_EVENT)}){Text(local(fa,"New event","رویداد جدید"))}
                }
            }
        }
        val habits=data?.habits
        if(!habits.isNullOrEmpty()){
            NeoCard(Modifier.fillMaxWidth(),onClick={onAction(EntryAction.HABITS)}){
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text(local(fa,"Habits","عادت‌ها"),style=MaterialTheme.typography.titleMedium)
                    habits.forEach{item->
                        Text(item.habit.title+(if(item.today.rest)local(fa," · rest day"," · استراحت")else if(item.progress.reached)local(fa," · done"," · انجام شد")else ""),style=MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress={item.progress.ratio},modifier=Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
    if(prefs?.showCountdowns!=false)ir.clockapp.feature.tools.CountdownPanel(fa,compact=true,onManage={onAction(EntryAction.COUNTDOWNS)})
    if(prefs?.showProgress!=false)ir.clockapp.feature.activity.MissionTodaySummary(fa){onRoute(ClockRoute.MISSIONS)}
    if(prefs!=null)HomeCustomization(fa,prefs,onPreferences)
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

@Composable private fun RunningFocus(fa:Boolean,onOpen:()->Unit){
    val c=LocalContext.current
    val revision by FocusRepository.revision.collectAsState()
    var session by remember{mutableStateOf<FocusSession?>(null)}
    val now=clockNow(false)
    LaunchedEffect(revision){
        try{session=FocusRepository.snapshot(c)}
        catch(e:CancellationException){throw e}catch(_:Exception){session=null}
    }
    session?.let{s->
        val elapsed=remember(now,revision){android.os.SystemClock.elapsedRealtime()}
        val live=FocusPolicy.advance(s,remember(now,revision){FocusRepository.now(c)}.copy(elapsed=elapsed.coerceAtLeast(0)))
        NeoCard(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.secondaryContainer,onClick=onOpen){
            Column(Modifier.padding(14.dp)){
                Text(s.title,style=MaterialTheme.typography.titleMedium)
                Text((if(live.status==FocusStatus.PAUSED)local(fa,"Focus paused","تمرکز در مکث")else local(fa,"Focusing","در حال تمرکز"))+" · "+
                    focusDuration(live.current.durationMs?.minus(live.phaseMs)?:live.phaseMs,fa),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}
