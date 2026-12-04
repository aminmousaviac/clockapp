package ir.clockapp.engine.music

import java.util.Locale
import kotlin.math.roundToLong

enum class MusicGroup { ALL,FOLDER,ARTIST,ALBUM }
enum class MusicSort { TITLE,ARTIST,DURATION,PLAYLIST }
object PlaylistEditing{
    fun group(t:Track,g:MusicGroup)=when(g){MusicGroup.ALL->"";MusicGroup.FOLDER->t.folder;MusicGroup.ARTIST->t.artist;MusicGroup.ALBUM->t.album}
    fun filter(tracks:List<Track>,query:String,group:MusicGroup=MusicGroup.ALL,value:String?=null,sort:MusicSort=MusicSort.TITLE):List<Track>{
        val q=query.trim().split(Regex("\\s+")).filter{it.isNotBlank()}
        val result=tracks.filter{t->(value==null||PlaylistEditing.group(t,group)==value)&&q.all{word->listOf(t.title,t.artist,t.album,t.folder).any{it.contains(word,true)}}}
        return when(sort){MusicSort.PLAYLIST->result;MusicSort.TITLE->result.sortedBy{it.title.lowercase(Locale.ROOT)}
            MusicSort.ARTIST->result.sortedWith(compareBy({it.artist.lowercase(Locale.ROOT)},{it.title.lowercase(Locale.ROOT)}))
            MusicSort.DURATION->result.sortedBy{it.durationMs}}
    }
    fun select(entries:List<PlaylistEntry>,tracks:List<Track>):List<PlaylistEntry>{
        val map=LinkedHashMap<String,PlaylistEntry>()
        entries.forEach{map[it.track.uri]=it}
        tracks.forEach{map.putIfAbsent(it.uri,PlaylistEntry(it))}
        return map.values.toList()
    }
    fun clear(entries:List<PlaylistEntry>,uris:Set<String>)=entries.filterNot{it.track.uri in uris}
    fun move(entries:List<PlaylistEntry>,uri:String,delta:Int):List<PlaylistEntry>{
        val i=entries.indexOfFirst{it.track.uri==uri};val j=i+delta
        if(i<0||j !in entries.indices)return entries
        return entries.toMutableList().apply{java.util.Collections.swap(this,i,j)}
    }
    fun apply(entries:List<PlaylistEntry>,uris:Set<String>,rule:ClipRule?)=entries.map{if(it.track.uri in uris)it.copy(rule=rule)else it}
    fun parseTime(raw:String):Long?{
        val s=raw.trim().map{c->when(c){in '۰'..'۹'->'0'+(c-'۰');in '٠'..'٩'->'0'+(c-'٠');'٫'->'.';else->c}}.joinToString("")
        val parts=s.split(':')
        if(parts.size !in 1..3||parts.any{it.isBlank()})return null
        val numbers=parts.map{it.toDoubleOrNull()?.takeIf{n->n.isFinite()&&n>=0}?:return null}
        if(parts.size>1&&(numbers.drop(1).any{it>=60}||numbers.dropLast(1).any{it%1!=0.0}))return null
        val total=numbers.fold(0.0){a,b->a*60+b}
        return total.takeIf{it<=604800}?.let{(it*1000).roundToLong()}
    }
    fun timeText(ms:Long):String{
        val s=ms/1000;val fraction=ms%1000
        val base=if(s>=3600)String.format(Locale.ROOT,"%d:%02d:%02d",s/3600,s/60%60,s%60)else String.format(Locale.ROOT,"%d:%02d",s/60,s%60)
        return if(fraction==0L)base else base+"."+String.format(Locale.ROOT,"%03d",fraction).trimEnd('0')
    }
    fun range(start:Long,end:Long,duration:Long):Clip{
        require(duration>0)
        val a=start.coerceIn(0,duration-1)
        return Clip(a,end.coerceIn(a+1,duration))
    }
}
