package ir.clockapp.feature.music

import ir.clockapp.core.designsystem.*
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.music.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.UUID

internal fun playlistUsers(c:android.content.Context,id:String):List<String>{
    val profiles=AlarmEngine.profiles(c).filter{it.playlistId==id}.map{it.title}
    val legacy=AlarmEngine.state(c).alarms.filter{it.profileId==null&&!it.test&&it.timerDurationMs==0L&&MusicStore.alarmPlaylist(c,it.id)==id}.map{AlarmEngine.label(c,it.id)}
    return profiles+legacy
}
@Composable internal fun MergePlaylists(fa:Boolean,lists:List<Playlist>,close:()->Unit,onMerge:(Playlist)->Unit){
    var selected by rememberSaveable{mutableStateOf(emptyList<String>().joinToString(","))}
    var name by rememberSaveable{mutableStateOf(mt(fa,"Combined playlist","پلی‌لیست ترکیبی"))}
    val ids=selected.split(",").filter{it.isNotBlank()}
    val picked=ids.mapNotNull{id->lists.firstOrNull{it.id==id}}
    val merged=remember(picked,name){runCatching{PlaylistManagement.merge("draft",name.trim(),picked)}.getOrNull()}
    AlertDialog(onDismissRequest=close,title={Text(mt(fa,"Merge playlists","ادغام پلی‌لیست‌ها"))},text={
        Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())){
            OutlinedTextField(name,{name=it.take(100)},singleLine=true,label={Text(mt(fa,"New name","نام جدید"))})
            lists.forEach{p->Row{Checkbox(p.id in ids,{on->selected=(if(on)ids+p.id else ids-p.id).joinToString(",")});Text(p.name+" · "+p.entries.size)}}
            Text(mt(fa,"Select in preferred order. First list wins duplicate tracks. Original clip rules are preserved; source lists and linked alarms are unchanged.","به ترتیب دلخواه انتخاب کن؛ در قطعات تکراری اولویت با فهرست اول است. بازه‌ها حفظ می‌شوند و فهرست‌های اصلی و زنگ‌های متصل تغییر نمی‌کنند."))
            merged?.let{Text(it.entries.size.toString()+" "+mt(fa,"unique tracks","آهنگ یکتا"))}
        }
    },confirmButton={TextButton(enabled=merged!=null,onClick={merged?.let{onMerge(it.copy(id=UUID.randomUUID().toString()))}}){Text(mt(fa,"Create draft","ساخت پیش‌نویس"))}},dismissButton={TextButton(onClick=close){Text(mt(fa,"Cancel","انصراف"))}})
}
@Composable internal fun PlaylistAudit(fa:Boolean,initial:Playlist,close:()->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    var p by remember{mutableStateOf(initial)}
    var findings by remember{mutableStateOf<Map<String,Boolean>>(emptyMap())}
    var scanning by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var replace by remember{mutableStateOf<String?>(null)}
    var library by remember{mutableStateOf<List<Track>>(emptyList())}
    var query by remember{mutableStateOf("")}
    var confirm by remember{mutableStateOf(false)}
    var check by remember{mutableIntStateOf(0)}
    val users=remember(initial.id){playlistUsers(c,initial.id)}
    LaunchedEffect(check,p.entries){
        scanning=true
        findings=withContext(Dispatchers.IO){p.entries.take(2000).associate{e->e.track.uri to runCatching{c.contentResolver.openFileDescriptor(Uri.parse(e.track.uri),"r")?.use{true}?:false}.getOrDefault(false)}}
        scanning=false
    }
    var saving by remember{mutableStateOf(false)}
    val missing=p.entries.filter{findings[it.track.uri]==false}
    ChallengeFullPage(mt(fa,"Playlist maintenance","نگهداری پلی‌لیست"),fa,{if(!saving)close()}){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(p.name,style=MaterialTheme.typography.titleLarge)
            Text(mt(fa,"Linked alarms: ","زنگ‌های متصل: ")+users.size)
            users.take(30).forEach{Text(it,style=MaterialTheme.typography.bodySmall)}
            Text(mt(fa,"Total clip time: ","مجموع طول بازه‌ها: ")+duration(PlaylistManagement.effectiveDuration(p)))
            Text(mt(fa,"File accessibility check, not a playback guarantee. Permission denial may appear as unreadable. No automatic deletion.","بررسی خوانایی فایل، نه تضمین پخش؛ نبود مجوز ممکن است فایل را غیرقابل خواندن نشان دهد. حذف خودکار انجام نمی‌شود."),style=MaterialTheme.typography.bodySmall)
            if(scanning)LinearProgressIndicator(Modifier.fillMaxWidth())else Text(mt(fa,"${findings.count{it.value}} readable · ${missing.size} unreadable","${findings.count{it.value}} قابل خواندن · ${missing.size} غیرقابل خواندن"))
            val unchecked=p.entries.count{it.track.uri !in findings}
            if(!scanning&&unchecked>0)Text(ir.clockapp.core.designsystem.displayNumbers(mt(fa,"$unchecked unchecked tracks","$unchecked قطعه بررسی نشده است"),fa))
            TextButton(onClick={check++}){Text(mt(fa,"Check again","بررسی دوباره"))}
            missing.forEach{e->NeoPanel(Modifier.fillMaxWidth()){Column(Modifier.padding(8.dp)){
                Text(e.track.title)
                TextButton(enabled=!saving&&!scanning&&LocalMusic.allowed(c),onClick={scope.launch{
                    runCatching{LocalMusic.scan(c)}.onSuccess{library=it;query=e.track.title;replace=e.track.uri}.onFailure{error=mt(fa,"Unable to scan local music","خواندن موسیقی گوشی ناموفق")}
                }}){Text(mt(fa,"Replace file","جایگزینی فایل"))}
            }}}
            if(missing.isNotEmpty())NeoOutlinedButton(enabled=!saving&&!scanning&&LocalMusic.allowed(c)&&missing.size<p.entries.size,onClick={confirm=true},modifier=Modifier.fillMaxWidth()){Text(mt(fa,"Remove unreadable tracks","حذف قطعات غیرقابل خواندن"))}
            if(p!=initial)Text(mt(fa,"Saving updates every linked alarm's playlist. Existing clip rules are retained for replaced files.","ذخیره، پلی‌لیست تمام زنگ‌های متصل را تغییر می‌دهد. بازه قطعه جایگزین حفظ می‌شود."),style=MaterialTheme.typography.bodySmall)
            if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error)
        }
        NeoButton(enabled=!saving&&!scanning&&p!=initial&&p.entries.isNotEmpty(),onClick={
            val snapshot=p
            saving=true
            scope.launch{
                try{
                    withContext(Dispatchers.IO){MusicStore.saveIfUnchanged(c,initial,snapshot)}
                    close()
                }catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(_:Exception){error=mt(fa,"Save failed; playlist may have changed","ذخیره ناموفق؛ احتمال تغییر پلی‌لیست")}
                finally{saving=false}
            }
        },modifier=Modifier.fillMaxWidth()){Text(mt(fa,"Save changes","ذخیره تغییرات"))}
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(mt(fa,"Remove unreadable tracks from draft?","قطعات غیرقابل خواندن از پیش‌نویس حذف شوند؟"))},text={Text(mt(fa,"This does not delete audio files. Check permission first.","فایل صوتی حذف نمی‌شود؛ ابتدا مجوز را بررسی کن."))},confirmButton={TextButton(onClick={p=p.copy(entries=p.entries.filterNot{it.track.uri in missing.map{x->x.track.uri}.toSet()});confirm=false}){Text(mt(fa,"Remove","حذف"))}},dismissButton={TextButton(onClick={confirm=false}){Text(mt(fa,"Cancel","انصراف"))}})
    replace?.let{uri->AlertDialog(onDismissRequest={replace=null},title={Text(mt(fa,"Select replacement","انتخاب فایل جایگزین"))},text={
        Column{OutlinedTextField(query,{query=it},singleLine=true);LazyColumn(Modifier.heightIn(max=300.dp)){items(library.filter{t->(t.uri==uri||p.entries.none{it.track.uri==t.uri})&&listOf(t.title,t.artist,t.album).any{it.contains(query,true)}}.take(300),key={it.uri}){t->
            TextButton(onClick={p=PlaylistManagement.replace(p,uri,t);replace=null}){Text(t.title+" · "+t.artist+" · "+duration(t.durationMs))}
        }}}
    },confirmButton={TextButton(onClick={replace=null}){Text(mt(fa,"Close","بستن"))}})}
}
