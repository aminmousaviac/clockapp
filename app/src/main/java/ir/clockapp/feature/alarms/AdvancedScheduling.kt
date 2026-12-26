package ir.clockapp.feature.alarms

import ir.clockapp.core.time.AppTime

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.calendar.IranHolidays
import ir.clockapp.engine.calendar.PersianCalendar
import ir.clockapp.feature.music.ChoiceMenu
import java.time.*
import kotlin.math.roundToInt

@Composable internal fun ScheduleRules(fa:Boolean,days:Int,holiday:HolidayRule,prayer:PrayerWakeRule?,onHoliday:(HolidayRule)->Unit,onPrayer:(PrayerWakeRule?)->Unit){
    val c=LocalContext.current
    if(days==0)return
    Text(local(fa,"Holiday behavior","رفتار در تعطیلات"),style=MaterialTheme.typography.titleMedium)
    ChoiceMenu(holiday.behavior,HolidayBehavior.entries,{when(it){
        HolidayBehavior.NORMAL->local(fa,"Normal schedule","برنامه عادی")
        HolidayBehavior.SKIP->local(fa,"Skip holiday targets","رد کردن زنگ روز تعطیل")
        HolidayBehavior.ALTERNATE->local(fa,"Different time on holidays","زمان متفاوت در تعطیلات")
    }}){onHoliday(holiday.copy(behavior=it))}
    if(holiday.behavior!=HolidayBehavior.NORMAL){
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(local(fa,"Include Fridays","جمعه‌ها نیز تعطیل باشند"),Modifier.weight(1f));Switch(holiday.includeFriday,{onHoliday(holiday.copy(includeFriday=it))})}
        if(holiday.behavior==HolidayBehavior.ALTERNATE)NeoOutlinedButton(onClick={
            TimePickerDialog(c,{_,h,m->onHoliday(holiday.copy(minuteOfDay=h*60+m))},holiday.minuteOfDay/60,holiday.minuteOfDay%60,true).show()
        }){Text(local(fa,"Holiday time: ","ساعت تعطیلات: ")+LocalTime.of(holiday.minuteOfDay/60,holiday.minuteOfDay%60))}
        val years=IranHolidays.schedulingYears.sorted().joinToString("، ")
        Text(local(fa,"Automatic holiday coverage: $years. Unknown dates ring normally; date exceptions take priority.","پوشش خودکار تعطیلات: $years. تاریخ‌های نامعلوم طبق برنامه عادی زنگ می‌زنند؛ استثنای دستی اولویت دارد."),style=MaterialTheme.typography.bodySmall)
        if((0L..30L).any{IranHolidays.coverage(PersianCalendar.fromGregorian(AppTime.localDate().plusDays(it)).year)!=IranHolidays.Coverage.SCHEDULING})
            Text(local(fa,"Holiday coverage is missing for part of the next 30 days.","پوشش تعطیلات برای بخشی از ۳۰ روز آینده موجود نیست."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
        Text(local(fa,"Prayer-relative alarm","زنگ وابسته به اوقات شرعی"),Modifier.weight(1f))
        Switch(prayer!=null,{onPrayer(if(it)PrayerWakeRule(PrayerStore.read(c))else null)})
    }
    prayer?.let{r->
        Text(r.settings.place.title(fa)+" · "+r.settings.method.name+" · "+r.settings.place.zone,style=MaterialTheme.typography.titleMedium)
        Text(local(fa,"Saved city and calculation settings are a snapshot. Later changes in Prayer settings do not move this alarm.","شهر و روش محاسبه به‌صورت مستقل ذخیره می‌شوند؛ تغییر تنظیمات عمومی اوقات شرعی، این زنگ را جابه‌جا نمی‌کند."),style=MaterialTheme.typography.bodySmall)
        NeoOutlinedButton(onClick={onPrayer(r.copy(settings=PrayerStore.read(c)))}){Text(local(fa,"Use current prayer settings","استفاده از تنظیمات فعلی اوقات شرعی"))}
        ChoiceMenu(r.event,PrayerEvent.entries,{PrayerLabels.name(it,fa)}){onPrayer(r.copy(event=it))}
        Text(local(fa,"Minutes relative to prayer: ","اختلاف دقیقه با وقت شرعی: ")+r.offsetMinutes)
        Slider(r.offsetMinutes.toFloat(),{onPrayer(r.copy(offsetMinutes=it.roundToInt()))},valueRange=-180f..180f)
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf(-30,-20,-10,0,10,20,30).forEach{n->TextButton(onClick={onPrayer(r.copy(offsetMinutes=n))},modifier=Modifier.weight(1f),contentPadding=PaddingValues(0.dp)){Text(n.toString())}}}
        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(local(fa,"Allow estimated high-latitude times","اجازه استفاده از اوقات تخمینی"),Modifier.weight(1f));Switch(r.allowEstimated,{onPrayer(r.copy(allowEstimated=it))})}
        val date=LocalDate.now(r.settings.place.effectiveZone(Instant.now()))
        val time=remember(r,date){r.instant(date)}
        Text(local(fa,"Today's target: ","هدف امروز: ")+(time?.atZone(AppTime.localZone())?.toLocalDateTime()?.toString()?.replace('T',' ')?:local(fa,"Unavailable","ناموجود")))
        Text(local(fa,"Unavailable times do not ring. Weekdays and exceptions refer to the chosen prayer city's date; offsets can cross midnight. A fixed alarm is safer if a guaranteed daily wake-up is required.","وقت ناموجود اجرا نمی‌شود. روزهای هفته و استثناها تابع تاریخ شهر انتخابی هستند؛ اختلاف دقیقه ممکن است از نیمه‌شب عبور کند. برای بیدارباش تضمین‌شده، زنگ ثابت جداگانه تنظیم شود."),style=MaterialTheme.typography.bodySmall)
    }
}

@Composable internal fun ScheduleOverview(fa:Boolean,profiles:List<WakeProfile>,initiallyExpanded:Boolean=false,onEdit:(String)->Unit){
    val c=LocalContext.current
    val revision by AlarmEngine.revision.collectAsState()
    var expanded by rememberSaveable{mutableStateOf(initiallyExpanded)}
    var days by rememberSaveable{mutableIntStateOf(7)}
    var details by rememberSaveable{mutableStateOf(false)}
    if(!initiallyExpanded)NeoOutlinedButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Upcoming schedule & conflicts","برنامه آینده و تداخل زنگ‌ها")+(if(expanded)" −"else" +"))}
    if(!expanded)return
    val zone=AppTime.localZone()
    val rows=remember(profiles,days,revision){WakeSchedule.rows(profiles,Instant.now(),zone,days){p,d->WakeStore.closed(c,p.session(d))}}
    val conflicts=remember(rows){WakeSchedule.conflicts(rows)}
    if(profiles.any{p->p.alarm.enabled&&p.holidayRule.behavior!=HolidayBehavior.NORMAL&&(0L..days.toLong()).any{n->IranHolidays.coverage(PersianCalendar.fromGregorian(LocalDate.now(p.scheduleZone(zone)).plusDays(n)).year)!=IranHolidays.Coverage.SCHEDULING}})
        Text(local(fa,"Holiday data does not cover this entire forecast. Unknown dates ring normally.","اطلاعات تعطیلات تمام بازه پیش‌بینی را پوشش نمی‌دهد؛ تاریخ نامعلوم طبق برنامه عادی زنگ می‌زند."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        FilterChip(days==7,{days=7},label={Text(local(fa,"7 days","۷ روز"))})
        FilterChip(days==14,{days=14},label={Text(local(fa,"14 days","۱۴ روز"))})
        FilterChip(days==30,{days=30},label={Text(local(fa,"30 days","۳۰ روز"))})
    }
    Text(local(fa,"Conflicts are warnings only (overlapping smart windows or slots within 5 minutes). Alarms are not canceled.","تداخل فقط هشدار است (هم‌پوشانی بازه هوشمند یا فاصله حداکثر ۵ دقیقه). هیچ زنگی حذف نمی‌شود."),style=MaterialTheme.typography.bodySmall)
    Text(alarmDigits(local(fa,"${conflicts.size} potential conflicts","${conflicts.size} تداخل احتمالی"),fa),color=if(conflicts.isEmpty())MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error)
    conflicts.take(20).forEach{x->NeoPanel(Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp)){
            Text(x.first.title+" / "+x.second.title,color=MaterialTheme.colorScheme.error)
            Text(displayAt(x.first.start,fa)+" · "+displayAt(x.second.start,fa))
            Text(local(fa,"Closest slots: ${x.closestMinutes} min","نزدیک‌ترین زنگ‌ها: ${x.closestMinutes} دقیقه"))
            Row{TextButton(onClick={onEdit(x.first.profileId)}){Text(x.first.title)};TextButton(onClick={onEdit(x.second.profileId)}){Text(x.second.title)}}
        }
    }}
    if(conflicts.size>20)Text(local(fa,"First 20 conflicts shown","۲۰ تداخل اول نمایش داده شده"),style=MaterialTheme.typography.bodySmall)
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text(local(fa,"Show individual smart slots","نمایش تمام زنگ‌های بازه هوشمند"),Modifier.weight(1f));Switch(details,{details=it})}
    if(rows.isEmpty())Text(local(fa,"No upcoming profile alarms","زنگ برنامه‌ریزی‌شده‌ای نیست"))
    rows.take(100).forEach{r->NeoCard(onClick={onEdit(r.profileId)},modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(10.dp)){
            Text(r.title,style=MaterialTheme.typography.titleMedium)
            Text(r.date.toString()+" · "+displayAt(r.center,fa))
            Text(local(fa,"${r.slots.size} remaining slots","${r.slots.size} زنگ باقی‌مانده"))
            if(details)Text(r.slots.joinToString(" · "){displayAt(it.at,fa)},style=MaterialTheme.typography.bodySmall)
        }
    }}
    if(rows.size>100)Text(local(fa,"First 100 entries shown","۱۰۰ برنامه اول نمایش داده شده"))
}
@Composable internal fun BulkScheduleActions(fa:Boolean,profiles:List<WakeProfile>,initiallyOpen:Boolean=false,onResult:(String)->Unit){
    val c=LocalContext.current
    val open=initiallyOpen
    var selected by rememberSaveable{mutableStateOf("")}
    var action by rememberSaveable{mutableIntStateOf(0)}
    var amount by rememberSaveable{mutableIntStateOf(15)}
    var pause by rememberSaveable{mutableStateOf(AppTime.localDate().plusDays(7).toString())}
    val ids=selected.split(",").filter{it.isNotBlank()}.toSet()
    val targets=profiles.filter{it.id in ids}
    var review by rememberSaveable{mutableStateOf(false)}
    if(open){
            Row{TextButton(onClick={selected=profiles.joinToString(","){it.id}}){Text(local(fa,"Select all","انتخاب همه"))};TextButton(onClick={selected=""}){Text(local(fa,"Clear selection","لغو انتخاب"))}}
            Text(alarmDigits(local(fa,"${ids.size} selected","${ids.size} زنگ انتخاب شده"),fa))
            profiles.forEach{p->Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Checkbox(p.id in ids,{on->selected=(if(on)ids+p.id else ids-p.id).joinToString(",")});Text(p.title)}}
            ChoiceMenu(action,listOf(0,1,2,3,4),{when(it){0->local(fa,"Disable","غیرفعال‌سازی");1->local(fa,"Enable","فعال‌سازی");2->local(fa,"Shift time","جابه‌جایی زمان");3->local(fa,"Pause through date","توقف تا تاریخ");else->local(fa,"Resume paused alarms","لغو توقف")}}){action=it}
            if(action==2){Text(local(fa,"Shift minutes: ","اختلاف دقیقه: ")+amount);Slider(amount.toFloat(),{amount=it.roundToInt()},valueRange=-180f..180f);Text(local(fa,"Fixed times crossing midnight are rejected; prayer offsets move within allowed limits.","عبور ساعت ثابت از نیمه‌شب پذیرفته نمی‌شود؛ اختلاف وقت شرعی در محدوده مجاز تغییر می‌کند."))}
            if(action==3)NeoOutlinedButton(onClick={val d=LocalDate.parse(pause);android.app.DatePickerDialog(c,{_,y,m,day->pause=LocalDate.of(y,m+1,day).toString()},d.year,d.monthValue-1,d.dayOfMonth).show()}){Text(pause)}
            Text(local(fa,"Only selected alarms change. Existing per-date exceptions remain unchanged. Partial failures are reported.","فقط زنگ‌های انتخابی تغییر می‌کنند. استثناهای تاریخ‌دار حفظ می‌شوند. خطاهای جزئی گزارش می‌شوند."),style=MaterialTheme.typography.bodySmall)
        NeoButton(enabled=targets.isNotEmpty(),onClick={review=true},modifier=Modifier.fillMaxWidth()){
            Text(local(fa,"Review changes","بازبینی تغییرات"))
        }
    }
    if(review)AlertDialog(onDismissRequest={review=false},title={Text(local(fa,"Apply changes?","تغییرات اعمال شوند؟"))},
        text={Column(Modifier.heightIn(max=320.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())){
            targets.forEach{p->
                val outcome=when(action){
                    0->local(fa,"Disable","غیرفعال‌سازی")
                    1->local(fa,"Enable","فعال‌سازی")
                    2->runCatching{WakeSchedule.shift(p,amount)}.fold({alarmDigits(local(fa,"Shift by $amount minutes","جابه‌جایی $amount دقیقه"),fa)},{local(fa,"Invalid shift","جابه‌جایی نامعتبر")})
                    3->alarmDigits(pause,fa)
                    else->local(fa,"Resume","لغو توقف")
                }
                Text(p.title+" · "+outcome)
            }
        }},confirmButton={TextButton(enabled=targets.isNotEmpty(),onClick={
        review=false
        val report=applyAlarmBatch(targets){p->
            val next=when(action){0->p.copy(alarm=p.alarm.copy(enabled=false));1->p.copy(alarm=p.alarm.copy(enabled=true));2->WakeSchedule.shift(p,amount);3->p.copy(pausedUntil=LocalDate.parse(pause));else->p.copy(pausedUntil=null)}
            AlarmEngine.saveProfile(c,next,rearmOnce=action==1&&!AlarmEngine.isDefinitionEnabled(c,p))
        }
        onResult(report.summary(fa))
    }){Text(local(fa,"Apply","اعمال"))}},dismissButton={TextButton(onClick={review=false}){Text(local(fa,"Back","بازگشت"))}})
}
