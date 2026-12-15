package ir.clockapp.engine.prayer

import ir.clockapp.core.time.AppTime

import java.time.*
import kotlin.math.*

enum class PrayerEvent { IMSAK, FAJR, SUNRISE, DHUHR, ASR, SUNSET, MAGHRIB, ISHA, MIDNIGHT }
enum class PrayerMethod(val fajr:Double,val isha:Double?,val maghrib:Double=0.0,val ishaMinutes:Int=0,val midnightToFajr:Boolean=false){
    TEHRAN(17.7,14.0,4.5,midnightToFajr=true),
    JAFARI(16.0,14.0,4.0,midnightToFajr=true),
    MWL(18.0,17.0), ISNA(15.0,15.0), EGYPT(19.5,17.5), KARACHI(18.0,18.0),
    MAKKAH(18.5,null,ishaMinutes=90)
}
enum class AsrRule(val shadow:Int){ STANDARD(1), HANAFI(2) }
enum class HighLatitude { NONE, MIDDLE, SEVENTH, ANGLE }
enum class PolarRule { UNAVAILABLE, NEAREST_LATITUDE }
enum class PrayerQuality { CALCULATED, ESTIMATED, UNAVAILABLE }
data class PrayerPlace(val id:String,val en:String,val fa:String,val latitude:Double,val longitude:Double,val zone:String){
    init{
        require(id.isNotBlank()&&id.length<=100&&en.isNotBlank()&&fa.isNotBlank()&&en.length<=100&&fa.length<=100)
        require(latitude.isFinite()&&latitude in -90.0..90.0&&longitude.isFinite()&&longitude in -180.0..180.0)
        require(zone in ZoneId.getAvailableZoneIds())
    }
    val zoneId get()=ZoneId.of(zone)
    fun effectiveZone(date:LocalDate):ZoneId=AppTime.namedZone(zoneId,date.year)
    fun effectiveZone(at:Instant):ZoneId=AppTime.namedZone(zoneId,at)
    fun title(persian:Boolean)=if(persian)fa else en
}
data class PrayerSettings(val place:PrayerPlace=PrayerCities.tehran,val method:PrayerMethod=PrayerMethod.TEHRAN,
    val asr:AsrRule=AsrRule.STANDARD,val highLatitude:HighLatitude=HighLatitude.ANGLE,
    val polar:PolarRule=PolarRule.UNAVAILABLE,val offsets:Map<PrayerEvent,Int> = emptyMap(),
    val imsakMinutes:Int=10,val makkahRamadan:Boolean=false){
    init{require(offsets.values.all{it in -60..60}&&imsakMinutes in 0..30)}
}
data class PrayerTime(val event:PrayerEvent,val at:Instant?,val quality:PrayerQuality){
    init{require((at==null)==(quality==PrayerQuality.UNAVAILABLE))}
}
data class PrayerDay(val date:LocalDate,val zone:ZoneId,val times:List<PrayerTime>){
    operator fun get(event:PrayerEvent)=times.first{it.event==event}
}
object PrayerCities{
    private fun ir(id:String,en:String,fa:String,lat:Double,lon:Double)=PrayerPlace(id,en,fa,lat,lon,"Asia/Tehran")
    private fun city(id:String,en:String,fa:String,lat:Double,lon:Double,zone:String)=PrayerPlace(id,en,fa,lat,lon,zone)
    val tehran=ir("tehran","Tehran","تهران",35.6892,51.3890)
    val all=listOf(tehran,
        ir("mashhad","Mashhad","مشهد",36.2605,59.6168),ir("isfahan","Isfahan","اصفهان",32.6546,51.6680),
        ir("shiraz","Shiraz","شیراز",29.5918,52.5837),ir("tabriz","Tabriz","تبریز",38.0800,46.2919),
        ir("qom","Qom","قم",34.6416,50.8746),ir("ahvaz","Ahvaz","اهواز",31.3183,48.6706),
        ir("karaj","Karaj","کرج",35.8400,50.9391),ir("rasht","Rasht","رشت",37.2808,49.5832),
        ir("kerman","Kerman","کرمان",30.2839,57.0834),ir("yazd","Yazd","یزد",31.8974,54.3569),
        ir("hamadan","Hamadan","همدان",34.7990,48.5150),ir("kermanshah","Kermanshah","کرمانشاه",34.3142,47.0650),
        ir("sanandaj","Sanandaj","سنندج",35.3219,46.9862),ir("urmia","Urmia","ارومیه",37.5527,45.0761),
        ir("ardabil","Ardabil","اردبیل",38.2498,48.2933),ir("zanjan","Zanjan","زنجان",36.6764,48.4963),
        ir("qazvin","Qazvin","قزوین",36.2688,50.0041),ir("arak","Arak","اراک",34.0917,49.6892),
        ir("sari","Sari","ساری",36.5633,53.0601),ir("gorgan","Gorgan","گرگان",36.8427,54.4439),
        ir("semnan","Semnan","سمنان",35.5769,53.3921),ir("bojnord","Bojnord","بجنورد",37.4747,57.3290),
        ir("birjand","Birjand","بیرجند",32.8649,59.2262),ir("zahedan","Zahedan","زاهدان",29.4963,60.8629),
        ir("bandar-abbas","Bandar Abbas","بندرعباس",27.1832,56.2666),ir("bushehr","Bushehr","بوشهر",28.9234,50.8203),
        ir("yasuj","Yasuj","یاسوج",30.6682,51.5879),ir("shahrekord","Shahrekord","شهرکرد",32.3256,50.8644),
        ir("khorramabad","Khorramabad","خرم‌آباد",33.4878,48.3558),ir("ilam","Ilam","ایلام",33.6374,46.4227),
        ir("kish","Kish","کیش",26.54,53.98),ir("qeshm","Qeshm","قشم",26.95,56.27),
        city("mecca","Mecca","مکه",21.4225,39.8262,"Asia/Riyadh"),city("medina","Medina","مدینه",24.4672,39.6111,"Asia/Riyadh"),
        city("najaf","Najaf","نجف",31.995,44.314,"Asia/Baghdad"),city("karbala","Karbala","کربلا",32.616,44.024,"Asia/Baghdad"),
        city("baghdad","Baghdad","بغداد",33.3152,44.3661,"Asia/Baghdad"),city("dubai","Dubai","دبی",25.2048,55.2708,"Asia/Dubai"),
        city("istanbul","Istanbul","استانبول",41.0082,28.9784,"Europe/Istanbul"),city("cairo","Cairo","قاهره",30.0444,31.2357,"Africa/Cairo"),
        city("kabul","Kabul","کابل",34.5553,69.2075,"Asia/Kabul"),city("karachi","Karachi","کراچی",24.8607,67.0011,"Asia/Karachi"),
        city("delhi","Delhi","دهلی",28.6139,77.2090,"Asia/Kolkata"),city("kuala-lumpur","Kuala Lumpur","کوالالامپور",3.139,101.6869,"Asia/Kuala_Lumpur"),
        city("berlin","Berlin","برلین",52.5200,13.4050,"Europe/Berlin"),city("kassel","Kassel","کاسل",51.3127,9.4797,"Europe/Berlin"),
        city("london","London","لندن",51.5074,-0.1278,"Europe/London"),city("paris","Paris","پاریس",48.8566,2.3522,"Europe/Paris"),
        city("stockholm","Stockholm","استکهلم",59.3293,18.0686,"Europe/Stockholm"),city("oslo","Oslo","اسلو",59.9139,10.7522,"Europe/Oslo"),
        city("tromso","Tromsø","ترومسو",69.6492,18.9553,"Europe/Oslo"),city("moscow","Moscow","مسکو",55.7558,37.6173,"Europe/Moscow"),
        city("new-york","New York","نیویورک",40.7128,-74.0060,"America/New_York"),city("los-angeles","Los Angeles","لس‌آنجلس",34.0522,-118.2437,"America/Los_Angeles"),
        city("toronto","Toronto","تورنتو",43.6532,-79.3832,"America/Toronto"),city("tokyo","Tokyo","توکیو",35.6762,139.6503,"Asia/Tokyo"),
        city("sydney","Sydney","سیدنی",-33.8688,151.2093,"Australia/Sydney"),city("auckland","Auckland","اوکلند",-36.8485,174.7633,"Pacific/Auckland"),
        city("cape-town","Cape Town","کیپ‌تاون",-33.9249,18.4241,"Africa/Johannesburg"),city("sao-paulo","São Paulo","سائوپائولو",-23.5505,-46.6333,"America/Sao_Paulo")
    )
    private fun normalized(s:String)=s.lowercase(java.util.Locale.ROOT).replace('ي','ی').replace('ك','ک').replace("\u200c","").replace(" ","")
    fun search(query:String)=all.filter{p->val q=normalized(query.trim());normalized(p.en).contains(q)||normalized(p.fa).contains(q)}
}
