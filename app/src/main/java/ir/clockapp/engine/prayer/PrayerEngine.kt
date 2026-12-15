package ir.clockapp.engine.prayer

import java.time.*
import kotlin.math.*

/** Independent approximate solar ephemeris using standard spherical astronomy.
 * All events are Instants; timezone/DST is applied by ZoneId, never by fixed device offset.
 */
object PrayerEngine{
    private data class Solar(val decl:Double,val equation:Double)
    private data class Raw(val noon:Instant,val rise:Instant?,val set:Instant?,val dawn:Instant?,val dusk:Instant?,val maghrib:Instant?,val asr:Instant?,val polarEstimate:Boolean)
    private data class Value(val at:Instant?,val estimated:Boolean=false)
    private fun rad(x:Double)=x*PI/180
    private fun deg(x:Double)=x*180/PI
    private fun norm(x:Double)=((x%360)+360)%360
    private fun solar(t:Instant):Solar{
        val d=t.epochSecond/86400.0-10957.5 // days since J2000 noon
        val g=rad(norm(357.529+0.98560028*d))
        val q=norm(280.459+0.98564736*d)
        val l=rad(norm(q+1.915*sin(g)+0.020*sin(2*g)))
        val e=rad(23.439-0.00000036*d)
        val ra=norm(deg(atan2(cos(e)*sin(l),cos(l))))
        val eq=((q-ra+540)%360-180)*4
        return Solar(asin(sin(e)*sin(l)),eq)
    }
    private fun transit(date:LocalDate,p:PrayerPlace):Instant{
        val localNoon=date.atTime(12,0).atZone(p.effectiveZone(date)).toInstant()
        val utc=date.atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(((720-4*p.longitude)*60).roundToLong())
        val center=(-1..1).map{utc.plusSeconds(it*86400L)}.minBy{abs(Duration.between(localNoon,it).seconds)}
        var t=center
        repeat(3){t=center.minusSeconds((solar(t).equation*60).roundToLong())}
        return t
    }
    private fun event(noon:Instant,lat:Double,morning:Boolean,altitude:(Double)->Double):Instant?{
        var t=noon.plusSeconds(if(morning)-21600 else 21600)
        val phi=rad(lat)
        repeat(4){
            val dec=solar(t).decl
            val divisor=cos(phi)*cos(dec)
            if(abs(divisor)<1e-10)return null
            val c=(sin(rad(altitude(dec)))-sin(phi)*sin(dec))/divisor
            if(c !in -1.0..1.0)return null
            val seconds=(deg(acos(c))*240).roundToLong()
            t=noon.plusSeconds(if(morning)-seconds else seconds)
        }
        return t
    }
    private fun raw(date:LocalDate,s:PrayerSettings):Raw{
        val noon=transit(date,s.place)
        var lat=s.place.latitude
        fun rise()=event(noon,lat,true){-0.833}
        fun set()=event(noon,lat,false){-0.833}
        var r=rise();var end=set();var estimated=false
        if((r==null||end==null)&&s.polar==PolarRule.NEAREST_LATITUDE){
            lat=if(lat<0)-48.5 else 48.5
            r=rise();end=set();estimated=true
        }
        val m=s.method
        return Raw(noon,r,end,event(noon,lat,true){-m.fajr},
            m.isha?.let{a->event(noon,lat,false){-a}},
            if(m.maghrib==0.0)end else event(noon,lat,false){-m.maghrib},
            if(r!=null&&end!=null)event(noon,lat,false){dec->deg(atan(1.0/(s.asr.shadow+tan(abs(rad(lat)-dec)))))}else null,estimated)
    }
    private fun portion(angle:Double,rule:HighLatitude)=when(rule){
        HighLatitude.NONE->0.0;HighLatitude.MIDDLE->0.5;HighLatitude.SEVENTH->1.0/7;HighLatitude.ANGLE->angle/60.0
    }
    private fun adjust(value:Instant?,anchor:Instant?,other:Instant?,angle:Double,morning:Boolean,s:PrayerSettings,estimate:Boolean):Value{
        if(anchor==null||other==null||s.highLatitude==HighLatitude.NONE)return Value(value,estimate)
        val night=if(morning)Duration.between(other,anchor).seconds else Duration.between(anchor,other).seconds
        if(night<=0)return Value(value,estimate)
        val delta=(night*portion(angle,s.highLatitude)).roundToLong()
        val cap=anchor.plusSeconds(if(morning)-delta else delta)
        val replace=value==null||if(morning)value<cap else value>cap
        return if(replace)Value(cap,true)else Value(value,estimate)
    }
    private fun fajr(r:Raw,prev:Raw,s:PrayerSettings)=adjust(r.dawn,r.rise,prev.set,s.method.fajr,true,s,r.polarEstimate||prev.polarEstimate)
    fun calculate(date:LocalDate,s:PrayerSettings):PrayerDay{
        val prev=raw(date.minusDays(1),s);val r=raw(date,s);val next=raw(date.plusDays(1),s)
        val dawn=fajr(r,prev,s)
        val mag=if(s.method.maghrib==0.0)Value(r.set,r.polarEstimate)
            else adjust(r.maghrib,r.set,next.rise,s.method.maghrib,false,s,r.polarEstimate||next.polarEstimate)
        val isha=if(s.method.isha==null)Value(mag.at?.plusSeconds((if(s.makkahRamadan)120 else s.method.ishaMinutes)*60L),mag.estimated)
            else adjust(r.dusk,r.set,next.rise,s.method.isha,false,s,r.polarEstimate||next.polarEstimate)
        val nextDawn=if(s.method.midnightToFajr)fajr(next,r,s)else Value(next.rise,next.polarEstimate)
        val midnight=if(r.set!=null&&nextDawn.at!=null&&nextDawn.at>r.set)
            Value(r.set.plusSeconds(Duration.between(r.set,nextDawn.at).seconds/2),r.polarEstimate||nextDawn.estimated)else Value(null)
        val values=mapOf(
            PrayerEvent.IMSAK to Value(dawn.at?.minusSeconds(s.imsakMinutes*60L),dawn.estimated),
            PrayerEvent.FAJR to dawn,PrayerEvent.SUNRISE to Value(r.rise,r.polarEstimate),
            PrayerEvent.DHUHR to Value(r.noon),PrayerEvent.ASR to Value(r.asr,r.polarEstimate),
            PrayerEvent.SUNSET to Value(r.set,r.polarEstimate),PrayerEvent.MAGHRIB to mag,
            PrayerEvent.ISHA to isha,PrayerEvent.MIDNIGHT to midnight)
        return PrayerDay(date,s.place.effectiveZone(date),PrayerEvent.entries.map{e->
            val v=values.getValue(e)
            val at=v.at?.plusSeconds((s.offsets[e]?:0)*60L)?.let{Instant.ofEpochSecond(Math.floorDiv(it.epochSecond+30L,60L)*60L)}
            PrayerTime(e,at,if(at==null)PrayerQuality.UNAVAILABLE else if(v.estimated)PrayerQuality.ESTIMATED else PrayerQuality.CALCULATED)
        })
    }
    /** Midnight may fall on the following civil date. Compare absolute instants, not HH:mm. */
    fun next(now:Instant,s:PrayerSettings,events:Set<PrayerEvent> = PrayerEvent.entries.toSet()):PrayerTime?{
        val date=now.atZone(s.place.effectiveZone(now)).toLocalDate()
        return (-1L..2L).flatMap{calculate(date.plusDays(it),s).times}.filter{it.event in events&&it.at!=null&&it.at>now}.minByOrNull{it.at!!}
    }
}
