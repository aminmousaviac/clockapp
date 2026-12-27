package ir.clockapp.feature.calendar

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import java.util.UUID

internal fun eventCategory(c:EventCategory,fa:Boolean)=when(c){
    EventCategory.EVENT->local(fa,"Event","رویداد");EventCategory.BIRTHDAY->local(fa,"Birthday","تولد")
    EventCategory.ANNIVERSARY->local(fa,"Anniversary","سالگرد");EventCategory.MEETING->local(fa,"Meeting","جلسه");EventCategory.NOTE->local(fa,"Note","یادداشت")
}
internal fun eventTime(minute:Int)=String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60)
internal fun monthTitle(date:LocalDate,solar:Boolean,fa:Boolean):String{
    if(!solar)return date.format(java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy",if(fa)Locale.forLanguageTag("fa")else Locale.ENGLISH))
    return ClockFormat.date(PlannerDates.monthStart(date,true),CalendarMode.PERSIAN,DateStyle.FULL,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa).substringAfter(if(fa)"، "else", ").substringAfter(" ")
}
@Composable internal fun PlannerDatePicker(fa:Boolean,initial:LocalDate,solarInitial:Boolean,onClose:()->Unit,onChoose:(LocalDate)->Unit){
    var solar by rememberSaveable{mutableStateOf(solarInitial)}
    var picked by rememberSaveable{mutableStateOf(initial.toEpochDay())}
    var month by rememberSaveable{mutableStateOf(initial.toEpochDay())}
    val selected=LocalDate.ofEpochDay(picked)
    val shown=LocalDate.ofEpochDay(month)
    fun number(value:Int)=ClockFormat.digits(value.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
    AlertDialog(onDismissRequest=onClose,title={Text(ClockFormat.date(selected,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.FULL,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa),style=MaterialTheme.typography.titleMedium)},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(solar,{solar=true},label={Text(local(fa,"Solar Hijri","شمسی"))})
                FilterChip(!solar,{solar=false},label={Text(local(fa,"Gregorian","میلادی"))})
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick={month=PlannerDates.moveMonth(shown,-1,solar).toEpochDay()}){Text(local(fa,"Previous","ماه قبل"))}
                Text(monthTitle(shown,solar,fa),Modifier.weight(1f),textAlign=TextAlign.Center,style=MaterialTheme.typography.titleSmall)
                TextButton(onClick={month=PlannerDates.moveMonth(shown,1,solar).toEpochDay()}){Text(local(fa,"Next","ماه بعد"))}
            }
            Row(Modifier.fillMaxWidth()){
                (if(fa)listOf("ش","ی","د","س","چ","پ","ج")else listOf("Sa","Su","Mo","Tu","We","Th","Fr")).forEach{
                    Text(it,Modifier.weight(1f),textAlign=TextAlign.Center,style=MaterialTheme.typography.labelMedium)
                }
            }
            PlannerDates.grid(shown,solar).chunked(7).forEach{week->
                Row(Modifier.fillMaxWidth()){
                    week.forEachIndexed{column,day->
                        if(day==null||day<PlannerDates.min||day>PlannerDates.max)Spacer(Modifier.weight(1f).height(40.dp))
                        else{
                            val chosen=day==selected
                            Box(Modifier.weight(1f).height(40.dp).clip(Neo.shape)
                                .background(if(chosen)MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                .selectable(selected=chosen,onClick={picked=day.toEpochDay()}),contentAlignment=Alignment.Center){
                                Text(number(if(solar)PersianCalendar.fromGregorian(day).day else day.dayOfMonth),
                                    color=if(chosen)MaterialTheme.colorScheme.onPrimary else if(column==6)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
            TextButton(onClick={val today=ir.clockapp.core.time.AppTime.localDate();picked=today.toEpochDay();month=picked}){Text(local(fa,"Today","امروز"))}
        }
    },confirmButton={TextButton(onClick={onChoose(selected)}){Text(local(fa,"Choose","انتخاب"))}},dismissButton={TextButton(onClick=onClose){Text(local(fa,"Cancel","انصراف"))}})
}
@Composable internal fun PlannerEditor(fa:Boolean,initial:PlannerEvent,solar:Boolean,onClose:()->Unit,busy:Boolean=false,saveStatus:String="",isNew:Boolean=false,occurrenceOnly:Boolean=false,onSave:(PlannerEvent)->Unit){
    val c=LocalContext.current
    val initialTitle=if(isNew)"" else initial.title
    var title by rememberSaveable(initial.id){mutableStateOf(initialTitle)}
    var notes by rememberSaveable(initial.id){mutableStateOf(initial.notes)}
    var category by rememberSaveable(initial.id){mutableStateOf(initial.category.name)}
    var dateRaw by rememberSaveable(initial.id){mutableStateOf(initial.date.toString())}
    var untilRaw by rememberSaveable(initial.id){mutableStateOf(initial.until?.toString())}
    val date=LocalDate.parse(dateRaw)
    val until=untilRaw?.let(LocalDate::parse)
    var pick by rememberSaveable{mutableIntStateOf(0)}
    var allDay by rememberSaveable(initial.id){mutableStateOf(initial.startMinute==null)}
    var start by rememberSaveable(initial.id){mutableIntStateOf(initial.startMinute?:540)}
    var endOn by rememberSaveable(initial.id){mutableStateOf(initial.endMinute!=null)}
    var end by rememberSaveable(initial.id){mutableIntStateOf(initial.endMinute?:600)}
    var repeat by rememberSaveable(initial.id){mutableStateOf(initial.repeat.name)}
    var basis by rememberSaveable(initial.id){mutableStateOf(initial.basis.name)}
    var short by rememberSaveable(initial.id){mutableStateOf(initial.shortMonth.name)}
    var interval by rememberSaveable(initial.id){mutableStateOf(initial.interval.toString())}
    var weekdays by rememberSaveable(initial.id){mutableIntStateOf(initial.weekdaysMask)}
    var nth by rememberSaveable(initial.id){mutableStateOf(initial.nthWeekday)}
    var allDayMinute by rememberSaveable(initial.id){mutableIntStateOf(initial.allDayMinute)}
    var color by rememberSaveable(initial.id){mutableIntStateOf(initial.color)}
    var leads by rememberSaveable(initial.id){mutableStateOf(initial.reminders.sorted().joinToString(","))}
    val reminders=leads.split(",").mapNotNull{it.toIntOrNull()}.toSet()
    var leadText by rememberSaveable{mutableStateOf("15")}
    var enabled by rememberSaveable(initial.id){mutableStateOf(initial.remindersEnabled)}
    var permission by remember{mutableStateOf(PrayerReminderScheduler.canNotify(c))}
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){permission=PrayerReminderScheduler.canNotify(c)}
    val mode=EventRepeat.valueOf(repeat)
    val valid=title.isNotBlank()&&(allDay||!endOn||end>start)&&(until==null||until>=date)&&
        (mode==EventRepeat.NONE||interval.toIntOrNull()?.let{it in 1..365}==true)
    fun format(d:LocalDate)=ClockFormat.date(d,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa)
    fun chooseTime(minute:Int,save:(Int)->Unit){TimePickerDialog(c,{_,h,m->save(h*60+m)},(minute/60).coerceAtMost(23),minute%60,true).show()}
    var exiting by rememberSaveable{mutableStateOf(false)}
    val dirty=title!=initialTitle || date!=initial.date || notes!=initial.notes || category!=initial.category.name ||
        color!=initial.color || until!=initial.until || (if(allDay)null else start)!=initial.startMinute ||
        (if(allDay||!endOn)null else end)!=initial.endMinute || mode!=initial.repeat || basis!=initial.basis.name ||
        short!=initial.shortMonth.name || interval!=initial.interval.toString() || weekdays!=initial.weekdaysMask || nth!=initial.nthWeekday ||
        reminders.toSet()!=initial.reminders.toSet() || enabled!=initial.remindersEnabled || allDayMinute!=initial.allDayMinute
    fun saveEvent(){
        if(!valid||busy)return
        onSave(initial.copy(title=title.trim(),date=date,startMinute=if(allDay)null else start,endMinute=if(allDay||!endOn)null else end,notes=notes,category=EventCategory.valueOf(category),color=color,repeat=mode,basis=RepeatCalendar.valueOf(basis),shortMonth=ShortMonthRule.valueOf(short),until=until,reminders=reminders,remindersEnabled=enabled,exceptions=initial.exceptions.filter{it>=date}.toSet(),
            interval=if(mode==EventRepeat.NONE)1 else interval.toInt(),weekdaysMask=if(mode==EventRepeat.WEEKLY)weekdays else 0,
            nthWeekday=if(mode==EventRepeat.MONTHLY||mode==EventRepeat.YEARLY)nth else null,allDayMinute=allDayMinute))
    }
    fun close(){if(!busy){if(dirty)exiting=true else onClose()}}
    ChallengeFullPage(local(fa,"Personal event","رویداد شخصی"),fa,::close){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if(saveStatus.isNotBlank())Text(saveStatus,style=MaterialTheme.typography.bodySmall)
            if(initial.exceptions.any{it<date})Text(local(fa,"Exceptions before the new start will be removed.","استثناهای پیش از شروع جدید حذف می‌شوند."),color=MaterialTheme.colorScheme.error)
            FormActions(local(fa,"Save event","ذخیره رویداد"),::saveEvent,local(fa,"Cancel","انصراف"),::close,enabled=valid,busy=busy)
        }){
            OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"Event title","عنوان رویداد"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            ChoiceMenu(EventCategory.valueOf(category),EventCategory.entries,{eventCategory(it,fa)}){category=it.name;if(!occurrenceOnly && (it==EventCategory.BIRTHDAY||it==EventCategory.ANNIVERSARY)){if(repeat!=EventRepeat.YEARLY.name){interval="1";weekdays=0;nth=null};repeat=EventRepeat.YEARLY.name;allDay=true}}
            NeoOutlinedButton(onClick={pick=1},modifier=Modifier.fillMaxWidth()){Text(format(date))}
            Row(verticalAlignment=Alignment.CenterVertically){Text(local(fa,"All day","تمام روز"),Modifier.weight(1f));Switch(allDay,{allDay=it})}
            if(!allDay){
                NeoOutlinedButton(onClick={chooseTime(start){start=it}},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Start: ","شروع: ")+eventTime(start))}
                Row(verticalAlignment=Alignment.CenterVertically){Text(local(fa,"End time","زمان پایان"),Modifier.weight(1f));Switch(endOn,{endOn=it})}
                if(endOn){NeoOutlinedButton(onClick={chooseTime(end){end=it}},modifier=Modifier.fillMaxWidth()){Text(local(fa,"End: ","پایان: ")+eventTime(end))}
                    if(end<=start)Text(local(fa,"End must be after start on the same day.","پایان باید بعد از شروع در همان روز باشد."),color=MaterialTheme.colorScheme.error)}
            }
            if(occurrenceOnly)Text(local(fa,"Only this occurrence changes. The repeat rule stays with the series.","فقط همین نوبت تغییر می‌کند. الگوی تکرار مجموعه حفظ می‌شود."))
            else {
            Text(local(fa,"Repeat","تکرار"),style=MaterialTheme.typography.titleLarge)
            ChoiceMenu(mode,EventRepeat.entries,{when(it){EventRepeat.NONE->local(fa,"Never","بدون تکرار");EventRepeat.DAILY->local(fa,"Daily","روزانه");EventRepeat.WEEKLY->local(fa,"Weekly","هفتگی");EventRepeat.MONTHLY->local(fa,"Monthly","ماهانه");EventRepeat.YEARLY->local(fa,"Yearly","سالانه")}}){if(repeat!=it.name){interval="1";weekdays=0;nth=null};repeat=it.name;if(it==EventRepeat.NONE)untilRaw=null}
            if(mode in listOf(EventRepeat.MONTHLY,EventRepeat.YEARLY)){
                ChoiceMenu(RepeatCalendar.valueOf(basis),RepeatCalendar.entries,{if(it==RepeatCalendar.SOLAR)local(fa,"Solar Hijri recurrence","تکرار شمسی")else local(fa,"Gregorian recurrence","تکرار میلادی")}){basis=it.name}
                ChoiceMenu(ShortMonthRule.valueOf(short),ShortMonthRule.entries,{if(it==ShortMonthRule.LAST_DAY)local(fa,"Short month: last day","ماه کوتاه: روز آخر")else local(fa,"Short month: skip","ماه کوتاه: رد شود")}){short=it.name}
            }
            if(mode!=EventRepeat.NONE){
                ir.clockapp.core.designsystem.DetailPage(local(fa,"Custom repeat pattern","الگوی تکرار اختصاصی"),ClockFormat.digits(local(fa,"Every $interval cycle(s)","هر $interval دوره"),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)){
                    OutlinedTextField(interval,{interval=ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(3)},
                        label={Text(local(fa,"Repeat interval (1–365)","فاصله تکرار (۱ تا ۳۶۵)"))},singleLine=true,
                        isError=interval.toIntOrNull()?.let{it in 1..365}!=true,modifier=Modifier.fillMaxWidth())
                    if(mode==EventRepeat.WEEKLY){
                        Text(local(fa,"Days of the week; none means the original weekday.","روزهای هفته؛ بدون انتخاب یعنی روز هفته تاریخ شروع."))
                        java.time.DayOfWeek.entries.forEach{day->
                            val bit=1 shl (day.value-1)
                            CheckOption(day.getDisplayName(java.time.format.TextStyle.FULL,if(fa)Locale.forLanguageTag("fa")else Locale.ENGLISH),
                                weekdays and bit!=0,{on->weekdays=if(on)weekdays or bit else weekdays and bit.inv()})
                        }
                    }
                    if(mode==EventRepeat.MONTHLY||mode==EventRepeat.YEARLY){
                        val options=listOf(0,1,2,3,4,5,-1)
                        ChoiceMenu(nth?:0,options,{n->when(n){
                            0->local(fa,"Same day of month","همان روز ماه")
                            -1->local(fa,"Last matching weekday","آخرین روز هفته مطابق تاریخ شروع")
                            else->local(fa,"Weekday occurrence $n","روز هفته شماره $n مطابق تاریخ شروع")
                        }}){nth=it.takeUnless{n->n==0}}
                    }
                }
                NeoOutlinedButton(onClick={pick=2},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Repeat until: ","تکرار تا: ")+(until?.let(::format)?:local(fa,"No end date","بدون پایان")))}
                if(until!=null)TextButton(onClick={untilRaw=null}){Text(local(fa,"Remove end date","حذف تاریخ پایان"))}
            }
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Notes & color","یادداشت و رنگ"),if(notes.isNotBlank())local(fa,"Has notes","دارای یادداشت")else ""){
            OutlinedTextField(notes,{notes=it.take(2000)},label={Text(local(fa,"Notes","یادداشت"))},modifier=Modifier.fillMaxWidth(),minLines=2)
            SharedColorField(fa,local(fa,"Event color","رنگ رویداد"),PaletteCatalog.opaque(color),0xff7861c7L,{it?.let{color=it.toInt()}})
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Reminders","یادآوری‌ها"),if(enabled&&reminders.isNotEmpty())ClockFormat.digits(local(fa,"${reminders.size} active","${reminders.size} فعال"),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)else local(fa,"Off","خاموش")){
            Text(local(fa,"Reminders appear as notifications, not wake-up alarms.","یادآوری‌ها به‌صورت اعلان نمایش داده می‌شوند، نه زنگ بیدارباش."),style=MaterialTheme.typography.bodySmall)
            if(allDay)NeoOutlinedButton(onClick={chooseTime(allDayMinute){allDayMinute=it}},modifier=Modifier.fillMaxWidth()){
                Text(local(fa,"All-day reminder reference: ","ساعت مبنای یادآوری تمام‌روز: ")+eventTime(allDayMinute))
            }
            Row(verticalAlignment=Alignment.CenterVertically){Text(local(fa,"Enable reminders","فعال‌سازی یادآوری"),Modifier.weight(1f));Switch(enabled,{enabled=it})}
            reminders.sorted().forEach{m->Row(verticalAlignment=Alignment.CenterVertically){Text(ClockFormat.digits(local(fa,"$m minutes before","$m دقیقه قبل"),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN),Modifier.weight(1f));TextButton(onClick={leads=(reminders-m).sorted().joinToString(",")}){Text(local(fa,"Remove","حذف"))}}}
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                OutlinedTextField(leadText,{leadText=ClockFormat.digits(it,ClockDigits.LATIN).filter{ch->ch in '0'..'9'}.take(5)},label={Text(local(fa,"Minutes before","دقیقه قبل"))},singleLine=true,modifier=Modifier.weight(1f))
                TextButton(enabled=reminders.size<20&&leadText.toIntOrNull()?.let{it in 0..10080&&it !in reminders}==true,onClick={leads=(reminders+leadText.toInt()).sorted().joinToString(",")}){Text(local(fa,"Add","افزودن"))}
            }
            Text(local(fa,"Up to 20 reminders, zero to 10080 minutes before.","تا ۲۰ یادآوری، صفر تا ۱۰٬۰۸۰ دقیقه قبل."),style=MaterialTheme.typography.bodySmall)
            if(enabled&&reminders.isNotEmpty()&&!permission){
                Text(local(fa,"Notification permission is missing.","مجوز اعلان داده نشده است."),color=MaterialTheme.colorScheme.error)
                if(Build.VERSION.SDK_INT>=33)NeoOutlinedButton(onClick={request.launch(Manifest.permission.POST_NOTIFICATIONS)}){Text(local(fa,"Allow notifications","اجازه اعلان"))}
                TextButton(onClick={runCatching{c.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,c.packageName))}}){Text(local(fa,"Notification settings","تنظیمات اعلان گوشی"))}
                TextButton(onClick={permission=PrayerReminderScheduler.canNotify(c)}){Text(local(fa,"Recheck","بررسی دوباره"))}
            }
            if(enabled&&reminders.isNotEmpty()&&!PrayerReminderScheduler.exact(c))Text(local(fa,"Android may delay reminders without exact-alarm access.","بدون مجوز زنگ دقیق، اعلان ممکن است با تأخیر برسد."),style=MaterialTheme.typography.bodySmall)
        }}
    }
    if(exiting)DraftExit(fa,valid&&!busy,{exiting=false;saveEvent()},{exiting=false;onClose()},{exiting=false})
    if(pick!=0)PlannerDatePicker(fa,if(pick==1)date else until?:date,solar,{pick=0}){d->if(pick==1){dateRaw=d.toString();if(until!=null&&until<d)untilRaw=null}else if(d>=date)untilRaw=d.toString();pick=0}
}
