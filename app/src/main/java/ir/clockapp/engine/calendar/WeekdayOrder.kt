package ir.clockapp.engine.calendar

/** Presentation order only. Persisted Monday=0 ... Sunday=6 bits never change. */
data class WeekdayLabel(val bit:Int,val short:String,val full:String)
object WeekdayOrder{
    private val fa=listOf(WeekdayLabel(5,"ش","شنبه"),WeekdayLabel(6,"ی","یکشنبه"),
        WeekdayLabel(0,"د","دوشنبه"),WeekdayLabel(1,"س","سه‌شنبه"),WeekdayLabel(2,"چ","چهارشنبه"),
        WeekdayLabel(3,"پ","پنجشنبه"),WeekdayLabel(4,"ج","جمعه"))
    private val en=listOf(WeekdayLabel(0,"M","Monday"),WeekdayLabel(1,"T","Tuesday"),WeekdayLabel(2,"W","Wednesday"),
        WeekdayLabel(3,"Th","Thursday"),WeekdayLabel(4,"F","Friday"),WeekdayLabel(5,"Sa","Saturday"),WeekdayLabel(6,"Su","Sunday"))
    fun ordered(persian:Boolean)=if(persian)fa else en
    fun selected(mask:Int,persian:Boolean)=ordered(persian).filter{mask and (1 shl it.bit)!=0}
    fun full(bit:Int,persian:Boolean)=ordered(persian).first{it.bit==bit}.full
}
