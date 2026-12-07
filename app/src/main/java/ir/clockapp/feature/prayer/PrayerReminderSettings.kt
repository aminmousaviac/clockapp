package ir.clockapp.feature.prayer

import android.Manifest
import android.os.Build
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.prayer.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.widget.PrayerWidgetProvider
import org.json.JSONObject

private val noticeSaver=Saver<PrayerNoticeConfig,String>(save={PrayerStore.encodeNotices(it).toString()},restore={PrayerStore.decodeNotices(JSONObject(it))})
@Composable internal fun PrayerReminderSettings(fa:Boolean,onClose:()->Unit){
    val c=LocalContext.current
    var n by rememberSaveable(stateSaver=noticeSaver){mutableStateOf(PrayerStore.notices(c))}
    var error by rememberSaveable{mutableStateOf(false)}
    var permitted by remember{mutableStateOf(PrayerReminderScheduler.canNotify(c))}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){permitted=PrayerReminderScheduler.canNotify(c)}
    ChallengeFullPage(local(fa,"Prayer reminders","یادآوری اوقات شرعی"),fa,onClose){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(local(fa,"Optional notifications only. No wake alarm, automatic adhan playback or challenge.","اعلان اختیاری؛ بدون زنگ بیدارباش، پخش خودکار اذان یا چالش."))
            if(!permitted){
                Text(local(fa,"Notifications are disabled. Enable them in Android settings.","اعلان‌ها غیرفعال‌اند؛ در تنظیمات اندروید فعالشان کن."),color=MaterialTheme.colorScheme.error)
                if(Build.VERSION.SDK_INT>=33)OutlinedButton(onClick={permission.launch(Manifest.permission.POST_NOTIFICATIONS)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Allow notifications","اجازه اعلان"))}
                OutlinedButton(onClick={runCatching{c.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,c.packageName))}},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Open notification settings","تنظیمات اعلان گوشی"))}
                TextButton(onClick={permitted=PrayerReminderScheduler.canNotify(c)}){Text(local(fa,"Recheck","بررسی دوباره"))}
            }
            if(!PrayerReminderScheduler.exact(c))Text(local(fa,"Exact alarm access is unavailable: Android may delay reminders.","مجوز زنگ دقیق موجود نیست؛ اندروید ممکن است اعلان را با تأخیر ارسال کند."),style=MaterialTheme.typography.bodySmall)
            PrayerEvent.entries.forEach{e->
                val lead=n.lead[e]
                OutlinedCard(Modifier.fillMaxWidth()){
                    Column(Modifier.padding(10.dp)){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text(PrayerLabels.name(e,fa),Modifier.weight(1f))
                            Switch(lead!=null,{on->n=n.copy(lead=if(on)n.lead+(e to 0)else n.lead-e)})
                        }
                        if(lead!=null){
                            Text(local(fa,"$lead min before","$lead دقیقه قبل"))
                            Slider(lead.toFloat(),{n=n.copy(lead=n.lead+(e to it.toInt()))},valueRange=0f..60f)
                        }
                    }
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically){Text(local(fa,"Allow estimated-time reminders","یادآوری برای اوقات تخمینی"),Modifier.weight(1f));Switch(n.allowEstimated,{n=n.copy(allowEstimated=it)})}
            Text(local(fa,"Estimated times are excluded by default. Delays over 10 minutes are skipped rather than replayed.","اوقات تخمینی پیش‌فرض مستثنا هستند. اعلان با تأخیر بیش از ۱۰ دقیقه ارسال نمی‌شود."),style=MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick={n=PrayerNoticeConfig()},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Disable all","خاموش کردن همه"))}
            if(error)Text(local(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)
        }
        Button(onClick={runCatching{PrayerStore.saveNotices(c,n);PrayerReminderScheduler.reschedule(c)}.onSuccess{onClose()}.onFailure{error=true}},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Save reminders","ذخیره یادآوری‌ها"))}
    }
}
@Composable internal fun PrayerWidgetButton(fa:Boolean){
    val c=LocalContext.current;val m=AppWidgetManager.getInstance(c)
    if(m.isRequestPinAppWidgetSupported)OutlinedButton(onClick={m.requestPinAppWidget(ComponentName(c,PrayerWidgetProvider::class.java),null,null)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Add prayer widget","افزودن ویجت اوقات شرعی"))}
    else Text(local(fa,"Add Sepideh Prayer times from the launcher widget list.","ویجت اوقات شرعی سپیده را از فهرست ویجت‌های صفحه اصلی اضافه کن."))
    OutlinedButton(onClick={ir.clockapp.feature.widget.openWidgetManager(c,fa)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"My widgets · settings","ویجت‌های من · تنظیمات"))}
    Text(local(fa,"Each prayer widget can use its own city, calculation method and appearance. Countdown runs in the launcher; Android may delay event changes.","هر ویجت مذهبی شهر، روش محاسبه و ظاهر مستقل دارد. شمارش معکوس در لانچر اجرا می‌شود؛ اندروید ممکن است تغییر وقت را با تأخیر انجام دهد."),style=MaterialTheme.typography.bodySmall)
}
