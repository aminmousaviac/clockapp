package ir.clockapp.feature.calendar

import androidx.compose.foundation.horizontalScroll

import ir.clockapp.feature.planner.TaskDayPreview

import ir.clockapp.core.time.AppTime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.challenge.ChallengeConfig
import ir.clockapp.engine.smartwake.*
import ir.clockapp.feature.alarms.DefinitionEditor
import ir.clockapp.feature.alarms.plainWindow
import ir.clockapp.feature.widget.openWidgetManager
import java.time.*
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable fun CalendarScreen(fa:Boolean,initialDate:LocalDate?=null,openNewEvent:Boolean=false,onEntryConsumed:()->Unit={},onPrayer:(LocalDate)->Unit,onTasksForDate:((LocalDate)->Unit)?=null){
    val c=LocalContext.current
    val today=AppTime.localDate()
    var dateRaw by rememberSaveable(initialDate){mutableStateOf((initialDate?.coerceIn(PlannerDates.min,PlannerDates.max)?:today).toString())}
    val date=LocalDate.parse(dateRaw)
    var solar by rememberSaveable{mutableStateOf(true)}
    var mode by rememberSaveable{mutableIntStateOf(0)}
    var pick by rememberSaveable{mutableStateOf(false)}
    var query by rememberSaveable{mutableStateOf("")}
    var status by rememberSaveable{mutableStateOf("")}
    val revision by PlannerStore.revision.collectAsState()
    var retry by remember{mutableIntStateOf(0)}
    var eventLoad by remember{mutableStateOf<Result<List<PlannerEvent>>?>(null)}
    LaunchedEffect(revision,retry){
        eventLoad=withContext(Dispatchers.IO){runCatching{PlannerStore.events(c)}}
    }
    val events=eventLoad?.getOrNull().orEmpty()
    val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    val alarmRevision by AlarmEngine.revision.collectAsState()
    val alarmLoad=remember(alarmRevision){runCatching{AlarmEngine.profiles(c) to AlarmEngine.state(c)}}
    val profiles=alarmLoad.getOrNull()?.first.orEmpty()
    val alarms=alarmLoad.getOrNull()?.second?.alarms.orEmpty().filter{!it.test&&it.timerDurationMs==0L&&it.profileId==null}
    val digits=if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN
    fun select(d:LocalDate){dateRaw=d.coerceIn(PlannerDates.min,PlannerDates.max).toString()}
    var editing by rememberSaveable(stateSaver=androidx.compose.runtime.saveable.Saver<PlannerEvent?,String>(
        save={it?.let{event->PlannerCodec.encode(event).toString()}},
        restore={PlannerCodec.decode(org.json.JSONObject(it))}
    )){mutableStateOf<PlannerEvent?>(null)}
    var quickEventId by rememberSaveable{mutableStateOf<String?>(null)}
    var quickEventDate by rememberSaveable{mutableStateOf<String?>(null)}
    LaunchedEffect(openNewEvent,eventLoad?.isSuccess==true){
        if(openNewEvent&&eventLoad?.isSuccess==true){
            if(editing==null&&quickEventId==null){
                quickEventId=UUID.randomUUID().toString();quickEventDate=today.toString();select(today)
            }
            onEntryConsumed()
        }
    }
    val quickDraft=remember(quickEventId,quickEventDate,fa){
        quickEventId?.let{id->quickEventDate?.let{raw->PlannerEvent(id,local(fa,"New event","رویداد جدید"),LocalDate.parse(raw))}}
    }
    var exception by rememberSaveable(stateSaver=androidx.compose.runtime.saveable.Saver<Pair<String,LocalDate>?,List<String>>(
        save={it?.let{pair->listOf(pair.first,pair.second.toString())}},
        restore={it[0] to LocalDate.parse(it[1])}
    )){mutableStateOf<Pair<String,LocalDate>?>(null)}
    var editChoice by remember{mutableStateOf<PlannerOccurrence?>(null)}
    var delete by remember{mutableStateOf<PlannerOccurrence?>(null)}
    var alarmId by rememberSaveable{mutableStateOf<String?>(null)}
    fun changed(block:()->Unit,onSuccess:()->Unit){
        if(busy)return
        busy=true
        status=""
        scope.launch{
            try{
                val result=withContext(Dispatchers.IO+NonCancellable){
                    runCatching{block()}.map{runCatching{PlannerReminderScheduler.changed(c)}.isSuccess}
                }
                result.onSuccess{ok->
                    status=if(ok)local(fa,"Saved","ذخیره شد")else local(fa,"Saved; refresh needs attention","ذخیره شد؛ بررسی زمان‌بندی لازم است")
                    onSuccess()
                }.onFailure{status=local(fa,"Could not save calendar changes. Data was not reset.","ذخیره تغییرات تقویم ناموفق؛ اطلاعات بازنشانی نشده‌اند.")}
            }finally{busy=false}
        }
    }
    if(eventLoad==null){
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(local(fa,"Loading calendar…","در حال خواندن تقویم…"))
        return
    }
    if(eventLoad?.isFailure==true){
        StatusNotice(NoticeKind.ERROR,local(fa,"Calendar data unavailable","اطلاعات تقویم در دسترس نیست"),
            local(fa,"Saved events were not reset. Retry.","رویدادها بازنشانی نشده‌اند؛ دوباره تلاش کن."),local(fa,"Retry","تلاش مجدد"),{retry++})
        return
    }
    if(alarmLoad.isFailure)StatusNotice(NoticeKind.ATTENTION,local(fa,"Alarm information unavailable","اطلاعات زنگ در دسترس نیست"),
        local(fa,"Calendar events are available, but planned alarms cannot be shown reliably.","رویدادهای تقویم در دسترس‌اند، اما نمایش قابل اعتماد زنگ‌ها ممکن نیست."))
    alarmId?.let{id->
        val now=AppTime.localTime().plusMinutes(5)
        val initial=remember(id){WakeProfile(id,local(fa,"Calendar alarm","زنگ تقویم"),alarm=AlarmSpec(hour=if(date==today)now.hour else 7,minute=if(date==today)now.minute else 0,days=0),window=plainWindow(),groupId=null,onceDate=date,dateLocked=true)}
        key(id){LaunchedEffect(id){status=""};DefinitionEditor(fa,initial,ChallengeConfig(),ChallengeConfig(),onCancel={alarmId=null},onSave={p,ch,ck->
            runCatching{AlarmEngine.saveProfile(c,p,ch,ck,fixedDate=date)}.onSuccess{ok->
                status=if(ok)local(fa,"Alarm saved for selected date","زنگ برای تاریخ انتخاب‌شده ذخیره شد")else local(fa,"Saved; check alarm permissions","ذخیره شد؛ مجوزهای زنگ را بررسی کن")
                alarmId=null
            }.onFailure{status=local(fa,"Could not save dated alarm","ذخیره زنگ تاریخ‌دار ناموفق")}
        },fixedDate=date,isNew=true,saveError=status)}
        return
    }
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        FilterChip(solar,{solar=true},label={Text(local(fa,"Solar Hijri","شمسی"))})
        FilterChip(!solar,{solar=false},label={Text(local(fa,"Gregorian","میلادی"))})
        TextButton(onClick={select(today)}){Text(local(fa,"Today","امروز"))}
    }
    ir.clockapp.feature.music.ChoiceMenu(mode,listOf(0,1,2,3,4),{i->when(i){
        0->local(fa,"Month view","نمای ماه")
        1->local(fa,"Year view","نمای سال")
        2->local(fa,"Agenda","دستور کار")
        3->local(fa,"Day view","نمای روز")
        else->local(fa,"Week view","نمای هفته")
    }}){mode=it}
    fun shift(direction:Int)=when(mode){
        1->PlannerDates.moveMonth(date,12*direction,solar)
        3->date.plusDays(direction.toLong())
        4->date.plusWeeks(direction.toLong())
        else->PlannerDates.moveMonth(date,direction,solar)
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        TextButton(onClick={select(shift(-1))},
            modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=local(fa,"Previous period","بازه قبل")}){Text(if(fa)"›"else"‹")}
        NeoOutlinedButton(onClick={pick=true},modifier=Modifier.weight(1f)){Text((if(mode==3||mode==4)ClockFormat.date(date,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,digits,fa)else monthTitle(date,solar,fa))+" ▾")}
        TextButton(onClick={select(shift(1))},
            modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=local(fa,"Next period","بازه بعد")}){Text(if(fa)"‹"else"›")}
    }
    val p=PersianCalendar.fromGregorian(date)
    if(p.year !in IranHolidays.supportedYears)Text(local(fa,"No complete annual holiday dataset for this year.","داده کامل تعطیلات رسمی این سال در دسترس نیست."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
    if(mode==0){
        CalendarGrid(fa,date,solar,events,today,::select)
    }else if(mode==1){
        val yearStart=if(solar)PersianCalendar.toGregorian(PersianDate(p.year,1,1))else date.withDayOfYear(1)
        (0..11).chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
            row.forEach{i->
                val d=PlannerDates.moveMonth(yearStart,i,solar)
                val grid=PlannerDates.grid(d,solar).filterNotNull()
                val holidays=grid.count{it.dayOfWeek==DayOfWeek.FRIDAY||IranHolidays.official(PersianCalendar.fromGregorian(it))!=null}
                val eventDays=grid.count{day->events.any{it.occurs(day)}}
                OutlinedCard(onClick={select(d);mode=0},modifier=Modifier.weight(1f)){
                    Column(Modifier.padding(10.dp)){Text(monthTitle(d,solar,fa),style=MaterialTheme.typography.titleSmall);Text(ClockFormat.digits(local(fa,"$holidays holidays · $eventDays event days","$holidays تعطیل · $eventDays روز برنامه"),digits),style=MaterialTheme.typography.bodySmall)}
                }
            }
        }}
    }else if(mode==4){
        val first=date.minusDays(((date.dayOfWeek.value+1)%7).toLong())
        (0L..6L).forEach{delta->
            val day=first.plusDays(delta)
            if(day in PlannerDates.min..PlannerDates.max){
                val count=events.count{it.occurs(day)}
                GoalChoice(ClockFormat.date(day,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.FULL,digits,fa),
                    local(fa,"$count events","$count رویداد"),day==date,{select(day)})
            }
        }
    }else if(mode==2){
        OutlinedTextField(query,{query=it},label={Text(local(fa,"Search upcoming events and occasions","جست‌وجوی رویدادها و مناسبت‌ها"))},singleLine=true,modifier=Modifier.fillMaxWidth())
        Text(local(fa,"Next 30 days from the selected date","۳۰ روز از تاریخ انتخاب‌شده"),style=MaterialTheme.typography.bodySmall)
        val items=remember(events,date,query){PlannerPolicy.agenda(events,date).filter{it.event.title.contains(query,true)||it.event.notes.contains(query,true)}.take(150)}
        items.forEach{item->
            OutlinedCard(onClick={select(item.date);mode=0},modifier=Modifier.fillMaxWidth()){
                Column(Modifier.padding(8.dp)){Text(item.event.title);Text(ClockFormat.date(item.date,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,digits,fa)+" · "+(item.event.startMinute?.let(::eventTime)?:local(fa,"All day","تمام روز")),style=MaterialTheme.typography.bodySmall)}
            }
        }
        (0L..29L).map{date.plusDays(it)}.forEach{d->
            IranHolidays.occasions(PersianCalendar.fromGregorian(d)).filter{it.title(fa).contains(query,true)}.forEach{o->
                TextButton(onClick={select(d);mode=0}){Text(ClockFormat.date(d,CalendarMode.PERSIAN,DateStyle.SHORT,digits,fa)+" · "+o.title(fa))}
            }
        }
        if(items.isEmpty())Text(local(fa,"No matching personal events in this period.","رویداد شخصی مطابق جست‌وجو در این بازه نیست."),style=MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Text(ClockFormat.date(date,CalendarMode.BOTH,DateStyle.FULL,digits,fa),style=MaterialTheme.typography.titleMedium)
            Text(local(fa,"Hijri (estimated): ","قمری (تقریبی): ")+ClockFormat.digits(PlannerDates.lunar(date),digits),style=MaterialTheme.typography.bodySmall)
            if(date.dayOfWeek==DayOfWeek.FRIDAY)Text(local(fa,"Friday · weekly holiday","جمعه · تعطیل هفتگی"))
            IranHolidays.occasions(p).forEach{o->Text(o.title(fa),color=if(o.holiday)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)}
            if(IranHolidays.occasions(p).isEmpty())Text(local(fa,"No listed occasion","مناسبت ثبت‌شده‌ای نیست"),style=MaterialTheme.typography.bodySmall)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        NeoButton(onClick={exception=null;quickEventId=UUID.randomUUID().toString();quickEventDate=date.toString()},modifier=Modifier.weight(1f)){Text(local(fa,"Add event","افزودن رویداد"))}
        NeoOutlinedButton(onClick={onPrayer(date)},modifier=Modifier.weight(1f)){Text(local(fa,"Prayer times","اوقات شرعی"))}
    }
    val selectedEvents=PlannerPolicy.day(events,date)
    SectionHeading(local(fa,"Personal events","رویدادهای شخصی"))
    if(selectedEvents.isEmpty())Text(local(fa,"No events on this day.","رویدادی برای این روز ثبت نشده است."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    selectedEvents.forEach{e->
        NeoPanel(Modifier.fillMaxWidth()){
            Column(Modifier.padding(10.dp)){
                Text("● "+e.title,color=Color(ClockColors.safe(e.color,MaterialTheme.colorScheme.surface.toArgb())),style=MaterialTheme.typography.titleMedium)
                Text(eventCategory(e.category,fa)+" · "+(e.startMinute?.let(::eventTime)?:local(fa,"All day","تمام روز"))+(e.endMinute?.let{" – "+eventTime(it)}?:""))
                if(e.notes.isNotBlank())Text(e.notes,style=MaterialTheme.typography.bodySmall)
                if(e.repeat!=EventRepeat.NONE)Text(local(fa,"Repeating","تکرارشونده"),style=MaterialTheme.typography.bodySmall)
                if(e.reminders.isNotEmpty())Text(if(e.remindersEnabled)local(fa,"Reminders enabled","یادآوری فعال")else local(fa,"Reminders disabled","یادآوری غیرفعال"),style=MaterialTheme.typography.bodySmall)
                Row{TextButton(onClick={if(e.repeat==EventRepeat.NONE){exception=null;editing=e}else editChoice=PlannerOccurrence(e,date)}){Text(local(fa,"Edit","ویرایش"))};TextButton(onClick={delete=PlannerOccurrence(e,date)}){Text(local(fa,"Delete","حذف"))}}
            }
        }
    }
    if(onTasksForDate!=null)TaskDayPreview(fa,date){onTasksForDate(date)}
    HorizontalDivider()
    SectionHeading(local(fa,"Planned alarms","زنگ‌های برنامه‌ریزی‌شده"))
    val zone=AppTime.localZone()
    val targets=profiles.flatMap{p->(-2L..2L).mapNotNull{delta->val d=date.plusDays(delta);val t=p.targetInstant(d,zone)
        if(t!=null&&t.atZone(zone).toLocalDate()==date&&!WakeStore.closed(c,p.session(d)))p to t.atZone(zone).toLocalTime() else null}}
    targets.forEach{(p,t)->Text(p.title+" · "+t.toString()+(if(p.window.count>1)local(fa," · smart"," · هوشمند")else ""))}
    alarms.filter{a->a.enabled&&(a.days!=0&&(a.days and (1 shl (date.dayOfWeek.value-1)))!=0||a.days==0&&a.nextAt>0&&Instant.ofEpochMilli(a.nextAt).atZone(AppTime.localZone()).toLocalDate()==date)}.forEach{a->Text(AlarmEngine.label(c,a.id)+" · "+eventTime(a.hour*60+a.minute))}
    NeoOutlinedButton(enabled=date>=today&&alarmLoad.isSuccess,onClick={alarmId=UUID.randomUUID().toString()},modifier=Modifier.fillMaxWidth()){Text(local(fa,"New alarm for this day","زنگ جدید برای این روز"))}
    SettingsGroup(local(fa,"Calendar options","گزینه‌های تقویم")){
    NeoOutlinedButton(onClick={openWidgetManager(c,fa,kind=2)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"My widgets","ویجت‌های من"))}
    Text(local(fa,"Annual holiday data 1400–1406; selected fixed occasions. Historical calendars may differ from later announcements. Hijri conversion is estimated.","داده تعطیلات سالانه ۱۴۰۰ تا ۱۴۰۶ و مناسبت‌های ثابت منتخب؛ تقویم تاریخی ممکن است با اعلام‌های بعدی متفاوت باشد. تاریخ قمری تقریبی است."),style=MaterialTheme.typography.bodySmall)
    }
    if(status.isNotBlank())Text(status)
    if(pick)PlannerDatePicker(fa,date,solar,{pick=false}){select(it);pick=false}
    editChoice?.let{o->AlertDialog(onDismissRequest={editChoice=null},title={Text(local(fa,"Edit repeating event","ویرایش رویداد تکرارشونده"))},text={Text(o.event.title)},confirmButton={TextButton(onClick={
        exception=o.event.id to o.date;editing=o.event.copy(id=UUID.randomUUID().toString(),date=o.date,repeat=EventRepeat.NONE,until=null,exceptions=emptySet(),interval=1,weekdaysMask=0,nthWeekday=null);editChoice=null
    }){Text(local(fa,"Only this occurrence","فقط این رخداد"))}},dismissButton={TextButton(onClick={exception=null;editing=o.event;editChoice=null}){Text(local(fa,"Entire series","کل سری"))}})}
    (editing?:quickDraft)?.let{e->key(e.id){PlannerEditor(fa,e,solar,{if(!busy){editing=null;exception=null;quickEventId=null;quickEventDate=null}},busy=busy,saveStatus=status,isNew=editing==null,occurrenceOnly=exception!=null){value->
        val x=exception
        changed({if(x==null)PlannerStore.save(c,value)else PlannerStore.exception(c,x.first,x.second,value.copy(repeat=EventRepeat.NONE,until=null,exceptions=emptySet(),interval=1,weekdaysMask=0,nthWeekday=null))}){
            editing=null;exception=null;quickEventId=null;quickEventDate=null
        }
    }}}
    delete?.let{o->AlertDialog(onDismissRequest={if(!busy)delete=null},title={Text(local(fa,"Delete event?","حذف رویداد؟"))},
        text={Column{Text(o.event.title);if(busy)LinearProgressIndicator(Modifier.fillMaxWidth());if(status.isNotBlank())Text(status)}},
        confirmButton={TextButton(enabled=!busy,onClick={changed({PlannerStore.delete(c,o.event.id)}){delete=null}}){Text(if(o.event.repeat==EventRepeat.NONE)local(fa,"Delete","حذف")else local(fa,"Delete series","حذف کل سری"))}},dismissButton={
        if(o.event.repeat!=EventRepeat.NONE)TextButton(enabled=!busy,onClick={changed({PlannerStore.exception(c,o.event.id,o.date,null)}){delete=null}}){Text(local(fa,"Only this occurrence","فقط این رخداد"))}
        else TextButton(enabled=!busy,onClick={delete=null}){Text(local(fa,"Cancel","انصراف"))}
    })}
}
@Composable private fun CalendarGrid(fa:Boolean,date:LocalDate,solar:Boolean,events:List<PlannerEvent>,today:LocalDate,select:(LocalDate)->Unit){
    val digits=if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN
    NeoPanel(Modifier.fillMaxWidth()){
        BoxWithConstraints(Modifier.fillMaxWidth().padding(5.dp)){
            val gridWidth=maxOf(maxWidth, (336*androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)+12).dp)
            CalendarCells(fa,date,solar,events,today,select,digits,gridWidth)
        }
    }
}
@Composable private fun CalendarCells(fa:Boolean,date:LocalDate,solar:Boolean,events:List<PlannerEvent>,today:LocalDate,select:(LocalDate)->Unit,digits:ClockDigits,gridWidth:androidx.compose.ui.unit.Dp){
    Box(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())){
        Column(Modifier.width(gridWidth),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(Modifier.fillMaxWidth()){(if(fa)listOf("ش","ی","د","س","چ","پ","ج")else listOf("Sa","Su","Mo","Tu","We","Th","Fr")).forEach{n->Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(n,style=MaterialTheme.typography.labelMedium)}}}
            PlannerDates.grid(date,solar).chunked(7).forEach{week->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
                week.forEach{d->if(d==null)Spacer(Modifier.weight(1f).height(48.dp))else{
                    val p=PersianCalendar.fromGregorian(d);val holiday=IranHolidays.official(p)!=null||d.dayOfWeek==DayOfWeek.FRIDAY
                    val personal=events.filter{it.occurs(d)}
                    val label=ClockFormat.digits((if(solar)p.day else d.dayOfMonth).toString(),digits)
                    Surface(Modifier.weight(1f).heightIn(min=48.dp).clickable(role=Role.Button){select(d)}.semantics{
                        selected=d==date
                        contentDescription=ClockFormat.date(d,CalendarMode.BOTH,DateStyle.FULL,digits,fa)+
                            (if(d==today)local(fa,", today","، امروز")else "")+
                            (if(holiday)local(fa,", holiday","، تعطیل")else "")+
                            (if(personal.isNotEmpty())local(fa,", ${personal.size} events","، ${personal.size} رویداد")else "")
                    },color=if(d==date)MaterialTheme.colorScheme.primaryContainer else if(d==today)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                        border=if(d==date)BorderStroke(2.dp,MaterialTheme.colorScheme.primary)else null,shape=MaterialTheme.shapes.small){
                        Column(Modifier.padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            Text(label,color=if(holiday)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                            if(personal.isNotEmpty())Text("•",color=Color(personal.first().color),style=MaterialTheme.typography.labelSmall)
                            else if(IranHolidays.occasions(p).isNotEmpty())Text("•",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)
                        }
                    }
                }}
            }}
        }
    }
}
