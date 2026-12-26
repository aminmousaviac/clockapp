package ir.clockapp.feature.habits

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
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.calendar.PlannerDatePicker
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import ir.clockapp.feature.planner.plannerDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

private fun periodTitle(p:GoalPeriod,fa:Boolean)=when(p){
    GoalPeriod.DAY->local(fa,"Daily","روزانه")
    GoalPeriod.WEEK->local(fa,"Weekly","هفتگی")
    GoalPeriod.MONTH->local(fa,"Monthly","ماهانه")
}
internal fun amount(v:Long,u:HabitUnit,fa:Boolean):String {
    val value=if(u==HabitUnit.COUNT)v.toString()else if(v%60==0L)(v/60).toString()else "${v/60}:${(v%60).toString().padStart(2,'0')}"
    return ClockFormat.digits(value,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)+" "+
        if(u==HabitUnit.COUNT)local(fa,"times","بار")else local(fa,"min","دقیقه")
}
@Composable internal fun ProgressBlock(fa:Boolean,item:HabitSummary){
    val p=item.progress;val h=item.habit
    Text(periodTitle(h.period,fa),style=MaterialTheme.typography.labelLarge)
    Text(amount(p.recorded,h.unit,fa)+" / "+amount(p.target,h.unit,fa),style=MaterialTheme.typography.titleLarge)
    LinearProgressIndicator(progress={p.ratio},modifier=Modifier.fillMaxWidth())
    Text(plannerDate(p.from,fa)+" – "+plannerDate(p.through,fa),style=MaterialTheme.typography.bodySmall)
    Text(when{
        h.archived->local(fa,"Archived","بایگانی‌شده")
        h.paused->local(fa,"Paused","در مکث")
        item.today.rest->local(fa,"Rest day","روز استراحت")
        p.target==0L->local(fa,"No scheduled days this period","در این دوره روز برنامه‌ریزی‌شده‌ای نیست")
        p.reached->local(fa,"Goal reached","هدف محقق شد")
        !h.scheduled(item.today.date)->local(fa,"Not scheduled today","امروز در برنامه نیست")
        else->local(fa,"In progress","در مسیر هدف")
    },style=MaterialTheme.typography.bodySmall)
}
@Composable internal fun HabitsScreen(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val now=ir.clockapp.feature.clock.clockNow(false)
    val today=java.time.Instant.ofEpochMilli(now).atZone(AppTime.localZone(java.time.Instant.ofEpochMilli(now))).toLocalDate()
    val revision by HabitRepository.revision.collectAsState()
    var archive by rememberSaveable{mutableStateOf(false)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var retry by remember{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<HabitSummary>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    var detailId by rememberSaveable{mutableStateOf<String?>(null)}
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var isNew by rememberSaveable{mutableStateOf(false)}
    var editValue by remember{mutableStateOf<Habit?>(null)}
    var editFailed by remember{mutableStateOf(false)}
    var editRetry by remember{mutableIntStateOf(0)}
    LaunchedEffect(archive,offset,revision,retry,today){
        page=null;failed=false
        try{page=HabitRepository.page(c,today,archive,offset)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    LaunchedEffect(editId,editRetry){
        editValue=null;editFailed=false
        val id=editId?:return@LaunchedEffect
        if(isNew)editValue=Habit(id,local(fa,"New habit","عادت جدید"),HabitUnit.COUNT,1,start=today)
        else try{editValue=HabitRepository.get(c,id,today)?.habit;editFailed=editValue==null}
        catch(e:CancellationException){throw e}catch(_:Exception){editFailed=true}
    }
    fun mutate(block:suspend ()->Unit){
        if(busy)return;busy=true;error=""
        scope.launch{try{block()}catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Could not save progress.","ثبت پیشرفت ناموفق بود.")}finally{busy=false}}
    }
    NeoButton(onClick={isNew=true;editId=UUID.randomUUID().toString()},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),enabled=!busy){
        Text(local(fa,"New habit or goal","عادت یا هدف جدید"))
    }
    SettingsGroup(local(fa,"Habits & goals","عادت‌ها و اهداف"),local(fa,"Choose your own rhythm. Rest is part of the plan.","ریتم خودت را انتخاب کن؛ استراحت هم بخشی از برنامه است.")){
        CheckOption(local(fa,"Show archived habits","نمایش عادت‌های آرشیوشده"),archive,{archive=it;offset=0})
        if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Habits unavailable","عادت‌ها در دسترس نیستند"),
            local(fa,"Saved progress was not reset.","پیشرفت ذخیره‌شده بازنشانی نشده است."),local(fa,"Retry","تلاش مجدد"),{retry++})
        else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
        page?.let{p->
            if(p.items.isEmpty())StatusNotice(NoticeKind.INFO,local(fa,"No habits here yet.","هنوز عادتی در این بخش نیست."),if(archive)local(fa,"Archived habits appear here.","عادت‌های بایگانی‌شده اینجا نمایش داده می‌شوند.")else local(fa,"Create a small daily or weekly goal to get started.","با یک هدف کوچک روزانه یا هفتگی شروع کن."))
            p.items.forEach{item->key(item.habit.id){
                val h=item.habit
                NeoPanel(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        Text(h.title,style=MaterialTheme.typography.titleMedium)
                        ProgressBlock(fa,item)
                        Text(local(fa,"Today: ","امروز: ")+amount(item.today.amount,h.unit,fa),style=MaterialTheme.typography.bodyMedium)
                        val can=HabitPolicy.canRecord(h,today,today,item.today.rest)
                        ActionPair(if(h.unit==HabitUnit.COUNT)local(fa,"+1","۱+ بار")else local(fa,"+5 min","۵+ دقیقه"),{
                            mutate{
                                HabitRepository.addManual(c,h.id,today,if(h.unit==HabitUnit.COUNT)1 else 300)
                            }
                        },local(fa,"Details & history","جزئیات و تاریخچه"),{detailId=h.id},can&&!busy,!busy)
                    }
                }
            }}
            if(p.total>PlannerLimits.PAGE_SIZE)ActionPair(local(fa,"Next page","صفحه بعد"),{offset=p.offset+PlannerLimits.PAGE_SIZE},
                local(fa,"Previous page","صفحه قبل"),{offset=(p.offset-PlannerLimits.PAGE_SIZE).coerceAtLeast(0)},p.hasMore,p.offset>0)
        }
        if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
    }
    detailId?.let{id->key(id){
        HabitDetail(fa,id,today,{detailId=null}){isNew=false;editId=id}
    }}
    editId?.let{id->key(id){
        val h=editValue
        if(h!=null)HabitEditor(fa,h,isNew,{editId=null},{editId=null;offset=0})
        else AlertDialog(onDismissRequest={editId=null},title={Text(local(fa,"Open habit","بازکردن عادت"))},
            text={if(editFailed)Text(local(fa,"Habit unavailable.","عادت در دسترس نیست."))else LinearProgressIndicator(Modifier.fillMaxWidth())},
            confirmButton={if(editFailed)TextButton(onClick={editRetry++}){Text(local(fa,"Retry","تلاش مجدد"))}},
            dismissButton={TextButton(onClick={editId=null}){Text(local(fa,"Close","بستن"))}})
    }}
}
@Composable private fun HabitEditor(fa:Boolean,initial:Habit,isNew:Boolean,onClose:()->Unit,onSaved:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var title by rememberSaveable(initial.id){mutableStateOf(if(isNew)"" else initial.title)}
    var unit by rememberSaveable(initial.id){mutableStateOf(initial.unit.name)}
    var target by rememberSaveable(initial.id){mutableStateOf((if(initial.unit==HabitUnit.TIME)initial.target/60 else initial.target).toString())}
    var period by rememberSaveable(initial.id){mutableStateOf(initial.period.name)}
    var days by rememberSaveable(initial.id){mutableIntStateOf(initial.weekdays)}
    var solar by rememberSaveable(initial.id){mutableStateOf(initial.solarMonth)}
    var start by rememberSaveable(initial.id){mutableStateOf(initial.start.toString())}
    var pick by rememberSaveable{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    val value=runCatching{initial.copy(title=title.trim(),unit=HabitUnit.valueOf(unit),
        target=habitTarget(initial,HabitUnit.valueOf(unit),target),
        period=GoalPeriod.valueOf(period),weekdays=days,solarMonth=solar,start=LocalDate.parse(start))}.getOrNull()
    var exiting by rememberSaveable{mutableStateOf(false)}
    val dirty=value!=initial
    fun close(){if(!busy){if(dirty)exiting=true else onClose()}}
    fun saveHabit(){
        if(busy || !(value!=null))return

        value?.let{h->busy=true;error="";scope.launch{
            try{HabitRepository.save(c,h);onSaved()}
            catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Could not save goal. Check the fields.","ذخیره هدف ناموفق بود؛ فیلدها را بررسی کن.")}
            finally{busy=false}
        }}
    }
    if(exiting)ir.clockapp.core.designsystem.DraftExit(fa,value!=null&&!busy,{exiting=false;saveHabit()},{exiting=false;onClose()},{exiting=false})
    ChallengeFullPage(local(fa,"Habit or goal","عادت یا هدف"),fa,::close){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            FormActions(local(fa,"Save","ذخیره"),::saveHabit,local(fa,"Cancel","انصراف"),::close,enabled=value!=null,busy=busy)
        }){
            OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"What do you want to practice?","چه عادتی می‌خواهی داشته باشی؟"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            if(isNew){
                GoalChoice(local(fa,"Number of times","تعداد دفعات"),local(fa,"For example, read 1 time","مثلاً یک نوبت مطالعه"),unit==HabitUnit.COUNT.name,{if(unit!=HabitUnit.COUNT.name){unit=HabitUnit.COUNT.name;target="1"}})
                GoalChoice(local(fa,"Time","مدت‌زمان"),local(fa,"For example, 30 minutes","مثلاً ۳۰ دقیقه"),unit==HabitUnit.TIME.name,{if(unit!=HabitUnit.TIME.name){unit=HabitUnit.TIME.name;target="30"}})
            }
            OutlinedTextField(target,{target=ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(6)},label={
                Text(if(unit==HabitUnit.TIME.name)local(fa,"Target in minutes","هدف به دقیقه")else local(fa,"Target count","تعداد هدف"))
            },singleLine=true,modifier=Modifier.fillMaxWidth())
            ChoiceMenu(GoalPeriod.valueOf(period),GoalPeriod.entries,{periodTitle(it,fa)}){period=it.name}
            Text(local(fa,"Weekly goals use Saturday to Friday. The target is a total for the chosen period.","هفته از شنبه تا جمعه است؛ هدف، مجموع دوره انتخابی است."),style=MaterialTheme.typography.bodySmall)
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Schedule","روزهای برنامه"),if(days==127)local(fa,"Every day","هر روز")else local(fa,"Selected days","روزهای انتخابی")){
                listOf(java.time.DayOfWeek.SATURDAY,java.time.DayOfWeek.SUNDAY,java.time.DayOfWeek.MONDAY,java.time.DayOfWeek.TUESDAY,java.time.DayOfWeek.WEDNESDAY,java.time.DayOfWeek.THURSDAY,java.time.DayOfWeek.FRIDAY).forEach{d->
                    val bit=1 shl(d.value-1)
                    CheckOption(d.getDisplayName(java.time.format.TextStyle.FULL,if(fa)java.util.Locale.forLanguageTag("fa")else java.util.Locale.ENGLISH),days and bit!=0,{on->days=if(on)days or bit else days and bit.inv()})
                }
                NeoOutlinedButton(onClick={pick=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Start: ","شروع: ")+plannerDate(LocalDate.parse(start),fa))}
                if(period==GoalPeriod.MONTH.name)CheckOption(local(fa,"Use Solar Hijri months","ماه‌های شمسی"),solar,{solar=it})
                Text(local(fa,"Changing the schedule or target changes the displayed progress calculation, not your original entries.","تغییر برنامه یا هدف، محاسبه پیشرفت را تغییر می‌دهد؛ ثبت‌های اصلی باقی می‌مانند."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(pick)PlannerDatePicker(fa,LocalDate.parse(start),fa,{pick=false}){start=it.toString();pick=false}
}

internal fun habitTarget(initial:Habit,unit:HabitUnit,raw:String):Int{
    val entered=requireNotNull(raw.toIntOrNull())
    if(unit!=HabitUnit.TIME)return entered
    if(initial.unit==unit && initial.target/60==entered)return initial.target
    return Math.multiplyExact(entered,60)
}
