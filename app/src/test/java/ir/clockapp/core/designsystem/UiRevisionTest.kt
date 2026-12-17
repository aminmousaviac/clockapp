package ir.clockapp.core.designsystem

import androidx.compose.material3.contentColorFor
import org.junit.Assert.*
import org.junit.Test

class UiRevisionTest {
    @Test fun ordinarySurfacesNeverInheritErrorInk(){
        val custom=listOf(Dawn.light,Dawn.night,CustomPalette(0xFF600000,0xFF860000,0xFFFFAAAA))
        val schemes=ClockPalettes.choices.map{clockColors(it)}+custom.map{clockColors(Dawn.palette(it),it)}
        for(s in schemes){
            assertNotEquals(s.surface,s.errorContainer)
            assertEquals(s.onSurface,s.contentColorFor(s.surface))
            assertEquals(s.onSurface,s.contentColorFor(s.surfaceContainerLow))
        }
    }

    @Test fun visibleEdgesReplaceStartupFallback(){
        assertEquals(48,SafePagePolicy.windowEdge(null,48))
        assertEquals(0,SafePagePolicy.windowEdge(0,48))
        assertEquals(20,SafePagePolicy.windowEdge(20,48))
        assertEquals(72,SafePagePolicy.windowEdge(72,48))
        assertEquals(650,SafePagePolicy.windowEdge(650,48))
    }

    @Test fun moreShortcutsAdaptToTextAndWidth(){
        assertEquals(1,SepidehLayoutPolicy.columns(285f,1f))
        assertEquals(2,SepidehLayoutPolicy.columns(340f,1f))
        assertEquals(1,SepidehLayoutPolicy.columns(340f,2f))
        assertEquals(2,SepidehLayoutPolicy.columns(700f,2f))
    }
}
