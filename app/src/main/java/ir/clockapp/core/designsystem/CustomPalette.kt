package ir.clockapp.core.designsystem

import ir.clockapp.core.model.AppTheme

data class CustomPalette(val background:Long=0xFF0B1220,val surface:Long=0xFF18263A,val primary:Long=0xFF8BC5FF){
    init{require(listOf(background,surface,primary).all{it in 0xFF000000L..0xFFFFFFFFL})}
    fun resolve():ClockPalette{
        fun ink(a:Long)=if(ClockPalettes.contrast(a,0xFFFFFFFFL)>=ClockPalettes.contrast(a,0xFF000000L))0xFFFFFFFFL else 0xFF000000L
        val fg=ink(surface)
        // A shared foreground must be readable on both surfaces. Otherwise normalize surface to background.
        val s=if(ClockPalettes.contrast(fg,background)>=4.5)surface else background
        val text=ink(s)
        val accent=if(ClockPalettes.contrast(primary,s)>=4.5&&ClockPalettes.contrast(primary,background)>=4.5)primary else text
        val dark=ClockPalettes.luminance(background)<.179
        return ClockPalette(AppTheme.MIDNIGHT,"Custom","دلخواه",dark,background,s,accent,text,ink(accent),text,text,text,ink(text))
    }
    fun encode()=listOf(background,surface,primary).joinToString(","){it.toString(16)}
    companion object{
        fun decode(s:String):CustomPalette?=runCatching{val v=s.split(",").map{it.toLong(16)};require(v.size==3);CustomPalette(v[0],v[1],v[2])}.getOrNull()
    }
}
