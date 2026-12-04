package ir.clockapp.engine.calendar
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.time.LocalDate
class WidgetSizingTest{
    @Test fun compact(){
        val g=WidgetSizing.calculate(110f,90f,ClockOptions(seconds=true,nextAlarm=true,calendar=CalendarMode.BOTH))
        assertTrue(g.shortDate);assertFalse(g.showNext);assertEquals(1,g.dateLines);assertTrue(g.digitSp>0)
    }
    @Test fun roomy(){
        val g=WidgetSizing.calculate(300f,180f,ClockOptions(nextAlarm=true,calendar=CalendarMode.BOTH))
        assertFalse(g.shortDate);assertTrue(g.showNext);assertEquals(2,g.dateLines)
    }
    @Test fun dualDateWithoutRepeat(){
        val d=LocalDate.of(2026,12,4)
        val o=ClockOptions(calendar=CalendarMode.BOTH,fa=true)
        val lines=ClockFormat.widgetDate(d,o,2,false).split("\n")
        assertEquals(2,lines.size);assertEquals(1,Regex("جمعه").findAll(lines.joinToString()).count())
        assertTrue(lines[0].contains("آذر"));assertTrue(lines[1].contains("2026"))
        val g=WidgetSizing.calculate(300f,180f,o)
        assertEquals(2,g.dateLines);assertTrue(g.footerSp>12f)
        assertTrue(ClockFormat.widgetDate(d,o,1,true).contains("2026"))
    }
    @Test fun fontAndTiles(){
        val a=WidgetSizing.calculate(240f,150f,ClockOptions())
        val b=WidgetSizing.calculate(240f,150f,ClockOptions(seconds=true),1.5f)
        assertTrue(b.digitSp<=a.digitSp);assertTrue(b.tileWidth<a.tileWidth)
    }
    @Test fun analogSettingsRoundTrip(){
        for(style in AnalogStyle.entries){
            val o=ClockOptions(face=ClockFaceStyle.ANALOG,analogStyle=style,seconds=true,calendar=CalendarMode.BOTH)
            assertEquals(o,ClockOptionsStore.decode(ClockOptionsStore.encode(o)))
        }
        assertEquals(AnalogStyle.SEPIDEH,ClockOptionsStore.decode(JSONObject("{}")).analogStyle)
    }
    @Test fun settingsRoundTrip(){
        val o=ClockOptions(face=ClockFaceStyle.CLEAN,gap=10,corner=2,margin=9,animationMs=700)
        assertEquals(o,ClockOptionsStore.decode(ClockOptionsStore.encode(o)))
        assertEquals(ClockOptions(),ClockOptionsStore.decode(JSONObject("{}")))
    }
    @Test fun fiftyYearsOfCalendarBoundaries(){
        for(y in 1405..1455){
            val start=PersianCalendar.newYear(y)
            assertEquals(PersianDate(y,1,1),PersianCalendar.fromGregorian(start))
            val last=PersianDate(y,12,PersianCalendar.monthLength(y,12))
            assertEquals(PersianCalendar.newYear(y+1).minusDays(1),PersianCalendar.toGregorian(last))
        }
    }
}
