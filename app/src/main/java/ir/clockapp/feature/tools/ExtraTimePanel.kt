package ir.clockapp.feature.tools

import ir.clockapp.feature.calendar.PlannerDatePicker
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.tools.*
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.clockNow
import java.time.*
import java.util.Locale

@Composable internal fun CountdownPanel(fa:Boolean,compact:Boolean=false,onManage:(()->Unit)?=null){
    val c=LocalContext.current
    var reload by remember{mutableIntStateOf(0)}
    val result=remember(reload){runCatching{ExtraTimeStore.countdowns(c)}}
    val items=result.getOrNull()
    val instant=Instant.ofEpochMilli(clockNow(false))
    val zone=AppTime.localZone(instant)
    var editId by rememberSaveable{mutableStateOf<String?>(null)}
    var editing by rememberSaveable{mutableStateOf(false)}
    var title by rememberSaveable{mutableStateOf("")}
    var day by rememberSaveable{mutableStateOf(instant.atZone(zone).toLocalDate().plusDays(1).toString())}
    var minute by rememberSaveable{mutableIntStateOf(0)}
    var remove by rememberSaveable{mutableStateOf<String?>(null)}
    var error by rememberSaveable{mutableStateOf(false)}
    var originalTitle by rememberSaveable{mutableStateOf("")}
    var originalDay by rememberSaveable{mutableStateOf("")}
    var originalMinute by rememberSaveable{mutableIntStateOf(0)}
    fun open(item:EventCountdown?){
        editId=item?.id;title=item?.title.orEmpty();day=(item?.date?:instant.atZone(zone).toLocalDate().plusDays(1)).toString()
        minute=item?.minute?:0;error=false;editing=true
        originalTitle=title;originalDay=day;originalMinute=minute
    }
    if(compact&&items?.isEmpty()==true)return
    SettingsGroup(local(fa,"Event countdowns","شمارش معکوس رویدادها")){
        if(items==null){
            Text(local(fa,"Cannot read saved countdowns. No data was reset.","خواندن شمارش‌های ذخیره‌شده ناموفق بود؛ داده‌ها بازنشانی نشدند."))
            TextButton(onClick={reload++}){Text(local(fa,"Retry","تلاش مجدد"))}
        }else{
            val ordered=ExtraTimePolicy.ordered(items,instant,zone)
            if(ordered.isEmpty())Text(local(fa,"Add a deadline, birthday or important date.","یک موعد، تولد یا تاریخ مهم اضافه کن."))
            (if(compact)ordered.take(1)else ordered).forEach{item->
                val rem=ExtraTimePolicy.remaining(instant,item.target(zone))
                NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(item.title,style=MaterialTheme.typography.titleMedium)
                    Text(if(rem.passed)local(fa,"Date reached","موعد رسیده")else local(fa,"${rem.days} d · ${rem.hours} h · ${rem.minutes} min","${rem.days} روز · ${rem.hours} ساعت · ${rem.minutes} دقیقه"),style=MaterialTheme.typography.headlineSmall)
                    Text(dateLabel(item.date,fa)+" · "+timeLabel(item.minute),style=MaterialTheme.typography.bodySmall)
                    if(!compact)Row{
                        TextButton(onClick={open(item)}){Text(local(fa,"Edit","ویرایش"))}
                        TextButton(onClick={remove=item.id}){Text(local(fa,"Delete","حذف"))}
                    }
                }}
            }
            if(compact&&onManage!=null)TextButton(onClick=onManage){Text(local(fa,"Manage countdowns","مدیریت شمارش معکوس‌ها"))}
            if(!compact){
                NeoButton(onClick={open(null)},enabled=items.size<ExtraTimeStore.MAX_COUNTDOWNS,modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add countdown","شمارش جدید"))}
                Text(local(fa,"Saved locally. Countdown follows the app's local civil time; no alarm is created.","محلی ذخیره می‌شود؛ شمارش تابع زمان مدنی برنامه است و زنگی ایجاد نمی‌کند."),style=MaterialTheme.typography.bodySmall)
            }
        }
        if(error&&!editing)Text(local(fa,"Save failed; existing data kept.","ذخیره ناموفق بود؛ داده‌های موجود حفظ شدند."),color=MaterialTheme.colorScheme.error)
    }
    if(editing&&items!=null){
        val date=LocalDate.parse(day)
        var picking by rememberSaveable{mutableStateOf(false)}
        var exiting by rememberSaveable{mutableStateOf(false)}
        var stale by rememberSaveable{mutableStateOf(false)}
        val dirty=title!=originalTitle || day!=originalDay || minute!=originalMinute
        val valid=title.isNotBlank() && date.year in 1900..2200 && !stale
        fun close(){if(dirty)exiting=true else editing=false}
        fun save(){
            if(!valid || !editing)return
            error=runCatching{
                val item=editId?.let{EventCountdown(it,title.trim(),date,minute)}?:EventCountdown.create(title,date,minute)
                synchronized(ExtraTimeStore){
                    val current=ExtraTimeStore.countdowns(c)
                    if(!current.matchesCountdownDraft(editId,originalTitle,originalDay,originalMinute)){
                        stale=true
                    }else ExtraTimeStore.saveCountdowns(c,current.filterNot{it.id==item.id}+item)
                }
            }.isFailure
            if(!error&&!stale){editing=false;reload++}
        }
        FullPage(local(fa,"Event countdown","شمارش معکوس رویداد"),fa,::close){
            ScrollActionPage(Modifier.weight(1f),actions={
                FormActions(local(fa,"Save","ذخیره"),::save,local(fa,"Cancel","انصراف"),::close,enabled=valid,busy=false)
            }){
                if(stale)Text(local(fa,"This countdown changed elsewhere. Reopen it to edit.","این شمارش تغییر کرده است. دوباره آن را باز کن."),color=MaterialTheme.colorScheme.error)
                OutlinedTextField(title,{title=it.take(100)},singleLine=true,label={Text(local(fa,"Title","عنوان"))},modifier=Modifier.fillMaxWidth())
                NeoOutlinedButton(onClick={picking=true},modifier=Modifier.fillMaxWidth()){Text(dateLabel(date,fa))}
                Text(local(fa,"This countdown does not create an alarm.","این شمارش معکوس زنگی ایجاد نمی‌کند."))
                NeoOutlinedButton(onClick={TimePickerDialog(c,{_,h,m->minute=h*60+m},minute/60,minute%60,true).show()},modifier=Modifier.fillMaxWidth()){Text(displayNumbers(timeLabel(minute),fa))}
                if(error)Text(local(fa,"Unable to save.","ذخیره ناموفق بود."),color=MaterialTheme.colorScheme.error)
            }
            if(exiting)DraftExit(fa,valid,{exiting=false;save()},{editing=false;reload++},{exiting=false})
        }
        if(picking)PlannerDatePicker(fa,date,fa,{picking=false}){day=it.toString();picking=false}
    }
    remove?.let{id->AlertDialog(onDismissRequest={remove=null},title={Text(local(fa,"Delete this countdown?","این شمارش حذف شود؟"))},
        confirmButton={TextButton(onClick={error=runCatching{ExtraTimeStore.saveCountdowns(c,ExtraTimeStore.countdowns(c).filterNot{it.id==id})}.isFailure;remove=null;reload++}){Text(local(fa,"Delete","حذف"))}},
        dismissButton={TextButton(onClick={remove=null}){Text(local(fa,"Cancel","انصراف"))}})}
}
@Composable internal fun BedtimePanel(fa:Boolean){
    val c=LocalContext.current
    var reload by remember{mutableIntStateOf(0)}
    val loaded=remember(reload){runCatching{ExtraTimeStore.bedtime(c)}}
    val saved=loaded.getOrNull()
    var enabled by rememberSaveable(saved){mutableStateOf(saved?.enabled?:false)}
    var minute by rememberSaveable(saved){mutableIntStateOf(saved?.minute?:1350)}
    var error by rememberSaveable{mutableStateOf(false)}
    SettingsGroup(local(fa,"Bedtime reminder","یادآوری زمان خواب"),if(saved?.enabled==true)timeLabel(saved.minute)else local(fa,"Off","خاموش")){
        if(saved==null){Text(local(fa,"Cannot read bedtime settings.","خواندن تنظیمات خواب ناموفق بود."));TextButton(onClick={reload++}){Text(local(fa,"Retry","تلاش مجدد"))}}
        else{
            CheckOption(local(fa,"Daily gentle reminder","یادآوری آرام روزانه"),enabled,{enabled=it})
            NeoOutlinedButton(enabled=enabled,onClick={TimePickerDialog(c,{_,h,m->minute=h*60+m},minute/60,minute%60,true).show()},modifier=Modifier.fillMaxWidth()){Text(displayNumbers(timeLabel(minute),fa))}
            Text(local(fa,"Silent notification, not an alarm. Android may delay or suppress it. No sleep tracking or medical advice.","اعلان بی‌صدا، نه زنگ. اندروید ممکن است آن را به تأخیر بیندازد یا نمایش ندهد. بدون پایش خواب یا توصیه پزشکی."),style=MaterialTheme.typography.bodySmall)
            if(!PrayerReminderScheduler.canNotify(c))Text(local(fa,"Notifications are disabled in Android.","اعلان‌ها در اندروید غیرفعال‌اند."),color=MaterialTheme.colorScheme.error)
            NeoButton(onClick={error=runCatching{ExtraTimeStore.saveBedtime(c,BedtimeConfig(enabled,minute));BedtimeScheduler.reschedule(c)}.isFailure;reload++},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Save reminder","ذخیره یادآوری"))}
            if(error)Text(local(fa,"Unable to save or schedule. Check permissions.","ذخیره یا زمان‌بندی ناموفق؛ مجوزها را بررسی کن."),color=MaterialTheme.colorScheme.error)
        }
    }
}
private fun timeLabel(minute:Int)=String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60)
private fun dateLabel(date:LocalDate,fa:Boolean)=ClockFormat.date(date,if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa)

internal fun List<EventCountdown>.matchesCountdownDraft(id:String?,title:String,day:String,minute:Int):Boolean =
    id==null || any { it.id==id && it.title==title && it.date.toString()==day && it.minute==minute }
