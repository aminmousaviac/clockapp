package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.activity.*
import java.time.LocalDate

@Entity(tableName="activity_events",indices=[Index(value=["kind","sourceId"]),Index(value=["day","kind"]),Index(value=["kind","at"])])
data class ActivityEventEntity(@PrimaryKey val id:String,val kind:String,val sourceId:String,val occurrenceId:String,
    val at:Long,val day:Long,val value:Long,val onTime:Boolean,val active:Boolean){
    fun model()=ActivityEvent(ActivityKind.valueOf(kind),sourceId,occurrenceId,at,LocalDate.ofEpochDay(day),value,onTime)
    companion object{fun from(e:ActivityEvent)=ActivityEventEntity(e.id,e.kind.name,e.sourceId,e.occurrenceId,e.at,e.day.toEpochDay(),e.value,e.onTime,true)}
}
@Entity(tableName="xp_ledger")
data class XpLedgerEntity(@PrimaryKey val eventId:String,val catalogVersion:Int,val points:Int)
@Entity(tableName="activity_preferences")
data class ActivityPreferencesEntity(@PrimaryKey val slot:Int=1,val enabled:Boolean,val notifications:Boolean,val enabledSince:Long){
    fun model()=ActivityPreferences(enabled,notifications,enabledSince)
}
data class ActivityBucket(val day:Long,val kind:String,val points:Long)
@Dao interface ActivityDao{
    @Query("SELECT * FROM activity_preferences WHERE slot=1") fun preferences():ActivityPreferencesEntity?
    @Upsert fun savePreferences(row:ActivityPreferencesEntity)
    @Query("SELECT * FROM activity_events WHERE id=:id") fun event(id:String):ActivityEventEntity?
    @Upsert fun putEvent(row:ActivityEventEntity)
    @Query("SELECT * FROM xp_ledger WHERE eventId=:id") fun ledger(id:String):XpLedgerEntity?
    @Upsert fun putLedger(row:XpLedgerEntity)
    @Query("UPDATE activity_events SET active=0 WHERE id=:id") fun revoke(id:String)
    @Query("UPDATE activity_events SET active=0 WHERE kind=:kind AND sourceId=:sourceId") fun revokeSource(kind:String,sourceId:String)
    @Query("SELECT e.day AS day,e.kind AS kind,COUNT(*) AS events,SUM(e.value) AS value,SUM(CASE WHEN e.onTime=1 THEN 1 ELSE 0 END) AS onTimeDays,SUM(l.points) AS points FROM activity_events e JOIN xp_ledger l ON l.eventId=e.id WHERE e.active=1 GROUP BY e.day,e.kind ORDER BY e.day,e.kind")
    fun achievementDays():List<AchievementDay>
    @Query("SELECT COUNT(*) FROM activity_events WHERE active=1") fun activeCount():Long
    @Query("SELECT COUNT(*) FROM activity_events") fun count():Long
    @Query("SELECT e.day AS day,e.kind AS kind,SUM(l.points) AS points FROM activity_events e JOIN xp_ledger l ON l.eventId=e.id WHERE e.active=1 GROUP BY e.day,e.kind")
    fun buckets():List<ActivityBucket>
    @Query("SELECT COUNT(*) FROM activity_events WHERE active=1 AND kind=:kind AND at>=:from AND at<:until AND (:source IS NULL OR sourceId=:source) AND (:onTime=0 OR onTime=1)")
    fun missionCount(kind:String,from:Long,until:Long,source:String?,onTime:Boolean):Long
    @Query("SELECT COALESCE(SUM(value),0) FROM activity_events WHERE active=1 AND kind='FOCUS' AND at>=:from AND at<:until")
    fun missionFocus(from:Long,until:Long):Long
    @Query("SELECT * FROM activity_events WHERE active=1 AND day BETWEEN :from AND :through ORDER BY at,id LIMIT :limit OFFSET :offset")
    fun range(from:Long,through:Long,limit:Int,offset:Int):List<ActivityEventEntity>
}
