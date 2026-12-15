package ir.clockapp.engine.habits

import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.PlannerLimits
import java.time.LocalDate

enum class HabitUnit { COUNT, TIME }
enum class GoalPeriod { DAY, WEEK, MONTH }
enum class HabitSource { MANUAL, TASK, FOCUS }
data class Habit(val id:String,val title:String,val unit:HabitUnit,val target:Int,
    val period:GoalPeriod=GoalPeriod.DAY,val weekdays:Int=127,val start:LocalDate,
    val solarMonth:Boolean=true,val paused:Boolean=false,val archived:Boolean=false){
    init{
        PlannerLimits.id(id);require(title.isNotBlank()&&title.length<=150)
        require(target in 1..(if(unit==HabitUnit.TIME)31*86400 else 100000))
        require(weekdays in 1..127);PlannerLimits.date(start)
    }
    fun scheduled(day:LocalDate)=day>=start&&weekdays and (1 shl(day.dayOfWeek.value-1))!=0
}
data class HabitEntry(val habitId:String,val source:HabitSource,val sourceId:String,val date:LocalDate,val amount:Int){
    init{PlannerLimits.id(habitId);require(sourceId.isNotBlank()&&sourceId.length<=450);PlannerLimits.date(date);require(amount in 0..31*86400)}
}
data class HabitDay(val date:LocalDate,val amount:Long,val rest:Boolean)
data class HabitProgress(val from:LocalDate,val through:LocalDate,val recorded:Long,val target:Long,
    val eligibleDays:Int,val reached:Boolean,val restToday:Boolean){
    val ratio get()=if(target<=0)0f else (recorded.toDouble()/target).coerceIn(0.0,1.0).toFloat()
}
object HabitPolicy{
    fun bounds(h:Habit,date:LocalDate):Pair<LocalDate,LocalDate> = when(h.period){
        GoalPeriod.DAY->date to date
        GoalPeriod.WEEK->date.minusDays(((date.dayOfWeek.value+1)%7).toLong()).let{it to it.plusDays(6)}
        GoalPeriod.MONTH->if(h.solarMonth){
            val p=PersianCalendar.fromGregorian(date)
            val first=PersianCalendar.toGregorian(PersianDate(p.year,p.month,1))
            first to (if(p.month==12)PersianCalendar.toGregorian(PersianDate(p.year+1,1,1))else PersianCalendar.toGregorian(PersianDate(p.year,p.month+1,1))).minusDays(1)
        }else date.withDayOfMonth(1) to date.withDayOfMonth(date.lengthOfMonth())
    }
    fun progress(h:Habit,date:LocalDate,days:List<HabitDay>):HabitProgress{
        val (from,through)=bounds(h,date)
        val byDate=days.associateBy{it.date}
        val eligible=generateSequence(from){it.plusDays(1)}.takeWhile{it<=through}.filter{h.scheduled(it)&&byDate[it]?.rest!=true}.toList()
        val sum=eligible.filter{it<=date}.sumOf{byDate[it]?.amount?:0L}
        val target=if(eligible.isEmpty())0L else h.target.toLong()
        return HabitProgress(from,through,sum,target,eligible.size,target>0&&sum>=target,byDate[date]?.rest==true)
    }
    fun canRecord(h:Habit,date:LocalDate,today:LocalDate,rest:Boolean)=
        !h.paused&&!h.archived&&date<=today&&h.scheduled(date)&&!rest
    fun manualId(date:LocalDate)=date.toString()
    fun taskSourceId(taskId:String,occurrence:LocalDate?)="${taskId.length}:$taskId/${occurrence?:"single"}"
}
