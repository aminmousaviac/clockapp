package ir.clockapp.feature.settings

import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.core.designsystem.GoalChoice
import androidx.compose.foundation.selection.selectableGroup
import ir.clockapp.core.permissions.IntegrationHealth
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.time.IranTimeMode
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.feature.widget.FlipWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun IranTimeSettings(fa:Boolean){
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var active by remember{mutableStateOf(AppTime.mode())}
    var choice by remember{mutableStateOf(active)}
    var choosing by remember{mutableStateOf(false)}
    var confirming by remember{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    var warning by remember{mutableStateOf(false)}
    fun title(mode:IranTimeMode)=when(mode){
        IranTimeMode.FOLLOW_DEVICE->local(fa,"Follow phone time","پیروی از ساعت گوشی")
        IranTimeMode.CORRECT_IRAN_ZONE->local(fa,"Correct Iran time zone","اصلاح ساعت ایران")
        IranTimeMode.FIXED_IRAN->local(fa,"Always use Iran time","همیشه ساعت ایران")
    }
    fun detail(mode:IranTimeMode)=when(mode){
        IranTimeMode.FOLLOW_DEVICE->local(fa,"Keep Android's time-zone rules.","بدون تغییر قواعد منطقه زمانی گوشی.")
        IranTimeMode.CORRECT_IRAN_ZONE->local(fa,"Use UTC+03:30 for Iran; other local zones stay unchanged.","برای ایران از UTC+03:30 استفاده می‌شود؛ سایر مناطق زمانی محلی تغییر نمی‌کنند.")
        IranTimeMode.FIXED_IRAN->local(fa,"Use Iran as Sepideh's local time even while traveling.","حتی در سفر، زمان محلی سپیده بر اساس ساعت ایران است.")
    }
    val preview=AppTime.preview(active)
    NeoPanel(Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(local(fa,"Iran time correction","اصلاح ساعت ایران"),style=MaterialTheme.typography.titleMedium)
            Text(title(active))
            if(preview.correctionAvailable&&active==IranTimeMode.FOLLOW_DEVICE)
                Text(local(fa,"This phone appears to use old Iranian seasonal clock rules.","به نظر می‌رسد گوشی از قواعد قدیمی تغییر فصلی ساعت ایران استفاده می‌کند."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
            NeoOutlinedButton(enabled=!busy,onClick={choice=active;choosing=true},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Time policy","تنظیم ساعت"))}
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if(message.isNotEmpty())Text(message,color=if(warning)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
    }
    if(choosing){
        val proposed=AppTime.preview(choice)
        val fmt=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm",Locale.ROOT)
        AlertDialog(onDismissRequest={choosing=false},title={Text(local(fa,"Time policy","تنظیم ساعت"))},text={
            Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    IranTimeMode.entries.forEach{mode->
                        GoalChoice(title(mode),detail(mode),choice==mode,{choice=mode})
                    }
                }
                HorizontalDivider()
                Text(local(fa,"Phone: ","گوشی: ")+proposed.device.format(fmt))
                Text(local(fa,"Sepideh: ","سپیده: ")+proposed.effective.format(fmt))
                Text(local(fa,"Offset difference: ","اختلاف منطقه زمانی: ")+(proposed.offsetDifferenceSeconds/60)+local(fa," min"," دقیقه"),style=MaterialTheme.typography.bodySmall)
                Text(local(fa,"If the phone's absolute time is wrong, offline correction cannot determine the true time.","اگر زمان مطلق گوشی اشتباه باشد، اصلاح آفلاین نمی‌تواند زمان واقعی را تشخیص دهد."),style=MaterialTheme.typography.bodySmall)
            }
        },confirmButton={TextButton(enabled=choice!=active,onClick={choosing=false;confirming=true}){Text(local(fa,"Review change","بررسی تغییر"))}},
            dismissButton={TextButton(onClick={choosing=false}){Text(local(fa,"Cancel","انصراف"))}})
    }
    if(confirming)AlertDialog(onDismissRequest={confirming=false},title={Text(local(fa,"Change Sepideh's time?","ساعت سپیده تغییر کند؟"))},
        text={Text(local(fa,"Future alarms, reminders and widgets will be recalculated. Targets moved into the past may no longer ring; review your next alarms and use a separate alarm until verified. The phone clock and elapsed timers do not change. Stop any active alarm first.","زنگ‌ها، یادآوری‌ها و ویجت‌های آینده دوباره محاسبه می‌شوند. هدفی که به گذشته منتقل شود ممکن است دیگر زنگ نخورد؛ زنگ‌های بعدی را بررسی کن و تا اطمینان از یک زنگ جداگانه استفاده کن. ساعت گوشی و زمان‌سنج‌های مدت‌دار تغییر نمی‌کنند. ابتدا زنگ در حال پخش را قطع کن."))},
        confirmButton={TextButton(onClick={
            val requested=choice
            confirming=false;busy=true;message=""
            scope.launch{
                try{
                    val result=withContext(Dispatchers.IO){
                        val scheduled=AlarmEngine.changeTimeMode(c.applicationContext,requested)
                        val applied=AppTime.mode()==requested
                        val findings=if(applied)IntegrationHealth.refresh(c.applicationContext)else emptyList()
                        if(applied){FlipWidgetProvider.scheduleDate(c.applicationContext);ir.clockapp.engine.planner.TaskReminderScheduler.request(c.applicationContext)}
                        Triple(applied,scheduled,findings.isEmpty())
                    }
                    active=AppTime.mode()
                    warning=!result.first||!result.second||!result.third
                    message=if(!result.first)local(fa,"Previous schedule change is pending. Check alarm health.","تغییر قبلی زمان‌بندی هنوز کامل نیست؛ سلامت زنگ را بررسی کن.")
                        else if(warning)local(fa,"Time saved; scheduling needs attention. Check alarm health and next alarms.","ساعت ذخیره شد؛ زمان‌بندی نیاز به بررسی دارد. سلامت زنگ و زنگ‌های بعدی را بررسی کن.")
                        else local(fa,"Time saved. Review your next alarms.","ساعت ذخیره شد. زنگ‌های بعدی را بررسی کن.")
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(_:Exception){active=AppTime.mode();warning=true;message=local(fa,"Unable to verify the change. Check alarm health before relying on alarms.","تأیید تغییر ناموفق بود. قبل از اتکا به زنگ، سلامت آن را بررسی کن.")}
                finally{busy=false}
            }
        }){Text(local(fa,"Confirm change","تأیید تغییر"))}},
        dismissButton={TextButton(onClick={confirming=false}){Text(local(fa,"Cancel","انصراف"))}})
}
