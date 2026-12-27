package ir.clockapp.feature.planner

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.feature.calendar.PlannerDatePicker
import ir.clockapp.feature.calendar.eventTime
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

internal fun plannerDate(d:LocalDate,fa:Boolean)=ClockFormat.date(d,if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa)
internal fun taskStatus(s:TaskStatus,fa:Boolean)=when(s){
    TaskStatus.OPEN->local(fa,"To do","انجام نشده")
    TaskStatus.IN_PROGRESS->local(fa,"In progress","در حال انجام")
    TaskStatus.COMPLETED->local(fa,"Completed","انجام شده")
    TaskStatus.CANCELLED->local(fa,"Cancelled","لغوشده")
}
internal fun taskPriority(p:TaskPriority,fa:Boolean)=when(p){
    TaskPriority.NONE->local(fa,"No priority","بدون اولویت")
    TaskPriority.LOW->local(fa,"Low","کم")
    TaskPriority.MEDIUM->local(fa,"Medium","متوسط")
    TaskPriority.HIGH->local(fa,"High","زیاد")
}
internal fun repeatTitle(v:EventRepeat,fa:Boolean)=when(v){
    EventRepeat.NONE->local(fa,"Never","بدون تکرار")
    EventRepeat.DAILY->local(fa,"Daily","روزانه")
    EventRepeat.WEEKLY->local(fa,"Weekly","هفتگی")
    EventRepeat.MONTHLY->local(fa,"Monthly","ماهانه")
    EventRepeat.YEARLY->local(fa,"Yearly","سالانه")
}
private fun encodeSubtasks(items:List<PlannerSubtask>)=JSONArray(items.map{JSONObject().put("id",it.id).put("title",it.title).put("done",it.done)}).toString()
private fun decodeSubtasks(raw:String)=JSONArray(raw).let{a->List(a.length()){a.getJSONObject(it).let{j->PlannerSubtask(j.getString("id"),j.getString("title"),j.getBoolean("done"))}}}
private fun encodeReminders(items:List<TaskReminder>)=JSONArray(items.map{JSONObject().put("id",it.id).put("anchor",it.anchor.name).put("lead",it.leadMinutes).put("mode",it.mode.name).put("enabled",it.enabled)}).toString()
private fun decodeReminders(raw:String)=JSONArray(raw).let{a->List(a.length()){a.getJSONObject(it).let{j->TaskReminder(j.getString("id"),ReminderAnchor.valueOf(j.getString("anchor")),j.getInt("lead"),ReminderMode.valueOf(j.getString("mode")),j.getBoolean("enabled"))}}}

@Composable internal fun TaskEditor(fa:Boolean,initial:TaskDetails,isNew:Boolean,onClose:()->Unit,onSaved:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope();val original=initial.task
    var actualFocus by remember{mutableStateOf<Long?>(null)}
    val focusRev by ir.clockapp.engine.focus.FocusRepository.revision.collectAsState()
    LaunchedEffect(original.id,focusRev){if(!isNew)actualFocus=runCatching{ir.clockapp.engine.focus.FocusRepository.taskTime(c,original.id)}.getOrNull()}
    var title by rememberSaveable(original.id){mutableStateOf(if(isNew)"" else original.title)}
    var notes by rememberSaveable(original.id){mutableStateOf(original.notes)}
    var listId by rememberSaveable(original.id){mutableStateOf(original.listId)}
    var listTitle by remember{mutableStateOf<String?>(null)}
    LaunchedEffect(listId){listTitle=listId?.let{runCatching{PlannerRepository.list(c,it)?.title}.getOrNull()}}
    var startRaw by rememberSaveable(original.id){mutableStateOf(original.startDate?.toString())}
    var dueRaw by rememberSaveable(original.id){mutableStateOf(original.dueDate?.toString())}
    var startMinute by rememberSaveable(original.id){mutableStateOf(original.startMinute)}
    var dueMinute by rememberSaveable(original.id){mutableStateOf(original.dueMinute)}
    val start=startRaw?.let(LocalDate::parse);val due=dueRaw?.let(LocalDate::parse)
    var priority by rememberSaveable(original.id){mutableStateOf(original.priority.name)}
    var state by rememberSaveable(original.id){mutableStateOf(original.status.name)}
    var estimate by rememberSaveable(original.id){mutableStateOf(original.estimateMinutes?.toString().orEmpty())}
    var tags by rememberSaveable(original.id){mutableStateOf(initial.tags.sorted().joinToString(", "))}
    var subRaw by rememberSaveable(original.id){mutableStateOf(encodeSubtasks(initial.subtasks))}
    var reminderRaw by rememberSaveable(original.id){mutableStateOf(encodeReminders(initial.reminders))}
    val subtasks=remember(subRaw){decodeSubtasks(subRaw)};val reminders=remember(reminderRaw){decodeReminders(reminderRaw)}
    var subTitle by rememberSaveable{mutableStateOf("")}
    var editingSub by rememberSaveable{mutableStateOf<String?>(null)}
    var repeat by rememberSaveable(original.id){mutableStateOf(initial.recurrence.repeat.name)}
    var interval by rememberSaveable(original.id){mutableStateOf(initial.recurrence.interval.toString())}
    var weekdays by rememberSaveable(original.id){mutableIntStateOf(initial.recurrence.weekdaysMask)}
    var basis by rememberSaveable(original.id){mutableStateOf(initial.recurrence.basis.name)}
    var nth by rememberSaveable(original.id){mutableStateOf(initial.recurrence.nthWeekday)}
    var short by rememberSaveable(original.id){mutableStateOf(initial.recurrence.shortMonth.name)}
    var untilRaw by rememberSaveable(original.id){mutableStateOf(initial.recurrence.until?.toString())}
    var allDayMinute by rememberSaveable(original.id){mutableIntStateOf(initial.allDayMinute)}
    val mode=EventRepeat.valueOf(repeat)
    var pickDate by rememberSaveable{mutableIntStateOf(0)}
    var chooseList by rememberSaveable{mutableStateOf(false)}
    var reminderId by rememberSaveable{mutableStateOf<String?>(null)}
    var busy by remember{mutableStateOf(false)}
    var error by rememberSaveable{mutableStateOf("")}
    var discard by rememberSaveable{mutableStateOf(false)}
    var permission by remember{mutableStateOf(PrayerReminderScheduler.canNotify(c))}
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){permission=PrayerReminderScheduler.canNotify(c)}
    fun numeric(v:String)=ClockFormat.digits(v,ClockDigits.LATIN).filter{it in '0'..'9'}
    fun time(value:Int?,update:(Int)->Unit){val m=value?:540;TimePickerDialog(c,{_,h,minute->update(h*60+minute)},m/60,m%60,true).show()}
    fun draft():TaskDetails{
        require(estimate.isBlank()||estimate.toIntOrNull()!=null)
        val now=maxOf(System.currentTimeMillis(),original.updatedAt)
        val status=TaskStatus.valueOf(state)
        val t=original.copy(title=title.trim(),notes=notes,listId=listId,startDate=start,startMinute=startMinute,dueDate=due,dueMinute=dueMinute,
            priority=TaskPriority.valueOf(priority),status=status,estimateMinutes=estimate.toIntOrNull(),updatedAt=now,
            completedAt=if(status==TaskStatus.COMPLETED)original.completedAt?:now else null)
        val tagSet=tags.split(',','،').map{it.trim()}.filter{it.isNotBlank()}.toSet()
        require(reminders.none{it.enabled&&it.mode==ReminderMode.FULL_ALARM})
        return TaskDetails(t,subtasks,tagSet,reminders,
            RecurrenceRule(mode,if(mode==EventRepeat.NONE)1 else requireNotNull(interval.toIntOrNull()),if(mode==EventRepeat.WEEKLY)weekdays else 0,
                if(mode in setOf(EventRepeat.MONTHLY,EventRepeat.YEARLY))nth else null,RepeatCalendar.valueOf(basis),
                ShortMonthRule.valueOf(short),if(mode==EventRepeat.NONE)null else untilRaw?.let(LocalDate::parse)),allDayMinute)
    }
    val pendingItem=subTitle.isNotBlank() || editingSub!=null
    val valid=!pendingItem && runCatching{draft()}.isSuccess
    val dirty=title!=(if(isNew)"" else original.title) || notes!=original.notes || listId!=original.listId ||
        start!=original.startDate || due!=original.dueDate || startMinute!=original.startMinute || dueMinute!=original.dueMinute ||
        priority!=original.priority.name || state!=original.status.name || estimate!=original.estimateMinutes?.toString().orEmpty() ||
        tags!=initial.tags.sorted().joinToString(", ") || pendingItem || subtasks!=initial.subtasks || reminders!=initial.reminders ||
        mode!=initial.recurrence.repeat || interval!=initial.recurrence.interval.toString() || basis!=initial.recurrence.basis.name ||
        weekdays!=initial.recurrence.weekdaysMask || nth!=initial.recurrence.nthWeekday || short!=initial.recurrence.shortMonth.name ||
        untilRaw!=initial.recurrence.until?.toString() || allDayMinute!=initial.allDayMinute
    fun close(){if(!busy){if(dirty)discard=true else onClose()}}
    fun saveTask(){
        if(!valid || busy)return
        val value=runCatching{draft()}.getOrNull()?:return
        busy=true
        error=""
        scope.launch{
            try{PlannerRepository.saveTask(c,value);onSaved()}
            catch(e:CancellationException){throw e}
            catch(_:Exception){error=local(fa,"Could not save task. Your draft is still here.","ذخیره کار ناموفق بود؛ پیش‌نویس هنوز در دسترس است.")}
            finally{busy=false}
        }
    }
    ChallengeFullPage(local(fa,if(isNew)"New task" else "Edit task",if(isNew)"کار جدید" else "ویرایش کار"),fa,::close){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
            if(!valid && (title.isNotBlank() || pendingItem)) Text(when {
                pendingItem -> local(fa,"Save or cancel the unfinished checklist item.","در چک‌لیست، زیرکار ناتمام را ذخیره یا لغو کن.")
                start!=null && due!=null && (due<start || due==start && (dueMinute?:1439)<(startMinute?:0)) ->
                    local(fa,"Due time must be on or after the start.","مهلت نباید پیش از شروع باشد.")
                estimate.isNotBlank() && estimate.toIntOrNull()?.let{it in 1..525600}!=true ->
                    local(fa,"Enter an estimate of 1 to 525600 minutes.","زمان تخمینی باید بین ۱ تا ۵۲۵۶۰۰ دقیقه باشد.")
                mode!=EventRepeat.NONE && start==null && due==null ->
                    local(fa,"Choose a start or due date for repetition.","برای تکرار، تاریخ شروع یا مهلت را انتخاب کن.")
                mode!=EventRepeat.NONE && interval.toIntOrNull()?.let{it in 1..365}!=true ->
                    local(fa,"Set a repeat interval from 1 to 365.","فاصله تکرار را بین ۱ و ۳۶۵ انتخاب کن.")
                else -> local(fa,"Review the dates and reminder anchors.","تاریخ‌ها و مبنای یادآوری را بررسی کن.")
            },color=MaterialTheme.colorScheme.error)
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            FormActions(local(fa,"Save task","ذخیره کار"),::saveTask,local(fa,"Cancel","انصراف"),::close,enabled=valid,busy=busy)
        }){
            OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"What do you need to do?","چه کاری باید انجام دهی؟"))},
                singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!busy)
            val today=AppTime.localDate()
            Text(local(fa,"When?","کِی؟"),style=MaterialTheme.typography.titleMedium)
            NeoTabs(listOf(local(fa,"No date","بدون تاریخ"),local(fa,"Today","امروز"),local(fa,"Tomorrow","فردا"),local(fa,"Pick","انتخاب")),
                when(due){null->0;today->1;today.plusDays(1)->2;else->3}){choice->
                when(choice){
                    0->{
                        dueRaw=null;dueMinute=null
                        reminderRaw=encodeReminders(reminders.filterNot{it.anchor==ReminderAnchor.DUE})
                        if(start==null){repeat=EventRepeat.NONE.name;untilRaw=null}
                    }
                    1->dueRaw=today.toString()
                    2->dueRaw=today.plusDays(1).toString()
                    else->pickDate=2
                }
                Unit
            }
            if(due!=null){
                Text(plannerDate(due,fa),style=MaterialTheme.typography.bodyMedium)
                TextButton(onClick={time(dueMinute){dueMinute=it}}){Text(local(fa,"Time: ","ساعت: ")+(dueMinute?.let(::eventTime)?:local(fa,"Any time","بدون ساعت")))}
                if(dueMinute!=null)TextButton(onClick={dueMinute=null}){Text(local(fa,"Remove time","حذف ساعت"))}
                Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){
                        Text(local(fa,"Remind me","یادم بنداز"),style=MaterialTheme.typography.titleMedium)
                        Text(local(fa,"At the task time, or ","سر ساعت کار، یا ساعت ")+eventTime(allDayMinute),style=MaterialTheme.typography.bodySmall)
                    }
                    Switch(reminders.any{it.enabled},{on->
                        reminderRaw=encodeReminders(if(on&&reminders.isEmpty())listOf(TaskReminder(UUID.randomUUID().toString(),ReminderAnchor.DUE,0,ReminderMode.NOTIFICATION,true))
                            else reminders.map{it.copy(enabled=on&&it.mode!=ReminderMode.FULL_ALARM)})
                        if(on&&!permission&&Build.VERSION.SDK_INT>=33)request.launch(Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
            }
            Text(local(fa,"Repeat","تکرار"),style=MaterialTheme.typography.titleMedium)
            val quickRepeats=listOf(EventRepeat.NONE,EventRepeat.DAILY,EventRepeat.WEEKLY,EventRepeat.MONTHLY)
            NeoTabs(listOf(local(fa,"No","نه"),local(fa,"Daily","روزانه"),local(fa,"Weekly","هفتگی"),local(fa,"Monthly","ماهانه")),quickRepeats.indexOf(mode)){index->
                val next=quickRepeats[index]
                if(repeat!=next.name){interval="1";weekdays=0;nth=null}
                repeat=next.name
                if(next==EventRepeat.NONE)untilRaw=null else if(start==null&&due==null)dueRaw=today.toString()
                Unit
            }
            DisclosureSection(local(fa,"More options","گزینه‌های بیشتر"),local(fa,"List, checklist, notes, exact reminders","فهرست، چک‌لیست، یادداشت و تنظیم دقیق")){
            NeoOutlinedButton(onClick={chooseList=true},modifier=Modifier.fillMaxWidth(),enabled=!busy){
                Text(local(fa,"List: ","فهرست: ")+(listTitle?:if(listId==null)local(fa,"Inbox","صندوق ورودی")else local(fa,"Selected list","فهرست انتخاب‌شده")))
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Details","جزئیات"),if(notes.isNotBlank())local(fa,"Has notes","دارای یادداشت")else ""){
                OutlinedTextField(notes,{notes=it.take(2000)},label={Text(local(fa,"Notes","توضیحات"))},minLines=2,modifier=Modifier.fillMaxWidth())
                Text(local(fa,"Priority","اولویت"));ChoiceMenu(TaskPriority.valueOf(priority),TaskPriority.entries,{taskPriority(it,fa)}){priority=it.name}
                NeoOutlinedButton(onClick={pickDate=1},modifier=Modifier.fillMaxWidth()){
                    Text(local(fa,"Start: ","شروع: ")+(start?.let{plannerDate(it,fa)}?:local(fa,"No date","بدون تاریخ")))
                }
                if(start!=null){
                    TextButton(onClick={time(startMinute){startMinute=it}}){Text(local(fa,"Start time: ","ساعت شروع: ")+(startMinute?.let(::eventTime)?:local(fa,"Any time","بدون ساعت")))}
                    TextButton(onClick={startRaw=null;startMinute=null}){Text(local(fa,"Remove start date","حذف تاریخ شروع"))}
                    if(startMinute!=null)TextButton(onClick={startMinute=null}){Text(local(fa,"Remove start time","حذف ساعت شروع"))}
                }
                actualFocus?.let{Text(local(fa,"Recorded focus: ","تمرکز ثبت‌شده: ")+ir.clockapp.feature.focus.focusDuration(it,fa),style=MaterialTheme.typography.bodySmall)}
                OutlinedTextField(tags,{tags=it.take(1020)},label={Text(local(fa,"Tags separated by commas","برچسب‌ها با ویرگول"))},modifier=Modifier.fillMaxWidth())
                Text(local(fa,"Up to 20 tags, 50 characters each.","حداکثر ۲۰ برچسب، هرکدام ۵۰ نویسه."),style=MaterialTheme.typography.bodySmall)
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Checklist","چک‌لیست"),ClockFormat.digits(local(fa,"${subtasks.count{it.done}} of ${subtasks.size}","${subtasks.count{it.done}} از ${subtasks.size}"),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)){
                subtasks.forEachIndexed{i,sub->key(sub.id){
                    CheckOption(sub.title,sub.done,{v->subRaw=encodeSubtasks(subtasks.map{if(it.id==sub.id)it.copy(done=v)else it})})
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        TextButton(onClick={editingSub=sub.id;subTitle=sub.title}){Text(local(fa,"Edit","ویرایش"))}
                        TextButton(onClick={subRaw=encodeSubtasks(subtasks.filterNot{it.id==sub.id})}){Text(local(fa,"Remove","حذف"))}
                        TextButton(enabled=i>0,onClick={subRaw=encodeSubtasks(subtasks.toMutableList().apply{add(i-1,removeAt(i))})}){Text(local(fa,"Up","بالاتر"))}
                    }
                }}
                OutlinedTextField(subTitle,{subTitle=it.take(150)},label={Text(local(fa,"Checklist item","عنوان زیرکار"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                NeoButton(enabled=subTitle.isNotBlank()&&(editingSub!=null||subtasks.size<PlannerLimits.SUBTASKS),onClick={
                    val id=editingSub
                    subRaw=encodeSubtasks(if(id==null)subtasks+PlannerSubtask(UUID.randomUUID().toString(),subTitle.trim())
                        else subtasks.map{if(it.id==id)it.copy(title=subTitle.trim())else it})
                    editingSub=null;subTitle=""
                },modifier=Modifier.fillMaxWidth()){Text(if(editingSub==null)local(fa,"Add item","افزودن زیرکار")else local(fa,"Save item","ذخیره زیرکار"))}
                if(pendingItem)TextButton(onClick={editingSub=null;subTitle=""}){Text(local(fa,"Cancel item edit","انصراف از ویرایش زیرکار"))}
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Repeat","تکرار"),repeatTitle(mode,fa)){
                ChoiceMenu(mode,EventRepeat.entries,{repeatTitle(it,fa)}){if(repeat!=it.name){interval="1";weekdays=0;nth=null};repeat=it.name;if(it==EventRepeat.NONE)untilRaw=null}
                if(mode!=EventRepeat.NONE){
                    if(start==null&&due==null)Text(local(fa,"Set a start or due date first.","ابتدا تاریخ شروع یا مهلت را مشخص کن."),color=MaterialTheme.colorScheme.error)
                    OutlinedTextField(interval,{interval=numeric(it).take(3)},label={Text(local(fa,"Every N periods (1–365)","هر چند دوره (۱ تا ۳۶۵)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                    if(mode==EventRepeat.WEEKLY){
                        Text(local(fa,"Select weekdays; none uses the original weekday.","روزهای هفته؛ بدون انتخاب یعنی روز هفته تاریخ اولیه."))
                        java.time.DayOfWeek.entries.forEach{day->
                            val bit=1 shl(day.value-1)
                            CheckOption(day.getDisplayName(java.time.format.TextStyle.FULL,if(fa)java.util.Locale.forLanguageTag("fa")else java.util.Locale.ENGLISH),weekdays and bit!=0,
                                {on->weekdays=if(on)weekdays or bit else weekdays and bit.inv()})
                        }
                    }
                    if(mode in setOf(EventRepeat.MONTHLY,EventRepeat.YEARLY)){
                        ChoiceMenu(RepeatCalendar.valueOf(basis),RepeatCalendar.entries,{if(it==RepeatCalendar.SOLAR)local(fa,"Solar Hijri","شمسی")else local(fa,"Gregorian","میلادی")}){basis=it.name}
                        ChoiceMenu(ShortMonthRule.valueOf(short),ShortMonthRule.entries,{if(it==ShortMonthRule.LAST_DAY)local(fa,"Use last day","روز آخر ماه")else local(fa,"Skip short month","رد ماه کوتاه")}){short=it.name}
                        ChoiceMenu(nth?:0,listOf(0,1,2,3,4,5,-1),{n->when(n){
                            0->local(fa,"Same day of month","همان روز ماه")
                            -1->local(fa,"Last matching weekday","آخرین روز هفته مطابق تاریخ اولیه")
                            else->local(fa,"Matching weekday #$n","روز هفته شماره $n مطابق تاریخ اولیه")
                        }}){nth=it.takeUnless{n->n==0}}
                    }
                    NeoOutlinedButton(onClick={pickDate=3},modifier=Modifier.fillMaxWidth()){
                        Text(local(fa,"Repeat until: ","تکرار تا: ")+(untilRaw?.let{plannerDate(LocalDate.parse(it),fa)}?:local(fa,"No end date","بدون پایان")))
                    }
                    if(untilRaw!=null)TextButton(onClick={untilRaw=null}){Text(local(fa,"Remove end date","حذف تاریخ پایان"))}
                }
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Reminders","یادآوری‌ها"),ClockFormat.digits(local(fa,"${reminders.count{it.enabled}} enabled","${reminders.count{it.enabled}} فعال"),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)){
                if(start==null&&due==null)Text(local(fa,"Add a start or due date before adding a reminder.","برای افزودن یادآوری ابتدا تاریخ شروع یا مهلت را مشخص کن."))
                NeoOutlinedButton(onClick={time(allDayMinute){allDayMinute=it}},modifier=Modifier.fillMaxWidth()){
                    Text(local(fa,"Date-only reminder time: ","ساعت یادآوری تاریخ بدون ساعت: ")+eventTime(allDayMinute))
                }
                reminders.forEach{r->key(r.id){
                    val desc=(if(r.anchor==ReminderAnchor.START)local(fa,"Start","شروع")else local(fa,"Due","مهلت"))+
                        " · "+local(fa,"${r.leadMinutes} min before","${r.leadMinutes} دقیقه قبل")+
                        " · "+when(r.mode){ReminderMode.NOTIFICATION->local(fa,"Normal","عادی");ReminderMode.IMPORTANT->local(fa,"Important","مهم");ReminderMode.FULL_ALARM->local(fa,"Unsupported alarm","زنگ پشتیبانی‌نشده")}
                    CheckOption(desc,r.enabled,{v->reminderRaw=encodeReminders(reminders.map{if(it.id==r.id)it.copy(enabled=v)else it})},enabled=r.mode!=ReminderMode.FULL_ALARM)
                    Row{TextButton(onClick={reminderId=r.id}){Text(local(fa,"Edit","ویرایش"))}
                        TextButton(onClick={reminderRaw=encodeReminders(reminders.filterNot{it.id==r.id})}){Text(local(fa,"Remove","حذف"))}}
                }}
                NeoButton(enabled=(start!=null||due!=null)&&reminders.size<PlannerLimits.REMINDERS,onClick={reminderId=""},modifier=Modifier.fillMaxWidth()){
                    Text(local(fa,"Add reminder","افزودن یادآوری"))
                }
                if(reminders.any{it.enabled}){
                    if(!permission){Text(local(fa,"Notification permission is missing.","مجوز اعلان داده نشده است."),color=MaterialTheme.colorScheme.error)
                        if(Build.VERSION.SDK_INT>=33)TextButton(onClick={request.launch(Manifest.permission.POST_NOTIFICATIONS)}){Text(local(fa,"Allow notifications","اجازه اعلان"))}
                        TextButton(onClick={permission=PrayerReminderScheduler.canNotify(c)}){Text(local(fa,"Recheck","بررسی دوباره"))}
                    }
                    if(!PrayerReminderScheduler.exact(c))Text(local(fa,"Android may delay reminders without exact-alarm permission.","بدون مجوز زنگ دقیق، اندروید ممکن است اعلان را با تأخیر اجرا کند."),style=MaterialTheme.typography.bodySmall)
                }
                Text(local(fa,"Important reminders use the Android notification channel, not a full-screen alarm.","یادآوری مهم از کانال اعلان اندروید استفاده می‌کند و زنگ تمام‌صفحه نیست."),style=MaterialTheme.typography.bodySmall)
            }
            }
        }
    }
    if(pickDate!=0)PlannerDatePicker(fa,when(pickDate){1->start?:due?:AppTime.localDate();2->due?:start?:AppTime.localDate();else->untilRaw?.let(LocalDate::parse)?:start?:due?:AppTime.localDate()},fa,{pickDate=0}){
        when(pickDate){1->startRaw=it.toString();2->dueRaw=it.toString();3->untilRaw=it.toString()};pickDate=0
    }
    if(chooseList)ListPicker(fa,listId,{chooseList=false}){listId=it;chooseList=false}
    reminderId?.let{id->key(id){ReminderDialog(fa,reminders.firstOrNull{it.id==id},start!=null,due!=null,{reminderId=null}){
        reminderRaw=encodeReminders(reminders.filterNot{r->r.id==it.id}+it);reminderId=null
    }}}
    if(discard)DraftExit(fa,valid&&!busy,{discard=false;saveTask()},{discard=false;onClose()},{discard=false})
}
@Composable private fun ReminderDialog(fa:Boolean,initial:TaskReminder?,hasStart:Boolean,hasDue:Boolean,onClose:()->Unit,onSave:(TaskReminder)->Unit){
    val anchors=ReminderAnchor.entries.filter{if(it==ReminderAnchor.START)hasStart else hasDue}
    var anchor by rememberSaveable{mutableStateOf(initial?.anchor?.takeIf{it in anchors}?.name?:anchors.firstOrNull()?.name?:ReminderAnchor.DUE.name)}
    var lead by rememberSaveable{mutableStateOf(initial?.leadMinutes?.toString()?:"0")}
    var mode by rememberSaveable{mutableStateOf(if(initial?.mode==ReminderMode.IMPORTANT)ReminderMode.IMPORTANT.name else ReminderMode.NOTIFICATION.name)}
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Reminder","یادآوری"))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(anchors.isNotEmpty())ChoiceMenu(ReminderAnchor.valueOf(anchor),anchors,{if(it==ReminderAnchor.START)local(fa,"Start date","تاریخ شروع")else local(fa,"Due date","مهلت")}){anchor=it.name}
            OutlinedTextField(lead,{lead=ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(5)},label={Text(local(fa,"Minutes before (0–10080)","دقیقه قبل (۰ تا ۱۰۰۸۰)"))},singleLine=true)
            ChoiceMenu(ReminderMode.valueOf(mode),listOf(ReminderMode.NOTIFICATION,ReminderMode.IMPORTANT),{if(it==ReminderMode.IMPORTANT)local(fa,"Important notification","اعلان مهم")else local(fa,"Normal notification","اعلان عادی")}){mode=it.name}
        }
    },confirmButton={TextButton(enabled=ReminderAnchor.valueOf(anchor) in anchors&&lead.toIntOrNull()?.let{it in 0..10080}==true,onClick={
        onSave(TaskReminder(initial?.id?:UUID.randomUUID().toString(),ReminderAnchor.valueOf(anchor),lead.toInt(),ReminderMode.valueOf(mode),initial?.enabled?:true))
    }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick=onClose){Text(local(fa,"Cancel","انصراف"))}})
}
