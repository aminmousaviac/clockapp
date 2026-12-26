package ir.clockapp.feature.planner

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
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.calendar.PlannerDatePicker
import ir.clockapp.feature.calendar.PlannerEditor
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private fun scopeTitle(s:SearchScope,fa:Boolean)=when(s){
    SearchScope.ACTIVE->local(fa,"Open tasks","کارهای باز")
    SearchScope.DONE->local(fa,"Completed or cancelled","انجام‌شده یا لغوشده")
    SearchScope.ARCHIVE->local(fa,"Archive","آرشیو")
    SearchScope.ALL->local(fa,"All task definitions","همه کارها")
}
private fun sortTitle(s:PlannerSort,fa:Boolean)=when(s){
    PlannerSort.TITLE->local(fa,"Title","عنوان")
    PlannerSort.DUE->local(fa,"Initial due date","مهلت اولیه")
    PlannerSort.PRIORITY->local(fa,"Priority","اولویت")
    PlannerSort.UPDATED->local(fa,"Recently edited","آخرین ویرایش")
}
private fun bulkTitle(s:BulkTaskAction,fa:Boolean)=when(s){
    BulkTaskAction.COMPLETE->local(fa,"Complete definitions","تکمیل کل کار یا سری")
    BulkTaskAction.REOPEN->local(fa,"Reopen definitions","بازگشایی کل کار یا سری")
    BulkTaskAction.ARCHIVE->local(fa,"Archive","آرشیو")
    BulkTaskAction.RESTORE->local(fa,"Restore from archive","خروج از آرشیو")
    BulkTaskAction.MOVE_LIST->local(fa,"Move to list / inbox","انتقال به فهرست / صندوق ورودی")
    BulkTaskAction.DELETE->local(fa,"Delete definitions and history","حذف کار و تاریخچه")
}
@Composable internal fun PlannerSearchScreen(fa:Boolean,onClose:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val revision by PlannerRepository.revision.collectAsState()
    var query by rememberSaveable{mutableStateOf("")}
    var eventsMode by rememberSaveable{mutableStateOf(false)}
    var searchScope by rememberSaveable{mutableStateOf(SearchScope.ACTIVE.name)}
    var priority by rememberSaveable{mutableStateOf("")}
    var sort by rememberSaveable{mutableStateOf(PlannerSort.DUE.name)}
    var listId by rememberSaveable{mutableStateOf<String?>(null)}
    var listTitle by remember{mutableStateOf<String?>(null)}
    var fromRaw by rememberSaveable{mutableStateOf<String?>(null)}
    var throughRaw by rememberSaveable{mutableStateOf<String?>(null)}
    val from=fromRaw?.let(LocalDate::parse);val through=throughRaw?.let(LocalDate::parse)
    val valid=from==null||through==null||through>=from
    var datePicker by rememberSaveable{mutableIntStateOf(0)}
    var listPicker by rememberSaveable{mutableStateOf(false)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var retry by remember{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<PlannerTask>?>(null)}
    var events by remember{mutableStateOf<List<PlannerEvent>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var selected by rememberSaveable{mutableStateOf(arrayListOf<String>())}
    var selecting by rememberSaveable{mutableStateOf(false)}
    var bulk by rememberSaveable{mutableStateOf<String?>(null)}
    var targetList by rememberSaveable{mutableStateOf<String?>(null)}
    var chooseTarget by rememberSaveable{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var message by rememberSaveable{mutableStateOf("")}
    var taskId by rememberSaveable{mutableStateOf<String?>(null)}
    var task by remember{mutableStateOf<TaskDetails?>(null)}
    var taskFailed by remember{mutableStateOf(false)}
    var eventEdit by remember{mutableStateOf<PlannerEvent?>(null)}
    fun reset(){offset=0;selected=arrayListOf();page=null;events=null}
    fun toggle(id:String){
        selected=if(id in selected)ArrayList(selected.filterNot{it==id})else if(selected.size<100)ArrayList(selected+id)else selected
    }
    LaunchedEffect(listId,revision){listTitle=listId?.let{runCatching{PlannerRepository.list(c,it)?.title}.getOrNull()}}
    LaunchedEffect(query,eventsMode,searchScope,priority,sort,listId,fromRaw,throughRaw,offset,revision,retry){
        page=null;events=null;failed=false
        if(!valid)return@LaunchedEffect
        if(query.isNotBlank())delay(250)
        try{
            if(eventsMode)events=PlannerRepository.searchEvents(c,query,from,through)
            else page=PlannerRepository.search(c,PlannerSearchFilter(query,SearchScope.valueOf(searchScope),priority.takeIf{it.isNotBlank()}?.let(TaskPriority::valueOf),listId,from,through,PlannerSort.valueOf(sort)),offset)
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    LaunchedEffect(taskId){task=null;taskFailed=false;taskId?.let{id->
        try{task=PlannerRepository.task(c,id);taskFailed=task==null}catch(e:CancellationException){throw e}catch(_:Exception){taskFailed=true}
    }}
    fun runBulk(action:BulkTaskAction){
        val ids=selected.toSet()
        if(busy||ids.isEmpty())return
        busy=true;message=""
        scope.launch{
            try{PlannerRepository.bulkTasks(c,ids,action,targetList);bulk=null;reset();selecting=false;message=local(fa,"Changes saved.","تغییرات ذخیره شد.")}
            catch(e:CancellationException){throw e}catch(_:Exception){message=local(fa,"Changes not saved. Refresh and retry.","تغییرات ذخیره نشد؛ دوباره تلاش کن.")}
            finally{busy=false}
        }
    }
    ChallengeFullPage(local(fa,"Search & organize","جست‌وجو و سازمان‌دهی"),fa,{if(!busy)onClose()}){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodySmall)
            if(!eventsMode&&selecting){
                Text(local(fa,"${selected.size} selected (max 100)","${selected.size} انتخاب‌شده (حداکثر ۱۰۰)"))
                ActionPair(local(fa,"Bulk actions","عملیات گروهی"),{bulk="CHOOSE"},local(fa,"Cancel selection","لغو انتخاب"),{selected=arrayListOf();selecting=false},selected.isNotEmpty()&&!busy,!busy)
            }
        }){
            TabRow(if(eventsMode)1 else 0){
                Tab(!eventsMode,{eventsMode=false;reset()},text={Text(local(fa,"Tasks","کارها"))})
                Tab(eventsMode,{eventsMode=true;selecting=false;reset()},text={Text(local(fa,"Events","رویدادها"))})
            }
            OutlinedTextField(query,{query=it.take(150);reset()},label={Text(local(fa,"Search titles and notes","جست‌وجوی عنوان و توضیحات"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Filters & sort","فیلتر و مرتب‌سازی")){
                if(!eventsMode){
                    ChoiceMenu(SearchScope.valueOf(searchScope),SearchScope.entries,{scopeTitle(it,fa)}){searchScope=it.name;reset()}
                    ChoiceMenu(PlannerSort.valueOf(sort),PlannerSort.entries,{sortTitle(it,fa)}){sort=it.name;reset()}
                    ChoiceMenu(priority,listOf("")+TaskPriority.entries.map{it.name},{if(it.isEmpty())local(fa,"Any priority","همه اولویت‌ها")else taskPriority(TaskPriority.valueOf(it),fa)}){priority=it;reset()}
                    NeoOutlinedButton(onClick={listPicker=true},modifier=Modifier.fillMaxWidth()){Text(listTitle?:local(fa,"All lists","همه فهرست‌ها"))}
                    Text(local(fa,"Search also covers checklist titles, tags and list names. Dates refer to original task deadlines, not expanded occurrences.","جست‌وجو شامل عنوان زیرکارها، برچسب‌ها و نام فهرست نیز هست. تاریخ‌ها بر اساس مهلت اولیه کارند، نه رخدادهای تکرارشونده."),style=MaterialTheme.typography.bodySmall)
                }else Text(local(fa,"Event date filters match any occurrence in the selected range.","فیلتر تاریخ رویداد، رخدادهای منطبق با بازه را پیدا می‌کند."),style=MaterialTheme.typography.bodySmall)
                NeoOutlinedButton(onClick={datePicker=1},modifier=Modifier.fillMaxWidth()){Text(local(fa,"From: ","از: ")+(from?.let{plannerDate(it,fa)}?:local(fa,"Any date","بدون محدودیت")))}
                NeoOutlinedButton(onClick={datePicker=2},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Through: ","تا: ")+(through?.let{plannerDate(it,fa)}?:local(fa,"Any date","بدون محدودیت")))}
                TextButton(onClick={fromRaw=null;throughRaw=null;priority="";listId=null;sort=PlannerSort.DUE.name;searchScope=SearchScope.ACTIVE.name;reset()}){Text(local(fa,"Reset filters","پاک‌کردن فیلترها"))}
            }
            if(!valid)Text(local(fa,"End date must be on or after start.","تاریخ پایان نباید قبل از شروع باشد."),color=MaterialTheme.colorScheme.error)
            else if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Search unavailable","جست‌وجو ناموفق بود"),local(fa,"Saved data was not reset.","داده‌های ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
            else if(eventsMode){
                val rows=events
                if(rows==null)LinearProgressIndicator(Modifier.fillMaxWidth())
                else{
                    val at=PlannerRepository.pageOffset(rows.size,offset)
                    Text(local(fa,"${rows.size} matching event definitions","${rows.size} رویداد منطبق"))
                    rows.drop(at).take(50).forEach{e->OutlinedCard(onClick={eventEdit=e},modifier=Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp)){Text(e.title,style=MaterialTheme.typography.titleMedium);Text(plannerDate(e.date,fa),style=MaterialTheme.typography.bodySmall)}
                    }}
                    if(rows.size>50)ActionPair(local(fa,"Next page","صفحه بعد"),{offset=at+50},local(fa,"Previous page","صفحه قبل"),{offset=(at-50).coerceAtLeast(0)},(at+50<rows.size),at>0)
                }
            }else{
                val p=page
                if(p==null)LinearProgressIndicator(Modifier.fillMaxWidth())
                else{
                    Text(local(fa,"${p.total} matching tasks","${p.total} کار منطبق"))
                    if(!selecting)TextButton(onClick={selecting=true},enabled=p.items.isNotEmpty()){Text(local(fa,"Select tasks","انتخاب کارها"))}
                    else TextButton(enabled=!busy,onClick={selected=ArrayList((selected+p.items.map{it.id}).distinct().take(100))}){Text(local(fa,"Select this page","انتخاب این صفحه"))}
                    p.items.forEach{t->key(t.id){OutlinedCard(modifier=Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                            if(selecting)CheckOption(t.title,t.id in selected,{toggle(t.id)})else {Text(t.title,style=MaterialTheme.typography.titleMedium);TextButton(enabled=!busy,onClick={taskId=t.id}){Text(local(fa,"Open","بازکردن"))}}
                            Text(taskStatus(t.status,fa)+" · "+taskPriority(t.priority,fa),style=MaterialTheme.typography.bodySmall)
                            t.dueDate?.let{Text(local(fa,"Initial due: ","مهلت اولیه: ")+plannerDate(it,fa),style=MaterialTheme.typography.bodySmall)}
                            if(t.archivedAt!=null)Text(local(fa,"Archived","آرشیوشده"),style=MaterialTheme.typography.bodySmall)
                        }
                    }}}
                    if(p.total>50)ActionPair(local(fa,"Next page","صفحه بعد"),{offset=p.offset+50},local(fa,"Previous page","صفحه قبل"),{offset=(p.offset-50).coerceAtLeast(0)},p.hasMore,p.offset>0)
                }
            }
        }
    }
    if(datePicker!=0)PlannerDatePicker(fa,(if(datePicker==1)from else through)?:AppTime.localDate(),fa,{datePicker=0}){
        if(datePicker==1)fromRaw=it.toString()else throughRaw=it.toString();datePicker=0;reset()
    }
    if(listPicker)ListPicker(fa,listId,{listPicker=false},allLists=true){listId=it;listPicker=false;reset()}
    if(chooseTarget)ListPicker(fa,targetList,{chooseTarget=false;bulk=null}){targetList=it;chooseTarget=false;bulk=BulkTaskAction.MOVE_LIST.name}
    bulk?.let{raw->
        if(raw=="CHOOSE")AlertDialog(onDismissRequest={bulk=null},title={Text(local(fa,"Bulk actions","عملیات گروهی"))},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                BulkTaskAction.entries.forEach{a->TextButton(onClick={if(a==BulkTaskAction.MOVE_LIST){bulk=null;chooseTarget=true}else bulk=a.name}){Text(bulkTitle(a,fa))}}
            }
        },confirmButton={TextButton(onClick={bulk=null}){Text(local(fa,"Close","بستن"))}})
        else{
            val a=BulkTaskAction.valueOf(raw)
            AlertDialog(onDismissRequest={if(!busy)bulk=null},title={Text(bulkTitle(a,fa))},text={Column{
                Text(local(fa,"Apply to ${selected.size} whole task definitions, including repeating series. This does not select individual occurrences.","روی ${selected.size} تعریف کامل کار، از جمله کل سری‌های تکرارشونده اعمال می‌شود؛ نه فقط یک رخداد."))
                if(a==BulkTaskAction.DELETE)Text(local(fa,"Deletion also removes checklist and occurrence history.","حذف، چک‌لیست و تاریخچه رخدادها را نیز پاک می‌کند."),color=MaterialTheme.colorScheme.error)
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                if(message.isNotBlank())Text(message)
            }},confirmButton={TextButton(enabled=!busy,onClick={runBulk(a)}){Text(local(fa,"Confirm","تأیید"))}},
                dismissButton={TextButton(enabled=!busy,onClick={bulk=null}){Text(local(fa,"Cancel","انصراف"))}})
        }
    }
    taskId?.let{id->key(id){val d=task
        if(d!=null)TaskEditor(fa,d,false,{taskId=null},{taskId=null;reset()})
        else AlertDialog(onDismissRequest={taskId=null},title={Text(local(fa,"Open task","بازکردن کار"))},
            text={if(taskFailed)Text(local(fa,"Task unavailable.","کار در دسترس نیست."))else LinearProgressIndicator(Modifier.fillMaxWidth())},
            confirmButton={TextButton(onClick={taskId=null}){Text(local(fa,"Close","بستن"))}})
    }}
    eventEdit?.let{e->key(e.id){PlannerEditor(fa,e,fa,{if(!busy)eventEdit=null},busy=busy,saveStatus=message){value->
        if(!busy){busy=true;message="";scope.launch{
            try{withContext(Dispatchers.IO){PlannerStore.save(c,value);PlannerReminderScheduler.changed(c)};eventEdit=null;reset()}
            catch(x:CancellationException){throw x}catch(_:Exception){message=local(fa,"Could not save or refresh the event.","ذخیره یا به‌روزرسانی زمان‌بندی رویداد ناموفق بود.")}
            finally{busy=false}
        }}
    }}}
}
