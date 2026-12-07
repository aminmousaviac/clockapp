package ir.clockapp.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF

object WidgetBounds{
    fun reported(c:Context,id:Int):List<SizeF> = sizes(AppWidgetManager.getInstance(c).getAppWidgetOptions(id))
    fun sizes(b:Bundle):List<SizeF>{
        @Suppress("DEPRECATION")
        val list=if(Build.VERSION.SDK_INT>=31)b.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().filter{it.width>0&&it.height>0}.distinct().take(6)else emptyList()
        if(list.isNotEmpty())return list
        val w=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0)
        val h=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,0)
        if(w<=0||h<=0)return emptyList()
        val mw=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w).coerceAtLeast(w)
        val mh=b.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,h).coerceAtLeast(h)
        return listOf(SizeF(w.toFloat(),mh.toFloat()),SizeF(mw.toFloat(),h.toFloat())).distinct()
    }
}
