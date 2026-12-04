package ir.clockapp.core.designsystem
import ir.clockapp.core.model.AppTheme
import org.junit.Assert.*
import org.junit.Test
class ClockPaletteTest{
    @Test fun allThemesResolve(){AppTheme.entries.forEach{ClockPalettes.resolve(it,true);ClockPalettes.resolve(it,false)};assertEquals(12,ClockPalettes.choices.size)}
    @Test fun contrast(){
        ClockPalettes.choices.forEach{p->
            for((a,b) in listOf(p.onSurface to p.surface,p.onSurface to p.background,p.onPrimary to p.primary,p.muted to p.surface,p.error to p.surface,p.onError to p.error))
                assertTrue(p.title+" contrast "+ClockPalettes.contrast(a,b),ClockPalettes.contrast(a,b)>=4.5)
        }
    }
    @Test fun existingSettingsRemainValid(){assertEquals(AppTheme.OCEAN,ClockPalettes.resolve(AppTheme.BLUE,true).theme);assertEquals(AppTheme.FOREST,ClockPalettes.resolve(AppTheme.GREEN,true).theme)}
}
