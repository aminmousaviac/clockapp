package ir.clockapp.engine.prayer
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class PrayerNoticeTest{
    @Test fun optInAndLead(){
        val s=PrayerSettings();val now=Instant.parse("2026-12-07T00:00:00Z")
        assertTrue(PrayerNoticePolicy.next(now,s,PrayerNoticeConfig()).isEmpty())
        val n=PrayerNoticeConfig(mapOf(PrayerEvent.FAJR to 15))
        val next=PrayerNoticePolicy.next(now,s,n).first()
        assertEquals(900,Duration.between(next.deliverAt,next.prayerAt).seconds.toInt())
        assertEquals(listOf(next),PrayerNoticePolicy.due(next.deliverAt.plusSeconds(5),next.deliverAt,listOf(next)))
        assertTrue(PrayerNoticePolicy.due(next.deliverAt.plusSeconds(601),next.deliverAt,listOf(next)).isEmpty())
        assertEquals(n,PrayerStore.decodeNotices(PrayerStore.encodeNotices(n)))
    }
    @Test fun noEstimatedUnlessAllowed(){
        val s=PrayerSettings(place=PrayerCities.all.first{it.id=="tromso"},polar=PolarRule.NEAREST_LATITUDE)
        val now=Instant.parse("2026-06-21T00:00:00Z")
        val n=PrayerNoticeConfig(mapOf(PrayerEvent.SUNSET to 0))
        assertTrue(PrayerNoticePolicy.next(now,s,n).isEmpty())
        assertTrue(PrayerNoticePolicy.next(now,s,n.copy(allowEstimated=true)).isNotEmpty())
    }
}
