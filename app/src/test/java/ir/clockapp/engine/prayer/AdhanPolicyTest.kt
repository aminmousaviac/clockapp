package ir.clockapp.engine.prayer

import org.junit.Assert.*
import org.junit.Test

class AdhanPolicyTest{
    @Test fun optionalAndOnlyAtSelectedPrayerTime(){
        val e=PrayerEvent.FAJR
        assertFalse(PrayerNoticeConfig().fullAudio(e,0))
        val config=PrayerNoticeConfig(atTime=setOf(e),adhanUri="content://local/adhan",adhanEvents=setOf(e))
        assertTrue(config.fullAudio(e,0))
        assertFalse(config.fullAudio(e,10))
        assertFalse(config.fullAudio(PrayerEvent.DHUHR,0))
        assertFalse(config.copy(adhanVolume=0).fullAudio(e,0))
        assertFalse(PrayerReminderEdit.setAtTime(config,e,false).fullAudio(e,0))
    }
}
