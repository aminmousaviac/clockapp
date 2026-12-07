package ir.clockapp.core.designsystem

import kotlin.math.*

/** Pure color conversions; inputs/outputs are opaque ARGB, hue is degrees. */
data class Hsv(val hue:Float,val saturation:Float,val value:Float)
object ColorMath{
    fun blend(foreground:Long,background:Long,opacity:Int):Long{
        val a=opacity.coerceIn(0,100)/100.0
        fun c(shift:Int)=((((foreground shr shift) and 255)*a+((background shr shift) and 255)*(1-a)).roundToInt().toLong() shl shift)
        return 0xff000000L or c(16) or c(8) or c(0)
    }
    fun hsv(argb:Long):Hsv{
        val r=((argb shr 16) and 255)/255f;val g=((argb shr 8) and 255)/255f;val b=(argb and 255)/255f
        val max=maxOf(r,g,b);val min=minOf(r,g,b);val delta=max-min
        val h=if(delta==0f)0f else when(max){r->60f*((g-b)/delta);g->60f*((b-r)/delta+2);else->60f*((r-g)/delta+4)}
        return Hsv((h+360f)%360f,if(max==0f)0f else delta/max,max)
    }
    fun argb(hsv:Hsv):Long{
        val h=((hsv.hue%360f)+360f)%360f
        val s=hsv.saturation.coerceIn(0f,1f);val v=hsv.value.coerceIn(0f,1f)
        val c=v*s;val x=c*(1-abs((h/60f)%2-1));val m=v-c
        val (r,g,b)=when(h.toInt()/60){0->Triple(c,x,0f);1->Triple(x,c,0f);2->Triple(0f,c,x);3->Triple(0f,x,c);4->Triple(x,0f,c);else->Triple(c,0f,x)}
        fun n(f:Float)=((f+m)*255).roundToInt().coerceIn(0,255).toLong()
        return 0xff000000L or (n(r) shl 16) or (n(g) shl 8) or n(b)
    }
}
