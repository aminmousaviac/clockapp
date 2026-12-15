package ir.clockapp.engine.backup
import ir.clockapp.core.model.AppSettings
import ir.clockapp.core.designsystem.CustomPalette
import ir.clockapp.engine.calendar.ClockOptions
import ir.clockapp.engine.ring.RingAppearance
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class BackupV2Test{
    @Test fun themeLibraryRoundTrip(){
        val palette=CustomPalette(surfaceOpacity=55)
        val d=BackupData(AppSettings(setupSeen=true),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),
            custom=palette,savedThemes=listOf(ir.clockapp.core.designsystem.SavedTheme("one","Morning",palette)))
        val restored=BackupCodec.decode(BackupCodec.encode(d))
        assertEquals(d.custom,restored.custom)
        assertEquals(d.savedThemes,restored.savedThemes)
        val old=JSONObject(BackupCodec.encode(d)).apply{remove("savedThemes")}
        assertTrue(BackupCodec.decode(old.toString()).savedThemes.isEmpty())
    }
    @Test fun plannerBackupRoundTrip(){
        val day=java.time.LocalDate.of(2027,3,21)
        val event=ir.clockapp.engine.calendar.PlannerEvent("event","Nowruz visit",day,repeat=ir.clockapp.engine.calendar.EventRepeat.YEARLY,reminders=setOf(1440))
        val widget=ir.clockapp.engine.calendar.WidgetTemplate("calendar","Month",calendar=ir.clockapp.engine.calendar.CalendarWidgetOptions(layout=ir.clockapp.engine.calendar.CalendarWidgetLayout.MONTH))
        val data=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),namedWidgetTemplates=listOf(widget),plannerEvents=listOf(event))
        val raw=BackupCodec.encode(data)
        val decoded=BackupCodec.decode(raw)
        assertEquals(listOf(event),decoded.plannerEvents)
        assertEquals(listOf(widget),decoded.namedWidgetTemplates)
        assertTrue(BackupCodec.decode(JSONObject(raw).apply{remove("plannerEvents")}.toString()).plannerEvents.isEmpty())
    }
    @Test fun advancedEventRequiresV3AndRoundTrips(){
        val e=ir.clockapp.engine.calendar.PlannerEvent("e","Repeat",java.time.LocalDate.of(2027,1,1),
            repeat=ir.clockapp.engine.calendar.EventRepeat.DAILY,interval=3,allDayMinute=480)
        val data=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),plannerEvents=listOf(e))
        val raw=BackupCodec.encode(data)
        assertEquals(3,JSONObject(raw).getInt("version"))
        assertEquals(listOf(e),BackupCodec.decode(raw).plannerEvents)
    }
    @Test fun widgetTemplatesBackupRoundTrip(){
        val clock=ir.clockapp.engine.calendar.WidgetTemplate("c","Clock",clock=ClockOptions(primaryZone="Asia/Tokyo"))
        val prayer=ir.clockapp.engine.calendar.WidgetTemplate("p","Prayer",prayer=ir.clockapp.engine.calendar.PrayerWidgetOptions(layout=ir.clockapp.engine.calendar.PrayerWidgetLayout.TABLE,opacity=55))
        val data=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),namedWidgetTemplates=listOf(clock,prayer))
        val raw=BackupCodec.encode(data)
        assertEquals(data.namedWidgetTemplates,BackupCodec.decode(raw).namedWidgetTemplates)
        assertTrue(BackupCodec.decode(JSONObject(raw).apply{remove("namedWidgetTemplates")}.toString()).namedWidgetTemplates.isEmpty())
    }
    @Test fun personalColorsBackupRoundTrip(){
        val colors=ir.clockapp.core.designsystem.ColorCollection(listOf(0xff123456L),listOf(0xffabcdefL))
        val palette=ir.clockapp.core.designsystem.SavedTheme("one","Portable",CustomPalette(),0xff112233L)
        val data=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),
            savedThemes=listOf(palette),colorCollection=colors)
        val raw=BackupCodec.encode(data)
        val restored=BackupCodec.decode(raw)
        assertEquals(colors,restored.colorCollection)
        assertEquals(listOf(palette),restored.savedThemes)
        assertNull(BackupCodec.decode(JSONObject(raw).apply{remove("colorCollection")}.toString()).colorCollection)
    }
    @Test fun u12SettingsAndLegacyAbsence(){
        val behavior=ir.clockapp.core.model.AlarmBehaviorPreferences(true,20,ir.clockapp.core.model.VolumeKeyAction.NEXT,false)
        val prayer=ir.clockapp.engine.prayer.PrayerSettings(method=ir.clockapp.engine.prayer.PrayerMethod.JAFARI)
        val notices=ir.clockapp.engine.prayer.PrayerNoticeConfig(mapOf(ir.clockapp.engine.prayer.PrayerEvent.FAJR to 15))
        val data=BackupData(AppSettings(),ClockOptions(),emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),alarmBehavior=behavior,prayer=prayer,prayerNotices=notices)
        val raw=BackupCodec.encode(data)
        val decoded=BackupCodec.decode(raw)
        assertEquals(behavior,decoded.alarmBehavior);assertEquals(prayer,decoded.prayer);assertEquals(notices,decoded.prayerNotices)
        val legacy=JSONObject(raw).apply{listOf("alarmBehavior","prayer","prayerNotices").forEach{remove(it)}}
        val old=BackupCodec.decode(legacy.toString())
        assertNull(old.alarmBehavior);assertNull(old.prayer);assertNull(old.prayerNotices)
    }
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
