package ir.clockapp.engine.calendar
import ir.clockapp.core.designsystem.ClockPalettes
object ClockColors{
    fun safe(fg:Int,bg:Int):Int{
        val a=fg.toLong() and 0xffffffffL;val b=bg.toLong() and 0xffffffffL
        if(ClockPalettes.contrast(a,b)>=4.5)return fg
        return if(ClockPalettes.contrast(0xffffffffL,b)>=ClockPalettes.contrast(0xff000000L,b))0xffffffff.toInt()else 0xff000000.toInt()
    }
    val presets get()=ClockPalettes.choices
}
