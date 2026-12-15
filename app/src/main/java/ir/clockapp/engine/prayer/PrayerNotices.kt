package ir.clockapp.engine.prayer

import java.time.*

enum class PrayerNoticeSound{DEFAULT,SILENT,CUSTOM}
data class PrayerNoticeConfig(val lead:Map<PrayerEvent,Int> = emptyMap(),val allowEstimated:Boolean=false,
    val atTime:Set<PrayerEvent> = emptySet(),val sounds:Map<PrayerEvent,PrayerNoticeSound> = emptyMap(),
    val adhanUri:String?=null,val adhanEvents:Set<PrayerEvent> = emptySet(),val adhanVolume:Int=60,val adhanVibrate:Boolean=false){
    fun fullAudio(e:PrayerEvent,lead:Int)=lead==0&&0 in minutes(e)&&e in adhanEvents&&!adhanUri.isNullOrBlank()&&adhanVolume>0
    
    val enabled get()=lead.isNotEmpty()||atTime.isNotEmpty()
    fun minutes(e:PrayerEvent)=listOfNotNull(lead[e],0.takeIf{e in atTime}).distinct()
    init{require(lead.values.all{it in 0..60});require(adhanVolume in 0..100);require(adhanUri==null||adhanUri.startsWith("content://"));require(adhanEvents.all{it in ADHAN_EVENTS})}
}
data class PrayerNotice(val event:PrayerEvent,val prayerAt:Instant,val deliverAt:Instant,val estimated:Boolean,val leadMinutes:Int=0)
val ADHAN_EVENTS=setOf(PrayerEvent.FAJR,PrayerEvent.DHUHR,PrayerEvent.ASR,PrayerEvent.MAGHRIB,PrayerEvent.ISHA)
object PrayerNoticePolicy{
    fun upcoming(now:Instant,s:PrayerSettings,c:PrayerNoticeConfig):List<PrayerNotice>{
        val d=now.atZone(s.place.effectiveZone(now)).toLocalDate()
        return (-1L..3L).flatMap{PrayerEngine.calculate(d.plusDays(it),s).times}.flatMap{t->
            val at=t.at?:return@flatMap emptyList()
            val estimated=t.quality==PrayerQuality.ESTIMATED
            if(estimated&&!c.allowEstimated)return@flatMap emptyList()
            c.minutes(t.event).map{lead->PrayerNotice(t.event,at,at.minusSeconds(lead*60L),estimated,lead)}
        }.distinctBy{Triple(it.event,it.prayerAt,it.leadMinutes)}.sortedBy{it.deliverAt}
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
