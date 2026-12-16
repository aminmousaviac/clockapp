package ir.clockapp.core.database

import androidx.room.*
import ir.clockapp.engine.habits.*
import java.time.LocalDate

@Entity(tableName="habits",indices=[Index(value=["archived","paused","title"])])
data class HabitEntity(@PrimaryKey val id:String,val title:String,val unit:String,val target:Int,val period:String,
    val weekdays:Int,val startDay:Long,val solarMonth:Boolean,val paused:Boolean,val archived:Boolean){
    fun model()=Habit(id,title,HabitUnit.valueOf(unit),target,GoalPeriod.valueOf(period),weekdays,LocalDate.ofEpochDay(startDay),solarMonth,paused,archived)
    companion object{fun from(h:Habit)=HabitEntity(h.id,h.title,h.unit.name,h.target,h.period.name,h.weekdays,h.start.toEpochDay(),h.solarMonth,h.paused,h.archived)}
}
@Entity(tableName="habit_entries",primaryKeys=["habitId","source","sourceId"],
    foreignKeys=[ForeignKey(entity=HabitEntity::class,parentColumns=["id"],childColumns=["habitId"],onDelete=ForeignKey.CASCADE)],
    indices=[Index(value=["habitId","day"])])
data class HabitEntryEntity(val habitId:String,val source:String,val sourceId:String,val day:Long,val amount:Int){
    fun model()=HabitEntry(habitId,HabitSource.valueOf(source),sourceId,LocalDate.ofEpochDay(day),amount)
    companion object{fun from(e:HabitEntry)=HabitEntryEntity(e.habitId,e.source.name,e.sourceId,e.date.toEpochDay(),e.amount)}
}
@Entity(tableName="habit_rest",primaryKeys=["habitId","day"],
    foreignKeys=[ForeignKey(entity=HabitEntity::class,parentColumns=["id"],childColumns=["habitId"],onDelete=ForeignKey.CASCADE)])
data class HabitRestEntity(val habitId:String,val day:Long)
data class HabitDayTotal(val day:Long,val amount:Long)
@Dao interface HabitDao{
    @Query("SELECT COUNT(DISTINCT day) AS practiceDays,COUNT(*) AS habitDays FROM (SELECT e.habitId,e.day FROM habit_entries e WHERE e.day BETWEEN :from AND :through AND e.amount>0 AND NOT EXISTS(SELECT 1 FROM habit_rest r WHERE r.habitId=e.habitId AND r.day=e.day) GROUP BY e.habitId,e.day)")
    fun reportTotals(from:Long,through:Long):ir.clockapp.engine.insights.HabitTotals
    @Query("SELECT h.id,h.title,e.day,SUM(e.amount) AS amount,h.unit FROM habit_entries e JOIN habits h ON h.id=e.habitId WHERE e.day BETWEEN :from AND :through AND e.amount>0 AND instr(lower(h.title),lower(:search))>0 AND NOT EXISTS(SELECT 1 FROM habit_rest r WHERE r.habitId=e.habitId AND r.day=e.day) GROUP BY h.id,h.title,e.day,h.unit ORDER BY e.day DESC,h.id LIMIT :limit OFFSET :offset")
    fun reportDetails(from:Long,through:Long,search:String,limit:Int,offset:Int):List<ir.clockapp.engine.insights.HabitReportRow>
    @Query("SELECT COUNT(*) FROM habits") fun count():Int
    @Query("SELECT COUNT(*) FROM habits WHERE archived=:archived") fun count(archived:Boolean):Int
    @Query("SELECT * FROM habits WHERE archived=:archived ORDER BY paused,title,id LIMIT :limit OFFSET :offset") fun page(archived:Boolean,limit:Int,offset:Int):List<HabitEntity>
    @Query("SELECT * FROM habits WHERE archived=0 AND paused=0 ORDER BY title,id LIMIT :limit") fun activePreview(limit:Int):List<HabitEntity>
    @Query("SELECT * FROM habits WHERE id=:id") fun habit(id:String):HabitEntity?
    @Upsert fun save(row:HabitEntity)
    @Query("DELETE FROM habits WHERE id=:id") fun delete(id:String)
    @Query("SELECT COUNT(*) FROM habit_entries WHERE habitId=:id") fun entryCount(id:String):Int
    @Query("SELECT * FROM habit_entries WHERE habitId=:id AND source=:source AND sourceId=:sourceId") fun entry(id:String,source:String,sourceId:String):HabitEntryEntity?
    @Upsert fun putEntry(row:HabitEntryEntity)
    @Query("SELECT day,SUM(amount) AS amount FROM habit_entries WHERE habitId=:id AND day BETWEEN :from AND :through GROUP BY day") fun totals(id:String,from:Long,through:Long):List<HabitDayTotal>
    @Query("SELECT * FROM habit_entries WHERE habitId=:id AND day=:day AND amount>0 ORDER BY source,sourceId LIMIT :limit OFFSET :offset") fun entries(id:String,day:Long,limit:Int,offset:Int):List<HabitEntryEntity>
    @Query("SELECT day FROM habit_rest WHERE habitId=:id AND day BETWEEN :from AND :through") fun rests(id:String,from:Long,through:Long):List<Long>
    @Query("SELECT EXISTS(SELECT 1 FROM habit_rest WHERE habitId=:id AND day=:day)") fun rest(id:String,day:Long):Boolean
    @Upsert fun putRest(row:HabitRestEntity)
    @Query("DELETE FROM habit_rest WHERE habitId=:id AND day=:day") fun removeRest(id:String,day:Long)
}
