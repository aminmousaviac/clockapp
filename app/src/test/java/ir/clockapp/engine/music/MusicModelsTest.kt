package ir.clockapp.engine.music

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class MusicModelsTest {
    @Test fun fullAndShortClips() {
        assertEquals(Clip(0, 8000), ClipRule().resolve(8000))
        assertEquals(Clip(0, 8000), ClipRule(SegmentMode.FIRST).resolve(8000))
        assertEquals(Clip(20_000,80_000), ClipRule(SegmentMode.MIDDLE).resolve(100_000))
    }
    @Test fun randomInBounds() {
        val r = Random(31)
        repeat(1000) {
            val clip = ClipRule(SegmentMode.RANDOM, 6000).resolve(10000,r)
            assertTrue(clip.startMs in 0..4000); assertEquals(6000L,clip.endMs-clip.startMs)
        }
    }
    @Test fun customClampsIfFileChanges() {
        assertEquals(Clip(999,1000),ClipRule(SegmentMode.CUSTOM,startMs=3000,endMs=5000).resolve(1000))
    }
    @Test fun noRepeatAcrossThousandTracks() {
        val uris = (1..1000).map { it.toString() }
        val r = Random(1); var state = MusicCursor()
        val seen = mutableSetOf<String>()
        repeat(1000) {
            val p = MusicSelection.pick(uris,PlayOrder.SHUFFLE_NO_REPEAT,state,random=r)!!
            assertTrue(seen.add(p.uri)); state=p.cursor
        }
        val next = MusicSelection.pick(uris,PlayOrder.SHUFFLE_NO_REPEAT,state,random=r)!!
        assertNotEquals(state.last,next.uri)
    }
    @Test fun sequentialAndMissing() {
        val uris=listOf("a","b","c")
        assertEquals("b", MusicSelection.pick(uris,PlayOrder.SEQUENTIAL,MusicCursor("a"))!!.uri)
        assertEquals("c", MusicSelection.pick(uris,PlayOrder.SEQUENTIAL,MusicCursor("a"),setOf("b"))!!.uri)
        assertNull(MusicSelection.pick(uris,PlayOrder.SHUFFLE,MusicCursor(),uris.toSet()))
    }
}
