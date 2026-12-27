package ir.clockapp.feature.alarms

import ir.clockapp.engine.smartwake.WakePlanner
import ir.clockapp.engine.smartwake.WakeWindow
import ir.clockapp.engine.smartwake.WakeOverride
import java.time.LocalDate

internal fun alarmDraftName(name:String,fa:Boolean)=name.trim().ifBlank{if(fa)"زنگ"else"Alarm"}

// Only temporary UI state; persisted alarms still use the existing engine codec.
internal fun encodeDraftExceptions(items:List<WakeOverride>)=items.joinToString(";"){e->"${e.date}/${e.skip}/${e.hour?:-1}/${e.minute?:-1}"}
internal fun decodeDraftExceptions(raw:String)=raw.split(";").filter{it.isNotBlank()}.map{item->
    val v=item.split("/")
    WakeOverride(LocalDate.parse(v[0]),v[1].toBooleanStrict(),v[2].toInt().takeIf{it>=0},v[3].toInt().takeIf{it>=0})
}

/** Evenly spaced rings: the gap limits follow from the range and the number of rings. */
internal fun evenWindow(before:Int,after:Int,count:Int):WakeWindow{
    val gap=((before+after)/(count-1).coerceAtLeast(1)).coerceIn(1,60)
    var low=(gap*3/4).coerceAtLeast(1)
    while(true){
        val window=WakeWindow(before,after,count,low,(gap+1).coerceIn(low,60),null,false,false)
        if(low==1||WakePlanner.plan(window,kotlin.random.Random(1))!=null)return window
        low--
    }
}
