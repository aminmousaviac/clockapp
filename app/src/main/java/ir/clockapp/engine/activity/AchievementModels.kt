package ir.clockapp.engine.activity

import java.time.LocalDate

/** One row per frozen civil day and kind; sourced from active ledger evidence. */
data class AchievementDay(val day:Long,val kind:String,val events:Long,val value:Long,val onTimeDays:Long,val points:Long)
enum class AchievementMetric { WAKE_DAYS, CHALLENGE_DAYS, TASKS, FOCUS_MINUTES, HABIT_DAYS, ACTIVE_WEEKS }
data class Medal(val metric:AchievementMetric,val tier:Int,val target:Long,val value:Long){
    val id get()="v1:${metric.name}:$tier"
    val reached get()=value>=target
    val ratio get()=(value.toDouble()/target).coerceIn(0.0,1.0).toFloat()
}
data class LevelProgress(val level:Int,val xp:Long,val start:Long,val next:Long){
    val ratio get()=((xp-start).toDouble()/(next-start)).coerceIn(0.0,1.0).toFloat()
}
data class PersonalRecords(val activeDays:Long,val weekDays:Int,val bestWeekDays:Int,
    val activeWeeks:Int,val currentRun:Int,val bestRun:Int,val bestDailyTasks:Long,val bestDailyFocusMinutes:Long)
data class AchievementSnapshot(val level:LevelProgress,val medals:List<Medal>,val records:PersonalRecords)
object AchievementCatalog{
    const val VERSION=1
    const val WEEK_GOAL=3
    fun targets(metric:AchievementMetric):List<Long> = when(metric){
        AchievementMetric.WAKE_DAYS,AchievementMetric.CHALLENGE_DAYS,AchievementMetric.HABIT_DAYS->listOf(1L,7L,30L)
        AchievementMetric.TASKS->listOf(5L,25L,100L)
        AchievementMetric.FOCUS_MINUTES->listOf(25L,300L,1500L)
        AchievementMetric.ACTIVE_WEEKS->listOf(1L,4L,12L)
    }
    fun level(xp:Long):LevelProgress{
        val safe=xp.coerceIn(0L,50_000_000L)
        var level=1;var start=0L;var next=100L
        while(safe>=next){level++;start=next;next+=level*100L}
        return LevelProgress(level,safe,start,next)
    }
    private fun weekStart(day:Long)=day-((LocalDate.ofEpochDay(day).dayOfWeek.value+1)%7)
    /** Three freely chosen activity days qualify a week. The open week is not missed until it ends. */
    fun snapshot(rows:List<AchievementDay>,today:LocalDate):AchievementSnapshot{
        val day=today.toEpochDay()
        val civil=rows.filter{it.day<=day&&it.events>0}
        val week=weekStart(day)
        val days=civil.map{it.day}.toSet()
        val weekCounts=days.groupingBy{weekStart(it)}.eachCount()
        val qualifying=weekCounts.filterValues{it>=WEEK_GOAL}.keys.sorted()
        var last:Long?=null;var run=0;var best=0
        qualifying.forEach{w->
            run=if(last?.plus(7)==w)run+1 else 1
            best=maxOf(best,run);last=w
        }
        val current=if(last==week||last==week-7)run else 0
        fun kind(k:ActivityKind)=rows.filter{it.kind==k.name&&it.events>0}
        val values=mapOf(
            AchievementMetric.WAKE_DAYS to kind(ActivityKind.WAKE).count{it.onTimeDays>0}.toLong(),
            AchievementMetric.CHALLENGE_DAYS to kind(ActivityKind.CHALLENGE).size.toLong(),
            AchievementMetric.TASKS to kind(ActivityKind.TASK).sumOf{it.events},
            AchievementMetric.FOCUS_MINUTES to kind(ActivityKind.FOCUS).sumOf{it.value}/60_000L,
            AchievementMetric.HABIT_DAYS to kind(ActivityKind.HABIT).count{it.value>0}.toLong(),
            AchievementMetric.ACTIVE_WEEKS to qualifying.size.toLong())
        val medals=AchievementMetric.entries.flatMap{m->targets(m).mapIndexed{i,target->Medal(m,i+1,target,values.getValue(m))}}
        val xp=rows.sumOf{ActivityCatalog.credited(ActivityKind.valueOf(it.kind),it.points)}
        return AchievementSnapshot(level(xp),medals,PersonalRecords(days.size.toLong(),weekCounts[week]?:0,
            weekCounts.values.maxOrNull()?:0,qualifying.size,current,best,
            kind(ActivityKind.TASK).maxOfOrNull{it.events}?:0L,(kind(ActivityKind.FOCUS).maxOfOrNull{it.value}?:0L)/60_000L))
    }
}
