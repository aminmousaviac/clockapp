package ir.clockapp.feature.insights

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.engine.challenge.ChallengeStore
import ir.clockapp.engine.insights.*
import ir.clockapp.feature.challenges.kindName
import ir.clockapp.feature.music.ChoiceMenu
import ir.clockapp.feature.clock.cl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.*
import java.util.Locale

@Composable fun InsightsScreen(fa:Boolean){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var period by remember{mutableIntStateOf(30)}
    var profile by remember{mutableStateOf<String?>(null)}
    var refresh by remember{mutableIntStateOf(0)}
    val revision by AlarmEngine.revision.collectAsState()
    val historyRevision by InsightUpdates.revision.collectAsState()
    var report by remember{mutableStateOf<InsightReport?>(null)}
    var names by remember{mutableStateOf<Map<String,String>>(emptyMap())}
    var error by remember{mutableStateOf("")}
    var csv by remember{mutableStateOf("")}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
        if(uri!=null)scope.launch{
            error=if(runCatching{withContext(Dispatchers.IO){requireNotNull(c.contentResolver.openOutputStream(uri,"w")).use{it.write(csv.toByteArray(Charsets.UTF_8))}}}.isSuccess)
                cl(fa,"CSV saved","CSV ذخیره شد")else cl(fa,"Export failed","خروجی ناموفق بود")
        }
    }
    LaunchedEffect(period,profile,refresh,revision,historyRevision){
        report=null
        try{
            val result=withContext(Dispatchers.IO){
                val a=AlarmEngine.events(c);val w=WakeStore.events(c)
                val n=w.associate{it.profileId to it.title}+a.mapNotNull{it.profileId}.distinct().associateWith{id->w.lastOrNull{it.profileId==id}?.title?:id}+AlarmEngine.profiles(c).associate{it.id to it.title}
                val since=if(period==0)0L else LocalDate.now().minusDays((period-1).toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val r=InsightMath.report(a,w,MusicStore.playbackHistory(c),ChallengeStore.events(c),since,profile)
                Triple(r,n,InsightExport.csv(a,w,since,profile))
            }
            report=result.first;names=result.second;csv=result.third
        }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){error=cl(fa,"Unable to read history","خواندن تاریخچه ناموفق بود")}
    }
    Text(cl(fa,"Wake-up insights","آمار بیدارباش"),style=MaterialTheme.typography.headlineMedium)
    Text(cl(fa,"Based on recorded actions, not sleep measurements. Confirmation means you pressed the awake action (with any configured challenge).","بر اساس رویدادهای ثبت‌شده، نه اندازه‌گیری خواب. تأیید یعنی اقدام «بیدارم» با چالش تنظیم‌شده انجام شده است."))
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        listOf(7,30,90,0).forEach{d->FilterChip(period==d,{period=d},label={Text(if(d==0)cl(fa,"All","همه")else "$d")})}
    }
    ChoiceMenu(profile,listOf<String?>(null)+names.keys.toList(),{it?.let{names[it]?:it}?:cl(fa,"All profiles and alarms","همه پروفایل‌ها و زنگ‌ها")}){profile=it}
    Row{TextButton(onClick={refresh++}){Text(cl(fa,"Refresh","تازه‌سازی"))};TextButton(enabled=report!=null,onClick={export.launch("ClockApp-history.csv")}){Text(cl(fa,"Export CSV","خروجی CSV"))}}
    if(error.isNotBlank())Text(error)
    val r=report?:return
    if(r.fired==0&&r.confirmedSessions==0&&r.missed==0)Text(cl(fa,"No recorded wake-up data yet.","هنوز داده بیدارباش ثبت نشده است."))
    Metric(cl(fa,"Confirmed wake sessions","جلسه‌های تأییدشده"),"${r.confirmedSessions} / ${r.observedSessions}")
    Metric(cl(fa,"On time (at most 5 min late)","به‌موقع (حداکثر ۵ دقیقه تأخیر)"),if(r.knownTargets==0)"—"else "${(100.0*r.onTime/r.knownTargets).toInt()}% · ${r.onTime}/${r.knownTargets}")
    Metric(cl(fa,"Mean confirmation delay","میانگین فاصله تأیید تا هدف"),r.averageDelay?.let{String.format(Locale.ROOT,"%+.1f min",it)}?:"—")
    Metric(cl(fa,"Mean local wake time","میانگین ساعت تأیید بیداری"),r.averageClockMinute?.let{String.format(Locale.ROOT,"%02d:%02d",it/60,it%60)}?:"—")
    Metric(cl(fa,"Rang / snoozed / stopped","زنگ / تعویق / قطع"),"${r.fired} / ${r.snoozed} / ${r.dismissed}")
    Metric(cl(fa,"Missed / timed out","ازدست‌رفته / پایان مهلت"),"${r.missed} / ${r.timedOut}")
    Metric(cl(fa,"Checks confirmed / unanswered","بررسی بیداری تأیید / بی‌پاسخ"),"${r.checksConfirmed} / ${r.checksMissed}")
    Metric(cl(fa,"Emergency stops","توقف اضطراری"),r.emergency.toString())
    if(r.days.isNotEmpty()){
        Metric(cl(fa,"Mean alarms before confirmation","میانگین تعداد زنگ تا تأیید"),String.format(Locale.ROOT,"%.1f",r.days.map{it.alarms}.average()))
        Text(cl(fa,"Confirmation delay by session","فاصله تأیید تا هدف در هر جلسه"),style=MaterialTheme.typography.titleLarge)
        val days=r.days.takeLast(30);val peak=days.maxOf{kotlin.math.abs(it.delayMinutes)}.coerceAtLeast(5.0)
        val positive=MaterialTheme.colorScheme.error;val negative=MaterialTheme.colorScheme.primary;val axis=MaterialTheme.colorScheme.outline
        Canvas(Modifier.fillMaxWidth().height(150.dp)){
            val mid=size.height/2;val step=size.width/days.size
            drawLine(axis,Offset(0f,mid),Offset(size.width,mid))
            days.forEachIndexed{i,d->
                val h=(d.delayMinutes/peak*mid*.92).toFloat();val x=(i+.5f)*step
                drawLine(if(h>0)positive else negative,Offset(x,mid),Offset(x,mid-h),strokeWidth=(step*.65f).coerceAtLeast(1f))
            }
        }
        Text(cl(fa,"Above = late, below = early; last 30 observed confirmations.","بالای خط = دیرتر، پایین خط = زودتر؛ ۳۰ تأیید آخر."),style=MaterialTheme.typography.bodySmall)
        days.takeLast(7).reversed().forEach{d->Text("${d.session.substringAfterLast('/')} · ${d.profile} · ${String.format(Locale.ROOT,"%+.1f",d.delayMinutes)} min · ${d.alarms} "+cl(fa,"alarms","زنگ"))}
    }
    Text(cl(fa,"Music observations","تحلیل آهنگ‌ها"),style=MaterialTheme.typography.titleLarge)
    Text(cl(fa,"Last ready track before a terminal action; association only. Confirmation counts exclude normal Stop.","آخرین آهنگ آماده پخش قبل از اقدام پایانی؛ فقط ارتباط آماری. قطع معمولی تأیید بیداری نیست."),style=MaterialTheme.typography.bodySmall)
    r.tracks.take(20).forEach{v->Metric(v.title,"${v.confirmed}/${v.samples} · "+(v.medianSeconds?.let{String.format(Locale.ROOT,"%.0f s",it)}?:"—"))}
    if(r.tracks.isEmpty())Text(cl(fa,"Not enough linked music events.","رویداد موسیقی مرتبط کافی نیست."))
    Text(cl(fa,"Challenge observations","تحلیل چالش‌ها"),style=MaterialTheme.typography.titleLarge)
    r.challenges.forEach{v->Metric(kindName(v.kind,fa),"${v.solved} "+cl(fa,"solved","حل‌شده")+" · ${v.unavailable} "+cl(fa,"unavailable","ناموجود")+" · "+(v.medianSeconds?.let{String.format(Locale.ROOT,"%.0f s",it)}?:"—"))}
    Text(cl(fa,"Local suggestions","پیشنهادهای محلی"),style=MaterialTheme.typography.titleLarge)
    r.suggestions.forEach{code->Text(when(code){
        "MORE_DATA"->cl(fa,"Collect at least five confirmations with a known target before drawing trends.","برای تحلیل روند، دست‌کم پنج تأیید با زمان هدف مشخص ثبت کن.")
        "LATE_CONFIRM"->cl(fa,"Many confirmations are late. Consider an earlier first alarm or a wake check.","بسیاری از تأییدها دیرهنگام‌اند؛ زنگ اول زودتر یا بررسی بیداری را امتحان کن.")
        "SNOOZE"->cl(fa,"Frequent snoozes: consider changing snooze length or adding a suitable challenge.","تعویق پرتکرار است؛ مدت تعویق یا یک چالش مناسب را بررسی کن.")
        "CHECKS"->cl(fa,"Some wake checks were unanswered. Review the response window and alert settings.","برخی بررسی‌ها بی‌پاسخ بوده‌اند؛ مهلت پاسخ و تنظیمات اعلان را بررسی کن.")
        "SENSOR"->cl(fa,"Review camera/motion permissions or choose an accessible alternative.","مجوز دوربین و حسگر را بررسی کن یا جایگزین مناسب انتخاب کن.")
        else->cl(fa,"Emergency stops occurred repeatedly. Consider easier or more accessible challenges.","توقف اضطراری تکرار شده؛ چالش آسان‌تر یا دسترس‌پذیرتر انتخاب کن.")
    })}
    Text(cl(fa,"Suggestions never change alarms automatically. History is bounded to 2,000 rows per source and may omit pre-unlock events.","پیشنهادها خودکار تنظیمات را عوض نمی‌کنند. هر منبع حداکثر ۲۰۰۰ رویداد دارد و رویدادهای پیش از باز شدن قفل ممکن است ثبت نشده باشند."),style=MaterialTheme.typography.bodySmall)
}
@Composable private fun Metric(label:String,value:String){
    OutlinedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Text(label,style=MaterialTheme.typography.bodyMedium);Text(value,style=MaterialTheme.typography.titleLarge)}}
}
