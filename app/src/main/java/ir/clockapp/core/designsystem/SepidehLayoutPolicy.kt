package ir.clockapp.core.designsystem

/** Deterministic layout rules shared by screens and tested without Android. */
object SepidehLayoutPolicy {
    const val MIN_TOUCH_DP=48
    const val PAGE_MAX_DP=720
    fun stackActions(widthDp:Float,fontScale:Float):Boolean =
        widthDp < 264*fontScale.coerceAtLeast(1f)+8
    fun columns(widthDp:Float,fontScale:Float,maxColumns:Int=2):Int {
        require(maxColumns>=1)
        return (widthDp/(160f*fontScale.coerceAtLeast(1f))).toInt().coerceIn(1,maxColumns)
    }
}
object SemanticInk {
    fun readable(preferred:Long,background:Long,fallback:Long,minContrast:Double=4.5):Long {
        require(minContrast in 1.0..21.0)
        return listOf(preferred,fallback,0xFF000000L,0xFFFFFFFFL)
            .firstOrNull{ClockPalettes.contrast(it,background)>=minContrast}
            ?:listOf(0xFF000000L,0xFFFFFFFFL).maxBy{ClockPalettes.contrast(it,background)}
    }
}
