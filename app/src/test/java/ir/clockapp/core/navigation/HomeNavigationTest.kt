package ir.clockapp.core.navigation

import org.junit.Assert.*
import org.junit.Test

class HomeNavigationTest {
    @Test fun existingStartAndExplicitLaunchStayStable(){
        assertEquals(ClockRoute.ALARMS,HomeNavigation.defaultRoot(HomePreferences()))
        assertEquals(ClockRoute.TODAY,HomeNavigation.defaultRoot(HomePreferences(startToday=true)))
        assertEquals(ClockRoute.CALENDAR,HomeNavigation.initial(true,false,false))
        assertEquals(ClockRoute.PRAYER,HomeNavigation.initial(false,true,false))
        assertEquals(ClockRoute.CLOCK,HomeNavigation.initial(false,false,true))
        assertEquals(ClockRoute.ALARMS,HomeNavigation.initial(false,false,false))
        assertEquals(ClockRoute.CALENDAR,ClockRoute.restore("CALENDAR"))
        assertEquals(ClockRoute.FOCUS,HomeNavigation.initial(false,false,false,true))
        assertEquals(ClockRoute.CALENDAR,ClockRoute.FOCUS.parent)
    }
    @Test fun backRespectsContextAndRootPreference(){
        val p=HomePreferences(startToday=true)
        assertEquals(ClockRoute.TODAY,HomeNavigation.back(ClockRoute.ALARMS,ClockRoute.TODAY,null,p))
        assertEquals(ClockRoute.MORE,HomeNavigation.back(ClockRoute.PRAYER,null,null,p))
        assertEquals(ClockRoute.CALENDAR,HomeNavigation.back(ClockRoute.PRAYER,ClockRoute.CALENDAR,null,p))
        assertEquals(ClockRoute.ALARMS,HomeNavigation.back(ClockRoute.PERMISSIONS,null,ClockRoute.ALARMS,p))
        assertEquals(ClockRoute.TODAY,HomeNavigation.back(ClockRoute.CLOCK,null,null,p))
        assertNull(HomeNavigation.back(ClockRoute.TODAY,null,null,p))
    }
    @Test fun externalPriorityAndHabits(){
        assertEquals(ClockRoute.TODAY,HomeNavigation.external(true,true,true,true,true,true))
        assertEquals(ClockRoute.FOCUS,HomeNavigation.external(false,true,true,true,true))
        assertEquals(ClockRoute.CALENDAR,HomeNavigation.external(false,false,false,true,true,true))
        assertNull(HomeNavigation.external(false,false,false,false,false))
    }
    @Test fun directEntriesHaveValidRoutes(){
        assertEquals(ClockRoute.ALARMS,EntryAction.NEW_ALARM.route)
        assertEquals(ClockRoute.CALENDAR,EntryAction.NEW_EVENT.route)
        assertEquals(ClockRoute.CALENDAR,EntryAction.NEW_TASK.route)
        assertEquals(EntryAction.NEW_TASK,FeatureSearch.find("کار جدید",true).first().action)
        assertEquals(EntryAction.HABITS,FeatureSearch.find("عادت‌ها و اهداف",true).first().action)
        assertEquals(ClockRoute.TIME_TOOLS,EntryAction.STOPWATCH.route)
        assertEquals(ClockRoute.CLOCK,EntryAction.WORLD_CLOCK.route)
        FeatureSearch.entries.forEach{e->e.action?.let{assertEquals(e.route,it.route)}}
    }
}
