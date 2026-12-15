package ir.clockapp.engine.smartwake

import ir.clockapp.engine.alarm.AlarmTimes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Goal is a presentation of the existing window, not a second scheduling model. */
enum class WakeGoal { SINGLE, BY_TARGET, AROUND_TARGET, CUSTOM }
enum class WakePreset(val opportunities:Int,val minutes:Int){ LIGHT(3,10), BALANCED(5,20), STRONG(7,30) }
object WakeGoals {
    fun goal(window:WakeWindow):WakeGoal=when{
        window.count==1->WakeGoal.SINGLE
        window.after==0&&window.before>0->WakeGoal.BY_TARGET
        window.before>0&&window.after>0->WakeGoal.AROUND_TARGET
        else->WakeGoal.CUSTOM
    }
    fun window(goal:WakeGoal,preset:WakePreset=WakePreset.BALANCED):WakeWindow=when(goal){
        WakeGoal.SINGLE->WakeWindow(before=0,after=0,count=1)
        WakeGoal.BY_TARGET->WakeWindow(preset.minutes,0,preset.opportunities,5,5,varyDaily=false)
        WakeGoal.AROUND_TARGET->WakeWindow(preset.minutes/2,preset.minutes/2,preset.opportunities,5,5,varyDaily=false)
        WakeGoal.CUSTOM->error("Custom window must come from the user's existing values")
    }
    fun matchingPreset(w:WakeWindow):WakePreset? {
        val g=goal(w)
        if(g==WakeGoal.SINGLE||g==WakeGoal.CUSTOM)return null
        return WakePreset.entries.firstOrNull{window(g,it)==w}
    }
}

/** Shared preparation of a one-shot profile. Preview uses a sentinel generation for a new session;
 * generation does not participate in WakePlanner's offsets. Save uses a fresh UUID. */
object WakeDraftSchedule {
    fun prepare(p:WakeProfile,old:WakeProfile?,now:Long,zone:ZoneId,zoneForYear:(Int)->ZoneId,
        rearmOnce:Boolean=false,fixedDate:LocalDate?=null,newGeneration:()->String):WakeProfile{
        val requested=fixedDate?:p.onceDate?.takeIf{p.dateLocked}
        return if(requested!=null){
            require(p.alarm.days==0)
            val changed=old==null||old.onceDate!=requested||old.alarm.hour!=p.alarm.hour||
                old.alarm.minute!=p.alarm.minute||old.window!=p.window||!old.alarm.enabled||rearmOnce
            if(p.alarm.enabled&&changed)require(requested.atTime(p.alarm.hour,p.alarm.minute)
                .atZone(zoneForYear(requested.year)).toInstant().toEpochMilli()>now){"Dated alarm time has passed"}
            p.copy(onceDate=requested,dateLocked=true,generation=if(changed||p.generation.isBlank())newGeneration()else p.generation)
        }else if(p.alarm.days==0&&p.alarm.enabled&&(old==null||!old.alarm.enabled||p.onceDate==null||
                old.alarm.days!=0||old.dateLocked||old.alarm.hour!=p.alarm.hour||old.alarm.minute!=p.alarm.minute||rearmOnce)){
            val date=Instant.ofEpochMilli(AlarmTimes.next(p.alarm,now,zone)).atZone(zone).toLocalDate()
            p.copy(onceDate=date,generation=newGeneration())
        }else p
    }
    data class Preview(val date:LocalDate,val center:Long,val slots:List<PlannedWake>,val elapsedCount:Int)
    /** Same date search bounds, session exclusions and occurrence calculation as materialization.
     * This is a draft preview, not a receipt for OS registration or already materialized sessions. */
    fun next(p:WakeProfile,now:Long,zone:ZoneId,closed:(String)->Boolean={false}):Preview?{
        if(!p.alarm.enabled)return null
        val today=Instant.ofEpochMilli(now).atZone(p.scheduleZone(zone)).toLocalDate()
        val start=if(p.alarm.days==0)p.onceDate?:return null
            else maxOf(today.minusDays(2),p.pausedUntil?.plusDays(1)?:today.minusDays(2))
        for(i in 0..(if(p.alarm.days==0)0 else 370)){
            val date=start.plusDays(i.toLong())
            if(closed(p.session(date)))continue
            val slots=WakePlanner.occurrences(p,date,zone)
            val future=slots.filter{it.at>now}
            if(future.isEmpty())continue
            val center=future.first().let{it.at-it.offset*60_000L}
            return Preview(date,center,future,slots.size-future.size)
        }
        return null
    }
}
