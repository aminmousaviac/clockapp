package ir.clockapp.feature.activity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.focus.FocusRepository
import ir.clockapp.feature.clock.clockNow
import ir.clockapp.feature.music.ChoiceMenu
import ir.clockapp.feature.planner.plannerDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.engine.smartwake.WakeProfile
import kotlinx.coroutines.launch
import java.time.LocalDate

internal fun missionName(m:MissionMetric,fa:Boolean)=when(m){
    MissionMetric.WAKE_DAYS->local(fa,"Wake on your target","بیداری مطابق هدف")
    MissionMetric.CHALLENGE_DAYS->local(fa,"Wake-up challenges","چالش‌های بیدارباش")
    MissionMetric.TASKS->local(fa,"Finish tasks","تکمیل کارها")
    MissionMetric.FOCUS_MINUTES->local(fa,"Focus time","زمان تمرکز")
    MissionMetric.HABIT_PERCENT->local(fa,"Habit practice days","روزهای فعالیت عادت")
}
private fun cycleName(c:MissionCycle,fa:Boolean)=when(c){MissionCycle.DAY->local(fa,"Daily","روزانه");MissionCycle.WEEK->local(fa,"Weekly","هفتگی");MissionCycle.MONTH->local(fa,"Monthly","ماهانه")}
private fun num(n:Long,fa:Boolean)=ClockFormat.digits(n.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
private fun stateName(s:MissionState,fa:Boolean)=when(s){
    MissionState.IN_PROGRESS->local(fa,"In progress","در مسیر")
    MissionState.REACHED->local(fa,"Goal reached","هدف محقق شد")
    MissionState.REST->local(fa,"Rest / off schedule","استراحت / خارج برنامه")
    MissionState.DECLINED->local(fa,"Declined","ردشده")
    MissionState.ENDED->local(fa,"Period ended","دوره پایان یافت")
    MissionState.NOT_STARTED->local(fa,"Check device time","زمان دستگاه را بررسی کن")
}
private fun unit(m:MissionMetric,fa:Boolean)=when(m){
    MissionMetric.TASKS->local(fa,"tasks","کار")
    MissionMetric.FOCUS_MINUTES->local(fa,"min","دقیقه")
    else->local(fa,"days","روز")
}
private fun description(d:MissionDefinition,fa:Boolean)=when(d.metric){
    MissionMetric.WAKE_DAYS->local(fa,"Days with a verified confirmation within ±5 min of the selected alarm target.","روزهای تأیید معتبر بیداری در محدوده ۵ دقیقه قبل یا بعد از هدف زنگ.")
    MissionMetric.CHALLENGE_DAYS->local(fa,"At most one day per real wake-up challenge.","هر روز دارای چالش واقعی بیدارباش، فقط یک بار شمارش می‌شود.")
    MissionMetric.TASKS->local(fa,"Completed tasks or individual recurring occurrences.","کارهای تکمیل‌شده یا رخدادهای مستقل کارهای تکرارشونده.")
    MissionMetric.FOCUS_MINUTES->local(fa,"Measured work time; excludes rest and pauses.","زمان ثبت‌شده تمرکز، بدون مکث و استراحت.")
    MissionMetric.HABIT_PERCENT->local(fa,"Percentage of eligible days with manual habit activity, not the habit's quantity target.","درصد روزهای واجد شرایط با ثبت دستی عادت؛ نه درصد مقدار هدف خود عادت.")
}
@Composable internal fun MissionsScreen(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val activity by ActivityRepository.revision.collectAsState()
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    val rev by MissionRepository.revision.collectAsState()
    val alarmRevision by ir.clockapp.engine.alarm.AlarmEngine.revision.collectAsState()
    var wakeIds by remember{mutableStateOf<Set<String>?>(null)}
    LaunchedEffect(alarmRevision){
        try{wakeIds=withContext(Dispatchers.IO){WakeStore.profiles(c).map{it.id}.toSet()}}
        catch(e:CancellationException){throw e}catch(_:Exception){wakeIds=null}
    }
    val tick=clockNow(false)
    var board by remember{mutableStateOf<MissionBoard?>(null)}
    var history by remember{mutableStateOf<List<MissionProgress>>(emptyList())}
    var historyOpen by rememberSaveable{mutableStateOf(false)}
    var section by rememberSaveable{mutableIntStateOf(0)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    var edit by rememberSaveable{mutableStateOf<String?>(null)}
    var decline by rememberSaveable{mutableStateOf<String?>(null)}
    var rest by rememberSaveable{mutableStateOf<String?>(null)}
    LaunchedEffect(activity,planner,focus,rev,tick,retry,historyOpen,offset){
        try{
            board=MissionRepository.board(c)
            history=if(historyOpen)MissionRepository.history(c,offset)else emptyList()
            failed=false
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    fun write(block:suspend ()->Unit,onSuccess:()->Unit={}){
        if(busy)return;busy=true;error=""
        scope.launch{
            try{block();onSuccess();retry++}catch(e:CancellationException){throw e}
            catch(_:Exception){error=local(fa,"Could not save. Try again.","ذخیره ناموفق بود؛ دوباره تلاش کن.")}
            finally{busy=false}
        }
    }
    Text(local(fa,"Your progress","مسیر پیشرفت من"),style=MaterialTheme.typography.headlineSmall)
    Text(local(fa,"Choose what matters to you. Rest is part of the plan; no penalties or lost access.","فقط هدف‌های مورد نیاز خودت را انتخاب کن. استراحت بخشی از برنامه است؛ بدون جریمه یا محدودیت امکانات."))
    if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Missions unavailable","مأموریت‌ها در دسترس نیستند"),
        local(fa,"Saved progress was not reset.","پیشرفت ذخیره‌شده بازنشانی نشده است."),local(fa,"Retry","تلاش مجدد"),{retry++})
    else if(board==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    board?.let{b->
        if(!b.enabled){
            StatusNotice(NoticeKind.INFO,local(fa,"Optional rewards are off","سیستم پیشرفت غیرفعال است"),
                local(fa,"Enable rewards first; activity before opt-in will not earn mission progress.","ابتدا سیستم پیشرفت را فعال کن؛ فعالیت قبل از فعال‌سازی در مأموریت محاسبه نمی‌شود."))
            Button(enabled=!busy&&!failed,onClick={write({ActivityRepository.configure(c,true,false)})},modifier=Modifier.fillMaxWidth()){
                Text(local(fa,"Enable progress","فعال‌سازی پیشرفت"))
            }
        }else{
            ScrollableTabRow(selectedTabIndex=section){
                listOf(local(fa,"My path","مسیر من"),local(fa,"Medals","مدال‌ها"),local(fa,"Missions","مأموریت‌ها"),local(fa,"Records","رکوردها")).forEachIndexed{i,title->Tab(selected=section==i,onClick={section=i},text={Text(title)})}
            }
            if(section!=2){AchievementsPanel(fa,section){section=it}}else{
            SectionHeading(local(fa,"Your missions","هدف‌های من"))
            val active=b.current.filter{it.state!=MissionState.DECLINED}
            if(active.isEmpty())Text(local(fa,"No active missions. Select a category below to begin.","مأموریت فعالی نیست؛ برای شروع یکی از دسته‌های زیر را انتخاب کن."))
            MissionCycle.entries.forEach{cycle->
                val items=active.filter{it.period.definition.cycle==cycle}
                if(items.isNotEmpty())SettingsGroup(cycleName(cycle,fa)){
                    items.forEach{p->key(p.period.id){
                        MissionCard(fa,p)
                        if(System.currentTimeMillis() in p.period.acceptedAt until p.period.endAt){
                            ActionPair(local(fa,"Rest days","روزهای استراحت"),{rest=p.period.id},local(fa,"Decline period","رد این دوره"),{decline=p.period.id},!busy&&!failed,!busy&&!failed)
                        }
                    }}
                }
            }
            if(b.current.any{it.state==MissionState.DECLINED})Text(local(fa,"Declined missions will not return in this period.","مأموریت ردشده در همین دوره دوباره پیشنهاد نمی‌شود."),style=MaterialTheme.typography.bodySmall)
            if(b.capacityReached)StatusNotice(NoticeKind.ATTENTION,local(fa,"History capacity reached","ظرفیت تاریخچه پر شده"),local(fa,"Existing missions are kept; new periods cannot be created.","دوره‌های قبلی حفظ شده‌اند؛ ایجاد دوره جدید ممکن نیست."))
            SettingsGroup(local(fa,"Choose your missions","انتخاب مأموریت‌ها")){
                b.definitions.forEach{d->
                    OutlinedCard(Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp)){
                            Text(missionName(d.metric,fa),style=MaterialTheme.typography.titleMedium)
                            Text(cycleName(d.cycle,fa)+" · "+num(d.target.toLong(),fa)+" "+(if(d.metric==MissionMetric.HABIT_PERCENT)"%"else unit(d.metric,fa)),style=MaterialTheme.typography.bodySmall)
                            if(d.metric==MissionMetric.WAKE_DAYS&&d.sourceId!=null&&wakeIds?.let{d.sourceId !in it}==true)
                                Text(local(fa,"Linked alarm unavailable. Choose a new alarm for future periods; past progress stays intact.","زنگ مرتبط در دسترس نیست؛ برای دوره‌های آینده زنگ دیگری انتخاب کن. پیشرفت قبلی حفظ می‌شود."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
                            CheckOption(local(fa,"Enable","فعال"),d.enabled,{on->if(on)edit=d.metric.name else write({MissionRepository.save(c,d.copy(enabled=false))})},enabled=!busy&&!failed)
                            TextButton(enabled=!busy&&!failed,onClick={edit=d.metric.name}){Text(local(fa,"Customize","تنظیم هدف و برنامه"))}
                        }
                    }
                }
                Text(local(fa,"Changes to an active mission's target, period or weekly schedule apply next period. Disabling declines the current period.","تغییر هدف، دوره یا روزهای هفتگی مأموریت فعال از دوره بعد اعمال می‌شود. غیرفعال‌کردن، دوره فعلی را رد می‌کند."),style=MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick={historyOpen=!historyOpen;offset=0}){Text(if(historyOpen)local(fa,"Hide history","پنهان‌کردن تاریخچه")else local(fa,"Mission history","تاریخچه مأموریت‌ها"))}
            if(historyOpen){
                if(history.isEmpty())Text(local(fa,"No recorded past periods on this page.","دوره قبلی ثبت‌شده‌ای در این صفحه نیست."))
                history.forEach{p->key(p.period.id){MissionCard(fa,p)}}
                ActionPair(local(fa,"Older","قدیمی‌تر"),{offset+=20},local(fa,"Newer","جدیدتر"),{offset=(offset-20).coerceAtLeast(0)},history.size==20,offset>0)
            }
            Text(local(fa,"Mission completion currently tracks progress only. XP comes from actual activity; no repeatable mission bonus.","فعلاً تکمیل مأموریت، پیشرفت را ثبت می‌کند. امتیاز از فعالیت واقعی به دست می‌آید؛ پاداش تکرارشونده جداگانه ندارد."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    edit?.let{id->board?.definitions?.firstOrNull{it.metric.name==id}?.let{d->
        MissionEditor(fa,d,{if(!busy)edit=null},busy){value->write({MissionRepository.save(c,value)}){edit=null}}
    }}
    decline?.let{id->AlertDialog(onDismissRequest={if(!busy)decline=null},title={Text(local(fa,"Decline this period?","این دوره رد شود؟"))},
        text={Text(local(fa,"No penalty. Your activities and XP remain. The next period can start normally.","بدون جریمه؛ فعالیت‌ها و امتیازهای تو حفظ می‌شوند. دوره بعدی می‌تواند به‌صورت عادی آغاز شود."))},
        confirmButton={TextButton(enabled=!busy,onClick={write({MissionRepository.decline(c,id)}){decline=null}}){Text(local(fa,"Decline","رد مأموریت"))}},
        dismissButton={TextButton(enabled=!busy,onClick={decline=null}){Text(local(fa,"Cancel","انصراف"))}})}
    rest?.let{id->board?.current?.firstOrNull{it.period.id==id}?.let{p->
        RestDialog(fa,p,busy,{rest=null}){date,on->write({MissionRepository.rest(c,id,date,on)})}
    }}
}
@Composable internal fun MissionCard(fa:Boolean,p:MissionProgress){
    OutlinedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(missionName(p.period.definition.metric,fa),style=MaterialTheme.typography.titleMedium)
            Text(stateName(p.state,fa),color=if(p.state==MissionState.REACHED)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            Text(num(p.value,fa)+" / "+num(p.target,fa)+" "+unit(p.period.definition.metric,fa))
            LinearProgressIndicator(progress={p.ratio},modifier=Modifier.fillMaxWidth())
            Text(plannerDate(p.period.first,fa)+" – "+plannerDate(p.period.last,fa),style=MaterialTheme.typography.bodySmall)
            if(p.period.definition.metric==MissionMetric.HABIT_PERCENT)Text(local(fa,"Target: ","هدف: ")+num(p.period.definition.target.toLong(),fa)+"% · "+num(p.eligibleDays.toLong(),fa)+local(fa," eligible days"," روز واجد شرایط"),style=MaterialTheme.typography.bodySmall)
        }
    }
}
@Composable private fun MissionEditor(fa:Boolean,d:MissionDefinition,onClose:()->Unit,busy:Boolean,onSave:(MissionDefinition)->Unit){
    val c=LocalContext.current
    var cycle by rememberSaveable(d.metric){mutableStateOf(d.cycle.name)}
    var target by rememberSaveable(d.metric){mutableStateOf(d.target.toString())}
    var weekdays by rememberSaveable(d.metric){mutableIntStateOf(d.weekdays)}
    var solar by rememberSaveable(d.metric){mutableStateOf(d.solarMonth)}
    var source by rememberSaveable(d.metric){mutableStateOf(d.sourceId)}
    var picker by rememberSaveable{mutableStateOf(false)}
    var sourceName by remember{mutableStateOf<String?>(null)}
    var checkedSource by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(source){
        sourceName=null;checkedSource=null
        val id=source
        if(id!=null){
            try{
                sourceName=if(d.metric==MissionMetric.WAKE_DAYS)withContext(Dispatchers.IO){WakeStore.profiles(c).firstOrNull{it.id==id}?.title}
                    else HabitRepository.get(c,id,AppTime.localDate())?.habit?.takeUnless{it.archived}?.title
            }catch(e:CancellationException){throw e}catch(_:Exception){sourceName=null}
            checkedSource=id
        }
    }
    val sourceValid=source==null||checkedSource==source&&sourceName!=null
    val selected=MissionCycle.valueOf(cycle)
    val amount=target.toIntOrNull()
    val valid=amount!=null&&amount in 1..MissionCatalog.max(d.metric,selected)&&weekdays!=0
    AlertDialog(onDismissRequest=onClose,title={Text(missionName(d.metric,fa))},text={
        Column(Modifier.heightIn(max=500.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(description(d,fa))
            ChoiceMenu(selected,MissionCycle.entries,{cycleName(it,fa)}){value->
                cycle=value.name
                target=(target.toIntOrNull()?:1).coerceIn(1,MissionCatalog.max(d.metric,value)).toString()
            }
            OutlinedTextField(target,{target=ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(4)},
                label={Text(local(fa,"Target","هدف")+" · "+(if(d.metric==MissionMetric.HABIT_PERCENT)"%"else unit(d.metric,fa)))},
                isError=!valid,supportingText={Text("1 – "+MissionCatalog.max(d.metric,selected))},singleLine=true,modifier=Modifier.fillMaxWidth())
            if(selected==MissionCycle.MONTH)CheckOption(local(fa,"Solar Hijri month","ماه شمسی"),solar,{solar=it})
            DisclosureSection(local(fa,"Scheduled weekdays","روزهای برنامه"),initiallyOpen=true){
                val days=java.time.DayOfWeek.entries.sortedBy{(it.value+1)%7}
                days.forEach{day->
                    val mask=1 shl(day.value-1)
                    CheckOption(WeekdayOrder.full(day.value-1,fa),weekdays and mask!=0,{on->weekdays=if(on)weekdays or mask else weekdays and mask.inv()})
                }
            }
            if(d.metric==MissionMetric.WAKE_DAYS){
                OutlinedButton(onClick={picker=true},modifier=Modifier.fillMaxWidth()){
                    Text(local(fa,"Alarm: ","زنگ: ")+(sourceName?:if(source==null)local(fa,"Any eligible alarm","هر زنگ واجد شرایط")else local(fa,"Unavailable","در دسترس نیست")))
                }
            }
            if(d.metric==MissionMetric.HABIT_PERCENT){
                OutlinedButton(onClick={picker=true},modifier=Modifier.fillMaxWidth()){
                    Text(local(fa,"Habit: ","عادت: ")+(sourceName?:if(source==null)local(fa,"Any habit","هر عادت")else local(fa,"Unavailable","در دسترس نیست")))
                }
            }
            if(source!=null&&checkedSource==source&&!sourceValid)Text(local(fa,"Select an available source or choose Any.","یک منبع در دسترس یا گزینه هر مورد را انتخاب کن."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
            Text(local(fa,"The current period stays unchanged if already started. This schedule is independent of the alarm and habit schedules.","اگر دوره شروع شده باشد، تغییر نمی‌کند. این برنامه مستقل از زمان‌بندی زنگ و عادت‌هاست."),style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(enabled=valid&&sourceValid&&!busy,onClick={onSave(MissionDefinition(d.metric,selected,requireNotNull(amount),weekdays,solar,true,source))}){Text(local(fa,"Save & enable","ذخیره و فعال‌سازی"))}},
        dismissButton={TextButton(enabled=!busy,onClick=onClose){Text(local(fa,"Cancel","انصراف"))}})
    if(picker){
        if(d.metric==MissionMetric.WAKE_DAYS)MissionWakePicker(fa,{picker=false}){source=it;picker=false}
        else MissionHabitPicker(fa,{picker=false}){source=it;picker=false}
    }
}
@Composable private fun MissionHabitPicker(fa:Boolean,onClose:()->Unit,onPick:(String?)->Unit){
    val c=LocalContext.current
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<HabitSummary>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(offset,retry){
        try{page=HabitRepository.page(c,AppTime.localDate(),false,offset);failed=false}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Choose habit","انتخاب عادت"))},text={
        Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
            TextButton(onClick={onPick(null)}){Text(local(fa,"Any habit","هر عادت"))}
            if(failed)TextButton(onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}
            else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.let{p->
                p.items.filter{!it.habit.paused}.forEach{h->OutlinedButton(onClick={onPick(h.habit.id)},modifier=Modifier.fillMaxWidth()){Text(h.habit.title)}}
                ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},p.hasMore,p.offset>0)
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
@Composable private fun RestDialog(fa:Boolean,p:MissionProgress,busy:Boolean,onClose:()->Unit,onToggle:(LocalDate,Boolean)->Unit){
    val today=p.period.date(System.currentTimeMillis())
    val dates=generateSequence(maxOf(today,p.period.date(p.period.acceptedAt))){it.plusDays(1)}.takeWhile{it<=p.period.last}.toList()
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Rest days","روزهای استراحت"))},text={
        Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
            Text(local(fa,"Rest days are excluded from this mission; no changes to alarms or habits. Past days cannot be changed here.","روزهای استراحت از این مأموریت کنار گذاشته می‌شوند؛ زنگ یا عادت تغییر نمی‌کند. روزهای گذشته اینجا قابل تغییر نیستند."))
            dates.filter{p.period.definition.weekdays and (1 shl(it.dayOfWeek.value-1))!=0}.forEach{date->
                CheckOption(plannerDate(date,fa),date in p.restDays,{onToggle(date,it)},enabled=!busy)
            }
        }
    },confirmButton={TextButton(enabled=!busy,onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
@Composable internal fun MissionTodaySummary(fa:Boolean,onOpen:()->Unit){
    val c=LocalContext.current
    val activity by ActivityRepository.revision.collectAsState()
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    val mission by MissionRepository.revision.collectAsState()
    val now=clockNow(false)
    var board by remember{mutableStateOf<MissionBoard?>(null)}
    LaunchedEffect(activity,planner,focus,mission,now){
        try{board=MissionRepository.board(c)}catch(e:CancellationException){throw e}catch(_:Exception){board=null}
    }
    board?.takeIf{it.enabled&&it.definitions.any{d->d.enabled}}?.let{b->
        SettingsGroup(local(fa,"Missions","مأموریت‌ها")){
            val active=b.current.filter{it.state!=MissionState.DECLINED}
            Text(num(active.count{it.state==MissionState.REACHED}.toLong(),fa)+" / "+num(active.size.toLong(),fa)+" "+local(fa,"reached","محقق‌شده"))
            OutlinedButton(onClick=onOpen,modifier=Modifier.fillMaxWidth()){Text(local(fa,"My missions","مأموریت‌های من"))}
        }
    }
}

@Composable private fun MissionWakePicker(fa:Boolean,onClose:()->Unit,onPick:(String?)->Unit){
    val c=LocalContext.current
    var items by remember{mutableStateOf<List<WakeProfile>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(retry){
        try{items=withContext(Dispatchers.IO){WakeStore.profiles(c)};failed=false}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Choose alarm","انتخاب زنگ"))},text={
        Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
            TextButton(onClick={onPick(null)}){Text(local(fa,"Any eligible alarm","هر زنگ واجد شرایط"))}
            if(failed)TextButton(onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}
            else if(items==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            items.orEmpty().forEach{p->OutlinedButton(onClick={onPick(p.id)},modifier=Modifier.fillMaxWidth()){Text(p.title)}}
        }
    },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
