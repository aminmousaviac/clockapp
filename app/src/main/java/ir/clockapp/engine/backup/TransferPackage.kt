package ir.clockapp.engine.backup

import ir.clockapp.core.navigation.HomePreferences
import ir.clockapp.core.time.IranTimeMode
import ir.clockapp.engine.tools.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class PortableExtras(val countdowns:List<EventCountdown>,val bedtime:BedtimeConfig,val home:HomePreferences,val timeMode:IranTimeMode?=null)
data class TransferPackage(val core:BackupData?,val library:JSONObject?=null,val history:JSONObject?=null,val extras:PortableExtras?=null){
    val modern get()=library!=null||history!=null||extras!=null
}
data class TransferExportOptions(val core:Boolean=true,val library:Boolean=true,val history:Boolean=true,val photos:Boolean=true,val librarySections:Set<LibrarySection> = LibrarySection.entries.toSet())
object TransferPackageCodec{
    const val FORMAT="sepideh-transfer"
    fun encode(d:TransferPackage):ByteArray{
        require(d.core!=null||d.library!=null||d.history!=null||d.extras!=null)
        val j=JSONObject().put("format",FORMAT).put("version",4)
        d.core?.let{j.put("core",JSONObject(BackupCodec.encode(it)))}
        d.library?.let{j.put("library",it)}
        d.history?.let{j.put("history",it)}
        d.extras?.let{e->
            j.put("extras",JSONObject().put("countdowns",JSONArray(e.countdowns.map{c->JSONObject().put("id",c.id).put("title",c.title).put("date",c.date.toString()).put("minute",c.minute)}))
                .put("bedtime",JSONObject().put("enabled",e.bedtime.enabled).put("minute",e.bedtime.minute))
                .put("home",JSONObject().put("today",e.home.startToday).put("events",e.home.showEvents).put("timers",e.home.showTimers).put("focus",e.home.showFocus).put("countdowns",e.home.showCountdowns).put("progress",e.home.showProgress))
                .put("timeMode",e.timeMode?.name?:JSONObject.NULL))
        }
        return j.toString().toByteArray(Charsets.UTF_8).also{require(it.size<=TransferCrypto.MAX_PLAIN)}
    }
    fun decode(bytes:ByteArray):TransferPackage{
        require(bytes.size in 1..TransferCrypto.MAX_PLAIN)
        val raw=BackupJsonGuard.utf8(bytes);BackupJsonGuard.checkDepth(raw)
        val tokener=org.json.JSONTokener(raw)
        val j=tokener.nextValue() as JSONObject;require(tokener.nextClean()=='\u0000')
        if(j.optString("format")=="clockapp-backup")return TransferPackage(BackupCodec.decode(j.toString()))
        require(j.getString("format")==FORMAT&&j.getInt("version")==4)
        require(j.keys().asSequence().all{it in setOf("format","version","core","library","history","extras")})
        val core=if(j.has("core"))BackupCodec.decode(j.getJSONObject("core").toString())else null
        val library=if(j.has("library"))j.getJSONObject("library").also(RoomTransfer::validate)else null
        val history=if(j.has("history"))j.getJSONObject("history").also(HistoryArchive::validate)else null
        val extras=if(j.has("extras"))j.getJSONObject("extras").let{e->
            val a=e.getJSONArray("countdowns");require(a.length()<=ExtraTimeStore.MAX_COUNTDOWNS)
            val items=List(a.length()){i->a.getJSONObject(i).let{EventCountdown(it.getString("id"),it.getString("title"),LocalDate.parse(it.getString("date")),it.getInt("minute"))}}
            require(items.map{it.id}.distinct().size==items.size)
            val b=e.getJSONObject("bedtime");val h=e.getJSONObject("home")
            PortableExtras(items,BedtimeConfig(b.getBoolean("enabled"),b.getInt("minute")),HomePreferences(h.getBoolean("today"),h.getBoolean("events"),h.getBoolean("timers"),h.optBoolean("focus",true),h.optBoolean("countdowns",true),h.optBoolean("progress",true)),if(e.isNull("timeMode"))null else IranTimeMode.valueOf(e.getString("timeMode")))
        }else null
        require(core!=null||library!=null||history!=null||extras!=null)
        return TransferPackage(core,library,history,extras)
    }
}
