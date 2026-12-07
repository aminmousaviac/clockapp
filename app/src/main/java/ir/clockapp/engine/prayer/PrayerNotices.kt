package ir.clockapp.engine.prayer

import java.time.*

data class PrayerNoticeConfig(val lead:Map<PrayerEvent,Int> = emptyMap(),val allowEstimated:Boolean=false){
    init{require(lead.values.all{it in 0..60})}
}
data class PrayerNotice(val event:PrayerEvent,val prayerAt:Instant,val deliverAt:Instant,val estimated:Boolean)
object PrayerNoticePolicy{
    fun upcoming(now:Instant,s:PrayerSettings,c:PrayerNoticeConfig):List<PrayerNotice>{
        val d=now.atZone(s.place.zoneId).toLocalDate()
        return (-1L..3L).flatMap{PrayerEngine.calculate(d.plusDays(it),s).times}.mapNotNull{t->
            val lead=c.lead[t.event]?:return@mapNotNull null
            val at=t.at?:return@mapNotNull null
            val estimated=t.quality==PrayerQuality.ESTIMATED
            if(estimated&&!c.allowEstimated)return@mapNotNull null
            PrayerNotice(t.event,at,at.minusSeconds(lead*60L),estimated)
        }.distinctBy{it.event to it.prayerAt}.sortedBy{it.deliverAt}
    }
    fun next(now:Instant,s:PrayerSettings,c:PrayerNoticeConfig)=upcoming(now,s,c).filter{it.deliverAt>now}
    fun due(now:Instant,planned:Instant,items:List<PrayerNotice>):List<PrayerNotice>{
        if(now<planned||Duration.between(planned,now).seconds>600)return emptyList()
        return items.filter{it.deliverAt==planned}
    }
}
object PrayerLabels{
    fun name(e:PrayerEvent,fa:Boolean)=when(e){
        PrayerEvent.IMSAK->if(fa)"امساک" else "Imsak"
        PrayerEvent.FAJR->if(fa)"اذان صبح" else "Fajr"
        PrayerEvent.SUNRISE->if(fa)"طلوع آفتاب" else "Sunrise"
        PrayerEvent.DHUHR->if(fa)"اذان ظهر" else "Dhuhr"
        PrayerEvent.ASR->if(fa)"عصر" else "Asr"
        PrayerEvent.SUNSET->if(fa)"غروب آفتاب" else "Sunset"
        PrayerEvent.MAGHRIB->if(fa)"اذان مغرب" else "Maghrib"
        PrayerEvent.ISHA->if(fa)"عشا" else "Isha"
        PrayerEvent.MIDNIGHT->if(fa)"نیمه‌شب شرعی" else "Religious midnight"
    }
}
