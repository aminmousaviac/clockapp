package ir.clockapp.feature.alarms

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import android.content.Context
import android.content.ContextWrapper
import ir.clockapp.core.designsystem.local
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.alarm.AlarmToneFile
import ir.clockapp.engine.music.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.MusicDraftModel
import ir.clockapp.feature.music.MusicScreen
import kotlinx.coroutines.delay
import java.util.UUID

/** Preview has no alarm side effects; real alarms and leaving the UI always stop it. */
@Composable internal fun AlarmSoundCard(fa:Boolean,alarmId:String,playlistId:String?,builtIn:Boolean,lists:List<Playlist>,onChange:(String?,Boolean)->Unit){
    val c=LocalContext.current
    val current=lists.firstOrNull{it.id==playlistId}
    var open by rememberSaveable(alarmId){mutableStateOf(false)}
    var playing by remember{mutableStateOf(false)}
    var failed by remember{mutableStateOf(false)}
    var music by remember{mutableStateOf<MusicPlayer?>(null)}
    var tone by remember{mutableStateOf<MediaPlayer?>(null)}
    val rev by AlarmEngine.revision.collectAsState()
    val alarmActive=remember(rev){AlarmEngine.state(c).active.isNotEmpty()}
    fun stop(){
        val m=music;music=null;val t=tone;tone=null;playing=false
        runCatching{m?.release()};runCatching{t?.release()}
    }
    val stopper:()->Unit=remember{{stop()}}
    DisposableEffect(Unit){onDispose{MusicPreviewGate.unregister(stopper);stop()}}
    LaunchedEffect(alarmActive,playlistId,builtIn){stop()}
    LaunchedEffect(playing){if(playing){delay(15_000);stop()}}
    fun preview(){
        if(playing){stop();return}
        if(alarmActive)return
        failed=false
        MusicPreviewGate.register(stopper)
        playing=true
        runCatching{
            val entry=current?.entries?.firstOrNull()
            if(entry!=null){
                val p=MusicPlayer(c,false);music=p
                p.play(entry.track,current.rule(entry).resolve(entry.track.durationMs),false,onEnd={stop()},onError={failed=true;stop()})
            }else{
                val p=MediaPlayer();tone=p
                p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                val uri=if(!builtIn)RingtoneManager.getActualDefaultRingtoneUri(c,RingtoneManager.TYPE_ALARM)else null
                if(uri!=null)p.setDataSource(c,uri)else p.setDataSource(AlarmToneFile.file(c).absolutePath)
                p.setOnPreparedListener{if(tone===it&&playing)it.start()}
                p.setOnCompletionListener{stop()}
                p.setOnErrorListener{_,_,_->failed=true;stop();true}
                p.prepareAsync()
            }
        }.onFailure{failed=true;stop()}
    }
    ElevatedCard(Modifier.fillMaxWidth()){
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(local(fa,"Alarm sound","صدای بیدارباش"),style=MaterialTheme.typography.titleMedium)
            Text(current?.name?:if(playlistId!=null)local(fa,"Missing playlist · fallback sound","پلی‌لیست ناموجود · صدای پشتیبان")else if(builtIn)local(fa,"Sepideh tone","صدای داخلی سپیده")else local(fa,"System alarm tone","صدای زنگ سیستم"),style=MaterialTheme.typography.bodyLarge)
            if(current!=null)Text(local(fa,"${current.entries.size} tracks","${current.entries.size} آهنگ"),style=MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Button(onClick={stop();open=true},modifier=Modifier.weight(1f).heightIn(min=48.dp)){Text(local(fa,"Choose sound","انتخاب صدا"))}
                OutlinedButton(onClick={preview()},enabled=!alarmActive,modifier=Modifier.weight(1f).heightIn(min=48.dp)){Text(if(playing)local(fa,"Stop","توقف")else local(fa,"Preview","پیش‌نمایش"))}
            }
            if(failed)Text(local(fa,"Unable to preview this sound.","پیش‌نمایش صدا ناموفق بود."),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
        }
    }
    if(open)AlarmSoundPicker(fa,alarmId,playlistId,builtIn,lists,onClose={open=false},onChoose={id,internal->onChange(id,internal);open=false})
}
@Composable private fun AlarmSoundPicker(fa:Boolean,alarmId:String,playlistId:String?,builtIn:Boolean,lists:List<Playlist>,onClose:()->Unit,onChoose:(String?,Boolean)->Unit){
    val context=LocalContext.current
    val owner=remember(context){findSoundOwner(context)}
    val vm=remember(owner,alarmId){ViewModelProvider(owner).get("alarm-sound-$alarmId",MusicDraftModel::class.java)}
    var page by rememberSaveable(alarmId){mutableStateOf("sources")}
    var discard by remember{mutableStateOf(false)}
    fun back(){
        MusicPreviewGate.stop()
        if(page=="sources")onClose()
        else if(vm.dirty)discard=true
        else{vm.close();page="sources"}
    }
    fun begin(single:Boolean){
        vm.open(Playlist(UUID.randomUUID().toString(),local(fa,if(single)"Alarm song"else"New playlist",if(single)"آهنگ بیدارباش"else"پلی‌لیست جدید"),emptyList()),true)
        page=if(single)"song"else"playlist"
    }
    ChallengeFullPage(local(fa,"Choose alarm sound","انتخاب صدای بیدارباش"),fa,::back,showHeader=page=="sources"){
        if(page=="sources"){
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=32.dp)){
                item{
                    SoundChoice(local(fa,"System alarm","صدای سیستم"),local(fa,"Use the phone's default alarm sound","صدای پیش‌فرض زنگ گوشی"),playlistId==null&&!builtIn){onChoose(null,false)}
                }
                item{
                    SoundChoice(local(fa,"Sepideh tone","صدای داخلی سپیده"),local(fa,"Built-in sound, works offline","صدای داخلی و آفلاین"),playlistId==null&&builtIn){onChoose(null,true)}
                }
                item{Button(onClick={begin(true)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Choose one song","انتخاب یک آهنگ از گوشی"))}}
                item{OutlinedButton(onClick={begin(false)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(local(fa,"Create playlist","ساخت پلی‌لیست جدید"))}}
                item{Text(local(fa,"Saved playlists","پلی‌لیست‌های ذخیره‌شده"),style=MaterialTheme.typography.titleMedium)}
                items(lists,key={it.id}){p->SoundChoice(p.name,local(fa,"${p.entries.size} tracks","${p.entries.size} آهنگ"),p.id==playlistId){onChoose(p.id,builtIn)}}
                if(lists.isEmpty())item{Text(local(fa,"No playlists yet.","هنوز پلی‌لیستی ساخته نشده است."))}
                item{Text(local(fa,"New songs and playlists are saved in your music library; the alarm changes only when you save it.","آهنگ یا پلی‌لیست جدید در کتابخانه موسیقی ذخیره می‌شود؛ اتصال آن به زنگ با ذخیره زنگ نهایی می‌شود."),style=MaterialTheme.typography.bodySmall)}
            }
        }else if(vm.editing){
            MusicScreen(fa,vm,onSaved={p->onChoose(p.id,builtIn)},singleTrack=page=="song")
        }else{
            LaunchedEffect(Unit){page="sources"}
        }
    }
    if(discard)AlertDialog(onDismissRequest={discard=false},title={Text(local(fa,"Discard music draft?","پیش‌نویس موسیقی حذف شود؟"))},
        confirmButton={TextButton(onClick={discard=false;MusicPreviewGate.stop();vm.close();page="sources"}){Text(local(fa,"Discard","حذف پیش‌نویس"))}},
        dismissButton={TextButton(onClick={discard=false}){Text(local(fa,"Keep editing","ادامه ویرایش"))}})
}
@Composable private fun SoundChoice(title:String,hint:String,selected:Boolean,onClick:()->Unit){
    OutlinedCard(onClick=onClick,modifier=Modifier.fillMaxWidth()){
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            RadioButton(selected,onClick)
            Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(hint,style=MaterialTheme.typography.bodySmall)}
        }
    }
}

private fun findSoundOwner(context:Context):ViewModelStoreOwner {
    var c=context
    while(c is ContextWrapper){
        if(c is ViewModelStoreOwner)return c
        val base=c.baseContext
        if(base===c)break
        c=base
    }
    return c as? ViewModelStoreOwner ?: error("Alarm editor needs an activity ViewModelStore")
}
