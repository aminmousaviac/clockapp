package ir.clockapp.feature.music

import ir.clockapp.feature.onboarding.spotlightAnchor
import ir.clockapp.core.navigation.SpotlightStep


import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ir.clockapp.core.designsystem.LazyActionPage
import ir.clockapp.core.designsystem.ScrollActionPage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.clockapp.core.designsystem.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import ir.clockapp.engine.music.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

internal fun mt(fa:Boolean,en:String,persian:String)=if(fa)persian else en
internal fun duration(ms:Long)=PlaylistEditing.timeText(ms.coerceAtLeast(0)/1000*1000)
internal fun modeName(mode:SegmentMode,fa:Boolean)=when(mode){
    SegmentMode.FULL->mt(fa,"Full song","کل آهنگ")
    SegmentMode.FIRST->mt(fa,"First section","بخش ابتدایی")
    SegmentMode.MIDDLE->mt(fa,"Middle section","بخش میانی")
    SegmentMode.RANDOM->mt(fa,"Random section","بخش تصادفی")
    SegmentMode.CUSTOM->mt(fa,"Custom section","بخش دلخواه")
}
private fun orderName(order:PlayOrder,fa:Boolean)=when(order){
    PlayOrder.SEQUENTIAL->mt(fa,"In order","ترتیبی")
    PlayOrder.SHUFFLE->mt(fa,"Random","تصادفی")
    PlayOrder.SHUFFLE_NO_REPEAT->mt(fa,"Random without repeats","تصادفی بدون تکرار")
}
private fun ruleLabel(r:ClipRule,fa:Boolean)=modeName(r.mode,fa)+when(r.mode){
    SegmentMode.FULL->""
    SegmentMode.CUSTOM->" · "+duration(r.startMs)+" – "+duration(r.endMs)
    else->" · "+duration(r.lengthMs)
}
private fun groupName(g:MusicGroup,fa:Boolean)=when(g){
    MusicGroup.ALL->mt(fa,"All audio","همه آهنگ‌ها");MusicGroup.FOLDER->mt(fa,"Folder","پوشه")
    MusicGroup.ARTIST->mt(fa,"Artist","خواننده");MusicGroup.ALBUM->mt(fa,"Album","آلبوم")
}
private fun sortName(g:MusicSort,fa:Boolean)=when(g){
    MusicSort.TITLE->mt(fa,"Title","نام آهنگ");MusicSort.ARTIST->mt(fa,"Artist","خواننده")
    MusicSort.DURATION->mt(fa,"Duration","مدت");MusicSort.PLAYLIST->mt(fa,"Original order","ترتیب اصلی")
}

@Composable fun ColumnScope.MusicScreen(fa:Boolean,vm:MusicDraftModel,onSaved:((Playlist)->Unit)?=null,singleTrack:Boolean=false){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val revision by MusicStore.revision.collectAsState()
    var playlists by remember{mutableStateOf<List<Playlist>>(emptyList())}
    var library by remember{mutableStateOf<List<Track>>(emptyList())}
    var granted by remember{mutableStateOf(LocalMusic.allowed(c))}
    var refresh by remember{mutableIntStateOf(0)}
    var loading by remember{mutableStateOf(false)}
    var scanned by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf(false)}
    var loadingLists by remember{mutableStateOf(true)}
    var feedback by rememberSaveable{mutableStateOf("")}
    var saving by remember{mutableStateOf(false)}
    var discard by remember{mutableStateOf(false)}
    var delete by remember{mutableStateOf<Playlist?>(null)}
    var audit by remember{mutableStateOf<Playlist?>(null)}
    var merge by rememberSaveable{mutableStateOf(false)}
    var reset by remember{mutableStateOf<Playlist?>(null)}
    var audition by remember{mutableStateOf<Playlist?>(null)}
    var listQuery by rememberSaveable{mutableStateOf("")}
    var listSearch by rememberSaveable{mutableStateOf(false)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted=it;refresh++}
    val owner=LocalLifecycleOwner.current
    DisposableEffect(owner,c){
        val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_RESUME){val next=LocalMusic.allowed(c);if(next!=granted){granted=next;refresh++}}}
        owner.lifecycle.addObserver(observer);onDispose{owner.lifecycle.removeObserver(observer)}
    }
    LaunchedEffect(revision){
        loadingLists=true
        try{playlists=withContext(Dispatchers.IO){MusicStore.playlists(c)}}
        catch(e:CancellationException){throw e}catch(_:Exception){feedback=mt(fa,"Unable to load playlists","خواندن پلی‌لیست‌ها ناموفق بود")}
        finally{loadingLists=false}
    }
    LaunchedEffect(granted,refresh,vm.editing){
        if(!granted){library=emptyList();scanned=false;return@LaunchedEffect}
        if(!vm.editing)return@LaunchedEffect
        loading=true;error=false;scanned=false
        try{library=LocalMusic.scan(c);scanned=true}catch(e:CancellationException){throw e}catch(_:Exception){error=true}
        finally{loading=false}
    }
    val available=remember(library){library.mapTo(hashSetOf()){it.uri}}
    val availabilityKnown=granted&&scanned&&!loading&&!error
    val holder=rememberSaveableStateHolder()
    fun stateKey(page:MusicPage)=vm.session.toString()+":"+page.name
    fun clearClipState(){if(vm.page in listOf(MusicPage.CLIP,MusicPage.DEFAULT_CLIP,MusicPage.BULK_CLIP))holder.removeState(stateKey(vm.page))}
    fun leaveClip(){clearClipState();vm.back()}
    fun close(){MusicPreviewGate.stop();MusicPage.entries.forEach{holder.removeState(stateKey(it))};vm.close();feedback=""}
    fun back(){
        if(saving)return
        MusicPreviewGate.stop()
        if(vm.page==MusicPage.TRACKS){if(vm.dirty)discard=true else close()}
        else if(vm.page==MusicPage.SELECT&&vm.original?.entries?.isEmpty()==true&&vm.entries.isEmpty()&&!vm.dirty)close()
        else leaveClip()
    }
    fun save(){
        val p=vm.build()?:return
        saving=true;feedback=""
        scope.launch{
            try{withContext(Dispatchers.IO){MusicStore.save(c,p)};close();feedback=mt(fa,"Playlist saved","پلی‌لیست ذخیره شد");onSaved?.invoke(p)}
            catch(e:CancellationException){throw e}catch(_:Exception){feedback=mt(fa,"Save failed; your draft is kept","ذخیره ناموفق؛ پیش‌نویس حفظ شد")}
            finally{saving=false}
        }
    }
    BackHandler(enabled=vm.editing){back()}
    if(!vm.editing){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text(mt(fa,"My playlists","پلی‌لیست‌های من"),style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
            TextButton(onClick={listSearch=!listSearch;if(!listSearch)listQuery=""}){Text(mt(fa,"Search","جست‌وجو"))}
            if(playlists.size>=2)Box{
                var libraryMenu by remember{mutableStateOf(false)}
                IconButton(onClick={libraryMenu=true}){Icon(Icons.Default.MoreVert,contentDescription=mt(fa,"Library actions","گزینه‌های کتابخانه"))}
                DropdownMenu(libraryMenu,{libraryMenu=false}){
                    DropdownMenuItem(text={Text(mt(fa,"Merge playlists","ادغام پلی‌لیست‌ها"))},onClick={libraryMenu=false;merge=true})
                }
            }
        }
        NeoButton(onClick={vm.open(Playlist(UUID.randomUUID().toString(),mt(fa,"New playlist","پلی‌لیست جدید"),emptyList()),true);feedback=""},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).spotlightAnchor(SpotlightStep.MUSIC)){Text(mt(fa,"+ New playlist","+ پلی‌لیست جدید"))}
        if(listSearch)OutlinedTextField(listQuery,{listQuery=it},label={Text(mt(fa,"Search playlists","جست‌وجوی پلی‌لیست‌ها"))},singleLine=true,modifier=Modifier.fillMaxWidth())
        if(loadingLists)LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){
            items(playlists.filter{it.name.contains(listQuery,true)},key={it.id}){p->
                var menu by remember{mutableStateOf(false)}
                Surface(onClick={vm.open(p,false);feedback=""},modifier=Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surface){
                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            Text(p.name,style=MaterialTheme.typography.titleMedium)
                            Text("${p.entries.size} "+mt(fa,"tracks","آهنگ")+" · "+orderName(p.order,fa),style=MaterialTheme.typography.bodySmall)
                            Text(ruleLabel(p.defaultRule,fa),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(enabled=p.entries.isNotEmpty(),onClick={audition=p}){Icon(Icons.Default.PlayArrow,contentDescription=mt(fa,"Preview","پخش نمونه"))}
                        Box{
                            IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,contentDescription=mt(fa,"Playlist actions","گزینه‌های پلی‌لیست"))}
                            DropdownMenu(menu,{menu=false}){
                                DropdownMenuItem(text={Text(mt(fa,"Edit","ویرایش"))},onClick={menu=false;vm.open(p,false)})
                                DropdownMenuItem(text={Text(mt(fa,"Duplicate","کپی"))},onClick={menu=false;vm.open(p.copy(id=UUID.randomUUID().toString(),name=(p.name.take(90)+mt(fa," copy"," کپی")).take(100)),false)})
                                DropdownMenuItem(text={Text(mt(fa,"Check files","بررسی فایل‌ها"))},onClick={menu=false;audit=p})
                                DropdownMenuItem(text={Text(mt(fa,"Reset order","بازنشانی ترتیب"))},onClick={menu=false;reset=p})
                                DropdownMenuItem(text={Text(mt(fa,"Delete","حذف"),color=MaterialTheme.colorScheme.error)},onClick={menu=false;delete=p})
                            }
                        }
                    }
                }
            }
            if(!loadingLists&&playlists.isEmpty())item{Text(mt(fa,"Create a playlist, choose songs from your phone, then save. You can use it in any alarm.","یک پلی‌لیست بساز، آهنگ‌های گوشی را انتخاب و ذخیره کن. سپس می‌توانی آن را در هر زنگ استفاده کنی."))}
            if(!loadingLists&&playlists.isNotEmpty()&&playlists.none{it.name.contains(listQuery,true)})item{Text(mt(fa,"No matching playlists.","پلی‌لیستی با این نام پیدا نشد."))}
        }
    }else{
        Row(verticalAlignment=Alignment.CenterVertically){
            TextButton(onClick={back()},enabled=!saving){Text(mt(fa,"Back","بازگشت"))}
            Column(Modifier.weight(1f)){
                Text(when(vm.page){MusicPage.SELECT->mt(fa,"Choose tracks","انتخاب آهنگ‌ها");MusicPage.SETTINGS->mt(fa,"Playback settings","تنظیم پخش");MusicPage.TRACKS->mt(fa,"Playlist","پلی‌لیست");MusicPage.CLIP->mt(fa,"Edit clip","ویرایش بازه");MusicPage.DEFAULT_CLIP->mt(fa,"Default clip","بازه پیش‌فرض");MusicPage.BULK_CLIP->mt(fa,"Edit selected clips","ویرایش گروهی");else->""},style=MaterialTheme.typography.titleMedium)
                Text("${vm.entries.size} "+mt(fa,"tracks selected","آهنگ انتخاب شده"),style=MaterialTheme.typography.labelSmall)
            }
        }
        holder.SaveableStateProvider(stateKey(vm.page)){
            when(vm.page){
                MusicPage.SELECT->SelectTracks(fa,vm,library,available,availabilityKnown,granted,loading,error,
                    singleTrack=singleTrack,onQuickSave=if(singleTrack){{vm.entries.firstOrNull()?.let{vm.name=it.track.title.ifBlank{mt(fa,"Alarm song","آهنگ بیدارباش")}.take(100);save()}}}else null,
                    onPermission={launcher.launch(LocalMusic.permission())},onRefresh={granted=LocalMusic.allowed(c);refresh++},
                    onSettings={runCatching{c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+c.packageName)))}})
                MusicPage.SETTINGS->PlaybackSettings(fa,vm)
                MusicPage.TRACKS->TrackReview(fa,vm,available,availabilityKnown,saving,onSave={save()})
                MusicPage.CLIP->{
                    val entry=vm.entries.firstOrNull{it.track.uri==vm.editingUri}
                    if(entry==null){LaunchedEffect(Unit){leaveClip()}}
                    else key(entry.track.uri){FullClipEditor(fa,entry.track,entry.rule?:vm.defaultRule,onClose={leaveClip()},
                        onReset=if(entry.rule!=null){{vm.entries=PlaylistEditing.apply(vm.entries,setOf(entry.track.uri),null);leaveClip()}}else null,
                        onSave={vm.entries=PlaylistEditing.apply(vm.entries,setOf(entry.track.uri),it);leaveClip()})}
                }
                MusicPage.DEFAULT_CLIP->FullClipEditor(fa,null,vm.defaultRule,onClose={leaveClip()},onSave={vm.defaultRule=it;leaveClip()})
                MusicPage.BULK_CLIP->FullClipEditor(fa,null,vm.defaultRule,onClose={leaveClip()},onSave={vm.entries=PlaylistEditing.apply(vm.entries,vm.bulkIds,it);vm.bulkIds=emptySet();leaveClip()})
                else->Unit
            }
        }
    }
    if(feedback.isNotBlank())Text(feedback,style=MaterialTheme.typography.bodySmall)
    if(saving)LinearProgressIndicator(Modifier.fillMaxWidth())
    if(discard)AlertDialog(onDismissRequest={discard=false},title={Text(mt(fa,"Discard unsaved changes?","تغییرات ذخیره‌نشده حذف شوند؟"))},
        text={Text(mt(fa,"The saved playlist will not change.","پلی‌لیست ذخیره‌شده تغییری نمی‌کند."))},
        confirmButton={TextButton(onClick={discard=false;close()}){Text(mt(fa,"Discard","حذف تغییرات"))}},dismissButton={TextButton(onClick={discard=false}){Text(mt(fa,"Keep editing","ادامه ویرایش"))}})
    if(merge)MergePlaylists(fa,playlists,{merge=false}){p->merge=false;vm.open(p,false)}
    audit?.let{p->PlaylistAudit(fa,p){audit=null}}
    audition?.let{p->PlaylistAudition(fa,p){audition=null}}
    reset?.let{p->AlertDialog(onDismissRequest={reset=null},title={Text(mt(fa,"Reset playback selection?","تاریخچه انتخاب آهنگ بازنشانی شود؟"))},text={Text(mt(fa,"Only the playlist selection cursor resets. Wake history stays unchanged.","فقط ترتیب انتخاب آهنگ بازنشانی می‌شود؛ سابقه بیدارباش محفوظ است."))},confirmButton={TextButton(onClick={runCatching{MusicStore.resetSelection(c,p.id)}.onFailure{feedback=mt(fa,"Reset failed","بازنشانی ناموفق")};reset=null}){Text(mt(fa,"Reset","بازنشانی"))}},dismissButton={TextButton(onClick={reset=null}){Text(mt(fa,"Cancel","انصراف"))}})}
    delete?.let{p->AlertDialog(onDismissRequest={delete=null},title={Text(mt(fa,"Delete playlist?","پلی‌لیست حذف شود؟"))},
        text={val users=remember(p.id){playlistUsers(c,p.id)};Text(p.name+"\n"+mt(fa,"Alarms using it will use fallback sound.","زنگ‌های متصل از صدای جایگزین استفاده می‌کنند.")+"\n"+users.size+" · "+users.take(12).joinToString("، "))},
        confirmButton={TextButton(onClick={delete=null;scope.launch{
            try{withContext(Dispatchers.IO){MusicStore.delete(c,p.id)};feedback=mt(fa,"Deleted","حذف شد")}
            catch(e:CancellationException){throw e}catch(_:Exception){feedback=mt(fa,"Delete failed","حذف ناموفق")}
        }}){Text(mt(fa,"Delete","حذف"))}},dismissButton={TextButton(onClick={delete=null}){Text(mt(fa,"Cancel","انصراف"))}})}
}

@Composable private fun ColumnScope.SelectTracks(fa:Boolean,vm:MusicDraftModel,library:List<Track>,available:Set<String>,known:Boolean,
    granted:Boolean,loading:Boolean,error:Boolean,singleTrack:Boolean=false,onQuickSave:(()->Unit)?=null,onPermission:()->Unit,onRefresh:()->Unit,onSettings:()->Unit){
    fun toggleTrack(t:Track){if(singleTrack)vm.entries=if(vm.entries.any{it.track.uri==t.uri})emptyList()else listOf(PlaylistEntry(t)) else vm.toggle(t)}
    var filters by rememberSaveable{mutableStateOf(false)}
    var confirmClear by remember{mutableStateOf(false)}
    val selected=remember(vm.entries){vm.entries.associateBy{it.track.uri}}
    val catalog=remember(library,vm.entries){(library+vm.entries.map{it.track}).distinctBy{it.uri}}
    val groups=remember(catalog,vm.group){catalog.map{PlaylistEditing.group(it,vm.group)}.distinct().sorted()}
    val filtered=remember(catalog,vm.query,vm.group,vm.groupValue,vm.sort,vm.selectedOnly,vm.entries){
        PlaylistEditing.filter(if(vm.selectedOnly)vm.entries.map{it.track}else catalog,vm.query,vm.group,vm.groupValue,vm.sort)
    }
    val state=rememberLazyListState()
    LazyActionPage(Modifier.weight(1f),state=state,actions={
    if(singleTrack&&onQuickSave!=null){
        NeoButton(onClick=onQuickSave,enabled=vm.entries.size==1,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(mt(fa,"Use selected song","انتخاب این آهنگ برای زنگ"))}
        NeoOutlinedButton(onClick={vm.entries.firstOrNull()?.let{vm.name=it.track.title.ifBlank{mt(fa,"Alarm song","آهنگ بیدارباش")}.take(100);vm.edit(it.track.uri)}},enabled=vm.entries.size==1,modifier=Modifier.fillMaxWidth()){Text(mt(fa,"Choose section & preview","انتخاب بخش آهنگ و پیش‌نمایش"))}
    }else NeoButton(onClick={vm.page=MusicPage.TRACKS},enabled=vm.entries.isNotEmpty(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){
        Text(mt(fa,"Continue with ${vm.entries.size} tracks","ادامه با ${vm.entries.size} آهنگ"))
    }
    },header={
    OutlinedTextField(vm.query,{vm.query=it},singleLine=true,label={Text(mt(fa,"Search songs, artists, albums","جست‌وجوی آهنگ، خواننده، آلبوم"))},modifier=Modifier.fillMaxWidth(),trailingIcon={
        if(vm.query.isNotEmpty())IconButton(onClick={vm.query=""}){Icon(Icons.Default.Close,contentDescription=mt(fa,"Clear search","پاک کردن جست‌وجو"))}
    })
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        FilterChip(vm.selectedOnly,{vm.selectedOnly=!vm.selectedOnly},label={Text(mt(fa,"Selected","انتخاب‌شده‌ها"))})
        NeoOutlinedButton(onClick={filters=true}){Text(mt(fa,"Filters","فیلترها"))}
        Spacer(Modifier.weight(1f))
        Text("${filtered.size}",style=MaterialTheme.typography.labelMedium)
    }
    if(!granted){
        Text(mt(fa,"Allow access to local audio. Previous selections are retained.","مجوز آهنگ‌های گوشی را فعال کن؛ انتخاب‌های قبلی حفظ می‌شوند."),style=MaterialTheme.typography.bodySmall)
        Row{TextButton(onClick=onPermission){Text(mt(fa,"Allow","مجوز"))};TextButton(onClick=onSettings){Text(mt(fa,"Settings","تنظیمات"))};TextButton(onClick=onRefresh){Text(mt(fa,"Recheck","بررسی"))}}
    }else if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
    else if(error)Text(mt(fa,"Library could not be read. Use Refresh in filters.","خواندن کتابخانه ناموفق بود؛ از فیلترها تازه‌سازی کن."),color=MaterialTheme.colorScheme.error)
    if(!singleTrack)DisclosureSection(mt(fa,"Select multiple songs","انتخاب گروهی آهنگ‌ها")){
        TextButton(onClick={vm.entries=PlaylistEditing.select(vm.entries,filtered)},enabled=filtered.isNotEmpty()){Text(mt(fa,"Select all results","انتخاب همه نتایج"))}
        TextButton(onClick={confirmClear=true},enabled=filtered.any{it.uri in selected}){Text(mt(fa,"Clear selected results","لغو انتخاب نتایج"))}
    }
    }){
        items(filtered,key={it.uri}){t->
            val entry=selected[t.uri]
            val selection=if(singleTrack)Modifier.selectable(entry!=null,role=Role.RadioButton,onClick={toggleTrack(t)})
                else Modifier.toggleable(entry!=null,role=Role.Checkbox,onValueChange={toggleTrack(t)})
            Row(Modifier.fillMaxWidth().heightIn(min=66.dp).then(selection).padding(vertical=8.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                if(singleTrack)RadioButton(entry!=null,null)else Checkbox(entry!=null,onCheckedChange=null)
                Column(Modifier.weight(1f)){
                    Text(t.title.ifBlank{mt(fa,"Untitled","بدون نام")},maxLines=2,overflow=TextOverflow.Ellipsis)
                    Text(t.artist.ifBlank{mt(fa,"Unknown artist","خواننده نامشخص")}+" · "+duration(t.durationMs),style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                    if(known&&t.uri !in available)Text(mt(fa,"File unavailable","فایل ناموجود"),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
                }
            }
            HorizontalDivider()
        }
        if(filtered.isEmpty()&&!loading)item{Text(mt(fa,"No matching audio files.","آهنگ مطابق جست‌وجو پیدا نشد."),Modifier.padding(12.dp))}
    }
    if(filters)AlertDialog(onDismissRequest={filters=false},title={Text(mt(fa,"Filter library","فیلتر کتابخانه"))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(mt(fa,"Group by","دسته‌بندی"))
            ChoiceMenu(vm.group,MusicGroup.entries,{groupName(it,fa)}){vm.group=it;vm.groupValue=null}
            if(vm.group!=MusicGroup.ALL){
                var groupQuery by remember{mutableStateOf("")}
                OutlinedTextField(groupQuery,{groupQuery=it},singleLine=true,label={Text(mt(fa,"Find group","جست‌وجوی گروه"))})
                val matches=groups.filter{it.contains(groupQuery,true)}
                // Bounded lazy group chooser, not thousands of DropdownMenu rows.
                LazyColumn(Modifier.fillMaxWidth().heightIn(max=180.dp)){
                    item{TextButton(onClick={vm.groupValue=null}){Text(mt(fa,"All groups","همه گروه‌ها"))}}
                    items(matches,key={it}){g->Row(Modifier.fillMaxWidth().clickable{vm.groupValue=g}.heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically){
                        RadioButton(vm.groupValue==g,{vm.groupValue=g});Text(g.ifBlank{mt(fa,"Unknown","نامشخص")})
                    }}
                }
            }
            Text(mt(fa,"Sort","مرتب‌سازی"));ChoiceMenu(vm.sort,MusicSort.entries,{sortName(it,fa)}){vm.sort=it}
            TextButton(onClick={vm.group=MusicGroup.ALL;vm.groupValue=null;vm.sort=MusicSort.TITLE;vm.selectedOnly=false;vm.query=""}){Text(mt(fa,"Reset filters","پاک کردن فیلترها"))}
            TextButton(onClick={onRefresh();filters=false}){Text(mt(fa,"Refresh library","تازه‌سازی کتابخانه"))}
        }
    },confirmButton={TextButton(onClick={filters=false}){Text(mt(fa,"Done","تمام"))}})
    if(confirmClear)AlertDialog(onDismissRequest={confirmClear=false},title={Text(mt(fa,"Remove matching selections?","انتخاب آهنگ‌های این نتایج لغو شود؟"))},
        text={Text(mt(fa,"Only matching tracks are removed from the draft.","فقط آهنگ‌های نتایج فعلی از پیش‌نویس حذف می‌شوند."))},
        confirmButton={TextButton(onClick={vm.entries=PlaylistEditing.clear(vm.entries,filtered.mapTo(hashSetOf()){it.uri});confirmClear=false}){Text(mt(fa,"Remove","حذف"))}},
        dismissButton={TextButton(onClick={confirmClear=false}){Text(mt(fa,"Cancel","انصراف"))}})
}
@Composable private fun ColumnScope.PlaybackSettings(fa:Boolean,vm:MusicDraftModel){
    ScrollActionPage(Modifier.weight(1f),actions={
    NeoButton(onClick={vm.page=MusicPage.TRACKS},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(mt(fa,"Done","پایان تنظیم پخش"))}
    }){
        Text(mt(fa,"Choose how songs are picked","روش انتخاب آهنگ"),style=MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(6.dp)){
            PlayOrder.entries.forEach{order->
                GoalChoice(orderName(order,fa),when(order){
                    PlayOrder.SEQUENTIAL->mt(fa,"Follow your playlist order","طبق ترتیب پلی‌لیست")
                    PlayOrder.SHUFFLE->mt(fa,"May repeat the same song","ممکن است آهنگ تکراری انتخاب شود")
                    PlayOrder.SHUFFLE_NO_REPEAT->mt(fa,"Use every available song before repeating","پیش از تکرار، همه آهنگ‌های موجود انتخاب می‌شوند")
                },vm.order==order,{vm.order=order})
            }
        }
        HorizontalDivider()
        Text(mt(fa,"Default section","بازه پیش‌فرض"),style=MaterialTheme.typography.titleMedium)
        Text(ruleLabel(vm.defaultRule,fa))
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
            FilterChip(vm.defaultRule.mode==SegmentMode.FULL,{vm.defaultRule=ClipRule()},label={Text(mt(fa,"Full","کامل"))})
            FilterChip(vm.defaultRule.mode==SegmentMode.FIRST&&vm.defaultRule.lengthMs==60000L,{vm.defaultRule=ClipRule(SegmentMode.FIRST,60000)},label={Text(mt(fa,"First minute","دقیقه اول"))})
        }
        NeoOutlinedButton(onClick={vm.page=MusicPage.DEFAULT_CLIP},modifier=Modifier.fillMaxWidth()){Text(mt(fa,"More section options","تنظیم دقیق بازه پیش‌فرض"))}
        Text(mt(fa,"Individual overrides are preserved. Reset them in Review if needed.","بازه اختصاصی آهنگ‌ها حفظ می‌شود؛ در مرحله بررسی می‌توانی آن‌ها را بازنشانی کنی."),style=MaterialTheme.typography.bodySmall)
        Text(mt(fa,"When a section ends","پس از پایان بازه"),style=MaterialTheme.typography.titleMedium)
        ChoiceMenu(vm.end,EndBehavior.entries,{if(it==EndBehavior.REPEAT)mt(fa,"Repeat this section","تکرار همین بازه")else mt(fa,"Play next song","آهنگ بعدی")}){vm.end=it}
    }

}
@Composable private fun ColumnScope.TrackReview(fa:Boolean,vm:MusicDraftModel,available:Set<String>,known:Boolean,saving:Boolean,onSave:()->Unit){
    var multi by rememberSaveable{mutableStateOf(false)}
    var reorder by rememberSaveable{mutableStateOf(false)}
    var manageTracks by rememberSaveable{mutableStateOf(false)}
    var askReset by remember{mutableStateOf(false)}
    var askRemove by remember{mutableStateOf(false)}
    val tracks=remember(vm.entries,vm.trackQuery){PlaylistEditing.filter(vm.entries.map{it.track},vm.trackQuery,sort=MusicSort.PLAYLIST)}
    val byId=remember(vm.entries){vm.entries.associateBy{it.track.uri}}
    LazyActionPage(Modifier.weight(1f),actions={
    NeoButton(onClick=onSave,enabled=vm.name.isNotBlank()&&vm.entries.isNotEmpty()&&!saving,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(mt(fa,"Save playlist","ذخیره پلی‌لیست"))}
    },header={
    OutlinedTextField(vm.name,{vm.name=it.take(100)},label={Text(mt(fa,"Playlist name","نام پلی‌لیست"))},singleLine=true,enabled=!saving,modifier=Modifier.fillMaxWidth())
    Text(ruleLabel(vm.defaultRule,fa)+" · "+orderName(vm.order,fa),style=MaterialTheme.typography.bodySmall)
    ActionPair(mt(fa,"Add songs","افزودن آهنگ"),{vm.page=MusicPage.SELECT},mt(fa,"Playback settings","تنظیم پخش"),{vm.page=MusicPage.SETTINGS},!saving,!saving)
    DisclosureHeader(mt(fa,"Find and manage tracks","جست‌وجو و مدیریت آهنگ‌ها"),
        if(vm.trackQuery.isNotBlank())mt(fa,"Filtered: ${tracks.size}","نتایج فیلتر: ${tracks.size}")else mt(fa,"${vm.entries.size} tracks","${vm.entries.size} آهنگ"),manageTracks){
        if(!saving){
            manageTracks=!manageTracks
            if(!manageTracks){vm.trackQuery="";multi=false;reorder=false;vm.bulkIds=emptySet()}
        }
    }
    if(manageTracks){
        OutlinedTextField(vm.trackQuery,{vm.trackQuery=it},label={Text(mt(fa,"Find in playlist","جست‌وجو در پلی‌لیست"))},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!saving)
        CheckOption(mt(fa,"Bulk edit","ویرایش گروهی"),multi,{multi=it;reorder=false;if(!multi)vm.bulkIds=emptySet()},!saving)
        CheckOption(mt(fa,"Reorder tracks","تغییر ترتیب آهنگ‌ها"),reorder,{reorder=it;multi=false;vm.bulkIds=emptySet()},!saving)
    }
    if(multi){
        Row{TextButton(onClick={vm.bulkIds=vm.bulkIds+tracks.map{it.uri}},enabled=!saving){Text(mt(fa,"Select results","انتخاب نتایج"))};TextButton(onClick={vm.bulkIds=emptySet()},enabled=!saving){Text(mt(fa,"Clear","لغو"))}}
        Text(mt(fa,"${vm.bulkIds.size} selected","${vm.bulkIds.size} آهنگ انتخاب شده"),style=MaterialTheme.typography.labelMedium)
        Row{
            TextButton(onClick={vm.page=MusicPage.BULK_CLIP},enabled=vm.bulkIds.isNotEmpty()&&!saving){Text(mt(fa,"Set range","تنظیم بازه"))}
            TextButton(onClick={askReset=true},enabled=vm.bulkIds.isNotEmpty()&&!saving){Text(mt(fa,"Use default","پیش‌فرض"))}
            TextButton(onClick={askRemove=true},enabled=vm.bulkIds.isNotEmpty()&&!saving){Text(mt(fa,"Remove","حذف"))}
        }
    }
    }){
        items(tracks,key={it.uri}){t->
            val e=byId.getValue(t.uri)
            NeoPanel(Modifier.fillMaxWidth()){
                Row(Modifier.fillMaxWidth().heightIn(min=72.dp).clickable(enabled=!saving){
                    if(multi)vm.bulkIds=if(t.uri in vm.bulkIds)vm.bulkIds-t.uri else vm.bulkIds+t.uri
                    else vm.edit(t.uri)
                }.padding(8.dp),verticalAlignment=Alignment.CenterVertically){
                    if(multi)Checkbox(t.uri in vm.bulkIds,onCheckedChange=null,enabled=!saving)
                    Column(Modifier.weight(1f).padding(horizontal=6.dp)){
                        Text(t.title,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Text(t.artist+" · "+duration(t.durationMs),style=MaterialTheme.typography.bodySmall,maxLines=1)
                        Text(ruleLabel(e.rule?:vm.defaultRule,fa),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelMedium)
                        if(e.rule!=null)Text(mt(fa,"Custom override","بازه اختصاصی"),style=MaterialTheme.typography.labelSmall)
                        if(known&&t.uri !in available)Text(mt(fa,"File unavailable","فایل ناموجود"),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
                    }
                    if(!multi&&!reorder)TextButton(onClick={vm.edit(t.uri)},enabled=!saving){Text(mt(fa,"Edit","ویرایش"))}
                    if(reorder)Column{
                        IconButton(onClick={vm.entries=PlaylistEditing.move(vm.entries,t.uri,-1)},enabled=!saving&&vm.entries.firstOrNull()?.track?.uri!=t.uri,modifier=Modifier.semantics{contentDescription=mt(fa,"Move track up","انتقال آهنگ به بالا")}){Text("↑")}
                        IconButton(onClick={vm.entries=PlaylistEditing.move(vm.entries,t.uri,1)},enabled=!saving&&vm.entries.lastOrNull()?.track?.uri!=t.uri,modifier=Modifier.semantics{contentDescription=mt(fa,"Move track down","انتقال آهنگ به پایین")}){Text("↓")}
                    }
                }
            }
        }
        if(tracks.isEmpty())item{Text(mt(fa,"No tracks to show. Add tracks first.","آهنگی برای نمایش نیست؛ ابتدا آهنگ اضافه کن."))}
    }
    if(askReset)AlertDialog(onDismissRequest={askReset=false},title={Text(mt(fa,"Reset selected clip settings?","بازه اختصاصی انتخاب‌ها پاک شود؟"))},text={Text(mt(fa,"Selected tracks will use the playlist default.","آهنگ‌های منتخب از پیش‌فرض پلی‌لیست استفاده می‌کنند."))},confirmButton={TextButton(onClick={vm.entries=PlaylistEditing.apply(vm.entries,vm.bulkIds,null);askReset=false;vm.bulkIds=emptySet()}){Text(mt(fa,"Apply","اعمال"))}},dismissButton={TextButton(onClick={askReset=false}){Text(mt(fa,"Cancel","انصراف"))}})
    if(askRemove)AlertDialog(onDismissRequest={askRemove=false},title={Text(mt(fa,"Remove selected tracks?","آهنگ‌های منتخب حذف شوند؟"))},text={Text(mt(fa,"Audio files on your phone are not deleted.","فایل‌های صوتی گوشی حذف نمی‌شوند."))},confirmButton={TextButton(onClick={vm.entries=PlaylistEditing.clear(vm.entries,vm.bulkIds);vm.bulkIds=emptySet();askRemove=false}){Text(mt(fa,"Remove","حذف"))}},dismissButton={TextButton(onClick={askRemove=false}){Text(mt(fa,"Cancel","انصراف"))}})
}
@Composable internal fun <T> ChoiceMenu(value:T,options:List<T>,label:(T)->String,onSelect:(T)->Unit){
    var open by remember{mutableStateOf(false)}
    Box{
        NeoOutlinedButton(onClick={open=true}){Text(label(value)+" ▾",maxLines=1,overflow=TextOverflow.Ellipsis)}
        DropdownMenu(expanded=open,onDismissRequest={open=false}){
            options.forEach{v->DropdownMenuItem(text={Text(label(v))},onClick={onSelect(v);open=false})}
        }
    }
}
