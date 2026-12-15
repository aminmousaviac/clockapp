package ir.clockapp.engine.prayer

import org.junit.Assert.*
import org.junit.Test

class PrayerReminderEditTest{
    private val e=PrayerEvent.FAJR
    @Test fun legacyZeroStillMeansAtTime(){
        val old=PrayerNoticeConfig(lead=mapOf(e to 0))
        assertTrue(PrayerReminderEdit.atTime(old,e))
        assertNull(PrayerReminderEdit.before(old,e))
        assertEquals(emptyList<Int>(),PrayerReminderEdit.setAtTime(old,e,false).minutes(e))
        assertEquals(listOf(0),old.minutes(e))
    }
    @Test fun addingEarlierPreservesLegacyExact(){
        val old=PrayerNoticeConfig(lead=mapOf(e to 0),sounds=mapOf(e to PrayerNoticeSound.SILENT),allowEstimated=true)
        val changed=PrayerReminderEdit.setBefore(old,e,10)
        assertEquals(setOf(0,10),changed.minutes(e).toSet())
        assertEquals(old.sounds,changed.sounds)
        assertTrue(changed.allowEstimated)
        assertEquals(listOf(0),PrayerReminderEdit.setBefore(changed,e,null).minutes(e))
        assertEquals(listOf(10),PrayerReminderEdit.setAtTime(changed,e,false).minutes(e))
    }
    @Test fun beforeOnlyAndOtherEventsArePreserved(){
        val other=PrayerEvent.DHUHR
        val old=PrayerNoticeConfig(lead=mapOf(other to 12))
        val before=PrayerReminderEdit.setBefore(old,e,15)
        assertEquals(listOf(15),before.minutes(e))
        assertFalse(PrayerReminderEdit.atTime(before,e))
        val exact=PrayerReminderEdit.setAtTime(before,e,true)
        assertEquals(setOf(0,15),exact.minutes(e).toSet())
        assertEquals(listOf(12),exact.minutes(other))
    }
}
