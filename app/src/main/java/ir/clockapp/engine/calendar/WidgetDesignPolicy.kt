package ir.clockapp.engine.calendar

/** Opt-in visual revision; missing persisted key means unchanged classic layout. */
enum class WidgetDesign { CLASSIC, STUDIO }
enum class WidgetTheme { MIDNIGHT, PAPER, JADE, INDIGO }
data class WidgetThemeColors(val background:Int,val panel:Int,val ink:Int,val accent:Int)
object WidgetDesignPolicy{
    fun colors(theme:WidgetTheme)=when(theme){
        WidgetTheme.MIDNIGHT->WidgetThemeColors(0xff141820.toInt(),0xff252c38.toInt(),0xfff3f5fa.toInt(),0xffb7caff.toInt())
        WidgetTheme.PAPER->WidgetThemeColors(0xfffaf7f0.toInt(),0xffeee8dd.toInt(),0xff292a32.toInt(),0xff514491.toInt())
        WidgetTheme.JADE->WidgetThemeColors(0xff122a24.toInt(),0xff214239.toInt(),0xffeefbf4.toInt(),0xff91e0b9.toInt())
        WidgetTheme.INDIGO->WidgetThemeColors(0xff221c36.toInt(),0xff383052.toInt(),0xfffaf6ff.toInt(),0xffcfbaff.toInt())
    }
    fun settings(design:WidgetDesign,requested:Boolean,w:Float,h:Float,font:Float=1f)=
        requested&&(design==WidgetDesign.CLASSIC||w>=180f*font.coerceAtLeast(1f)&&h>=120f*font.coerceAtLeast(1f))
    fun navigation(w:Float,h:Float,font:Float=1f)=w>=180f*font.coerceAtLeast(1f)&&h>=125f*font.coerceAtLeast(1f)
    fun calendarNavigation(layout:CalendarWidgetLayout,w:Float,h:Float,font:Float=1f)=
        navigation(w,h,font)&&(layout!=CalendarWidgetLayout.MONTH||h>=200f*font.coerceAtLeast(1f))
    fun calendarSettings(layout:CalendarWidgetLayout,o:CalendarWidgetOptions,w:Float,h:Float,font:Float=1f)=
        settings(o.design,o.showSettings,w,h,font)&&(o.design==WidgetDesign.CLASSIC||layout!=CalendarWidgetLayout.MONTH||h>=200f*font.coerceAtLeast(1f))
    fun footer(settings:Boolean,navigation:Boolean=false)=if(settings||navigation)32 else 0
    fun clock(o:ClockOptions,theme:WidgetTheme,style:WidgetDigitalStyle):ClockOptions{
        val c=colors(theme)
        return o.copy(widgetDesign=WidgetDesign.STUDIO,widgetDigitalStyle=style,face=ClockFaceStyle.CLEAN,
            background=c.background,panel=c.panel,foreground=c.ink,corner=18,margin=8,gap=6)
    }
    fun calendar(o:CalendarWidgetOptions,theme:WidgetTheme,layout:CalendarWidgetLayout):CalendarWidgetOptions{
        val c=colors(theme)
        return o.copy(design=WidgetDesign.STUDIO,layout=layout,background=c.background,foreground=c.ink,accent=c.accent,corner=22)
    }
    fun prayer(o:PrayerWidgetOptions,theme:WidgetTheme,layout:PrayerWidgetLayout):PrayerWidgetOptions{
        val c=colors(theme)
        return o.copy(design=WidgetDesign.STUDIO,layout=layout,background=c.background,foreground=c.ink,accent=c.accent,corner=22,padding=10)
    }
    /** Dim adjacent days but keep a contrast floor. */
    fun muted(ink:Int,bg:Int):Int{
        fun channel(shift:Int)=(((ink ushr shift and 255)*0.68f+(bg ushr shift and 255)*0.32f).toInt() and 255) shl shift
        return ClockColors.safe(0xff000000.toInt() or channel(16) or channel(8) or channel(0),bg)
    }
}
