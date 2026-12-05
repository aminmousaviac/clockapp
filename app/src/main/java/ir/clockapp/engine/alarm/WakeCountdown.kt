package ir.clockapp.engine.alarm

/** Read-only summary of materialized future alarm slots, never an independent scheduler. */
data class WakeCountdown(val firstAt:Long,val targetAt:Long?,val otherEarlierAt:Long?){
    companion object {
        private fun eligible(a:AlarmSpec,s:AlarmState)=!a.test&&a.timerDurationMs==0L&&a.checkIndex==0&&
            (a.session==null||a.session !in s.closedSessions)
        private fun future(a:AlarmSpec,now:Long):List<Long> =
            listOf(a.nextAt,a.snoozeAt).filter{it>now}
        fun from(state:AlarmState,profileId:String,now:Long,legacyId:Long?=null):WakeCountdown?{
            fun own(a:AlarmSpec)=a.profileId==profileId||(legacyId!=null&&a.profileId==null&&a.id==legacyId)
            val eligible=state.alarms.filter{eligible(it,state)}
            val first=eligible.filter(::own).flatMap{a->future(a,now).map{a to it}}.minByOrNull{it.second}?:return null
            val (slot,at)=first
            val target=if(slot.session!=null&&slot.offsetMinutes!=null){
                // Derive the target from an actual regular slot in the same session, including
                // slots before midnight or DST changes. A snoozed slot alone is not a target.
                eligible.firstOrNull{a->own(a)&&a.session==slot.session&&a.nextAt>now&&a.offsetMinutes!=null}
                    ?.let{it.nextAt-it.offsetMinutes!!*60_000L}
            }else null
            val other=eligible.filterNot(::own).flatMap{future(it,now)}.minOrNull()?.takeIf{it<at}
            return WakeCountdown(at,target,other)
        }
        // Floor whole minutes so the displayed available time is never overstated.
        fun minutesUntil(at:Long,now:Long):Long=((at-now).coerceAtLeast(0L))/60_000L
    }
}
