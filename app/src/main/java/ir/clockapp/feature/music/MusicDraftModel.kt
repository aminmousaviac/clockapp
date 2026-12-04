package ir.clockapp.feature.music

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import ir.clockapp.engine.music.*

enum class MusicPage { LIBRARY,SELECT,SETTINGS,TRACKS,CLIP,DEFAULT_CLIP,BULK_CLIP }
/** Activity-scoped draft survives rotation, never saves a half-edited playlist to the real store. */
class MusicDraftModel:ViewModel(){
    var session by mutableIntStateOf(0)
        private set
    var original by mutableStateOf<Playlist?>(null)
        private set
    var name by mutableStateOf("")
    var entries by mutableStateOf<List<PlaylistEntry>>(emptyList())
    var defaultRule by mutableStateOf(ClipRule())
    var order by mutableStateOf(PlayOrder.SHUFFLE_NO_REPEAT)
    var end by mutableStateOf(EndBehavior.REPEAT)
    var page by mutableStateOf(MusicPage.LIBRARY)
    var editingUri by mutableStateOf<String?>(null)
    var bulkIds by mutableStateOf<Set<String>>(emptySet())
    var query by mutableStateOf("")
    var group by mutableStateOf(MusicGroup.ALL)
    var groupValue by mutableStateOf<String?>(null)
    var sort by mutableStateOf(MusicSort.TITLE)
    var selectedOnly by mutableStateOf(false)
    var trackQuery by mutableStateOf("")
    val editing get()=original!=null
    fun open(p:Playlist,new:Boolean){
        session++
        original=p;name=p.name;entries=p.entries;defaultRule=p.defaultRule;order=p.order;end=p.endBehavior
        query="";group=MusicGroup.ALL;groupValue=null;sort=MusicSort.TITLE;selectedOnly=false;trackQuery="";bulkIds=emptySet();editingUri=null
        page=if(new)MusicPage.SELECT else MusicPage.TRACKS
    }
    fun build():Playlist?=original?.let{p->if(name.isBlank()||entries.isEmpty())null else Playlist(p.id,name.trim(),entries,defaultRule,order,end)}
    val dirty get()=original?.let{it.name!=name||it.entries!=entries||it.defaultRule!=defaultRule||it.order!=order||it.endBehavior!=end}?:false
    fun close(){original=null;entries=emptyList();editingUri=null;bulkIds=emptySet();page=MusicPage.LIBRARY}
    fun toggle(t:Track){entries=if(entries.any{it.track.uri==t.uri})PlaylistEditing.clear(entries,setOf(t.uri))else PlaylistEditing.select(entries,listOf(t))}
    fun edit(uri:String){editingUri=uri;page=MusicPage.CLIP}
    fun back(){
        page=when(page){MusicPage.CLIP,MusicPage.BULK_CLIP->MusicPage.TRACKS;MusicPage.DEFAULT_CLIP->MusicPage.SETTINGS
            MusicPage.SETTINGS,MusicPage.SELECT->MusicPage.TRACKS;else->MusicPage.LIBRARY}
    }
}
