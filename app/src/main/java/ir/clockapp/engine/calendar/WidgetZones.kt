package ir.clockapp.engine.calendar

import ir.clockapp.core.time.AppTime

import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate

/** Null primary follows the device; explicit IANA zones retain DST rules. */
object WidgetZones {
    fun valid(id:String?):String?=id?.takeIf{it in ZoneId.getAvailableZoneIds()}
    fun primary(o:ClockOptions,device:ZoneId=AppTime.localZone()):ZoneId=
        valid(o.primaryZone)?.let{AppTime.namedZone(ZoneId.of(it))}?:device
    fun secondary(o:ClockOptions,device:ZoneId=AppTime.localZone()):ZoneId?=
        valid(o.secondaryZone)?.let{AppTime.namedZone(ZoneId.of(it))}?.takeIf{it!=primary(o,device)}
    fun date(at:Long,zone:ZoneId):LocalDate=Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    fun nextMidnight(at:Long,zones:Collection<ZoneId>):Long=
        zones.distinct().minOf{zone->date(at,zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()}
    /** AnalogClock supports explicit timezone only on API 31+; never show wrong city time. */
    fun analogAvailable(o:ClockOptions,sdk:Int)=sdk>=31||(valid(o.primaryZone)==null&&primary(o)==ZoneId.systemDefault())
    fun title(id:String,fa:Boolean):String=if(id=="+03:30")if(fa)"ساعت ایران" else "Iran time" else if(!fa)id.substringAfterLast('/').replace('_',' ')else when(id){
        "Asia/Tehran"->"تهران";"Europe/Berlin"->"برلین";"America/New_York"->"نیویورک";"Asia/Tokyo"->"توکیو";
        "Europe/London"->"لندن";"Europe/Paris"->"پاریس";"Asia/Dubai"->"دبی";"Europe/Istanbul","Asia/Istanbul"->"استانبول";
        "Asia/Kabul"->"کابل";"Asia/Kolkata"->"کلکته";"Asia/Shanghai"->"شانگهای";"America/Los_Angeles"->"لس‌آنجلس";
        "Asia/Riyadh"->"ریاض";"Asia/Baghdad"->"بغداد";"Europe/Moscow"->"مسکو";"Asia/Seoul"->"سئول";
        "Asia/Karachi"->"کراچی";"Australia/Sydney"->"سیدنی";"America/Toronto"->"تورنتو";"Asia/Singapore"->"سنگاپور";
        else->id.substringAfterLast('/').replace('_',' ')
    }
}
