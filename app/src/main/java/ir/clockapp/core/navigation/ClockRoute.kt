package ir.clockapp.core.navigation

/** Stable route names rather than positional integers; explicit parent for predictable Back. */
enum class ClockRoute {
    ALARMS,CLOCK,MUSIC,MORE,PROFILES,TIME_TOOLS,CHALLENGES,INSIGHTS,SETTINGS,GENERAL,APPEARANCE,RING_APPEARANCE,PERMISSIONS,BACKUP,ABOUT,ALARM_BEHAVIOR,PRAYER,CALENDAR,TODAY,FOCUS,MISSIONS;
    val tab:ClockRoute get()=when(this){
        PROFILES,CHALLENGES->ALARMS
        TIME_TOOLS->CLOCK
        FOCUS->CALENDAR
        PRAYER->MORE
        MUSIC,INSIGHTS,MISSIONS,SETTINGS,GENERAL,APPEARANCE,RING_APPEARANCE,PERMISSIONS,BACKUP,ABOUT,ALARM_BEHAVIOR->MORE
        else->this
    }
    val parent:ClockRoute? get()=when(this){
        PROFILES,CHALLENGES->ALARMS
        TIME_TOOLS->CLOCK
        FOCUS->CALENDAR
        PRAYER->MORE
        MUSIC,INSIGHTS,MISSIONS,SETTINGS->MORE
        ALARM_BEHAVIOR->SETTINGS
        GENERAL,APPEARANCE,RING_APPEARANCE,PERMISSIONS,BACKUP,ABOUT->SETTINGS
        else->null
    }
    // Retain the old saved route name without exposing a redundant settings screen.
    val canonical:ClockRoute get()=if(this==GENERAL)SETTINGS else this
    val isRoot:Boolean get()=this in tabs
    companion object {
        val tabs=listOf(TODAY,ALARMS,CLOCK,CALENDAR,MORE)
        fun restore(name:String?):ClockRoute=entries.firstOrNull{it.name==name}?.canonical?:ALARMS
    }
}
