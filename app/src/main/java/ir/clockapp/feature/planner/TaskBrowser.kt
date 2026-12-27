package ir.clockapp.feature.planner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.calendar.PlannerDatePicker
import ir.clockapp.feature.habits.RecordTaskHabitDialog
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

internal fun viewTitle(v:TaskView,fa:Boolean)=when(v){
    TaskView.ALL->local(fa,"All open tasks","همه کارهای باز")
    TaskView.TODAY->local(fa,"Selected day","روز انتخاب‌شده")
    TaskView.WEEK->local(fa,"Seven days","هفت روز")
    TaskView.UPCOMING->local(fa,"Next 30 days","۳۰ روز آینده")
    TaskView.OVERDUE->local(fa,"Overdue","عقب‌افتاده")
    TaskView.INBOX->local(fa,"Inbox","صندوق ورودی")
    TaskView.UNSCHEDULED->local(fa,"No date","بدون تاریخ")
    TaskView.DONE->local(fa,"Completed or cancelled","انجام‌شده یا لغوشده")
    TaskView.ARCHIVED->local(fa,"Archive","آرشیو")
}

@Composable internal fun TaskBrowser(fa:Boolean,selectedDate:LocalDate,initialView:TaskView=TaskView.ALL,
    openNew:Boolean=false,entryTaskId:String?=null,onEntryConsumed:()->Unit={},onSelectDate:(LocalDate)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val revision by PlannerRepository.revision.collectAsState()
    var viewName by rememberSaveable(initialView.name){mutableStateOf(initialView.name)}
    val view=TaskView.valueOf(viewName)
    var listId by rememberSaveable{mutableStateOf<String?>(null)}
    var listTitle by remember{mutableStateOf<String?>(null)}
    var cursor by rememberSaveable{mutableStateOf("")}
    var trail by rememberSaveable{mutableStateOf(arrayListOf<String>())}
    var page by remember{mutableStateOf<TaskViewPage?>(null)}
    var late by remember{mutableStateOf<List<TaskViewRow>>(emptyList())}
    var quick by rememberSaveable{mutableStateOf("")}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var message by rememberSaveable{mutableStateOf("")}
    var pickDate by rememberSaveable{mutableStateOf(false)}
    var listPicker by rememberSaveable{mutableStateOf(false)}
    var directory by rememberSaveable{mutableStateOf(false)}
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var newTask by rememberSaveable{mutableStateOf(false)}
    var created by rememberSaveable{mutableLongStateOf(0L)}
    var draftDue by rememberSaveable{mutableStateOf<String?>(null)}
    var draftList by rememberSaveable{mutableStateOf<String?>(null)}
    var editValue by remember{mutableStateOf<TaskDetails?>(null)}
    var editFailed by remember{mutableStateOf(false)}
    var editRetry by remember{mutableIntStateOf(0)}
    var actions by remember{mutableStateOf<TaskViewRow?>(null)}
    var delete by remember{mutableStateOf<TaskViewRow?>(null)}
    var move by remember{mutableStateOf<TaskViewRow?>(null)}
    var exceptionsId by rememberSaveable{mutableStateOf<String?>(null)}
    var habitTask by rememberSaveable{mutableStateOf<String?>(null)}
    fun reset(){cursor="";trail=arrayListOf();page=null}
    fun choose(v:TaskView){viewName=v.name;if(v==TaskView.INBOX)listId=null;reset()}
    fun create(){
        newTask=true;created=System.currentTimeMillis();draftDue=if(view in setOf(TaskView.TODAY,TaskView.WEEK))selectedDate.toString()else null
        draftList=listId;editValue=null;editId=UUID.randomUUID().toString()
    }
    fun open(id:String){newTask=false;editValue=null;editId=id}
    LaunchedEffect(openNew,entryTaskId){
        if(entryTaskId!=null){open(entryTaskId);onEntryConsumed()}
        else if(openNew){create();onEntryConsumed()}
    }
    LaunchedEffect(listId,revision){
        val id=listId
        if(id==null)listTitle=null
        else try{
            val list=PlannerRepository.list(c,id)
            if(list==null){listId=null;reset()}else listTitle=list.title
        }catch(e:CancellationException){throw e}catch(_:Exception){listTitle=local(fa,"Selected list","فهرست انتخاب‌شده")}
    }
    LaunchedEffect(viewName,selectedDate,listId,cursor,revision,retry){
        page=null;failed=false;late=emptyList()
        try{
            // Today's list also carries what is still left over from earlier days.
            if(view==TaskView.TODAY&&selectedDate==AppTime.localDate())late=PlannerRepository.browse(c,TaskView.OVERDUE,selectedDate,listId,"").rows
            page=PlannerRepository.browse(c,view,selectedDate,listId,cursor)
        }
        catch(e:CancellationException){throw e}
        catch(_:Exception){failed=true}
    }
    LaunchedEffect(editId,editRetry){
        editValue=null;editFailed=false
        val id=editId?:return@LaunchedEffect
        if(newTask){
            editValue=TaskDetails(PlannerTask(id,local(fa,"New task","کار جدید"),listId=draftList,
                dueDate=draftDue?.let(LocalDate::parse),createdAt=created))
        }else try{editValue=PlannerRepository.task(c,id);editFailed=editValue==null}
        catch(e:CancellationException){throw e}catch(_:Exception){editFailed=true}
    }
    fun mutate(block:suspend ()->Unit,onSuccess:()->Unit={}){
        if(busy)return;busy=true;message=""
        scope.launch{
            try{block();onSuccess();reset()}
            catch(e:CancellationException){throw e}
            catch(_:Exception){message=local(fa,"Could not save changes. Try again.","ذخیره تغییرات ناموفق بود؛ دوباره تلاش کن.")}
            finally{busy=false}
        }
    }
    fun complete(row:TaskViewRow){
        mutate({
            if(row.recurring){
                val date=requireNotNull(row.occurrence)
                PlannerRepository.setOccurrence(c,row.task.id,TaskOccurrenceOverride(date,TaskOccurrenceStatus.COMPLETED,changedAt=System.currentTimeMillis()))
            }else PlannerRepository.setStatus(c,row.task.id,TaskStatus.COMPLETED)
        }){actions=null}
    }
    fun reopen(row:TaskViewRow){mutate({PlannerRepository.setStatus(c,row.task.id,TaskStatus.OPEN)}){actions=null}}
    fun postpone(row:TaskViewRow,date:LocalDate){
        mutate({
            if(row.recurring){
                val origin=requireNotNull(row.occurrence)
                if(origin==date)PlannerRepository.clearOccurrence(c,row.task.id,origin)
                else PlannerRepository.setOccurrence(c,row.task.id,TaskOccurrenceOverride(origin,TaskOccurrenceStatus.MOVED,date,System.currentTimeMillis()))
            }else{
                val d=requireNotNull(PlannerRepository.task(c,row.task.id));val t=d.task
                val anchor=t.startDate?:t.dueDate
                val shift=if(anchor==null)0 else java.time.temporal.ChronoUnit.DAYS.between(anchor,date)
                PlannerRepository.saveTask(c,d.copy(task=t.copy(startDate=t.startDate?.plusDays(shift),
                    dueDate=if(anchor==null)date else t.dueDate?.plusDays(shift),updatedAt=maxOf(t.updatedAt,System.currentTimeMillis()))))
            }
        }){move=null;actions=null}
    }
    fun add(){
        val name=quick.trim()
        if(name.isEmpty())return
        val now=System.currentTimeMillis()
        val task=PlannerTask(UUID.randomUUID().toString(),name,listId=listId,dueDate=if(view==TaskView.TODAY)selectedDate else null,createdAt=now)
        mutate({PlannerRepository.saveTask(c,TaskDetails(task))}){quick=""}
    }
    NeoTabs(listOf(local(fa,"Today","امروز"),local(fa,"All","همه"),local(fa,"Done","انجام‌شده")),listOf(TaskView.TODAY,TaskView.ALL,TaskView.DONE).indexOf(view)){
        choose(listOf(TaskView.TODAY,TaskView.ALL,TaskView.DONE)[it])
    }
    if(view!=TaskView.DONE&&view!=TaskView.ARCHIVED){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(quick,{quick=it.take(150)},placeholder={Text(local(fa,"New task…","کار جدید…"))},singleLine=true,
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={add()}),modifier=Modifier.weight(1f))
            NeoButton(onClick=::add,enabled=quick.isNotBlank()&&!busy){Text(local(fa,"Add","افزودن"))}
        }
        TextButton(enabled=!busy,onClick=::create){Text(local(fa,"Add with date and details","افزودن با تاریخ و جزئیات"))}
    }
    if(view==TaskView.TODAY)TextButton(onClick={pickDate=true}){Text(plannerDate(selectedDate,fa)+" · "+local(fa,"Another day","روز دیگه"))}
    if(view !in listOf(TaskView.TODAY,TaskView.ALL,TaskView.DONE))Text(viewTitle(view,fa),style=MaterialTheme.typography.titleMedium)
    if(listTitle!=null)TextButton(onClick={listId=null;reset()}){Text(local(fa,"List: ","فهرست: ")+listTitle+local(fa," · show all"," · نمایش همه"))}
    if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Tasks unavailable","کارها در دسترس نیستند"),
        local(fa,"Saved tasks were not reset.","کارهای ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
    else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    page?.let{p->
        val shown=p.rows.map{it.task.id}.toSet()
        val older=late.filter{it.task.id !in shown}
        if(older.isNotEmpty()){
            Text(local(fa,"Left over","عقب‌افتاده"),style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.error)
            older.forEach{row->key("late",row.task.id){TaskRow(fa,row,!busy,{open(row.task.id)},{actions=row;message=""}){complete(row)}}}
            HorizontalDivider()
        }
        if(p.rows.isEmpty()&&older.isEmpty())Text(local(fa,"Nothing here yet.","اینجا هنوز چیزی نیست."),style=MaterialTheme.typography.bodyMedium)
        p.rows.forEach{row->key(row.task.id){
            TaskRow(fa,row,!busy,{open(row.task.id)},{actions=row;message=""}){
                if(row.task.status in setOf(TaskStatus.COMPLETED,TaskStatus.CANCELLED))reopen(row)else complete(row)
            }
        }}
        if(trail.isNotEmpty()||p.nextCursor!=null){
            ActionPair(local(fa,"Next page","صفحه بعد"),{p.nextCursor?.let{trail=ArrayList(trail+cursor);cursor=it}},
                local(fa,"Previous page","صفحه قبل"),{trail.lastOrNull()?.let{cursor=it;trail=ArrayList(trail.dropLast(1))}},
                p.nextCursor!=null,trail.isNotEmpty())
        }
    }
    if(message.isNotBlank())Text(message,color=MaterialTheme.colorScheme.error)
    DisclosureSection(local(fa,"More","بیشتر"),local(fa,"Lists, other views, archive","فهرست‌ها، نماهای دیگه و آرشیو")){
        ChoiceMenu(view,TaskView.entries,{viewTitle(it,fa)},::choose)
        NeoOutlinedButton(onClick={listPicker=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Show one list","نمایش یک فهرست"))}
        NeoOutlinedButton(onClick={directory=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Manage lists & projects","مدیریت فهرست‌ها و پروژه‌ها"))}
    }
    if(pickDate)PlannerDatePicker(fa,selectedDate,fa,{pickDate=false}){onSelectDate(it);reset();pickDate=false}
    if(listPicker)ListPicker(fa,listId,{listPicker=false},allLists=true){listId=it;reset();listPicker=false}
    if(directory)ListDirectory(fa,{directory=false}){listId=it.id;choose(TaskView.ALL);directory=false}
    editId?.let{id->key(id){
        val value=editValue
        if(value!=null)TaskEditor(fa,value,newTask,{editId=null;editValue=null},{editId=null;editValue=null;reset()})
        else AlertDialog(onDismissRequest={editId=null},title={Text(local(fa,"Open task","بازکردن کار"))},
            text={if(editFailed)Text(local(fa,"Task unavailable or deleted.","کار در دسترس نیست یا حذف شده است."))else LinearProgressIndicator(Modifier.fillMaxWidth())},
            confirmButton={if(editFailed)TextButton(onClick={editRetry++}){Text(local(fa,"Retry","تلاش مجدد"))}},
            dismissButton={TextButton(onClick={editId=null}){Text(local(fa,"Close","بستن"))}})
    }}
    actions?.let{row->
        AlertDialog(onDismissRequest={if(!busy)actions=null},title={Text(row.task.title)},text={
            Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
                if(row.recurring&&row.occurrence!=null)Text(local(fa,"Occurrence: ","رخداد: ")+plannerDate(row.actualDate?:row.occurrence,fa))
                TextButton(enabled=!busy,onClick={actions=null;open(row.task.id)}){Text(if(row.recurring)local(fa,"Edit whole series","ویرایش کل سری")else local(fa,"Edit task","ویرایش کار"))}
                if(row.task.archivedAt==null&&row.task.status in setOf(TaskStatus.OPEN,TaskStatus.IN_PROGRESS)){
                    if(!row.recurring||row.occurrence!=null){
                        TextButton(enabled=!busy,onClick={move=row;actions=null}){Text(if(row.recurring)local(fa,"Move occurrence","جابه‌جایی همین رخداد")else local(fa,"Move task date","جابه‌جایی تاریخ کار"))}
                        if(row.recurring&&row.occurrence!=null)TextButton(enabled=!busy,onClick={
                            mutate({PlannerRepository.setOccurrence(c,row.task.id,TaskOccurrenceOverride(row.occurrence,TaskOccurrenceStatus.SKIPPED,changedAt=System.currentTimeMillis()))}){actions=null}
                        }){Text(local(fa,"Skip occurrence","رد همین رخداد"))}
                    }else Text(local(fa,"Choose a date view to complete or move one occurrence.","برای تکمیل یا جابه‌جایی یک رخداد، نمای زمانی را انتخاب کن."),style=MaterialTheme.typography.bodySmall)
                }
                if(row.recurring)TextButton(enabled=!busy,onClick={exceptionsId=row.task.id;actions=null}){Text(local(fa,"Occurrence history / undo","استثناهای رخدادها / بازگردانی"))}
                if(!row.recurring&&row.task.status==TaskStatus.COMPLETED)TextButton(enabled=!busy,onClick={habitTask=row.task.id;actions=null}){Text(local(fa,"Count toward a habit","ثبت در عادت"))}
                if(row.task.status in setOf(TaskStatus.COMPLETED,TaskStatus.CANCELLED))TextButton(enabled=!busy,onClick={reopen(row)}){Text(local(fa,"Reopen","بازگردانی کار"))}
                TextButton(enabled=!busy,onClick={mutate({PlannerRepository.setArchived(c,row.task.id,row.task.archivedAt==null)}){actions=null}}){
                    Text(if(row.task.archivedAt==null)local(fa,"Archive","آرشیو")else local(fa,"Restore from archive","خروج از آرشیو"))
                }
                TextButton(enabled=!busy,onClick={delete=row;actions=null}){Text(local(fa,"Delete task","حذف کار"),color=MaterialTheme.colorScheme.error)}
                if(message.isNotBlank())Text(message,color=MaterialTheme.colorScheme.error)
            }
        },confirmButton={TextButton(enabled=!busy,onClick={actions=null}){Text(local(fa,"Close","بستن"))}})
    }
    move?.let{row->PlannerDatePicker(fa,row.actualDate?:row.task.startDate?:row.task.dueDate?:selectedDate,fa,{if(!busy)move=null}){date->postpone(row,date)}}
    delete?.let{row->AlertDialog(onDismissRequest={if(!busy)delete=null},title={Text(local(fa,"Delete task?","کار حذف شود؟"))},
        text={Column{Text(row.task.title);Text(local(fa,"Deletes the definition, checklist and occurrence history.","تعریف کار، چک‌لیست و سابقه رخدادها حذف می‌شود."));if(message.isNotBlank())Text(message)}},
        confirmButton={TextButton(enabled=!busy,onClick={mutate({PlannerRepository.deleteTask(c,row.task.id)}){delete=null}}){Text(local(fa,"Delete","حذف"))}},
        dismissButton={TextButton(enabled=!busy,onClick={delete=null}){Text(local(fa,"Cancel","انصراف"))}})}
    exceptionsId?.let{id->OccurrenceHistory(fa,id,{exceptionsId=null})}
    habitTask?.let{id->RecordTaskHabitDialog(fa,id,null){habitTask=null}}
}

@Composable private fun TaskRow(fa:Boolean,row:TaskViewRow,enabled:Boolean,onOpen:()->Unit,onActions:()->Unit,onCheck:()->Unit){
    val t=row.task
    val done=t.status==TaskStatus.COMPLETED||t.status==TaskStatus.CANCELLED
    val canCheck=t.archivedAt==null&&(!row.recurring||row.occurrence!=null||done)
    val details=listOfNotNull(
        (row.actualDate?:row.due)?.let{plannerDate(it,fa)},
        t.dueMinute?.let{ir.clockapp.feature.calendar.eventTime(it)},
        if(row.recurring)local(fa,"Repeats","تکرارشونده")else null,
        if(t.priority!=TaskPriority.NONE)taskPriority(t.priority,fa)else null
    ).joinToString(" · ")
    NeoPanel(Modifier.fillMaxWidth()){
        Row(Modifier.fillMaxWidth().clickable(enabled=enabled,onClick=onOpen).padding(horizontal=4.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
            if(canCheck)Checkbox(t.status==TaskStatus.COMPLETED,onCheckedChange={onCheck()},enabled=enabled)
            else Spacer(Modifier.width(48.dp))
            Column(Modifier.weight(1f)){
                Text(t.title,style=MaterialTheme.typography.titleMedium,textDecoration=if(done)TextDecoration.LineThrough else null)
                if(details.isNotBlank())Text(details,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick=onActions,enabled=enabled){Icon(Icons.Default.MoreVert,local(fa,"Task options","گزینه‌های کار"))}
        }
    }
}

@Composable private fun OccurrenceHistory(fa:Boolean,id:String,onClose:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val rev by PlannerRepository.revision.collectAsState()
    var rows by remember{mutableStateOf<List<TaskOccurrenceOverride>?>(null)}
    var habitOccurrence by rememberSaveable{mutableStateOf<String?>(null)}
    var error by remember{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(rev,retry){
        error=false
        try{rows=PlannerRepository.occurrences(c,id)}
        catch(e:CancellationException){throw e}catch(_:Exception){error=true}
    }
    AlertDialog(onDismissRequest={if(!busy)onClose()},title={Text(local(fa,"Occurrence history","استثناهای رخدادها"))},text={
        Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState())){
            if(error)TextButton(onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}
            else if(rows==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            rows?.let{all->
                val at=if(all.isEmpty())0 else offset.coerceAtMost(((all.size-1)/30)*30)
                if(all.isEmpty())Text(local(fa,"No occurrence overrides.","استثنایی ثبت نشده است."))
                all.drop(at).take(30).forEach{row->
                    Text(plannerDate(row.date,fa)+" · "+when(row.status){
                        TaskOccurrenceStatus.COMPLETED->local(fa,"Completed","انجام‌شده")
                        TaskOccurrenceStatus.SKIPPED->local(fa,"Skipped","ردشده")
                        TaskOccurrenceStatus.MOVED->local(fa,"Moved to ","منتقل به ")+plannerDate(requireNotNull(row.movedTo),fa)
                    })
                    if(row.status==TaskOccurrenceStatus.COMPLETED)TextButton(enabled=!busy,onClick={habitOccurrence=row.date.toString()}){Text(local(fa,"Count toward a habit","ثبت در عادت"))}
                    TextButton(enabled=!busy,onClick={busy=true;scope.launch{
                        try{PlannerRepository.clearOccurrence(c,id,row.date)}
                        catch(e:CancellationException){throw e}catch(_:Exception){error=true}
                        finally{busy=false}
                    }}){Text(local(fa,"Restore occurrence","بازگردانی رخداد"))}
                    HorizontalDivider()
                }
                ActionPair(local(fa,"Next page","صفحه بعد"),{offset=at+30},local(fa,"Previous page","صفحه قبل"),{offset=(at-30).coerceAtLeast(0)},firstEnabled = (at + 30 < all.size), secondEnabled = (at > 0))
            }
        }
    },confirmButton={TextButton(enabled=!busy,onClick=onClose){Text(local(fa,"Close","بستن"))}})
    habitOccurrence?.let{raw->RecordTaskHabitDialog(fa,id,LocalDate.parse(raw)){habitOccurrence=null}}
}
