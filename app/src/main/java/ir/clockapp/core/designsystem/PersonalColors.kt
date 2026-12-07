package ir.clockapp.core.designsystem

import ir.clockapp.core.model.AppTheme
import ir.clockapp.engine.calendar.WidgetPalettes
import java.util.Locale

/** Portable opaque roles; transparency is a target-specific property. */
data class PaletteColors(val background:Long,val surface:Long,val accent:Long,val ink:Long?=null,val surfaceOpacity:Int=100){
    init { require(listOfNotNull(background,surface,accent,ink).all{it in 0xff000000L..0xffffffffL});require(surfaceOpacity in 20..100) }
    fun custom()=CustomPalette(background,surface,accent,surfaceOpacity)
    fun text()=ink?:custom().resolve().onSurface
    companion object{
        fun from(p:SavedTheme)=PaletteColors(p.palette.background,p.palette.surface,p.palette.primary,p.ink,p.palette.surfaceOpacity)
        fun from(p:CustomPalette)=PaletteColors(p.background,p.surface,p.primary,null,p.surfaceOpacity)
        fun from(p:ClockPalette)=PaletteColors(p.background,p.surface,p.primary,p.onSurface)
    }
}
data class PalettePreset(val id:String,val en:String,val fa:String,val colors:PaletteColors,val theme:AppTheme?=null,val clockVariant:Boolean=false)
object PaletteCatalog{
    val app=ClockPalettes.choices.map{p->PalettePreset(p.theme.name,p.title,p.faTitle,PaletteColors.from(p),p.theme)}
    // Keep every distinct older clock palette, with a descriptive variant label rather than a second "new" section.
    val all=(app+WidgetPalettes.choices.map{p->
        val ink=opaque(p.ink)
        val accent=app.firstOrNull{it.id.equals(p.id,true)}?.colors?.accent?:ink
        PalettePreset("clock_"+p.id,p.en+" · clock",p.fa+" · ساعت",PaletteColors(opaque(p.background),opaque(p.panel),accent,ink),clockVariant=true)
    }).distinctBy{it.colors}
    fun opaque(argb:Int)=argb.toLong() and 0xffffffffL
}
object ColorHex{
    fun format(c:Long)=String.format(Locale.ROOT,"%06X",c and 0xffffffL)
    fun parse(raw:String):Long?=raw.trim().removePrefix("#").takeIf{it.length==6&&it.all{ch->ch in '0'..'9'||ch.uppercaseChar() in 'A'..'F'}}?.toLongOrNull(16)?.or(0xff000000L)
    fun clean(raw:String)=raw.filter{it in '0'..'9'||it.uppercaseChar() in 'A'..'F'}.take(6).uppercase(Locale.ROOT)
}
data class ColorCollection(val recent:List<Long> = emptyList(),val favorites:List<Long> = emptyList()){
    init{require(recent.size<=12&&favorites.size<=48);require((recent+favorites).all{it in 0xff000000L..0xffffffffL});require(recent.distinct()==recent&&favorites.distinct()==favorites)}
    fun used(c:Long)=copy(recent=(listOf(c)+recent).distinct().take(12))
    fun toggle(c:Long)=if(c in favorites)copy(favorites=favorites-c)else if(favorites.size<48)copy(favorites=favorites+c)else this
    companion object{
        fun encode(list:List<Long>)=list.joinToString(","){ColorHex.format(it)}
        fun decode(raw:String?,limit:Int)=raw.orEmpty().split(",").mapNotNull(ColorHex::parse).distinct().take(limit)
    }
}
object ColorPickerMath{
    fun plane(h:Float,x:Float,y:Float,width:Float,height:Float):Hsv{
        if(width<=0||height<=0)return Hsv(h,0f,0f)
        return Hsv(h,(x/width).coerceIn(0f,1f),1f-(y/height).coerceIn(0f,1f))
    }
}
