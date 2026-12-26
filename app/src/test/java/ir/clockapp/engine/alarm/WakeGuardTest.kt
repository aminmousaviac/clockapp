package ir.clockapp.engine.alarm

import org.junit.Assert.*
import org.junit.Test

class WakeGuardTest {
    @Test fun lockHoldsFromRingUntilSafetyLimit(){
        assertFalse(WakeGuard.holds(0L,1000L))
        assertTrue(WakeGuard.holds(1000L,1000L))
        assertTrue(WakeGuard.holds(1000L,999L+WakeGuard.MAX_LOCK_MS))
        assertFalse(WakeGuard.holds(1000L,1000L+WakeGuard.MAX_LOCK_MS))
    }
}
