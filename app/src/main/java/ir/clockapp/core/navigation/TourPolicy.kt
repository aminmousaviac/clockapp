package ir.clockapp.core.navigation

enum class TourStep(val route:ClockRoute){
    ALARM(ClockRoute.ALARMS), SMART(ClockRoute.ALARMS), CHALLENGES(ClockRoute.CHALLENGES),
    MUSIC(ClockRoute.MUSIC), CLOCK_WIDGET(ClockRoute.CLOCK), PERSONALIZE(ClockRoute.APPEARANCE)
}
data class TourStatus(val firstPending:Boolean=false,val releaseSeen:Int=0,val setupSeen:Boolean=false)
enum class TourOffer { NONE, FIRST, UPDATE }
object TourPolicy{
    fun offer(setupSeen:Boolean,status:TourStatus,version:Int):TourOffer=when{
        !setupSeen->TourOffer.NONE
        status.firstPending->TourOffer.FIRST
        status.releaseSeen<version->TourOffer.UPDATE
        else->TourOffer.NONE
    }
    fun step(index:Int):TourStep?=TourStep.entries.getOrNull(index)
}
