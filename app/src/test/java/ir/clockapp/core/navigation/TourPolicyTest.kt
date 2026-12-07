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
    @Test fun guideTopicsAreIndependentAndReachable(){
        assertEquals(12,GuideTopic.entries.size)
        assertEquals(ClockRoute.ALARMS,GuideTopic.SMART.route)
        assertEquals(ClockRoute.CALENDAR,GuideTopic.CALENDAR.route)
        assertEquals(ClockRoute.PRAYER,GuideTopic.PRAYER.route)
        assertEquals(ClockRoute.SETTINGS,GuideTopic.PERSONALIZE.route)
        assertTrue(GuideTopic.entries.all{it.route.canonical==it.route})
    }
}
