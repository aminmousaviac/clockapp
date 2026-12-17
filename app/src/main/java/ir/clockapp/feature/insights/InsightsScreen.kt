package ir.clockapp.feature.insights

import ir.clockapp.feature.onboarding.spotlightAnchor
import ir.clockapp.core.navigation.SpotlightStep

import ir.clockapp.core.time.AppTime

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.engine.challenge.ChallengeStore
import ir.clockapp.engine.insights.*
import ir.clockapp.engine.backup.RecordedHistory
import ir.clockapp.feature.clock.clockNow
import ir.clockapp.feature.challenges.kindName
import ir.clockapp.feature.music.ChoiceMenu
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.DisclosureSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.time.*
import java.util.Locale

@Composable fun InsightsScreen(fa:Boolean){
    var detailed by rememberSaveable{mutableStateOf(false)}
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        FilterChip(!detailed,{detailed=false},label={Text(cl(fa,"Overview","خلاصه جامع"))},modifier=Modifier.weight(1f))
        FilterChip(detailed,{detailed=true},label={Text(cl(fa,"Wake details","جزئیات بیدارباش"))},modifier=Modifier.weight(1f))
    }
    if(detailed)WakeInsightsScreen(fa) else {
        Text(cl(fa,"Reports & history","آمار و گزارش‌ها"),modifier=Modifier.fillMaxWidth().spotlightAnchor(SpotlightStep.HISTORY),style=MaterialTheme.typography.bodySmall)
        OverviewPanel(fa)
    }
}
private data class WakeReportSnapshot(val history:RecordedHistory,val since:Long,val profile:String?,val report:InsightReport,val names:Map<String,String>,val zone:ZoneId)
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun WakeInsightsScreen(fa:Boolean){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var period by rememberSaveable{mutableIntStateOf(30)}
    var profile by rememberSaveable{mutableStateOf<String?>(null)}
    var refresh by remember{mutableIntStateOf(0)}
    val revision by AlarmEngine.revision.collectAsState()
    val historyRevision by InsightUpdates.revision.collectAsState()
    var section by rememberSaveable{mutableIntStateOf(0)}
    var loading by remember{mutableStateOf(true)}
    var snapshot by remember{mutableStateOf<WakeReportSnapshot?>(null)}
    val report=snapshot?.report
    val names=snapshot?.names.orEmpty()
    val stamp=Instant.ofEpochMilli(clockNow(false))
    val zone=AppTime.localZone(stamp)
    val civil=stamp.atZone(zone).toLocalDate()
    var timeline by remember{mutableStateOf<List<TimelineItem>?>(null)}
    var error by remember{mutableStateOf("")}
    var pendingCsv by remember{mutableStateOf<WakeReportSnapshot?>(null)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
        val selected=pendingCsv;pendingCsv=null
        if(uri!=null&&selected==null)error=cl(fa,"Export selection expired; try again.","انتخاب خروجی از دست رفت؛ دوباره تلاش کن.")
        if(uri!=null&&selected!=null)scope.launch{
            try{
                withContext(Dispatchers.IO){requireNotNull(c.contentResolver.openOutputStream(uri,"w")).bufferedWriter(Charsets.UTF_8).use{out->
                    InsightExport.write(out,selected.history.alarms,selected.history.wakes,selected.since,selected.profile)
                }}
                error=cl(fa,"CSV saved","CSV ذخیره شد")
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(_:Exception){error=cl(fa,"Export failed","خروجی ناموفق بود")}
        }
    }
    LaunchedEffect(period,profile,refresh,revision,historyRevision,civil,zone){
        snapshot=null;loading=true;error=""
        try{
            val result=withContext(Dispatchers.IO){
                val h=ir.clockapp.engine.backup.HistoryArchive.combined(c);val a=h.alarms;val w=h.wakes
                val wakeNames=w.associate{it.profileId to it.title}
                val n=a.mapNotNull{it.profileId}.distinct().associateWith{id->wakeNames[id]?:id}+wakeNames+AlarmEngine.profiles(c).associate{it.id to (if(it.groupId!=null)it.groupName+" · "+it.title else it.title)}
                val since=if(period==0)0L else civil.minusDays((period-1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
                WakeReportSnapshot(h,since,profile,InsightMath.report(a,w,h.music,h.challenges,since,profile,zone),n,zone)
            }
            snapshot=result
        }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){error=cl(fa,"Unable to read history","خواندن تاریخچه ناموفق بود")}finally{loading=false}
    }
    LaunchedEffect(snapshot,section){
        timeline=null
        val selected=snapshot
        if(selected!=null&&section==4)timeline=withContext(Dispatchers.Default){InsightTimeline.rows(selected.history.alarms,selected.history.wakes,selected.since,selected.profile,selected.names)}
    }
    Text(cl(fa,"Recorded confirmations, not sleep measurements.","تأییدهای ثبت‌شده بیدارباش؛ نه اندازه‌گیری خواب."),modifier=Modifier.fillMaxWidth().spotlightAnchor(SpotlightStep.HISTORY),style=MaterialTheme.typography.bodySmall)
    Text(cl(fa,"Period","بازه گزارش"),style=MaterialTheme.typography.labelLarge)
    listOf(7,30,90,0).chunked(2).forEach{group->
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            group.forEach{d->FilterChip(period==d,{period=d},label={Text(if(d==0)cl(fa,"All","همه")else cl(fa,"$d days","$d روز"))},modifier=Modifier.weight(1f))}
        }
    }
    ir.clockapp.core.designsystem.DetailPage(cl(fa,"Filter & export","فیلتر و خروجی"),profile?.let{names[it]?:cl(fa,"Selected alarm","زنگ انتخاب‌شده")}?:cl(fa,"All alarms","همه زنگ‌ها")){
        ChoiceMenu(profile,listOf<String?>(null)+names.keys.toList(),{it?.let{names[it]?:it}?:cl(fa,"All profiles and alarms","همه پروفایل‌ها و زنگ‌ها")}){profile=it}
        Row{TextButton(onClick={refresh++}){Text(cl(fa,"Refresh","تازه‌سازی"))};TextButton(enabled=snapshot!=null&&pendingCsv==null,onClick={pendingCsv=snapshot;export.launch("Sepideh-history.csv")}){Text(cl(fa,"Export CSV","خروجی CSV"))}}
    }
    if(error.isNotBlank())Text(error,style=MaterialTheme.typography.bodySmall)
    val r=report?:run{if(loading)LinearProgressIndicator(Modifier.fillMaxWidth());return}
    if(r.fired==0&&r.confirmedSessions==0&&r.missed==0)Text(cl(fa,"No recorded wake-up data yet.","هنوز داده بیدارباش ثبت نشده است."))
    val sections=listOf(cl(fa,"Overview","خلاصه"),cl(fa,"History","روند"),cl(fa,"Music","موسیقی"),cl(fa,"Challenges","چالش‌ها"),cl(fa,"Events","رویدادها"))
    ScrollableTabRow(selectedTabIndex=section,edgePadding=0.dp){
        sections.forEachIndexed{i,label->Tab(section==i,{section=i},text={Text(label)})}
    }
    if(section==0){
        ElevatedCard(Modifier.fillMaxWidth()){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(cl(fa,"Recorded wake sessions","جلسه‌های ثبت‌شده"),style=MaterialTheme.typography.titleMedium)
                val rate=if(r.observedSessions>0)r.confirmedSessions.toFloat()/r.observedSessions else 0f
                Text(if(r.observedSessions==0)"—"else "${(100*rate).toInt()}%",style=MaterialTheme.typography.displayMedium,color=MaterialTheme.colorScheme.primary)
                if(r.observedSessions>0)LinearProgressIndicator(progress={rate.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
                Text("${r.confirmedSessions} / ${r.observedSessions} "+cl(fa,"confirmed","تأییدشده"))
                Text(cl(fa,"Only identifiable recorded sessions; old standalone alarms are counted separately.","فقط جلسه‌های قابل شناسایی؛ زنگ‌های مستقل قدیمی جدا شمرده می‌شوند."),style=MaterialTheme.typography.bodySmall)
            }
        }
        MetricPair(cl(fa,"Within ±5 minutes","در فاصله ±۵ دقیقه"),if(r.knownTargets==0)"—"else "${r.withinFive}/${r.knownTargets}",
            cl(fa,"Mean wake time","میانگین زمان تأیید"),r.averageClockMinute?.let{String.format(Locale.ROOT,"%02d:%02d",it/60,it%60)}?:"—")
        ir.clockapp.core.designsystem.SettingsGroup(cl(fa,"More statistics","جزئیات آماری")){
        MetricPair(cl(fa,"Mean delay (min)","میانگین فاصله (دقیقه)"),r.averageDelay?.let{String.format(Locale.ROOT,"%+.1f",it)}?:"—",
            cl(fa,"Median delay (min)","میانه فاصله (دقیقه)"),r.medianDelay?.let{String.format(Locale.ROOT,"%+.1f",it)}?:"—")
        MetricPair(cl(fa,"Rang","زنگ‌های پخش‌شده"),r.fired.toString(),cl(fa,"Snoozed / skipped","تعویق / قطع همین زنگ"),"${r.snoozed} / ${r.skipped}")
        MetricPair(cl(fa,"Missed / timed out","ازدست‌رفته / پایان مهلت"),"${r.missed} / ${r.timedOut}",cl(fa,"Emergency stops","توقف اضطراری"),r.emergency.toString())
        MetricPair(cl(fa,"Checks confirmed","بررسی تأییدشده"),r.checksConfirmed.toString(),cl(fa,"Checks unanswered","بررسی بی‌پاسخ"),r.checksMissed.toString())
        Text(cl(fa,"Answered checks and unanswered prompts may refer to the same check after escalation.","ممکن است یک بررسی ابتدا بی‌پاسخ بماند و پس از زنگ مجدد تأیید شود."),style=MaterialTheme.typography.bodySmall)
        if(r.legacyConfirmed>0)Metric(cl(fa,"Legacy standalone confirmations","تأییدهای زنگ مستقل قدیمی"),r.legacyConfirmed.toString())
        if(r.dismissed>0)Metric(cl(fa,"Normal stops (not confirmed)","قطع عادی بدون تأیید"),r.dismissed.toString())
        MetricPair(cl(fa,"Confirmed calendar days","روزهای دارای تأیید"),r.activeDays.toString(),cl(fa,"Known targets","هدف‌های معلوم"),r.knownTargets.toString())
        }
    }
    if(section==1){
    if(r.days.isNotEmpty()){
        Metric(cl(fa,"Mean alarms before confirmation","میانگین تعداد زنگ تا تأیید"),String.format(Locale.ROOT,"%.1f",r.days.map{it.alarms}.average()))
        Text(cl(fa,"Confirmation delay by session","فاصله تأیید تا هدف در هر جلسه"),style=MaterialTheme.typography.titleLarge)
        val days=r.days.takeLast(30);val peak=days.maxOf{kotlin.math.abs(it.delayMinutes)}.coerceAtLeast(5.0)
        val positive=MaterialTheme.colorScheme.error;val negative=MaterialTheme.colorScheme.primary;val axis=MaterialTheme.colorScheme.outline
        Canvas(Modifier.fillMaxWidth().height(180.dp).semantics{contentDescription=cl(fa,"Confirmation delay chart, values listed below","نمودار فاصله تأیید تا هدف؛ مقادیر در پایین آمده‌اند")}){
            val mid=size.height/2;val step=size.width/days.size
            drawLine(axis,Offset(0f,mid),Offset(size.width,mid))
            days.forEachIndexed{i,d->
                val h=(d.delayMinutes/peak*mid*.92).toFloat();val x=(i+.5f)*step
                drawLine(if(h>0)positive else negative,Offset(x,mid),Offset(x,mid-h),strokeWidth=(step*.65f).coerceAtLeast(1f))
            }
        }
        Text(cl(fa,"Above = late, below = early; last 30 observed confirmations.","بالای خط = دیرتر، پایین خط = زودتر؛ ۳۰ تأیید آخر."),style=MaterialTheme.typography.bodySmall)
        days.takeLast(30).reversed().forEach{d->Text("${d.session.substringAfterLast('/')} · ${d.profile} · ${String.format(Locale.ROOT,"%+.1f",d.delayMinutes)} min · ${d.alarms} "+cl(fa,"alarms","زنگ"))}
    }
    if(r.days.isEmpty())Text(cl(fa,"No confirmations with a recorded target yet.","هنوز تأییدی با هدف ثبت‌شده وجود ندارد."))
    }
    if(section==2){
    Text(cl(fa,"Music observations","تحلیل آهنگ‌ها"),style=MaterialTheme.typography.titleLarge)
    Text(cl(fa,"Last ready track before a terminal action; association only. Confirmation counts exclude normal Stop.","آخرین آهنگ آماده پخش قبل از اقدام پایانی؛ فقط ارتباط آماری. قطع معمولی تأیید بیداری نیست."),style=MaterialTheme.typography.bodySmall)
    r.tracks.take(20).forEach{v->Metric(v.title,"${v.confirmed}/${v.samples} · "+(v.medianSeconds?.let{String.format(Locale.ROOT,"%.0f s",it)}?:"—"))}
    if(r.tracks.isEmpty())Text(cl(fa,"Not enough linked music events.","رویداد موسیقی مرتبط کافی نیست."))
    }
    if(section==3){
    Text(cl(fa,"Challenge observations","تحلیل چالش‌ها"),style=MaterialTheme.typography.titleLarge)
    r.challenges.forEach{v->Metric(kindName(v.kind,fa),"${v.solved} "+cl(fa,"solved","حل‌شده")+" · ${v.unavailable} "+cl(fa,"unavailable","ناموجود")+" · "+(v.medianSeconds?.let{String.format(Locale.ROOT,"%.0f s",it)}?:"—"))}
    if(r.challenges.isEmpty())Text(cl(fa,"No challenge results yet.","هنوز نتیجه چالشی ثبت نشده است."))
    }
    if(section==4){val rows=timeline;if(rows==null)LinearProgressIndicator(Modifier.fillMaxWidth())else TimelinePanel(fa,rows,r)}
    if(section==0){
    DisclosureSection(cl(fa,"Suggestions","پیشنهادها"),cl(fa,"${r.suggestions.size} suggestions","${r.suggestions.size} پیشنهاد")){
    if(r.suggestions.isEmpty())Text(cl(fa,"No rule-based suggestions for this selection.","برای این انتخاب پیشنهاد مبتنی بر قواعد وجود ندارد."))
    r.suggestions.forEach{code->OutlinedCard(Modifier.fillMaxWidth()){Text(when(code){
        "MORE_DATA"->cl(fa,"Collect at least five confirmations with a known target before drawing trends.","برای تحلیل روند، دست‌کم پنج تأیید با زمان هدف مشخص ثبت کن.")
        "LATE_CONFIRM"->cl(fa,"Many confirmations are late. Consider an earlier first alarm or a wake check.","بسیاری از تأییدها دیرهنگام‌اند؛ زنگ اول زودتر یا بررسی بیداری را امتحان کن.")
        "SNOOZE"->cl(fa,"Frequent snoozes: consider changing snooze length or adding a suitable challenge.","تعویق یا قطع همین زنگ پرتکرار است؛ سهمیه، مدت تعویق یا چالش را بررسی کن.")
        "CHECKS"->cl(fa,"Some wake checks were unanswered. Review the response window and alert settings.","برخی بررسی‌ها بی‌پاسخ بوده‌اند؛ مهلت پاسخ و تنظیمات اعلان را بررسی کن.")
        "SENSOR"->cl(fa,"Review camera/motion permissions or choose an accessible alternative.","مجوز دوربین و حسگر را بررسی کن یا جایگزین مناسب انتخاب کن.")
        else->cl(fa,"Emergency stops occurred repeatedly. Consider easier or more accessible challenges.","توقف اضطراری تکرار شده؛ چالش آسان‌تر یا دسترس‌پذیرتر انتخاب کن.")
    },Modifier.padding(12.dp))}}
    }}
    DisclosureSection(cl(fa,"About these statistics","درباره این آمار")){
        Text(cl(fa,"Confirmation means using the awake action, including any required challenge. Suggestions never change alarms. Live history retains up to 2,000 rows per source; imported archives are included separately and pre-unlock events may be missing.","تأیید یعنی انتخاب «بیدارم» و انجام چالش لازم. پیشنهادها تنظیمات زنگ را تغییر نمی‌دهند. تاریخچه زنده هر منبع حداکثر ۲۰۰۰ رویداد دارد؛ آرشیو بازیابی‌شده جداگانه اضافه می‌شود و رویدادهای قبل از باز شدن قفل ممکن است ثبت نشده باشند."),style=MaterialTheme.typography.bodySmall)
    }
}
@Composable private fun Metric(label:String,value:String){
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(label,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(value,style=MaterialTheme.typography.titleLarge)}
}

@Composable private fun MetricPair(label1:String,value1:String,label2:String,value2:String){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        if(maxWidth<300.dp)Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Metric(label1,value1);Metric(label2,value2)}
        else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Box(Modifier.weight(1f)){Metric(label1,value1)}
            Box(Modifier.weight(1f)){Metric(label2,value2)}
        }
    }
}
