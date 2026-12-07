package ir.clockapp.engine.ring
import ir.clockapp.core.designsystem.ClockPalettes
import ir.clockapp.core.model.AppTheme
import org.junit.Assert.*
import org.junit.Test
class RingAppearanceTest{
    @Test fun contrast(){
        ClockPalettes.choices.forEach{p->
            val o=RingAppearance(theme=p.theme,foreground=p.background)
            assertTrue(ClockPalettes.contrast(o.bg,o.inkOn(o.bg))>=4.5)
            assertTrue(ClockPalettes.contrast(o.accent,o.inkOn(o.accent,0xFF102030))>=4.5)
        }
    }
    @Test fun jsonRoundTrip(){
        val o=RingAppearance(theme=AppTheme.OCEAN,background=0xFF123456,button=0xFFAAEEFF,
            image="123e4567-e89b-12d3-a456-426614174000.jpg",zoom=170,panX=-30,position=RingClockPosition.CENTER,style=RingClockStyle.FLIP)
        assertEquals(o,RingAppearanceStore.decode(RingAppearanceStore.encode(o)))
        assertEquals(RingAppearance(),RingAppearanceStore.decode(RingAppearanceStore.encode(RingAppearance())))
    }
    @Test(expected=IllegalArgumentException::class)fun unsafeImage(){RingAppearance(image="../private.jpg")}
    @Test fun advancedLookRoundTrip(){
        val o=RingAppearance(blur=18,buttonLayout=RingButtonLayout.COMPACT,challengeLayout=RingChallengeLayout.FOCUSED,titleVisible=false)
        assertEquals(o,RingAppearanceStore.decode(RingAppearanceStore.encode(o)))
        val look=SavedRingLook("123e4567-e89b-12d3-a456-426614174000","Morning",o)
        assertEquals(look,RingAppearanceStore.decodeLook(RingAppearanceStore.encodeLook(look)))
        val legacy=RingAppearanceStore.encode(RingAppearance()).apply{listOf("blur","buttonLayout","challengeLayout","titleVisible").forEach{remove(it)}}
        assertEquals(RingAppearance(),RingAppearanceStore.decode(legacy))
    }
    @Test fun greetingAndLayoutRoundTrip(){
        val g=RingGreeting(GreetingMode.CUSTOM,"University","Have a good day")
        assertEquals("University" to "Have a good day",g.resolve("Good morning"))
        assertEquals("Good morning" to null,RingGreeting().resolve("Good morning"))
        assertEquals("" to null,RingGreeting(GreetingMode.HIDDEN).resolve("Good morning"))
        val o=RingAppearance(greeting=g,titleSize=30,buttonSize=80,buttonTextSize=22,labelVisible=false)
        assertEquals(o,RingAppearanceStore.decode(RingAppearanceStore.encode(o)))
        val old=RingAppearanceStore.encode(RingAppearance()).apply{listOf("greeting","titleSize","buttonSize","buttonTextSize","labelVisible").forEach{remove(it)}}
        assertEquals(RingAppearance(),RingAppearanceStore.decode(old))
    }
    @Test fun timeout(){assertEquals(30000L,WakePromptPolicy.remainingMs(0,30,999));assertEquals(20000L,WakePromptPolicy.remainingMs(1000,30,11000));assertEquals(0L,WakePromptPolicy.remainingMs(1000,30,31000));assertTrue(WakePromptPolicy.silent(1000,30,30999));assertFalse(WakePromptPolicy.silent(1000,30,31000))}
    @Test fun emergencyDelay(){assertFalse(WakePromptPolicy.emergencyReady(1000,5999));assertTrue(WakePromptPolicy.emergencyReady(1000,6000))}
}
