package ir.clockapp.engine.calendar

import kotlin.math.min
data class WidgetSizing(val padding:Int,val gap:Int,val digitSp:Float,val footerSp:Float,
    val dateLines:Int,val shortDate:Boolean,val showNext:Boolean,val footerHeight:Int,val tileWidth:Float,val tileHeight:Float,val showZone:Boolean=false,val showSecondary:Boolean=false,val unifiedDigitSp:Float=digitSp){
    companion object{
        fun calculate(width:Float,height:Float,o:ClockOptions,fontScale:Float=1f):WidgetSizing{
            val w=width.coerceAtLeast(90f);val h=height.coerceAtLeast(70f)
            val pad=min(o.margin,if(h<110||w<150)3 else 12)
            val gap=min(o.gap,if(w<160)3 else 12)
            val scale=fontScale.coerceAtLeast(1f)
            val settings=WidgetDesignPolicy.settings(o.widgetDesign,o.widgetShowSettings,w,h,fontScale)
            val footer=if(o.widgetDesign==WidgetDesign.CLASSIC&&settings)24 else WidgetDesignPolicy.footer(settings,o.nextAlarm&&w>=150&&h>=115)
            val zone=o.primaryZone!=null
            val secondary=o.secondaryZone!=null&&o.secondaryZone!=o.primaryZone&&w>=135&&h>=110
            val next=o.nextAlarm&&w>=150&&h>=(if(secondary)155 else 115)
            val fs=when{w<160||h<110->10f;!next&&h>=145&&w>=205->16f;!next&&h>=125->14f;else->12f}
            val line=(fs*1.35f*scale).coerceAtLeast(13f)
            val short=h<135||w<205
            val lines=if(!o.date)0 else if(o.calendar==CalendarMode.BOTH&&!next&&h>=110&&w>=150)2 else if(short)1 else if(o.calendar==CalendarMode.BOTH||(o.dateStyle==DateStyle.FULL&&w<275))2 else 1
            val am=if(o.twelve)line else 0f
            val n=if(o.seconds)3 else 2
            val tw=((w-2*pad-gap*(n-1))/n).coerceAtLeast(12f)
            val th=(h-2*pad-footer-lines*line-am-(if(zone)line else 0f)-(if(secondary)line else 0f)-4).coerceAtLeast(12f)
            val size=min(tw*.75f,th*.72f).div(scale).coerceIn(9f,112f)*o.widgetDigitScale/100f
            val chars=if(o.seconds)8 else 5
            val unified=min((w-2*pad-12).coerceAtLeast(12f)/(chars*.60f),th*.72f).div(scale).coerceIn(8f,112f)*o.widgetDigitScale/100f
            return WidgetSizing(pad,gap,size,fs,lines,short,next,footer,tw,th,zone,secondary,unified)
        }
    }
}
