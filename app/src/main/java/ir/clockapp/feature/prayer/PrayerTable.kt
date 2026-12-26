package ir.clockapp.feature.prayer
import ir.clockapp.core.designsystem.*
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.feature.calendar.PlannerDatePicker
import ir.clockapp.feature.challenges.ChallengeFullPage
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun PrayerTable(fa:Boolean,s:PrayerSettings,initial:LocalDate,close:()->Unit){
    val c=LocalContext.current
    var raw by rememberSaveable{mutableStateOf(initial.toString())}
    var month by rememberSaveable{mutableStateOf(false)}
    var solar by rememberSaveable{mutableStateOf(true)}
    var pick by rememberSaveable{mutableStateOf(false)}
    var selected by rememberSaveable{mutableStateOf("FAJR,SUNRISE,DHUHR,SUNSET,MAGHRIB,ISHA")}
    var error by remember{mutableStateOf(false)}
    val date=LocalDate.parse(raw)
    val first=if(month)PlannerDates.monthStart(date,solar)else date
    val days=if(month)PlannerDates.grid(first,solar).filterNotNull()else List(7){first.plusDays(it.toLong())}
    val events=PrayerEvent.entries.filter{it.name in selected.split(",")}
    val data=remember(s,days){days.map{PrayerEngine.calculate(it,s)}}
    fun value(p:PrayerTime,d:PrayerDay):String{
        val z=p.at?.atZone(d.zone)?:return "—"
        val delta=z.toLocalDate().toEpochDay()-d.date.toEpochDay()
        return z.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT))+(if(delta!=0L)if(delta>0)" +$delta"else" $delta"else"")+(if(p.quality==PrayerQuality.ESTIMATED)"*"else"")
    }
    fun share(){
        val text=buildString{
            appendLine(s.place.title(fa)+" · "+s.place.zone+" · "+s.method.name)
            appendLine("Date,"+events.joinToString(","){it.name})
            data.forEach{d->appendLine(d.date.toString()+","+events.joinToString(","){value(d[it],d)})}
            appendLine("* estimated; — unavailable; signed number = day offset. Astronomical calculation, not official calendar.")
        }
        runCatching{c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),null))}.onFailure{error=true}
    }
    ChallengeFullPage(local(fa,"Prayer timetable","جدول اوقات شرعی"),fa,close){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(s.place.title(fa)+" · "+s.method.name)
            Row{FilterChip(!month,{month=false},label={Text(local(fa,"7 days","۷ روز"))});FilterChip(month,{month=true},label={Text(local(fa,"Month","ماه"))})}
            Row{FilterChip(solar,{solar=true},label={Text(local(fa,"Solar Hijri","شمسی"))});FilterChip(!solar,{solar=false},label={Text(local(fa,"Gregorian","میلادی"))})}
            Row(Modifier.fillMaxWidth()){
                TextButton(onClick={raw=(if(month)PlannerDates.moveMonth(date,-1,solar)else date.minusDays(7)).coerceIn(PlannerDates.min,PlannerDates.max).toString()}){Text("‹")}
                NeoOutlinedButton(onClick={pick=true},modifier=Modifier.weight(1f)){Text(ClockFormat.date(first,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa))}
                TextButton(onClick={raw=(if(month)PlannerDates.moveMonth(date,1,solar)else date.plusDays(7)).coerceIn(PlannerDates.min,PlannerDates.max).toString()}){Text("›")}
            }
            Row(Modifier.horizontalScroll(rememberScrollState())){PrayerEvent.entries.forEach{e->FilterChip(e in events,{if(e !in events||events.size>1)selected=(if(e in events)events-e else events+e).joinToString(","){it.name}},label={Text(PrayerLabels.name(e,fa))})}}
            Column(Modifier.horizontalScroll(rememberScrollState())){
                Row{Text(local(fa,"Date","تاریخ"),Modifier.width(110.dp).padding(5.dp));events.forEach{Text(PrayerLabels.name(it,fa),Modifier.width(96.dp).padding(5.dp),style=MaterialTheme.typography.labelMedium)}}
                data.forEach{d->HorizontalDivider();Row{
                    Text(ClockFormat.date(d.date,if(solar)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa),Modifier.width(110.dp).padding(5.dp))
                    events.forEach{e->Text(value(d[e],d),Modifier.width(96.dp).padding(5.dp),style=MaterialTheme.typography.bodySmall)}
                }}
            }
            Text(local(fa,"* estimated · — unavailable · signed number = day offset. Verify against a trusted official local timetable.","* تخمینی · — ناموجود · عدد علامت‌دار اختلاف روز؛ با تقویم رسمی معتبر محل تطبیق بده."),style=MaterialTheme.typography.bodySmall)
            NeoOutlinedButton(onClick={share()},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Share timetable","اشتراک جدول"))}
            if(error)Text(local(fa,"Share failed","اشتراک ناموفق"),color=MaterialTheme.colorScheme.error)
        }
    }
    if(pick)PlannerDatePicker(fa,date,solar,{pick=false}){raw=it.toString();pick=false}
}
