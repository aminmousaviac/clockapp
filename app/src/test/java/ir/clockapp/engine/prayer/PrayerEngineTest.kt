package ir.clockapp.engine.prayer
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class PrayerEngineTest{
    private fun minutes(t:PrayerTime,zone:ZoneId):Int=t.at!!.atZone(zone).let{it.hour*60+it.minute}
    @Test fun tehranEquinox(){
        val d=PrayerEngine.calculate(LocalDate.of(2026,3,20),PrayerSettings())
        val a=d.times.filter{it.event!=PrayerEvent.MIDNIGHT}.map{it.at!!}
        assertEquals(a.sorted(),a)
        assertTrue(minutes(d[PrayerEvent.SUNRISE],d.zone) in 345..380)
        assertTrue(minutes(d[PrayerEvent.DHUHR],d.zone) in 720..745)
        assertTrue(minutes(d[PrayerEvent.MAGHRIB],d.zone) in 1090..1135)
        assertTrue(d[PrayerEvent.MIDNIGHT].at!!>d[PrayerEvent.SUNSET].at!!)
    }
    @Test fun offsetAndHanafi(){
        val date=LocalDate.of(2026,12,7);val s=PrayerSettings()
        val a=PrayerEngine.calculate(date,s);val b=PrayerEngine.calculate(date,s.copy(asr=AsrRule.HANAFI,offsets=mapOf(PrayerEvent.FAJR to 7)))
        assertEquals(420L,Duration.between(a[PrayerEvent.FAJR].at,b[PrayerEvent.FAJR].at).seconds)
        assertTrue(b[PrayerEvent.ASR].at!!>a[PrayerEvent.ASR].at!!)
    }
    @Test fun polarAndHighLatitude(){
        val tromso=PrayerCities.all.first{it.id=="tromso"}
        val date=LocalDate.of(2026,6,21);val s=PrayerSettings(place=tromso)
        assertEquals(PrayerQuality.UNAVAILABLE,PrayerEngine.calculate(date,s)[PrayerEvent.SUNSET].quality)
        val estimated=PrayerEngine.calculate(date,s.copy(polar=PolarRule.NEAREST_LATITUDE))
        assertEquals(PrayerQuality.ESTIMATED,estimated[PrayerEvent.SUNSET].quality)
        assertNotNull(estimated[PrayerEvent.FAJR].at)
        val berlin=PrayerCities.all.first{it.id=="berlin"}
        assertEquals(PrayerQuality.ESTIMATED,PrayerEngine.calculate(date,s.copy(place=berlin))[PrayerEvent.FAJR].quality)
    }
    @Test fun datesAndDst(){
        val p=PrayerCities.all.first{it.id=="berlin"}
        val s=PrayerSettings(place=p)
        val a=PrayerEngine.calculate(LocalDate.of(2026,3,28),s)
        val b=PrayerEngine.calculate(LocalDate.of(2026,3,29),s)
        assertTrue(minutes(b[PrayerEvent.DHUHR],b.zone)-minutes(a[PrayerEvent.DHUHR],a.zone) in 55..65)
        val next=PrayerEngine.next(a[PrayerEvent.DHUHR].at!!,s)
        assertTrue(next!!.at!!>a[PrayerEvent.DHUHR].at!!)
        val au=PrayerCities.all.first{it.id=="auckland"}
        val d=PrayerEngine.calculate(LocalDate.of(2026,12,7),s.copy(place=au))
        assertEquals(d.date,d[PrayerEvent.DHUHR].at!!.atZone(d.zone).toLocalDate())
    }
    @Test fun settingsRoundTrip(){
        val s=PrayerSettings(method=PrayerMethod.JAFARI,offsets=mapOf(PrayerEvent.MAGHRIB to -4))
        assertEquals(s,PrayerStore.decode(PrayerStore.encode(s)))
        assertEquals(1,PrayerCities.search("تهران").size)
        assertEquals(31,PrayerCities.all.take(31).count{it.zone=="Asia/Tehran"})
        assertEquals(PrayerCities.all.size,PrayerCities.all.map{it.id}.distinct().size)
    }
}
