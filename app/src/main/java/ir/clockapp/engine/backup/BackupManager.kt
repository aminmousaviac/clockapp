package ir.clockapp.engine.backup

import android.content.Context
import android.net.Uri
import ir.clockapp.ClockApplication
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.calendar.ClockOptionsStore
import ir.clockapp.engine.calendar.WidgetProfiles
import ir.clockapp.engine.calendar.WidgetTemplate
import ir.clockapp.engine.calendar.WidgetTemplateCodec
import ir.clockapp.engine.calendar.PlannerStore
import ir.clockapp.engine.tools.TimeToolLibrary
import ir.clockapp.engine.calendar.PlannerReminderScheduler
import ir.clockapp.feature.widget.CalendarWidgetProvider
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.music.*
import ir.clockapp.engine.smartwake.WakeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.Base64
import ir.clockapp.engine.ring.RingAppearanceStore
import ir.clockapp.feature.widget.FlipWidgetProvider
import ir.clockapp.feature.widget.PrayerWidgetProvider
import ir.clockapp.engine.prayer.*
import ir.clockapp.core.preferences.AlarmBehaviorStore

data class RestoreResult(val alarms:Int,val profiles:Int,val playlists:Int,val qr:Int,val missingTracks:Int,val failures:Int,val appearanceRestored:Int=0,val missingImages:Int=0,val challengePlaylists:Int=0)
object BackupManager{
    private fun zones(c:Context)=c.getSharedPreferences("world_clock_v1",Context.MODE_PRIVATE)
    suspend fun export(c:Context,uri:Uri,includePhotos:Boolean=true)=withContext(Dispatchers.IO){
        val settings=(c.applicationContext as ClockApplication).settings.values.first()
        val state=AlarmEngine.state(c)
        val definitions=WakeStore.profiles(c)
        val legacy=state.alarms.filter{!it.test&&it.profileId==null&&it.timerDurationMs==0L&&definitions.none{p->p.legacyAlarmId==it.id}}
        val keys=listOf(RingAppearanceStore.DEFAULT)+definitions.map{RingAppearanceStore.alarm(it.id)}+definitions.mapNotNull{it.groupId}.distinct().map(RingAppearanceStore::group)+legacy.map{RingAppearanceStore.alarm("legacy-"+it.id)}
        val ring=keys.distinct().mapNotNull{k->RingAppearanceStore.explicit(c,k)?.let{k to if(includePhotos)it else it.copy(image=null)}}.toMap()
        val looks=RingAppearanceStore.looks(c).map{if(includePhotos)it else it.copy(appearance=it.appearance.copy(image=null))}
        var total=0L
        val images=(ring.values+looks.map{it.appearance}).mapNotNull{it.image}.distinct().associateWith{name->
            val bytes=requireNotNull(RingAppearanceStore.readImageBytes(c,name)){"Missing background image; export without photos"}
            total+=bytes.size;require(total<=7_000_000L){"Photo limit exceeded; export without photos"}
            Base64.getEncoder().encodeToString(bytes)
        }
        val widgetStyles=(FlipWidgetProvider.ids(c).map{ClockOptionsStore.read(c,FlipWidgetProvider.key(it))}+ClockOptionsStore.widgetTemplates(c)).distinct().take(30)
        val named=WidgetProfiles.templates(c)
        val activeClocks=FlipWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Clock #$id"},clock=ClockOptionsStore.read(c,FlipWidgetProvider.key(id)))}
        val activePrayers=PrayerWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Prayer #$id"},prayer=WidgetProfiles.prayer(c,id))}
        val activeCalendars=CalendarWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Calendar #$id"},calendar=WidgetProfiles.calendar(c,id))}
        val portable=(named+activeClocks+activePrayers+activeCalendars).distinctBy{it.copy(id="compare")}
        require(portable.size<=WidgetTemplateCodec.LIMIT){"Widget template backup limit"}
        val custom=(c.applicationContext as ClockApplication).settings.customPalette.first()
        val data=BackupData(settings,ClockOptionsStore.read(c),zones(c).getString("zones","Asia/Tehran,Europe/Berlin,America/New_York,Asia/Tokyo")!!.split(',').filter{it.isNotBlank()},
            legacy.map{a->
                SavedAlarm(a,AlarmEngine.label(c,a.id),MusicStore.alarmPlaylist(c,a.id),ChallengeStore.config(c,"a_${a.id}"),a.id)},
            definitions.map{p->SavedProfile(p,ChallengeStore.config(c,"p_${p.id}"),ChallengeStore.config(c,"check_p_${p.id}"))},
            MusicStore.playlists(c),ChallengeStore.targets(c),custom,ring,images,widgetStyles,ChallengeStore.playlists(c),(c.applicationContext as ClockApplication).settings.savedThemes.first(),looks,AlarmBehaviorStore.read(c),PrayerStore.read(c),PrayerStore.notices(c),(c.applicationContext as ClockApplication).settings.colorCollection.first(),portable,PlannerStore.events(c),TimeToolLibrary.presets(c),TimeToolLibrary.records(c))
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
    suspend fun restore(c:Context,d:BackupData,appearance:Boolean,behavior:Boolean=false,prayerSettings:Boolean=false,enablePrayerNotices:Boolean=false,calendar:Boolean=false,timeTools:Boolean=false):RestoreResult=withContext(Dispatchers.IO){
        require(MusicStore.unlocked(c))
        var alarms=0;var profiles=0;var playlists=0;var qr=0;var missing=0;var failures=0
        var appearanceCount=0;var missingImages=0
        val alarmMap=mutableMapOf<String,String>()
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
        val challengeMap=mutableMapOf<String,String>()
        var challengePlaylists=0
        fun cfg(v:ChallengeConfig)=v.copy(qrIds=v.qrIds.mapNotNull{qrMap[it]}.distinct(),sourcePlaylistId=v.sourcePlaylistId?.let{challengeMap[it]})
        d.challengePlaylists.forEach{p->
            val copy=p.copy(id=id(),config=cfg(p.config).copy(sourcePlaylistId=null))
            runCatching{ChallengeStore.savePlaylist(c,copy)}.onSuccess{challengeMap[p.id]=copy.id;challengePlaylists++}.onFailure{failures++}
        }
        d.alarms.forEach{a->
            runCatching{AlarmEngine.importDisabledAlarm(c,a.spec,a.label,a.playlist?.let{playlistMap[it]},cfg(a.challenge))}
                .onSuccess{newId->alarms++;a.sourceId?.let{alarmMap["legacy-"+it]="legacy-"+newId}}.onFailure{failures++}
        }
        val groupMap=mutableMapOf<String,String>()
        d.profiles.forEach{s->
            val p=s.profile.copy(id=id(),alarm=s.profile.alarm.copy(enabled=false),playlistId=s.profile.playlistId?.let{playlistMap[it]},groupId=s.profile.groupId?.let{groupMap.getOrPut(it){id()}},onceDate=s.profile.onceDate?.takeIf{s.profile.dateLocked},generation="",legacyAlarmId=null)
            runCatching{AlarmEngine.saveProfile(c,p,cfg(s.challenge),cfg(s.check))}
                .onSuccess{profiles++;alarmMap[s.profile.id]=p.id;if(!it)failures++}.onFailure{failures++}
        }
        if(appearance){
            try{
                (c.applicationContext as ClockApplication).settings.restoreAppearance(d.settings.language,d.settings.theme,d.custom)
                // An overflowing personal library must not block unrelated clock settings.
                try{(c.applicationContext as ClockApplication).settings.mergeThemes(d.savedThemes)}
                catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){failures++}
                try{d.colorCollection?.let{(c.applicationContext as ClockApplication).settings.mergeColors(it)}}
                catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){failures++}
                ClockOptionsStore.save(c,d.clock)
                check(zones(c).edit().putString("zones",d.zones.joinToString(",")).commit())
                ClockOptionsStore.saveWidgetTemplates(c,(ClockOptionsStore.widgetTemplates(c)+d.widgetStyles).distinct())
                runCatching{WidgetProfiles.merge(c,d.namedWidgetTemplates)}.onFailure{failures++}
            }catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){failures++}
        }
        // Old backups omit these optional fields; do not overwrite existing preferences with defaults.
        if(timeTools)runCatching{TimeToolLibrary.merge(c,d.timerPresets,d.stopwatchRecords)}.onFailure{failures++}
        if(calendar)runCatching{PlannerStore.merge(c,d.plannerEvents);PlannerReminderScheduler.changed(c)}.onFailure{failures++}
        if(behavior)d.alarmBehavior?.let{v->runCatching{check(AlarmBehaviorStore.save(c,v))}.onFailure{failures++}}
        if(prayerSettings){
            d.prayer?.let{v->runCatching{PrayerStore.save(c,v)}.onFailure{failures++}}
            if(enablePrayerNotices)d.prayerNotices?.let{v->runCatching{PrayerStore.saveNotices(c,v)}.onFailure{failures++}}
            runCatching{PrayerReminderScheduler.reschedule(c);PrayerWidgetProvider.refreshAll(c)}.onFailure{failures++}
        }
        if(appearance){
            val imageMap=mutableMapOf<String,String?>()
            d.ring.forEach{(key,value)->
                val destination=when{
                    key==RingAppearanceStore.DEFAULT->key
                    key.startsWith("alarm:")->alarmMap[key.removePrefix("alarm:")]?.let(RingAppearanceStore::alarm)
                    key.startsWith("group:")->groupMap[key.removePrefix("group:")]?.takeIf{g->WakeStore.profiles(c).any{it.groupId==g}}?.let(RingAppearanceStore::group)
                    else->null
                }
                if(destination!=null){
                    val image=value.image?.let{name->
                        if(!imageMap.containsKey(name)){
                            imageMap[name]=runCatching{RingAppearanceStore.restoreImage(c,Base64.getDecoder().decode(requireNotNull(d.images[name])))}.getOrNull()
                            if(imageMap[name]==null)missingImages++
                        }
                        imageMap[name]
                    }
                    runCatching{val old=RingAppearanceStore.explicit(c,destination)?.image
                        RingAppearanceStore.save(c,destination,value.copy(image=image))
                        RingAppearanceStore.discardUnused(c,old)
                    }.onSuccess{appearanceCount++}.onFailure{failures++}
                }
            }
            d.ringLooks.forEach{look->
                val image=look.appearance.image?.let{name->
                    if(!imageMap.containsKey(name)){
                        imageMap[name]=runCatching{RingAppearanceStore.restoreImage(c,Base64.getDecoder().decode(requireNotNull(d.images[name])))}.getOrNull()
                        if(imageMap[name]==null)missingImages++
                    };imageMap[name]
                }
                runCatching{RingAppearanceStore.saveLook(c,look.copy(id=id(),appearance=look.appearance.copy(image=image)))}.onSuccess{appearanceCount++}.onFailure{failures++}
            }
            imageMap.values.forEach{RingAppearanceStore.discardUnused(c,it)}
        }
        RestoreResult(alarms,profiles,playlists,qr,missing,failures,appearanceCount,missingImages,challengePlaylists)
    }
}
