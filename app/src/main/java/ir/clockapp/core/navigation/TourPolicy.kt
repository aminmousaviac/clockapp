package ir.clockapp.core.navigation

/** Independent guide topics, not a required sequence. */
enum class GuideTopic(val route:ClockRoute){
    ALARMS(ClockRoute.ALARMS), SMART(ClockRoute.ALARMS), CHALLENGES(ClockRoute.CHALLENGES),
    MUSIC(ClockRoute.MUSIC), CLOCK_WIDGET(ClockRoute.CLOCK), TIME_TOOLS(ClockRoute.TIME_TOOLS),
    CALENDAR(ClockRoute.CALENDAR), PRAYER(ClockRoute.PRAYER), PERSONALIZE(ClockRoute.SETTINGS),
    HEALTH(ClockRoute.PERMISSIONS), BACKUP(ClockRoute.BACKUP), HISTORY(ClockRoute.INSIGHTS)
}
data class TourStatus(val firstPending:Boolean=false,val releaseSeen:Int=0,val setupSeen:Boolean=false,val spotlightNext:String?=null)
enum class TourOffer { NONE, FIRST, UPDATE }
object TourPolicy{
    fun offer(setupSeen:Boolean,status:TourStatus,version:Int):TourOffer=when{
        !setupSeen->TourOffer.NONE
        status.firstPending->TourOffer.FIRST
        status.releaseSeen<version->TourOffer.UPDATE
        else->TourOffer.NONE
    }

}
