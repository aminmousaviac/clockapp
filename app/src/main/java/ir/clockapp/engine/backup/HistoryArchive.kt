package ir.clockapp.engine.backup

import android.content.Context
import android.util.AtomicFile
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.music.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.insights.InsightUpdates
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID

data class RecordedHistory(val alarms:List<AlarmEvent>,val wakes:List<WakeEvent>,val music:List<MusicPlaybackEvent>,val challenges:List<ChallengeEvent>,val liveCapped:Boolean=false)

/** Imported history is an inert archive, never part of the alarm journal or XP event ingestion.
 * Source IDs are namespaced only for reporting, preserving occurrence/session links. */
object HistoryArchive{
    private const val MAX_BYTES=8*1024*1024
    private const val MAX_ROWS=40_000
    private const val MAX_SOURCES=32
    private val fields=listOf("alarms","wakes","music","challenges")
    @Synchronized private fun identity(c:Context):String{
        val p=c.getSharedPreferences("sepideh_transfer_identity",Context.MODE_PRIVATE)
        val old=p.getString("origin",null)
        if(old!=null)return UUID.fromString(old).toString()
        return UUID.randomUUID().toString().also{check(p.edit().putString("origin",it).commit())}
    }
    private fun file(c:Context)=AtomicFile(File(c.filesDir,"sepideh_imported_history_v1.json"))
    private fun arr(vararg values:Any?)=JSONArray().apply{values.forEach{put(it?:JSONObject.NULL)}}
    private fun array(values:List<JSONArray>)=JSONArray().apply{values.forEach{put(it)}}
    private fun text(a:JSONArray,i:Int,max:Int=4096):String{
        val v=a.get(i);require(v is String&&v.length<=max);return v
    }
    private fun nullable(a:JSONArray,i:Int)=if(a.isNull(i))null else text(a,i)
    private fun number(a:JSONArray,i:Int):Long{
        val v=a.get(i);require(v is Int||v is Long);return (v as Number).toLong().also{require(it>=0)}
    }
    private fun index(a:JSONArray,i:Int)=number(a,i).also{require(it<=100)}.toInt()
    private fun flag(a:JSONArray,i:Int):Boolean{val v=a.get(i);require(v is Boolean);return v}
    private fun live(c:Context):RecordedHistory{
        val a=AlarmEngine.events(c);val w=WakeStore.events(c);val m=MusicStore.playbackHistory(c);val ch=ChallengeStore.events(c)
        return RecordedHistory(a.filter{!it.timer&&!it.test},w,m,ch,listOf(a.size,w.size,m.size,ch.size).any{it>=2000})
    }
    private fun encode(h:RecordedHistory)=JSONObject()
        .put("alarms",array(h.alarms.map{arr(it.id,it.scheduledAt,it.recordedAt,it.outcome.name,it.profileId,it.session,it.checkIndex,it.timer,it.test,it.kind?.name)}))
        .put("wakes",array(h.wakes.map{arr(it.profileId,it.title,it.session,it.checkIndex,it.outcome,it.at,it.targetAt)}))
        .put("music",array(h.music.map{arr(it.occurrence,it.playlistId,it.uri,it.title,it.startMs,it.endMs,it.readyAt)}))
        .put("challenges",array(h.challenges.map{arr(it.occurrence,it.profileId,it.kind?.name,it.outcome,it.durationMs,it.at)}))
    private fun <T> read(j:JSONObject,key:String,n:Int,decode:(JSONArray)->T):List<T>{
        val a=j.getJSONArray(key);require(a.length()<=MAX_ROWS)
        return List(a.length()){i->a.getJSONArray(i).let{require(it.length()==n);decode(it)}}
    }
    private fun decode(j:JSONObject):RecordedHistory{
        require(j.keys().asSequence().toSet()==fields.toSet())
        return RecordedHistory(
            read(j,"alarms",10){a->AlarmEvent(number(a,0).also{require(it>0)},number(a,1),number(a,2),AlarmOutcome.valueOf(text(a,3)),nullable(a,4),nullable(a,5),index(a,6),flag(a,7),flag(a,8),nullable(a,9)?.let(AlarmKind::valueOf))},
            read(j,"wakes",7){a->WakeEvent(text(a,0),text(a,1),text(a,2),index(a,3),text(a,4,50),number(a,5),number(a,6))},
            read(j,"music",7){a->MusicPlaybackEvent(text(a,0),text(a,1),text(a,2),text(a,3),number(a,4),number(a,5),number(a,6))},
            read(j,"challenges",6){a->ChallengeEvent(text(a,0),nullable(a,1),nullable(a,2)?.let(ChallengeKind::valueOf),text(a,3,50),number(a,4),number(a,5))}
        )
    }
    fun count(j:JSONObject):Int=j.keys().asSequence().sumOf{key->fields.sumOf{j.getJSONObject(key).getJSONArray(it).length()}}
    fun validate(j:JSONObject){
        require(j.length()<=MAX_SOURCES&&count(j)<=MAX_ROWS&&j.toString().toByteArray(Charsets.UTF_8).size<=MAX_BYTES)
        j.keys().forEach{key->require(UUID.fromString(key).toString()==key);decode(j.getJSONObject(key))}
    }
    @Synchronized private fun stored(c:Context):JSONObject{
        val f=file(c)
        val inputStream=try{f.openRead()}catch(e:java.io.FileNotFoundException){if(!f.baseFile.exists())return JSONObject() else throw e}
        val raw=inputStream.use{input->
            val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
            while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=MAX_BYTES);out.write(buffer,0,n)}
            out.toString("UTF-8")
        }
        return JSONObject(raw).also(::validate)
    }
    internal fun mergeRecords(a:RecordedHistory,b:RecordedHistory)=RecordedHistory(
        (a.alarms+b.alarms).distinct(),(a.wakes+b.wakes).distinct(),(a.music+b.music).distinct(),
        (a.challenges+b.challenges).distinct(),a.liveCapped||b.liveCapped)
    private fun mergeSource(old:JSONObject?,incoming:JSONObject):JSONObject{
        val next=JSONObject()
        fields.forEach{key->
            val existing=old?.optJSONArray(key)?:JSONArray();val added=incoming.getJSONArray(key)
            val unique=linkedMapOf<String,JSONArray>()
            for(a in listOf(existing,added))for(i in 0 until a.length()){
                val row=a.getJSONArray(i);unique[row.toString()]=row
            }
            next.put(key,array(unique.values.toList()))
        }
        return next
    }
    fun snapshot(c:Context):JSONObject{
        val source=identity(c);val local=encode(live(c));val j=stored(c)
        j.put(source,mergeSource(j.optJSONObject(source),local));validate(j);return j
    }
    @Synchronized fun restore(c:Context,incoming:JSONObject):Int{
        validate(incoming)
        val current=stored(c);val before=count(current)
        // Keep same-origin history too. Exact duplicates are suppressed in the report view.
        incoming.keys().forEach{source->
            current.put(source,mergeSource(current.optJSONObject(source),incoming.getJSONObject(source)))
        }
        validate(current)
        val bytes=current.toString().toByteArray(Charsets.UTF_8)
        val atomic=file(c);val out=atomic.startWrite()
        try{out.write(bytes);atomic.finishWrite(out)}catch(e:Exception){atomic.failWrite(out);throw e}
        InsightUpdates.changed()
        return count(current)-before
    }
    private fun hashed(s:String)=MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
    private fun namespaced(source:String,h:RecordedHistory):RecordedHistory{
        val ids=hashMapOf<Long,Long>()
        fun id(id:Long)=ids.getOrPut(id){-(ByteBuffer.wrap(hashed("$source/$id")).long and Long.MAX_VALUE).coerceAtLeast(1)}
        fun p(v:String?)=v?.let{"archive:$source:$it"}
        fun session(v:String?)=v?.let{"$source/$it"}
        fun occurrence(v:String):String{
            val parts=v.split('/')
            val old=parts.firstOrNull()?.toLongOrNull()
            return if(parts.size==3&&old!=null) "${id(old)}/${parts[1]}/${parts[2]}" else "archive:$source:$v"
        }
        return RecordedHistory(h.alarms.map{it.copy(id=id(it.id),profileId=p(it.profileId),session=session(it.session))},
            h.wakes.map{it.copy(profileId=requireNotNull(p(it.profileId)),session=requireNotNull(session(it.session)))},
            h.music.map{it.copy(occurrence=occurrence(it.occurrence),playlistId="$source/${it.playlistId}",uri="$source/${it.uri}")},
            h.challenges.map{it.copy(occurrence=occurrence(it.occurrence),profileId=p(it.profileId))})
    }
    /** Only report screens read this combined view. Historical rows can never trigger a new reward. */
    fun combined(c:Context):RecordedHistory{
        val current=live(c);val archived=stored(c);val origin=identity(c)
        val local=archived.optJSONObject(origin)?.let{mergeRecords(decode(it),current)}?:current
        val all=archived.keys().asSequence().filter{it!=origin}.map{source->namespaced(source,decode(archived.getJSONObject(source)))}.toList()+local
        return RecordedHistory(all.flatMap{it.alarms},all.flatMap{it.wakes},all.flatMap{it.music},all.flatMap{it.challenges},current.liveCapped)
    }
}
