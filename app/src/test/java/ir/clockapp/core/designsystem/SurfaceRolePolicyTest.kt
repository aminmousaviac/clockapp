package ir.clockapp.core.designsystem

import org.junit.Assert.*
import org.junit.Test

class SurfaceRolePolicyTest {
    @Test fun allBuiltInPalettesKeepReadableContainers() {
        ClockPalettes.choices.forEach { p ->
            val r=SurfaceRolePolicy.resolve(p)
            assertTrue(p.theme.name,ClockPalettes.contrast(r.controlOutline,p.surface)>=3.0)
            if(r.raised!=p.surface) {
                assertTrue(p.theme.name,ClockPalettes.contrast(p.onSurface,r.raised)>=4.5)
                assertTrue(p.theme.name,ClockPalettes.contrast(p.muted,r.raised)>=4.5)
                assertTrue(p.theme.name,ClockPalettes.contrast(p.primary,r.raised)>=3.0)
            }
        }
        assertTrue(ClockPalettes.choices.any{SurfaceRolePolicy.resolve(it).raised!=it.surface})
    }
    @Test fun customPaletteKeepsStoredValuesAndReadableRaisedSurface() {
        val colors=listOf(0xFF000000L,0xFF777777L,0xFFFFFFFFL,0xFF236B59L)
        for(bg in colors)for(surface in colors)for(accent in colors)for(opacity in listOf(20,50,100)){
            val custom=CustomPalette(bg,surface,accent,opacity)
            val encoded=custom.encode()
            val p=custom.resolve()
            val r=SurfaceRolePolicy.resolve(p)
            assertEquals(encoded,custom.encode())
            assertTrue(ClockPalettes.contrast(p.onSurface,r.raised)>=4.5)
            assertTrue(ClockPalettes.contrast(r.controlOutline,p.surface)>=3.0)
        }
    }
}
