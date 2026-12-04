package ir.clockapp.engine.backup

import android.content.Context
import android.net.Uri
import ir.clockapp.ClockApplication
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.calendar.ClockOptionsStore
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.music.*
import ir.clockapp.engine.smartwake.WakeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class RestoreResult(val alarms:Int,val profiles:Int,val playlists:Int,val qr:Int,val missingTracks:Int,val failures:Int)
object BackupManager{
    private fun zones(c:Context)=c.getSharedPreferences("world_clock_v1",Context.MODE_PRIVATE)
    suspend fun export(c:Context,uri:Uri)=withContext(Dispatchers.IO){
        val settings=(c.applicationContext as ClockApplication).settings.values.first()
        val state=AlarmEngine.state(c)
        val data=BackupData(settings,ClockOptionsStore.read(c),zones(c).getString("zones","Asia/Tehran,Europe/Berlin,America/New_York,Asia/Tokyo")!!.split(',').filter{it.isNotBlank()},
            state.alarms.filter{!it.test&&it.profileId==null&&it.timerDurationMs==0L}.map{a->
                SavedAlarm(a,AlarmEngine.label(c,a.id),MusicStore.alarmPlaylist(c,a.id),ChallengeStore.config(c,"a_${a.id}"))},
            WakeStore.profiles(c).map{p->SavedProfile(p,ChallengeStore.config(c,"p_${p.id}"),ChallengeStore.config(c,"check_p_${p.id}"))},
            MusicStore.playlists(c),ChallengeStore.targets(c))
        val bytes=BackupCodec.encode(data).toByteArray(Charsets.UTF_8);require(bytes.size<=BackupCodec.MAX_BYTES)
        requireNotNull(c.contentResolver.openOutputStream(uri,"w")).use{it.write(bytes)}
    }
    suspend fun read(c:Context,uri:Uri):BackupData=withContext(Dispatchers.IO){
        val out=ByteArrayOutputStream()
        requireNotNull(c.contentResolver.openInputStream(uri)).use{input->
            val buf=ByteArray(8192)
            while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=BackupCodec.MAX_BYTES);out.write(buf,0,n)}
        }
        BackupCodec.decode(out.toString("UTF-8"))
    }
    // Merge as new objects with new IDs. All imported alarms/profiles are disabled.
    suspend fun restore(c:Context,d:BackupData,appearance:Boolean):RestoreResult=withContext(Dispatchers.IO){
        require(MusicStore.unlocked(c))
        var alarms=0;var profiles=0;var playlists=0;var qr=0;var missing=0;var failures=0
        val qrMap=mutableMapOf<String,String>();val playlistMap=mutableMapOf<String,String>()
        fun id()=UUID.randomUUID().toString()
        d.qr.forEach{q->
            val target=q.copy(id=id(),active=false)
            runCatching{ChallengeStore.importTarget(c,target)}.onSuccess{qrMap[q.id]=target.id;qr++}.onFailure{failures++}
        }
        val library=if(LocalMusic.allowed(c))try{LocalMusic.scan(c)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){emptyList()}else emptyList()
        fun fingerprint(t:Track)=listOf(t.title,t.artist,t.album,t.folder,t.durationMs.toString())
        val matches=library.groupBy(::fingerprint)
        d.playlists.forEach{p->
            val entries=p.entries.mapNotNull{e->
                val match=matches[fingerprint(e.track)]?.singleOrNull()
                if(match==null){missing++;null}else e.copy(track=match)
            }.distinctBy{it.track.uri}
            val copy=p.copy(id=id(),entries=entries)
            runCatching{MusicStore.save(c,copy)}.onSuccess{playlistMap[p.id]=copy.id;playlists++}.onFailure{failures++}
        }
        fun cfg(v:ChallengeConfig)=v.copy(qrIds=v.qrIds.mapNotNull{qrMap[it]}.distinct())
        d.alarms.forEach{a->
            runCatching{AlarmEngine.save(c,a.spec.copy(id=0,enabled=false),a.label,a.playlist?.let{playlistMap[it]},cfg(a.challenge))}
                .onSuccess{if(it)alarms++else failures++}.onFailure{failures++}
        }
        val groupMap=mutableMapOf<String,String>()
        d.profiles.forEach{s->
            val p=s.profile.copy(id=id(),alarm=s.profile.alarm.copy(enabled=false),playlistId=s.profile.playlistId?.let{playlistMap[it]},groupId=s.profile.groupId?.let{groupMap.getOrPut(it){id()}},onceDate=null,generation="",legacyAlarmId=null)
            runCatching{AlarmEngine.saveProfile(c,p,cfg(s.challenge),cfg(s.check))}
                .onSuccess{profiles++;if(!it)failures++}.onFailure{failures++}
        }
        if(appearance){
            try{
                (c.applicationContext as ClockApplication).settings.restoreAppearance(d.settings.language,d.settings.theme)
                ClockOptionsStore.save(c,d.clock)
                check(zones(c).edit().putString("zones",d.zones.joinToString(",")).commit())
            }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){failures++}
        }
        RestoreResult(alarms,profiles,playlists,qr,missing,failures)
    }
}
