package ir.clockapp.core.designsystem

import ir.clockapp.core.model.AppTheme
import kotlin.math.pow

/** Platform-independent semantic palette. All colors are opaque ARGB. */
data class ClockPalette(val theme:AppTheme,val title:String,val faTitle:String,val dark:Boolean,
    val background:Long,val surface:Long,val primary:Long,val onSurface:Long,val onPrimary:Long,
    val muted:Long,val outline:Long,val error:Long,val onError:Long)
object ClockPalettes {
    private fun dark(theme:AppTheme,title:String,fa:String,b:Long,s:Long,p:Long,f:Long,ink:Long=0xFF102030)=
        ClockPalette(theme,title,fa,true,b,s,p,f,ink,0xFFB8C6D8,0xFF8293AA,0xFFFFB4AB,0xFF690005)
    private fun light(theme:AppTheme,title:String,fa:String,b:Long,s:Long,p:Long,f:Long)=
        ClockPalette(theme,title,fa,false,b,s,p,f,0xFFFFFFFF,0xFF475569,0xFF68788C,0xFFBA1A1A,0xFFFFFFFF)
    val choices=listOf(
        dark(AppTheme.MIDNIGHT,"Midnight","نیمه‌شب",0xFF0B1220,0xFF18263A,0xFF8BC5FF,0xFFF1F5F9),
        dark(AppTheme.AMOLED,"AMOLED","مشکی خالص",0xFF000000,0xFF151515,0xFFC7F36B,0xFFFFFFFF),
        dark(AppTheme.OCEAN,"Ocean","اقیانوس",0xFF071D30,0xFF103A50,0xFF65D9E7,0xFFECFEFF),
        dark(AppTheme.FOREST,"Forest","جنگل",0xFF10241C,0xFF203C2D,0xFF9BE4B1,0xFFF0FFF4),
        dark(AppTheme.LAVENDER,"Lavender","اسطوخودوس",0xFF20182D,0xFF382B4C,0xFFD4B5FF,0xFFF6EFFF),
        dark(AppTheme.SUNRISE,"Sunrise","طلوع",0xFF302017,0xFF513327,0xFFFFC28B,0xFFFFF3E7),
        dark(AppTheme.ROSE,"Rose","رز",0xFF301923,0xFF4B2938,0xFFFFACC5,0xFFFFF0F4),
        light(AppTheme.NORDIC,"Nordic","نوردیک",0xFFE8EEF4,0xFFFFFFFF,0xFF235D91,0xFF182B3D),
        light(AppTheme.SAND,"Sand","شنی",0xFFF0E9DA,0xFFFFFAF1,0xFF8A5827,0xFF392D20),
        dark(AppTheme.MONOCHROME,"Monochrome","تک‌رنگ",0xFF171717,0xFF303030,0xFFD4D4D4,0xFFFFFFFF),
        light(AppTheme.ARCTIC,"Arctic","قطبی",0xFFEFF9FA,0xFFFFFFFF,0xFF006B76,0xFF143239),
        dark(AppTheme.EMERALD,"Emerald","زمرد",0xFF09251F,0xFF164438,0xFF54E8AD,0xFFE8FFF6),
        dark(AppTheme.AURORA,"Aurora","شفق قطبی",0xFF101D2E,0xFF21413E,0xFF8BF0CD,0xFFE4FFF6),
        dark(AppTheme.GALAXY,"Galaxy","کهکشان",0xFF151023,0xFF37264D,0xFFD8B8FF,0xFFF3EBFF),
        dark(AppTheme.DESERT,"Desert sunrise","طلوع کویری",0xFF30231D,0xFF513329,0xFFFFC58D,0xFFFFF1DF),
        dark(AppTheme.SAKURA,"Sakura","ساکورا",0xFF302030,0xFF4F3043,0xFFFFB8D3,0xFFFFEEF5),
        dark(AppTheme.ROYAL,"Royal blue","آبی سلطنتی",0xFF0B1535,0xFF243965,0xFFAAC9FF,0xFFECF3FF),
        dark(AppTheme.COFFEE,"Coffee","قهوه",0xFF241D18,0xFF49382D,0xFFF2CAA3,0xFFFFF2E2),
        dark(AppTheme.NEON,"Neon","نئون",0xFF080B11,0xFF163330,0xFF64F9C6,0xFFE6FFF5),
        light(AppTheme.MIST,"Morning mist","مه صبحگاهی",0xFFDDE5EB,0xFFF2F6F9,0xFF34546D,0xFF203746),
        dark(AppTheme.OLIVE,"Olive","زیتونی",0xFF20271B,0xFF354025,0xFFD3E79A,0xFFF0F5DE),
        dark(AppTheme.CORAL,"Coral","مرجانی",0xFF38232A,0xFF532D36,0xFFFFB6A9,0xFFFFEEE8),
        dark(AppTheme.ICE,"Ice","یخی",0xFF132837,0xFF284857,0xFFACEAFF,0xFFE6FAFF),
        dark(AppTheme.GRAPHITE,"Graphite","گرافیت",0xFF161616,0xFF343434,0xFFE1E1E1,0xFFF5F5F5)
    )
    fun resolve(theme:AppTheme,systemDark:Boolean):ClockPalette {
        val key=when(theme){
            AppTheme.SYSTEM->if(systemDark)AppTheme.MIDNIGHT else AppTheme.NORDIC
            AppTheme.DARK->AppTheme.MIDNIGHT
            AppTheme.LIGHT->AppTheme.NORDIC
            AppTheme.BLUE->AppTheme.OCEAN
            AppTheme.GREEN->AppTheme.FOREST
            else->theme
        }
        return choices.first{it.theme==key}
    }
    fun luminance(argb:Long):Double {
        fun channel(shift:Int):Double {
            val x=((argb shr shift) and 255).toDouble()/255
            return if(x<=.04045)x/12.92 else ((x+.055)/1.055).pow(2.4)
        }
        return .2126*channel(16)+.7152*channel(8)+.0722*channel(0)
    }
    fun contrast(a:Long,b:Long):Double{
        val x=luminance(a);val y=luminance(b)
        return (maxOf(x,y)+.05)/(minOf(x,y)+.05)
    }
}
