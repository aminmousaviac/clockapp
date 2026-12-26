package ir.clockapp.feature.insights

import ir.clockapp.engine.insights.DetailPage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.focus.FocusRepository
import ir.clockapp.engine.insights.*
import ir.clockapp.engine.planner.PlannerRepository
import ir.clockapp.feature.clock.clockNow
import ir.clockapp.feature.planner.plannerDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Locale

@Composable internal fun OverviewPanel(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var days by rememberSaveable{mutableIntStateOf(7)}
    var retry by remember{mutableIntStateOf(0)}
    val alarm by AlarmEngine.revision.collectAsState()
    val insight by InsightUpdates.revision.collectAsState()
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    val now=Instant.ofEpochMilli(clockNow(false))
    val civil=now.atZone(AppTime.localZone(now)).toLocalDate()
    var report by remember{mutableStateOf<OverviewReport?>(null)}
    var loading by remember{mutableStateOf(true)}
    var failed by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    var pending by remember{mutableStateOf<String?>(null)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
        val csv=pending;pending=null
        if(uri!=null){
            if(csv==null)message=local(fa,"Export expired. Try again.","خروجی منقضی شد؛ دوباره تلاش کن.")
            else scope.launch{
                try{withContext(Dispatchers.IO){requireNotNull(c.contentResolver.openOutputStream(uri,"w")).use{it.write(csv.toByteArray(Charsets.UTF_8))}}
                    message=local(fa,"CSV saved.","فایل CSV ذخیره شد.")}
                catch(e:CancellationException){throw e}catch(_:Exception){message=local(fa,"Export failed.","ذخیره خروجی ناموفق بود.")}
            }
        }
    }
    LaunchedEffect(days,retry,alarm,insight,planner,focus,civil){
        loading=true;failed=false;report=null
        try{report=OverviewRepository.report(c,days)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
        finally{loading=false}
    }
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        listOf(7,30,90).forEach{d->
            FilterChip(days==d,{days=d},label={Text(displayNumbers(local(fa,"$d days","$d روز"),fa))},modifier=Modifier.weight(1f))
        }
    }
    Text(local(fa,"Through yesterday, compared with the previous period of the same length. No points required.",
        "تا پایان دیروز، در مقایسه با بازهٔ هم‌اندازهٔ قبل. نیازی به فعال بودن امتیازها نیست."),
        style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Report unavailable","گزارش در دسترس نیست"),local(fa,"Stored history was not changed.","تاریخچه ذخیره‌شده تغییر نکرده است."),local(fa,"Retry","تلاش مجدد"),{retry++})
    report?.let{r->
        val a=r.current;val b=r.previous
        Text(plannerDate(a.window.first,fa)+" – "+plannerDate(a.window.last,fa),style=MaterialTheme.typography.labelLarge)
        if(a.wake==null||a.tasks==null||a.focus==null||a.habits==null)
            StatusNotice(NoticeKind.ATTENTION,local(fa,"Partial report","گزارش ناقص"),local(fa,"Unavailable sources are shown as missing, not zero.","مقادیر ناموجود با خط تیره نمایش داده می‌شوند."),local(fa,"Retry","تلاش مجدد"),{retry++})
        val wake=a.wake
        val rate=wake?.let{OverviewMath.rate(it.withinFive,it.knownTargets)}
        if(wake==null||wake.knownTargets>0||wake.observedSessions>0||wake.legacyConfirmed>0){
            TaskPanel(local(fa,"Wake-up","بیدارباش")){
                Text(displayNumbers(rate?.let{String.format(Locale.ROOT,"%.0f%%",it)}?:"—",fa),style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.primary)
                Text(displayNumbers(local(fa,"Within 5 minutes of target: ","در فاصله ۵ دقیقه از هدف: ")+(wake?.let{"${it.withinFive} / ${it.knownTargets}"}?:"—"),fa))
                Text(displayNumbers(local(fa,"Median signed delay (min): ","میانه فاصله تا هدف (دقیقه): ")+(wake?.medianDelay?.let{String.format(Locale.ROOT,"%+.1f",it)}?:"—"),fa))
                Text(displayNumbers(local(fa,"Observed sessions confirmed: ","تأیید جلسه‌های مشاهده‌شده: ")+(wake?.let{"${it.confirmedSessions} / ${it.observedSessions}"}?:"—"),fa))
                Text(displayNumbers(local(fa,"Change vs previous (percentage points): ","تغییر نسبت به دوره قبل (واحد درصد): ")+(OverviewMath.rateChange(wake,b.wake)?.let{String.format(Locale.ROOT,"%+.1f",it)}?:"—"),fa))
                Text(local(fa,"At least five known targets in each period are required for comparison. Not a sleep measurement.","برای مقایسه حداقل ۵ هدف معلوم در هر دوره لازم است؛ این آمار اندازه‌گیری خواب نیست."),style=MaterialTheme.typography.bodySmall)
            }
        }
        if(a.tasks==null||a.tasks.completed>0||(b.tasks?.completed?:0)>0){
            TaskPanel(local(fa,"Tasks","کارها")){
                Text(displayNumbers(a.tasks?.completed?.toString()?:"—",fa),style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.primary)
                Text(local(fa,"Currently retained completions","تکمیل‌های موجود در تاریخچه"))
                Text(displayNumbers(local(fa,"Recurring occurrences: ","رخدادهای تکرارشونده: ")+(a.tasks?.recurring?.toString()?:"—"),fa))
                Text(displayNumbers(local(fa,"Previous period: ","دوره قبل: ")+(b.tasks?.completed?.toString()?:"—"),fa))
            }
        }
        if(a.focus==null||a.focus.sessions>0||(b.focus?.sessions?:0)>0){
            TaskPanel(local(fa,"Focus","تمرکز")){
                Text(displayNumbers(a.focus?.let{duration(it.focusMs,fa)}?:"—",fa),style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.primary)
                Text(local(fa,"Actual recorded work time","زمان واقعی ثبت‌شده تمرکز"))
                Text(displayNumbers(local(fa,"Completed / all sessions: ","جلسه کامل / همه جلسات: ")+(a.focus?.let{"${it.completed} / ${it.sessions}"}?:"—"),fa))
                Text(displayNumbers(local(fa,"Rest: ","استراحت: ")+(a.focus?.let{duration(it.restMs,fa)}?:"—"),fa))
                Text(displayNumbers(local(fa,"Previous period: ","دوره قبل: ")+(b.focus?.let{duration(it.focusMs,fa)}?:"—"),fa))
            }
        }
        if(a.habits==null||a.habits.habitDays>0||(b.habits?.habitDays?:0)>0){
            TaskPanel(local(fa,"Habits","عادت‌ها")){
                Text(displayNumbers(a.habits?.practiceDays?.toString()?:"—",fa),style=MaterialTheme.typography.headlineMedium,color=MaterialTheme.colorScheme.primary)
                Text(local(fa,"Distinct days with recorded practice","روزهای متمایز دارای فعالیت ثبت‌شده"))
                Text(displayNumbers(local(fa,"Habit-day pairs: ","تعداد عادت-روز: ")+(a.habits?.habitDays?.toString()?:"—"),fa))
                Text(displayNumbers(local(fa,"Previous period (habit-day pairs): ","دوره قبل (عادت-روز): ")+(b.habits?.habitDays?.toString()?:"—"),fa))
                Text(local(fa,"Manual and linked entries count once per habit per day; marked rest days excluded. Not a goal attainment percentage.","ثبت دستی و مرتبط هر عادت در هر روز یک بار؛ روزهای استراحت کنار گذاشته می‌شوند. درصد تحقق هدف نیست."),style=MaterialTheme.typography.bodySmall)
            }
        }
        val hasData=listOf(a,b).any{(it.wake?.knownTargets?:0)>0||(it.wake?.observedSessions?:0)>0||(it.wake?.legacyConfirmed?:0)>0||
            (it.tasks?.completed?:0)>0||(it.focus?.sessions?:0)>0||(it.habits?.habitDays?:0)>0}
        if(!hasData)Text(local(fa,"No retained activity for these periods yet. Try a longer period or inspect detailed history.","هنوز فعالیتی در این بازه‌ها ثبت نشده است؛ بازه بلندتر یا تاریخچه تخصصی را بررسی کن."))
        TaskPanel(local(fa,"Activity trend","روند فعالیت")){
            if(r.trend==null)Text(local(fa,"Trend unavailable","روند در دسترس نیست"))
            else{
                val peak=r.trend.maxOfOrNull{it.focusMs}?.coerceAtLeast(1L)?:1L
                r.trend.forEach{bucket->
                    Text(plannerDate(bucket.window.first,fa)+(if(bucket.window.days>1)" – "+plannerDate(bucket.window.last,fa)else ""),style=MaterialTheme.typography.labelLarge)
                    Text(displayNumbers(local(fa,"Tasks: ","کار: ")+bucket.tasks+" · "+local(fa,"Focus: ","تمرکز: ")+duration(bucket.focusMs,fa)+" · "+local(fa,"Habit-days: ","عادت-روز: ")+bucket.habitDays,fa),style=MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(progress={(bucket.focusMs.toDouble()/peak).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
                }
                Text(local(fa,"Bars show relative focus time within this period; final bucket can be shorter.","نوارها زمان نسبی تمرکز در همین دوره را نشان می‌دهند؛ آخرین بخش ممکن است کوتاه‌تر باشد."),style=MaterialTheme.typography.bodySmall)
            }
        }
        ir.clockapp.core.designsystem.DetailPage(local(fa,"Search recorded activity","جست‌وجوی فعالیت‌های ثبت‌شده")){
            ReportDetailsPanel(fa,a.window)
        }
        if(r.truncatedWake)Text(local(fa,"Wake history has reached the retained-source limit; comparisons may omit older events.","تاریخچه بیدارباش به سقف نگهداری رسیده است؛ مقایسه ممکن است رویدادهای قدیمی را پوشش ندهد."),style=MaterialTheme.typography.bodySmall)
        Text(local(fa,"Counts describe retained records, not all past activity. Edits and deletions in the source screens update reports. No data are sent anywhere.","مقادیر بر اساس سوابق موجودند، نه همه فعالیت‌های گذشته. اصلاح و حذف در بخش مربوط، گزارش را به‌روز می‌کند. اطلاعات ارسال نمی‌شوند."),style=MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            NeoOutlinedButton(onClick={retry++},modifier=Modifier.weight(1f)){Text(local(fa,"Refresh","تازه‌سازی"))}
            NeoButton(onClick={pending=OverviewMath.csv(r);export.launch("Sepideh-overview.csv")},modifier=Modifier.weight(1f)){Text(local(fa,"Export CSV","خروجی CSV"))}
        }
    }
    if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodySmall)
}
private fun duration(ms:Long,fa:Boolean):String{
    val minutes=ms/60_000
    return if(minutes<60) "$minutes "+local(fa,"min","دقیقه") else "${minutes/60} "+local(fa,"h","ساعت")+" ${minutes%60} "+local(fa,"min","دقیقه")
}

@Composable private fun ReportDetailsPanel(fa:Boolean,window:ReportWindow){
    val c=LocalContext.current
    var sourceName by rememberSaveable{mutableStateOf(ReportSource.TASKS.name)}
    var search by rememberSaveable{mutableStateOf("")}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var retry by remember{mutableIntStateOf(0)}
    val source=ReportSource.valueOf(sourceName)
    val planner by PlannerRepository.revision.collectAsState()
    val focus by FocusRepository.revision.collectAsState()
    var page by remember{mutableStateOf<DetailPage?>(null)}
    var failed by remember{mutableStateOf(false)}
    LaunchedEffect(window){offset=0}
    LaunchedEffect(window,source,search,offset,planner,focus,retry){
        page=null;failed=false
        kotlinx.coroutines.delay(200)
        try{page=OverviewRepository.details(c,window,source,search,offset)}
        catch(e:CancellationException){throw e}catch(_:Exception){failed=true}
    }
    ir.clockapp.feature.music.ChoiceMenu(source,ReportSource.entries,{s->when(s){
        ReportSource.TASKS->local(fa,"Tasks","کارها")
        ReportSource.FOCUS->local(fa,"Focus","تمرکز")
        ReportSource.HABITS->local(fa,"Habits","عادت‌ها")
    }}){sourceName=it.name;offset=0}
    OutlinedTextField(search,{search=it.take(150);offset=0},label={Text(local(fa,"Search title or focus project","جست‌وجوی عنوان یا پروژه تمرکز"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    if(failed)TextButton(onClick={retry++}){Text(local(fa,"Retry reading history","تلاش مجدد برای خواندن تاریخچه"))}
    else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
    page?.let{p->
        if(p.rows.isEmpty())Text(local(fa,"No matching records on this page.","سابقه مطابق فیلتر در این صفحه نیست."))
        p.rows.forEach{item->
            NeoPanel(Modifier.fillMaxWidth()){
                Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(item.title,style=MaterialTheme.typography.titleSmall)
                    Text(plannerDate(item.date,fa),style=MaterialTheme.typography.bodySmall)
                    Text(when(item.source){
                        ReportSource.TASKS->if(item.unit=="RECURRING")local(fa,"Recurring completion","تکمیل رخداد تکرارشونده")else local(fa,"Task completed","کار تکمیل‌شده")
                        ReportSource.FOCUS->duration(item.value,fa)+" · "+(if(item.status=="COMPLETED")local(fa,"Complete","کامل")else local(fa,"Ended early","پایان زودهنگام"))+" · "+local(fa,"Rest: ","استراحت: ")+duration(item.restMs,fa)
                        ReportSource.HABITS->if(item.unit=="TIME")duration(item.value*1000L,fa)else item.value.toString()+" "+local(fa,"count","مرتبه")
                    })
                    item.project?.let{Text(local(fa,"Project: ","پروژه: ")+it,style=MaterialTheme.typography.bodySmall)}
                }
            }
        }
        ActionPair(local(fa,"Older","قدیمی‌تر"),{offset+=30},local(fa,"Newer","جدیدتر"),{offset=(offset-30).coerceAtLeast(0)},p.hasMore,offset>0)
    }
    Text(local(fa,"To correct or delete a record, use its original module. Wake timeline is in Wake details.","برای اصلاح یا حذف سابقه، از بخش اصلی آن استفاده کن. ریز رویدادهای زنگ در جزئیات بیدارباش است."),style=MaterialTheme.typography.bodySmall)
}
