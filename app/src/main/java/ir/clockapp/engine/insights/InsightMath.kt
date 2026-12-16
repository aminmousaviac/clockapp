package ir.clockapp.engine.insights

import ir.clockapp.core.time.AppTime

import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.WakeEvent
import ir.clockapp.engine.music.MusicPlaybackEvent
import ir.clockapp.engine.challenge.*
import java.time.*
import kotlin.math.*

data class WakeDay(val session:String,val profile:String,val target:Long,val confirmed:Long,val delayMinutes:Double,val alarms:Int)
data class TrackStat(val title:String,val samples:Int,val confirmed:Int,val medianSeconds:Double?)
data class ChallengeStat(val kind:ChallengeKind,val solved:Int,val unavailable:Int,val medianSeconds:Double?)
data class InsightReport(val days:List<WakeDay>,val observedSessions:Int,val confirmedSessions:Int,val knownTargets:Int,
    val onTime:Int,val averageDelay:Double?,val averageClockMinute:Int?,val fired:Int,val snoozed:Int,
    val dismissed:Int,val missed:Int,val timedOut:Int,val checksConfirmed:Int,val checksMissed:Int,val emergency:Int,
    val tracks:List<TrackStat>,val challenges:List<ChallengeStat>,val suggestions:List<String>,
    val skipped:Int=0,val legacyConfirmed:Int=0,val withinFive:Int=0,val medianDelay:Double?=null,val activeDays:Int=0)
object InsightMath {
    private fun median(values:List<Double>):Double? {
        val a=values.sorted();if(a.isEmpty())return null
        return (a[(a.size-1)/2]+a[a.size/2])/2
    }
    private fun through(sorted:List<Long>,at:Long):Int{
        var low=0;var high=sorted.size
        while(low<high){val mid=low+(high-low)/2;if(sorted[mid]<=at)low=mid+1 else high=mid}
        return low
    }
    fun report(alarms:List<AlarmEvent>,wakes:List<WakeEvent>,music:List<MusicPlaybackEvent>,challenges:List<ChallengeEvent>,
        since:Long,profile:String?,zone:ZoneId=AppTime.localZone()):InsightReport {
        val a=alarms.filter{!it.timer&&!it.test&&(profile==null||it.profileId==profile)}
        val recent=a.filter{it.recordedAt>=since}
        val w=wakes.filter{it.at>=since&&(profile==null||it.profileId==profile)}
        val initial=w.filter{it.checkIndex==0&&it.outcome=="CONFIRMED"}.groupBy{it.session}.map{(_,v)->v.minBy{it.at}}
        // Index once. Large restored histories must not scan every alarm for every wake day.
        val ringsBySession=a.asSequence().filter{it.session!=null&&it.checkIndex==0&&it.outcome==AlarmOutcome.FIRED}
            .groupBy{requireNotNull(it.session)}.mapValues{(_,v)->v.map{it.recordedAt}.sorted()}
        val days=initial.filter{it.targetAt>0}.map{e->WakeDay(e.session,e.title,e.targetAt,e.at,(e.at-e.targetAt)/60000.0,
            through(ringsBySession[e.session].orEmpty(),e.at))}.sortedBy{it.confirmed}
        val observed=(recent.filter{it.checkIndex==0&&it.outcome in listOf(AlarmOutcome.FIRED,AlarmOutcome.MISSED,AlarmOutcome.COALESCED)}.mapNotNull{it.session}+initial.map{it.session}).distinct().size
        // Circular mean avoids an incorrect noon average for 23:59 and 00:01.
        val angles=initial.map{Instant.ofEpochMilli(it.at).atZone(zone).let{z->(z.hour*60+z.minute)*2*PI/1440}}
        val avgClock=if(angles.isEmpty())null else {
            val x=angles.map{cos(it)}.average();val y=angles.map{sin(it)}.average()
            if(hypot(x,y)<.1)null else ((atan2(y,x)*1440/(2*PI)).roundToInt()+1440)%1440
        }
        fun count(o:AlarmOutcome)=recent.count{it.outcome==o}
        val byKey=a.groupBy{it.id to it.scheduledAt}
        fun key(token:String):Pair<Long,Long>?{
            val p=token.split('/');if(p.size!=3)return null
            return (p[0].toLongOrNull()?:return null) to (p[2].toLongOrNull()?:return null)
        }
        fun linked(token:String):List<AlarmEvent>{
            val k=key(token)?:return emptyList()
            val kind=runCatching{AlarmKind.valueOf(token.split('/')[1])}.getOrNull()?:return emptyList()
            return byKey[k].orEmpty().filter{it.kind==null||it.kind==kind}
        }
        val allowed=music.filter{m->m.readyAt>=since&&linked(m.occurrence).any{it.outcome==AlarmOutcome.FIRED}}
        // One observation per occurrence: last track ready before the first terminal action.
        val attributed=allowed.groupBy{it.occurrence}.mapNotNull{(_,v)->
            val events=linked(v.first().occurrence)
            val terminal=events.filter{it.outcome in listOf(AlarmOutcome.AWAKE_CONFIRMED,AlarmOutcome.DISMISSED,AlarmOutcome.SNOOZED,AlarmOutcome.TIMED_OUT,AlarmOutcome.SKIPPED,AlarmOutcome.EMERGENCY_STOPPED)}.minByOrNull{it.recordedAt}
                ?:return@mapNotNull null
            val track=v.filter{it.readyAt<=terminal.recordedAt}.maxByOrNull{it.readyAt}?:return@mapNotNull null
            Triple(track,terminal,if(terminal.outcome==AlarmOutcome.AWAKE_CONFIRMED)(terminal.recordedAt-track.readyAt)/1000.0 else null)
        }
        val tracks=attributed.groupBy{it.first.uri}.map{(_,v)->TrackStat(v.last().first.title,v.size,v.count{it.third!=null},median(v.mapNotNull{it.third}))}
            .sortedWith(compareByDescending<TrackStat>{it.samples}.thenBy{it.title})
        val c=challenges.filter{it.at>=since&&(profile==null||it.profileId==profile)&&linked(it.occurrence).any{e->e.outcome==AlarmOutcome.FIRED}}
        val cs=c.filter{it.kind!=null}.groupBy{it.kind!!}.map{(k,v)->
            val solved=v.filter{it.outcome=="SOLVED"||it.outcome=="FALLBACK_SOLVED"}
            ChallengeStat(k,solved.size,v.count{it.outcome=="UNAVAILABLE"},median(solved.map{it.durationMs/1000.0}))
        }.sortedBy{it.kind.ordinal}
        // Old releases logged emergency as challenge event; new releases log a distinct terminal alarm outcome.
        val emergencyEvents=recent.filter{it.outcome==AlarmOutcome.EMERGENCY_STOPPED}
        val legacyEmergency=c.filter{it.outcome=="EMERGENCY_STOP"&&linked(it.occurrence).none{e->e.outcome==AlarmOutcome.EMERGENCY_STOPPED}}
            .distinctBy{it.occurrence}.size
        val emergency=emergencyEvents.distinctBy{Triple(it.id,it.scheduledAt,it.kind)}.size+legacyEmergency
        val suggestions=buildList{
            if(days.size<5)add("MORE_DATA")
            else if(days.count{it.delayMinutes>5}*2>=days.size)add("LATE_CONFIRM")
            if(count(AlarmOutcome.SNOOZED)+count(AlarmOutcome.SKIPPED)>=3&&(count(AlarmOutcome.SNOOZED)+count(AlarmOutcome.SKIPPED))*3>=count(AlarmOutcome.FIRED))add("SNOOZE")
            if(w.count{it.outcome=="NO_RESPONSE"}>=2)add("CHECKS")
            if(cs.any{it.unavailable>=2})add("SENSOR")
            if(emergency>=2)add("EMERGENCY")
        }
        return InsightReport(days,observed,initial.size,days.size,days.count{it.delayMinutes<=5},days.map{it.delayMinutes}.takeIf{it.isNotEmpty()}?.average(),
            avgClock,count(AlarmOutcome.FIRED),count(AlarmOutcome.SNOOZED),count(AlarmOutcome.DISMISSED),count(AlarmOutcome.MISSED),count(AlarmOutcome.TIMED_OUT),
            w.count{it.checkIndex>0&&it.outcome=="CONFIRMED"},w.count{it.checkIndex>0&&it.outcome=="NO_RESPONSE"},emergency,tracks,cs,suggestions,
            skipped=count(AlarmOutcome.SKIPPED),legacyConfirmed=recent.count{it.session==null&&it.checkIndex==0&&it.outcome==AlarmOutcome.AWAKE_CONFIRMED},
            withinFive=days.count{abs(it.delayMinutes)<=5},medianDelay=median(days.map{it.delayMinutes}),
            activeDays=initial.map{Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate()}.distinct().size)
    }
}
