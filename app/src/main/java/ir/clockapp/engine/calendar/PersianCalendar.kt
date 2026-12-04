package ir.clockapp.engine.calendar

import java.time.LocalDate

/** Solar Hijri civil calendar using Borkowski's break-year algorithm (years 1..3177). */
data class PersianDate(val year:Int,val month:Int,val day:Int)
object PersianCalendar {
    private val breaks=intArrayOf(-61,9,38,199,426,686,756,818,1111,1181,1210,1635,2060,2097,2192,2262,2324,2394,2456,3178)
    fun newYear(year:Int):LocalDate {
        require(year in 1..3177)
        val gy=year+621
        var leapJ=-14
        var jp=breaks.first()
        var jump=0
        for(jm in breaks.drop(1)){
            jump=jm-jp
            if(year<jm)break
            leapJ+=jump/33*8+(jump%33)/4
            jp=jm
        }
        val n=year-jp
        leapJ+=n/33*8+(n%33+3)/4
        if(jump%33==4 && jump-n==4)leapJ++
        val leapG=gy/4-(gy/100+1)*3/4-150
        return LocalDate.of(gy,3,20+leapJ-leapG)
    }
    fun leap(year:Int):Boolean {require(year in 1..3176);return newYear(year+1).toEpochDay()-newYear(year).toEpochDay()==366L}
    fun monthLength(year:Int,month:Int):Int{
        require(year in 1..3176 && month in 1..12)
        return when(month){in 1..6->31;in 7..11->30;else->if(leap(year))30 else 29}
    }
    fun toGregorian(p:PersianDate):LocalDate{
        require(p.day in 1..monthLength(p.year,p.month))
        val days=if(p.month<=6)(p.month-1)*31 else 186+(p.month-7)*30
        return newYear(p.year).plusDays((days+p.day-1).toLong())
    }
    fun fromGregorian(date:LocalDate):PersianDate{
        var year=date.year-621
        require(year in 2..3176)
        if(date<newYear(year))year--
        val n=(date.toEpochDay()-newYear(year).toEpochDay()).toInt()
        return if(n<186)PersianDate(year,n/31+1,n%31+1)
        else PersianDate(year,(n-186)/30+7,(n-186)%30+1)
    }
}
enum class CalendarMode { PERSIAN, GREGORIAN, BOTH }
enum class ClockDigits { LATIN, PERSIAN }
enum class DateStyle { FULL, SHORT }
object ClockFormat {
    private val months=listOf("فروردین","اردیبهشت","خرداد","تیر","مرداد","شهریور","مهر","آبان","آذر","دی","بهمن","اسفند")
    private val latinMonths=listOf("Farvardin","Ordibehesht","Khordad","Tir","Mordad","Shahrivar","Mehr","Aban","Azar","Dey","Bahman","Esfand")
    private val weekdays=listOf("دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه","یکشنبه")
    fun digits(text:String,mode:ClockDigits)=text.map{c->
        val n=when(c){in '0'..'9'->c-'0';in '۰'..'۹'->c-'۰';in '٠'..'٩'->c-'٠';else->-1}
        if(n<0)c else if(mode==ClockDigits.PERSIAN)"۰۱۲۳۴۵۶۷۸۹"[n]else "0123456789"[n]
    }.joinToString("")
    fun date(date:LocalDate,calendar:CalendarMode,style:DateStyle,digits:ClockDigits,fa:Boolean):String {
        val p=if(calendar!=CalendarMode.GREGORIAN)PersianCalendar.fromGregorian(date)else null
        val persian=p?.let{if(style==DateStyle.SHORT)"%04d/%02d/%02d".format(java.util.Locale.ROOT,it.year,it.month,it.day)
            else if(fa) "${weekdays[date.dayOfWeek.value-1]}، ${it.day} ${months[it.month-1]} ${it.year}"
            else "${date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL,java.util.Locale.ENGLISH)}, ${it.day} ${latinMonths[it.month-1]} ${it.year}"}
        val gregorian=date.format(java.time.format.DateTimeFormatter.ofPattern(
            if(style==DateStyle.SHORT)"yyyy/MM/dd" else "EEEE, d MMMM yyyy",
            if(fa)java.util.Locale.forLanguageTag("fa")else java.util.Locale.ENGLISH))
        return this.digits(when(calendar){CalendarMode.PERSIAN->persian!!;CalendarMode.GREGORIAN->gregorian;CalendarMode.BOTH->persian+" · "+gregorian},digits)
    }
    /** Widget-specific formatting: one weekday, both calendars kept, deliberate line breaks. */
    fun widgetDate(date:LocalDate,o:ClockOptions,lines:Int,short:Boolean):String {
        val style=if(short)DateStyle.SHORT else o.dateStyle
        if(o.calendar!=CalendarMode.BOTH)return date(date,o.calendar,style,o.digits,o.fa)
        val p=PersianCalendar.fromGregorian(date)
        val locale=if(o.fa)java.util.Locale.forLanguageTag("fa")else java.util.Locale.ENGLISH
        val solar=if(style==DateStyle.SHORT)"%04d/%02d/%02d".format(java.util.Locale.ROOT,p.year,p.month,p.day)
            else "${p.day} "+(if(o.fa)months else latinMonths)[p.month-1]+" ${p.year}"
        val civil=date.format(java.time.format.DateTimeFormatter.ofPattern(if(style==DateStyle.SHORT)"yyyy/MM/dd"else "d MMMM yyyy",locale))
        val weekday=if(style==DateStyle.FULL)WeekdayOrder.full(date.dayOfWeek.value-1,o.fa)+(if(o.fa)"، "else ", ")else ""
        return digits(weekday+solar+(if(lines>=2)"\n"else " · ")+civil,o.digits)
    }
    fun hour(h:Int,twelve:Boolean)=if(twelve)(h%12).let{if(it==0)12 else it}else h
    fun two(n:Int,d:ClockDigits)=digits(n.toString().padStart(2,'0'),d)
}
