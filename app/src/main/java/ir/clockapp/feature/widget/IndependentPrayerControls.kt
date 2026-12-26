package ir.clockapp.feature.widget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.feature.music.ChoiceMenu
import java.time.ZoneId
import java.util.UUID
import kotlin.math.roundToInt

@Composable internal fun IndependentPrayerControls(fa:Boolean,s:PrayerSettings,change:(PrayerSettings)->Unit){
    var picker by rememberSaveable{mutableStateOf(false)}
    var custom by rememberSaveable{mutableStateOf(false)}
    Text(local(fa,"City","شهر"))
    NeoOutlinedButton(onClick={picker=true},modifier=Modifier.fillMaxWidth()){Text(s.place.title(fa))}
    TextButton(onClick={custom=true}){Text(local(fa,"Enter custom coordinates","مختصات دلخواه"))}
    Text(local(fa,"Calculation method","روش محاسبه"))
    ChoiceMenu(s.method,PrayerMethod.entries,{it.name}){change(s.copy(method=it,offsets=emptyMap()))}
    Text(local(fa,"Asr rule","روش عصر"))
    ChoiceMenu(s.asr,AsrRule.entries,{if(it==AsrRule.STANDARD)local(fa,"Standard","استاندارد")else local(fa,"Hanafi","حنفی")}){change(s.copy(asr=it))}
    Text(local(fa,"High latitude","عرض جغرافیایی بالا"))
    ChoiceMenu(s.highLatitude,HighLatitude.entries,{when(it){HighLatitude.NONE->local(fa,"None","بدون اصلاح");HighLatitude.MIDDLE->local(fa,"Middle of night","نیمه شب");HighLatitude.SEVENTH->local(fa,"One seventh","یک هفتم");HighLatitude.ANGLE->local(fa,"Angle","زاویه")}}){change(s.copy(highLatitude=it))}
    Text(local(fa,"Polar calculation","محاسبه قطبی"))
    ChoiceMenu(s.polar,PolarRule.entries,{if(it==PolarRule.UNAVAILABLE)local(fa,"Unavailable","ناموجود")else local(fa,"Estimated nearest latitude","تخمین عرض نزدیک")}){change(s.copy(polar=it))}
    Text(local(fa,"Imsak minutes","دقایق امساک")+" · "+s.imsakMinutes)
    Slider(s.imsakMinutes.toFloat(),{change(s.copy(imsakMinutes=it.roundToInt()))},valueRange=0f..30f)
    if(s.method==PrayerMethod.MAKKAH)CheckOption(local(fa,"Makkah Ramadan interval","فاصله رمضان مکه"),s.makkahRamadan,{change(s.copy(makkahRamadan=it))})
    DisclosureSection(local(fa,"Minute corrections","اصلاحات دقیقه‌ای")){
        PrayerEvent.entries.forEach{e->
            val value=s.offsets[e]?:0
            Text(PrayerLabels.name(e,fa)+" · "+value)
            Slider(value.toFloat(),{n->change(s.copy(offsets=s.offsets+(e to n.roundToInt())))},valueRange=-60f..60f)
        }
        TextButton(onClick={change(s.copy(offsets=emptyMap()))}){Text(local(fa,"Reset corrections","پاک‌کردن اصلاحات"))}
    }
    if(picker){
        var query by rememberSaveable{mutableStateOf("")}
        AlertDialog(onDismissRequest={picker=false},title={Text(local(fa,"City","شهر"))},text={
            Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
                OutlinedTextField(query,{query=it},label={Text(local(fa,"Search","جست‌وجو"))},singleLine=true)
                PrayerCities.search(query).forEach{p->TextButton(onClick={change(s.copy(place=p,offsets=emptyMap()));picker=false},modifier=Modifier.fillMaxWidth()){Text(p.title(fa))}}
            }
        },confirmButton={TextButton(onClick={picker=false}){Text(local(fa,"Close","بستن"))}})
    }
    if(custom){
        var name by rememberSaveable{mutableStateOf(s.place.title(fa))}
        var lat by rememberSaveable{mutableStateOf(s.place.latitude.toString())}
        var lon by rememberSaveable{mutableStateOf(s.place.longitude.toString())}
        var zone by rememberSaveable{mutableStateOf(s.place.zone)}
        val valid=name.isNotBlank()&&lat.toDoubleOrNull()?.let{it in -90.0..90.0}==true&&lon.toDoubleOrNull()?.let{it in -180.0..180.0}==true&&zone in ZoneId.getAvailableZoneIds()
        AlertDialog(onDismissRequest={custom=false},title={Text(local(fa,"Custom place","مکان دلخواه"))},text={
            Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState())){
                OutlinedTextField(name,{name=it.take(100)},label={Text(local(fa,"Name","نام"))})
                OutlinedTextField(lat,{lat=ClockFormat.digits(it,ClockDigits.LATIN).take(20)},label={Text(local(fa,"Latitude","عرض جغرافیایی"))})
                OutlinedTextField(lon,{lon=ClockFormat.digits(it,ClockDigits.LATIN).take(20)},label={Text(local(fa,"Longitude","طول جغرافیایی"))})
                OutlinedTextField(zone,{zone=it.take(100)},label={Text("IANA zone")},supportingText={Text("Asia/Tehran")})
            }
        },confirmButton={TextButton(enabled=valid,onClick={change(s.copy(place=PrayerPlace(UUID.randomUUID().toString(),name.trim(),name.trim(),lat.toDouble(),lon.toDouble(),zone),offsets=emptyMap()));custom=false}){Text(local(fa,"Apply","اعمال"))}},dismissButton={TextButton(onClick={custom=false}){Text(local(fa,"Cancel","انصراف"))}})
    }
}
