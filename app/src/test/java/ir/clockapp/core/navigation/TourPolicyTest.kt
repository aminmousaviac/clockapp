package ir.clockapp.core.navigation
import org.junit.Assert.*
import org.junit.Test

class TourPolicyTest{
    @Test fun firstAndUpgradeAreDifferent(){
        assertEquals(TourOffer.NONE,TourPolicy.offer(false,TourStatus(),21))
        assertEquals(TourOffer.FIRST,TourPolicy.offer(true,TourStatus(firstPending=true),21))
        assertEquals(TourOffer.UPDATE,TourPolicy.offer(true,TourStatus(),21))
        assertEquals(TourOffer.NONE,TourPolicy.offer(true,TourStatus(releaseSeen=21),21))
        assertEquals(TourOffer.UPDATE,TourPolicy.offer(true,TourStatus(releaseSeen=21),22))
        assertEquals(TourOffer.NONE,TourPolicy.offer(true,TourStatus(releaseSeen=22),21))
    }
    @Test fun sixOrderedSteps(){
        assertEquals(6,TourStep.entries.size)
        assertEquals(ClockRoute.ALARMS,TourPolicy.step(0)?.route)
        assertEquals(ClockRoute.ALARMS,TourPolicy.step(1)?.route)
        assertEquals(ClockRoute.CHALLENGES,TourPolicy.step(2)?.route)
        assertEquals(ClockRoute.MUSIC,TourPolicy.step(3)?.route)
        assertEquals(ClockRoute.CLOCK,TourPolicy.step(4)?.route)
        assertEquals(ClockRoute.APPEARANCE,TourPolicy.step(5)?.route)
        assertNull(TourPolicy.step(-1));assertNull(TourPolicy.step(6))
    }
}
