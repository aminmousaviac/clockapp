package ir.clockapp.core.designsystem

internal object Dawn {
    val light=CustomPalette(0xFFF7F5F0,0xFFFFFFFF,0xFF236B59)
    val night=CustomPalette(0xFF101C1C,0xFF192B29,0xFF94D7BE)

    fun palette(colors:CustomPalette):ClockPalette {
        val base=colors.resolve()
        return when(colors){
            light->base.copy(onSurface=0xFF21332E,muted=0xFF50645B,outline=0xFF78877F,error=0xFFA52C35,onError=0xFFFFFFFF)
            night->base.copy(onSurface=0xFFEEF5F0,onPrimary=0xFF102D24,muted=0xFFB2C7BD,outline=0xFF80968D,error=0xFFFFB4B1,onError=0xFF101C1C)
            else->base
        }
    }
    fun raised(colors:CustomPalette?,fallback:Long)=when(colors){
        light->0xFFEDEFE9L
        night->0xFF233B36L
        else->fallback
    }
}
