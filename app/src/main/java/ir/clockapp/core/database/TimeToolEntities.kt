package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.tools.TimerPreset
import ir.clockapp.engine.tools.StopwatchRecord
import org.json.JSONArray

@Entity(tableName="timer_presets", indices=[Index(value=["name"])])
data class TimerPresetEntity(@PrimaryKey val id:String,val name:String,val duration:Long,val volume:Int,val vibrate:Boolean){
    fun model()=TimerPreset(id,name,duration,volume,vibrate)
    companion object { fun from(p:TimerPreset)=TimerPresetEntity(p.id,p.name,p.duration,p.volume,p.vibrate) }
}

@Entity(tableName="stopwatch_records", indices=[Index(value=["recordedAt"])])
data class StopwatchRecordEntity(@PrimaryKey val id:String,val title:String,val recordedAt:Long,val duration:Long,val lapsJson:String){
    fun model():StopwatchRecord {
        val a=JSONArray(lapsJson);require(a.length()<=500)
        return StopwatchRecord(id,title,recordedAt,duration,List(a.length()){a.getLong(it)})
    }
    companion object {
        fun from(r:StopwatchRecord)=StopwatchRecordEntity(r.id,r.title,r.at,r.duration,JSONArray(r.laps).toString())
    }
}

/** Insert only after successful validated import, inside the SAME database transaction. */
@Entity(tableName="data_migrations")
data class DataMigrationEntity(@PrimaryKey val name:String,val sourceCount:Int)

@Dao
interface DataMigrationDao {
    @Query("SELECT * FROM data_migrations WHERE name = :name")
    fun get(name:String):DataMigrationEntity?
    @Insert(onConflict=OnConflictStrategy.ABORT)
    fun insert(marker:DataMigrationEntity)
}

/** Blocking DAO; callers must dispatch to IO and wrap multi-row changes in Room transactions. */
@Dao
interface TimeToolDao {
    @Query("SELECT COUNT(*) FROM timer_presets") fun presetCount():Int
    @Query("SELECT COUNT(*) FROM stopwatch_records") fun recordCount():Int
    @Query("SELECT EXISTS(SELECT 1 FROM timer_presets WHERE id = :id)") fun hasPreset(id:String):Boolean
    @Query("SELECT EXISTS(SELECT 1 FROM stopwatch_records WHERE id = :id)") fun hasRecord(id:String):Boolean
    @Query("SELECT EXISTS(SELECT 1 FROM timer_presets WHERE name=:name AND duration=:duration AND volume=:volume AND vibrate=:vibrate)")
    fun hasPresetContent(name:String,duration:Long,volume:Int,vibrate:Boolean):Boolean
    @Query("SELECT EXISTS(SELECT 1 FROM stopwatch_records WHERE recordedAt=:at AND title=:title AND duration=:duration AND lapsJson=:laps)")
    fun hasRecordContent(at:Long,title:String,duration:Long,laps:String):Boolean
    // A lower bound on encoded size; the full backup codec still verifies its exact byte limit.
    @Query("SELECT COALESCE(SUM(length(CAST(lapsJson AS BLOB)) + length(CAST(title AS BLOB)) + length(CAST(id AS BLOB))),0) FROM stopwatch_records")
    fun recordPayloadBytes():Long
    @Query("SELECT * FROM timer_presets ORDER BY name,id LIMIT :limit OFFSET :offset")
    fun presets(limit:Int,offset:Int):List<TimerPresetEntity>
    @Query("SELECT * FROM stopwatch_records ORDER BY recordedAt DESC,id LIMIT :limit OFFSET :offset")
    fun records(limit:Int,offset:Int):List<StopwatchRecordEntity>
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertPresets(items:List<TimerPresetEntity>)
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertRecords(items:List<StopwatchRecordEntity>)
    @Insert(onConflict=OnConflictStrategy.REPLACE) fun savePreset(item:TimerPresetEntity)
    @Insert(onConflict=OnConflictStrategy.REPLACE) fun saveRecord(item:StopwatchRecordEntity)
    @Query("DELETE FROM timer_presets WHERE id = :id") fun deletePreset(id:String)
    @Query("DELETE FROM stopwatch_records WHERE id = :id") fun deleteRecord(id:String)
}
