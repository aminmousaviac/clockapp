package ir.clockapp.engine.calendar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.sin
import kotlin.math.cos

/** Shared dial renderer; live hands are drawn by the host or Compose. */
object AnalogDial {
    fun accent(o:ClockOptions):Int=ClockColors.safe(when(o.analogStyle){
        AnalogStyle.SEPIDEH->0xFF1E99D2.toInt()
        AnalogStyle.MINIMAL->0xFF398695.toInt()
        AnalogStyle.CLASSIC->0xFFB7894E.toInt()
        AnalogStyle.AMOLED->0xFFC7F36B.toInt()
    },o.panel)
    fun preset(o:ClockOptions,s:AnalogStyle):ClockOptions=when(s){
        AnalogStyle.SEPIDEH->o.copy(analogStyle=s,foreground=0xFF123B70.toInt(),panel=0xFFE9F4FF.toInt(),background=0xFFD4E7F7.toInt())
        AnalogStyle.MINIMAL->o.copy(analogStyle=s,foreground=0xFF143239.toInt(),panel=0xFFEDF6F7.toInt(),background=0xFFDCEBED.toInt())
        AnalogStyle.CLASSIC->o.copy(analogStyle=s,foreground=0xFF483827.toInt(),panel=0xFFF2E9D8.toInt(),background=0xFFE4D7BF.toInt())
        AnalogStyle.AMOLED->o.copy(analogStyle=s,foreground=0xFFFFFFFF.toInt(),panel=0xFF101010.toInt(),background=0xFF000000.toInt())
    }
    fun bitmap(o:ClockOptions):Bitmap=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888).also{b->
        b.density=android.util.DisplayMetrics.DENSITY_DEFAULT // match 192dp vector hand bounds at every display density
        val c=Canvas(b);val p=Paint(Paint.ANTI_ALIAS_FLAG)
        p.color=o.panel;c.drawCircle(96f,96f,94f,p)
        val ink=ClockColors.safe(o.foreground,o.panel)
        p.color=accent(o);p.style=Paint.Style.STROKE;p.strokeWidth=1.5f;c.drawCircle(96f,96f,92f,p)
        p.style=Paint.Style.FILL;p.strokeCap=Paint.Cap.ROUND;p.color=ink
        for(i in 0 until 60){
            val major=i%5==0
            if(o.analogStyle==AnalogStyle.MINIMAL&&!major)continue
            val a=i*Math.PI/30.0
            val outer=87f;val inner=if(major)76f else 83f
            p.strokeWidth=if(major)2.8f else .9f;p.alpha=if(major)255 else 150
            c.drawLine(96f+(inner*sin(a)).toFloat(),96f-(inner*cos(a)).toFloat(),96f+(outer*sin(a)).toFloat(),96f-(outer*cos(a)).toFloat(),p)
        }
        p.alpha=255;p.typeface=Typeface.create(if(o.analogStyle==AnalogStyle.CLASSIC)"serif" else "sans-serif",Typeface.NORMAL)
        p.textAlign=Paint.Align.CENTER;p.textSize=13f
        for(n in 1..12){
            if(o.analogStyle==AnalogStyle.MINIMAL&&n%3!=0)continue
            val a=n*Math.PI/6.0
            c.drawText(ClockFormat.digits(n.toString(),o.digits),96f+(64*sin(a)).toFloat(),96f-(64*cos(a)).toFloat()-(p.ascent()+p.descent())/2,p)
        }
        p.color=accent(o);p.typeface=Typeface.create("sans-serif",Typeface.BOLD);p.textSize=9f
        c.drawText("SEPIDEH",96f,56f,p)
    }
}
