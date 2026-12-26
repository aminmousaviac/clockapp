package ir.clockapp.feature.music

import ir.clockapp.core.designsystem.*
import android.media.AudioManager
import android.media.RingtoneManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.alarm.AlarmToneFile
import ir.clockapp.engine.music.*
import kotlinx.coroutines.delay

/** Preview uses media output, never the alarm journal, cursor or playback history. */
@Composable internal fun PlaylistAudition(fa:Boolean,p:Playlist,close:()->Unit){
    var index by rememberSaveable{mutableIntStateOf(0)}
    val entry=p.entries.getOrNull(index)?:return
    AlertDialog(onDismissRequest=close,title={Text(p.name)},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(entry.track.title+" · "+entry.track.artist)
            Text("${index+1} / ${p.entries.size}")
            Text(mt(fa,"Preview uses media volume and is limited to 30 seconds; actual alarms use alarm volume.","پخش آزمایشی با بلندی صدای رسانه و حداکثر ۳۰ ثانیه؛ زنگ واقعی از بلندی صدای زنگ استفاده می‌کند."))
            key(entry.track.uri){AudioSample(fa,entry.track,p.rule(entry),100,0)}
            Row{TextButton(enabled=index>0,onClick={index--}){Text(mt(fa,"Previous","قبلی"))};TextButton(enabled=index<p.entries.lastIndex,onClick={index++}){Text(mt(fa,"Next","بعدی"))}}
        }
    },confirmButton={TextButton(onClick=close){Text(mt(fa,"Close","بستن"))}})
}
@Composable internal fun AlarmSoundSample(fa:Boolean,p:Playlist?,builtIn:Boolean,volume:Int,ramp:Int){
    val c=LocalContext.current
    val entry=p?.entries?.firstOrNull()
    val track=remember(entry,builtIn){
        entry?.track?:runCatching{
            val uri=if(!builtIn)RingtoneManager.getActualDefaultRingtoneUri(c,RingtoneManager.TYPE_ALARM)else null
            Track(uri?.toString()?:android.net.Uri.fromFile(AlarmToneFile.file(c)).toString(),"Alarm tone","","","",if(uri==null)2000 else 30000)
        }.getOrNull()
    }
    if(track!=null)key(track.uri,entry?.let{p?.rule(it)}){AudioSample(fa,track,entry?.let{p?.rule(it)}?:ClipRule(),volume,ramp)}
    val system=c.getSystemService(AudioManager::class.java)
    var refresh by remember{mutableIntStateOf(0)}
    val current=remember(refresh){system.getStreamVolume(AudioManager.STREAM_ALARM)}
    val max=remember(refresh){system.getStreamMaxVolume(AudioManager.STREAM_ALARM)}
    Text(mt(fa,"System alarm volume: $current / $max","بلندی صدای زنگ سیستم: $current / $max"),style=MaterialTheme.typography.bodySmall)
    if(current==0)Text(mt(fa,"Alarm stream is muted. Check Android sound settings.","صدای زنگ سیستم صفر است؛ تنظیمات صدای اندروید را بررسی کن."),color=MaterialTheme.colorScheme.error)
    TextButton(onClick={refresh++}){Text(mt(fa,"Recheck volume","بررسی دوباره صدا"))}
    Text(mt(fa,"Sample uses media volume, not actual alarm loudness. No system volume changes.","نمونه با بلندی صدای رسانه پخش می‌شود، نه بلندی واقعی زنگ؛ بلندی صدای سیستم تغییر نمی‌کند."),style=MaterialTheme.typography.bodySmall)
}
@Composable private fun AudioSample(fa:Boolean,track:Track,rule:ClipRule,volume:Int,ramp:Int){
    val c=LocalContext.current;val owner=LocalLifecycleOwner.current
    var player by remember{mutableStateOf<MusicPlayer?>(null)}
    var error by remember{mutableStateOf(false)}
    var ready by remember{mutableStateOf(false)}
    var started by remember{mutableLongStateOf(0)}
    fun stop(){val p=player;player=null;ready=false;runCatching{p?.release()}}
    val stopper=remember{ {stop()} }
    DisposableEffect(owner){
        val obs=LifecycleEventObserver{_,e->if(e==Lifecycle.Event.ON_STOP)stop()}
        owner.lifecycle.addObserver(obs)
        onDispose{owner.lifecycle.removeObserver(obs);MusicPreviewGate.unregister(stopper);stop()}
    }
    LaunchedEffect(player,ready,volume,ramp){
        val p=player?:return@LaunchedEffect
        val beginning=android.os.SystemClock.elapsedRealtime()
        while(player===p){
            val age=android.os.SystemClock.elapsedRealtime()-beginning
            if((!ready&&age>=5000)||android.os.SystemClock.elapsedRealtime()-started>=30000){if(!ready)error=true;stop();break}
            val ratio=if(ramp==0)1f else ((android.os.SystemClock.elapsedRealtime()-started)/(ramp*1000f)).coerceIn(.08f,1f)
            p.volume(volume/100f*ratio);delay(250)
        }
    }
    NeoOutlinedButton(onClick={
        if(player!=null){stop()}else{
            error=false
            if(AlarmEngine.state(c).active.isNotEmpty()){error=true;return@NeoOutlinedButton}
            runCatching{
                val clip=rule.resolve(track.durationMs)
                MusicPreviewGate.register(stopper)
                val p=MusicPlayer(c,false);player=p;started=android.os.SystemClock.elapsedRealtime()
                p.volume(volume/100f*(if(ramp==0)1f else .08f))
                p.play(track,clip,false,onEnd={if(player===p)stop()},onError={if(player===p){error=true;stop()}},onReady={if(player===p)ready=true})
            }.onFailure{error=true;stop()}
        }
    },modifier=Modifier.fillMaxWidth()){Text(if(player!=null)mt(fa,"Stop sample","قطع نمونه")else mt(fa,"Play sample","پخش آزمایشی"))}
    if(error)Text(mt(fa,"Sample unavailable or an alarm is active.","نمونه در دسترس نیست یا زنگ فعال است."),color=MaterialTheme.colorScheme.error)
}
