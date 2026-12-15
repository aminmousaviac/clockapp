package ir.clockapp.core.navigation

/** Stable guide-only IDs. Never use EntryAction: the tour must not create drafts or execute tools. */
enum class SpotlightStep(val route:ClockRoute){
    SMART(ClockRoute.ALARMS), CHALLENGES(ClockRoute.CHALLENGES),
    CLOCK_WIDGET(ClockRoute.CLOCK), CALENDAR(ClockRoute.CALENDAR),
    MUSIC(ClockRoute.MUSIC), HISTORY(ClockRoute.INSIGHTS), PERSONALIZE(ClockRoute.SETTINGS);
    val number get()=ordinal+1
    val previous get()=entries.getOrNull(ordinal-1)
    val next get()=entries.getOrNull(ordinal+1)
    companion object{
        fun restore(name:String?):SpotlightStep?=entries.firstOrNull{it.name==name}
        fun start(saved:String?,restart:Boolean=false)=if(restart)entries.first()else restore(saved)?:entries.first()
    }
}

/** Placement uses coordinates relative to the overlay's safe content; no fake rectangle. */
object SpotlightPlacement{
    fun cardAtTop(targetTop:Float,targetBottom:Float,safeTop:Float,safeBottom:Float):Boolean{
        val above=(targetTop-safeTop).coerceAtLeast(0f)
        val below=(safeBottom-targetBottom).coerceAtLeast(0f)
        return above>below
    }
}
