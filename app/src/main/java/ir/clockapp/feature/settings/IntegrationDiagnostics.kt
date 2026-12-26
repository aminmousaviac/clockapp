package ir.clockapp.feature.settings

import ir.clockapp.core.designsystem.*
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.core.designsystem.DisclosureSection
import ir.clockapp.core.permissions.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

@Composable internal fun IntegrationDiagnostics(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var report by remember{mutableStateOf<IntegrationReport?>(null)}
    var repairs by remember{mutableStateOf<List<HealthFinding>>(emptyList())}
    var busy by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf(false)}
    fun run(repair:Boolean){
        busy=true;error=false
        scope.launch{
            try{
                val result=withContext(Dispatchers.IO){
                    val f=if(repair)IntegrationHealth.refresh(c.applicationContext)else emptyList()
                    IntegrationHealth.inspect(c.applicationContext) to f
                }
                report=result.first;repairs=result.second
            }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){error=true}
            finally{busy=false}
        }
    }
    HorizontalDivider()
    DisclosureSection(local(fa,"Advanced diagnostics","عیب‌یابی پیشرفته"),report?.let{local(fa,"${it.findings.size} findings","${it.findings.size} مورد بررسی")}?:local(fa,"Schedules and widgets","زمان‌بندی و ویجت‌ها")){
    Text(local(fa,"Read-only inspection, or explicitly refresh registered schedules and widgets. This does not prove that the phone will ring.","بررسی فقط خواندنی، یا تازه‌سازی صریح زمان‌بندی و ویجت‌ها؛ این بررسی تضمین اجرای واقعی زنگ نیست."),style=MaterialTheme.typography.bodySmall)
    NeoOutlinedButton(enabled=!busy,onClick={run(false)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Inspect app health","بررسی سلامت برنامه"))}
    NeoOutlinedButton(enabled=!busy,onClick={run(true)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Refresh schedules and widgets","تازه‌سازی زمان‌بندی و ویجت‌ها"))}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(error)Text(local(fa,"Diagnostics failed","عیب‌یابی ناموفق"),color=MaterialTheme.colorScheme.error)
    report?.let{r->
        Text(local(fa,"Profiles: ${r.profiles} · Timers: ${r.timers} · Widgets: ${r.widgets} · Pending slots: ${r.pending}","پروفایل: ${r.profiles} · تایمر: ${r.timers} · ویجت: ${r.widgets} · نوبت‌های ثبت‌شده: ${r.pending}"))
        if(r.findings.isEmpty())Text(local(fa,"No issue detected in these checks.","در این بررسی‌ها ایرادی شناسایی نشد."))
        (r.findings+repairs).distinct().forEach{f->Text(label(fa,f.code)+" · "+f.count,color=MaterialTheme.colorScheme.error)}
        TextButton(onClick={runCatching{
            c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,r.safeText()+repairs.joinToString("\n"){it.code}),null))
        }.onFailure{error=true}}){Text(local(fa,"Share anonymous diagnostic counts","اشتراک گزارش شمارشی بدون اطلاعات شخصی"))}
    }
    }
}
private fun label(fa:Boolean,code:String)=when(code){
    "EXACT"->local(fa,"Exact alarm permission missing","مجوز زنگ دقیق داده نشده")
    "NOTIFICATIONS"->local(fa,"Notifications disabled","اعلان‌ها غیرفعال")
    "FULLSCREEN"->local(fa,"Full-screen permission missing","مجوز تمام‌صفحه داده نشده")
    "BATTERY"->local(fa,"Battery optimization active","بهینه‌سازی باتری فعال است")
    "VOLUME"->local(fa,"System alarm volume is zero","صدای زنگ سیستم صفر است")
    "JOURNAL_READ"->local(fa,"Alarm journal unreadable; stored data retained","خواندن اطلاعات زنگ ناموفق؛ داده‌ها حفظ شده‌اند")
    "PROFILE_READ"->local(fa,"Profile recovery needs attention","بازیابی پروفایل نیاز به بررسی دارد")
    "TIME_POLICY_PENDING"->local(fa,"Time-policy rescheduling pending","زمان‌بندی اصلاح ساعت هنوز کامل نیست")
    "TIME_POLICY_READ"->local(fa,"Time policy unreadable","خواندن تنظیم ساعت ناموفق")
    "HOLIDAY_COVERAGE"->local(fa,"Upcoming holiday coverage incomplete; unknown dates ring normally","پوشش تعطیلات آینده ناقص است؛ تاریخ نامعلوم طبق برنامه عادی زنگ می‌زند")
    "NO_FUTURE_SLOT"->local(fa,"Forecast without registered slots","هدف آینده بدون نوبت ثبت‌شده")
    "MUSIC_LINK"->local(fa,"Unavailable music assignment","موسیقی متصل ناموجود")
    "CHALLENGE"->local(fa,"Challenge requirements missing","پیش‌نیاز چالش فراهم نیست")
    "DUPLICATE_IDS","ORPHAN_ACTIVE","ORPHAN_PROFILE","ID_COUNTER"->local(fa,"Journal inconsistency: ","ناسازگاری دفتر زمان‌بندی: ")+code
    else->local(fa,"Subsystem needs attention: ","بخش نیازمند بررسی: ")+code
}
