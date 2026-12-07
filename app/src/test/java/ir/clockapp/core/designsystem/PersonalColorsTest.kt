package ir.clockapp.core.designsystem

import org.junit.Assert.*
import org.junit.Test

class PersonalColorsTest{
    @Test fun planeClampsAndMaps(){
        assertEquals(Hsv(120f,0f,1f),ColorPickerMath.plane(120f,-10f,-1f,100f,100f))
        assertEquals(Hsv(120f,1f,0f),ColorPickerMath.plane(120f,101f,120f,100f,100f))
        assertEquals(Hsv(120f,.5f,.75f),ColorPickerMath.plane(120f,50f,25f,100f,100f))
    }
    @Test fun hexAndCollections(){
        assertEquals(0xff12ab34L,ColorHex.parse("#12AB34"))
        assertNull(ColorHex.parse("nothex"))
        var c=ColorCollection()
        repeat(20){c=c.used(0xff000000L+it)}
        assertEquals(12,c.recent.size)
        c=c.used(c.recent.last())
        assertEquals(0xff000008L,c.recent.first())
        repeat(48){c=c.toggle(0xff100000L+it)}
        assertEquals(48,c.favorites.size)
        assertEquals(c,c.toggle(0xff123456L))
        assertEquals(47,c.toggle(c.favorites.first()).favorites.size)
        assertEquals(c.favorites,ColorCollection.decode(ColorCollection.encode(c.favorites),48))
    }
    @Test fun presetCatalogAndPortableInk(){
        assertEquals(24,PaletteCatalog.app.size)
        assertEquals(36,PaletteCatalog.all.size)
        assertEquals(36,PaletteCatalog.all.map{it.id}.distinct().size)
        val saved=SavedTheme("id","My palette",CustomPalette(),0xffabcdefL)
        assertEquals(listOf(saved),SavedThemesCodec.decode(SavedThemesCodec.encode(listOf(saved))))
        assertEquals(0xffabcdefL,PaletteColors.from(saved).text())
        val old=SavedThemesCodec.decode("""[{"id":"old","name":"Old","palette":"ff0b1220,ff18263a,ff8bc5ff"}]""").single()
        assertNull(old.ink)
        assertEquals(CustomPalette(),old.palette)
    }
}
