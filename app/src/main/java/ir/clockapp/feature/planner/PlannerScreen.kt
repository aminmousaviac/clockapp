package ir.clockapp.feature.planner

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.SpotlightStep
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.calendar.CalendarScreen
import ir.clockapp.feature.habits.HabitsScreen
import ir.clockapp.feature.onboarding.spotlightAnchor
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

/** The legacy calendar remains a real tab, not a second store. */
@Composable fun PlannerScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean=false,
    openNewTask:Boolean=false,openHabits:Boolean=false,entryTaskId:String?=null,entrySerial:Int=0,onEntryConsumed:()->Unit={},onFocus:(()->Unit)?=null,requestedSection:String?=null,onCountdown:(()->Unit)?=null,onPrayer:(LocalDate)->Unit){
    var tab by rememberSaveable{mutableIntStateOf(if(initialDate!=null||openNewEvent)1 else 0)}
    var rawDate by rememberSaveable{mutableStateOf((initialDate?:AppTime.localDate()).toString())}
    var taskView by rememberSaveable{mutableStateOf(TaskView.ALL.name)}
    var viewSerial by rememberSaveable{mutableIntStateOf(0)}
    val holder=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    LaunchedEffect(initialDate,entrySerial){
        if(initialDate!=null)rawDate=initialDate.toString()
        if(openHabits)tab=2
        else if(openNewTask||entryTaskId!=null)tab=0
        else if(initialDate!=null)tab=1
    }
    LaunchedEffect(openNewEvent,openNewTask,entryTaskId,openHabits){
        if(openHabits){tab=2;onEntryConsumed()}
        else if(openNewTask||entryTaskId!=null)tab=0
        else if(openNewEvent)tab=1
    }
    val date=LocalDate.parse(rawDate)
    var tools by rememberSaveable{mutableStateOf("")}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        NeoOutlinedButton(onClick={tools="SEARCH"},modifier=Modifier.weight(1f)){Text(local(fa,"Search","جست‌وجو"))}
        if(onFocus!=null)NeoButton(onClick=onFocus,modifier=Modifier.weight(1f)){Text(local(fa,"Focus","تمرکز"))}
    }
    NeoTabs(listOf(local(fa,"Tasks","کارها"),local(fa,"Calendar","تقویم"),local(fa,"Habits","عادت‌ها")),tab,
        Modifier.spotlightAnchor(SpotlightStep.CALENDAR)){tab=it}
    LaunchedEffect(requestedSection){
        when(requestedSection){
            "calendar" -> tab=1
            "tasks" -> tab=0
            "ics" -> tools="ICS"
            else -> return@LaunchedEffect
        }
        onEntryConsumed()
    }
    if(tools=="SEARCH")PlannerSearchScreen(fa){tools=""}
    if(tools=="ICS")PlannerIcsScreen(fa){tools=""}
    if(tab==0)holder.SaveableStateProvider("planner-tasks-$viewSerial"){
        TaskBrowser(fa,date,TaskView.valueOf(taskView),openNewTask,entryTaskId,onEntryConsumed){rawDate=it.toString()}
    }else if(tab==2)holder.SaveableStateProvider("planner-habits"){
        HabitsScreen(fa)
    }else holder.SaveableStateProvider("planner-calendar"){
        CalendarScreen(fa,initialDate=date,openNewEvent=openNewEvent,onEntryConsumed=onEntryConsumed,onPrayer=onPrayer,
            onTasksForDate={d->
                holder.removeState("planner-tasks-$viewSerial")
                rawDate=d.toString();taskView=TaskView.TODAY.name;viewSerial++;tab=0
            })
    }
    if(tab==1){
        if(onCountdown!=null)NeoOutlinedButton(onClick=onCountdown,modifier=Modifier.fillMaxWidth()){Text(local(fa,"Event countdowns","شمارش معکوس رویدادها"))}
        NeoOutlinedButton(onClick={tools="ICS"},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Calendar files","فایل تقویم"))}
    }
}
@Composable internal fun TaskDayPreview(fa:Boolean,date:LocalDate,onOpen:()->Unit){
    val c=LocalContext.current;val revision by PlannerRepository.revision.collectAsState()
    var page by remember{mutableStateOf<TaskViewPage?>(null)}
    var failed by remember{mutableStateOf(false)}
    LaunchedEffect(date,revision){
        page=null;failed=false
        try{page=PlannerRepository.browse(c,TaskView.TODAY,date,limit=3)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    SettingsGroup(local(fa,"Tasks for this day","کارهای این روز")){
        when{
            failed->Text(local(fa,"Task information unavailable.","اطلاعات کارها در دسترس نیست."))
            page==null->LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.rows.isNullOrEmpty()->Text(local(fa,"No unfinished tasks on this day.","کار انجام‌نشده‌ای برای این روز نیست."))
            else->page?.rows?.forEach{row->Text(row.task.title+(row.due?.let{" · "+plannerDate(it,fa)}?:""))}
        }
        TextButton(onClick=onOpen){Text(if(page?.nextCursor!=null)local(fa,"View all tasks for this day","مشاهده همه کارهای این روز")else local(fa,"Manage tasks for this day","مدیریت کارهای این روز"))}
    }
}
