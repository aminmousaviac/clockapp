package ir.clockapp.feature.backup

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.backup.*
import ir.clockapp.feature.clock.cl
import ir.clockapp.core.designsystem.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class ExportRequest(val options:TransferExportOptions,val password:CharArray?)
private fun sectionName(fa:Boolean,s:LibrarySection)=when(s){
    LibrarySection.PLANS->cl(fa,"Plans, tasks and habits","برنامه‌ها، کارها و عادت‌ها")
    LibrarySection.FOCUS->cl(fa,"Focus sessions and presets","جلسات و الگوهای تمرکز")
    LibrarySection.PROGRESS->cl(fa,"Activity, XP and missions","فعالیت، امتیازها و مأموریت‌ها")
    LibrarySection.TIME_TOOLS->cl(fa,"Timer presets and stopwatch archives","تایمرهای پرکاربرد و سوابق کرنومتر")
}
@Composable fun BackupScreen(fa:Boolean){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var busy by remember{mutableStateOf(false)}
    var preview by remember{mutableStateOf<TransferPackage?>(null)}
    var pendingBytes by remember{mutableStateOf<ByteArray?>(null)}
    var pendingExport by remember{mutableStateOf<ExportRequest?>(null)}
    var passwordMode by remember{mutableStateOf<String?>(null)}
    var includeCore by rememberSaveable{mutableStateOf(true)}
    var includeLibrary by rememberSaveable{mutableStateOf(true)}
    var exportLibraryNames by rememberSaveable{mutableStateOf(LibrarySection.entries.joinToString(","){it.name})}
    val exportSections=exportLibraryNames.split(',').filter{it.isNotBlank()}.map(LibrarySection::valueOf).toSet()
    var includeHistory by rememberSaveable{mutableStateOf(true)}
    var photos by rememberSaveable{mutableStateOf(true)}
    var encrypted by rememberSaveable{mutableStateOf(true)}
    var message by remember{mutableStateOf("")}
    var isError by remember{mutableStateOf(false)}
    var appearance by remember{mutableStateOf(false)}
    var core by remember{mutableStateOf(true)}
    var calendar by remember{mutableStateOf(false)}
    var timeTools by remember{mutableStateOf(false)}
    var behavior by remember{mutableStateOf(false)}
    var prayer by remember{mutableStateOf(false)}
    var notices by remember{mutableStateOf(false)}
    var extras by remember{mutableStateOf(false)}
    var timeMode by remember{mutableStateOf(false)}
    var history by remember{mutableStateOf(false)}
    var librarySections by remember{mutableStateOf(emptySet<LibrarySection>())}
    fun review(value:TransferPackage){
        preview=value
        core=value.core!=null;appearance=false;behavior=false;prayer=false;notices=false
        calendar=value.core?.plannerEvents?.isNotEmpty()==true
        timeTools=value.core?.let{it.timerPresets.isNotEmpty()||it.stopwatchRecords.isNotEmpty()}==true
        librarySections=value.library?.let{RoomTransfer.counts(it).filterValues{n->n>0}.keys.toSet()}.orEmpty()
        history=value.history?.let{HistoryArchive.count(it)>0}==true;extras=value.extras!=null;timeMode=false
        message="";isError=false
    }
    fun error(en:String,per:String){message=cl(fa,en,per);isError=true}
    fun clearBytes(){pendingBytes?.fill(0);pendingBytes=null}
    fun clearExport(){pendingExport?.password?.fill('\u0000');pendingExport=null}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        val request=pendingExport;pendingExport=null
        if(uri==null)request?.password?.fill('\u0000')
        else if(request==null)error("Export request expired. Start again.","درخواست ذخیره از دست رفت؛ دوباره شروع کن.")
        else scope.launch{
            busy=true;message=""
            try{
                BackupManager.exportTransfer(c,uri,request.options,request.password)
                message=cl(fa,"Backup saved. Keep the file and password in safe places.","پشتیبان ذخیره شد؛ فایل و رمز را در جای امن نگه دار.");isError=false
            }catch(e:CancellationException){throw e}
            catch(_:Exception){error("Backup failed. Check free space, source data and the 24 MB portable limit; try excluding photos or history.","پشتیبان‌گیری ناموفق بود. فضای آزاد، اطلاعات اصلی و سقف ۲۴ مگابایت را بررسی کن؛ می‌توانی تصاویر یا تاریخچه را جداگانه ذخیره کنی.")}
            finally{request.password?.fill('\u0000');busy=false}
        }
    }
    fun chooseDestination(password:CharArray?){
        clearExport()
        pendingExport=ExportRequest(TransferExportOptions(includeCore,includeLibrary&&exportSections.isNotEmpty(),includeHistory,photos&&includeCore,exportSections),password)
        export.launch(if(password!=null)"Sepideh-backup.sepideh" else "Sepideh-backup.json")
    }
    val importFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            busy=true;message="";clearBytes()
            try{
                val bytes=BackupManager.readTransferBytes(c,uri)
                if(TransferCrypto.encrypted(bytes)){pendingBytes=bytes;passwordMode="import"}
                else try{review(BackupManager.decodeTransfer(bytes,null))}finally{bytes.fill(0)}
            }catch(e:CancellationException){throw e}
            catch(_:Exception){error("Invalid, unsupported or oversized backup.","فایل پشتیبان نامعتبر، ناسازگار یا بیش از اندازه است.")}
            finally{busy=false}
        }
    }
    val mediaPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        message=if(granted)cl(fa,"Music access granted","مجوز موسیقی فعال شد")else cl(fa,"Music access denied; tracks can be repaired later.","مجوز موسیقی رد شد؛ آهنگ‌ها بعداً قابل جایگزینی‌اند.");isError=false
    }
    BackHandler(enabled=busy){}
    // Secrets never enter rememberSaveable, preferences, logs or the backup payload.
    DisposableEffect(Unit){onDispose{clearBytes();clearExport()}}
    TaskPanel(cl(fa,"Create a backup","ساخت پشتیبان"),cl(fa,"Save your Sepideh data in a file you control.","اطلاعات سپیده را در فایلی که خودت انتخاب می‌کنی ذخیره کن.")){
        CheckOption(cl(fa,"Protect with a password","محافظت با رمز عبور"),encrypted,{encrypted=it},!busy)
        Text(if(encrypted)cl(fa,"Recommended. Forgotten passwords cannot be recovered.","پیشنهادی؛ رمز فراموش‌شده قابل بازیابی نیست.")else cl(fa,"Unencrypted file. QR codes and personal records are readable by anyone with the file.","فایل بدون رمز است؛ هر دارنده فایل می‌تواند کدهای QR و سوابق شخصی را بخواند."),style=MaterialTheme.typography.bodySmall,color=if(encrypted)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
        SettingsGroup(cl(fa,"Choose what to include","انتخاب اطلاعات پشتیبان"),cl(fa,"Full backup by default","پشتیبان کامل به‌صورت پیش‌فرض")){
            CheckOption(cl(fa,"Alarms, settings and extras","زنگ‌ها، تنظیمات و امکانات تکمیلی"),includeCore,{includeCore=it},!busy)
            CheckOption(cl(fa,"Planner, focus, progress and time tools","برنامه‌ریز، تمرکز، پیشرفت و ابزارهای زمان"),includeLibrary,{includeLibrary=it},!busy)
            if(includeLibrary)SettingsGroup(cl(fa,"Library sections","بخش‌های کتابخانه")){
                TextButton(enabled=!busy,onClick={exportLibraryNames=LibrarySection.entries.joinToString(","){it.name}}){Text(cl(fa,"Select all sections","انتخاب همه بخش‌ها"))}
                LibrarySection.entries.forEach{section->CheckOption(sectionName(fa,section),section in exportSections,{on->
                    exportLibraryNames=(if(on)exportSections+section else exportSections-section).joinToString(","){it.name}
                },!busy)}
            }
            CheckOption(cl(fa,"Wake-up and other recorded history","تاریخچه بیدارباش و رویدادهای ثبت‌شده"),includeHistory,{includeHistory=it},!busy)
            if(includeCore)CheckOption(cl(fa,"Include alarm background photos","تصاویر پس‌زمینه زنگ"),photos,{photos=it},!busy)
            Text(cl(fa,"Portable file limit: 24 MB. Large libraries can be exported separately; data are never silently truncated.","سقف فایل قابل انتقال ۲۴ مگابایت است. برای داده‌های حجیم، بخش‌ها را جدا ذخیره کن؛ اطلاعات بی‌صدا حذف نمی‌شوند."),style=MaterialTheme.typography.bodySmall)
        }
        NeoButton(enabled=!busy&&(includeCore||includeLibrary&&exportSections.isNotEmpty()||includeHistory),onClick={if(encrypted)passwordMode="export" else chooseDestination(null)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(cl(fa,"Save backup","ذخیره پشتیبان"))}
    }
    HorizontalDivider()
    TaskPanel(cl(fa,"Restore from a file","بازیابی از فایل"),cl(fa,"Review the contents first, then choose what to restore.","ابتدا محتوای فایل را ببین و سپس بخش‌های موردنظر را انتخاب کن.")){
        NeoOutlinedButton(enabled=!busy,onClick={importFile.launch(arrayOf("application/json","text/plain","application/octet-stream"))},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(cl(fa,"Choose backup file","انتخاب فایل پشتیبان"))}
        Text(cl(fa,"Older Sepideh JSON backups are supported.","پشتیبان‌های JSON نسخه‌های قبلی سپیده نیز پشتیبانی می‌شوند."),style=MaterialTheme.typography.bodySmall)
    }
    if(!ir.clockapp.engine.music.LocalMusic.allowed(c))TextButton(enabled=!busy,onClick={mediaPermission.launch(ir.clockapp.engine.music.LocalMusic.permission())}){Text(cl(fa,"Allow music access for relinking","مجوز موسیقی برای بازیابی آهنگ‌ها"))}
    SettingsGroup(cl(fa,"What is included?","چه چیزهایی ذخیره می‌شوند؟")){
        Text(cl(fa,"Settings, alarms, playlists and QR, appearance, widget templates, calendar, tasks, habits, focus history, time tool archives, progress, countdowns and retained wake history.","تنظیمات، زنگ‌ها، پلی‌لیست و QR، ظاهر، الگوی ویجت، تقویم، کارها، عادت‌ها، تاریخچه تمرکز، آرشیو ابزارهای زمان، پیشرفت، شمارش معکوس و تاریخچه موجود بیدارباش."),style=MaterialTheme.typography.bodySmall)
        Text(cl(fa,"Audio files, active alarm/timer/focus sessions and launcher placement are not transferred. Select audio again on the new device; imported alarms and new reminders stay disabled.","فایل صوتی، جلسه فعال زنگ/تایمر/تمرکز و جای ویجت روی لانچر منتقل نمی‌شوند. در گوشی جدید صوت را دوباره انتخاب کن؛ زنگ‌ها و یادآوری‌های تازه واردشده غیرفعال می‌مانند."),style=MaterialTheme.typography.bodySmall)
    }
    if(busy){LinearProgressIndicator(Modifier.fillMaxWidth());Text(cl(fa,"Working… do not close this screen.","در حال انجام عملیات؛ این صفحه را نبند."))}
    if(message.isNotBlank())Text(displayNumbers(message,fa),color=if(isError)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    passwordMode?.let{mode->
        key(mode){
            BackupPasswordDialog(fa,mode=="export",onCancel={passwordMode=null;clearBytes()},onSubmit={password->
                passwordMode=null
                if(mode=="export")chooseDestination(password)
                else{
                    val bytes=pendingBytes
                    if(bytes==null){password.fill('\u0000');error("Choose the file again.","فایل را دوباره انتخاب کن.")}
                    else scope.launch{
                        busy=true;message=""
                        try{review(BackupManager.decodeTransfer(bytes,password));clearBytes()}
                        catch(e:CancellationException){throw e}
                        catch(_:Exception){error("Wrong password or damaged file. No data was changed.","رمز اشتباه است یا فایل آسیب دیده؛ داده‌ای تغییر نکرد.");passwordMode="import"}
                        finally{password.fill('\u0000');busy=false}
                    }
                }
            })
        }
    }
    preview?.let{d->
        val old=d.core
        val counts=d.library?.let(RoomTransfer::counts).orEmpty()
        val selected=core||appearance||behavior||prayer||calendar||timeTools||extras||history||librarySections.isNotEmpty()
        var confirm by remember{mutableStateOf(false)}
        FullPage(cl(fa,"Review and restore","بررسی و بازیابی"),fa,{preview=null}){
            ScrollActionPage(Modifier.weight(1f),actions={
                FormActions(cl(fa,"Review selection","بازبینی انتخاب"),{confirm=true},cl(fa,"Cancel","انصراف"),{preview=null},enabled=selected,busy=busy)
            }){
                Text(cl(fa,"Existing library records are kept. Identical records are skipped; conflicting IDs stop the selected library import. Imported alarms stay disabled.","سوابق فعلی حفظ می‌شوند. داده‌های یکسان دوباره وارد نمی‌شوند؛ شناسه‌های متعارض بازیابی کتابخانه را متوقف می‌کنند. زنگ‌های واردشده غیرفعال می‌مانند."),style=MaterialTheme.typography.bodySmall)
                if(isError&&message.isNotBlank())Text(displayNumbers(message,fa),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
                if(old!=null){
                    CheckOption(cl(fa,"Alarms, music and challenges","زنگ‌ها، موسیقی و چالش‌ها"),core,{core=it},
                        detail="${old.alarms.size} "+cl(fa,"alarms","زنگ")+" · ${old.profiles.size} "+cl(fa,"profiles","پروفایل")+" · ${old.playlists.size} "+cl(fa,"playlists","پلی‌لیست")+" · ${old.qr.size} QR")
                    if(old.plannerEvents.isNotEmpty())CheckOption(cl(fa,"Personal events","رویدادهای شخصی"),calendar,{calendar=it},detail=old.plannerEvents.size.toString())
                    if(old.timerPresets.isNotEmpty()||old.stopwatchRecords.isNotEmpty())CheckOption(sectionName(fa,LibrarySection.TIME_TOOLS),timeTools,{timeTools=it})
                    CheckOption(cl(fa,"Appearance, themes and world clocks","ظاهر، پوسته و ساعت جهانی"),appearance,{appearance=it},detail=cl(fa,"Updates selected settings","تنظیمات منتخب را تغییر می‌دهد"))
                    SettingsGroup(cl(fa,"Other settings","سایر تنظیمات"),cl(fa,"Optional; keep existing settings by default","اختیاری؛ پیش‌فرض حفظ تنظیمات فعلی")){
                        if(old.alarmBehavior!=null)CheckOption(cl(fa,"Alarm behavior","رفتار زنگ"),behavior,{behavior=it})
                        if(old.prayer!=null||old.prayerNotices!=null)CheckOption(cl(fa,"Prayer city and calculation","شهر و محاسبه اوقات شرعی"),prayer,{prayer=it;if(!it)notices=false})
                        if(prayer)Text(cl(fa,"Changing prayer city recalculates existing reminders.","تغییر شهر، زمان یادآوری‌های فعلی را دوباره محاسبه می‌کند."),style=MaterialTheme.typography.bodySmall)
                        if(old.prayerNotices!=null&&prayer)CheckOption(cl(fa,"Explicitly activate imported prayer notifications","فعال‌سازی صریح اعلان‌های مذهبی واردشده"),notices,{notices=it})
                    }
                }
                counts.filterValues{it>0}.forEach{(section,count)->
                    CheckOption(sectionName(fa,section),section in librarySections,{on->librarySections=if(on)librarySections+section else librarySections-section},detail="$count "+cl(fa,"stored records","رکورد ذخیره‌شده"))
                }
                if(LibrarySection.FOCUS in librarySections&&LibrarySection.PLANS !in librarySections&&counts.getOrDefault(LibrarySection.PLANS,0)>0)
                    Text(cl(fa,"Select Plans as well to retain linked tasks and habits on a new phone.","برای حفظ ارتباط با کارها و عادت‌ها در گوشی جدید، برنامه‌ها را هم انتخاب کن."),style=MaterialTheme.typography.bodySmall)
                if(LibrarySection.PROGRESS in librarySections)Text(cl(fa,"A mission tied to an unavailable alarm or habit can be reselected in Missions. Historical periods stay unchanged.","اگر مأموریت به زنگ یا عادت ناموجود متصل باشد، آن را در مأموریت‌ها دوباره انتخاب کن؛ دوره‌های گذشته تغییر نمی‌کنند."),style=MaterialTheme.typography.bodySmall)
                if(d.history!=null)CheckOption(cl(fa,"Recorded wake history","تاریخچه ثبت‌شده بیدارباش"),history,{history=it},detail="${HistoryArchive.count(d.history)} "+cl(fa,"records","رکورد"))
                if(d.extras!=null){
                    CheckOption(cl(fa,"Countdowns, bedtime and Today settings","شمارش معکوس، خواب و تنظیمات امروز"),extras,{extras=it;if(!it)timeMode=false})
                    if(extras&&d.extras.timeMode!=null)CheckOption(cl(fa,"Apply source time-zone correction","اعمال اصلاح ساعت گوشی مبدأ"),timeMode,{timeMode=it},detail=cl(fa,"May reschedule existing alarms","ممکن است زمان زنگ‌های موجود را تغییر دهد"))
                }
                Text(cl(fa,"QR targets need reactivation; local audio must be relinked. If a legacy restore was interrupted, do not repeat it blindly.","QR نیازمند فعال‌سازی مجدد و صوت محلی نیازمند اتصال دوباره است. اگر بازیابی قدیمی نیمه‌کاره ماند، بی‌بررسی آن را تکرار نکن."),style=MaterialTheme.typography.bodySmall)
            }
        }
        if(confirm)AlertDialog(onDismissRequest={confirm=false},
            title={Text(cl(fa,"Restore selected sections?","بخش‌های انتخاب‌شده بازیابی شوند؟"))},
            text={Text(cl(fa,"Changes can remain if a later section fails. Imported alarms stay disabled.","اگر بخشی ناموفق باشد، تغییرات قبلی ممکن است باقی بماند. زنگ‌های واردشده غیرفعال می‌مانند."))},
            confirmButton={TextButton(enabled=selected&&!busy,onClick={
            confirm=false
            preview=null;busy=true;message=""
            scope.launch{
                val results=mutableListOf<String>();var failed=false
                try{
                    // Library is committed first: conflicts cannot leave new alarm copies behind.
                    if(d.library!=null&&librarySections.isNotEmpty()){
                        val r=BackupManager.restoreLibrary(c,d.library,librarySections)
                        results+=cl(fa,"Library: ${r.inserted} added, ${r.unchanged} unchanged","کتابخانه: ${r.inserted} اضافه، ${r.unchanged} بدون تغییر")
                    }
                    if(d.history!=null&&history)try{
                        val n=BackupManager.restoreHistory(c,d.history)
                        results+=cl(fa,"History: $n added","تاریخچه: $n رکورد اضافه")
                    }catch(e:CancellationException){throw e}catch(_:Exception){failed=true;results+=cl(fa,"History not restored","تاریخچه بازیابی نشد")}
                    if(d.extras!=null&&extras)try{
                        val n=BackupManager.restoreExtras(c,d.extras,timeMode)
                        results+=cl(fa,"Extras: $n countdowns added","امکانات تکمیلی: $n شمارش اضافه")
                    }catch(e:CancellationException){throw e}catch(_:Exception){failed=true;results+=cl(fa,"Extras incomplete","بازیابی امکانات تکمیلی ناقص")}
                    if(old!=null&&(core||appearance||behavior||prayer||calendar||timeTools)){
                        val r=BackupManager.restore(c,old,appearance,behavior,prayer,notices,calendar,timeTools,core)
                        results+=cl(fa,"Alarms: ${r.alarms}; profiles: ${r.profiles}; playlists: ${r.playlists}; QR: ${r.qr}","زنگ: ${r.alarms}؛ پروفایل: ${r.profiles}؛ پلی‌لیست: ${r.playlists}؛ QR: ${r.qr}")
                        if(r.corePreviouslyImported)results+=cl(fa,"Same alarm group already attempted; no duplicate copies made.","گروه یکسان زنگ‌ها قبلاً وارد شده یا تلاش شده؛ نسخه تکراری ساخته نشد.")
                        if(r.coreNeedsReview){failed=true;results+=cl(fa,"Earlier partial restore needs review.","بازیابی ناقص قبلی نیاز به بررسی دارد.")}
                        if(r.missingTracks>0)results+=cl(fa,"${r.missingTracks} tracks need relinking","${r.missingTracks} آهنگ نیازمند اتصال مجدد")
                        if(r.missingImages>0)results+=cl(fa,"${r.missingImages} missing images","${r.missingImages} تصویر ناموجود")
                        if(r.failures>0){failed=true;results+=cl(fa,"${r.failures} items or sections failed","${r.failures} مورد یا بخش ناموفق")}
                    }
                    message=(if(failed)cl(fa,"Restore partially completed","بازیابی به‌صورت جزئی انجام شد")else cl(fa,"Restore completed","بازیابی انجام شد"))+"\n"+results.joinToString("\n")
                    isError=failed
                }catch(e:CancellationException){throw e}
                catch(_:LibraryConflict){error("Conflicting library records. Library rolled back; existing data kept. Select other sections or use a clean destination.","سوابق متعارض در کتابخانه؛ تغییرات کتابخانه برگشت و داده‌های فعلی حفظ شد. بخش‌های دیگر را انتخاب کن یا از مقصد خالی استفاده کن.");preview=d}
                catch(_:Exception){error("Restore interrupted. Review existing data; some completed sections may remain.","بازیابی متوقف شد. داده‌های فعلی را بررسی کن؛ ممکن است بعضی بخش‌ها قبلاً وارد شده باشند.");if(results.isNotEmpty())message+="\n"+results.joinToString("\n")}
                finally{busy=false}
            }
        }){Text(cl(fa,"Restore selected","بازیابی انتخابی"))}},dismissButton={TextButton(onClick={confirm=false}){Text(cl(fa,"Cancel","انصراف"))}})
    }
}
@Composable private fun BackupPasswordDialog(fa:Boolean,creating:Boolean,onCancel:()->Unit,onSubmit:(CharArray)->Unit){
    var password by remember{mutableStateOf("")}
    var repeat by remember{mutableStateOf("")}
    var visible by remember{mutableStateOf(false)}
    val valid=password.length in 8..128&&(!creating||password==repeat)
    AlertDialog(onDismissRequest=onCancel,title={Text(if(creating)cl(fa,"Protect your backup","رمزگذاری پشتیبان")else cl(fa,"Unlock backup","بازکردن پشتیبان"))},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(if(creating)cl(fa,"Use at least 8 characters. Keep this password separately; Sepideh cannot recover it.","حداقل ۸ نویسه وارد کن. رمز را جداگانه نگه دار؛ سپیده نمی‌تواند آن را بازیابی کند.")else cl(fa,"Enter the password used when creating the backup.","رمزی را وارد کن که هنگام ساخت پشتیبان تعیین کرده‌ای."))
            val transform=if(visible)VisualTransformation.None else PasswordVisualTransformation()
            OutlinedTextField(password,{password=it.take(128)},singleLine=true,label={Text(cl(fa,"Password","رمز عبور"))},visualTransformation=transform,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),modifier=Modifier.fillMaxWidth())
            if(creating)OutlinedTextField(repeat,{repeat=it.take(128)},singleLine=true,label={Text(cl(fa,"Confirm password","تکرار رمز"))},visualTransformation=transform,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),modifier=Modifier.fillMaxWidth())
            CheckOption(cl(fa,"Show password","نمایش رمز"),visible,{visible=it})
        }
    },confirmButton={TextButton(enabled=valid,onClick={val chars=password.toCharArray();password="";repeat="";onSubmit(chars)}){Text(if(creating)cl(fa,"Continue","ادامه")else cl(fa,"Unlock","بازکردن"))}},dismissButton={TextButton(onClick={password="";repeat="";onCancel()}){Text(cl(fa,"Cancel","انصراف"))}})
}
