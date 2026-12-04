package ir.clockapp.engine.backup
import ir.clockapp.core.model.AppSettings
import ir.clockapp.core.designsystem.CustomPalette
import ir.clockapp.engine.calendar.ClockOptions
import ir.clockapp.engine.ring.RingAppearance
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class BackupV2Test{
    @Test fun v2AndLegacy(){
        val d=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),
            CustomPalette(),mapOf("default" to RingAppearance(dim=20)),emptyMap(),listOf(ClockOptions(gap=8)))
        val encoded=BackupCodec.encode(d)
        val decoded=BackupCodec.decode(encoded)
        assertEquals(d.custom,decoded.custom);assertEquals(d.ring,decoded.ring);assertEquals(d.widgetStyles,decoded.widgetStyles)
        val v1=JSONObject(encoded).put("version",1)
        listOf("custom","ring","images","widgetStyles").forEach{v1.remove(it)}
        val old=BackupCodec.decode(v1.toString())
        assertNull(old.custom);assertTrue(old.ring.isEmpty());assertTrue(old.widgetStyles.isEmpty())
    }
}
