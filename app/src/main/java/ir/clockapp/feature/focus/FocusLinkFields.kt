package ir.clockapp.feature.focus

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
import ir.clockapp.engine.focus.FocusLink
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.planner.ListPicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Reuses real planner IDs, never free-text surrogate links. */
@Composable internal fun FocusLinkFields(fa:Boolean,link:FocusLink,onLink:(FocusLink)->Unit,allowHabit:Boolean=true){
    val c=LocalContext.current
    var picker by rememberSaveable{mutableStateOf("")}
    var taskName by remember{mutableStateOf<String?>(null)}
    var projectName by remember{mutableStateOf<String?>(null)}
    var habitName by remember{mutableStateOf<String?>(null)}
    val rev by PlannerRepository.revision.collectAsState()
    LaunchedEffect(link,rev){
        taskName=link.taskId?.let{runCatching{PlannerRepository.task(c,it)?.task?.title}.getOrNull()}
        projectName=link.projectId?.let{runCatching{PlannerRepository.list(c,it)?.title}.getOrNull()}
        habitName=link.habitId?.let{runCatching{HabitRepository.get(c,it,AppTime.localDate())?.habit?.title}.getOrNull()}
    }
    fun name(id:String?,title:String?)=title?:if(id==null)local(fa,"None","هیچ‌کدام")else local(fa,"Unavailable","در دسترس نیست")
    NeoOutlinedButton(onClick={picker="TASK"},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Task: ","کار: ")+name(link.taskId,taskName))}
    NeoOutlinedButton(onClick={picker="PROJECT"},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Project or list: ","پروژه یا فهرست: ")+name(link.projectId,projectName))}
    if(allowHabit){
        NeoOutlinedButton(onClick={picker="HABIT"},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Goal: ","هدف: ")+name(link.habitId,habitName))}
        Text(local(fa,"A linked time goal receives recorded focus seconds; a count goal receives one completed session. Credit goes to the finish day if eligible.","هدف زمانی، ثانیه‌های تمرکز ثبت‌شده و هدف تعدادی، یک جلسه کامل دریافت می‌کند؛ ثبت در روز پایان و در صورت واجد شرایط بودن انجام می‌شود."),style=MaterialTheme.typography.bodySmall)
    }
    var tags by rememberSaveable{mutableStateOf(link.tags.sorted().joinToString(", "))}
    val tagItems=tags.split(',','،').map{it.trim()}.filter{it.isNotBlank()}.toSet()
    val tagValid=tagItems.size<=20&&tagItems.all{it.length<=50}
    OutlinedTextField(tags,{raw->
        tags=raw.take(1020)
        val items=tags.split(',','،').map{it.trim()}.filter{it.isNotBlank()}.toSet()
        if(items.size<=20&&items.all{it.length<=50})onLink(link.copy(tags=items))
    },label={Text(local(fa,"Tags separated by commas","برچسب‌ها با ویرگول"))},isError=!tagValid,supportingText={Text(if(tagValid)local(fa,"Up to 20 tags of 50 characters","حداکثر ۲۰ برچسب ۵۰ نویسه‌ای")else local(fa,"Invalid tags are not applied.","برچسب‌های نامعتبر اعمال نمی‌شوند."))},modifier=Modifier.fillMaxWidth())
    when(picker){
        "TASK"->FocusTaskPicker(fa,{picker=""}){t->onLink(link.copy(taskId=t?.id,projectId=t?.listId?:link.projectId));picker=""}
        "PROJECT"->ListPicker(fa,link.projectId,{picker=""}){onLink(link.copy(projectId=it));picker=""}
        "HABIT"->FocusHabitPicker(fa,{picker=""}){onLink(link.copy(habitId=it));picker=""}
    }
}
@Composable private fun FocusTaskPicker(fa:Boolean,onClose:()->Unit,onChoose:(PlannerTask?)->Unit){
    val c=LocalContext.current
    var text by rememberSaveable{mutableStateOf("")}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<PlannerTask>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(text,offset,retry){
        page=null;failed=false
        if(text.isNotBlank())delay(250)
        try{page=PlannerRepository.search(c,PlannerSearchFilter(text=text,scope=SearchScope.ACTIVE),offset)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Choose task","انتخاب کار"))},text={
        Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
            OutlinedTextField(text,{text=it.take(150);offset=0},label={Text(local(fa,"Find task","جست‌وجوی کار"))},singleLine=true)
            TextButton(onClick={onChoose(null)}){Text(local(fa,"No linked task","بدون کار مرتبط"))}
            if(failed)TextButton(onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}
            else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.let{p->
                if(p.items.isEmpty())Text(local(fa,"No matching tasks","کاری یافت نشد"))
                p.items.forEach{t->NeoOutlinedButton(onClick={onChoose(t)},modifier=Modifier.fillMaxWidth()){Text(t.title)}}
                if(p.total>50)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},p.hasMore,p.offset>0)
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
@Composable private fun FocusHabitPicker(fa:Boolean,onClose:()->Unit,onChoose:(String?)->Unit){
    val c=LocalContext.current
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<HabitSummary>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(offset,retry){
        page=null;failed=false
        try{page=HabitRepository.page(c,AppTime.localDate(),false,offset)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Choose goal","انتخاب هدف"))},text={
        Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
            TextButton(onClick={onChoose(null)}){Text(local(fa,"No linked goal","بدون هدف مرتبط"))}
            if(failed)TextButton(onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}
            else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.let{p->
                val active=p.items.filter{!it.habit.paused}
                if(active.isEmpty())Text(local(fa,"No active goals here","هدف فعالی در این صفحه نیست"))
                active.forEach{h->NeoOutlinedButton(onClick={onChoose(h.habit.id)},modifier=Modifier.fillMaxWidth()){
                    Text(h.habit.title+" · "+if(h.habit.unit==HabitUnit.TIME)local(fa,"Time","زمانی")else local(fa,"Count","تعدادی"))
                }}
                if(p.total>50)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},p.hasMore,p.offset>0)
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
