package ir.clockapp.engine.calendar

import ir.clockapp.engine.prayer.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.*

enum class PrayerWidgetLayout { COMBINED, NEXT, TABLE, CLOCK }
enum class WidgetLanguage { FOLLOW_APP, PERSIAN, ENGLISH }
data class PrayerWidgetOptions(
    val place:PrayerPlace?=null,val method:PrayerMethod?=null,
    val layout:PrayerWidgetLayout=PrayerWidgetLayout.COMBINED,
    val language:WidgetLanguage=WidgetLanguage.FOLLOW_APP,val digits:ClockDigits?=null,
    val calendar:CalendarMode=CalendarMode.PERSIAN,val twelve:Boolean=false,
    val showCity:Boolean=true,val showDate:Boolean=true,val countdown:Boolean=true,
    val events:Set<PrayerEvent> = setOf(PrayerEvent.FAJR,PrayerEvent.DHUHR,PrayerEvent.MAGHRIB),
    val nextFromSelected:Boolean=false,
    val background:Int=0xff10241c.toInt(),val foreground:Int=0xffe7fff2.toInt(),val accent:Int=0xff9be4b1.toInt(),
    val opacity:Int=100,val corner:Int=18,val padding:Int=8,val textScale:Int=100,
    val design:WidgetDesign=WidgetDesign.CLASSIC,val showSettings:Boolean=true,val independent:PrayerSettings?=null
){
    init{require(events.isNotEmpty());require(opacity in 0..100&&corner in 0..32&&padding in 2..16&&textScale in 70..120)}
    fun settings(base:PrayerSettings):PrayerSettings{
        independent?.let{return it}
        val changed=(place!=null&&place!=base.place)||(method!=null&&method!=base.method)
        return base.copy(place=place?:base.place,method=method?:base.method,offsets=if(changed)emptyMap()else base.offsets)
    }
    fun fa(app:Boolean)=when(language){WidgetLanguage.FOLLOW_APP->app;WidgetLanguage.PERSIAN->true;WidgetLanguage.ENGLISH->false}
    fun digitMode(app:Boolean)=digits?:if(fa(app))ClockDigits.PERSIAN else ClockDigits.LATIN
    fun nextEvents()=if(nextFromSelected)events else PrayerEvent.entries.toSet()
}
object PrayerWidgetCodec{
    fun encode(o:PrayerWidgetOptions)=JSONObject()
        .put("place",o.place?.let{PrayerStore.encode(PrayerSettings(place=it)).getJSONObject("place")}?:JSONObject.NULL)
        .put("method",o.method?.name?:JSONObject.NULL).put("layout",o.layout.name).put("language",o.language.name)
        .put("digits",o.digits?.name?:JSONObject.NULL).put("calendar",o.calendar.name).put("twelve",o.twelve)
        .put("city",o.showCity).put("date",o.showDate).put("countdown",o.countdown).put("events",JSONArray(o.events.map{it.name}))
        .put("nextSelected",o.nextFromSelected).put("bg",o.background).put("fg",o.foreground).put("accent",o.accent)
        .put("opacity",o.opacity).put("corner",o.corner).put("padding",o.padding).put("scale",o.textScale).put("design",o.design.name).put("settings",o.showSettings).put("independent",o.independent?.let(PrayerStore::encode)?:JSONObject.NULL)
    fun decode(j:JSONObject):PrayerWidgetOptions{
        val d=PrayerWidgetOptions()
        val p=j.optJSONObject("place")?.let{PrayerStore.decode(JSONObject().put("place",it)).place}
        val events=j.optJSONArray("events")?.let{a->(0 until a.length()).mapNotNull{i->PrayerEvent.entries.firstOrNull{it.name==a.optString(i)}}.toSet()}?.takeIf{it.isNotEmpty()}?:d.events
        return PrayerWidgetOptions(p,PrayerMethod.entries.firstOrNull{it.name==j.optString("method")},
            PrayerWidgetLayout.entries.firstOrNull{it.name==j.optString("layout")}?:d.layout,
            WidgetLanguage.entries.firstOrNull{it.name==j.optString("language")}?:d.language,
            ClockDigits.entries.firstOrNull{it.name==j.optString("digits")},
            CalendarMode.entries.firstOrNull{it.name==j.optString("calendar")}?:d.calendar,j.optBoolean("twelve"),
            j.optBoolean("city",true),j.optBoolean("date",true),j.optBoolean("countdown",true),events,j.optBoolean("nextSelected"),
            j.optInt("bg",d.background) or 0xff000000.toInt(),j.optInt("fg",d.foreground) or 0xff000000.toInt(),j.optInt("accent",d.accent) or 0xff000000.toInt(),
            j.optInt("opacity",100).coerceIn(0,100),j.optInt("corner",18).coerceIn(0,32),j.optInt("padding",8).coerceIn(2,16),j.optInt("scale",100).coerceIn(70,120),WidgetDesign.entries.firstOrNull{it.name==j.optString("design")}?:WidgetDesign.CLASSIC,j.optBoolean("settings",true),j.optJSONObject("independent")?.let(PrayerStore::decode))
    }
}
data class PrayerWidgetSizing(val padding:Int,val headerSp:Float,val detailSp:Float,val nextSp:Float,val countdownSp:Float,
    val city:Boolean,val date:Boolean,val clock:Boolean,val next:Boolean,val countdown:Boolean,val detailRows:Int){
    companion object{
        fun calculate(w:Float,h:Float,o:PrayerWidgetOptions,fontScale:Float=1f):PrayerWidgetSizing{
            val width=w.coerceAtLeast(90f);val height=h.coerceAtLeast(70f)
            if(o.design==WidgetDesign.STUDIO)return studio(width,height,o,fontScale)
            val pad=o.padding.coerceAtMost(if(height<125||width<150)4 else 16)
            val font=fontScale.coerceAtLeast(1f)
            val scale=(o.textScale/100f)*(if(width<150||height<125)0.85f else 1f)
            val header=(12f*scale).coerceAtLeast(9f);val detail=(12f*scale).coerceAtLeast(9f)
            val nextSp=(16f*scale).coerceAtLeast(11f);val countSp=(20f*scale).coerceAtLeast(14f)
            var room=(height-2*pad-(if(o.showSettings)25 else 0)).coerceAtLeast(0f) // reserve settings and small launcher padding
            fun take(sp:Float):Boolean{val need=sp*1.35f*font;if(room<need)return false;room-=need;return true}
            val next=o.layout!=PrayerWidgetLayout.TABLE
            if(next)room=(room-nextSp*1.6f*font).coerceAtLeast(0f)
            val clock=o.layout==PrayerWidgetLayout.CLOCK&&take(countSp)
            val countdown=next&&o.countdown&&take(countSp)
            // Table-only prioritizes actual event rows over optional header fields.
            if(o.layout==PrayerWidgetLayout.TABLE)room=(room-detail*1.45f*font).coerceAtLeast(0f)
            val city=o.showCity&&take(header)
            // Combined/clock layouts reserve a row of selected prayer times before the optional date when compact.
            val reserve=if(o.layout in listOf(PrayerWidgetLayout.COMBINED,PrayerWidgetLayout.CLOCK)&&height<150)detail*1.45f*font else 0f
            val date=o.showDate&&room>=reserve+header*1.35f*font&&take(header)
            val rows=when(o.layout){
                PrayerWidgetLayout.NEXT->0
                PrayerWidgetLayout.TABLE->(1+(room/(detail*1.45f*font)).toInt()).coerceIn(1,o.events.size)
                else->(room/(detail*1.45f*font)).toInt().coerceIn(0,o.events.size)
            }
            return PrayerWidgetSizing(pad,header,detail,nextSp,countSp,city,date,clock,next,countdown,rows)
        }
        private fun studio(w:Float,h:Float,o:PrayerWidgetOptions,fontScale:Float):PrayerWidgetSizing{
            val font=fontScale.coerceAtLeast(1f)
            val pad=o.padding.coerceAtMost(if(h<125||w<150)5 else 16)
            val scale=o.textScale/100f
            val header=minOf(12f*scale,(w-2*pad)/13f/font).coerceAtLeast(8f)
            val detail=minOf(14f*scale,(w-2*pad)/15f/font).coerceAtLeast(8f)
            val next=o.layout!=PrayerWidgetLayout.TABLE
            val footer=WidgetDesignPolicy.footer(WidgetDesignPolicy.settings(o.design,o.showSettings,w,h,font))
            var room=(h-2*pad-footer-4).coerceAtLeast(0f)
            val nextSize=minOf(30f*scale,(w-2*pad)/6.7f/font,(room/font-header*1.35f)/1.35f).coerceAtLeast(10f)
            val count=minOf(15f*scale,nextSize).coerceAtLeast(9f)
            fun take(sp:Float):Boolean{
                val need=sp*1.45f*font
                if(room<need)return false
                room-=need;return true
            }
            if(next)room=(room-(header+nextSize)*1.45f*font).coerceAtLeast(0f)
            val row=detail*1.45f*font
            // Preserve a prayer time in table mode before ancillary information.
            if(o.layout==PrayerWidgetLayout.TABLE)room=(room-row).coerceAtLeast(0f)
            val clock=o.layout==PrayerWidgetLayout.CLOCK&&take(nextSize)
            val countdown=next&&o.countdown&&take(count)
            val city=o.showCity&&take(header)
            val date=o.showDate&&take(header)
            val rows=when(o.layout){
                PrayerWidgetLayout.NEXT->0
                PrayerWidgetLayout.TABLE->(1+(room/row).toInt()).coerceIn(1,o.events.size)
                else->(room/row).toInt().coerceIn(0,o.events.size)
            }
            return PrayerWidgetSizing(pad,header,detail,nextSize,count,city,date,clock,next,countdown,rows)
        }
    }
}
object PrayerWidgetPolicy{
    fun refreshAt(now:Instant,s:PrayerSettings,next:Instant?):Instant{
        val midnight=now.atZone(s.place.effectiveZone(now)).toLocalDate().plusDays(1).atStartOfDay(s.place.effectiveZone(now)).toInstant()
        return minOf(next?.takeIf{it>now}?:midnight,midnight).plusSeconds(1)
    }
}
