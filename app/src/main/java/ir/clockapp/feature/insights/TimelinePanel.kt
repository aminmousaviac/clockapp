package ir.clockapp.feature.insights

import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.insights.*
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.DisclosureSection
import ir.clockapp.engine.calendar.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import ir.clockapp.core.navigation.FeatureSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

@Composable internal fun TimelinePanel(fa:Boolean,rows:List<TimelineItem>,report:InsightReport){
    val zone=AppTime.localZone()
    var summary by remember{mutableStateOf<Pair<List<DayInsight>,List<WeekdayInsight>>?>(null)}
    LaunchedEffect(rows,report,zone){summary=null;summary=withContext(Dispatchers.Default){InsightTimeline.days(rows,report,zone) to InsightTimeline.weekdays(report,zone)}}
    val days=summary?.first.orEmpty();val weekdays=summary?.second.orEmpty()
    var query by rememberSaveable{mutableStateOf("")}
    var filter by rememberSaveable{mutableStateOf("ALL")}
    var page by rememberSaveable{mutableIntStateOf(0)}
    var matching by remember{mutableStateOf<List<TimelineItem>?>(null)}
    var index by remember{mutableStateOf<List<Pair<TimelineItem,String>>?>(null)}
    LaunchedEffect(rows){index=null;page=0;index=withContext(Dispatchers.Default){rows.map{it to FeatureSearch.normalize(it.title)}}}
    LaunchedEffect(index,query,filter){
        matching=null;page=0
        val data=index?:return@LaunchedEffect
        delay(120)
        matching=withContext(Dispatchers.Default){val q=FeatureSearch.normalize(query);data.filter{(item,name)->name.contains(q)&&(filter=="ALL"||if(filter=="CONFIRMED")item.outcome in listOf("CONFIRMED","AWAKE_CONFIRMED")else item.outcome==filter)}.map{it.first}}
    }
    if(summary==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    else{
    DisclosureSection(cl(fa,"Daily activity","فعالیت روزانه"),cl(fa,"Last 7 recorded days","۷ روز ثبت‌شده اخیر")){
    Text(cl(fa,"Current recorded confirmation streak: ","روزهای متوالی دارای تأیید: ")+InsightTimeline.streak(days,LocalDate.now(zone)))
    Text(cl(fa,"Counts calendar days, not scheduled days; missing data breaks the streak.","براساس روز تقویمی است، نه روز برنامه‌ریزی‌شده؛ داده ناموجود زنجیره را قطع می‌کند."),style=MaterialTheme.typography.bodySmall)
    days.takeLast(7).reversed().forEach{d->
        NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
            Text(ClockFormat.date(d.date,if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa))
            Text(cl(fa,"Rang ${d.fired} · Confirmed ${d.confirmed} · Missed ${d.missed}","زنگ ${d.fired} · تأیید ${d.confirmed} · ازدست‌رفته ${d.missed}"))
            Text(cl(fa,"Snoozed ${d.snoozed} · Mean delay ","تعویق ${d.snoozed} · میانگین فاصله ")+(d.averageDelay?.let{String.format(Locale.ROOT,"%+.1f min",it)}?:"—"),style=MaterialTheme.typography.bodySmall)
        }}
    }
    }
    DisclosureSection(cl(fa,"By weekday","به تفکیک روز هفته")){
    weekdays.forEach{d->Row(Modifier.fillMaxWidth().padding(vertical=4.dp)){
        Text(WeekdayOrder.full(d.weekday.value-1,fa),Modifier.weight(1f))
        Text(if(d.samples==0)"—"else "${d.withinFive}/${d.samples}",Modifier.weight(.7f))
        Text(d.meanDelay?.let{String.format(Locale.ROOT,"%+.1f",it)}?:"—",Modifier.weight(.7f))
    }}
    Text(cl(fa,"Within ±5 min / samples · mean signed delay in minutes","در فاصله ±۵ دقیقه / نمونه‌ها · میانگین فاصله علامت‌دار به دقیقه"),style=MaterialTheme.typography.bodySmall)
    }
    }
    Text(cl(fa,"Event timeline","ریز رویدادها"),style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(query,{query=it.take(150);page=0},singleLine=true,label={Text(cl(fa,"Search alarm name","جست‌وجوی نام زنگ"))},modifier=Modifier.fillMaxWidth())
    ir.clockapp.feature.music.ChoiceMenu(filter,listOf("ALL","CONFIRMED","MISSED","SNOOZED","SKIPPED","EMERGENCY_STOPPED"),{outcomeText(fa,it)}){filter=it;page=0}
    val result=matching
    if(result==null){LinearProgressIndicator(Modifier.fillMaxWidth());return}
    val pageCount=((result.size+29)/30).coerceAtLeast(1)
    val at=page.coerceIn(0,pageCount-1)
    result.subList(at*30,minOf(result.size,(at+1)*30)).forEach{item->
        val z=Instant.ofEpochMilli(item.at).atZone(zone)
        NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp)){
            Text(item.title+" · "+outcomeText(fa,item.outcome))
            Text(ClockFormat.date(z.toLocalDate(),if(fa)CalendarMode.PERSIAN else CalendarMode.GREGORIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa)+" · "+z.format(DateTimeFormatter.ofPattern("HH:mm:ss")),style=MaterialTheme.typography.bodySmall)
            Text((if(item.kind=="WAKE")cl(fa,"Wake session","جلسه بیداری")else cl(fa,"Alarm event","رویداد زنگ"))+(if(item.check>0)" · "+cl(fa,"Check ","بررسی ")+item.check else ""),style=MaterialTheme.typography.bodySmall)
        }}
    }
    if(result.isEmpty())Text(cl(fa,"No matching events","رویداد مطابق فیلتر نیست"))
    if(pageCount>1){
        Text(cl(fa,"Page ${at+1} of $pageCount","صفحه ${at+1} از $pageCount"),style=MaterialTheme.typography.bodySmall)
        ir.clockapp.core.designsystem.ActionPair(cl(fa,"Older","قدیمی‌تر"),{page=at+1},cl(fa,"Newer","جدیدتر"),{page=at-1},firstEnabled=(at+1<pageCount),secondEnabled=(at>0))
    }
}
private fun outcomeText(fa:Boolean,key:String)=when(key){
    "ALL"->cl(fa,"All events","همه رویدادها")
    "FIRED"->cl(fa,"Rang","پخش زنگ")
    "CONFIRMED","AWAKE_CONFIRMED"->cl(fa,"Confirmed","تأیید بیداری")
    "MISSED"->cl(fa,"Missed","ازدست‌رفته")
    "SNOOZED"->cl(fa,"Snoozed","تعویق")
    "SKIPPED"->cl(fa,"Skipped","رد زنگ")
    "EMERGENCY_STOPPED"->cl(fa,"Emergency stop","توقف اضطراری")
    "DISMISSED"->cl(fa,"Stopped","قطع عادی")
    "NO_RESPONSE","CHECK_MISSED"->cl(fa,"Check unanswered","بررسی بی‌پاسخ")
    "TIMED_OUT"->cl(fa,"Timed out","پایان مهلت")
    "COALESCED"->cl(fa,"Merged occurrence","نوبت هم‌پوشان")
    "CANCELLED"->cl(fa,"Cancelled","لغو")
    else->key
}
