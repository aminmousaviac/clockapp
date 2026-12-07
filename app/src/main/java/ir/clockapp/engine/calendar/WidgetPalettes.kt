package ir.clockapp.engine.calendar

data class WidgetPalette(val id:String,val en:String,val fa:String,val background:Int,val panel:Int,val ink:Int){
    fun apply(o:ClockOptions)=o.copy(background=background,panel=panel,foreground=ClockColors.safe(ink,panel),opacity=100)
}
object WidgetPalettes {
    private fun p(id:String,en:String,fa:String,bg:Long,panel:Long,ink:Long)=WidgetPalette(id,en,fa,bg.toInt(),panel.toInt(),ink.toInt())
    val choices=listOf(
        p("aurora","Aurora","شفق قطبی",0xff101d2e,0xff24544e,0xffd1fced),
        p("galaxy","Galaxy","کهکشان",0xff151023,0xff403060,0xffede9fe),
        p("desert","Desert sunrise","طلوع کویری",0xff392a24,0xff784332,0xfffce2bb),
        p("sakura","Sakura","ساکورا",0xff302030,0xff81475d,0xfffce7ef),
        p("royal","Royal blue","آبی سلطنتی",0xff0b1535,0xff243f88,0xffdceaff),
        p("coffee","Coffee","قهوه",0xff241d18,0xff654637,0xfff1dfcb),
        p("neon","Neon","نئون",0xff080b11,0xff194d48,0xffc1ffe9),
        p("mist","Morning mist","مه صبحگاهی",0xffdde5eb,0xffc9d6e0,0xff29445a),
        p("olive","Olive","زیتونی",0xff20271b,0xff4a5831,0xffe5edce),
        p("coral","Coral","مرجانی",0xff38232a,0xff934c55,0xffffe2d9),
        p("ice","Ice","یخی",0xff132837,0xff356f89,0xffe6faff),
        p("graphite","Graphite","گرافیت",0xff161616,0xff343434,0xfff0f0f0)
    )
}
