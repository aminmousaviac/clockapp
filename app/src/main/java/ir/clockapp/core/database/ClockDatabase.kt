package ir.clockapp.core.database

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

/** Credential-protected library only. AlarmEngine's device-protected journal remains authoritative. */
@Database(entities = [AlarmEntity::class, TimerPresetEntity::class, StopwatchRecordEntity::class, DataMigrationEntity::class],
    version = 2, exportSchema = true)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarms(): AlarmDao
    abstract fun timeTools(): TimeToolDao
    abstract fun migrations(): DataMigrationDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS timer_presets (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, duration INTEGER NOT NULL, volume INTEGER NOT NULL, vibrate INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_timer_presets_name ON timer_presets (name)")
                db.execSQL("CREATE TABLE IF NOT EXISTS stopwatch_records (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, recordedAt INTEGER NOT NULL, duration INTEGER NOT NULL, lapsJson TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stopwatch_records_recordedAt ON stopwatch_records (recordedAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS data_migrations (name TEXT NOT NULL PRIMARY KEY, sourceCount INTEGER NOT NULL)")
            }
        }
        fun create(context: Context): ClockDatabase =
            Room.databaseBuilder(context.applicationContext, ClockDatabase::class.java, "clock.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
