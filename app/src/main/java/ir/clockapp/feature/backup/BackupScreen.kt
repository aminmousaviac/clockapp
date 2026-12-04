package ir.clockapp.feature.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.backup.*
import ir.clockapp.feature.clock.cl
import kotlinx.coroutines.launch

@Composable fun BackupScreen(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    var preview by remember{mutableStateOf<BackupData?>(null)}
    var appearance by remember{mutableStateOf(true)}
    var message by remember{mutableStateOf("")}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null)scope.launch{busy=true;try{BackupManager.export(c,uri);message=cl(fa,"Backup saved","پشتیبان ذخیره شد")}
            catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){message=cl(fa,"Backup failed","پشتیبان‌گیری ناموفق بود")}finally{busy=false}}
    }
    val mediaPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        message=if(granted)cl(fa,"Music access granted","مجوز موسیقی فعال شد")else cl(fa,"Music access denied; imports may skip tracks","مجوز موسیقی رد شد؛ ممکن است آهنگ‌ها وارد نشوند")
    }
    val importFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{busy=true;try{preview=BackupManager.read(c,uri);message=""}
            catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){message=cl(fa,"Invalid, unsupported or oversized backup","فایل پشتیبان نامعتبر، ناسازگار یا بیش از اندازه است")}finally{busy=false}}
    }
    Text(cl(fa,"Backup & restore","پشتیبان‌گیری و بازیابی"),style=MaterialTheme.typography.titleLarge)
    Text(cl(fa,"JSON contains alarm/profile settings, playlist metadata, QR tokens and appearance. It is not encrypted. Keep it private. Audio files, widget instances and history are not included; export history separately in Insights.",
        "فایل JSON شامل تنظیمات زنگ و پروفایل، مشخصات پلی‌لیست، توکن QR و ظاهر است. رمزنگاری نشده؛ خصوصی نگه دار. فایل صوتی، نمونه‌های ویجت و تاریخچه در آن نیستند؛ تاریخچه را جداگانه از آمار خروجی بگیر."))
    Button(enabled=!busy,onClick={export.launch("ClockApp-backup.json")},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Save backup","ذخیره پشتیبان"))}
    OutlinedButton(enabled=!busy,onClick={importFile.launch(arrayOf("application/json","text/plain","application/octet-stream"))},modifier=Modifier.fillMaxWidth()){Text(cl(fa,"Import backup","وارد کردن پشتیبان"))}
    if(!ir.clockapp.engine.music.LocalMusic.allowed(c))TextButton(enabled=!busy,onClick={mediaPermission.launch(ir.clockapp.engine.music.LocalMusic.permission())}){Text(cl(fa,"Allow music access for relinking","مجوز موسیقی برای بازیابی آهنگ‌ها"))}
    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(message.isNotBlank())Text(message)
    preview?.let{d->
        AlertDialog(onDismissRequest={preview=null},title={Text(cl(fa,"Review import","بررسی بازیابی"))},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("${d.alarms.size} "+cl(fa,"alarms","زنگ")+" · ${d.profiles.size} "+cl(fa,"profiles","پروفایل")+" · ${d.playlists.size} "+cl(fa,"playlists","پلی‌لیست")+" · ${d.qr.size} QR")
                Text(cl(fa,"Adds copies without deleting existing data. Imported alarms stay disabled. QR codes must be activated again; audio is matched only to unique local metadata (allow music access first). Missing files are skipped. Repeated import creates copies.",
                    "نسخه‌های جدید بدون حذف داده فعلی اضافه می‌شوند. زنگ‌های واردشده غیرفعال‌اند. QR دوباره فعال شود؛ آهنگ‌ها فقط با تطابق یکتای اطلاعات محلی بازیابی می‌شوند (ابتدا مجوز موسیقی بده). فایل‌های ناموجود رد می‌شوند. ورود دوباره نسخه تکراری می‌سازد."))
                Row{Checkbox(appearance,{appearance=it});Text(cl(fa,"Restore appearance and world clocks","بازیابی ظاهر و ساعت جهانی"),Modifier.padding(top=12.dp))}
            }
        },confirmButton={TextButton(onClick={
            preview=null;busy=true;scope.launch{
                try{
                    val r=BackupManager.restore(c,d,appearance)
                    message=cl(fa,"Imported / failed items: ","تعداد موارد واردشده / ناموفق: ")+
                        "${r.alarms} "+cl(fa,"alarms","زنگ")+", ${r.profiles} "+cl(fa,"profiles","پروفایل")+", ${r.playlists} "+cl(fa,"playlists","پلی‌لیست")+", ${r.qr} QR; "+
                        "${r.missingTracks} "+cl(fa,"unmatched tracks","آهنگ بدون تطابق")+"; ${r.failures} "+cl(fa,"failures","خطا")
                }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){message=cl(fa,"Restore interrupted; some copies may already exist","بازیابی متوقف شد؛ ممکن است برخی نسخه‌ها اضافه شده باشند")}finally{busy=false}
            }
        }){Text(cl(fa,"Import disabled copies","ورود نسخه‌های غیرفعال"))}},dismissButton={TextButton(onClick={preview=null}){Text(cl(fa,"Cancel","انصراف"))}})
    }
}
