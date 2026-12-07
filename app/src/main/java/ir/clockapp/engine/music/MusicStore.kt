package ir.clockapp.engine.music

import android.content.Context
import android.os.UserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Music metadata and shuffle history are credential-protected, never copied into Direct Boot. */
object MusicStore {
    private val changes = MutableStateFlow(0L)
    val revision = changes.asStateFlow()
    fun unlocked(c: Context) = c.getSystemService(UserManager::class.java).isUserUnlocked
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("music_v1", Context.MODE_PRIVATE)
    private fun json(rule: ClipRule) = JSONObject().put("mode", rule.mode.name).put("length", rule.lengthMs)
        .put("start", rule.startMs).put("end", rule.endMs)
    private fun rule(o: JSONObject) = ClipRule(SegmentMode.valueOf(o.getString("mode")), o.getLong("length"), o.getLong("start"), o.getLong("end"))
    private fun array(values: Collection<String>) = JSONArray().also { a -> values.forEach { a.put(it) } }
    private fun strings(a: JSONArray) = List(a.length()) { a.getString(it) }
    @Synchronized fun playlists(c: Context): List<Playlist> {
        if (!unlocked(c)) return emptyList()
        val a = JSONArray(prefs(c).getString("playlists", "[]"))
        return List(a.length()) { index ->
            val p = a.getJSONObject(index); val items = p.getJSONArray("entries")
            Playlist(p.getString("id"), p.getString("name"), List(items.length()) { i ->
                val j = items.getJSONObject(i)
                PlaylistEntry(Track(j.getString("uri"), j.getString("title"), j.getString("artist"),
                    j.getString("album"), j.getString("folder"), j.getLong("duration")), j.optJSONObject("rule")?.let(::rule))
            }, rule(p.getJSONObject("default")), PlayOrder.valueOf(p.getString("order")), EndBehavior.valueOf(p.getString("end")))
        }
    }
    private fun write(c: Context, values: List<Playlist>) {
        val a = JSONArray()
        values.forEach { p ->
            val entries = JSONArray()
            p.entries.forEach { e ->
                val t = e.track
                entries.put(JSONObject().put("uri", t.uri).put("title", t.title).put("artist", t.artist)
                    .put("album", t.album).put("folder", t.folder).put("duration", t.durationMs).apply {
                        e.rule?.let { put("rule", json(it)) }
                    })
            }
            a.put(JSONObject().put("id", p.id).put("name", p.name).put("entries", entries)
                .put("default", json(p.defaultRule)).put("order", p.order.name).put("end", p.endBehavior.name))
        }
        check(prefs(c).edit().putString("playlists", a.toString()).commit()) { "Playlist save failed" }
        changes.value++
    }
    @Synchronized fun save(c: Context, p: Playlist) {
        check(unlocked(c))
        val old = playlists(c)
        write(c, if (old.any { it.id == p.id }) old.map { if(it.id == p.id) p else it } else old + p)
    }
    @Synchronized fun saveIfUnchanged(c:Context,previous:Playlist,next:Playlist){
        require(previous.id==next.id)
        check(playlists(c).firstOrNull{it.id==previous.id}==previous){"Playlist changed"}
        save(c,next)
    }
    @Synchronized fun resetSelection(c:Context,id:String){
        check(unlocked(c));require(playlists(c).any{it.id==id})
        check(prefs(c).edit().remove("cursor_$id").commit());changes.value++
    }
    @Synchronized fun delete(c: Context, id: String) {
        check(unlocked(c)); write(c, playlists(c).filterNot { it.id == id })
        prefs(c).edit().remove("cursor_$id").apply()
    }
    @Synchronized fun alarmPlaylist(c: Context, alarmId: Long): String? =
        if (unlocked(c)) prefs(c).getString("alarm_$alarmId", null) else null
    @Synchronized fun bind(c: Context, alarmId: Long, id: String?) {
        check(unlocked(c))
        val edit = prefs(c).edit()
        if (id == null) edit.remove("alarm_$alarmId") else edit.putString("alarm_$alarmId", id)
        check(edit.commit()); changes.value++
    }
    @Synchronized fun recordReady(c: Context, occurrence: String, playlistId: String, track: Track, clip: Clip) {
        if (!unlocked(c) || occurrence.isBlank()) return
        val old = JSONArray(prefs(c).getString("played", "[]"))
        val next = JSONArray()
        for (i in maxOf(0, old.length() - 1999) until old.length()) next.put(old.getJSONObject(i))
        next.put(JSONObject().put("occurrence", occurrence).put("playlist", playlistId)
            .put("uri", track.uri).put("title", track.title).put("start", clip.startMs).put("end", clip.endMs)
            .put("readyAt", System.currentTimeMillis()))
        prefs(c).edit().putString("played", next.toString()).apply()
        ir.clockapp.engine.insights.InsightUpdates.changed()
    }
    @Synchronized fun playbackHistory(c: Context): List<MusicPlaybackEvent> {
        if (!unlocked(c)) return emptyList()
        val a = JSONArray(prefs(c).getString("played", "[]"))
        return List(a.length()) { i -> a.getJSONObject(i).let { j ->
            MusicPlaybackEvent(j.getString("occurrence"), j.getString("playlist"), j.getString("uri"),
                j.getString("title"), j.getLong("start"), j.getLong("end"), j.getLong("readyAt"))
        } }
    }
    @Synchronized fun select(c: Context, playlist: Playlist, excluded: Set<String>): PlaylistEntry? {
        if (!unlocked(c)) return null
        val key = "cursor_${playlist.id}"
        val obj = JSONObject(prefs(c).getString(key, "{}"))
        val cursor = MusicCursor(obj.optString("last").takeIf { it.isNotBlank() },
            strings(obj.optJSONArray("used") ?: JSONArray()).toSet())
        val pick = MusicSelection.pick(playlist.entries.map { it.track.uri }.filterNot{it.startsWith("unlinked:")}, playlist.order, cursor, excluded) ?: return null
        // Reserve before playback so process death cannot cause repeated picks.
        check(prefs(c).edit().putString(key, JSONObject().put("last", pick.uri).put("used", array(pick.cursor.consumed)).toString()).commit())
        return playlist.entries.first { it.track.uri == pick.uri }
    }
}
