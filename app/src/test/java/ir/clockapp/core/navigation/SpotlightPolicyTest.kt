package ir.clockapp.core.navigation

import org.junit.Assert.*
import org.junit.Test

class SpotlightPolicyTest{
    @Test fun stepsUseRealRoutesAndStableNames(){
        assertEquals(7,SpotlightStep.entries.size)
        assertEquals(7,SpotlightStep.entries.map{it.route}.distinct().size)
        assertTrue(SpotlightStep.entries.all{it.route.canonical==it.route})
        assertEquals(ClockRoute.ALARMS,SpotlightStep.SMART.route)
        assertEquals(ClockRoute.CALENDAR,SpotlightStep.CALENDAR.route)
        assertEquals(ClockRoute.SETTINGS,SpotlightStep.PERSONALIZE.route)
    }
    @Test fun previousNextAndFinishAreBounded(){
        assertNull(SpotlightStep.SMART.previous)
        assertNull(SpotlightStep.PERSONALIZE.next)
        SpotlightStep.entries.dropLast(1).forEach{step->assertEquals(step,step.next?.previous)}
    }
    @Test fun resumeReplayAndUnknownCursor(){
        assertEquals(SpotlightStep.MUSIC,SpotlightStep.start("MUSIC"))
        assertEquals(SpotlightStep.SMART,SpotlightStep.start("MUSIC",restart=true))
        assertEquals(SpotlightStep.SMART,SpotlightStep.start("REMOVED"))
        assertEquals(SpotlightStep.SMART,SpotlightStep.start(null))
        assertNull(SpotlightStep.restore("REMOVED"))
    }
    @Test fun preferSideWithMoreAvailableSpace(){
        assertFalse(SpotlightPlacement.cardAtTop(100f,180f,24f,800f))
        assertTrue(SpotlightPlacement.cardAtTop(600f,670f,24f,800f))
        assertFalse(SpotlightPlacement.cardAtTop(0f,100f,24f,800f))
        assertTrue(SpotlightPlacement.cardAtTop(700f,900f,24f,800f))
    }
    @Test fun savedCursorDoesNotForceOfferForExistingUsers(){
        assertEquals(TourOffer.NONE,TourPolicy.offer(true,TourStatus(false,23,true,"MUSIC"),23))
        assertEquals(TourOffer.UPDATE,TourPolicy.offer(true,TourStatus(false,23,true,"MUSIC"),24))
    }
}
