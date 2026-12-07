package ir.clockapp.core.model

import org.junit.Assert.*
import org.junit.Test

class AlarmBehaviorPreferencesTest {
    @Test fun defaultsPreserveCurrentAudioAndKeys(){
        val d=AlarmBehaviorPreferences.decode()
        assertFalse(d.qrQuietEnabled)
        assertEquals(15,d.qrQuietSeconds)
        assertEquals(VolumeKeyAction.SYSTEM,d.volumeKeyAction)
        assertTrue(d.restoreLockScreen)
    }
    @Test fun invalidStoredValuesUseSafeDefaults(){
        val d=AlarmBehaviorPreferences.decode(true,999,"obsolete",false)
        assertEquals(15,d.qrQuietSeconds)
        assertEquals(VolumeKeyAction.SYSTEM,d.volumeKeyAction)
        assertFalse(d.restoreLockScreen)
    }
    @Test fun supportedValuesRoundTrip(){
        for(seconds in AlarmBehaviorPreferences.allowedQuietSeconds) for(action in VolumeKeyAction.entries){
            assertEquals(AlarmBehaviorPreferences(true,seconds,action,false),AlarmBehaviorPreferences.decode(true,seconds,action.name,false))
        }
    }
}
