package ir.clockapp.feature.prayer

import ir.clockapp.core.time.AppTime

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.feature.challenges.ChallengeFullPage
import ir.clockapp.feature.music.ChoiceMenu
import ir.clockapp.feature.widget.PrayerWidgetProvider
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import java.util.Locale

private val prayerSaver=Saver<PrayerSettings,String>(save={PrayerStore.encode(it).toString()},restore={PrayerStore.decode(JSONObject(it))})
internal fun prayerName(e:PrayerEvent,fa:Boolean)=when(e){
    PrayerEvent.IMSAK->local(fa,"Imsak","امساک")
    PrayerEvent.FAJR->local(fa,"Fajr","اذان صبح")
    PrayerEvent.SUNRISE->local(fa,"Sunrise","طلوع آفتاب")
    PrayerEvent.DHUHR->local(fa,"Dhuhr","اذان ظهر")
    PrayerEvent.ASR->local(fa,"Asr","عصر")
    PrayerEvent.SUNSET->local(fa,"Sunset","غروب آفتاب")
    PrayerEvent.MAGHRIB->local(fa,"Maghrib","اذان مغرب")
    PrayerEvent.ISHA->local(fa,"Isha","عشا")
    PrayerEvent.MIDNIGHT->local(fa,"Religious midnight","نیمه‌شب شرعی")
}
private fun methodName(m:PrayerMethod,fa:Boolean)=when(m){
    PrayerMethod.TEHRAN->local(fa,"Tehran (17.7° / 14° / 4.5°)","تهران (۱۷٫۷° / ۱۴° / ۴٫۵°)")
    PrayerMethod.JAFARI->local(fa,"Jafari / Qom","جعفری / قم")
    PrayerMethod.MWL->local(fa,"Muslim World League","رابطة العالم الاسلامی")
    PrayerMethod.ISNA->local(fa,"North America (ISNA)","آمریکای شمالی (ISNA)")
    PrayerMethod.EGYPT->local(fa,"Egypt","مصر")
    PrayerMethod.KARACHI->local(fa,"Karachi","کراچی")
    PrayerMethod.MAKKAH->local(fa,"Umm al-Qura","ام‌القری")
}
private fun timeText(p:PrayerTime,date:LocalDate,zone:ZoneId,fa:Boolean):String{
    val z=p.at?.atZone(zone)?:return "—"
    val days=z.toLocalDate().toEpochDay()-date.toEpochDay()
    return z.format(DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT))+when{
        days>0->local(fa," (+$days day)"," (روز بعد)")
        days<0->local(fa," ($days day)"," (روز قبل)")
        else->""
    }
}
@Composable fun PrayerScreen(fa:Boolean,initialDate:LocalDate?=null){
    val c=LocalContext.current
    var s by rememberSaveable(stateSaver=prayerSaver){mutableStateOf(PrayerStore.read(c))}
    var editing by rememberSaveable{mutableStateOf(false)}
    var reminders by rememberSaveable{mutableStateOf(false)}
    var table by rememberSaveable{mutableStateOf(false)}
    var jump by rememberSaveable{mutableStateOf(false)}
    var selectedDate by rememberSaveable(initialDate){mutableStateOf(initialDate?.toString())}
    var error by rememberSaveable{mutableStateOf(false)}
    var now by remember{mutableStateOf(Instant.now())}
    LaunchedEffect(Unit){while(true){now=Instant.now();delay(1000)}}
    val today=now.atZone(s.place.effectiveZone(now)).toLocalDate()
    val date=selectedPrayerDate(selectedDate,today)
    val day=remember(s,date){PrayerEngine.calculate(date,s)}
    val next=remember(s,now.epochSecond/60){PrayerEngine.next(now,s)}
    NeoPanel(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.secondaryContainer){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(s.place.title(fa),style=MaterialTheme.typography.titleLarge)
                    Text(methodName(s.method,fa),style=MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick={error=false;editing=true}){Text(local(fa,"City & method","شهر و روش"))}
            }
            if(next!=null){
                Text(local(fa,"Next prayer (now): ","نزدیک‌ترین وقت شرعی از اکنون: ")+prayerName(next.event,fa),color=MaterialTheme.colorScheme.primary)
                Text(timeText(next,today,s.place.effectiveZone(next.at!!),fa),style=MaterialTheme.typography.displaySmall)
                val secs=Duration.between(now,next.at!!).seconds.coerceAtLeast(0)
                Text(String.format(Locale.ROOT,"%02d:%02d:%02d",secs/3600,secs/60%60,secs%60),style=MaterialTheme.typography.titleMedium)
                if(next.quality==PrayerQuality.ESTIMATED)Text(local(fa,"Estimated","تخمینی"),style=MaterialTheme.typography.bodySmall)
            }
            if(next==null)Text(local(fa,"No upcoming calculable prayer time.","وقت شرعی آینده قابل محاسبه نیست."),style=MaterialTheme.typography.bodySmall)
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
        TextButton(onClick={selectedDate=movedPrayerDate(selectedDate,today,-1)}){Text(local(fa,"Previous","قبلی"))}
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
            TextButton(onClick={jump=true}){Text(ir.clockapp.engine.calendar.ClockFormat.digits(date.toString(),if(fa)ir.clockapp.engine.calendar.ClockDigits.PERSIAN else ir.clockapp.engine.calendar.ClockDigits.LATIN)+" ▾",style=MaterialTheme.typography.titleMedium)}
            if(fa)Text(ir.clockapp.engine.calendar.ClockFormat.date(date,ir.clockapp.engine.calendar.CalendarMode.PERSIAN,
                ir.clockapp.engine.calendar.DateStyle.FULL,ir.clockapp.engine.calendar.ClockDigits.PERSIAN,true),style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={selectedDate=null}){Text(local(fa,"Today","امروز"))}
        }
        TextButton(onClick={selectedDate=movedPrayerDate(selectedDate,today,1)}){Text(local(fa,"Next","بعدی"))}
    }
    Column(Modifier.fillMaxWidth()){
            day.times.forEachIndexed{i,p->
                Row(Modifier.fillMaxWidth().padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){
                        Text(prayerName(p.event,fa),style=MaterialTheme.typography.titleMedium)
                        if(p.quality!=PrayerQuality.CALCULATED)Text(if(p.quality==PrayerQuality.ESTIMATED)local(fa,"Estimated","تخمینی")else local(fa,"No calculable event","ناموجود در این شرایط"),style=MaterialTheme.typography.bodySmall)
                    }
                    Text(timeText(p,date,day.zone,fa),style=MaterialTheme.typography.titleLarge,color=if(p.at!=null&&p.at==next?.at)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                if(i<day.times.lastIndex)HorizontalDivider()
            }
    }
    ActionPair(local(fa,"Reminders","یادآوری‌ها"),{reminders=true},local(fa,"Timetable","جدول اوقات"),{table=true})
    if(table)PrayerTable(fa,s,date){table=false}
    if(jump)ir.clockapp.feature.calendar.PlannerDatePicker(fa,date,true,{jump=false}){selectedDate=it.toString();jump=false}
    PrayerWidgetButton(fa)
    if(reminders)PrayerReminderSettings(fa){reminders=false}
    Text(local(fa,"Astronomical estimates; local official timetables may differ. Verify religious observance with your trusted local authority.",
        "اوقات برآورد نجومی هستند و ممکن است با تقویم رسمی محل تفاوت داشته باشند. برای عمل شرعی با مرجع معتبر محل تطبیق بده."),style=MaterialTheme.typography.bodySmall)
    if(error)Text(local(fa,"Settings could not be saved.","ذخیره تنظیمات ناموفق بود."),color=MaterialTheme.colorScheme.error)
    if(editing)PrayerEditor(fa,s,{editing=false},error=error){value->
        runCatching{PrayerStore.save(c,value)}.onSuccess{
            s=value;editing=false;error=false
            val scheduleOk=runCatching{PrayerReminderScheduler.reschedule(c)}.isSuccess
            val widgetOk=runCatching{PrayerWidgetProvider.refreshAll(c)}.isSuccess
            if(!scheduleOk||!widgetOk)android.widget.Toast.makeText(c,local(fa,"Saved; refresh needs attention","ذخیره شد؛ تازه‌سازی نیاز به بررسی دارد"),android.widget.Toast.LENGTH_LONG).show()
        }.onFailure{error=true}
    }
}
@Composable private fun PrayerEditor(fa:Boolean,initial:PrayerSettings,onClose:()->Unit,error:Boolean=false,onSave:(PrayerSettings)->Unit){
    var s by rememberSaveable(stateSaver=prayerSaver){mutableStateOf(initial)}
    var query by rememberSaveable{mutableStateOf("")}
    var manual by rememberSaveable{mutableStateOf(false)}
    var lat by rememberSaveable{mutableStateOf(initial.place.latitude.toString())}
    var lon by rememberSaveable{mutableStateOf(initial.place.longitude.toString())}
    var zone by rememberSaveable{mutableStateOf(initial.place.zone)}
    var zoneQuery by rememberSaveable{mutableStateOf("")}
    val zones=remember{ZoneId.getAvailableZoneIds().sorted()}
    val a=lat.toDoubleOrNull();val b=lon.toDoubleOrNull()
    val valid=a!=null&&b!=null&&a.isFinite()&&b.isFinite()&&a in -90.0..90.0&&b in -180.0..180.0&&zone in zones
    ChallengeFullPage(local(fa,"Calculation settings","تنظیمات اوقات شرعی"),fa,onClose){
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(local(fa,"Selected: ","انتخاب: ")+s.place.title(fa),style=MaterialTheme.typography.titleMedium)
            OutlinedTextField(query,{query=it},label={Text(local(fa,"Search cities","جست‌وجوی شهر"))},singleLine=true,modifier=Modifier.fillMaxWidth())
            val matches=remember(query){PrayerCities.search(query)}
            Text(local(fa,"${matches.size} matching cities","${matches.size} شهر مطابق جست‌وجو"),style=MaterialTheme.typography.bodySmall)
            matches.take(if(query.isBlank())6 else 15).forEach{p->
                NeoCard(onClick={s=s.copy(place=p);manual=false;lat=p.latitude.toString();lon=p.longitude.toString();zone=p.zone},modifier=Modifier.fillMaxWidth()){
                    Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
                        RadioButton(s.place.id==p.id,null)
                        Column{Text(p.title(fa));Text(p.zone,style=MaterialTheme.typography.bodySmall)}
                    }
                }
            }
            Text(local(fa,"Search to find other bundled cities.","برای شهرهای دیگر فهرست، جست‌وجو کن."),style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={manual=!manual},modifier=Modifier.fillMaxWidth()){Text(if(manual)local(fa,"Cancel manual coordinates","انصراف از مختصات دستی")else local(fa,"Manual coordinates","مختصات دستی"))}
            if(manual){
                OutlinedTextField(lat,{lat=it.take(20)},label={Text(local(fa,"Latitude (−90 to 90)","عرض جغرافیایی (۹۰- تا ۹۰)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                OutlinedTextField(lon,{lon=it.take(20)},label={Text(local(fa,"Longitude (−180 to 180)","طول جغرافیایی (۱۸۰- تا ۱۸۰)"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                Text(local(fa,"Selected time zone: ","منطقه زمانی: ")+zone)
                OutlinedTextField(zoneQuery,{zoneQuery=it},label={Text(local(fa,"Search IANA time zone","جست‌وجوی منطقه زمانی"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                zones.filter{it.contains(zoneQuery,true)}.take(12).forEach{z->TextButton(onClick={zone=z;zoneQuery=z}){Text(z)}}
                NeoOutlinedButton(onClick={zone=ZoneId.systemDefault().id;zoneQuery=zone},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Use device time zone","منطقه زمانی دستگاه"))}
                NeoButton(enabled=valid,onClick={s=s.copy(place=PrayerPlace("manual","Custom location","موقعیت دلخواه",a!!,b!!,zone));manual=false},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Apply coordinates","اعمال مختصات"))}
            }
            HorizontalDivider()
            Text(local(fa,"Calculation method","روش محاسبه"),style=MaterialTheme.typography.titleMedium)
            ChoiceMenu(s.method,PrayerMethod.entries.toList(),{methodName(it,fa)}){s=s.copy(method=it)}
            Text(local(fa,"Tehran uses a 14° Isha convention; midnight is between sunset and next Fajr. Other methods may use next sunrise.","در روش تهران برای عشا قرارداد ۱۴ درجه استفاده شده؛ نیمه‌شب میان غروب و فجر روز بعد است. برخی روش‌ها طلوع روز بعد را مبنا می‌گیرند."),style=MaterialTheme.typography.bodySmall)
            if(s.method==PrayerMethod.MAKKAH){
                Row(verticalAlignment=Alignment.CenterVertically){Text(local(fa,"Ramadan Isha interval (120 min)","فاصله عشا در رمضان (۱۲۰ دقیقه)"),Modifier.weight(1f));Switch(s.makkahRamadan,{s=s.copy(makkahRamadan=it)})}
                Text(local(fa,"Set manually for Ramadan; otherwise 90 min.","برای رمضان دستی فعال کن؛ در غیر این صورت ۹۰ دقیقه."),style=MaterialTheme.typography.bodySmall)
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Advanced calculation","جزئیات محاسبه"),local(fa,"Asr, high latitudes and imsak","عصر، عرض‌های بالا و امساک")){
            Text(local(fa,"Asr shadow rule","قاعده سایه عصر"))
            ChoiceMenu(s.asr,AsrRule.entries.toList(),{if(it==AsrRule.STANDARD)local(fa,"Standard (1×)","معمول (۱ برابر)")else local(fa,"Hanafi (2×)","حنفی (۲ برابر)")}){s=s.copy(asr=it)}
            Text(local(fa,"High latitude twilight","فجر و شفق در عرض بالا"))
            ChoiceMenu(s.highLatitude,HighLatitude.entries.toList(),{when(it){
                HighLatitude.NONE->local(fa,"No adjustment","بدون تعدیل")
                HighLatitude.MIDDLE->local(fa,"Half of night","نصف شب")
                HighLatitude.SEVENTH->local(fa,"One seventh","یک‌هفتم شب")
                HighLatitude.ANGLE->local(fa,"Angle-based","بر اساس زاویه")
            }}){s=s.copy(highLatitude=it)}
            Text(local(fa,"Polar sunrise/sunset","روز و شب قطبی"))
            ChoiceMenu(s.polar,PolarRule.entries.toList(),{if(it==PolarRule.UNAVAILABLE)local(fa,"Show unavailable","نمایش ناموجود")else local(fa,"Estimate at ±48.5° latitude","تخمین در عرض ۴۸٫۵ درجه")}){s=s.copy(polar=it)}
            Text(local(fa,"Estimation is optional and marked; it is not an official religious ruling.","تخمین اختیاری و برچسب‌دار است و حکم رسمی شرعی نیست."),style=MaterialTheme.typography.bodySmall)
            Text(local(fa,"Imsak: ${s.imsakMinutes} min before Fajr","امساک: ${s.imsakMinutes} دقیقه پیش از فجر"))
            Slider(s.imsakMinutes.toFloat(),{s=s.copy(imsakMinutes=it.toInt())},valueRange=0f..30f)
            }
            ir.clockapp.core.designsystem.DetailPage(local(fa,"Minute offsets","اصلاح دقیقه‌ای"),local(fa,"${s.offsets.count{it.value!=0}} adjusted","${s.offsets.count{it.value!=0}} وقت اصلاح‌شده")){
            PrayerEvent.entries.forEach{e->
                val n=s.offsets[e]?:0
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(prayerName(e,fa),Modifier.weight(1f))
                    TextButton(enabled=n> -60,onClick={s=s.copy(offsets=s.offsets+(e to n-1))},modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=local(fa,"Decrease ${prayerName(e,fa)} offset","کاهش اصلاح ${prayerName(e,fa)}")}){Text("−")}
                    Text(if(n>0)"+$n" else n.toString())
                    TextButton(enabled=n<60,onClick={s=s.copy(offsets=s.offsets+(e to n+1))},modifier=Modifier.heightIn(min=48.dp).semantics{contentDescription=local(fa,"Increase ${prayerName(e,fa)} offset","افزایش اصلاح ${prayerName(e,fa)}")}){Text("+")}
                }
            }
            NeoOutlinedButton(onClick={s=s.copy(offsets=emptyMap())},modifier=Modifier.fillMaxWidth()){Text(local(fa,"Reset offsets","صفر کردن اصلاحات"))}
            }
        }
        if(error)Text(local(fa,"Settings could not be saved.","ذخیره تنظیمات ناموفق بود."),color=MaterialTheme.colorScheme.error)
        FormActions(local(fa,"Save settings","ذخیره تنظیمات"),{onSave(s)},local(fa,"Cancel","انصراف"),onClose,enabled=!manual)
    }
}
