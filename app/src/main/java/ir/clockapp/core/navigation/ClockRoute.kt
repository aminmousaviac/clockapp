package ir.clockapp.core.navigation

/** Stable route names rather than positional integers; explicit parent for predictable Back. */
enum class ClockRoute {
    ALARMS,CLOCK,MUSIC,MORE,PROFILES,TIME_TOOLS,CHALLENGES,INSIGHTS,SETTINGS,GENERAL,APPEARANCE,RING_APPEARANCE,PERMISSIONS,BACKUP,ABOUT,ALARM_BEHAVIOR,PRAYER,CALENDAR;
    val tab:ClockRoute get()=when(this){
        PROFILES->ALARMS
        TIME_TOOLS,PRAYER,CALENDAR->CLOCK
        CHALLENGES,INSIGHTS,SETTINGS,GENERAL,APPEARANCE,RING_APPEARANCE,PERMISSIONS,BACKUP,ABOUT,ALARM_BEHAVIOR->MORE
        else->this
    }
    val parent:ClockRoute? get()=when(this){
        PROFILES->ALARMS
        TIME_TOOLS,PRAYER,CALENDAR->CLOCK
        CHALLENGES,INSIGHTS,SETTINGS->MORE
        ALARM_BEHAVIOR->GENERAL
        GENERAL,APPEARANCE,RING_APPEARANCE,PERMISSIONS,BACKUP,ABOUT->SETTINGS
        else->null
    }
    companion object { val tabs=listOf(ALARMS,CLOCK,MUSIC,MORE) }
}
