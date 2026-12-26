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
import ir.clockapp.feature.planner.plannerDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable internal fun HabitDetail(fa:Boolean,id:String,initialDate:LocalDate,onClose:()->Unit,onEdit:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val now=ir.clockapp.feature.clock.clockNow(false)
    val today=java.time.Instant.ofEpochMilli(now).atZone(AppTime.localZone(java.time.Instant.ofEpochMilli(now))).toLocalDate()
    val revision by HabitRepository.revision.collectAsState()
    var rawDate by rememberSaveable(id){mutableStateOf(initialDate.toString())}
    val date=LocalDate.parse(rawDate)
    var summary by remember{mutableStateOf<HabitSummary?>(null)}
    var history by remember{mutableStateOf<List<HabitDay>>(emptyList())}
    var previous by remember{mutableStateOf<HabitSummary?>(null)}
    var entries by remember{mutableStateOf<List<HabitEntry>>(emptyList())}
    var manual by remember{mutableIntStateOf(0)}
    var entryOffset by rememberSaveable{mutableIntStateOf(0)}
    var historySize by rememberSaveable{mutableIntStateOf(7)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    var pick by rememberSaveable{mutableStateOf(false)}
    var editAmount by rememberSaveable{mutableStateOf(false)}
    var deleting by rememberSaveable{mutableStateOf(false)}
    var removing by remember{mutableStateOf<HabitEntry?>(null)}
    LaunchedEffect(id,date,revision,historySize,entryOffset,retry){
        summary=null;failed=false
        try{
            val data=HabitRepository.get(c,id,date)
            if(data==null){failed=true;return@LaunchedEffect}
            history=HabitRepository.history(c,id,date,historySize)
            previous=HabitRepository.get(c,id,data.progress.from.minusDays(1))
            manual=HabitRepository.manual(c,id,date)
            entries=HabitRepository.entries(c,id,date,entryOffset)
            summary=data
        }catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    fun mutate(block:suspend ()->Unit,onSuccess:()->Unit={}){
        if(busy)return;busy=true;error=""
        scope.launch{
            try{block();onSuccess()}
            catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Could not save changes. Check the scheduled day and goal limits.","ذخیره ناموفق بود؛ روز برنامه و محدودیت هدف را بررسی کن.")}
            finally{busy=false}
        }
    }
    ChallengeFullPage(local(fa,"Habit progress","پیشرفت عادت"),fa,{if(!busy)onClose()}){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            val s=summary
            if(s!=null){
                val can=HabitPolicy.canRecord(s.habit,date,today,s.today.rest)
                ActionPair(local(fa,"Record progress","ثبت پیشرفت"),{editAmount=true},local(fa,"Edit goal","ویرایش هدف"),onEdit,can&&!busy,!busy)
            }
        }){
            if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Progress unavailable","پیشرفت در دسترس نیست"),local(fa,"Stored data was not reset.","داده‌های ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
            else if(summary==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            summary?.let{s->
                val h=s.habit
                Text(h.title,style=MaterialTheme.typography.headlineSmall)
                NeoOutlinedButton(onClick={pick=true},modifier=Modifier.fillMaxWidth()){Text(plannerDate(date,fa)+" · "+local(fa,"Change day","تغییر روز"))}
                ProgressBlock(fa,s)
                previous?.let{p->Text(local(fa,"Previous period: ","دوره قبل: ")+amount(p.progress.recorded,h.unit,fa)+" / "+amount(p.progress.target,h.unit,fa))}
                SectionHeading(local(fa,"Selected day","روز انتخاب‌شده"))
                Text(local(fa,"Total recorded: ","مجموع ثبت‌شده: ")+amount(s.today.amount,h.unit,fa),style=MaterialTheme.typography.titleLarge)
                Text(local(fa,"Manual entries only: ","فقط ثبت‌های دستی: ")+amount(manual.toLong(),h.unit,fa),style=MaterialTheme.typography.bodySmall)
                if(h.scheduled(date)&&date<=today)CheckOption(local(fa,"Rest day","روز استراحت"),s.today.rest,{on->mutate({HabitRepository.rest(c,id,date,on)})},
                    enabled=!busy,detail=local(fa,"Keeps entries; excludes this day from goal calculation.","ثبت‌ها حفظ می‌شوند؛ این روز از محاسبه هدف کنار گذاشته می‌شود."))
                SettingsGroup(local(fa,"Recent progress","روند اخیر")){
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        FilterChip(historySize==7,{historySize=7},label={Text(local(fa,"7 days","۷ روز"))})
                        FilterChip(historySize==30,{historySize=30},label={Text(local(fa,"30 days","۳۰ روز"))})
                    }
                    val max=history.maxOfOrNull{it.amount}?.coerceAtLeast(1L)?:1L
                    history.asReversed().forEach{d->
                        Text(plannerDate(d.date,fa)+" · "+amount(d.amount,h.unit,fa)+when{
                            d.rest->local(fa," · Rest"," · استراحت")
                            !h.scheduled(d.date)->local(fa," · Not scheduled"," · خارج از برنامه")
                            else->""
                        },style=MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress={(d.amount.toDouble()/max).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
                    }
                }
                DisclosureSection(local(fa,"Day entries","ثبت‌های این روز"),initiallyOpen=true){
                    if(entries.isEmpty())Text(local(fa,"No entries.","ثبتی وجود ندارد."))
                    entries.forEach{e->key(e.source.name+e.sourceId){
                        Text(when(e.source){HabitSource.MANUAL->local(fa,"Manual","دستی");HabitSource.TASK->local(fa,"Completed task","کار تکمیل‌شده");HabitSource.FOCUS->local(fa,"Focus session","جلسه تمرکز")}+" · "+amount(e.amount.toLong(),h.unit,fa))
                        TextButton(enabled=!busy,onClick={removing=e}){Text(local(fa,"Remove entry","حذف ثبت"))}
                    }}
                    if(entryOffset>0||entries.size==50)ActionPair(local(fa,"Next page","صفحه بعد"),{entryOffset+=50},local(fa,"Previous page","صفحه قبل"),{entryOffset=(entryOffset-50).coerceAtLeast(0)},entries.size==50,entryOffset>0)
                }
                DisclosureSection(local(fa,"Manage habit","مدیریت عادت")){
                    TextButton(enabled=!busy,onClick={mutate({HabitRepository.save(c,h.copy(paused=!h.paused))})}){Text(if(h.paused)local(fa,"Resume habit","ادامه عادت")else local(fa,"Pause habit","مکث عادت"))}
                    TextButton(enabled=!busy,onClick={mutate({HabitRepository.save(c,h.copy(archived=!h.archived))})}){Text(if(h.archived)local(fa,"Restore from archive","خروج از آرشیو")else local(fa,"Archive habit","آرشیو عادت"))}
                    TextButton(enabled=!busy,onClick={deleting=true}){Text(local(fa,"Delete habit","حذف عادت"),color=MaterialTheme.colorScheme.error)}
                }
                Text(local(fa,"History shows recorded values; goal calculations use the current schedule and target. Task and focus entries are independent records.","تاریخچه مقدار ثبت‌شده را نشان می‌دهد؛ محاسبه هدف بر مبنای برنامه و هدف فعلی است. ثبت‌های کار و تمرکز مستقل هستند."),style=MaterialTheme.typography.bodySmall)
            }
        }
    }
    if(pick)PlannerDatePicker(fa,date,fa,{pick=false}){if(it<=today){rawDate=it.toString();entryOffset=0;error=""}else error=local(fa,"Choose today or an earlier date.","امروز یا تاریخ گذشته را انتخاب کن.");pick=false}
    if(editAmount&&summary!=null){
        val h=requireNotNull(summary).habit
        var value by rememberSaveable(date){mutableStateOf(if(h.unit==HabitUnit.TIME)(manual/60).toString()else manual.toString())}
        val n=value.toIntOrNull()?.let{v->if(h.unit==HabitUnit.TIME)v.toLong()*60 else v.toLong()}
        AlertDialog(onDismissRequest={if(!busy)editAmount=false},title={Text(local(fa,"Set manual progress","تنظیم پیشرفت دستی"))},
            text={Column{
                Text(local(fa,"Sets the total manual amount for this day. Other sources remain separate.","مجموع مقدار دستی این روز را تنظیم می‌کند؛ منابع دیگر جدا می‌مانند."))
                OutlinedTextField(value,{value=ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(6)},label={Text(if(h.unit==HabitUnit.TIME)local(fa,"Minutes","دقیقه")else local(fa,"Count","تعداد"))},singleLine=true)
                if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            }},confirmButton={TextButton(enabled=!busy&&n!=null&&n in 0L..(if(h.unit==HabitUnit.TIME)31L*86400 else 100000L),onClick={
                mutate({HabitRepository.setManual(c,id,date,requireNotNull(n).toInt())}){editAmount=false}
            }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(enabled=!busy,onClick={editAmount=false}){Text(local(fa,"Cancel","انصراف"))}})
    }
    removing?.let{e->AlertDialog(onDismissRequest={if(!busy)removing=null},title={Text(local(fa,"Remove this entry?","این ثبت حذف شود؟"))},
        text={Text(local(fa,"This changes habit progress only, not the original task or session.","فقط پیشرفت عادت تغییر می‌کند، نه کار یا جلسه اصلی."))},
        confirmButton={TextButton(enabled=!busy,onClick={mutate({HabitRepository.removeEntry(c,e)}){removing=null}}){Text(local(fa,"Remove","حذف"))}},
        dismissButton={TextButton(enabled=!busy,onClick={removing=null}){Text(local(fa,"Cancel","انصراف"))}})}
    if(deleting)AlertDialog(onDismissRequest={if(!busy)deleting=false},title={Text(local(fa,"Delete habit and history?","عادت و تاریخچه حذف شوند؟"))},
        text={Text(local(fa,"All progress and rest days for this habit will be deleted. Archive to keep them.","تمام ثبت‌های پیشرفت و روزهای استراحت این عادت حذف می‌شوند؛ برای حفظ آن‌ها آرشیو کن."))},
        confirmButton={TextButton(enabled=!busy,onClick={mutate({HabitRepository.delete(c,id)}){deleting=false;onClose()}}){Text(local(fa,"Delete","حذف"))}},
        dismissButton={TextButton(enabled=!busy,onClick={deleting=false}){Text(local(fa,"Cancel","انصراف"))}})
}

/** Explicit import, not an automatic side effect of task completion. */
@Composable internal fun RecordTaskHabitDialog(fa:Boolean,taskId:String,occurrence:LocalDate?,onClose:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var page by remember{mutableStateOf<PlannerPage<HabitSummary>?>(null)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var retry by remember{mutableIntStateOf(0)}
    var busy by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var loaded by remember{mutableStateOf(false)}
    LaunchedEffect(offset,retry){
        page=null;loaded=false
        try{page=HabitRepository.page(c,AppTime.localDate(),false,offset)}
        catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Could not read habits.","خواندن عادت‌ها ناموفق بود.")}
        finally{loaded=true}
    }
    AlertDialog(onDismissRequest={if(!busy)onClose()},title={Text(local(fa,"Count this completed task toward a habit","ثبت این کار انجام‌شده در عادت"))},text={
        Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(local(fa,"One count on the actual completion day. The same task occurrence cannot count twice in one habit.","یک بار در روز واقعی تکمیل ثبت می‌شود؛ یک رخداد کار در هر عادت دوبار شمرده نمی‌شود."))
            if(!loaded)LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.let{p->
                val eligible=p.items.filter{it.habit.unit==HabitUnit.COUNT&&!it.habit.paused}
                if(eligible.isEmpty())Text(local(fa,"No active count goals on this page.","هدف تعدادی فعال در این صفحه نیست."))
                eligible.forEach{h->NeoOutlinedButton(enabled=!busy,onClick={
                    busy=true;error="";scope.launch{
                        try{HabitRepository.recordTask(c,h.habit.id,taskId,occurrence);onClose()}
                        catch(e:CancellationException){throw e}catch(_:Exception){error=local(fa,"Not recorded. Check completion, habit schedule and rest day.","ثبت نشد؛ تکمیل کار، برنامه عادت و روز استراحت را بررسی کن.")}
                        finally{busy=false}
                    }
                },modifier=Modifier.fillMaxWidth()){Text(h.habit.title)}}
                if(p.total>PlannerLimits.PAGE_SIZE)ActionPair(local(fa,"Next page","صفحه بعد"),{offset=p.offset+PlannerLimits.PAGE_SIZE},local(fa,"Previous page","صفحه قبل"),{offset=(p.offset-PlannerLimits.PAGE_SIZE).coerceAtLeast(0)},p.hasMore&&!busy,p.offset>0&&!busy)
            }
            if(error.isNotBlank()){Text(error,color=MaterialTheme.colorScheme.error);TextButton(enabled=!busy,onClick={retry++}){Text(local(fa,"Retry","تلاش مجدد"))}}
        }
    },confirmButton={TextButton(enabled=!busy,onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
