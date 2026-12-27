package ir.clockapp.core.designsystem

import org.junit.Assert.*
import org.junit.Test

class NeoPaletteTest {
    private fun check(look:NeoPalette.Look,name:String){
        val p=look.palette
        fun atLeast(min:Double,a:Long,b:Long,what:String)=assertTrue("$name $what",ClockPalettes.contrast(a,b)>=min)
        atLeast(4.5,p.onSurface,p.surface,"text on surface")
        atLeast(4.5,p.onSurface,p.background,"text on background")
        atLeast(4.5,p.onSurface,look.fill,"text on fill")
        atLeast(4.5,p.primary,p.surface,"accent on surface")
        atLeast(4.0,p.onPrimary,p.primary,"text on accent")
        atLeast(3.0,p.outline,p.surface,"border")
    }
    @Test fun everyThemeStaysReadable(){
        ClockPalettes.choices.forEach{
            check(NeoPalette.derive(it,false),it.title)
            check(NeoPalette.derive(it,true),"stock "+it.title)
        }
        check(NeoPalette.derive(Dawn.palette(Dawn.light),false),"dawn light")
        check(NeoPalette.derive(Dawn.palette(Dawn.night),false),"dawn night")
    }
}
