package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.activity.*
import java.time.LocalDate

@Entity(tableName="mission_definitions")
data class MissionDefinitionEntity(@PrimaryKey val metric:String,val cycle:String,val target:Int,
    val weekdays:Int,val solarMonth:Boolean,val enabled:Boolean,val sourceId:String?){
    fun model()=MissionDefinition(MissionMetric.valueOf(metric),MissionCycle.valueOf(cycle),target,weekdays,solarMonth,enabled,sourceId)
    companion object{fun from(d:MissionDefinition)=MissionDefinitionEntity(d.metric.name,d.cycle.name,d.target,d.weekdays,d.solarMonth,d.enabled,d.sourceId)}
}
@Entity(tableName="mission_periods",indices=[Index(value=["metric","startAt"],unique=true),Index(value=["endAt"])])
data class MissionPeriodEntity(@PrimaryKey val id:String,val metric:String,val cycle:String,val target:Int,val weekdays:Int,
    val solarMonth:Boolean,val sourceId:String?,val catalogVersion:Int,val zoneId:String,val firstDay:Long,val lastDay:Long,
    val startAt:Long,val endAt:Long,val acceptedAt:Long,val decision:String,val declinedAt:Long?){
    fun model()=MissionPeriod(id,MissionDefinition(MissionMetric.valueOf(metric),MissionCycle.valueOf(cycle),target,weekdays,solarMonth,true,sourceId),
        catalogVersion,zoneId,LocalDate.ofEpochDay(firstDay),LocalDate.ofEpochDay(lastDay),startAt,endAt,acceptedAt,MissionDecision.valueOf(decision),declinedAt)
    companion object{fun from(p:MissionPeriod)=MissionPeriodEntity(p.id,p.definition.metric.name,p.definition.cycle.name,p.definition.target,
        p.definition.weekdays,p.definition.solarMonth,p.definition.sourceId,p.catalogVersion,p.zoneId,p.first.toEpochDay(),p.last.toEpochDay(),p.startAt,p.endAt,p.acceptedAt,p.decision.name,p.declinedAt)}
}
@Entity(tableName="mission_rest",primaryKeys=["periodId","day"],
    foreignKeys=[ForeignKey(entity=MissionPeriodEntity::class,parentColumns=["id"],childColumns=["periodId"],onDelete=ForeignKey.CASCADE)])
data class MissionRestEntity(val periodId:String,val day:Long)
@Dao interface MissionDao{
    @Query("SELECT * FROM mission_definitions") fun definitions():List<MissionDefinitionEntity>
    @Upsert fun saveDefinition(row:MissionDefinitionEntity)
    @Query("SELECT * FROM mission_periods WHERE metric=:metric ORDER BY startAt DESC LIMIT 1") fun latest(metric:String):MissionPeriodEntity?
    @Query("SELECT * FROM mission_periods WHERE id=:id") fun period(id:String):MissionPeriodEntity?
    @Insert(onConflict=OnConflictStrategy.ABORT) fun insert(row:MissionPeriodEntity)
    @Query("UPDATE mission_periods SET decision='DECLINED', declinedAt=:at WHERE id=:id AND decision='ACTIVE'") fun decline(id:String,at:Long)
    @Query("SELECT COUNT(*) FROM mission_periods") fun count():Int
    @Query("SELECT * FROM mission_periods WHERE endAt<=:now OR decision='DECLINED' ORDER BY startAt DESC,id LIMIT :limit OFFSET :offset")
    fun history(now:Long,limit:Int,offset:Int):List<MissionPeriodEntity>
    @Query("SELECT day FROM mission_rest WHERE periodId=:id") fun rests(id:String):List<Long>
    @Upsert fun rest(row:MissionRestEntity)
    @Query("DELETE FROM mission_rest WHERE periodId=:id AND day=:day") fun unRest(id:String,day:Long)
}
