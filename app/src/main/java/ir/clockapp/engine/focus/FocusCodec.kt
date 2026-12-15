package ir.clockapp.engine.focus

import org.json.JSONArray
import org.json.JSONObject

/** Versioned bounded snapshots. Decode errors are surfaced, never treated as an empty session. */
object FocusCodec{
    private fun <T> items(a:JSONArray,limit:Int,read:(Int)->T):List<T>{
        require(a.length()<=limit);return List(a.length(),read)
    }
    private fun JSONObject.nullString(k:String)=if(isNull(k))null else getString(k)
    private fun JSONObject.nullLong(k:String)=if(isNull(k))null else getLong(k)
    fun preset(p:FocusPreset)=JSONObject().put("v",1).put("id",p.id).put("title",p.title).put("kind",p.kind.name)
        .put("auto",p.autoAdvance).put("alarm",p.alarmPolicy.name).put("flowBreak",p.flowBreakMs?:JSONObject.NULL)
        .put("sound",JSONObject().put("uri",p.sound.uri?:JSONObject.NULL).put("volume",p.sound.volume).put("cue",p.sound.cue).put("vibrate",p.sound.vibrate))
        .put("phases",JSONArray(p.phases.map{JSONObject().put("kind",it.kind.name).put("duration",it.durationMs?:JSONObject.NULL)}))
    fun preset(j:JSONObject):FocusPreset{
        require(j.getInt("v")==1)
        val a=j.getJSONArray("phases")
        return FocusPreset(j.getString("id"),j.getString("title"),FocusKind.valueOf(j.getString("kind")),
            items(a,120){a.getJSONObject(it).let{p->FocusPhase(PhaseKind.valueOf(p.getString("kind")),p.nullLong("duration"))}},
            j.getBoolean("auto"),AlarmPolicy.valueOf(j.getString("alarm")),j.nullLong("flowBreak"),
            j.optJSONObject("sound")?.let{FocusSound(it.nullString("uri"),it.getInt("volume"),it.getBoolean("cue"),it.getBoolean("vibrate"))}?:FocusSound())
    }
    fun encode(s:FocusSession):String=JSONObject().put("v",1).put("id",s.id).put("title",s.title).put("preset",preset(s.preset))
        .put("link",JSONObject().put("task",s.link.taskId?:JSONObject.NULL).put("project",s.link.projectId?:JSONObject.NULL)
            .put("habit",s.link.habitId?:JSONObject.NULL).put("tags",JSONArray(s.link.tags.sorted())))
        .put("started",s.startedAt).put("clock",JSONObject().put("elapsed",s.clock.elapsed).put("wall",s.clock.wall)
            .put("boot",s.clock.boot).put("process",s.clock.process))
        .put("phase",s.phase).put("segments",JSONArray(s.segments.map{it.elapsedMs}))
        .put("status",s.status.name).put("reason",s.pauseReason?.name?:JSONObject.NULL)
        .put("interruptions",JSONArray(s.interruptions.map{JSONObject().put("reason",it.reason.name).put("count",it.count)}))
        .put("finished",s.finishedAt?:JSONObject.NULL).put("revision",s.revision).put("flowNotified",s.flowNotified).toString()
    fun decode(raw:String):FocusSession{
        require(raw.length<=100_000)
        val j=JSONObject(raw);require(j.getInt("v")==1)
        val l=j.getJSONObject("link");val c=j.getJSONObject("clock");val a=j.getJSONArray("segments");val i=j.getJSONArray("interruptions")
        val tags=l.getJSONArray("tags")
        return FocusSession(j.getString("id"),j.getString("title"),preset(j.getJSONObject("preset")),
            FocusLink(l.nullString("task"),l.nullString("project"),l.nullString("habit"),items(tags,20){tags.getString(it)}.toSet()),
            j.getLong("started"),FocusClock(c.getLong("elapsed"),c.getLong("wall"),c.getInt("boot"),c.getString("process")),
            j.getInt("phase"),items(a,120){FocusSegment(it,a.getLong(it))},FocusStatus.valueOf(j.getString("status")),
            j.nullString("reason")?.let(PauseReason::valueOf),items(i,4){i.getJSONObject(it).let{v->FocusInterruption(PauseReason.valueOf(v.getString("reason")),v.getInt("count"))}},
            j.nullLong("finished"),j.getLong("revision"),j.getLong("flowNotified"))
    }
}
