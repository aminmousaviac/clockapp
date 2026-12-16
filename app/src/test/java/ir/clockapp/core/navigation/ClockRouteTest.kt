package ir.clockapp.core.navigation
import org.junit.Assert.*
import org.junit.Test
class ClockRouteTest{
    @Test fun revisedDestinationsAndLegacyRoute(){
        assertEquals(listOf(ClockRoute.TODAY,ClockRoute.ALARMS,ClockRoute.CLOCK,ClockRoute.CALENDAR,ClockRoute.MORE),ClockRoute.tabs)
        assertEquals(ClockRoute.MORE,ClockRoute.MUSIC.parent)
        assertEquals(ClockRoute.MORE,ClockRoute.PRAYER.parent)
        assertEquals(ClockRoute.ALARMS,ClockRoute.CHALLENGES.parent)
        assertEquals(ClockRoute.CALENDAR,ClockRoute.FOCUS.parent)
        assertEquals(ClockRoute.SETTINGS,ClockRoute.ALARM_BEHAVIOR.parent)
        assertEquals(ClockRoute.SETTINGS,ClockRoute.restore("GENERAL"))
        assertEquals(ClockRoute.ALARMS,ClockRoute.restore("invalid"))
        assertFalse(ClockRoute.MUSIC.isRoot)
        assertTrue(ClockRoute.CALENDAR.isRoot)
    }
    @Test fun tabsAndParents(){
        assertEquals(5,ClockRoute.tabs.size)
        ClockRoute.entries.forEach{r->
            var p=r;var hops=0
            while(p.parent!=null){p=p.parent!!;hops++;assertTrue(hops<=3)}
            assertEquals(r.tab,p)
            assertTrue(p in ClockRoute.tabs)
        }
    }
}
