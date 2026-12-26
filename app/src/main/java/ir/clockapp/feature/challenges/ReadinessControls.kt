package ir.clockapp.feature.challenges

import ir.clockapp.core.designsystem.*
import android.Manifest
import android.os.Build
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.clockapp.core.permissions.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.music.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun issueText(fa:Boolean,issue:ChallengeIssue)=when(issue){
    ChallengeIssue.MOTION_SENSOR->ct(fa,"Step sensor not available","حسگر قدم‌شمار در دسترس نیست")
    ChallengeIssue.MOTION_PERMISSION->ct(fa,"Motion permission missing","مجوز فعالیت حرکتی داده نشده")
    ChallengeIssue.CAMERA_HARDWARE->ct(fa,"Rear camera unavailable","دوربین پشتی در دسترس نیست")
    ChallengeIssue.CAMERA_PERMISSION->ct(fa,"Camera permission missing","مجوز دوربین داده نشده")
    ChallengeIssue.QR_TARGETS->ct(fa,"Required activated QR codes are missing","کدهای فعال لازم موجود نیستند")
}
@Composable internal fun rememberResumeRevision():Int{
    val owner=LocalLifecycleOwner.current
    var revision by remember{mutableIntStateOf(0)}
    DisposableEffect(owner){
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_RESUME)revision++}
        owner.lifecycle.addObserver(observer)
        onDispose{owner.lifecycle.removeObserver(observer)}
    }
    return revision
}
@Composable internal fun ChallengeReadinessControls(fa:Boolean,cfg:ChallengeConfig){
    if(!cfg.enabled)return
    val c=LocalContext.current
    val revision=rememberResumeRevision()
    var checked by remember{mutableIntStateOf(0)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){checked++}
    val issues=remember(cfg,revision,checked){ChallengeReadiness.read(c,cfg)}
    if(issues.isEmpty()){Text(ct(fa,"Selected challenge requirements are available.","پیش‌نیازهای چالش انتخاب‌شده در دسترس‌اند."),style=MaterialTheme.typography.bodySmall);return}
    issues.forEach{issue->
        Text(issueText(fa,issue),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
        when(issue){
            ChallengeIssue.MOTION_PERMISSION->if(Build.VERSION.SDK_INT>=29)NeoOutlinedButton(onClick={launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION)}){Text(ct(fa,"Allow motion now","دادن مجوز حرکت"))}
            ChallengeIssue.CAMERA_PERMISSION->NeoOutlinedButton(onClick={launcher.launch(Manifest.permission.CAMERA)}){Text(ct(fa,"Allow camera now","دادن مجوز دوربین"))}
            else->Unit
        }
    }
    if(issues.any{it==ChallengeIssue.MOTION_PERMISSION||it==ChallengeIssue.CAMERA_PERMISSION})TextButton(onClick={runCatching{c.startActivity(AlarmHealthCheck.appIntent(c))}}){Text(ct(fa,"Android app permissions","مجوزهای برنامه در اندروید"))}
    TextButton(onClick={checked++}){Text(ct(fa,"Recheck requirements","بررسی دوباره پیش‌نیازها"))}
    val alternative=ir.clockapp.core.preferences.AlarmBehaviorStore.read(c).mathAlternativeEnabled
    Text(if(alternative)ct(fa,"Math replacement is enabled in Alarm behavior. Practice checks the actual device.","جایگزینی ریاضی در رفتار زنگ فعال است. تمرین برای بررسی عملکرد واقعی دستگاه است.")
        else ct(fa,"Math replacement is off. Check the required sensor, camera or codes before relying on this alarm. Emergency stop remains available.","جایگزینی ریاضی خاموش است. پیش از اتکا به زنگ، حسگر، دوربین یا کدهای لازم را بررسی کن. توقف اضطراری در دسترس است."),style=MaterialTheme.typography.bodySmall)
}
internal enum class SoundReadiness{BUILT_IN,CHECKING,AVAILABLE,PARTIAL,MISSING,PERMISSION}
@Composable internal fun AlarmReadinessPanel(fa:Boolean,challenge:ChallengeConfig,check:ChallengeConfig,playlist:String?,checksEnabled:Boolean){
    val c=LocalContext.current
    val revision=rememberResumeRevision()
    var refresh by remember{mutableIntStateOf(0)}
    val musicRevision by MusicStore.revision.collectAsState()
    val health=remember(revision,refresh){AlarmHealthCheck.read(c)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){refresh++}
    val audio by produceState(SoundReadiness.CHECKING,playlist,revision,refresh,musicRevision){
        value=SoundReadiness.CHECKING
        value=withContext(Dispatchers.IO){
            if(playlist==null)SoundReadiness.BUILT_IN
            else if(!LocalMusic.allowed(c))SoundReadiness.PERMISSION
            else{
                val entries=runCatching{MusicStore.playlists(c).firstOrNull{it.id==playlist}?.entries.orEmpty()}.getOrDefault(emptyList())
                // Probe actual readable media without playback or modifying selection cursors.
                val sample=entries.take(100)
                val available=sample.count{e->runCatching{c.contentResolver.openFileDescriptor(Uri.parse(e.track.uri),"r")?.use{true}?:false}.getOrDefault(false)}
                when{available==0&&entries.size>100->SoundReadiness.PARTIAL;available==0->SoundReadiness.MISSING;available<entries.size->SoundReadiness.PARTIAL;else->SoundReadiness.AVAILABLE}
            }
        }
    }
    NeoPanel(Modifier.fillMaxWidth()){
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(ct(fa,"Alarm readiness","آمادگی اجرای زنگ"),style=MaterialTheme.typography.titleMedium)
            if(!health.exact)NeoOutlinedButton(onClick={runCatching{c.startActivity(AlarmHealthCheck.exactIntent(c))}}){Text(ct(fa,"Exact alarm access required","مجوز زنگ دقیق لازم است"))}
            if(!health.notifications)NeoOutlinedButton(onClick={if(Build.VERSION.SDK_INT>=33)permission.launch(Manifest.permission.POST_NOTIFICATIONS)else runCatching{c.startActivity(AlarmHealthCheck.notificationIntent(c))}}){Text(ct(fa,"Enable notifications","فعال‌سازی اعلان"))}
            if(!health.fullscreen)NeoOutlinedButton(onClick={runCatching{c.startActivity(AlarmHealthCheck.fullScreenIntent(c))}}){Text(ct(fa,"Full-screen alarm access","مجوز نمایش تمام‌صفحه"))}
            if(!health.batteryUnrestricted)Text(ct(fa,"Battery restrictions may delay alarms on some devices.","محدودیت باتری ممکن است در برخی گوشی‌ها باعث اختلال شود."),style=MaterialTheme.typography.bodySmall)
            if(health.exact&&health.notifications&&health.fullscreen)Text(ct(fa,"Core alarm permissions ready","مجوزهای اصلی زنگ آماده‌اند"))
            if(challenge.enabled){Text(ct(fa,"Dismissal challenge","چالش قطع زنگ"));ChallengeReadinessControls(fa,challenge)}
            if(checksEnabled&&check.enabled&&check!=challenge){Text(ct(fa,"Wake-check challenge","چالش بررسی بیداری"));ChallengeReadinessControls(fa,check)}
            Text(when(audio){
                SoundReadiness.BUILT_IN->ct(fa,"Default alarm sound","صدای پیش‌فرض زنگ")
                SoundReadiness.CHECKING->ct(fa,"Checking music files…","در حال بررسی فایل‌های موسیقی…")
                SoundReadiness.AVAILABLE->ct(fa,"Selected music is readable","موسیقی انتخابی قابل خواندن است")
                SoundReadiness.PARTIAL->ct(fa,"Some tracks are unavailable or not checked (up to 100 probed)","برخی آهنگ‌ها ناموجود یا بررسی‌نشده‌اند (حداکثر ۱۰۰ فایل بررسی می‌شود)")
                SoundReadiness.MISSING->ct(fa,"Playlist missing, empty or unreadable; fallback sound will be used","پلی‌لیست ناموجود، خالی یا غیرقابل خواندن؛ صدای جایگزین استفاده می‌شود")
                SoundReadiness.PERMISSION->ct(fa,"Music permission missing; fallback sound available","مجوز موسیقی داده نشده؛ صدای جایگزین در دسترس است")
            },style=MaterialTheme.typography.bodySmall)
            if(audio==SoundReadiness.PERMISSION)NeoOutlinedButton(onClick={permission.launch(LocalMusic.permission())}){Text(ct(fa,"Allow music access","مجوز دسترسی موسیقی"))}
            TextButton(onClick={refresh++}){Text(ct(fa,"Recheck alarm readiness","بررسی دوباره آمادگی زنگ"))}
            Text(ct(fa,"Readiness checks do not prove that the phone will ring. Actual alarm and lock-screen testing are still recommended.","بررسی آمادگی تضمین اجرای زنگ نیست؛ آزمون واقعی زنگ و صفحه قفل همچنان لازم است."),style=MaterialTheme.typography.bodySmall)
        }
    }
}
