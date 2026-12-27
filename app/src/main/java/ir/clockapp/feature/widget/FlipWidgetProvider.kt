package ir.clockapp.feature.widget

import ir.clockapp.core.time.AppTime

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Build
import android.util.SizeF
import android.util.TypedValue
import kotlin.math.roundToInt
import android.os.UserManager
import android.view.View
import android.widget.RemoteViews
import ir.clockapp.MainActivity
import ir.clockapp.R
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.clock.nextVisibleAlarm
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.min

class FlipWidgetProvider:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){ids.forEach{update(c,it)};scheduleDate(c)}
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:Bundle){update(c,id)}
    override fun onRestored(c:Context,oldWidgetIds:IntArray,newWidgetIds:IntArray){
        if(!c.getSystemService(android.os.UserManager::class.java).isUserUnlocked)return
        runCatching{
            ClockOptionsStore.restoreWidgetIds(c,oldWidgetIds,newWidgetIds)
            WidgetProfiles.restoreIds(c,oldWidgetIds,newWidgetIds,0)
        }.onFailure{android.util.Log.w("SepidehWidget","Widget ID restore unavailable",it)}
    }
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{ClockOptionsStore.delete(c,key(it));WidgetProfiles.delete(c,it)};scheduleDate(c)}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(dateIntent(c))}
    override fun onReceive(c:Context,intent:Intent){
        super.onReceive(c,intent)
        if(intent.action in listOf(DATE_REFRESH,Intent.ACTION_DATE_CHANGED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)){
            refreshAll(c)
            if(intent.action!=AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)scheduleDate(c)
        }
    }
    companion object{
        private const val DATE_REFRESH="ir.clockapp.WIDGET_DATE_REFRESH"
        fun key(id:Int)="widget_$id"
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,FlipWidgetProvider::class.java))
        fun refreshAll(c:Context){
            if(!c.getSystemService(UserManager::class.java).isUserUnlocked)return
            ids(c).forEach{runCatching{update(c,it)}}
        }
        private fun dateIntent(c:Context)=PendingIntent.getBroadcast(c,0,Intent(c,FlipWidgetProvider::class.java).setAction(DATE_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun scheduleDate(c:Context){
            if(ids(c).isEmpty()||!c.getSystemService(UserManager::class.java).isUserUnlocked)return
            // No per-minute alarms. TextClock is maintained by the host. Date refresh is best effort.
            val device=AppTime.localZone()
            val zones=ids(c).flatMap{id->
                val o=ClockOptionsStore.read(c,key(id))
                listOfNotNull(WidgetZones.primary(o,device),WidgetZones.secondary(o,device))
            }+device
            val next=WidgetZones.nextMidnight(System.currentTimeMillis(),zones)
            runCatching{c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,dateIntent(c))}
        }
        /** Widget background. [panel] is the outer card; digit tiles get only a thin edge. Sizes are in dp. */
        internal fun rounded(color:Int,radius:Float,w:Float,h:Float,panel:Boolean=false):Bitmap{
            val density=android.content.res.Resources.getSystem().displayMetrics.density
            // Drawn close to screen resolution so edges stay sharp, within a small memory budget.
            val scale=minOf(density,560f/maxOf(w,h,1f),kotlin.math.sqrt(180_000f/maxOf(w*h,1f)))
            val bw=(w*scale).roundToInt().coerceAtLeast(1);val bh=(h*scale).roundToInt().coerceAtLeast(1)
            return Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888).also{b->
                val canvas=Canvas(b)
                val paint=Paint(Paint.ANTI_ALIAS_FLAG)
                // Launchers clip the corners of a widget, so cards and tiles stay inside them.
                val inset=(if(panel)2f else if(minOf(w,h)>40f)3f else 0f)*scale
                val r=(if(panel)maxOf(radius,18f)else if(minOf(w,h)>40f)maxOf(radius,16f)else radius)*scale
                // See-through panels stay plain; solid ones get a soft edge in their own shade.
                val box=RectF(inset,inset,bw-inset,bh-inset)
                if((color ushr 24)<128){paint.color=color;canvas.drawRoundRect(box,r,r,paint)}
                else{
                    val light=((color shr 16 and 255)*299+(color shr 8 and 255)*587+(color and 255)*114)/1000>110
                    val toward=if(light)0 else 255
                    val strength=if(light)0.55f else 0.22f
                    fun edge(shift:Int):Int{val value=color shr shift and 255;return (value+(toward-value)*strength).toInt().coerceIn(0,255)}
                    val line=android.graphics.Color.rgb(edge(16),edge(8),edge(0))
                    val drop=if(panel)2f*scale else 0f
                    if(panel){
                        box.set(inset,inset,bw-inset-drop,bh-inset-drop)
                        paint.color=if(light)line else 0x66000000
                        canvas.drawRoundRect(RectF(inset+drop,inset+drop,bw-inset,bh-inset),r,r,paint)
                    }
                    paint.color=color;canvas.drawRoundRect(box,r,r,paint)
                    val stroke=(if(panel)1.5f else 1f)*scale
                    paint.style=Paint.Style.STROKE;paint.strokeWidth=stroke;paint.color=line
                    box.inset(stroke/2,stroke/2);canvas.drawRoundRect(box,r-stroke/2,r-stroke/2,paint)
                }
            }
        }
        fun update(c:Context,id:Int){
            val m=AppWidgetManager.getInstance(c)
            if(id !in ids(c)||!c.getSystemService(UserManager::class.java).isUserUnlocked)return
            val o=ClockOptionsStore.read(c,key(id))
            val sizes=WidgetBounds.reported(c,id)
            val next=if(o.nextAlarm)nextVisibleAlarm(c)else null
            val v=when{
                Build.VERSION.SDK_INT>=31&&sizes.isNotEmpty()->RemoteViews(sizes.associateWith{size->render(c,id,o,size.width,size.height,next)})
                sizes.size>=2->RemoteViews(render(c,id,o,sizes[1].width,sizes[1].height,next),render(c,id,o,sizes[0].width,sizes[0].height,next))
                else->{val size=sizes.firstOrNull();render(c,id,o,size?.width?:180f,size?.height?:110f,next)}
            }
            m.updateAppWidget(id,v)
        }
        internal fun render(c:Context,id:Int,o:ClockOptions,width:Float,height:Float,next:Long?,preview:Boolean=false):RemoteViews{
            val studio=o.widgetDesign==WidgetDesign.STUDIO
            val v=RemoteViews(c.packageName,if(studio)R.layout.flip_widget_studio else R.layout.flip_widget)
            val metrics=c.resources.displayMetrics
            fun px(dp:Int)=(dp*metrics.density).roundToInt()
            val g=WidgetSizing.calculate(width,height,o.copy(nextAlarm=o.nextAlarm&&next!=null),c.resources.configuration.fontScale)
            v.setViewPadding(R.id.widget_content,px(g.padding),px(g.padding),px(g.padding),px(g.padding))
            val bg=(o.background and 0xffffff) or ((o.opacity*255/100) shl 24)
            v.setImageViewBitmap(R.id.widget_bg,rounded(bg,(o.corner+4).toFloat(),width,height,panel=true))
            val primary=WidgetZones.primary(o)
            val secondary=WidgetZones.secondary(o)
            val hostPrimary=if(WidgetZones.valid(o.primaryZone)==null&&primary==ZoneId.systemDefault())null else AppTime.widgetZoneId(primary)
            val analog=o.face==ClockFaceStyle.ANALOG&&WidgetZones.analogAvailable(o,Build.VERSION.SDK_INT)
            val unified=!analog&&o.widgetDigitalStyle!=WidgetDigitalStyle.TILES
            v.setViewVisibility(R.id.widget_time,if(analog||unified)View.GONE else View.VISIBLE)
            v.setViewVisibility(R.id.widget_unified,if(unified)View.VISIBLE else View.GONE)
            if(unified){
                val minimal=o.widgetDigitalStyle==WidgetDigitalStyle.MINIMAL
                v.setViewVisibility(R.id.widget_unified_bg,if(minimal)View.GONE else View.VISIBLE)
                if(!minimal)v.setImageViewBitmap(R.id.widget_unified_bg,rounded(o.panel,o.corner.toFloat(),width-2*g.padding,g.tileHeight))
                val format=(if(o.twelve)"hh:mm" else "HH:mm")+(if(o.seconds)":ss" else "")
                v.setString(R.id.widget_unified_time,"setTimeZone",hostPrimary)
                v.setCharSequence(R.id.widget_unified_time,"setFormat12Hour",format)
                v.setCharSequence(R.id.widget_unified_time,"setFormat24Hour",format)
                v.setTextColor(R.id.widget_unified_time,ClockColors.safe(o.foreground,if(minimal)o.background else o.panel))
                v.setTextViewTextSize(R.id.widget_unified_time,TypedValue.COMPLEX_UNIT_SP,g.unifiedDigitSp)
                val gravity=when(o.widgetAlignment){
                    WidgetTextAlignment.CENTER->android.view.Gravity.CENTER
                    WidgetTextAlignment.START->android.view.Gravity.CENTER_VERTICAL or (if(o.fa)android.view.Gravity.RIGHT else android.view.Gravity.LEFT)
                    WidgetTextAlignment.END->android.view.Gravity.CENTER_VERTICAL or (if(o.fa)android.view.Gravity.LEFT else android.view.Gravity.RIGHT)
                }
                v.setInt(R.id.widget_unified_time,"setGravity",gravity)
                v.setViewPadding(R.id.widget_unified_time,px(6),0,px(6),0)
            }
            v.setViewVisibility(R.id.widget_analog,if(analog)View.VISIBLE else View.GONE)
            if(analog&&Build.VERSION.SDK_INT>=31){
                v.setString(R.id.widget_analog,"setTimeZone",hostPrimary)
                val ink=ColorStateList.valueOf(ClockColors.safe(o.foreground,o.panel))
                v.setIcon(R.id.widget_analog,"setDial",Icon.createWithBitmap(AnalogDial.bitmap(o)))
                v.setColorStateList(R.id.widget_analog,"setHourHandTintList",ink)
                v.setColorStateList(R.id.widget_analog,"setMinuteHandTintList",ink)
                v.setIcon(R.id.widget_analog,"setSecondHand",if(o.seconds)Icon.createWithResource(c,R.drawable.analog_second)else null)
                if(o.seconds)v.setColorStateList(R.id.widget_analog,"setSecondHandTintList",ColorStateList.valueOf(AnalogDial.accent(o)))
            }
            val panel=rounded(o.panel,o.corner.toFloat(),g.tileWidth,g.tileHeight)
            val clockIds=listOf(R.id.widget_hour,R.id.widget_minute,R.id.widget_second)
            if(!analog&&!unified)listOf(R.id.widget_hour_bg,R.id.widget_minute_bg,R.id.widget_second_bg).forEach{v.setImageViewBitmap(it,panel)}
            listOf(R.id.widget_hour_panel,R.id.widget_minute_panel,R.id.widget_second_panel).forEachIndexed{i,p->
                val last=if(o.seconds)2 else 1
                v.setViewPadding(p,if(i==0)0 else px(g.gap/2),0,if(i==last)0 else px(g.gap-g.gap/2),0)
            }
            listOf(R.id.widget_hour_seam,R.id.widget_minute_seam,R.id.widget_second_seam).forEach{
                v.setInt(it,"setBackgroundColor",o.background)
                v.setViewVisibility(it,View.GONE)
            }
            clockIds.zip(listOf(if(o.twelve)"hh" else "HH","mm","ss")).forEach{(view,format)->
                v.setString(view,"setTimeZone",hostPrimary)
                v.setCharSequence(view,"setFormat12Hour",format);v.setCharSequence(view,"setFormat24Hour",format)
                v.setTextColor(view,ClockColors.safe(o.foreground,o.panel));v.setTextViewTextSize(view,TypedValue.COMPLEX_UNIT_SP,g.digitSp)
            }
            v.setViewVisibility(R.id.widget_second_panel,if(o.seconds)View.VISIBLE else View.GONE)
            v.setString(R.id.widget_ampm,"setTimeZone",hostPrimary)
            v.setViewVisibility(R.id.widget_ampm,if(o.twelve)View.VISIBLE else View.GONE)
            val fg=ClockColors.safe(o.foreground,o.background)
            listOf(R.id.widget_ampm,R.id.widget_settings,R.id.widget_date,R.id.widget_next,R.id.widget_zone,R.id.widget_secondary_city,R.id.widget_secondary_time).forEach{v.setTextColor(it,fg)}
            listOf(R.id.widget_ampm,R.id.widget_date,R.id.widget_next,R.id.widget_zone,R.id.widget_secondary_city,R.id.widget_secondary_time).forEach{v.setTextViewTextSize(it,TypedValue.COMPLEX_UNIT_SP,g.footerSp)}
            val today=WidgetZones.date(System.currentTimeMillis(),primary)
            val date=runCatching{ClockFormat.widgetDate(today,o,g.dateLines,g.shortDate)}.getOrDefault(today.toString())
            v.setViewVisibility(R.id.widget_zone,if(g.showZone)View.VISIBLE else View.GONE)
            v.setTextViewText(R.id.widget_zone,WidgetZones.title(primary.id,o.fa))
            v.setViewVisibility(R.id.widget_secondary_row,if(secondary!=null&&g.showSecondary)View.VISIBLE else View.GONE)
            if(secondary!=null&&g.showSecondary){
                val pattern=if(o.twelve)"hh:mm a" else "HH:mm"
                v.setTextViewText(R.id.widget_secondary_city,WidgetZones.title(secondary.id,o.fa))
                v.setString(R.id.widget_secondary_time,"setTimeZone",AppTime.widgetZoneId(secondary))
                v.setCharSequence(R.id.widget_secondary_time,"setFormat12Hour",pattern)
                v.setCharSequence(R.id.widget_secondary_time,"setFormat24Hour",pattern)
            }
            v.setTextViewText(R.id.widget_date,date)
            v.setInt(R.id.widget_date,"setMaxLines",g.dateLines.coerceAtLeast(1))
            v.setViewVisibility(R.id.widget_date,if(o.date)View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.widget_next,if(next!=null&&g.showNext)View.VISIBLE else View.GONE)
            if(next!=null&&g.showNext)v.setTextViewText(R.id.widget_next,(if(o.fa)"زنگ بعدی: "else "Next: ")+ClockFormat.digits(Instant.ofEpochMilli(next).atZone(AppTime.localZone()).let{z->WeekdayOrder.full(z.dayOfWeek.value-1,o.fa)+" "+z.format(DateTimeFormatter.ofPattern(if(o.twelve)"hh:mm a"else "HH:mm"))},o.digits))
            val settings=WidgetDesignPolicy.settings(o.widgetDesign,o.widgetShowSettings,width,height,c.resources.configuration.fontScale)
            v.setViewVisibility(R.id.widget_settings,if(settings)View.VISIBLE else View.GONE)
            if(studio)v.setViewVisibility(R.id.widget_studio_footer,if(settings||next!=null&&g.showNext)View.VISIBLE else View.GONE)
            v.setContentDescription(R.id.widget_settings,if(o.fa)"تنظیمات این ویجت" else "Settings for this widget")
            if(preview)return v
            val config=PendingIntent.getActivity(c,id,Intent(c,WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_settings,if(settings)config else null)
            val openClock=PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java).putExtra("open_clock",true),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_time,openClock);v.setOnClickPendingIntent(R.id.widget_unified_time,openClock)
            val content=if(studio||!settings)openClock else config
            v.setOnClickPendingIntent(R.id.widget_analog,content)
            v.setOnClickPendingIntent(R.id.widget_zone,content);v.setOnClickPendingIntent(R.id.widget_secondary_row,content)
            v.setOnClickPendingIntent(R.id.widget_date,content)
            if(studio)v.setOnClickPendingIntent(R.id.widget_root,openClock)
            return v
        }
    }
}
