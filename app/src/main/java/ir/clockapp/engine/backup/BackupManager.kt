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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.NonCancellable
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.Base64
import ir.clockapp.engine.ring.RingAppearanceStore
import ir.clockapp.feature.widget.FlipWidgetProvider
import ir.clockapp.feature.widget.PrayerWidgetProvider
import ir.clockapp.engine.prayer.*
import ir.clockapp.core.preferences.AlarmBehaviorStore

data class RestoreResult(val alarms:Int,val profiles:Int,val playlists:Int,val qr:Int,val missingTracks:Int,val failures:Int,val appearanceRestored:Int=0,val missingImages:Int=0,val challengePlaylists:Int=0,val failedSections:List<String> = emptyList(),val corePreviouslyImported:Boolean=false,val coreNeedsReview:Boolean=false)
object BackupManager{
    private val operation=Mutex()
    private fun zones(c:Context)=c.getSharedPreferences("world_clock_v1",Context.MODE_PRIVATE)
    private suspend fun collect(c:Context,includePhotos:Boolean,legacyLibraries:Boolean):BackupData{
        val settings=(c.applicationContext as ClockApplication).settings.values.first()
        val state=AlarmEngine.state(c)
        val definitions=WakeStore.profiles(c)
        val legacy=state.alarms.filter{!it.test&&it.profileId==null&&it.timerDurationMs==0L&&definitions.none{p->p.legacyAlarmId==it.id}}
        val keys=listOf(RingAppearanceStore.DEFAULT)+definitions.map{RingAppearanceStore.alarm(it.id)}+definitions.mapNotNull{it.groupId}.distinct().map(RingAppearanceStore::group)+legacy.map{RingAppearanceStore.alarm("legacy-"+it.id)}
        val ring=keys.distinct().mapNotNull{k->RingAppearanceStore.explicit(c,k)?.let{k to if(includePhotos)it else it.copy(image=null)}}.toMap()
        val looks=RingAppearanceStore.looks(c).map{if(includePhotos)it else it.copy(appearance=it.appearance.copy(image=null))}
        var total=0L
        val imageNames=(ring.values+looks.map{it.appearance}).mapNotNull{it.image}.distinct()
        require(imageNames.size<=100){"Photo count limit"}
        val images=imageNames.associateWith{name->
            val bytes=requireNotNull(RingAppearanceStore.readImageBytes(c,name)){"Missing background image; export without photos"}
            total+=bytes.size;require(total<=7_000_000L){"Photo limit exceeded; export without photos"}
            Base64.getEncoder().encodeToString(bytes)
        }
        val widgetStyles=(FlipWidgetProvider.ids(c).map{ClockOptionsStore.read(c,FlipWidgetProvider.key(it))}+ClockOptionsStore.widgetTemplates(c)).distinct().take(30)
        val named=WidgetProfiles.templates(c)
        val activeClocks=FlipWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Clock #$id"},clock=ClockOptionsStore.read(c,FlipWidgetProvider.key(id)))}
        val activePrayers=PrayerWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Prayer #$id"},prayer=WidgetProfiles.prayer(c,id))}
        val activeCalendars=CalendarWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Calendar #$id"},calendar=WidgetProfiles.calendar(c,id))}
        val activeDashboards=ir.clockapp.feature.widget.DashboardWidgetProvider.ids(c).map{id->WidgetTemplate(UUID.randomUUID().toString(),WidgetProfiles.name(c,id).ifBlank{"Dashboard #$id"},dashboard=WidgetProfiles.dashboard(c,id))}
        val portable=(named+activeClocks+activePrayers+activeCalendars+activeDashboards).map{it.portable()}.distinctBy{it.copy(id="compare")}
        require(portable.size<=WidgetTemplateCodec.LIMIT){"Widget template backup limit"}
        val custom=(c.applicationContext as ClockApplication).settings.customPalette.first()
        val timeTools=if(legacyLibraries)TimeToolLibrary.snapshot(c)else null
        return BackupData(settings,ClockOptionsStore.read(c),zones(c).getString("zones","Asia/Tehran,Europe/Berlin,America/New_York,Asia/Tokyo")!!.split(',').filter{it.isNotBlank()},
            legacy.map{a->
                SavedAlarm(a,AlarmEngine.label(c,a.id),MusicStore.alarmPlaylist(c,a.id),ChallengeStore.config(c,"a_${a.id}"),a.id)},
            definitions.map{p->SavedProfile(p,ChallengeStore.config(c,"p_${p.id}"),ChallengeStore.config(c,"check_p_${p.id}"))},
            MusicStore.playlists(c),ChallengeStore.targets(c),custom,ring,images,widgetStyles,ChallengeStore.playlists(c),(c.applicationContext as ClockApplication).settings.savedThemes.first(),looks,AlarmBehaviorStore.read(c),PrayerStore.read(c),PrayerStore.notices(c).copy(adhanUri=null),(c.applicationContext as ClockApplication).settings.colorCollection.first(),portable,if(legacyLibraries)PlannerStore.events(c)else emptyList(),timeTools?.presets.orEmpty(),timeTools?.records.orEmpty())
    }
    suspend fun export(c:Context,uri:Uri,includePhotos:Boolean=true)=operation.withLock{withContext(Dispatchers.IO){
        val bytes=BackupPolicy.verifiedBytes(collect(c,includePhotos,true))
        requireNotNull(c.contentResolver.openOutputStream(uri,"w")).use{it.write(bytes)}
    }}
    suspend fun exportTransfer(c:Context,uri:Uri,options:TransferExportOptions,password:CharArray?)=operation.withLock{withContext(Dispatchers.IO){
        require(MusicStore.unlocked(c));require(options.core||options.library&&options.librarySections.isNotEmpty()||options.history)
        val app=c.applicationContext as ClockApplication
        val core=if(options.core)collect(c,options.photos,false)else null
        val library=if(options.library){TimeToolLibrary.prepare(c);RoomTransfer.snapshot(ir.clockapp.engine.planner.PlannerRepository.database(c),options.librarySections)}else null
        val history=if(options.history)HistoryArchive.snapshot(c)else null
        val extras=if(options.core)PortableExtras(ir.clockapp.engine.tools.ExtraTimeStore.countdowns(c),ir.clockapp.engine.tools.ExtraTimeStore.bedtime(c),app.settings.homePreferences.first(),ir.clockapp.core.time.AppTime.mode())else null
        val plain=TransferPackageCodec.encode(TransferPackage(core,library,history,extras))
        try{
            TransferPackageCodec.decode(plain) // Validate before touching the destination.
            val bytes=if(password==null)plain else TransferCrypto.seal(plain,password)
            requireNotNull(c.contentResolver.openOutputStream(uri,"w")).use{it.write(bytes)}
        }finally{plain.fill(0)}
    }}
    suspend fun readTransferBytes(c:Context,uri:Uri):ByteArray=withContext(Dispatchers.IO){
        val out=ByteArrayOutputStream()
        requireNotNull(c.contentResolver.openInputStream(uri)).use{input->
            val buf=ByteArray(8192)
            while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=TransferCrypto.MAX_FILE);out.write(buf,0,n)}
        }
        out.toByteArray()
    }
    suspend fun decodeTransfer(bytes:ByteArray,password:CharArray?):TransferPackage=withContext(Dispatchers.Default){
        val encrypted=TransferCrypto.encrypted(bytes)
        val plain=if(encrypted)TransferCrypto.open(bytes,requireNotNull(password))else bytes
        try{TransferPackageCodec.decode(plain)}finally{if(encrypted)plain.fill(0)}
    }
    suspend fun restoreLibrary(c:Context,data:org.json.JSONObject,sections:Set<LibrarySection>):LibraryResult=operation.withLock{withContext(Dispatchers.IO+NonCancellable){
        require(MusicStore.unlocked(c))
        TimeToolLibrary.prepare(c)
        val db=ir.clockapp.engine.planner.PlannerRepository.database(c)
        val result=RoomTransfer.restore(db,data,sections)
        if(LibrarySection.PROGRESS in sections){
            // Baseline restored medals before publishing a revision, including on an already opted-in device.
            val snapshot=db.runInTransaction(java.util.concurrent.Callable{ir.clockapp.engine.activity.AchievementRepository.calculate(db)})
            ir.clockapp.engine.activity.AchievementAlerts.baseline(c,snapshot)
        }
        ir.clockapp.engine.planner.PlannerRepository.notifyChange()
        ir.clockapp.engine.insights.InsightUpdates.changed()
        ir.clockapp.engine.focus.FocusRepository.notifyRestored()
        ir.clockapp.engine.activity.ActivityRepository.notifyRestored()
        ir.clockapp.engine.activity.MissionRepository.notifyRestored()
        ir.clockapp.feature.widget.WidgetRefresh.request(c)
        result
    }}
    suspend fun restoreHistory(c:Context,data:org.json.JSONObject):Int=operation.withLock{withContext(Dispatchers.IO+NonCancellable){HistoryArchive.restore(c,data)}}
    suspend fun restoreExtras(c:Context,data:PortableExtras,applyTimeMode:Boolean=false):Int=operation.withLock{withContext(Dispatchers.IO+NonCancellable){
        val old=ir.clockapp.engine.tools.ExtraTimeStore.countdowns(c)
        val byId=old.associateBy{it.id}
        require(data.countdowns.all{byId[it.id]==null||byId[it.id]==it}){"Conflicting countdowns"}
        val new=old+data.countdowns.filter{it.id !in byId}
        ir.clockapp.engine.tools.ExtraTimeStore.saveCountdowns(c,new)
        // Do not change the destination's existing bedtime setting; on a fresh install import disabled.
        if(!ir.clockapp.engine.tools.ExtraTimeStore.hasBedtime(c))
            ir.clockapp.engine.tools.ExtraTimeStore.saveBedtime(c,data.bedtime.copy(enabled=false))
        (c.applicationContext as ClockApplication).settings.saveHome(data.home)
        if(applyTimeMode)data.timeMode?.let{mode->check(AlarmEngine.changeTimeMode(c,mode));PrayerReminderScheduler.reschedule(c);ir.clockapp.engine.tools.BedtimeScheduler.reschedule(c)}
        new.size-old.size
    }}
    suspend fun read(c:Context,uri:Uri):BackupData=withContext(Dispatchers.IO){
        val out=ByteArrayOutputStream()
        requireNotNull(c.contentResolver.openInputStream(uri)).use{input->
            val buf=ByteArray(8192)
            while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=BackupCodec.MAX_BYTES);out.write(buf,0,n)}
        }
        BackupCodec.decode(out.toString("UTF-8"))
    }
    // Merge as new objects with new IDs. All imported alarms/profiles are disabled.
    suspend fun restore(c:Context,d:BackupData,appearance:Boolean,behavior:Boolean=false,prayerSettings:Boolean=false,enablePrayerNotices:Boolean=false,calendar:Boolean=false,timeTools:Boolean=false,core:Boolean=true):RestoreResult=operation.withLock{withContext(Dispatchers.IO+NonCancellable){
        require(MusicStore.unlocked(c))
        var alarms=0;var profiles=0;var playlists=0;var qr=0;var missing=0;var failures=0
        var appearanceCount=0;var missingImages=0
        val failedSections=linkedSetOf<String>()
        fun failure(section:String){failures++;failedSections.add(section)}
        val alarmMap=mutableMapOf<String,String>()
        val qrMap=mutableMapOf<String,String>();val playlistMap=mutableMapOf<String,String>()
        fun id()=UUID.randomUUID().toString()
        val groupMap=mutableMapOf<String,String>()
        var challengePlaylists=0
        val receiptKey=CoreRestoreReceipt.key(d)
        val prior=CoreRestoreReceipt.get(c,receiptKey)
        prior?.let{alarmMap.putAll(it.alarms);groupMap.putAll(it.groups)}
        val doCore=core&&prior==null
        if(doCore){
        CoreRestoreReceipt.begin(c,receiptKey)
        d.qr.forEach{q->
            val target=q.copy(id=id(),active=false)
            runCatching{ChallengeStore.importTarget(c,target)}.onSuccess{qrMap[q.id]=target.id;qr++}.onFailure{failure("qr")}
        }
        val library=if(LocalMusic.allowed(c))try{LocalMusic.scan(c)}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){emptyList()}else emptyList()
        d.playlists.forEach{p->
            val newId=id()
            val relink=BackupPolicy.relink(p,library,newId)
            missing+=relink.missing
            val copy=p.copy(id=newId,entries=relink.entries)
            runCatching{MusicStore.save(c,copy)}.onSuccess{playlistMap[p.id]=copy.id;playlists++}.onFailure{failure("music")}
        }
        val challengeMap=mutableMapOf<String,String>()
        fun cfg(v:ChallengeConfig)=v.copy(qrIds=v.qrIds.mapNotNull{qrMap[it]}.distinct(),sourcePlaylistId=v.sourcePlaylistId?.let{challengeMap[it]})
        d.challengePlaylists.forEach{p->
            val copy=p.copy(id=id(),config=cfg(p.config).copy(sourcePlaylistId=null))
            runCatching{ChallengeStore.savePlaylist(c,copy)}.onSuccess{challengeMap[p.id]=copy.id;challengePlaylists++}.onFailure{failure("challenges")}
        }
        d.alarms.forEach{a->
            runCatching{AlarmEngine.importDisabledAlarm(c,a.spec,a.label,a.playlist?.let{playlistMap[it]},cfg(a.challenge))}
                .onSuccess{newId->alarms++;a.sourceId?.let{alarmMap["legacy-"+it]="legacy-"+newId}}.onFailure{failure("alarms")}
        }
        d.profiles.forEach{s->
            val p=s.profile.copy(id=id(),alarm=s.profile.alarm.copy(enabled=false),playlistId=s.profile.playlistId?.let{playlistMap[it]},groupId=s.profile.groupId?.let{groupMap.getOrPut(it){id()}},onceDate=s.profile.onceDate?.takeIf{s.profile.dateLocked},generation="",legacyAlarmId=null)
            runCatching{AlarmEngine.saveProfile(c,p,cfg(s.challenge),cfg(s.check))}
                .onSuccess{profiles++;alarmMap[s.profile.id]=p.id;if(!it)failure("profiles")}.onFailure{failure("profiles")}
        }
        }
        if(doCore)CoreRestoreReceipt.finish(c,receiptKey,failures==0,alarmMap,groupMap)
        if(appearance){
            val settings=(c.applicationContext as ClockApplication).settings
            suspend fun step(section:String,action:suspend ()->Unit){
                try{action()}catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:Exception){failure(section)}
            }
            step("theme"){settings.restoreAppearance(d.settings.language,d.settings.theme,d.custom)}
            step("palettes"){settings.mergeThemes(d.savedThemes)}
            step("colors"){d.colorCollection?.let{settings.mergeColors(it)}}
            step("clock"){ClockOptionsStore.save(c,d.clock)}
            step("zones"){check(zones(c).edit().putString("zones",d.zones.joinToString(",")).commit())}
            step("legacyWidgets"){val merged=(ClockOptionsStore.widgetTemplates(c)+d.widgetStyles).distinct();require(merged.size<=30);ClockOptionsStore.saveWidgetTemplates(c,merged)}
            step("widgets"){WidgetProfiles.merge(c,d.namedWidgetTemplates.map{it.portable()})}
        }
        // Old backups omit these optional fields; do not overwrite existing preferences with defaults.
        if(timeTools)runCatching{TimeToolLibrary.merge(c,d.timerPresets,d.stopwatchRecords)}.onFailure{failure("timeTools")}
        if(calendar)runCatching{PlannerStore.merge(c,d.plannerEvents);PlannerReminderScheduler.changed(c)}.onFailure{failure("calendar")}
        if(behavior)d.alarmBehavior?.let{v->runCatching{check(AlarmBehaviorStore.save(c,v))}.onFailure{failure("behavior")}}
        if(prayerSettings){
            d.prayer?.let{v->runCatching{PrayerStore.save(c,v)}.onFailure{failure("prayer")}}
            if(enablePrayerNotices)d.prayerNotices?.let{v->runCatching{PrayerStore.saveNotices(c,v.copy(adhanUri=null))}.onFailure{failure("prayerNotices")}}
            runCatching{PrayerReminderScheduler.reschedule(c)}.onFailure{failure("prayerRefresh")}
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
                    }.onSuccess{appearanceCount++}.onFailure{failure("ringAppearance")}
                }
            }
            d.ringLooks.forEach{look->
                val image=look.appearance.image?.let{name->
                    if(!imageMap.containsKey(name)){
                        imageMap[name]=runCatching{RingAppearanceStore.restoreImage(c,Base64.getDecoder().decode(requireNotNull(d.images[name])))}.getOrNull()
                        if(imageMap[name]==null)missingImages++
                    };imageMap[name]
                }
                runCatching{RingAppearanceStore.saveLook(c,look.copy(id=id(),appearance=look.appearance.copy(image=image)))}.onSuccess{appearanceCount++}.onFailure{failure("ringAppearance")}
            }
            imageMap.values.forEach{RingAppearanceStore.discardUnused(c,it)}
        }
        ir.clockapp.feature.widget.WidgetRefresh.request(c)
        runCatching{CalendarWidgetProvider.refreshAll(c)}.onFailure{failure("calendarWidget")}
        runCatching{PrayerWidgetProvider.refreshAll(c)}.onFailure{failure("prayerWidget")}
        RestoreResult(alarms,profiles,playlists,qr,missing,failures,appearanceCount,missingImages,challengePlaylists,failedSections.toList(),core&&prior!=null,core&&prior?.complete==false)
    }}
}
