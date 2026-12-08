package ir.clockapp.engine.calendar
import java.time.LocalDate

object CalendarWidgetPolicy{
    fun layout(request:CalendarWidgetLayout,w:Float,h:Float,fontScale:Float=1f):CalendarWidgetLayout{
        val factor=fontScale.coerceAtLeast(1f)
        val month=w>=150f*factor&&h>=160f*factor
        val week=w>=140f*factor&&h>=86f*factor
        return when(request){
            CalendarWidgetLayout.AUTO,CalendarWidgetLayout.MONTH->if(month)CalendarWidgetLayout.MONTH else if(week)CalendarWidgetLayout.WEEK else CalendarWidgetLayout.DATE
            CalendarWidgetLayout.WEEK->if(week)CalendarWidgetLayout.WEEK else CalendarWidgetLayout.DATE
            else->request
        }
    }
    fun week(date:LocalDate):List<LocalDate>{
        val first=date.minusDays(((date.dayOfWeek.value+1)%7).toLong())
        return (0L..6L).map{first.plusDays(it)}
    }
    fun move(date:LocalDate,delta:Int,layout:CalendarWidgetLayout,solar:Boolean)=
        if(layout==CalendarWidgetLayout.WEEK)date.plusWeeks(delta.coerceIn(-1,1).toLong()).coerceIn(PlannerDates.min,PlannerDates.max)
        else PlannerDates.moveMonth(date,delta.coerceIn(-1,1),solar)
}
