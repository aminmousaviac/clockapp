package ir.clockapp.engine.music
import org.junit.Assert.*
import org.junit.Test
class PlaylistEditingTest{
    private fun track(i:Int)=Track("uri:$i","Song $i","Artist","Album","Folder",180000)
    @Test fun preserveOverridesAndOrder(){
        val e=PlaylistEntry(track(1),ClipRule(SegmentMode.FIRST,30000))
        val selected=PlaylistEditing.select(listOf(e),listOf(track(1),track(2),track(2)))
        assertEquals(listOf(e,PlaylistEntry(track(2))),selected)
        assertEquals(listOf("uri:2","uri:1"),PlaylistEditing.move(selected,"uri:1",1).map{it.track.uri})
        assertEquals(selected,PlaylistEditing.move(selected,"uri:1",-1))
    }
    @Test fun batch(){val a=listOf(PlaylistEntry(track(1)),PlaylistEntry(track(2)))
        val rule=ClipRule(SegmentMode.CUSTOM,startMs=3000,endMs=5000)
        val b=PlaylistEditing.apply(a,setOf("uri:1"),rule)
        assertEquals(rule,b[0].rule);assertNull(b[1].rule);assertEquals(a,PlaylistEditing.apply(b,setOf("uri:1"),null))
        assertEquals(listOf(a[1]),PlaylistEditing.clear(a,setOf("uri:1")))
    }
    @Test fun search(){assertEquals(1,PlaylistEditing.filter(listOf(track(1),track(2)),"artist 2",MusicGroup.FOLDER,"Folder").size)}
    @Test fun time(){assertEquals(90000L,PlaylistEditing.parseTime("۱:۳۰")!!);assertEquals(1234L,PlaylistEditing.parseTime("1.234")!!);assertEquals(3723000L,PlaylistEditing.parseTime("1:02:03")!!);assertNull(PlaylistEditing.parseTime("1:60"));assertNull(PlaylistEditing.parseTime("-1"));assertNull(PlaylistEditing.parseTime("NaN"));assertEquals("1:30.125",PlaylistEditing.timeText(90125))}
    @Test fun bounds(){assertEquals(Clip(9,10),PlaylistEditing.range(99,100,10));assertEquals(Clip(0,1),PlaylistEditing.range(-2,-1,10))}
}
