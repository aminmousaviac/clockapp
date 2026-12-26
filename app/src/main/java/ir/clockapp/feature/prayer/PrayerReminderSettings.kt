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
import ir.clockapp.core.designsystem.*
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
    var audioError by rememberSaveable{mutableStateOf(false)}
    val audioPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            audioError=runCatching{
                require(uri.scheme=="content")
                c.contentResolver.takePersistableUriPermission(uri,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                c.contentResolver.openFileDescriptor(uri,"r")?.use{}?:error("Unreadable audio")
                n=n.copy(adhanUri=uri.toString())
            }.isFailure
        }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){permitted=PrayerReminderScheduler.canNotify(c)}
    ChallengeFullPage(local(fa,"Prayer reminders","یادآوری اوقات شرعی"),fa,onClose){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(local(fa,"Optional notifications before and/or at prayer time. Full adhan is optional and uses your local audio file.","اعلان اختیاری قبل و/یا هنگام وقت شرعی. پخش کامل اذان اختیاری است و از فایل صوتی محلی خودت استفاده می‌کند."))
            DisclosureSection(local(fa,"Custom notification sound","صدای دلخواه اعلان")){
            NeoOutlinedButton(onClick={
                runCatching{
                    PrayerReminderScheduler.ensureChannels(c,fa)
                    c.startActivity(android.content.Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,c.packageName).putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,PrayerReminderScheduler.CUSTOM_CHANNEL))
                }
            },modifier=Modifier.fillMaxWidth()){Text(local(fa,"Choose custom prayer sound in Android","انتخاب صدای اذان در تنظیمات اندروید"))}
            Text(local(fa,"If your device offers an adhan audio file as a notification sound, select it in this channel. Android controls duration, volume and Do Not Disturb.","اگر گوشی فایل اذان را به‌عنوان صدای اعلان ارائه می‌کند، آن را در این کانال انتخاب کن. مدت، حجم صدا و مزاحم نشو تحت کنترل اندروید است."),style=MaterialTheme.typography.bodySmall)
            }
            DisclosureSection(local(fa,"Full adhan audio","پخش کامل اذان")){
                Text(local(fa,"Select a local audio file. Full playback is only at selected prayer times, never for early reminders. Normal notification remains as fallback.","فایل صوتی محلی انتخاب کن. پخش کامل فقط در وقت شرعی منتخب است، نه یادآوری زودتر. اعلان عادی به‌عنوان پشتیبان باقی می‌ماند."),style=MaterialTheme.typography.bodySmall)
                NeoOutlinedButton(onClick={audioPicker.launch(arrayOf("audio/*"))},modifier=Modifier.fillMaxWidth()){
                    Text(if(n.adhanUri==null)local(fa,"Choose audio file","انتخاب فایل صوتی")else local(fa,"Change selected audio","تغییر فایل انتخاب‌شده"))
                }
                if(n.adhanUri!=null)TextButton(onClick={n=n.copy(adhanUri=null,adhanEvents=emptySet())}){Text(local(fa,"Remove audio selection","حذف انتخاب صوت"))}
                if(audioError)Text(local(fa,"Unable to open audio file. Choose an accessible local file.","فایل صوتی قابل خواندن نیست؛ فایل محلی قابل دسترسی انتخاب کن."),color=MaterialTheme.colorScheme.error)
                if(n.adhanUri!=null){
                    ADHAN_EVENTS.forEach{e->CheckOption(PrayerLabels.name(e,fa),e in n.adhanEvents,{on->
                        n=if(on)PrayerReminderEdit.setAtTime(n,e,true).let{it.copy(adhanEvents=it.adhanEvents+e)}else n.copy(adhanEvents=n.adhanEvents-e)
                    })}
                    Text(local(fa,"Playback volume: ${n.adhanVolume}%","شدت پخش: ${n.adhanVolume}٪"))
                    Slider(n.adhanVolume.toFloat(),{n=n.copy(adhanVolume=it.toInt().coerceIn(0,100))},valueRange=0f..100f)
                    CheckOption(local(fa,"Brief vibration when playback starts","لرزش کوتاه هنگام آغاز پخش"),n.adhanVibrate,{n=n.copy(adhanVibrate=it)})
                }
                Text(local(fa,"No playback during an active alarm, silent mode or Do Not Disturb. Android may block background playback; no replay. Maximum 15 minutes.","هنگام زنگ فعال، حالت بی‌صدا یا مزاحم نشو پخش نمی‌شود. اندروید ممکن است پخش پس‌زمینه را مسدود کند؛ پخش مجدد خودکار ندارد. حداکثر ۱۵ دقیقه."),style=MaterialTheme.typography.bodySmall)
            }
            if(!permitted){
                Text(local(fa,"Notifications are disabled. Enable them in Android settings.","اعلان‌ها غیرفعال‌اند؛ در تنظیمات اندروید فعالشان کن."),color=MaterialTheme.colorScheme.error)
                if(Build.VERSION.SDK_INT>=33)NeoOutlinedButton(onClick={permission.launch(Manifest.permission.POST_NOTIFICATIONS)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Allow notifications","اجازه اعلان"))}
                NeoOutlinedButton(onClick={runCatching{c.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,c.packageName))}},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Open notification settings","تنظیمات اعلان گوشی"))}
                TextButton(onClick={permitted=PrayerReminderScheduler.canNotify(c)}){Text(local(fa,"Recheck","بررسی دوباره"))}
            }
            if(!PrayerReminderScheduler.exact(c))Text(local(fa,"Exact alarm access is unavailable: Android may delay reminders.","مجوز زنگ دقیق موجود نیست؛ اندروید ممکن است اعلان را با تأخیر ارسال کند."),style=MaterialTheme.typography.bodySmall)
            SectionHeading(local(fa,"Choose prayer reminders","انتخاب یادآوری‌ها"))
            PrayerEvent.entries.forEach{e->key(e.name){
                val lead=PrayerReminderEdit.before(n,e)
                val exact=PrayerReminderEdit.atTime(n,e)
                val summary=buildList{
                    if(exact)add(local(fa,"At prayer time","در وقت شرعی"))
                    if(lead!=null)add(local(fa,"$lead min before","$lead دقیقه قبل"))
                }.joinToString(" · ").ifBlank{local(fa,"Off","خاموش")}
                CheckOption(PrayerLabels.name(e,fa),exact,{on->n=PrayerReminderEdit.setAtTime(n,e,on)},detail=summary)
                DisclosureSection(local(fa,"Earlier reminder and sound","یادآوری زودتر و صدا"),
                    if(lead!=null)local(fa,"$lead min before","$lead دقیقه قبل")else local(fa,"No earlier reminder","بدون یادآوری زودتر")){
                    CheckOption(local(fa,"Remind me before this time","پیش از این وقت یادآوری کن"),lead!=null,
                        {on->n=PrayerReminderEdit.setBefore(n,e,if(on)10 else null)})
                    if(lead!=null){
                        Text(local(fa,"$lead min before","$lead دقیقه قبل"))
                        Slider(lead.toFloat(),{n=PrayerReminderEdit.setBefore(n,e,it.toInt().coerceIn(1,60))},valueRange=1f..60f)
                    }
                    if(n.minutes(e).isNotEmpty())ir.clockapp.feature.music.ChoiceMenu(n.sounds[e]?:PrayerNoticeSound.DEFAULT,PrayerNoticeSound.entries,{when(it){
                        PrayerNoticeSound.DEFAULT->local(fa,"Default notification","صدای پیش‌فرض")
                        PrayerNoticeSound.SILENT->local(fa,"Silent","بی‌صدا")
                        PrayerNoticeSound.CUSTOM->local(fa,"Custom sound channel","کانال صدای انتخابی")
                    }}){sound->n=n.copy(sounds=n.sounds+(e to sound))}
                }
                HorizontalDivider()
            }}
            Row(verticalAlignment=Alignment.CenterVertically){Text(local(fa,"Allow estimated-time reminders","یادآوری برای اوقات تخمینی"),Modifier.weight(1f));Switch(n.allowEstimated,{n=n.copy(allowEstimated=it)})}
            Text(local(fa,"Estimated times are excluded by default. Delays over 10 minutes are skipped rather than replayed.","اوقات تخمینی پیش‌فرض مستثنا هستند. اعلان با تأخیر بیش از ۱۰ دقیقه ارسال نمی‌شود."),style=MaterialTheme.typography.bodySmall)
            NeoOutlinedButton(onClick={n=PrayerNoticeConfig()},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Disable all","خاموش کردن همه"))}
            if(error)Text(local(fa,"Save failed","ذخیره ناموفق"),color=MaterialTheme.colorScheme.error)
        }
        FormActions(local(fa,"Save reminders","ذخیره یادآوری‌ها"),{
            runCatching{PrayerStore.saveNotices(c,n);PrayerReminderScheduler.reschedule(c)}.onSuccess{onClose()}.onFailure{error=true}
        },local(fa,"Cancel","انصراف"),onClose)
    }
}
@Composable internal fun PrayerWidgetButton(fa:Boolean){
    val c=LocalContext.current
    NeoOutlinedButton(onClick={ir.clockapp.feature.widget.openWidgetManager(c,fa,kind=1)},modifier=Modifier.fillMaxWidth()){Text(local(fa,"My prayer widgets","ویجت‌های اوقات شرعی من"))}
}
