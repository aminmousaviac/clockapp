package ir.clockapp.core.designsystem

import org.junit.Assert.*
import org.junit.Test

class SepidehDesignPolicyTest {
    @Test fun actionsStackForNarrowOrLargeText(){
        assertTrue(SepidehLayoutPolicy.stackActions(250f,1f))
        assertFalse(SepidehLayoutPolicy.stackActions(320f,1f))
        assertTrue(SepidehLayoutPolicy.stackActions(320f,1.6f))
    }
    @Test fun gridNeverLosesAllColumns(){
        assertEquals(1,SepidehLayoutPolicy.columns(100f,2f))
        assertEquals(2,SepidehLayoutPolicy.columns(360f,1f))
        assertEquals(1,SepidehLayoutPolicy.columns(360f,1.5f))
        assertEquals(2,SepidehLayoutPolicy.columns(1000f,1f))
    }
    @Test fun readableInkOnAllBuiltInSurfaces(){
        ClockPalettes.choices.forEach{p->
            for(bg in listOf(p.surface,p.background)){
                for(ink in listOf(p.primary,p.error,0xFF2E7D32L,0xFF946200L)){
                    val resolved=SemanticInk.readable(ink,bg,p.onSurface)
                    assertTrue(ClockPalettes.contrast(resolved,bg)>=4.5)
                }
            }
        }
    }
    @Test fun sameColorDoesNotBecomeInvisible(){
        val bg=0xFF777777L
        assertTrue(ClockPalettes.contrast(SemanticInk.readable(bg,bg,bg),bg)>=4.5)
    }
}
