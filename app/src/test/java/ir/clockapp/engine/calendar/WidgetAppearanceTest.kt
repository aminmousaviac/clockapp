package ir.clockapp.engine.calendar

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WidgetAppearanceTest {
    @Test fun previousOptionsKeepClassicLayout(){
        val o=ClockOptionsStore.decode(JSONObject("{}"))
        assertEquals(WidgetDigitalStyle.TILES,o.widgetDigitalStyle)
        assertEquals(WidgetTextAlignment.CENTER,o.widgetAlignment)
        assertEquals(100,o.widgetDigitScale)
        assertEquals(ClockOptions(),o)
    }
    @Test fun newOptionsRoundTripAndInvalidValues(){
        for(style in WidgetDigitalStyle.entries) for(alignment in WidgetTextAlignment.entries){
            val o=ClockOptions(primaryZone="Asia/Tehran",secondaryZone="Europe/London",widgetDigitalStyle=style,widgetAlignment=alignment,widgetDigitScale=85)
            assertEquals(o,ClockOptionsStore.decode(ClockOptionsStore.encode(o)))
        }
        val invalid=ClockOptionsStore.decode(JSONObject().put("widgetDigitalStyle","unknown").put("widgetDigitScale",999))
        assertEquals(WidgetDigitalStyle.TILES,invalid.widgetDigitalStyle)
        assertEquals(100,invalid.widgetDigitScale)
    }
    @Test fun palettesPreserveClockSettings(){
        val o=ClockOptions(primaryZone="Asia/Tehran",seconds=true,widgetDigitalStyle=WidgetDigitalStyle.MINIMAL)
        assertEquals(12,WidgetPalettes.choices.map{it.id}.distinct().size)
        for(p in WidgetPalettes.choices){
            val v=p.apply(o)
            assertEquals(o.primaryZone,v.primaryZone)
            assertTrue(v.seconds)
            assertEquals(o.widgetDigitalStyle,v.widgetDigitalStyle)
            assertEquals(v.foreground,ClockColors.safe(v.foreground,v.panel))
        }
    }
    @Test fun adaptiveDigitsStayBounded(){
        val o=ClockOptions(widgetDigitalStyle=WidgetDigitalStyle.UNIFIED)
        val large=WidgetSizing.calculate(300f,180f,o)
        val compact=WidgetSizing.calculate(110f,90f,o)
        val seconds=WidgetSizing.calculate(300f,180f,o.copy(seconds=true),1.5f)
        val smaller=WidgetSizing.calculate(300f,180f,o.copy(widgetDigitScale=70))
        assertTrue(compact.unifiedDigitSp>0)
        assertTrue(compact.unifiedDigitSp<=large.unifiedDigitSp)
        assertTrue(seconds.unifiedDigitSp<=large.unifiedDigitSp)
        assertTrue(smaller.unifiedDigitSp<large.unifiedDigitSp)
    }
}
