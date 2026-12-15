package ir.clockapp.engine.focus

enum class FocusKind { POMODORO, DEEP, FLOW, CUSTOM }
enum class PhaseKind { WORK, SHORT_BREAK, LONG_BREAK }
enum class FocusStatus { RUNNING, PAUSED, COMPLETED, ABANDONED }
enum class PauseReason { MANUAL, NEXT_PHASE, ALARM, REBOOT }
enum class AlarmPolicy { PAUSE, CONTINUE }

data class FocusPhase(val kind:PhaseKind,val durationMs:Long?){
    init { require(durationMs==null&&kind==PhaseKind.WORK||durationMs!=null&&durationMs in 1000L..86_400_000L) }
}
data class FocusSound(val uri:String?=null,val volume:Int=30,val cue:Boolean=false,val vibrate:Boolean=false){
    init{require(uri==null||uri.startsWith("content://")&&uri.length<=4000);require(volume in 0..100)}
}
data class FocusPreset(val id:String,val title:String,val kind:FocusKind,val phases:List<FocusPhase>,
    val autoAdvance:Boolean=false,val alarmPolicy:AlarmPolicy=AlarmPolicy.PAUSE,val flowBreakMs:Long?=null,val sound:FocusSound=FocusSound()){
    init {
        require(id.isNotBlank()&&id.length<=200&&title.isNotBlank()&&title.length<=150)
        require(phases.size in 1..120&&phases.first().kind==PhaseKind.WORK)
        require(phases.sumOf{it.durationMs?:0}<=7*86_400_000L)
        require(if(kind==FocusKind.FLOW)phases.size==1&&phases[0].durationMs==null else phases.all{it.durationMs!=null})
        require(flowBreakMs==null||kind==FocusKind.FLOW&&flowBreakMs in 60_000L..86_400_000L)
    }
}
object FocusPresets{
    fun pomodoro(id:String="builtin-pomodoro",title:String="Pomodoro",work:Int=25,short:Int=5,long:Int=15,
        rounds:Int=4,longEvery:Int=4,auto:Boolean=false,finalBreak:Boolean=true):FocusPreset{
        require(work in 1..1440&&short in 1..1440&&long in 1..1440&&rounds in 1..60&&longEvery in 1..60)
        val phases=buildList{
            repeat(rounds){i->
                add(FocusPhase(PhaseKind.WORK,work*60_000L))
                if(i<rounds-1||finalBreak){
                    val big=(i+1)%longEvery==0
                    add(FocusPhase(if(big)PhaseKind.LONG_BREAK else PhaseKind.SHORT_BREAK,(if(big)long else short)*60_000L))
                }
            }
        }
        return FocusPreset(id,title,FocusKind.POMODORO,phases,auto)
    }
    fun deep(minutes:Int=50,id:String="builtin-deep-$minutes",title:String="Deep focus"):FocusPreset{
        require(minutes in 1..1440)
        return FocusPreset(id,title,FocusKind.DEEP,listOf(FocusPhase(PhaseKind.WORK,minutes*60_000L)))
    }
    fun flow(id:String="builtin-flow",title:String="Flow",remindMinutes:Int?=null)=FocusPreset(id,title,FocusKind.FLOW,
        listOf(FocusPhase(PhaseKind.WORK,null)),flowBreakMs=remindMinutes?.let{it*60_000L})
    fun custom(id:String,title:String,pattern:List<FocusPhase>,rounds:Int=1,auto:Boolean=false):FocusPreset{
        require(pattern.isNotEmpty()&&rounds in 1..60&&pattern.size<=120/rounds)
        return FocusPreset(id,title,FocusKind.CUSTOM,List(rounds){pattern}.flatten(),auto)
    }
    fun defaults()=listOf(pomodoro(),deep(45),deep(50),deep(90),flow())
}
data class FocusLink(val taskId:String?=null,val projectId:String?=null,val habitId:String?=null,val tags:Set<String> = emptySet()){
    init{require(listOfNotNull(taskId,projectId,habitId).all{it.isNotBlank()&&it.length<=200});require(tags.size<=20&&tags.all{it.isNotBlank()&&it.length<=50})}
}
/** bootCount is authoritative across process restarts; process nonce is fallback only within one process. */
data class FocusClock(val elapsed:Long,val wall:Long,val boot:Int,val process:String){
    init{require(elapsed>=0&&wall>=0&&process.isNotBlank())}
    fun sameBoot(other:FocusClock)=if(boot>=0&&other.boot>=0)boot==other.boot else process==other.process
}
data class FocusSegment(val phaseIndex:Int,val elapsedMs:Long)
data class FocusInterruption(val reason:PauseReason,val count:Int)
data class FocusSession(
    val id:String,val title:String,val preset:FocusPreset,val link:FocusLink,
    val startedAt:Long,val clock:FocusClock,val phase:Int=0,
    val segments:List<FocusSegment> = preset.phases.indices.map{FocusSegment(it,0)},
    val status:FocusStatus=FocusStatus.RUNNING,val pauseReason:PauseReason?=null,
    val interruptions:List<FocusInterruption> = emptyList(),
    val finishedAt:Long?=null,val revision:Long=0,val flowNotified:Long=0
){
    init{
        require(id.isNotBlank()&&id.length<=200&&title.isNotBlank()&&title.length<=150&&startedAt>=0&&revision>=0&&flowNotified>=0)
        require(phase in preset.phases.indices&&segments.size==preset.phases.size)
        require(segments.withIndex().all{(i,s)->s.phaseIndex==i&&s.elapsedMs>=0&&(preset.phases[i].durationMs?.let{s.elapsedMs<=it}?:true)})
        require(segments.drop(phase+1).all{it.elapsedMs==0L})
        require((status==FocusStatus.PAUSED)==(pauseReason!=null))
        require((status in setOf(FocusStatus.COMPLETED,FocusStatus.ABANDONED))==(finishedAt!=null))
        require(interruptions.map{it.reason}.distinct().size==interruptions.size&&interruptions.all{it.count>0})
    }
    val active get()=status==FocusStatus.RUNNING||status==FocusStatus.PAUSED
    val current get()=preset.phases[phase]
    val phaseMs get()=segments[phase].elapsedMs
    val focusMs get()=segments.filter{preset.phases[it.phaseIndex].kind==PhaseKind.WORK}.sumOf{it.elapsedMs}
    val restMs get()=segments.filter{preset.phases[it.phaseIndex].kind!=PhaseKind.WORK}.sumOf{it.elapsedMs}
    val completedWorkPhases get()=segments.count{preset.phases[it.phaseIndex].kind==PhaseKind.WORK&&preset.phases[it.phaseIndex].durationMs==it.elapsedMs}
}
object FocusPolicy{
    fun start(id:String,title:String,preset:FocusPreset,link:FocusLink,now:FocusClock)=FocusSession(id,title,preset,link,now.wall,now)
    private fun mark(s:FocusSession,reason:PauseReason):List<FocusInterruption>{
        if(reason==PauseReason.NEXT_PHASE)return s.interruptions
        val old=s.interruptions.firstOrNull{it.reason==reason}?.count?:0
        return s.interruptions.filterNot{it.reason==reason}+FocusInterruption(reason,(old.toLong()+1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    }
    private fun add(s:FocusSession,ms:Long)=s.copy(segments=s.segments.map{if(it.phaseIndex==s.phase)it.copy(elapsedMs=Math.addExact(it.elapsedMs,ms))else it})
    private fun paused(s:FocusSession,reason:PauseReason,now:FocusClock)=s.copy(status=FocusStatus.PAUSED,pauseReason=reason,clock=now,interruptions=mark(s,reason),revision=s.revision+1)
    private fun terminal(s:FocusSession,status:FocusStatus,now:FocusClock)=s.copy(status=status,pauseReason=null,finishedAt=now.wall,clock=now,revision=s.revision+1)
    /** Same-boot elapsed measurement; no wall-time delta. Reboot/unknown boot never earns time. */
    fun advance(original:FocusSession,now:FocusClock):FocusSession{
        if(!original.active)return original
        if(!original.clock.sameBoot(now)||now.elapsed<original.clock.elapsed){
            return if(original.status==FocusStatus.RUNNING)paused(original,PauseReason.REBOOT,now)
                else original.copy(clock=now,revision=original.revision+1)
        }
        if(original.status!=FocusStatus.RUNNING)return original
        var left=now.elapsed-original.clock.elapsed
        var s=original
        while(true){
            val length=s.current.durationMs
            if(length==null)return if(left==0L)s else add(s,left).copy(clock=now)
            val remaining=length-s.phaseMs
            val used=minOf(left,remaining)
            if(used>0)s=add(s,used)
            left-=used
            if(s.phaseMs<length)return if(now.elapsed==original.clock.elapsed)s else s.copy(clock=now)
            if(s.phase==s.preset.phases.lastIndex)return terminal(s,FocusStatus.COMPLETED,now)
            s=s.copy(phase=s.phase+1,revision=s.revision+1)
            if(!s.preset.autoAdvance)return paused(s,PauseReason.NEXT_PHASE,now)
            if(left==0L)return s.copy(clock=now)
        }
    }
    fun pause(s:FocusSession,now:FocusClock,reason:PauseReason=PauseReason.MANUAL):FocusSession{
        val live=advance(s,now)
        return if(live.status==FocusStatus.RUNNING)paused(live,reason,now)else live
    }
    fun resume(s:FocusSession,now:FocusClock):FocusSession{
        val live=advance(s,now)
        require(live.status==FocusStatus.PAUSED)
        return live.copy(status=FocusStatus.RUNNING,pauseReason=null,clock=now,revision=live.revision+1)
    }
    fun finish(s:FocusSession,now:FocusClock,discard:Boolean=false):FocusSession{
        val live=advance(s,now)
        if(!live.active)return live
        // Explicit manual finish of Flow is complete; early finite finish is incomplete.
        return terminal(live,if(!discard&&live.preset.kind==FocusKind.FLOW)FocusStatus.COMPLETED else FocusStatus.ABANDONED,now)
    }
    fun nextBoundary(s:FocusSession):Long?{
        if(s.status!=FocusStatus.RUNNING)return null
        val remaining=s.current.durationMs?.minus(s.phaseMs)?:s.preset.flowBreakMs?.let{interval->
            val next=Math.multiplyExact(s.flowNotified+1,interval)
            (next-s.phaseMs).coerceAtLeast(0)
        }?:return null
        return Math.addExact(s.clock.elapsed,remaining)
    }
    fun acknowledgeFlow(s:FocusSession):FocusSession{
        val interval=s.preset.flowBreakMs?:return s
        val reached=s.phaseMs/interval
        return if(reached>s.flowNotified)s.copy(flowNotified=reached,revision=s.revision+1)else s
    }
}
