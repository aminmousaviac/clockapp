package ir.clockapp.engine.alarm

import ir.clockapp.core.model.*
import org.junit.Assert.*
import org.junit.Test

class QuietPolicyTest{
    @Test fun conservativeDefaults(){
        assertEquals(0,QuietPolicy.duration(QuietKind.QR,AlarmBehaviorPreferences()))
        assertEquals(0,QuietPolicy.duration(QuietKind.VOLUME,AlarmBehaviorPreferences()))
        AlarmBehaviorPreferences.allowedQuietSeconds.forEach{n->
            assertEquals(n,QuietPolicy.duration(QuietKind.QR,AlarmBehaviorPreferences(qrQuietEnabled=true,qrQuietSeconds=n)))
        }
        assertEquals(0,QuietPolicy.duration(QuietKind.QR,AlarmBehaviorPreferences(qrQuietEnabled=true,qrQuietSeconds=99)))
        assertEquals(15,QuietPolicy.duration(QuietKind.VOLUME,AlarmBehaviorPreferences(volumeKeyAction=VolumeKeyAction.MUTE_TEMPORARY)))
    }
    @Test fun boundedAndNonRenewable(){
        assertTrue(QuietPolicy.eligible(true,false,false,15,1000,30000))
        assertFalse(QuietPolicy.eligible(true,true,false,15,1000,30000))
        assertFalse(QuietPolicy.eligible(true,false,true,15,1000,30000))
        assertFalse(QuietPolicy.eligible(false,false,false,15,1000,30000))
        assertFalse(QuietPolicy.eligible(true,false,false,15,1000,1000))
        assertEquals(16000L,QuietPolicy.deadline(1000,30000,15))
        assertEquals(5000L,QuietPolicy.deadline(1000,5000,15))
    }
}
