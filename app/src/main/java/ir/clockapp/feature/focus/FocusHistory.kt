package ir.clockapp.feature.focus

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.calendar.EventRepeat
import ir.clockapp.engine.focus.*
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.planner.plannerDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

private fun statusTitle(s:FocusStatus,fa:Boolean)=when(s){
    FocusStatus.COMPLETED->local(fa,"Completed","کامل")
    FocusStatus.ABANDONED->local(fa,"Ended early","پایان زودهنگام")
    FocusStatus.RUNNING->local(fa,"Running","در حال اجرا")
    FocusStatus.PAUSED->local(fa,"Paused","مکث")
}
private fun finishedDay(s:FocusSession)=Instant.ofEpochMilli(requireNotNull(s.finishedAt)).let{it.atZone(AppTime.localZone(it)).toLocalDate()}
@Composable internal fun FocusHistory(fa:Boolean,onOpen:(String)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val rev by FocusRepository.revision.collectAsState()
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<FocusPage<FocusSession>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var message by rememberSaveable{mutableStateOf("")}
    LaunchedEffect(rev,offset,retry){
        failed=false
        try{page=FocusRepository.history(c,offset)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    val write=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri:Uri?->
        if(uri!=null&&!busy){busy=true;message="";scope.launch{
            try{
                val raw=FocusRepository.csv(c)
                withContext(Dispatchers.IO){requireNotNull(c.contentResolver.openOutputStream(uri,"wt")).use{it.write(raw.toByteArray(Charsets.UTF_8))}}
                message=local(fa,"CSV saved.","فایل CSV ذخیره شد.")
            }catch(e:CancellationException){throw e}catch(_:Exception){message=local(fa,"Export failed. Maximum 10,000 sessions; check access.","خروجی ناموفق بود؛ سقف ۱۰ هزار جلسه و دسترسی فایل را بررسی کن.")}finally{busy=false}
        }}
    }
    if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"History unavailable","تاریخچه در دسترس نیست"),local(fa,"Saved data was not reset.","داده‌های ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
    else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    page?.let{p->
        Text(local(fa,"${p.total} recorded sessions","${p.total} جلسه ثبت‌شده"),style=MaterialTheme.typography.titleMedium)
        if(p.items.isEmpty())StatusNotice(NoticeKind.INFO,local(fa,"No sessions yet","هنوز جلسه‌ای ثبت نشده"),local(fa,"Finish a focus session to see it here.","با پایان اولین جلسه، تاریخچه را اینجا می‌بینی."))
        p.items.forEach{s->key(s.id){
            OutlinedCard(onClick={onOpen(s.id)},modifier=Modifier.fillMaxWidth()){
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(s.title,style=MaterialTheme.typography.titleMedium)
                    Text(plannerDate(finishedDay(s),fa)+" · "+statusTitle(s.status,fa),style=MaterialTheme.typography.bodySmall)
                    Text(local(fa,"Focus: ","تمرکز: ")+focusDuration(s.focusMs,fa)+" · "+local(fa,"Rest: ","استراحت: ")+focusDuration(s.restMs,fa))
                }
            }
        }}
        if(p.total>50)ActionPair(local(fa,"Next","بعد"),{offset=p.offset+50},local(fa,"Previous","قبل"),{offset=(p.offset-50).coerceAtLeast(0)},(p.offset+p.items.size<p.total),p.offset>0)
        NeoOutlinedButton(enabled=!busy&&p.total in 1..10_000,onClick={write.launch("sepideh-focus.csv")},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Export history CSV","خروجی CSV تاریخچه"))}
        if(p.total>10_000)Text(local(fa,"CSV export is limited to 10,000 sessions.","خروجی CSV حداکثر ۱۰ هزار جلسه را پشتیبانی می‌کند."),style=MaterialTheme.typography.bodySmall)
    }
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
}
@Composable internal fun FocusHistoryDetail(fa:Boolean,id:String,onClose:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val rev by FocusRepository.revision.collectAsState()
    val plannerRev by PlannerRepository.revision.collectAsState()
    var s by remember{mutableStateOf<FocusSession?>(null)}
    var task by remember{mutableStateOf<TaskDetails?>(null)}
    var goal by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    var edit by rememberSaveable{mutableStateOf(false)}
    var delete by rememberSaveable{mutableStateOf(false)}
    var confirmTask by rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(id,rev,plannerRev,retry){
        failed=false
        try{
            val row=FocusRepository.historyItem(c,id)
            s=row;failed=row==null
            task=row?.link?.taskId?.let{PlannerRepository.task(c,it)}
            goal=row?.let{FocusRepository.goalCredited(c,it)}?:false
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    fun mutate(block:suspend ()->Unit,onSuccess:()->Unit={}){
        if(busy)return;busy=true;error=""
        scope.launch{
            try{block();onSuccess()}catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Could not save changes.","ذخیره تغییرات ناموفق بود.")}finally{busy=false}
        }
    }
    ChallengeFullPage(local(fa,"Session details","جزئیات جلسه"),fa,{if(!busy)onClose()}){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            if(s!=null)ActionPair(local(fa,"Edit details","ویرایش جزئیات"),{edit=true},local(fa,"Delete","حذف"),{delete=true},!busy,!busy)
        }){
            if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Session unavailable","جلسه در دسترس نیست"),local(fa,"No data was reset.","داده‌ای بازنشانی نشده است."),local(fa,"Retry","تلاش مجدد"),{retry++})
            else if(s==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            s?.let{row->
                Text(row.title,style=MaterialTheme.typography.headlineSmall)
                Text(plannerDate(finishedDay(row),fa)+" · "+statusTitle(row.status,fa))
                Text(local(fa,"Recorded focus time: ","زمان ثبت‌شده تمرکز: ")+focusDuration(row.focusMs,fa),style=MaterialTheme.typography.titleLarge)
                Text(local(fa,"Rest: ","استراحت: ")+focusDuration(row.restMs,fa))
                Text(local(fa,"Interruptions: ","وقفه‌ها: ")+row.interruptions.sumOf{it.count.toLong()})
                DisclosureSection(local(fa,"Phase history","تاریخچه مراحل"),initiallyOpen=true){
                    row.segments.forEach{segment->Text("${segment.phaseIndex+1}. "+phaseTitle(row.preset.phases[segment.phaseIndex].kind,fa)+" · "+focusDuration(segment.elapsedMs,fa))}
                }
                if(row.link.habitId!=null)Text(if(goal)local(fa,"Progress recorded in the linked goal.","پیشرفت در هدف مرتبط ثبت شد.")else local(fa,"No active goal credit (ineligible day, removed entry or unavailable goal).","سهم فعالی در هدف ثبت نشده؛ روز نامعتبر، ثبت حذف‌شده یا هدف در دسترس نیست."))
                task?.let{d->
                    Text(local(fa,"Linked task: ","کار مرتبط: ")+d.task.title)
                    d.task.estimateMinutes?.let{Text(local(fa,"Estimated: ","تخمین: ")+it+local(fa," min"," دقیقه"))}
                    if(d.recurrence.repeat==EventRepeat.NONE&&d.task.archivedAt==null&&d.task.status in setOf(TaskStatus.OPEN,TaskStatus.IN_PROGRESS)){
                        NeoOutlinedButton(enabled=!busy,onClick={confirmTask=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Mark linked task done","تکمیل کار مرتبط"))}
                    }else if(d.recurrence.repeat!=EventRepeat.NONE)Text(local(fa,"Complete the individual occurrence in Plans.","رخداد مربوطه را در برنامه‌ها تکمیل کن."),style=MaterialTheme.typography.bodySmall)
                }
                if(row.link.tags.isNotEmpty())Text(row.link.tags.sorted().joinToString(" · "))
                Text(local(fa,"Duration measures the session, not mental attention.","مدت ثبت‌شده زمان جلسه است، نه سنجش توجه ذهنی."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(edit&&s!=null){
        val row=requireNotNull(s)
        var title by rememberSaveable(row.id){mutableStateOf(row.title)}
        var taskId by rememberSaveable(row.id){mutableStateOf(row.link.taskId)}
        var projectId by rememberSaveable(row.id){mutableStateOf(row.link.projectId)}
        var tags by rememberSaveable(row.id){mutableStateOf(ArrayList(row.link.tags))}
        ChallengeFullPage(local(fa,"Edit session","ویرایش جلسه"),fa,{if(!busy)edit=false}){
            ScrollActionPage(Modifier.weight(1f),actions={
                if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
                FormActions(local(fa,"Save","ذخیره"),{mutate({FocusRepository.editHistory(c,id,title,taskId,projectId,tags.toSet())}){edit=false}},
                    local(fa,"Cancel","انصراف"),{edit=false},enabled=title.isNotBlank(),busy=busy)
            }){
                OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"Title","عنوان"))},modifier=Modifier.fillMaxWidth())
                FocusLinkFields(fa,FocusLink(taskId,projectId,row.link.habitId,tags.toSet()),{v->taskId=v.taskId;projectId=v.projectId;tags=ArrayList(v.tags)},allowHabit=false)
                Text(local(fa,"Measured time and the original goal credit are unchanged.","مدت اندازه‌گیری‌شده و سهم هدف اولیه تغییر نمی‌کنند."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(delete)AlertDialog(onDismissRequest={if(!busy)delete=false},title={Text(local(fa,"Delete session?","جلسه حذف شود؟"))},
        text={Text(local(fa,"This removes the history and its recorded goal contribution. The original task is kept.","تاریخچه و سهم ثبت‌شده در هدف حذف می‌شود؛ کار اصلی باقی می‌ماند."))},
        confirmButton={TextButton(enabled=!busy,onClick={mutate({FocusRepository.deleteHistory(c,id)}){delete=false;onClose()}}){Text(local(fa,"Delete","حذف"))}},
        dismissButton={TextButton(enabled=!busy,onClick={delete=false}){Text(local(fa,"Cancel","انصراف"))}})
    if(confirmTask)AlertDialog(onDismissRequest={if(!busy)confirmTask=false},title={Text(local(fa,"Mark task completed?","کار تکمیل شود؟"))},
        text={Text(task?.task?.title.orEmpty())},
        confirmButton={TextButton(enabled=!busy,onClick={
            val tid=task?.task?.id
            if(tid!=null)mutate({PlannerRepository.setStatus(c,tid,TaskStatus.COMPLETED)}){confirmTask=false}
        }){Text(local(fa,"Complete","تکمیل"))}},dismissButton={TextButton(enabled=!busy,onClick={confirmTask=false}){Text(local(fa,"Cancel","انصراف"))}})
}
@Composable internal fun FocusReportScreen(fa:Boolean){
    val c=LocalContext.current
    val revision by FocusRepository.revision.collectAsState()
    var period by rememberSaveable{mutableIntStateOf(7)}
    var report by remember{mutableStateOf<FocusReport?>(null)}
    var taskNames by remember{mutableStateOf<Map<String,String>>(emptyMap())}
    var projectNames by remember{mutableStateOf<Map<String,String>>(emptyMap())}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    val today=AppTime.localDate()
    val from=today.minusDays((period-1).toLong())
    LaunchedEffect(from,today,revision,retry){
        report=null;failed=false
        try{
            val r=FocusRepository.report(c,from,today)
            taskNames=r.taskMs.entries.sortedByDescending{it.value}.take(10).associate{it.key to (PlannerRepository.task(c,it.key)?.task?.title?:local(fa,"Unavailable task","کار در دسترس نیست"))}
            projectNames=r.projectMs.entries.sortedByDescending{it.value}.take(10).associate{it.key to (PlannerRepository.list(c,it.key)?.title?:local(fa,"Unavailable list","فهرست در دسترس نیست"))}
            report=r
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    Text(local(fa,"Your focus","تمرکز شما"),style=MaterialTheme.typography.headlineSmall)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf(1,7,30).forEach{n->FilterChip(period==n,{period=n},label={Text(when(n){1->local(fa,"Today","امروز");7->local(fa,"7 days","۷ روز");else->local(fa,"30 days","۳۰ روز")})})}
    }
    Text(plannerDate(from,fa)+" – "+plannerDate(today,fa),style=MaterialTheme.typography.bodySmall)
    if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Report unavailable","گزارش در دسترس نیست"),local(fa,"Try reading saved sessions again.","خواندن جلسات را دوباره امتحان کن."),local(fa,"Retry","تلاش مجدد"),{retry++})
    else if(report==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    report?.let{r->
        SettingsGroup(local(fa,"Summary","خلاصه")){
            Text(focusDuration(r.totalMs,fa),style=MaterialTheme.typography.headlineLarge)
            Text(local(fa,"Total focus","مجموع تمرکز"))
            Text(local(fa,"Completed: ${r.completed} · Early finish: ${r.incomplete}","کامل: ${r.completed} · پایان زودهنگام: ${r.incomplete}"))
            Text(local(fa,"Average: ","میانگین: ")+focusDuration(r.averageMs,fa))
            Text(local(fa,"Rest: ","استراحت: ")+focusDuration(r.restMs,fa))
            Text(local(fa,"Interruptions: ","وقفه‌ها: ")+r.interruptions)
        }
        SettingsGroup(local(fa,"Daily trend","روند روزانه")){
            val max=r.days.values.maxOrNull()?.coerceAtLeast(1L)?:1L
            r.days.entries.toList().asReversed().forEach{(d,ms)->
                Text(plannerDate(d,fa)+" · "+focusDuration(ms,fa),style=MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress={(ms.toDouble()/max).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
            }
        }
        DisclosureSection(local(fa,"By task and project","تفکیک کار و پروژه")){
            if(r.taskMs.isEmpty()&&r.projectMs.isEmpty())Text(local(fa,"No linked sessions in this period.","جلسه مرتبطی در این بازه ثبت نشده است."))
            r.taskMs.entries.sortedByDescending{it.value}.take(10).forEach{Text((taskNames[it.key]?:it.key)+" · "+focusDuration(it.value,fa))}
            r.projectMs.entries.sortedByDescending{it.value}.take(10).forEach{Text((projectNames[it.key]?:it.key)+" · "+focusDuration(it.value,fa))}
        }
        DisclosureSection(local(fa,"Usual completion hours","ساعات معمول پایان جلسات")){
            val max=r.hours.maxOrNull()?.coerceAtLeast(1L)?:1L
            r.hours.forEachIndexed{i,ms->if(ms>0){
                Text(i.toString().padStart(2,'0')+":00 · "+focusDuration(ms,fa))
                LinearProgressIndicator(progress={(ms.toDouble()/max).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
            }}
        }
        Text(local(fa,"Sessions are attributed to their finish date and hour, using current local time policy. Active sessions are excluded.","جلسه‌ها بر اساس تاریخ و ساعت پایان و سیاست زمان محلی فعلی گروه‌بندی می‌شوند؛ جلسه فعال در گزارش نیست."),style=MaterialTheme.typography.bodySmall)
    }
}
