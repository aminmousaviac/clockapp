package ir.clockapp.feature.music

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.clockapp.engine.music.*
import ir.clockapp.engine.alarm.AlarmEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.Locale
import kotlin.math.roundToLong

internal fun mt(fa: Boolean, en: String, persian: String) = if (fa) persian else en
internal fun duration(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s/3600, s/60%60, s%60)
    else String.format(Locale.ROOT, "%d:%02d", s/60, s%60)
}
internal fun modeName(mode: SegmentMode, fa: Boolean) = when(mode) {
    SegmentMode.FULL -> mt(fa,"Full song","کل آهنگ")
    SegmentMode.FIRST -> mt(fa,"First section","بخش ابتدایی")
    SegmentMode.MIDDLE -> mt(fa,"Middle section","بخش میانی")
    SegmentMode.RANDOM -> mt(fa,"Random section","بخش تصادفی")
    SegmentMode.CUSTOM -> mt(fa,"Custom section","بخش دلخواه")
}
private fun orderName(order: PlayOrder, fa: Boolean) = when(order) {
    PlayOrder.SEQUENTIAL -> mt(fa,"In order","ترتیبی")
    PlayOrder.SHUFFLE -> mt(fa,"Random","تصادفی")
    PlayOrder.SHUFFLE_NO_REPEAT -> mt(fa,"Random without repeats","تصادفی بدون تکرار")
}
private enum class Group { ALL, FOLDER, ARTIST, ALBUM }

@Composable
fun ColumnScope.MusicScreen(fa: Boolean) {
    val context = LocalContext.current
    val revision by MusicStore.revision.collectAsState()
    val playlists = remember(revision) { runCatching { MusicStore.playlists(context) }.getOrDefault(emptyList()) }
    var edit by remember { mutableStateOf<Playlist?>(null) }
    var delete by remember { mutableStateOf<Playlist?>(null) }
    var feedback by remember { mutableStateOf("") }
    if (edit != null) {
        PlaylistEditor(fa, edit!!, onBack = { edit = null }, onSave = {
            runCatching { MusicStore.save(context,it) }.onSuccess { edit = null; feedback = mt(fa,"Playlist saved","پلی‌لیست ذخیره شد") }
                .onFailure { feedback = mt(fa,"Save failed","ذخیره ناموفق بود") }
        })
        if (feedback.isNotBlank()) Text(feedback)
        return
    }
    Text(mt(fa,"Music & playlists","موسیقی و پلی‌لیست‌ها"), style = MaterialTheme.typography.headlineMedium)
    Text(mt(fa,"Choose local audio and a different wake-up sound every time.","آهنگ‌های گوشی را انتخاب کن و هر بار با صدای متفاوت بیدار شو."))
    Button(onClick = { edit = Playlist(UUID.randomUUID().toString(),mt(fa,"New playlist","پلی‌لیست جدید"),emptyList()) },
        modifier = Modifier.fillMaxWidth()) { Text(mt(fa,"+ New playlist","+ پلی‌لیست جدید")) }
    if (feedback.isNotBlank()) Text(feedback)
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(playlists,key = {it.id}) { p ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text(p.name,style=MaterialTheme.typography.titleLarge)
                    Text("${p.entries.size} " + mt(fa,"tracks","آهنگ") + " · " + orderName(p.order,fa))
                    Text(modeName(p.defaultRule.mode,fa) + " · " + mt(fa,"Overrides: ","تنظیم اختصاصی: ") + p.entries.count {it.rule!=null})
                    Row {
                        TextButton(onClick={edit=p}) { Text(mt(fa,"Edit","ویرایش")) }
                        TextButton(onClick={delete=p}) { Text(mt(fa,"Delete","حذف")) }
                    }
                }
            }
        }
        if(playlists.isEmpty()) item { Text(mt(fa,"No playlists yet.","هنوز پلی‌لیستی وجود ندارد.")) }
    }
    delete?.let { p ->
        AlertDialog(onDismissRequest={delete=null},title={Text(mt(fa,"Delete playlist?","پلی‌لیست حذف شود؟"))},
            text={Text(mt(fa,"Alarms using it will use the fallback sound.","زنگ‌های متصل از صدای جایگزین استفاده می‌کنند."))},
            confirmButton={TextButton(onClick={
                runCatching{MusicStore.delete(context,p.id)}.onFailure{feedback=mt(fa,"Delete failed","حذف ناموفق بود")}
                delete=null
            }){Text(mt(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={delete=null}){Text(mt(fa,"Cancel","انصراف"))}})
    }
}

@Composable
private fun ColumnScope.PlaylistEditor(fa: Boolean, initial: Playlist, onBack: ()->Unit,onSave:(Playlist)->Unit) {
    val context=LocalContext.current
    var granted by remember{mutableStateOf(LocalMusic.allowed(context))}
    var refresh by remember{mutableIntStateOf(0)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted=it;refresh++}
    var library by remember{mutableStateOf<List<Track>>(emptyList())}
    var loading by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf(false)}
    LaunchedEffect(granted,refresh){
        if(!granted){library=emptyList();return@LaunchedEffect}
        loading=true;error=false
        try{library=LocalMusic.scan(context)}catch(e:CancellationException){throw e}catch(_:Exception){error=true}
        finally{loading=false}
    }
    var name by remember(initial.id){mutableStateOf(initial.name)}
    var selected by remember(initial.id){mutableStateOf(initial.entries.associateBy {it.track.uri})}
    var defaultRule by remember(initial.id){mutableStateOf(initial.defaultRule)}
    var order by remember(initial.id){mutableStateOf(initial.order)}
    var end by remember(initial.id){mutableStateOf(initial.endBehavior)}
    var query by remember{mutableStateOf("")}
    var group by remember{mutableStateOf(Group.ALL)}
    var groupValue by remember{mutableStateOf<String?>(null)}
    var selectedOnly by remember{mutableStateOf(false)}
    var editRule by remember{mutableStateOf(false)}
    var segment by remember{mutableStateOf<Track?>(null)}
    var settings by remember{mutableStateOf(false)}
    var reorder by remember{mutableStateOf(false)}
    var askBulk by remember{mutableStateOf(false)}
    val catalog=remember(library,selected){(library+selected.values.map{it.track}).distinctBy{it.uri}}
    fun groupName(track:Track)=when(group){Group.FOLDER->track.folder;Group.ARTIST->track.artist;Group.ALBUM->track.album;Group.ALL->""}
    val groups=remember(catalog,group){catalog.map{groupName(it)}.distinct().sorted()}
    val filtered=remember(catalog,query,group,groupValue,selectedOnly,selected){
        val q=query.trim()
        val source=if(selectedOnly) selected.values.map { it.track } else catalog
        source.filter{a->
            (groupValue==null||groupName(a)==groupValue) &&
            (q.isEmpty()||listOf(a.title,a.artist,a.album,a.folder).any{it.contains(q,ignoreCase=true)})
        }
    }
    val available=remember(library){library.map{it.uri}.toSet()}
    Row(verticalAlignment=Alignment.CenterVertically){
        TextButton(onClick=onBack){Text(mt(fa,"Back","بازگشت"))}
        Spacer(Modifier.weight(1f))
        Button(enabled=name.isNotBlank()&&selected.isNotEmpty(),onClick={
            onSave(Playlist(initial.id,name.trim(),selected.values.toList(),defaultRule,order,end))
        }){Text(mt(fa,"Save","ذخیره"))}
    }
    OutlinedTextField(name,{name=it.take(100)},label={Text(mt(fa,"Playlist name","نام پلی‌لیست"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    Row(verticalAlignment=Alignment.CenterVertically){
        Text("${selected.size} "+mt(fa,"selected","انتخاب شده"),modifier=Modifier.weight(1f))
        TextButton(onClick={settings=true}){Text(mt(fa,"Playback settings","تنظیم پخش"))}
    }
    if(!granted){
        Text(mt(fa,"Allow access to device audio. Saved selections remain available for editing.","برای خواندن آهنگ‌های گوشی مجوز بده. انتخاب‌های قبلی قابل ویرایش‌اند."))
        Button(onClick={launcher.launch(LocalMusic.permission())}){Text(mt(fa,"Allow music access","مجوز موسیقی"))}
        TextButton(onClick={
            runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+context.packageName))) }
        }){Text(mt(fa,"Open app settings","تنظیمات برنامه"))}
        TextButton(onClick={granted=LocalMusic.allowed(context);refresh++}){Text(mt(fa,"Recheck permission","بررسی دوباره مجوز"))}
    }else{
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(if(loading)mt(fa,"Scanning…","در حال خواندن…")else "${library.size} "+mt(fa,"local audio files","فایل صوتی محلی"),modifier=Modifier.weight(1f))
            TextButton(onClick={granted=LocalMusic.allowed(context);refresh++}){Text(mt(fa,"Refresh","تازه‌سازی"))}
        }
        if(error)Text(mt(fa,"Could not read the library.","خواندن کتابخانه ناموفق بود."),color=MaterialTheme.colorScheme.error)
    }
    OutlinedTextField(query,{query=it},label={Text(mt(fa,"Search songs","جست‌وجوی آهنگ‌ها"))},singleLine=true,modifier=Modifier.fillMaxWidth())
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        ChoiceMenu(group,Group.entries,{g->when(g){Group.ALL->mt(fa,"All","همه");Group.FOLDER->mt(fa,"Folder","پوشه");Group.ARTIST->mt(fa,"Artist","خواننده");Group.ALBUM->mt(fa,"Album","آلبوم")}}){group=it;groupValue=null}
        FilterChip(selectedOnly,{selectedOnly=!selectedOnly},label={Text(mt(fa,"Selected","انتخاب‌شده‌ها"))})
    }
    if(group!=Group.ALL){
        ChoiceMenu(groupValue,listOf<String?>(null)+groups,{it?.ifBlank{mt(fa,"Unknown","نامشخص")}?:mt(fa,"All groups","همه گروه‌ها")}){groupValue=it}
    }
    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        TextButton(onClick={
            val next=LinkedHashMap(selected)
            filtered.forEach{next.putIfAbsent(it.uri,PlaylistEntry(it))}
            selected=next
        }){Text(mt(fa,"Select shown","انتخاب همه نتایج"))}
        TextButton(onClick={val ids=filtered.map{it.uri}.toSet();selected=selected.filterKeys{it !in ids}}){Text(mt(fa,"Clear shown","لغو نتایج"))}
        if(selectedOnly) TextButton(onClick={reorder=!reorder}){Text(mt(fa,"Order","ترتیب"))}
    }
    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
        items(filtered,key={it.uri}){track->
            val entry=selected[track.uri]
            OutlinedCard(Modifier.fillMaxWidth()){
                Row(Modifier.fillMaxWidth().padding(6.dp),verticalAlignment=Alignment.CenterVertically){
                    Checkbox(entry!=null,{checked->
                        val n=LinkedHashMap(selected)
                        if(checked)n[track.uri]=PlaylistEntry(track)else n.remove(track.uri)
                        selected=n
                    })
                    Column(Modifier.weight(1f).clickable{segment=track}){
                        Text(track.title.ifBlank{mt(fa,"Untitled","بدون نام")},maxLines=2)
                        Text(track.artist+" · "+duration(track.durationMs),style=MaterialTheme.typography.bodySmall,maxLines=1)
                        if(entry!=null)Text(modeName((entry.rule?:defaultRule).mode,fa),style=MaterialTheme.typography.labelSmall)
                        if(granted&&!loading&&!error&&track.uri !in available) Text(mt(fa,"File unavailable","فایل در دسترس نیست"),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick={segment=track}){Text(mt(fa,"Clip","بخش"))}
                }
                if(reorder&&selectedOnly&&entry!=null){
                    Row{
                        for(delta in listOf(-1,1)){
                            TextButton(onClick={
                                val values=selected.values.toMutableList()
                                val i=values.indexOfFirst{it.track.uri==track.uri}
                                if(i+delta in values.indices){java.util.Collections.swap(values,i,i+delta);selected=values.associateBy{it.track.uri}}
                            }){Text(if(delta<0)"↑" else "↓")}
                        }
                    }
                }
            }
        }
        if(filtered.isEmpty())item{Text(mt(fa,"No matching audio files.","فایل مطابق جست‌وجو پیدا نشد."))}
    }
    if(settings){
        AlertDialog(onDismissRequest={settings=false},title={Text(mt(fa,"Playback settings","تنظیمات پخش"))},
            text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text(mt(fa,"Selection order","ترتیب انتخاب"))
                    ChoiceMenu(order,PlayOrder.entries,{orderName(it,fa)}){order=it}
                    Text(mt(fa,"After clip ends","پس از پایان بخش"))
                    ChoiceMenu(end,EndBehavior.entries,{if(it==EndBehavior.REPEAT)mt(fa,"Repeat this clip","تکرار همین بخش")else mt(fa,"Next song","آهنگ بعدی")}){end=it}
                    Text(mt(fa,"Default clip for all tracks","بخش پیش‌فرض تمام آهنگ‌ها"))
                    Text(modeName(defaultRule.mode,fa))
                    OutlinedButton(onClick={settings=false;editRule=true}){Text(mt(fa,"Edit default clip","ویرایش بخش پیش‌فرض"))}
                    OutlinedButton(onClick={settings=false;askBulk=true}){Text(mt(fa,"Reset all individual overrides","حذف تنظیمات اختصاصی همه آهنگ‌ها"))}
                }
            },confirmButton={TextButton(onClick={settings=false}){Text(mt(fa,"Done","انجام شد"))}})
    }
    if(askBulk)AlertDialog(onDismissRequest={askBulk=false},title={Text(mt(fa,"Apply default to all?","پیش‌فرض روی همه اعمال شود؟"))},
        text={Text(mt(fa,"Individual clip settings will be cleared.","تنظیمات جداگانه آهنگ‌ها پاک می‌شوند."))},
        confirmButton={TextButton(onClick={selected=selected.mapValues{it.value.copy(rule=null)};askBulk=false}){Text(mt(fa,"Apply","اعمال"))}},
        dismissButton={TextButton(onClick={askBulk=false}){Text(mt(fa,"Cancel","انصراف"))}})
    if(editRule) ClipEditor(fa,null,defaultRule,onClose={editRule=false},onSave={defaultRule=it;editRule=false})
    segment?.let{track->
        ClipEditor(fa,track,selected[track.uri]?.rule?:defaultRule,onClose={segment=null},
            onReset=if(selected[track.uri]?.rule!=null){{selected=selected+(track.uri to selected.getValue(track.uri).copy(rule=null));segment=null}}else null,
            onSave={rule->selected=selected+(track.uri to PlaylistEntry(track,rule));segment=null})
    }
}

@Composable
internal fun <T> ChoiceMenu(value:T,options:List<T>,label:(T)->String,onSelect:(T)->Unit){
    var open by remember{mutableStateOf(false)}
    Box{
        OutlinedButton(onClick={open=true}){Text(label(value)+" ▾",maxLines=1)}
        DropdownMenu(expanded=open,onDismissRequest={open=false}){
            options.forEach{v->DropdownMenuItem(text={Text(label(v))},onClick={onSelect(v);open=false})}
        }
    }
}

@Composable
private fun ClipEditor(fa:Boolean,track:Track?,initial:ClipRule,onClose:()->Unit,onReset:(()->Unit)?=null,onSave:(ClipRule)->Unit){
    val context=LocalContext.current
    var mode by remember{mutableStateOf(initial.mode)}
    var length by remember{mutableStateOf((initial.lengthMs/1000).toString())}
    val maxMs=track?.durationMs?:0L
    var start by remember{mutableStateOf(if(track!=null)initial.startMs.coerceIn(0,maxMs-1)else initial.startMs)}
    var end by remember{mutableStateOf(if(track!=null)initial.endMs.coerceIn(start+1,maxMs)else initial.endMs)}
    var startText by remember{mutableStateOf((start/1000.0).toString())}
    var endText by remember{mutableStateOf((end/1000.0).toString())}
    var wave by remember{mutableStateOf<List<Float>?>(null)}
    var waveError by remember{mutableStateOf(false)}
    var playing by remember{mutableStateOf(false)}
    var previewError by remember{mutableStateOf(false)}
    var preview by remember{mutableStateOf<MusicPlayer?>(null)}
    val alarmRevision by AlarmEngine.revision.collectAsState()
    val active=remember(alarmRevision){AlarmEngine.state(context).active.isNotEmpty()}
    fun stop(){preview?.release();preview=null;playing=false}
    val stopAction: () -> Unit = remember { { stop() } }
    DisposableEffect(Unit){onDispose{MusicPreviewGate.unregister(stopAction);preview?.release()}}
    LaunchedEffect(active){if(active)stop()}
    LaunchedEffect(track){
        if(track!=null)try{wave=Waveform.decode(context,track)}catch(e:CancellationException){throw e}catch(_:Exception){waveError=true}
    }
    val lengthValue=length.toLongOrNull()?.takeIf{it in 1..604800}
    val customStart=startText.toDoubleOrNull()?.takeIf{it.isFinite()&&it>=0&&it<=604800}?.let{(it*1000).roundToLong()}
    val customEnd=endText.toDoubleOrNull()?.takeIf{it.isFinite()&&it>0&&it<=604800}?.let{(it*1000).roundToLong()}
    val customValid=customStart!=null&&customEnd!=null&&customEnd>customStart&&(track==null||customEnd<=maxMs)
    val valid=when(mode){SegmentMode.FULL->true;SegmentMode.CUSTOM->customValid;else->lengthValue!=null}
    val rule=if(valid)ClipRule(mode,(lengthValue?:60)*1000,if(mode==SegmentMode.CUSTOM)customStart!! else 0,
        if(mode==SegmentMode.CUSTOM)customEnd!! else 60_000)else null
    val resolved=remember(rule,track){if(track!=null)rule?.resolve(track.durationMs)else null}
    Dialog(onDismissRequest=onClose){
        Surface(shape=MaterialTheme.shapes.extraLarge,tonalElevation=6.dp){
            Column(Modifier.fillMaxWidth().heightIn(max=680.dp).verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Text(track?.title?:mt(fa,"Default clip","بخش پیش‌فرض"),style=MaterialTheme.typography.titleLarge)
                if(track!=null)Text(duration(maxMs))
                ChoiceMenu(mode,SegmentMode.entries,{modeName(it,fa)}){stop();mode=it}
                if(mode in listOf(SegmentMode.FIRST,SegmentMode.MIDDLE,SegmentMode.RANDOM))
                    OutlinedTextField(length,{stop();length=it.filter(Char::isDigit).take(6)},label={Text(mt(fa,"Length (seconds)","طول بخش (ثانیه)"))},isError=lengthValue==null,singleLine=true)
                if(mode==SegmentMode.CUSTOM){
                    OutlinedTextField(startText,{stop();startText=it},label={Text(mt(fa,"Start (seconds)","شروع (ثانیه)"))},singleLine=true,isError=!customValid)
                    OutlinedTextField(endText,{stop();endText=it},label={Text(mt(fa,"End (seconds)","پایان (ثانیه)"))},singleLine=true,isError=!customValid)
                    if(track!=null&&maxMs>1){
                        val a=(customStart?:0).coerceIn(0,maxMs-1);val b=(customEnd?:maxMs).coerceIn(a+1,maxMs)
                        Text(mt(fa,"Start","شروع")+" "+duration(a))
                        Slider(a.toFloat()/maxMs,{v->stop();val x=(v*maxMs).roundToLong().coerceIn(0,b-1);startText=(x/1000.0).toString()},valueRange=0f..1f)
                        Text(mt(fa,"End","پایان")+" "+duration(b))
                        Slider(b.toFloat()/maxMs,{v->stop();val x=(v*maxMs).roundToLong().coerceIn(a+1,maxMs);endText=(x/1000.0).toString()},valueRange=0f..1f)
                    }
                }
                if(track!=null){
                    val values=wave
                    if(values!=null){
                        val accent=MaterialTheme.colorScheme.primary;val neutral=MaterialTheme.colorScheme.onSurface.copy(alpha=.28f)
                        Canvas(Modifier.fillMaxWidth().height(80.dp)){
                            values.forEachIndexed{i,v->
                                val position=(i+.5)/values.size*maxMs
                                val inside=resolved!=null&&position>=resolved.startMs&&position<resolved.endMs
                                val x=(i+.5f)*size.width/values.size;val h=v.coerceIn(0f,1f)*size.height/2
                                drawLine(if(inside)accent else neutral,Offset(x,size.height/2-h),Offset(x,size.height/2+h),strokeWidth=(size.width/values.size*.7f).coerceAtLeast(1f))
                            }
                        }
                    }else Text(if(waveError)mt(fa,"Waveform unavailable; time editing still works.","شکل موج در دسترس نیست؛ تنظیم زمان همچنان ممکن است.")else mt(fa,"Decoding actual audio…","در حال تحلیل صدای واقعی…"))
                    if(resolved!=null)Text(duration(resolved.startMs)+" – "+duration(resolved.endMs))
                    if(mode==SegmentMode.RANDOM)Text(mt(fa,"A sample segment is shown; the alarm picks a new random start.","یک نمونه نمایش داده شده؛ زنگ شروع تصادفی جدیدی انتخاب می‌کند."))
                    OutlinedButton(enabled=resolved!=null&&!active,onClick={
                        if(playing)stop()else{
                            previewError=false
                            runCatching{
                                MusicPreviewGate.register(stopAction)
                                val p=MusicPlayer(context,false);preview=p;playing=true
                                p.play(track,resolved!!,false,onEnd={stop()},onError={previewError=true;stop()})
                            }.onFailure{previewError=true;stop()}
                        }
                    }){Text(if(playing)mt(fa,"Stop preview","توقف پیش‌نمایش")else mt(fa,"Preview clip","پیش‌نمایش بخش"))}
                    if(previewError)Text(mt(fa,"Cannot play this file.","پخش فایل ممکن نیست."),color=MaterialTheme.colorScheme.error)
                }
                if(onReset!=null)TextButton(onClick=onReset){Text(mt(fa,"Use playlist default","استفاده از پیش‌فرض"))}
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    TextButton(onClick=onClose){Text(mt(fa,"Cancel","انصراف"))}
                    Button(enabled=rule!=null,onClick={onSave(rule!!)}){Text(mt(fa,"Save","ذخیره"))}
                }
            }
        }
    }
}
