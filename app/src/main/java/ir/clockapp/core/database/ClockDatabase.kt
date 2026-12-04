package ir.clockapp.core.database

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = false,
    val repeatDaysMask: Int = 0
)
@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour, minute, id")
    fun observeAll(): Flow<List<AlarmEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(alarm: AlarmEntity): Long
    @Update suspend fun update(alarm: AlarmEntity)
    @Delete suspend fun delete(alarm: AlarmEntity)
}
@Database(entities = [AlarmEntity::class], version = 1, exportSchema = true)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarms(): AlarmDao
    companion object {
        fun create(context: Context): ClockDatabase =
            Room.databaseBuilder(context.applicationContext, ClockDatabase::class.java, "clock.db").build()
    }
}
