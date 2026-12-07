package ir.clockapp.feature.prayer
import ir.clockapp.engine.calendar.PlannerDates
import java.time.LocalDate
/** Null follows today's date in the selected city; explicit dates never drift at midnight. */
internal fun selectedPrayerDate(raw:String?,today:LocalDate):LocalDate=
    (raw?.let(LocalDate::parse)?:today).coerceIn(PlannerDates.min,PlannerDates.max)
internal fun movedPrayerDate(raw:String?,today:LocalDate,days:Long):String=
    selectedPrayerDate(raw,today).plusDays(days).coerceIn(PlannerDates.min,PlannerDates.max).toString()
