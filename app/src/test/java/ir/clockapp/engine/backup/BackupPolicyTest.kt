package ir.clockapp.engine.backup

import ir.clockapp.core.model.AppSettings
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.music.*
import org.junit.Assert.*
import org.junit.Test

class BackupPolicyTest{
    @Test fun preservesUnmatchedEntriesAndNeverTrustsSourceUri(){
        val t=Track("content://source/1","Morning","Artist","Album","Music",120000)
        val rule=ClipRule(SegmentMode.CUSTOM,30000,1000,31000)
        val p=Playlist("p","Wake",listOf(PlaylistEntry(t,rule)))
        val absent=BackupPolicy.relink(p,emptyList(),"new")
        assertEquals(1,absent.missing)
        assertEquals("unlinked:new:0",absent.entries.single().track.uri)
        assertEquals(rule,absent.entries.single().rule)
        val local=t.copy(uri="content://local/42")
        val found=BackupPolicy.relink(p,listOf(local),"new")
        assertEquals(0,found.missing)
        assertEquals(local,found.entries.single().track)
        assertEquals(1,BackupPolicy.relink(p,listOf(local,local.copy(uri="content://local/43")),"new").missing)
    }
    @Test fun completeClockOptionsRoundTrip(){
        val o=ClockOptions(analogStyle=AnalogStyle.CLASSIC,primaryZone="Asia/Tokyo",secondaryZone="Europe/London",
            widgetDigitalStyle=WidgetDigitalStyle.MINIMAL,widgetAlignment=WidgetTextAlignment.END,widgetDigitScale=80)
        val d=BackupData(AppSettings(),o,emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),widgetStyles=listOf(o))
        val r=BackupCodec.decode(String(BackupPolicy.verifiedBytes(d),Charsets.UTF_8))
        assertEquals(o,r.clock);assertEquals(listOf(o),r.widgetStyles)
    }
}
