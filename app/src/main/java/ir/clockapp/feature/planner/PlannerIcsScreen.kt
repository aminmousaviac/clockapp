package ir.clockapp.feature.planner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.calendar.PlannerIcs
import ir.clockapp.engine.calendar.ClockFormat
import ir.clockapp.engine.calendar.ClockDigits
import ir.clockapp.engine.planner.PlannerRepository
import ir.clockapp.feature.challenges.ChallengeFullPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

@Composable internal fun PlannerIcsScreen(fa:Boolean,onClose:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    var message by rememberSaveable{mutableStateOf("")}
    var includeTasks by rememberSaveable{mutableStateOf(false)}
    var incoming by remember{mutableStateOf<PlannerIcs.Preview?>(null)}
    var outgoing by remember{mutableStateOf<PlannerIcs.Export?>(null)}
    var issueOffset by remember{mutableIntStateOf(0)}
    fun run(block:suspend ()->Unit){
        if(busy)return
        busy=true;message=""
        scope.launch{
            try{block()}catch(e:CancellationException){throw e}
            catch(_:Exception){message=local(fa,"Operation failed. Check file format, capacity and access. Saved planner data was not reset.","عملیات ناموفق بود؛ قالب فایل، ظرفیت و دسترسی را بررسی کن. داده‌های برنامه‌ریز بازنشانی نشده‌اند.")}
            finally{busy=false}
        }
    }
    val read=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null)run{
            incoming=null;outgoing=null;issueOffset=0
            incoming=withContext(Dispatchers.IO){
                val bytes=requireNotNull(c.contentResolver.openInputStream(uri)).use{stream->
                    val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
                    while(true){
                        val n=stream.read(buffer)
                        if(n<0)break
                        require(out.size()+n<=PlannerIcs.MAX_BYTES)
                        out.write(buffer,0,n)
                    }
                    out.toByteArray()
                }
                val raw=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
                PlannerIcs.parse(raw,AppTime.localZone(),System.currentTimeMillis())
            }
        }
    }
    val write=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")){uri:Uri?->
        val data=outgoing
        if(uri!=null&&data!=null)run{
            withContext(Dispatchers.IO){requireNotNull(c.contentResolver.openOutputStream(uri,"wt")).use{it.write(data.text.toByteArray(StandardCharsets.UTF_8))}}
            message=local(fa,"Calendar file saved.","فایل تقویم ذخیره شد.");outgoing=null
        }
    }
    ChallengeFullPage(local(fa,"Calendar files (ICS)","فایل‌های تقویم (ICS)"),fa,{if(!busy)onClose()}){
        ScrollActionPage(Modifier.weight(1f),actions={
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if(message.isNotBlank())Text(icsDigits(message,fa),style=MaterialTheme.typography.bodyMedium)
        }){
            Text(local(fa,"Exchange events and supported tasks with calendar apps. This is not a full backup.","رویدادها و کارهای قابل تبدیل را با برنامه‌های تقویم مبادله کن. این فایل پشتیبان کامل نیست."))
            SettingsGroup(local(fa,"Import","واردسازی")){
                Text(local(fa,"Preview first. No alarms or reminders will be activated; existing records are never overwritten.","ابتدا پیش‌نمایش را بررسی کن. هیچ زنگ یا یادآوری فعال نمی‌شود و داده‌های موجود بازنویسی نمی‌شوند."),style=MaterialTheme.typography.bodySmall)
                NeoButton(enabled=!busy,onClick={read.launch(arrayOf("text/calendar","text/plain","application/octet-stream"))},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Choose ICS file","انتخاب فایل ICS"))}
            }
            SettingsGroup(local(fa,"Export","خروجی")){
                CheckOption(local(fa,"Include supported tasks","شامل کارهای قابل تبدیل"),includeTasks,{includeTasks=it})
                Text(local(fa,"Timed entries use local civil time. Unsupported recurrence, multi-day events and app-specific settings may not be transferable. Review the report before saving.","زمان‌ها به‌صورت ساعت محلی منتقل می‌شوند. برخی تکرارها، رویدادهای چندروزه و تنظیمات اختصاصی قابل انتقال نیستند؛ گزارش را قبل از ذخیره بخوان."),style=MaterialTheme.typography.bodySmall)
                NeoButton(enabled=!busy,onClick={run{
                    incoming=null;outgoing=null;issueOffset=0
                    outgoing=PlannerRepository.exportIcs(c,includeTasks)
                }},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Prepare export","آماده‌سازی خروجی"))}
            }
            Text(local(fa,"Maximum 4 MiB, 2,000 components per file; calendar storage still supports 500 event definitions. Files are unencrypted.","حداکثر ۴ مگابایت و ۲۰۰۰ مؤلفه در هر فایل؛ سقف فعلی تقویم ۵۰۰ رویداد است. فایل رمزگذاری نشده است."),style=MaterialTheme.typography.bodySmall)
            incoming?.let{data->
                SettingsGroup(local(fa,"Import preview","پیش‌نمایش واردسازی")){
                    Text(icsDigits(local(fa,"${data.events.size} events, ${data.tasks.size} tasks ready to import","${data.events.size} رویداد و ${data.tasks.size} کار آماده واردسازی"),fa),style=MaterialTheme.typography.titleLarge)
                    data.events.take(5).forEach{Text(it.title+" · "+plannerDate(it.date,fa),style=MaterialTheme.typography.bodySmall)}
                    data.tasks.take(5).forEach{Text(it.task.title,style=MaterialTheme.typography.bodySmall)}
                    Report(fa,data.issues,issueOffset,{issueOffset=it})
                    Text(local(fa,"Duplicates are skipped. Unsupported records are not imported.","تکراری‌ها رد می‌شوند؛ رکوردهای ناسازگار وارد نمی‌شوند."),style=MaterialTheme.typography.bodySmall)
                    ActionPair(local(fa,"Confirm import","تأیید واردسازی"),{run{
                        val result=PlannerRepository.importIcs(c,data)
                        message=local(fa,"Imported ${result.events} events and ${result.tasks} tasks; ${result.duplicates} duplicates skipped.","${result.events} رویداد و ${result.tasks} کار وارد شد؛ ${result.duplicates} تکراری رد شد.")
                        incoming=null
                    }},local(fa,"Cancel","انصراف"),{incoming=null},!busy&&(data.events.isNotEmpty()||data.tasks.isNotEmpty()),!busy)
                }
            }
            outgoing?.let{data->
                SettingsGroup(local(fa,"Export preview","پیش‌نمایش خروجی")){
                    Text(icsDigits(local(fa,"${data.events} events, ${data.tasks} tasks in output","${data.events} رویداد و ${data.tasks} کار در خروجی"),fa),style=MaterialTheme.typography.titleLarge)
                    Report(fa,data.issues,issueOffset,{issueOffset=it})
                    ActionPair(local(fa,"Save ICS","ذخیره ICS"),{write.launch("sepideh-calendar.ics")},local(fa,"Cancel","انصراف"),{outgoing=null},!busy&&(data.events+data.tasks>0),!busy)
                }
            }
        }
    }
}
@Composable private fun Report(fa:Boolean,issues:List<PlannerIcs.Issue>,offset:Int,onOffset:(Int)->Unit){
    SectionHeading(icsDigits(local(fa,"${issues.size} compatibility notices","${issues.size} نکته سازگاری"),fa))
    issues.drop(offset).take(20).forEach{issue->
        val explanation=if(!fa)issue.code else when(issue.code){
            "extra properties omitted"->"ویژگی‌های اضافی منتقل نشدند"
            "alarms omitted and disabled"->"زنگ‌ها و یادآوری‌ها منتقل یا فعال نشدند"
            "timezone converted to local civil time"->"منطقه زمانی به ساعت محلی تبدیل شد"
            "duplicate UID"->"شناسه تکراری"
            "unsupported component"->"نوع مؤلفه پشتیبانی نمی‌شود"
            "recurring task unsupported","recurring or archived task omitted"->"کار تکرارشونده یا آرشیوشده منتقل نشد"
            "task local details omitted"->"جزئیات اختصاصی کار منتقل نشد"
            "event reminders or local appearance omitted"->"یادآوری یا ظاهر اختصاصی رویداد منتقل نشد"
            "multi-day timed event unsupported","multi-day all-day event unsupported"->"رویداد چندروزه پشتیبانی نمی‌شود"
            else->"ناسازگاری: "+issue.code
        }
        Text(icsDigits("#${issue.component}",fa)+" · "+explanation,style=MaterialTheme.typography.bodySmall)
    }
    if(issues.size>20)ActionPair(local(fa,"Next notices","موارد بعد"),{onOffset(offset+20)},local(fa,"Previous notices","موارد قبل"),{onOffset((offset-20).coerceAtLeast(0))},(offset+20<issues.size),offset>0)
}

private fun icsDigits(value:String,fa:Boolean)=ClockFormat.digits(value,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
