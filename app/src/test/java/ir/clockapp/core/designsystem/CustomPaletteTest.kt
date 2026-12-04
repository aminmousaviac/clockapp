package ir.clockapp.core.designsystem
import org.junit.Assert.*
import org.junit.Test
class CustomPaletteTest{
    @Test fun roundTrip(){val p=CustomPalette();assertEquals(p,CustomPalette.decode(p.encode()));assertNull(CustomPalette.decode("bad"))}
    @Test fun contrast(){
        val colors=listOf(0xff000000L,0xffffffffL,0xff777777L,0xff123456L,0xffecbabaL)
        for(b in colors)for(s in colors)for(a in colors){
            val p=CustomPalette(b,s,a).resolve()
            assertTrue(ClockPalettes.contrast(p.onSurface,p.background)>=4.5)
            assertTrue(ClockPalettes.contrast(p.onSurface,p.surface)>=4.5)
            assertTrue(ClockPalettes.contrast(p.primary,p.surface)>=4.5)
            assertTrue(ClockPalettes.contrast(p.onPrimary,p.primary)>=4.5)
        }
    }
}
