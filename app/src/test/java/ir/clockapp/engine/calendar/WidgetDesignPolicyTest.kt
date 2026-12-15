package ir.clockapp.engine.calendar

import ir.clockapp.engine.prayer.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class WidgetDesignPolicyTest{
    @Test fun oldSnapshotsKeepClassicAndSettings(){
        val clock=ClockOptionsStore.decode(JSONObject())
        val calendar=CalendarWidgetCodec.decode(JSONObject())
        val prayer=PrayerWidgetCodec.decode(JSONObject())
        assertEquals(WidgetDesign.CLASSIC,clock.widgetDesign);assertTrue(clock.widgetShowSettings)
        assertEquals(WidgetDesign.CLASSIC,calendar.design);assertTrue(calendar.showSettings)
        assertEquals(WidgetDesign.CLASSIC,prayer.design);assertTrue(prayer.showSettings)
    }
    @Test fun newOptionsSurvivePortableTemplates(){
        val clock=WidgetDesignPolicy.clock(ClockOptions(nextAlarm=true),WidgetTheme.PAPER,WidgetDigitalStyle.MINIMAL).copy(widgetShowSettings=false)
        val calendar=WidgetDesignPolicy.calendar(CalendarWidgetOptions(showSecondary=true),WidgetTheme.INDIGO,CalendarWidgetLayout.WEEK).copy(showSettings=false)
        val prayer=WidgetDesignPolicy.prayer(PrayerWidgetOptions(events=setOf(PrayerEvent.FAJR)),WidgetTheme.JADE,PrayerWidgetLayout.TABLE).copy(showSettings=false)
        val all=listOf(WidgetTemplate("a","A",clock=clock),WidgetTemplate("b","B",calendar=calendar),WidgetTemplate("c","C",prayer=prayer))
        assertEquals(all,WidgetTemplateCodec.decode(WidgetTemplateCodec.encode(all)))
        assertTrue(clock.nextAlarm);assertTrue(calendar.showSecondary);assertFalse(calendar.showPersonal)
        assertEquals(setOf(PrayerEvent.FAJR),prayer.events)
    }
    @Test fun galleryPreservesPrivacyAndCalculationChoice(){
        val base=PrayerWidgetOptions(place=PrayerCities.all.first{it.id=="mashhad"},method=PrayerMethod.JAFARI,showCity=false,countdown=false)
        val p=WidgetDesignPolicy.prayer(base,WidgetTheme.MIDNIGHT,PrayerWidgetLayout.NEXT)
        assertEquals(base.place,p.place);assertEquals(base.method,p.method);assertFalse(p.showCity);assertFalse(p.countdown)
        assertFalse(WidgetDesignPolicy.calendar(CalendarWidgetOptions(),WidgetTheme.PAPER,CalendarWidgetLayout.AGENDA).showPersonal)
    }
    @Test fun compactAndLargeControlBudget(){
        assertFalse(WidgetDesignPolicy.settings(WidgetDesign.STUDIO,true,150f,110f))
        assertTrue(WidgetDesignPolicy.settings(WidgetDesign.CLASSIC,true,150f,110f))
        assertTrue(WidgetDesignPolicy.settings(WidgetDesign.STUDIO,true,240f,150f))
        assertFalse(WidgetDesignPolicy.settings(WidgetDesign.STUDIO,true,240f,150f,2f))
        assertFalse(WidgetDesignPolicy.settings(WidgetDesign.STUDIO,false,320f,240f))
        assertFalse(WidgetDesignPolicy.calendarNavigation(CalendarWidgetLayout.MONTH,240f,170f))
        assertTrue(WidgetDesignPolicy.calendarNavigation(CalendarWidgetLayout.MONTH,300f,230f))
        assertFalse(WidgetDesignPolicy.calendarNavigation(CalendarWidgetLayout.WEEK,150f,110f))
    }
    @Test fun prayerSizingKeepsPrimaryAndTableContent(){
        val next=PrayerWidgetOptions(design=WidgetDesign.STUDIO,layout=PrayerWidgetLayout.NEXT)
        val small=PrayerWidgetSizing.calculate(110f,90f,next,1.5f)
        assertTrue(small.next);assertEquals(0,small.detailRows)
        val table=next.copy(layout=PrayerWidgetLayout.TABLE,events=PrayerEvent.entries.toSet())
        val a=PrayerWidgetSizing.calculate(150f,110f,table)
        val b=PrayerWidgetSizing.calculate(300f,230f,table)
        assertFalse(a.next);assertTrue(a.detailRows>=1);assertTrue(b.detailRows>=a.detailRows)
        val clock=ClockOptions(widgetDesign=WidgetDesign.STUDIO,widgetDigitalStyle=WidgetDigitalStyle.MINIMAL)
        assertEquals(0,WidgetSizing.calculate(150f,110f,clock).footerHeight)
    }
}
