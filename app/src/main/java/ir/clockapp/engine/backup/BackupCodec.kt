package ir.clockapp.engine.backup

import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.music.*
import ir.clockapp.engine.challenge.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.core.model.*
import org.json.*
import ir.clockapp.engine.ring.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.tools.*
import ir.clockapp.core.designsystem.CustomPalette
import ir.clockapp.core.designsystem.SavedTheme
import ir.clockapp.core.designsystem.SavedThemesCodec
import ir.clockapp.core.designsystem.ColorCollection
import java.util.Base64
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

data class SavedAlarm(val spec:AlarmSpec,val label:String,val playlist:String?,val challenge:ChallengeConfig,val sourceId:Long?=null)
data class SavedProfile(val profile:WakeProfile,val challenge:ChallengeConfig,val check:ChallengeConfig)
data class BackupData(val settings:AppSettings,val clock:ClockOptions,val zones:List<String>,val alarms:List<SavedAlarm>,
    val profiles:List<SavedProfile>,val playlists:List<Playlist>,val qr:List<QrTarget>,
    val custom:CustomPalette?=null,val ring:Map<String,RingAppearance> = emptyMap(),val images:Map<String,String> = emptyMap(),val widgetStyles:List<ClockOptions> = emptyList(),val challengePlaylists:List<ChallengePlaylist> = emptyList(),val savedThemes:List<SavedTheme> = emptyList(),val ringLooks:List<SavedRingLook> = emptyList(),
    val alarmBehavior:AlarmBehaviorPreferences?=null,val prayer:PrayerSettings?=null,val prayerNotices:PrayerNoticeConfig?=null,val colorCollection:ColorCollection?=null,val namedWidgetTemplates:List<WidgetTemplate> = emptyList(),val plannerEvents:List<PlannerEvent> = emptyList(),val timerPresets:List<TimerPreset> = emptyList(),val stopwatchRecords:List<StopwatchRecord> = emptyList())
object BackupCodec{
    const val MAX_BYTES=10*1024*1024
    private fun array(items:Iterable<Any?>)=JSONArray().apply{items.forEach{put(it?:JSONObject.NULL)}}
    private fun <T> read(a:JSONArray,max:Int,decode:(Int)->T):List<T>{require(a.length()<=max);return List(a.length(),decode)}
    private fun text(j:JSONObject,key:String,max:Int=200)=j.getString(key).also{require(it.length<=max)}
    private fun nullable(j:JSONObject,key:String)=if(j.isNull(key))null else text(j,key)
    private fun optInt(j:JSONObject,key:String)=if(j.isNull(key))null else j.getInt(key)
    private fun alarm(a:AlarmSpec)=JSONObject().put("hour",a.hour).put("minute",a.minute).put("days",a.days).put("enabled",a.enabled)
        .put("volume",a.volume).put("ramp",a.rampSeconds).put("vibrate",a.vibrate).put("snooze",a.snoozeMinutes)
        .put("timeout",a.timeoutMinutes).put("builtIn",a.builtInTone)
    private fun alarm(j:JSONObject)=AlarmSpec(hour=j.getInt("hour"),minute=j.getInt("minute"),days=j.getInt("days"),enabled=j.getBoolean("enabled"),
        volume=j.getInt("volume"),rampSeconds=j.getInt("ramp"),vibrate=j.getBoolean("vibrate"),snoozeMinutes=j.getInt("snooze"),
        timeoutMinutes=j.getInt("timeout"),builtInTone=j.getBoolean("builtIn"))
    private fun cfg(c:ChallengeConfig)=ChallengeOverrides.write(JSONObject().put("kinds",array(c.kinds.map{it.name})).put("mode",c.mode.name)
        .put("difficulty",c.difficulty).put("rounds",c.rounds).put("steps",c.steps).put("qrIds",array(c.qrIds)).put("qrMode",c.qrMode.name),c)
    private fun cfg(j:JSONObject)=ChallengeOverrides.read(j,ChallengeConfig(read(j.getJSONArray("kinds"),6){ChallengeKind.valueOf(j.getJSONArray("kinds").getString(it))},
        ChallengeMode.valueOf(j.getString("mode")),j.getInt("difficulty"),j.getInt("rounds"),j.getInt("steps"),
        read(j.getJSONArray("qrIds"),100){j.getJSONArray("qrIds").getString(it).also{x->require(x.length<=200)}},QrMode.valueOf(j.getString("qrMode"))))
    private fun clip(c:ClipRule)=JSONObject().put("mode",c.mode.name).put("length",c.lengthMs).put("start",c.startMs).put("end",c.endMs)
    private fun clip(j:JSONObject)=ClipRule(SegmentMode.valueOf(j.getString("mode")),j.getLong("length"),j.getLong("start"),j.getLong("end"))
        .also{require(it.lengthMs<=604800000&&it.endMs<=604800000)}
    private fun playlist(p:Playlist)=JSONObject().put("id",p.id).put("name",p.name).put("default",clip(p.defaultRule)).put("order",p.order.name).put("end",p.endBehavior.name)
        .put("entries",array(p.entries.map{e->val t=e.track;JSONObject().put("title",t.title).put("artist",t.artist).put("album",t.album)
            .put("folder",t.folder).put("duration",t.durationMs).put("rule",e.rule?.let(::clip)?:JSONObject.NULL)}))
    private fun playlist(j:JSONObject):Playlist{
        val entries=j.getJSONArray("entries")
        return Playlist(text(j,"id"),text(j,"name"),read(entries,20000){i->val e=entries.getJSONObject(i)
            // A backup contains metadata only. Never trust a source-device MediaStore URI.
            PlaylistEntry(Track("unlinked:$i",text(e,"title",4096),text(e,"artist",4096),text(e,"album",4096),text(e,"folder",4096),
                e.getLong("duration").also{require(it>0)}),e.optJSONObject("rule")?.let(::clip))},
            clip(j.getJSONObject("default")),PlayOrder.valueOf(j.getString("order")),EndBehavior.valueOf(j.getString("end")))
    }
    private fun profile(s:SavedProfile):JSONObject{
        val p=s.profile;val w=p.window;val k=p.checks
        return JSONObject().put("id",p.id).put("title",p.title).put("icon",p.icon).put("color",p.color).put("alarm",alarm(p.alarm))
            .put("window",JSONObject().put("before",w.before).put("after",w.after).put("count",w.count).put("min",w.minGap).put("max",w.maxGap)
                .put("split",w.manualBefore?:JSONObject.NULL).put("vary",w.varyDaily).put("hide",w.hideSecondary))
            .put("checks",JSONObject().put("count",k.count).put("delay",k.delayMinutes).put("response",k.responseSeconds))
            .put("playlist",p.playlistId?:JSONObject.NULL).put("paused",p.pausedUntil?.toString()?:JSONObject.NULL).put("seed",p.seed)
            .put("exceptions",array(p.exceptions.map{JSONObject().put("date",it.date.toString()).put("skip",it.skip)
                .put("hour",it.hour?:JSONObject.NULL).put("minute",it.minute?:JSONObject.NULL)}))
            .put("challenge",cfg(s.challenge)).put("checkChallenge",cfg(s.check))
            .put("groupId",p.groupId?:JSONObject.NULL).put("groupName",p.groupName).put("skipLimit",p.skipLimit).put("fixedDate",p.onceDate?.takeIf{p.dateLocked}?.toString()?:JSONObject.NULL).put("holidayRule",WakeScheduleCodec.holiday(p.holidayRule)).put("prayerRule",p.prayerRule?.let(WakeScheduleCodec::prayer)?:JSONObject.NULL).put("greeting",p.greeting?.let(RingAppearanceStore::encodeGreeting)?:JSONObject.NULL)
    }
    private fun profile(j:JSONObject):SavedProfile{
        val w=j.getJSONObject("window");val k=j.getJSONObject("checks");val e=j.getJSONArray("exceptions")
        val p=WakeProfile(text(j,"id"),text(j,"title"),text(j,"icon"),j.getInt("color"),alarm(j.getJSONObject("alarm")),
            WakeWindow(w.getInt("before"),w.getInt("after"),w.getInt("count"),w.getInt("min"),w.getInt("max"),optInt(w,"split"),w.getBoolean("vary"),w.getBoolean("hide")),
            WakeCheckConfig(k.getInt("count"),k.getInt("delay"),k.getInt("response")),nullable(j,"playlist"),nullable(j,"paused")?.let(LocalDate::parse),
            read(e,1000){i->e.getJSONObject(i).let{WakeOverride(LocalDate.parse(text(it,"date")),it.getBoolean("skip"),optInt(it,"hour"),optInt(it,"minute"))}},j.getInt("seed"),if(j.has("groupId"))nullable(j,"groupId")else text(j,"id"),j.optString("groupName",text(j,"title")),onceDate=nullable(j,"fixedDate")?.let(LocalDate::parse),skipLimit=j.optInt("skipLimit",3),dateLocked=!j.isNull("fixedDate"),holidayRule=WakeScheduleCodec.holiday(j.optJSONObject("holidayRule")),prayerRule=WakeScheduleCodec.prayer(j.optJSONObject("prayerRule")),greeting=j.optJSONObject("greeting")?.let(RingAppearanceStore::decodeGreeting))
        require(WakePlanner.plan(p.window,Random(1))!=null)
        return SavedProfile(p,cfg(j.getJSONObject("challenge")),cfg(j.getJSONObject("checkChallenge")))
    }
    private fun clock(o:ClockOptions)=JSONObject().put("calendar",o.calendar.name).put("digits",o.digits.name).put("style",o.dateStyle.name)
        .put("twelve",o.twelve).put("seconds",o.seconds).put("date",o.date).put("nextAlarm",o.nextAlarm).put("fa",o.fa)
        .put("fg",o.foreground).put("panel",o.panel).put("bg",o.background).put("opacity",o.opacity)
        .put("face",o.face.name).put("gap",o.gap).put("corner",o.corner).put("margin",o.margin).put("animationMs",o.animationMs)
    private fun clock(j:JSONObject)=ClockOptions(CalendarMode.valueOf(j.getString("calendar")),ClockDigits.valueOf(j.getString("digits")),
        DateStyle.valueOf(j.getString("style")),j.getBoolean("twelve"),j.getBoolean("seconds"),j.getBoolean("date"),j.getBoolean("nextAlarm"),
        j.getBoolean("fa"),j.getInt("fg"),j.getInt("panel"),j.getInt("bg"),j.getInt("opacity"),
        ClockFaceStyle.valueOf(j.optString("face","FLIP")),j.optInt("gap",6),j.optInt("corner",12),j.optInt("margin",6),j.optInt("animationMs",440))
    fun encode(d:BackupData)=JSONObject().put("format","clockapp-backup").put("version",2)
        .put("settings",JSONObject().put("language",d.settings.language.name).put("theme",d.settings.theme.name))
        .put("clock",clock(d.clock)).put("zones",array(d.zones))
        .put("custom",d.custom?.encode()?:JSONObject.NULL)
        .put("savedThemes",JSONArray(SavedThemesCodec.encode(d.savedThemes)))
        .put("colorCollection",d.colorCollection?.let{JSONObject().put("recent",ColorCollection.encode(it.recent)).put("favorites",ColorCollection.encode(it.favorites))}?:JSONObject.NULL)
        .put("ring",array(d.ring.map{(key,value)->JSONObject().put("key",key).put("value",RingAppearanceStore.encode(value))}))
        .put("ringLooks",array(d.ringLooks.map(RingAppearanceStore::encodeLook)))
        .put("alarmBehavior",d.alarmBehavior?.let{JSONObject().put("quiet",it.qrQuietEnabled).put("seconds",it.qrQuietSeconds).put("volume",it.volumeKeyAction.name).put("restore",it.restoreLockScreen)}?:JSONObject.NULL)
        .put("prayer",d.prayer?.let(PrayerStore::encode)?:JSONObject.NULL)
        .put("prayerNotices",d.prayerNotices?.let(PrayerStore::encodeNotices)?:JSONObject.NULL)
        .put("images",JSONObject(d.images)).put("widgetStyles",array(d.widgetStyles.map(::clock))).put("namedWidgetTemplates",WidgetTemplateCodec.encode(d.namedWidgetTemplates)).put("plannerEvents",PlannerCodec.encodeAll(d.plannerEvents)).put("timerPresets",TimeToolCodec.presets(d.timerPresets)).put("stopwatchRecords",TimeToolCodec.records(d.stopwatchRecords))
        .put("alarms",array(d.alarms.map{JSONObject().put("alarm",alarm(it.spec)).put("label",it.label)
            .put("playlist",it.playlist?:JSONObject.NULL).put("challenge",cfg(it.challenge)).put("sourceId",it.sourceId?:JSONObject.NULL)}))
        .put("profiles",array(d.profiles.map(::profile))).put("playlists",array(d.playlists.map(::playlist)))
        .put("challengePlaylists",array(d.challengePlaylists.map{JSONObject().put("id",it.id).put("name",it.name).put("config",cfg(it.config))}))
        .put("qr",array(d.qr.map{JSONObject().put("id",it.id).put("name",it.name).put("token",it.token)})).toString()
    fun decode(raw:String):BackupData{
        require(raw.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)
        val j=JSONObject(raw);require(j.getString("format")=="clockapp-backup"&&j.getInt("version") in 1..2)
        val s=j.getJSONObject("settings")
        val a=j.getJSONArray("alarms");val p=j.getJSONArray("profiles");val m=j.getJSONArray("playlists");val q=j.getJSONArray("qr");val z=j.getJSONArray("zones")
        val data=BackupData(AppSettings(AppLanguage.valueOf(s.getString("language")),AppTheme.valueOf(s.getString("theme")),true),
            clock(j.getJSONObject("clock")),read(z,300){z.getString(it).also{id->require(id in ZoneId.getAvailableZoneIds())}}.distinct(),
            read(a,500){i->a.getJSONObject(i).let{SavedAlarm(alarm(it.getJSONObject("alarm")),text(it,"label"),nullable(it,"playlist"),cfg(it.getJSONObject("challenge")),if(it.isNull("sourceId"))null else it.getLong("sourceId"))}},
            read(p,100){profile(p.getJSONObject(it))},read(m,200){playlist(m.getJSONObject(it))},
            read(q,100){i->q.getJSONObject(i).let{v->QrTarget(text(v,"id"),text(v,"name"),text(v,"token").also{t->require(t.startsWith("clockapp:qr:v1:"));java.util.UUID.fromString(t.substringAfterLast(':'))},false)}})
        val legacyIds=data.alarms.mapNotNull{it.sourceId}
        require(legacyIds.all{it>0}&&legacyIds.distinct().size==legacyIds.size)
        require(data.profiles.map{it.profile.id}.distinct().size==data.profiles.size)
        require(data.playlists.map{it.id}.distinct().size==data.playlists.size)
        require(data.qr.map{it.id}.distinct().size==data.qr.size)
        require(data.qr.all{it.id.isNotBlank()&&it.name.isNotBlank()})
        val ringArray=j.optJSONArray("ring")?:JSONArray()
        val ring=read(ringArray,1000){i->ringArray.getJSONObject(i).let{r->text(r,"key",250) to RingAppearanceStore.decode(r.getJSONObject("value"))}}
        require(ring.map{it.first}.distinct().size==ring.size)
        val images=j.optJSONObject("images")?:JSONObject()
        require(images.length()<=100)
        val encoded=images.keys().asSequence().associateWith{k->
            require(k.matches(Regex("[a-f0-9-]{36}\\.jpg")))
            images.getString(k).also{v->require(v.length<=6_666_672);require(Base64.getDecoder().decode(v).size in 1..5_000_000)}
        }
        val widgets=j.optJSONArray("widgetStyles")?:JSONArray()
        val custom=nullable(j,"custom")?.let{requireNotNull(CustomPalette.decode(it))}
        val cp=j.optJSONArray("challengePlaylists")?:JSONArray()
        val templates=read(cp,200){i->cp.getJSONObject(i).let{v->ChallengePlaylist(text(v,"id"),text(v,"name",100),cfg(v.getJSONObject("config")).copy(sourcePlaylistId=null))}}
        require(templates.map{it.id}.distinct().size==templates.size)
        val lookArray=j.optJSONArray("ringLooks")?:JSONArray()
        val looks=read(lookArray,RingAppearanceStore.LOOK_LIMIT){RingAppearanceStore.decodeLook(lookArray.getJSONObject(it))}
        require(looks.map{it.id}.distinct().size==looks.size)
        val behavior=j.optJSONObject("alarmBehavior")?.let{b->
            AlarmBehaviorPreferences.decode(b.optBoolean("quiet",false),b.optInt("seconds",15),b.optString("volume","SYSTEM"),b.optBoolean("restore",true))
        }
        val prayer=j.optJSONObject("prayer")?.let(PrayerStore::decode)
        val notices=j.optJSONObject("prayerNotices")?.let(PrayerStore::decodeNotices)
        return data.copy(timerPresets=TimeToolCodec.presets(j.optJSONArray("timerPresets")?:JSONArray()),stopwatchRecords=TimeToolCodec.records(j.optJSONArray("stopwatchRecords")?:JSONArray()),plannerEvents=PlannerCodec.decodeAll(j.optJSONArray("plannerEvents")?:JSONArray()),namedWidgetTemplates=WidgetTemplateCodec.decode(j.optJSONArray("namedWidgetTemplates")?:JSONArray()),colorCollection=j.optJSONObject("colorCollection")?.let{ColorCollection(ColorCollection.decode(it.optString("recent"),12),ColorCollection.decode(it.optString("favorites"),48))},alarmBehavior=behavior,prayer=prayer,prayerNotices=notices,ringLooks=looks,custom=custom,ring=ring.toMap(),images=encoded,widgetStyles=read(widgets,30){clock(widgets.getJSONObject(it))},challengePlaylists=templates,savedThemes=SavedThemesCodec.decode((j.optJSONArray("savedThemes")?:JSONArray()).toString()))
    }
}
