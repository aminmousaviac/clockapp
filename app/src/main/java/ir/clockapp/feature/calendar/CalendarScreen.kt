package ir.clockapp.feature.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.calendar.*
import java.time.LocalDate
import java.time.DayOfWeek

@Composable fun CalendarScreen(fa:Boolean,onPrayer:()->Unit){
    val today=LocalDate.now()
    val p=PersianCalendar.fromGregorian(today)
    var year by rememberSaveable{mutableIntStateOf(p.year)}
    var month by rememberSaveable{mutableIntStateOf(p.month)}
    var day by rememberSaveable{mutableIntStateOf(p.day)}
    val selected=PersianDate(year,month,day.coerceIn(1,PersianCalendar.monthLength(year,month)))
    val date=PersianCalendar.toGregorian(selected)
    val digits=if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN
    fun move(delta:Int){val next=IranHolidays.shiftMonth(year,month,delta);year=next.year;month=next.month;day=1}
    SectionHeading(local(fa,"Persian calendar","تقویم شمسی"),local(fa,"Solar Hijri dates and published Iranian holidays","تاریخ شمسی و تعطیلات منتشرشده ایران"))
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        TextButton(onClick={move(-1)}){Text(local(fa,"Previous","قبلی"))}
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            val title=ClockFormat.date(PersianCalendar.toGregorian(PersianDate(year,month,1)),CalendarMode.PERSIAN,DateStyle.FULL,digits,fa)
            Text(title.substringAfter(if(fa)"، "else", ").substringAfter(" "),style=MaterialTheme.typography.titleMedium)
            TextButton(onClick={year=p.year;month=p.month;day=p.day}){Text(local(fa,"Today","امروز"))}
        }
        TextButton(onClick={move(1)}){Text(local(fa,"Next","بعدی"))}
    }
    if(year !in IranHolidays.supportedYears)Text(local(fa,"Published holiday data is unavailable for this year; only Fridays and selected fixed occasions are shown.","داده تعطیلات رسمی این سال در دسترس نیست؛ فقط جمعه‌ها و مناسبت‌های ثابت منتخب نمایش داده می‌شوند."),color=MaterialTheme.colorScheme.error)
    OutlinedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(6.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(Modifier.fillMaxWidth()){
                val names=if(fa)listOf("ش","ی","د","س","چ","پ","ج")else listOf("Sa","Su","Mo","Tu","We","Th","Fr")
                names.forEach{n->Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Text(n,style=MaterialTheme.typography.labelMedium)}}
            }
            IranHolidays.monthGrid(year,month).chunked(7).forEach{week->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
                    week.forEach{cell->
                        if(cell==null)Spacer(Modifier.weight(1f).height(48.dp))else{
                            val civil=PersianCalendar.toGregorian(cell)
                            val holiday=IranHolidays.official(cell)!=null
                            val friday=civil.dayOfWeek==DayOfWeek.FRIDAY
                            val chosen=cell==selected
                            val desc=ClockFormat.date(civil,CalendarMode.PERSIAN,DateStyle.FULL,digits,fa)+
                                if(holiday)" · "+IranHolidays.official(cell)!!.title(fa) else ""
                            Surface(Modifier.weight(1f).heightIn(min=48.dp).semantics{contentDescription=desc}.clickable{day=cell.day},
                                color=if(chosen)MaterialTheme.colorScheme.primaryContainer else if(civil==today)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                                shape=MaterialTheme.shapes.small){
                                Column(Modifier.padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                                    Text(ClockFormat.digits(cell.day.toString(),digits),color=if(holiday||friday)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                                    if(holiday)Text("•",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
                                    else if(IranHolidays.occasions(cell).isNotEmpty())Text("•",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(ClockFormat.date(date,CalendarMode.PERSIAN,DateStyle.FULL,digits,fa),style=MaterialTheme.typography.titleLarge)
            Text(date.toString())
            if(date.dayOfWeek==DayOfWeek.FRIDAY)Text(local(fa,"Friday · weekly holiday","جمعه · تعطیل هفتگی"))
            IranHolidays.occasions(selected).forEach{o->Text(o.title(fa),color=if(o.holiday)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)}
            if(IranHolidays.occasions(selected).isEmpty())Text(local(fa,"No listed occasion","مناسبت ثبت‌شده‌ای نیست"),style=MaterialTheme.typography.bodySmall)
        }
    }
    OutlinedButton(onClick=onPrayer,modifier=Modifier.fillMaxWidth()){Text(local(fa,"Prayer times","اوقات شرعی"))}
    Text(local(fa,"Annual holiday data: 1405–1406 published calendars of University of Tehran Calendar Center. Lunar dates may change by official announcement. Non-holiday occasions are selected, not exhaustive.","داده تعطیلات ۱۴۰۵ و ۱۴۰۶: تقویم‌های منتشرشده مرکز تقویم دانشگاه تهران. تاریخ‌های قمری ممکن است با اعلام رسمی تغییر کنند. مناسبت‌های غیرتعطیل منتخب‌اند و فهرست کامل نیستند."),style=MaterialTheme.typography.bodySmall)
}
