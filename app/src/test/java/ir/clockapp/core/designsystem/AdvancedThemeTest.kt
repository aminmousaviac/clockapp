package ir.clockapp.core.designsystem
import org.junit.Assert.*
import org.junit.Test

class AdvancedThemeTest{
    @Test fun rgbRoundTrip(){
        for(c in listOf(0xff000000L,0xffffffffL,0xffff0000L,0xff00ff00L,0xff0000ffL,0xff123456L,0xffecbabaL))
            assertEquals(c,ColorMath.argb(ColorMath.hsv(c)))
        assertEquals(0xff808080L,ColorMath.blend(0xffffffffL,0xff000000L,50))
    }
    @Test fun opacityAndCompatibility(){
        val old=CustomPalette()
        assertEquals(old,CustomPalette.decode(old.encode()))
        val p=old.copy(surfaceOpacity=35)
        assertEquals(p,CustomPalette.decode(p.encode()))
        assertNotEquals(p.surface,p.blendedSurface)
        val resolved=p.resolve()
        assertTrue(ClockPalettes.contrast(resolved.onSurface,resolved.surface)>=4.5)
        assertTrue(ClockPalettes.contrast(resolved.primary,resolved.background)>=4.5)
        assertNull(CustomPalette.decode("ff000000,ff000000,ff000000,101"))
    }
    @Test fun savedLibrary(){
        val items=listOf(SavedTheme("one","صبح",CustomPalette(surfaceOpacity=55)),SavedTheme("two","Night",CustomPalette()))
        assertEquals(items,SavedThemesCodec.decode(SavedThemesCodec.encode(items)))
        assertTrue(SavedThemesCodec.decode("[]").isEmpty())
    }
}
