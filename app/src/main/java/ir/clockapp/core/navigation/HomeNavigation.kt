package ir.clockapp.core.navigation

/** Stable direct-entry targets. Do not list features that are not implemented. */
enum class EntryAction(val route:ClockRoute){
    NEW_ALARM(ClockRoute.ALARMS), NEW_EVENT(ClockRoute.CALENDAR), NEW_TASK(ClockRoute.CALENDAR), HABITS(ClockRoute.CALENDAR),
    FOCUS(ClockRoute.FOCUS), TIMER(ClockRoute.TIME_TOOLS), STOPWATCH(ClockRoute.TIME_TOOLS), COUNTDOWNS(ClockRoute.TIME_TOOLS),
    WORLD_CLOCK(ClockRoute.CLOCK), WIDGETS(ClockRoute.CLOCK)
}
data class HomePreferences(val startToday:Boolean=false,val showEvents:Boolean=true,val showTimers:Boolean=true,val showFocus:Boolean=true,val showCountdowns:Boolean=true,val showProgress:Boolean=true)

object HomeNavigation {
    fun initial(openCalendar:Boolean,openPrayer:Boolean,openClock:Boolean,openFocus:Boolean=false):ClockRoute=when{
        openFocus->ClockRoute.FOCUS
        openCalendar->ClockRoute.CALENDAR
        openPrayer->ClockRoute.PRAYER
        openClock->ClockRoute.CLOCK
        else->ClockRoute.ALARMS
    }
    fun external(openToday:Boolean,openFocus:Boolean,openCalendar:Boolean,openPrayer:Boolean,openClock:Boolean,openHabits:Boolean=false):ClockRoute?=when{
        openToday->ClockRoute.TODAY
        openFocus->ClockRoute.FOCUS
        openCalendar||openHabits->ClockRoute.CALENDAR
        openPrayer->ClockRoute.PRAYER
        openClock->ClockRoute.CLOCK
        else->null
    }
    fun defaultRoot(prefs:HomePreferences)=if(prefs.startToday)ClockRoute.TODAY else ClockRoute.ALARMS
    fun back(route:ClockRoute,origin:ClockRoute?,permissionOrigin:ClockRoute?,prefs:HomePreferences):ClockRoute? {
        if(route==ClockRoute.PERMISSIONS)return permissionOrigin?.takeUnless{it==route}?:ClockRoute.SETTINGS
        if(origin!=null&&origin!=route)return origin
        return route.parent?:defaultRoot(prefs).takeUnless{it==route}
    }
}
