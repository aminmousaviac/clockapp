package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.focus.*
import org.json.JSONObject

@Entity(tableName="focus_presets")
data class FocusPresetEntity(@PrimaryKey val id:String,val title:String,val payload:String){
    fun model()=FocusCodec.preset(JSONObject(payload)).also{check(it.id==id&&it.title==title)}
    companion object{fun from(p:FocusPreset)=FocusPresetEntity(p.id,p.title,FocusCodec.preset(p).toString())}
}
/** Slot 1 is the only active session. History commit and slot deletion share one transaction. */
@Entity(tableName="focus_active")
data class FocusActiveEntity(@PrimaryKey val slot:Int=1,val payload:String){
    fun model()=FocusCodec.decode(payload).also{check(slot==1&&it.active)}
}
@Entity(tableName="focus_history",indices=[Index(value=["finishedAt"]),Index(value=["taskId"]),Index(value=["projectId"])])
data class FocusHistoryEntity(@PrimaryKey val id:String,val title:String,val startedAt:Long,val finishedAt:Long,
    val focusMs:Long,val restMs:Long,val status:String,val taskId:String?,val projectId:String?,val habitId:String?,val payload:String){
    fun model()=FocusCodec.decode(payload).also{s->
        check(!s.active&&s.id==id&&s.title==title&&s.startedAt==startedAt&&s.finishedAt==finishedAt&&s.focusMs==focusMs&&s.restMs==restMs&&s.status.name==status&&s.link.taskId==taskId&&s.link.projectId==projectId&&s.link.habitId==habitId)
    }
    companion object{fun from(s:FocusSession):FocusHistoryEntity{
        require(!s.active)
        return FocusHistoryEntity(s.id,s.title,s.startedAt,requireNotNull(s.finishedAt),s.focusMs,s.restMs,s.status.name,s.link.taskId,s.link.projectId,s.link.habitId,FocusCodec.encode(s))
    }}
}
@Dao interface FocusDao{
    @Query("SELECT COUNT(*) AS sessions,COALESCE(SUM(CASE WHEN status='COMPLETED' THEN 1 ELSE 0 END),0) AS completed,COALESCE(SUM(focusMs),0) AS focusMs,COALESCE(SUM(restMs),0) AS restMs FROM focus_history WHERE finishedAt>=:from AND finishedAt<:until")
    fun reportTotals(from:Long,until:Long):ir.clockapp.engine.insights.FocusTotals
    @Query("SELECT f.id,f.title,f.finishedAt AS at,f.focusMs,f.restMs,f.status,l.title AS project FROM focus_history f LEFT JOIN planner_lists l ON l.id=f.projectId WHERE f.finishedAt>=:from AND f.finishedAt<:until AND (instr(lower(f.title),lower(:search))>0 OR instr(lower(COALESCE(l.title,'')),lower(:search))>0) ORDER BY f.finishedAt DESC,f.id LIMIT :limit OFFSET :offset")
    fun reportDetails(from:Long,until:Long,search:String,limit:Int,offset:Int):List<ir.clockapp.engine.insights.FocusReportRow>
    @Query("SELECT * FROM focus_active WHERE slot=1") fun active():FocusActiveEntity?
    @Upsert fun saveActive(row:FocusActiveEntity)
    @Query("DELETE FROM focus_active WHERE slot=1") fun clearActive()
    @Query("SELECT COUNT(*) FROM focus_presets") fun presetCount():Int
    @Query("SELECT * FROM focus_presets ORDER BY title,id LIMIT :limit OFFSET :offset") fun presets(limit:Int,offset:Int):List<FocusPresetEntity>
    @Query("SELECT * FROM focus_presets WHERE id=:id") fun preset(id:String):FocusPresetEntity?
    @Upsert fun savePreset(row:FocusPresetEntity)
    @Query("DELETE FROM focus_presets WHERE id=:id") fun deletePreset(id:String)
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insertHistory(row:FocusHistoryEntity)
    @Query("SELECT COUNT(*) FROM focus_history") fun historyCount():Int
    @Query("SELECT * FROM focus_history ORDER BY finishedAt DESC,id LIMIT :limit OFFSET :offset") fun history(limit:Int,offset:Int):List<FocusHistoryEntity>
    @Query("SELECT * FROM focus_history WHERE id=:id") fun history(id:String):FocusHistoryEntity?
    @Update fun updateHistory(row:FocusHistoryEntity)
    @Query("DELETE FROM focus_history WHERE id=:id") fun deleteHistory(id:String)
    @Query("SELECT * FROM focus_history WHERE finishedAt>=:from AND finishedAt<:until ORDER BY finishedAt,id LIMIT :limit OFFSET :offset")
    fun range(from:Long,until:Long,limit:Int,offset:Int):List<FocusHistoryEntity>
    @Query("SELECT COALESCE(SUM(focusMs),0) FROM focus_history WHERE taskId=:id") fun taskTime(id:String):Long
    @Query("SELECT COALESCE(SUM(focusMs),0) FROM focus_history WHERE projectId=:id") fun projectTime(id:String):Long
}
