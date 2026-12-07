package ir.clockapp.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.backup.*
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.DisclosureSection
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch

@Composable fun BackupScreen(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    var preview by remember{mutableStateOf<BackupData?>(null)}
    var appearance by remember{mutableStateOf(false)}
    var core by remember{mutableStateOf(true)}
    var calendar by remember{mutableStateOf(false)}
    var timeTools by remember{mutableStateOf(false)}
    var behavior by remember{mutableStateOf(false)}
    var prayer by remember{mutableStateOf(false)}
    var notices by remember{mutableStateOf(false)}
    var photos by rememberSaveable{mutableStateOf(true)}
    var message by remember{mutableStateOf("")}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null)scope.launch{busy=true;try{BackupManager.export(c,uri,photos);message=cl(fa,"Backup saved","پشتیبان ذخیره شد")}
            catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){message=cl(fa,"Backup failed. Check photo size/files (10 MB limit) and widget template count (60 portable snapshots).","پشتیبان‌گیری ناموفق بود. حجم و وجود تصاویر (حد ۱۰ مگابایت) و تعداد الگوهای ویجت (حد ۶۰ نمونه قابل بازیابی) را بررسی کن.")}finally{busy=false}}
    }
    val mediaPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        message=if(granted)cl(fa,"Music access granted","مجوز موسیقی فعال شد")else cl(fa,"Music access denied; unmatched tracks remain repairable","مجوز موسیقی رد شد؛ آهنگ‌های بدون تطابق بعداً قابل جایگزینی‌اند")
    }
    val importFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{busy=true;try{preview=BackupManager.read(c,uri);appearance=false;core=true;behavior=false;prayer=false;notices=false;calendar=false;timeTools=false;message=""}
            catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){message=cl(fa,"Invalid, unsupported or oversized backup","فایل پشتیبان نامعتبر، ناسازگار یا بیش از اندازه است")}finally{busy=false}}
    }
    androidx.activity.compose.BackHandler(enabled=busy){}
    Text(cl(fa,"Create a backup","ساخت فایل پشتیبان"),style=MaterialTheme.typography.titleMedium)
    Text(cl(fa,"The file contains private settings and QR codes. It is not encrypted.","فایل شامل تنظیمات شخصی و کدهای QR است و رمزنگاری نشده؛ آن را خصوصی نگه دار."),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurface)
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Checkbox(photos,{photos=it},enabled=!busy);Text(cl(fa,"Include alarm background photos","همراه تصاویر پس‌زمینه زنگ"))}
    Button(enabled=!busy,onClick={export.launch("Sepideh-backup.json")},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Save backup","ذخیره پشتیبان"))}
    HorizontalDivider()
    Text(cl(fa,"Restore from a file","بازیابی از فایل"),style=MaterialTheme.typography.titleMedium)
    Text(cl(fa,"Review the file and choose what to restore before applying changes.","پیش از بازیابی می‌توانی بخش‌های موردنظر را انتخاب کنی."),style=MaterialTheme.typography.bodySmall)
    OutlinedButton(enabled=!busy,onClick={importFile.launch(arrayOf("application/json","text/plain","application/octet-stream"))},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Choose backup file","انتخاب فایل پشتیبان"))}
    if(!ir.clockapp.engine.music.LocalMusic.allowed(c))TextButton(enabled=!busy,onClick={mediaPermission.launch(ir.clockapp.engine.music.LocalMusic.permission())}){Text(cl(fa,"Allow music access for relinking","مجوز موسیقی برای بازیابی آهنگ‌ها"))}
    DisclosureSection(cl(fa,"What is included?","چه اطلاعاتی ذخیره می‌شود؟")){
        Text(cl(fa,"Settings, alarms, playlists, challenges, QR codes, personal events, stopwatch archives and appearance. Widget styles can be applied manually after restore.","تنظیمات، زنگ‌ها، پلی‌لیست‌ها، چالش‌ها، QR، رویدادهای شخصی، آرشیو کرنومتر و ظاهر. الگوهای ویجت پس از بازیابی به‌صورت دستی قابل اعمال‌اند."),style=MaterialTheme.typography.bodySmall)
        Text(cl(fa,"Audio files and wake history are not included. Export wake history from Wake-up history.","فایل صوتی و تاریخچه بیدارباش ذخیره نمی‌شوند. خروجی تاریخچه از بخش تاریخچه بیدارباش قابل دریافت است."),style=MaterialTheme.typography.bodySmall)
    }
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
    preview?.let{d->
        AlertDialog(onDismissRequest={preview=null},title={Text(cl(fa,"Review import","بررسی بازیابی"))},text={
            Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("${d.alarms.size} "+cl(fa,"alarms","زنگ")+" · ${d.profiles.size} "+cl(fa,"profiles","پروفایل")+" · ${d.playlists.size} "+cl(fa,"playlists","پلی‌لیست")+" · ${d.qr.size} QR")
                Text("${d.challengePlaylists.size} "+cl(fa,"challenge playlists","پلی‌لیست چالش"))
                if(d.timerPresets.isNotEmpty()||d.stopwatchRecords.isNotEmpty())Row{Checkbox(timeTools,{timeTools=it});Text(cl(fa,"Import timer presets and stopwatch archives","بازیابی تایمرهای پرکاربرد و سوابق کرنومتر"),Modifier.padding(top=12.dp))}
                if(d.plannerEvents.isNotEmpty())Row{Checkbox(calendar,{calendar=it});Text(cl(fa,"Import personal events with reminders disabled","بازیابی رویدادهای شخصی با یادآوری غیرفعال")+" · "+d.plannerEvents.size,Modifier.padding(top=12.dp))}
                if(d.namedWidgetTemplates.isNotEmpty())Text("${d.namedWidgetTemplates.size} "+cl(fa,"portable widget templates","الگوی قابل بازیابی ویجت"))
                Row{Checkbox(core,{core=it});Text(cl(fa,"Import alarms, profiles, music and challenges as disabled copies","ورود زنگ‌ها، پروفایل‌ها، موسیقی و چالش‌ها به شکل نسخه‌های غیرفعال"),Modifier.padding(top=12.dp))}
                Text(cl(fa,"Adds copies without deleting existing data. Imported alarms stay disabled. QR codes must be activated again; audio is matched only to unique local metadata (allow music access first). Unmatched tracks retain metadata and can be repaired in playlist maintenance. Repeated import creates copies.",
                    "نسخه‌های جدید بدون حذف داده فعلی اضافه می‌شوند. زنگ‌های واردشده غیرفعال‌اند. QR دوباره فعال شود؛ آهنگ‌ها فقط با تطابق یکتای اطلاعات محلی بازیابی می‌شوند (ابتدا مجوز موسیقی بده). اطلاعات آهنگ‌های بدون تطابق حفظ می‌شود و در نگهداری پلی‌لیست قابل اصلاح است. ورود دوباره نسخه تکراری می‌سازد."))
                Row{Checkbox(appearance,{appearance=it});Text(cl(fa,"Restore themes, alarm appearance, widget styles and world clocks","بازیابی تم، ظاهر زنگ، ظاهر ویجت و ساعت جهانی"),Modifier.padding(top=12.dp))}
                if(d.alarmBehavior!=null)Row{Checkbox(behavior,{behavior=it});Text(cl(fa,"Restore alarm behavior (volume keys, quiet QR, lock screen)","بازیابی رفتار زنگ (ولوم، سکوت QR، صفحه قفل)"),Modifier.padding(top=12.dp))}
                if(d.prayer!=null||d.prayerNotices!=null)Row{Checkbox(prayer,{prayer=it;if(!it)notices=false});Text(cl(fa,"Restore prayer city and calculation settings","بازیابی شهر و روش محاسبه اوقات شرعی"),Modifier.padding(top=12.dp))}
                if(prayer)Text(cl(fa,"Changing the prayer city recalculates existing prayer reminders, even if the notification rules are not imported.","تغییر شهر اوقات شرعی، زمان اعلان‌های مذهبی موجود را هم تغییر می‌دهد؛ حتی اگر قواعد اعلان بازیابی نشوند."),style=MaterialTheme.typography.bodySmall)
                if(d.prayerNotices!=null&&prayer)Row{Checkbox(notices,{notices=it});Text(cl(fa,"Replace and activate saved prayer notifications","جایگزینی و فعال‌سازی اعلان‌های مذهبی ذخیره‌شده"),Modifier.padding(top=12.dp))}
            }
        },confirmButton={TextButton(enabled=core||appearance||behavior||prayer||calendar||timeTools,onClick={
            preview=null;busy=true;scope.launch{
                try{
                    val r=BackupManager.restore(c,d,appearance,behavior,prayer,notices,calendar,timeTools,core)
                    message=cl(fa,"Imported / failed items: ","تعداد موارد واردشده / ناموفق: ")+
                        "${r.alarms} "+cl(fa,"alarms","زنگ")+", ${r.profiles} "+cl(fa,"profiles","پروفایل")+", ${r.playlists} "+cl(fa,"playlists","پلی‌لیست")+", ${r.qr} QR; "+
                        "${r.challengePlaylists} "+cl(fa,"challenge playlists","پلی‌لیست چالش")+"; "+
                        "${r.missingTracks} "+cl(fa,"unmatched tracks","آهنگ بدون تطابق")+"; ${r.failures} "+cl(fa,"failures","خطا")+(if(r.failedSections.isNotEmpty())" · "+r.failedSections.joinToString(", ")else "")+" · "+r.missingImages+" "+cl(fa,"missing images","تصویر ناموجود")
                }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){message=cl(fa,"Restore interrupted; some copies may already exist","بازیابی متوقف شد؛ ممکن است برخی نسخه‌ها اضافه شده باشند")}finally{busy=false}
            }
        }){Text(cl(fa,"Restore selected sections","بازیابی بخش‌های انتخاب‌شده"))}},dismissButton={TextButton(onClick={preview=null}){Text(cl(fa,"Cancel","انصراف"))}})
    }
}
