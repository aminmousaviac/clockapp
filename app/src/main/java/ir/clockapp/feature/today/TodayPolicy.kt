package ir.clockapp.feature.today

import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.engine.alarm.AlarmState

/** Journal slots are planned, not proof Android will deliver an alarm. */
internal data class TodayAlarmSlot(val alarm:AlarmSpec,val at:Long){
    val kind get()=when {
        alarm.checkIndex>0 -> RingKind.CHECK
        at==alarm.snoozeAt -> RingKind.SNOOZE
        alarm.offsetMinutes!=0 -> RingKind.SECONDARY
        else -> RingKind.TARGET
    }
    fun label(fa:Boolean)=when(kind){
        RingKind.CHECK -> if(fa)"بررسی بیداری" else "Wake-up check"
        RingKind.SNOOZE -> if(fa)"زنگ به تعویق افتاده" else "Snoozed alarm"
        RingKind.SECONDARY -> if(fa)"نوبت فرعی بیدارباش" else "Secondary ring"
        RingKind.TARGET -> if(fa)"زنگ اصلی" else "Main ring"
    }
}
internal enum class RingKind { CHECK, SNOOZE, SECONDARY, TARGET }
internal data class TodayAlarmOverview(val next:TodayAlarmSlot?,val earlierHidden:Boolean,val activeCount:Int,val runningTimers:Int,val pausedTimers:Int)
internal object TodayPolicy {
    fun alarms(state:AlarmState,hiddenProfiles:Set<String>,now:Long):TodayAlarmOverview{
        val alarms=state.alarms.filter{!it.test&&it.timerDurationMs==0L}
        val slots=alarms.flatMap{a->listOf(a.nextAt,a.snoozeAt).filter{it>now}.map{TodayAlarmSlot(a,it)}}
        val first=slots.minByOrNull{it.at}
        val visible=slots.filter{it.alarm.profileId !in hiddenProfiles||it.alarm.offsetMinutes==0||it.alarm.checkIndex>0}.minByOrNull{it.at}
        val activeIds=alarms.map{it.id}.toSet()
        val timers=state.alarms.filter{!it.test&&it.timerDurationMs>0}
        return TodayAlarmOverview(visible,first!=null&&(visible==null||first.at<visible.at),
            state.active.count{it.id in activeIds},timers.count{it.nextAt>now},timers.count{it.nextAt==0L&&it.timerRemainingMs>0})
    }
}
