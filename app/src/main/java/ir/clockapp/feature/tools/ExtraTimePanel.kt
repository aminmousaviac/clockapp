package ir.clockapp.feature.tools

import android.app.DatePickerDialog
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
    fun open(item:EventCountdown?){
        editId=item?.id;title=item?.title.orEmpty();day=(item?.date?:instant.atZone(zone).toLocalDate().plusDays(1)).toString()
        minute=item?.minute?:0;error=false;editing=true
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
                OutlinedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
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
                Button(onClick={open(null)},enabled=items.size<ExtraTimeStore.MAX_COUNTDOWNS,modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add countdown","شمارش جدید"))}
                Text(local(fa,"Saved locally. Countdown follows the app's local civil time; no alarm is created.","محلی ذخیره می‌شود؛ شمارش تابع زمان مدنی برنامه است و زنگی ایجاد نمی‌کند."),style=MaterialTheme.typography.bodySmall)
            }
        }
        if(error&&!editing)Text(local(fa,"Save failed; existing data kept.","ذخیره ناموفق بود؛ داده‌های موجود حفظ شدند."),color=MaterialTheme.colorScheme.error)
    }
    if(editing&&items!=null){
        val date=LocalDate.parse(day)
        AlertDialog(onDismissRequest={editing=false},title={Text(local(fa,"Event countdown","شمارش معکوس رویداد"))},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedTextField(title,{title=it.take(100)},singleLine=true,label={Text(local(fa,"Title","عنوان"))},modifier=Modifier.fillMaxWidth())
                OutlinedButton(onClick={DatePickerDialog(c,{_,y,m,d->day=LocalDate.of(y,m+1,d).toString()},date.year,date.monthValue-1,date.dayOfMonth).show()},modifier=Modifier.fillMaxWidth()){
                    Text(dateLabel(date,fa)+" · "+local(fa,"Gregorian picker","انتخاب تاریخ میلادی"))
                }
                OutlinedButton(onClick={TimePickerDialog(c,{_,h,m->minute=h*60+m},minute/60,minute%60,true).show()},modifier=Modifier.fillMaxWidth()){Text(timeLabel(minute))}
                if(error)Text(local(fa,"Invalid date or unable to save.","تاریخ نامعتبر یا ذخیره ناموفق."),color=MaterialTheme.colorScheme.error)
            }
        },confirmButton={TextButton(enabled=title.isNotBlank(),onClick={
            error=runCatching{
                val item=editId?.let{EventCountdown(it,title.trim(),date,minute)}?:EventCountdown.create(title,date,minute)
                val current=ExtraTimeStore.countdowns(c)
                require(editId==null||current.any{it.id==editId})
                ExtraTimeStore.saveCountdowns(c,current.filterNot{it.id==item.id}+item)
            }.isFailure
            if(!error){editing=false;reload++}
        }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(onClick={editing=false}){Text(local(fa,"Cancel","انصراف"))}})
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
    DisclosureSection(local(fa,"Bedtime reminder","یادآوری زمان خواب"),if(saved?.enabled==true)timeLabel(saved.minute)else local(fa,"Off","خاموش")){
        if(saved==null){Text(local(fa,"Cannot read bedtime settings.","خواندن تنظیمات خواب ناموفق بود."));TextButton(onClick={reload++}){Text(local(fa,"Retry","تلاش مجدد"))}}
        else{
            CheckOption(local(fa,"Daily gentle reminder","یادآوری آرام روزانه"),enabled,{enabled=it})
            OutlinedButton(enabled=enabled,onClick={TimePickerDialog(c,{_,h,m->minute=h*60+m},minute/60,minute%60,true).show()},modifier=Modifier.fillMaxWidth()){Text(timeLabel(minute))}
            Text(local(fa,"Silent notification, not an alarm. Android may delay or suppress it. No sleep tracking or medical advice.","اعلان بی‌صدا، نه زنگ. اندروید ممکن است آن را به تأخیر بیندازد یا نمایش ندهد. بدون پایش خواب یا توصیه پزشکی."),style=MaterialTheme.typography.bodySmall)
            if(!PrayerReminderScheduler.canNotify(c))Text(local(fa,"Notifications are disabled in Android.","اعلان‌ها در اندروید غیرفعال‌اند."),color=MaterialTheme.colorScheme.error)
            Button(onClick={error=runCatching{ExtraTimeStore.saveBedtime(c,BedtimeConfig(enabled,minute));BedtimeScheduler.reschedule(c)}.isFailure;reload++},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Save reminder","ذخیره یادآوری"))}
            if(error)Text(local(fa,"Unable to save or schedule. Check permissions.","ذخیره یا زمان‌بندی ناموفق؛ مجوزها را بررسی کن."),color=MaterialTheme.colorScheme.error)
        }
    }
}
private fun timeLabel(minute:Int)=String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60)
private fun dateLabel(date:LocalDate,fa:Boolean)=ClockFormat.date(date,if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa)
