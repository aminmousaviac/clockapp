package ir.clockapp.feature.clock

import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.time.IranTimeMode

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import ir.clockapp.core.designsystem.TaskPanel
import ir.clockapp.core.designsystem.SettingsGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.tools.*
import ir.clockapp.feature.calendar.PlannerDatePicker
import ir.clockapp.feature.challenges.ChallengeFullPage
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun WorldTimeConverter(fa:Boolean,options:ClockOptions,zones:List<String>,onClose:()->Unit){
    val c=LocalContext.current
    var source by rememberSaveable{mutableStateOf(if(AppTime.mode()==IranTimeMode.FIXED_IRAN)"Asia/Tehran" else ZoneId.systemDefault().id)}
    var dest by rememberSaveable{mutableStateOf(zones.firstOrNull{it!=source}?:"Asia/Tehran")}
    var date by rememberSaveable{mutableStateOf(AppTime.localDate().toString())}
    var hour by rememberSaveable{mutableIntStateOf(AppTime.localTime().hour)}
    var minute by rememberSaveable{mutableIntStateOf(AppTime.localTime().minute)}
    var later by rememberSaveable{mutableStateOf(false)}
    var picker by rememberSaveable{mutableIntStateOf(0)}
    val d=LocalDate.parse(date)
    val result=remember(date,hour,minute,source,dest,later){ZoneConversion.convert(d.atTime(hour,minute),AppTime.namedZone(ZoneId.of(source),d.year),AppTime.namedZone(ZoneId.of(dest),d.year),later)}
    val fmt=DateTimeFormatter.ofPattern(if(options.twelve)"hh:mm a"else"HH:mm",Locale.ROOT)
    fun format(z:ZonedDateTime)=ClockFormat.digits(z.format(fmt),options.digits)
    ChallengeFullPage(cl(fa,"Time zone converter","تبدیل زمان میان شهرها"),fa,onClose){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            SettingsGroup(cl(fa,"From","مبدأ")){
                NeoOutlinedButton(onClick={picker=1},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(WidgetZones.title(source,fa)+" · "+source)}
            }
            SettingsGroup(cl(fa,"To","مقصد")){
                NeoOutlinedButton(onClick={picker=2},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(WidgetZones.title(dest,fa)+" · "+dest)}
            }
            NeoOutlinedButton(onClick={val old=source;source=dest;dest=old;date=result.destination.toLocalDate().toString();hour=result.destination.hour;minute=result.destination.minute;later=result.destination.offset==result.destination.zone.rules.getValidOffsets(result.destination.toLocalDateTime()).lastOrNull()},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Swap while preserving instant","جابه‌جایی مبدأ و مقصد با حفظ لحظه"))}
            NeoOutlinedButton(onClick={picker=3},modifier=Modifier.fillMaxWidth()){Text(ClockFormat.date(d,options.calendar,DateStyle.SHORT,options.digits,fa))}
            NeoOutlinedButton(onClick={TimePickerDialog(c,{_,h,m->hour=h;minute=m},hour,minute,true).show()},modifier=Modifier.fillMaxWidth()){Text(String.format(Locale.ROOT,"%02d:%02d",hour,minute))}
            TextButton(onClick={val z=Instant.now().let{it.atZone(AppTime.namedZone(ZoneId.of(source),it))};date=z.toLocalDate().toString();hour=z.hour;minute=z.minute;later=z.offset==z.zone.rules.getValidOffsets(z.toLocalDateTime()).lastOrNull()}){Text(cl(fa,"Use current time","استفاده از زمان فعلی"))}
            if(result.resolution==ZoneResolution.GAP)Text(cl(fa,"This local time does not exist due to a clock change. It is shifted forward by the gap.","این زمان محلی به دلیل تغییر ساعت وجود ندارد؛ به اندازه فاصله تغییر ساعت به جلو منتقل شده است."),color=MaterialTheme.colorScheme.error)
            if(result.resolution==ZoneResolution.OVERLAP){
                Text(cl(fa,"This time occurs twice. Choose the earlier or later occurrence.","این ساعت دو بار رخ می‌دهد؛ نوبت اول یا دوم را انتخاب کن."))
                Row{FilterChip(!later,{later=false},label={Text(cl(fa,"Earlier","اول"))});FilterChip(later,{later=true},label={Text(cl(fa,"Later","دوم"))})}
            }
            TaskPanel(cl(fa,"Converted time","زمان تبدیل‌شده")){
                Text(WidgetZones.title(source,fa)+" · UTC"+result.source.offset.id)
                Text(format(result.source)+" · "+ClockFormat.date(result.source.toLocalDate(),options.calendar,DateStyle.SHORT,options.digits,fa))
                HorizontalDivider()
                Text(WidgetZones.title(dest,fa)+" · UTC"+result.destination.offset.id)
                Text(format(result.destination),style=MaterialTheme.typography.displaySmall)
                Text(ClockFormat.date(result.destination.toLocalDate(),options.calendar,DateStyle.FULL,options.digits,fa))
                val diff=result.destination.toLocalDate().toEpochDay()-result.source.toLocalDate().toEpochDay()
                if(diff!=0L)Text(cl(fa,"Day difference: $diff","اختلاف روز: $diff"))
            }
            Text(cl(fa,"Uses offline time-zone rules for the chosen date, including the selected Iran correction policy. Other future rule changes require updated Android time-zone data.","محاسبه آفلاین با قواعد منطقه زمانی در تاریخ انتخابی و اصلاح انتخابی ایران؛ سایر تغییرات آینده نیازمند داده‌های به‌روز اندروید است."),style=MaterialTheme.typography.bodySmall)
        }
    }
    if(picker in 1..2)ZonePicker(fa,zones,{picker=0}){id->if(picker==1)source=id else dest=id;later=false;picker=0}
    if(picker==3)PlannerDatePicker(fa,d,options.calendar!=CalendarMode.GREGORIAN,{picker=0}){date=it.toString();picker=0}
}
@Composable private fun ZonePicker(fa:Boolean,favorites:List<String>,close:()->Unit,choose:(String)->Unit){
    var query by rememberSaveable{mutableStateOf("")}
    val all=remember(favorites){(favorites+ZoneId.getAvailableZoneIds().sorted()).distinct()}
    val matches=remember(query,all,fa){all.filter{it.contains(query,true)||it.replace('_',' ').contains(query,true)||WidgetZones.title(it,fa).contains(query,true)}}
    AlertDialog(onDismissRequest=close,title={Text(cl(fa,"Select time zone","انتخاب منطقه زمانی"))},text={
        Column{OutlinedTextField(query,{query=it},singleLine=true,label={Text(cl(fa,"Search","جست‌وجو"))});LazyColumn(Modifier.heightIn(max=300.dp)){items(matches,key={it}){id->TextButton(onClick={choose(id)}){Text(WidgetZones.title(id,fa)+" · "+id)}}}}
    },confirmButton={TextButton(onClick=close){Text(cl(fa,"Close","بستن"))}})
}
