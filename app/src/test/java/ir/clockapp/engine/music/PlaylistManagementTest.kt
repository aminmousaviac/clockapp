package ir.clockapp.engine.music
import org.junit.Assert.*
import org.junit.Test
class PlaylistManagementTest{
    private fun track(id:String)=Track("content://test/$id",id,"","","",120000)
    @Test fun mergePreservesEffectiveClipsAndDeduplicates(){
        val a=Playlist("a","A",listOf(PlaylistEntry(track("one"))),ClipRule(SegmentMode.FIRST,30000))
        val b=Playlist("b","B",listOf(PlaylistEntry(track("one")),PlaylistEntry(track("two"))),ClipRule(SegmentMode.MIDDLE,45000))
        val p=PlaylistManagement.merge("c","C",listOf(a,b))
        assertEquals(2,p.entries.size)
        assertEquals(a.defaultRule,p.entries[0].rule)
        assertEquals(b.defaultRule,p.entries[1].rule)
        assertEquals(75000L,PlaylistManagement.effectiveDuration(p))
        assertEquals(1,a.entries.size)
    }
    @Test fun replacementPreservesRuleAndOrder(){
        val rule=ClipRule(SegmentMode.CUSTOM,30000,1000,31000)
        val p=Playlist("a","A",listOf(PlaylistEntry(track("one"),rule),PlaylistEntry(track("two"))))
        val q=PlaylistManagement.replace(p,track("one").uri,track("three"))
        assertEquals(rule,q.entries[0].rule)
        assertEquals("three",q.entries[0].track.title)
        assertThrows(IllegalArgumentException::class.java){PlaylistManagement.replace(p,track("one").uri,track("two"))}
    }
}
