package ir.clockapp.core.designsystem

/** Turns any stock, named or personal palette into its neobrutalist version, keeping the theme's own hue. */
internal object NeoPalette {
    const val INK=0xFF111111
    const val PAPER=0xFFFFF8E7
    data class Look(val palette:ClockPalette,val fill:Long,val shadow:Long)

    fun mix(a:Long,b:Long,t:Double):Long {
        fun channel(shift:Int):Long{
            val x=(a shr shift) and 255;val y=(b shr shift) and 255
            return (x+(y-x)*t).toLong().coerceIn(0L,255L) shl shift
        }
        return 0xFF000000 or channel(16) or channel(8) or channel(0)
    }
    /** Ink or paper, whichever reads better on the given fill. */
    fun on(fill:Long):Long=if(ClockPalettes.contrast(INK,fill)>=ClockPalettes.contrast(PAPER,fill))INK else PAPER

    private fun readable(color:Long,first:Long,second:Long,toward:Long):Long {
        var step=0
        var result=color
        while(step<10&&minOf(ClockPalettes.contrast(result,first),ClockPalettes.contrast(result,second))<4.5){
            step++;result=mix(color,toward,step/10.0)
        }
        return result
    }

    fun derive(p:ClockPalette,stock:Boolean):Look {
        if(stock)return if(p.dark)Look(p.copy(background=0xFF161616,surface=0xFF242424,primary=0xFFFFD23F,onSurface=PAPER,
            onPrimary=INK,muted=0xFFCFC8B8,outline=0xFFD9D2C2),0xFF3A3420,0xFF8A7422)
        else Look(p.copy(background=0xFFFFF4D6,surface=0xFFFFFFFF,primary=0xFF4530C9,onSurface=INK,
            onPrimary=0xFFFFFFFF,muted=0xFF45423A,outline=INK),0xFFFFE27A,INK)
        val surface=p.surface
        val text=on(surface)
        val tinted=mix(p.background,p.primary,if(p.dark)0.06 else 0.12)
        val background=if(ClockPalettes.contrast(text,tinted)>=4.5)tinted else surface
        val primary=readable(p.primary,background,surface,text)
        var strength=if(p.dark)0.24 else 0.30
        var fill=mix(surface,p.primary,strength)
        while(strength>0.0&&ClockPalettes.contrast(text,fill)<4.5){
            strength-=0.04;fill=mix(surface,p.primary,strength.coerceAtLeast(0.0))
        }
        val line=if(text==INK)INK else mix(PAPER,surface,0.18)
        val muted=readable(mix(text,surface,0.25),background,surface,text)
        // Light themes get the classic ink shadow; dark themes a softer one in their accent color.
        val shadow=if(text==INK)INK else mix(primary,background,0.5)
        return Look(p.copy(background=background,surface=surface,primary=primary,onSurface=text,onPrimary=on(primary),
            muted=muted,outline=line),fill,shadow)
    }
}
