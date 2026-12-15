package ir.clockapp.engine.calendar

import java.time.LocalDate

data class IranOccasion(val en:String,val fa:String,val holiday:Boolean=true){
    fun title(persian:Boolean)=if(persian)fa else en
}
/** Published annual dates, not a tabular lunar extrapolation. Fridays are separate. */
object IranHolidays{
    // Single registry for coverage; only annual datasets approved for scheduling may suppress alarms.
    const val datasetRevision = "annual-1405-1406-v1"
    val schedulingYears: Set<Int> = setOf(1405, 1406)
    val supportedYears = HistoricalHolidays.years + schedulingYears

    enum class Coverage { SCHEDULING, HISTORICAL_DISPLAY_ONLY, UNKNOWN }

    fun coverage(year: Int): Coverage = when (year) {
        in schedulingYears -> Coverage.SCHEDULING
        in supportedYears -> Coverage.HISTORICAL_DISPLAY_ONLY
        else -> Coverage.UNKNOWN
    }

    /** Unknown and historical-only dates must never automatically silence an alarm. */
    fun schedulingHoliday(p: PersianDate): IranOccasion? =
        if (coverage(p.year) == Coverage.SCHEDULING) official(p)?.takeIf { it.holiday } else null
    private val holidays=mapOf(
        PersianDate(1405,1,1) to IranOccasion("Nowruz / Eid al-Fitr","نوروز و عید فطر"),
        PersianDate(1405,1,2) to IranOccasion("Nowruz / Eid al-Fitr","نوروز و عید فطر"),
        PersianDate(1405,1,3) to IranOccasion("Nowruz","نوروز"),
        PersianDate(1405,1,4) to IranOccasion("Nowruz","نوروز"),
        PersianDate(1405,1,12) to IranOccasion("Republic Day","روز جمهوری اسلامی"),
        PersianDate(1405,1,13) to IranOccasion("Nature Day","روز طبیعت"),
        PersianDate(1405,1,25) to IranOccasion("Imam Sadiq remembrance","شهادت امام صادق"),
        PersianDate(1405,3,6) to IranOccasion("Eid al-Adha","عید قربان"),
        PersianDate(1405,3,14) to IranOccasion("Eid al-Ghadir / Imam Khomeini remembrance","عید غدیر و رحلت امام خمینی"),
        PersianDate(1405,3,15) to IranOccasion("15 Khordad remembrance","قیام ۱۵ خرداد"),
        PersianDate(1405,4,3) to IranOccasion("Tasua","تاسوعا"),
        PersianDate(1405,4,4) to IranOccasion("Ashura","عاشورا"),
        PersianDate(1405,5,13) to IranOccasion("Arbaeen","اربعین"),
        PersianDate(1405,5,21) to IranOccasion("Prophet and Imam Hasan remembrance","رحلت پیامبر و شهادت امام حسن"),
        PersianDate(1405,5,22) to IranOccasion("Imam Reza remembrance","شهادت امام رضا"),
        PersianDate(1405,5,30) to IranOccasion("Imam Hasan Askari remembrance","شهادت امام حسن عسکری"),
        PersianDate(1405,6,8) to IranOccasion("Birth of Prophet and Imam Sadiq","میلاد پیامبر و امام صادق"),
        PersianDate(1405,8,22) to IranOccasion("Fatima remembrance","شهادت حضرت فاطمه"),
        PersianDate(1405,10,2) to IranOccasion("Birth of Imam Ali","ولادت امام علی"),
        PersianDate(1405,10,16) to IranOccasion("Mabath","مبعث"),
        PersianDate(1405,11,4) to IranOccasion("Mid-Shaban","نیمه شعبان"),
        PersianDate(1405,11,22) to IranOccasion("Revolution anniversary","پیروزی انقلاب اسلامی"),
        PersianDate(1405,12,9) to IranOccasion("Imam Ali remembrance","شهادت امام علی"),
        PersianDate(1405,12,19) to IranOccasion("Eid al-Fitr","عید فطر"),
        PersianDate(1405,12,20) to IranOccasion("Eid al-Fitr","عید فطر"),
        PersianDate(1405,12,29) to IranOccasion("Oil nationalization","ملی شدن صنعت نفت"),
        PersianDate(1406,1,1) to IranOccasion("Nowruz","نوروز"),
        PersianDate(1406,1,2) to IranOccasion("Nowruz","نوروز"),
        PersianDate(1406,1,3) to IranOccasion("Nowruz","نوروز"),
        PersianDate(1406,1,4) to IranOccasion("Nowruz","نوروز"),
        PersianDate(1406,1,12) to IranOccasion("Republic Day","روز جمهوری اسلامی"),
        PersianDate(1406,1,13) to IranOccasion("Nature Day","روز طبیعت"),
        PersianDate(1406,1,14) to IranOccasion("Imam Sadiq remembrance","شهادت امام صادق"),
        PersianDate(1406,2,27) to IranOccasion("Eid al-Adha","عید قربان"),
        PersianDate(1406,3,4) to IranOccasion("Eid al-Ghadir","عید غدیر"),
        PersianDate(1406,3,14) to IranOccasion("Imam Khomeini remembrance","رحلت امام خمینی"),
        PersianDate(1406,3,15) to IranOccasion("15 Khordad remembrance","قیام ۱۵ خرداد"),
        PersianDate(1406,3,24) to IranOccasion("Tasua","تاسوعا"),
        PersianDate(1406,3,25) to IranOccasion("Ashura","عاشورا"),
        PersianDate(1406,5,3) to IranOccasion("Arbaeen","اربعین"),
        PersianDate(1406,5,11) to IranOccasion("Prophet and Imam Hasan remembrance","رحلت پیامبر و شهادت امام حسن"),
        PersianDate(1406,5,12) to IranOccasion("Imam Reza remembrance","شهادت امام رضا"),
        PersianDate(1406,5,20) to IranOccasion("Imam Hasan Askari remembrance","شهادت امام حسن عسکری"),
        PersianDate(1406,5,29) to IranOccasion("Birth of Prophet and Imam Sadiq","میلاد پیامبر و امام صادق"),
        PersianDate(1406,8,12) to IranOccasion("Fatima remembrance","شهادت حضرت فاطمه"),
        PersianDate(1406,9,21) to IranOccasion("Birth of Imam Ali","ولادت امام علی"),
        PersianDate(1406,10,5) to IranOccasion("Mabath","مبعث"),
        PersianDate(1406,10,23) to IranOccasion("Mid-Shaban","نیمه شعبان"),
        PersianDate(1406,11,22) to IranOccasion("Revolution anniversary","پیروزی انقلاب اسلامی"),
        PersianDate(1406,11,28) to IranOccasion("Imam Ali remembrance","شهادت امام علی"),
        PersianDate(1406,12,8) to IranOccasion("Eid al-Fitr","عید فطر"),
        PersianDate(1406,12,9) to IranOccasion("Eid al-Fitr","عید فطر"),
        PersianDate(1406,12,29) to IranOccasion("Oil nationalization","ملی شدن صنعت نفت")
    )
    private val selectedOccasions=mapOf(
        125 to IranOccasion("Attar Day","روز عطار نیشابوری",false),
        210 to IranOccasion("Persian Gulf Day","روز خلیج فارس",false),
        410 to IranOccasion("Industry and mining day","روز صنعت و معدن",false),
        517 to IranOccasion("Journalists day","روز خبرنگار",false),
        601 to IranOccasion("Physicians day","روز پزشک",false),
        605 to IranOccasion("Pharmacists day","روز داروساز",false),
        824 to IranOccasion("Book day","روز کتاب و کتابخوانی",false),
        1215 to IranOccasion("Tree planting day","روز درختکاری",false),
        201 to IranOccasion("Saadi Day","روز سعدی",false),
        212 to IranOccasion("Teachers' Day","روز معلم",false),
        225 to IranOccasion("Ferdowsi Day","روز فردوسی",false),
        627 to IranOccasion("Persian poetry day","روز شعر و ادب فارسی",false),
        720 to IranOccasion("Hafez Day","روز حافظ",false),
        916 to IranOccasion("Student Day","روز دانشجو",false),
        930 to IranOccasion("Yalda night","شب یلدا",false),
        1205 to IranOccasion("Engineers' Day","روز مهندس",false)
    )
    fun official(p:PersianDate)=holidays[p]?:HistoricalHolidays.days[p]
    fun occasions(p:PersianDate)=listOfNotNull(official(p),selectedOccasions[p.month*100+p.day])
    fun count(year:Int)=(holidays.keys+HistoricalHolidays.days.keys).count{it.year==year}
    fun monthGrid(year:Int,month:Int):List<PersianDate?>{
        val first=PersianCalendar.toGregorian(PersianDate(year,month,1))
        val leading=(first.dayOfWeek.value+1)%7 // Saturday 0, Friday 6
        val cells=List<PersianDate?>(leading){null}+(1..PersianCalendar.monthLength(year,month)).map{PersianDate(year,month,it)}
        return cells+List((7-cells.size%7)%7){null}
    }
    fun shiftMonth(year:Int,month:Int,delta:Int):PersianDate{
        val index=(year*12+month-1+delta).coerceIn(2*12,3175*12+11)
        return PersianDate(index/12,index%12+1,1)
    }
}
