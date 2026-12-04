package ir.clockapp.engine.music

import kotlin.random.Random

enum class SegmentMode { FULL, FIRST, MIDDLE, RANDOM, CUSTOM }
enum class PlayOrder { SEQUENTIAL, SHUFFLE, SHUFFLE_NO_REPEAT }
enum class EndBehavior { REPEAT, NEXT }
data class Track(
    val uri: String, val title: String, val artist: String, val album: String,
    val folder: String, val durationMs: Long
)
data class ClipRule(
    val mode: SegmentMode = SegmentMode.FULL,
    val lengthMs: Long = 60_000,
    val startMs: Long = 0,
    val endMs: Long = 60_000
) {
    init { require(lengthMs > 0 && startMs >= 0 && endMs > startMs) }
    fun resolve(duration: Long, random: Random = Random.Default): Clip {
        require(duration > 0)
        val length = lengthMs.coerceAtMost(duration)
        return when(mode) {
            SegmentMode.FULL -> Clip(0, duration)
            SegmentMode.FIRST -> Clip(0, length)
            SegmentMode.MIDDLE -> Clip((duration - length) / 2, (duration - length) / 2 + length)
            SegmentMode.RANDOM -> {
                val max = duration - length
                val start = if (max == 0L) 0 else random.nextLong(max + 1)
                Clip(start, start + length)
            }
            SegmentMode.CUSTOM -> {
                val start = startMs.coerceAtMost(duration - 1)
                Clip(start, endMs.coerceIn(start + 1, duration))
            }
        }
    }
}
data class Clip(val startMs: Long, val endMs: Long) {
    init { require(startMs >= 0 && endMs > startMs) }
}
data class PlaylistEntry(val track: Track, val rule: ClipRule? = null)
data class Playlist(
    val id: String, val name: String, val entries: List<PlaylistEntry>,
    val defaultRule: ClipRule = ClipRule(),
    val order: PlayOrder = PlayOrder.SHUFFLE_NO_REPEAT,
    val endBehavior: EndBehavior = EndBehavior.REPEAT
) {
    init { require(id.isNotBlank() && name.isNotBlank()); require(entries.map { it.track.uri }.distinct().size == entries.size) }
    fun rule(entry: PlaylistEntry) = entry.rule ?: defaultRule
}
data class MusicCursor(val last: String? = null, val consumed: Set<String> = emptySet())
data class MusicPick(val uri: String, val cursor: MusicCursor)
object MusicSelection {
    /** Excluded tracks are unavailable during this ringing session, not permanently banned. */
    fun pick(uris: List<String>, order: PlayOrder, cursor: MusicCursor,
             excluded: Set<String> = emptySet(), random: Random = Random.Default): MusicPick? {
        val all = uris.distinct().filterNot { it in excluded }
        if (all.isEmpty()) return null
        val used = cursor.consumed.intersect(uris.toSet())
        val chosen: String
        val nextUsed: Set<String>
        when (order) {
            PlayOrder.SEQUENTIAL -> {
                val index = all.indexOf(cursor.last)
                chosen = all[(index + 1) % all.size]; nextUsed = emptySet()
            }
            PlayOrder.SHUFFLE -> { chosen = all.random(random); nextUsed = emptySet() }
            PlayOrder.SHUFFLE_NO_REPEAT -> {
                val remaining = all.filterNot { it in used }
                val reset = remaining.isEmpty()
                val pool = if (reset) all.filterNot { it == cursor.last }.ifEmpty { all } else remaining
                chosen = pool.random(random)
                nextUsed = (if (reset) emptySet() else used) + chosen
            }
        }
        return MusicPick(chosen, MusicCursor(chosen, nextUsed))
    }
}

/** Player-ready event, not proof that the user heard or woke up to the track. */
data class MusicPlaybackEvent(val occurrence: String, val playlistId: String, val uri: String, val title: String,
    val startMs: Long, val endMs: Long, val readyAt: Long)
