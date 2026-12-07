package ir.clockapp.feature.alarms

import ir.clockapp.engine.smartwake.WakeOverride
import java.time.LocalDate

internal fun alarmDraftName(name:String,fa:Boolean)=name.trim().ifBlank{if(fa)"زنگ"else"Alarm"}

// Only temporary UI state; persisted alarms still use the existing engine codec.
internal fun encodeDraftExceptions(items:List<WakeOverride>)=items.joinToString(";"){e->"${e.date}/${e.skip}/${e.hour?:-1}/${e.minute?:-1}"}
internal fun decodeDraftExceptions(raw:String)=raw.split(";").filter{it.isNotBlank()}.map{item->
    val v=item.split("/")
    WakeOverride(LocalDate.parse(v[0]),v[1].toBooleanStrict(),v[2].toInt().takeIf{it>=0},v[3].toInt().takeIf{it>=0})
}
