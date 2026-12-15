package ir.clockapp.engine.tools

import android.content.Context
import android.os.UserManager
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.concurrent.Callable

data class LibraryPage<T>(val items:List<T>,val total:Int,val offset:Int){
    val hasMore get()=offset+items.size<total
}
data class TimeToolSnapshot(val presets:List<TimerPreset>,val records:List<StopwatchRecord>)

/** Existing v1 preferences are retained, never cleared or silently interpreted as an empty library. */
object TimeToolLibrary{
    const val PAGE_SIZE=50
    internal const val LEGACY_MIGRATION="time_tool_library_v1"
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences(LEGACY_MIGRATION,Context.MODE_PRIVATE)
    private fun database(c:Context):ClockDatabase {
        check(c.getSystemService(UserManager::class.java).isUserUnlocked){"Time tool library is locked"}
        return (c.applicationContext as ClockApplication).database
    }
    private fun <T> tx(db:ClockDatabase,block:()->T):T=db.runInTransaction(Callable{block()})

    /** Marker and all imported rows commit together. A failed parse or insert leaves both stores untouched. */
    internal fun importLegacy(db:ClockDatabase,presetsRaw:()->String,recordsRaw:()->String){
        tx(db){
            if(db.migrations().get(LEGACY_MIGRATION)==null){
                val p=TimeToolCodec.presets(JSONArray(presetsRaw()))
                val r=TimeToolCodec.records(JSONArray(recordsRaw()))
                val dao=db.timeTools()
                check(dao.presetCount()==0&&dao.recordCount()==0){"Library has data without migration marker"}
                dao.insertPresets(p.map{TimerPresetEntity.from(it)})
                dao.insertRecords(r.map{StopwatchRecordEntity.from(it)})
                check(dao.presetCount()==p.size&&dao.recordCount()==r.size){"Legacy library count mismatch"}
                db.migrations().insert(DataMigrationEntity(LEGACY_MIGRATION,p.size+r.size))
            }
        }
    }

    private suspend fun <T> access(c:Context,block:(ClockDatabase,TimeToolDao)->T):T=withContext(Dispatchers.IO){
        val db=database(c)
        importLegacy(db,{prefs(c).getString("presets","[]")!!},{prefs(c).getString("records","[]")!!})
        block(db,db.timeTools())
    }
    private fun pageOffset(offset:Int,total:Int,limit:Int):Int{
        require(offset>=0&&limit in 1..PAGE_SIZE)
        return if(total==0)0 else offset.coerceAtMost(((total-1)/limit)*limit)
    }
    suspend fun prepare(c:Context){access(c){_,_->Unit}}
    suspend fun presetPage(c:Context,offset:Int=0):LibraryPage<TimerPreset> = access(c){db,dao->tx(db){
        val total=dao.presetCount();val at=pageOffset(offset,total,PAGE_SIZE)
        LibraryPage(dao.presets(PAGE_SIZE,at).map{it.model()},total,at)
    }}
    suspend fun recordPage(c:Context,offset:Int=0):LibraryPage<StopwatchRecord> = access(c){db,dao->tx(db){
        val total=dao.recordCount();val at=pageOffset(offset,total,PAGE_SIZE)
        LibraryPage(dao.records(PAGE_SIZE,at).map{it.model()},total,at)
    }}
    suspend fun snapshot(c:Context):TimeToolSnapshot=access(c){db,dao->tx(db){
        require(dao.presetCount()<=TimeToolCodec.PRESET_LIMIT&&dao.recordCount()<=TimeToolCodec.RECORD_LIMIT){"Library exceeds supported export capacity"}
        require(dao.recordPayloadBytes()<=10L*1024*1024){"Archive exceeds current backup size limit; no data was removed"}
        TimeToolSnapshot(dao.presets(TimeToolCodec.PRESET_LIMIT,0).map{it.model()},
            dao.records(TimeToolCodec.RECORD_LIMIT,0).map{it.model()})
    }}
    suspend fun save(c:Context,p:TimerPreset)=access(c){db,dao->tx(db){
        require(dao.hasPreset(p.id)||dao.presetCount()<TimeToolCodec.PRESET_LIMIT){"Timer preset capacity exceeded"}
        dao.savePreset(TimerPresetEntity.from(p))
    }}
    suspend fun deletePreset(c:Context,id:String)=access(c){db,dao->tx(db){dao.deletePreset(id)}}
    suspend fun save(c:Context,r:StopwatchRecord)=access(c){db,dao->tx(db){
        require(dao.hasRecord(r.id)||dao.recordCount()<TimeToolCodec.RECORD_LIMIT){"Stopwatch archive capacity exceeded"}
        dao.saveRecord(StopwatchRecordEntity.from(r))
    }}
    suspend fun deleteRecord(c:Context,id:String)=access(c){db,dao->tx(db){dao.deleteRecord(id)}}
    suspend fun merge(c:Context,p:List<TimerPreset>,r:List<StopwatchRecord>)=access(c){db,dao->tx(db){
        val additions=TimeToolMerge.planIndexed(dao.presetCount(),dao.recordCount(),p,r,
            {dao.hasPresetContent(it.name,it.duration,it.volume,it.vibrate)},
            {dao.hasRecordContent(it.at,it.title,it.duration,JSONArray(it.laps).toString())})
        dao.insertPresets(additions.presets.map{TimerPresetEntity.from(it)})
        dao.insertRecords(additions.records.map{StopwatchRecordEntity.from(it)})
    }}
}
