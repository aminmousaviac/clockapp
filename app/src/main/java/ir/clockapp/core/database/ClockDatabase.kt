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
@Database(entities = [AlarmEntity::class, TimerPresetEntity::class, StopwatchRecordEntity::class, DataMigrationEntity::class,
    PlannerEventEntity::class, PlannerListEntity::class, PlannerTaskEntity::class, PlannerSubtaskEntity::class,
    PlannerTagEntity::class, PlannerTaskReminderEntity::class, TaskRuleEntity::class, TaskOccurrenceEntity::class, TaskDeliveryEntity::class, HabitEntity::class, HabitEntryEntity::class, HabitRestEntity::class, FocusPresetEntity::class, FocusActiveEntity::class, FocusHistoryEntity::class, ActivityEventEntity::class, XpLedgerEntity::class, ActivityPreferencesEntity::class, MissionDefinitionEntity::class, MissionPeriodEntity::class, MissionRestEntity::class],
    version = 8, exportSchema = true)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarms(): AlarmDao
    abstract fun timeTools(): TimeToolDao
    abstract fun migrations(): DataMigrationDao
    abstract fun planner(): PlannerDao
    abstract fun plannerSchedule(): PlannerScheduleDao
    abstract fun habits(): HabitDao
    abstract fun focus(): FocusDao
    abstract fun activity(): ActivityDao
    abstract fun missions(): MissionDao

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
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_events (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, day INTEGER NOT NULL, startMinute INTEGER, endMinute INTEGER, notes TEXT NOT NULL, category TEXT NOT NULL, color INTEGER NOT NULL, repeat TEXT NOT NULL, basis TEXT NOT NULL, shortMonth TEXT NOT NULL, untilDay INTEGER, remindersJson TEXT NOT NULL, remindersEnabled INTEGER NOT NULL, exceptionsJson TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_events_day ON planner_events (day)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_events_repeat_untilDay ON planner_events (repeat,untilDay)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_lists (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, kind TEXT NOT NULL, color INTEGER NOT NULL, archivedAt INTEGER)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_lists_archivedAt_title ON planner_lists (archivedAt,title)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_tasks (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, notes TEXT NOT NULL, listId TEXT, startDay INTEGER, startMinute INTEGER, dueDay INTEGER, dueMinute INTEGER, priority INTEGER NOT NULL, status TEXT NOT NULL, estimateMinutes INTEGER, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, completedAt INTEGER, archivedAt INTEGER, FOREIGN KEY(listId) REFERENCES planner_lists(id) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_tasks_listId ON planner_tasks (listId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_tasks_archivedAt_status_dueDay ON planner_tasks (archivedAt,status,dueDay)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_tasks_startDay ON planner_tasks (startDay)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_subtasks (taskId TEXT NOT NULL, id TEXT NOT NULL, title TEXT NOT NULL, done INTEGER NOT NULL, position INTEGER NOT NULL, PRIMARY KEY(taskId,id), FOREIGN KEY(taskId) REFERENCES planner_tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_subtasks_taskId_position ON planner_subtasks (taskId,position)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_tags (taskId TEXT NOT NULL, label TEXT NOT NULL, PRIMARY KEY(taskId,label), FOREIGN KEY(taskId) REFERENCES planner_tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_tags_label ON planner_tags (label)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_task_reminders (taskId TEXT NOT NULL, id TEXT NOT NULL, anchor TEXT NOT NULL, leadMinutes INTEGER NOT NULL, mode TEXT NOT NULL, enabled INTEGER NOT NULL, PRIMARY KEY(taskId,id), FOREIGN KEY(taskId) REFERENCES planner_tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_task_reminders_enabled ON planner_task_reminders (enabled)")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE planner_events ADD COLUMN interval INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE planner_events ADD COLUMN weekdaysMask INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE planner_events ADD COLUMN nthWeekday INTEGER")
                db.execSQL("ALTER TABLE planner_events ADD COLUMN allDayMinute INTEGER NOT NULL DEFAULT 540")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_task_rules (taskId TEXT NOT NULL PRIMARY KEY, repeat TEXT NOT NULL, interval INTEGER NOT NULL, weekdaysMask INTEGER NOT NULL, nthWeekday INTEGER, basis TEXT NOT NULL, shortMonth TEXT NOT NULL, untilDay INTEGER, allDayMinute INTEGER NOT NULL, FOREIGN KEY(taskId) REFERENCES planner_tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_occurrences (taskId TEXT NOT NULL, day INTEGER NOT NULL, status TEXT NOT NULL, movedDay INTEGER, changedAt INTEGER NOT NULL, PRIMARY KEY(taskId,day), FOREIGN KEY(taskId) REFERENCES planner_tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_occurrences_taskId_movedDay ON planner_occurrences(taskId,movedDay)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planner_deliveries (`key` TEXT NOT NULL PRIMARY KEY, taskId TEXT NOT NULL, reminderId TEXT NOT NULL, occurrenceDay INTEGER NOT NULL, originalAt INTEGER NOT NULL, dueAt INTEGER NOT NULL, firedAt INTEGER, actioned INTEGER NOT NULL, FOREIGN KEY(taskId) REFERENCES planner_tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_deliveries_taskId ON planner_deliveries(taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planner_deliveries_firedAt_actioned_dueAt ON planner_deliveries(firedAt,actioned,dueAt)")
            }
        }
        val MIGRATION_4_5 = object : Migration(4,5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS habits (id TEXT NOT NULL PRIMARY KEY,title TEXT NOT NULL,unit TEXT NOT NULL,target INTEGER NOT NULL,period TEXT NOT NULL,weekdays INTEGER NOT NULL,startDay INTEGER NOT NULL,solarMonth INTEGER NOT NULL,paused INTEGER NOT NULL,archived INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habits_archived_paused_title ON habits(archived,paused,title)")
                db.execSQL("CREATE TABLE IF NOT EXISTS habit_entries (habitId TEXT NOT NULL,source TEXT NOT NULL,sourceId TEXT NOT NULL,day INTEGER NOT NULL,amount INTEGER NOT NULL,PRIMARY KEY(habitId,source,sourceId),FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_entries_habitId_day ON habit_entries(habitId,day)")
                db.execSQL("CREATE TABLE IF NOT EXISTS habit_rest (habitId TEXT NOT NULL,day INTEGER NOT NULL,PRIMARY KEY(habitId,day),FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
            }
        }
        val MIGRATION_5_6 = object : Migration(5,6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS focus_presets (id TEXT NOT NULL PRIMARY KEY,title TEXT NOT NULL,payload TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS focus_active (slot INTEGER NOT NULL PRIMARY KEY,payload TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS focus_history (id TEXT NOT NULL PRIMARY KEY,title TEXT NOT NULL,startedAt INTEGER NOT NULL,finishedAt INTEGER NOT NULL,focusMs INTEGER NOT NULL,restMs INTEGER NOT NULL,status TEXT NOT NULL,taskId TEXT,projectId TEXT,habitId TEXT,payload TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_history_finishedAt ON focus_history(finishedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_history_taskId ON focus_history(taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_history_projectId ON focus_history(projectId)")
            }
        }
        val MIGRATION_6_7 = object : Migration(6,7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS activity_events (id TEXT NOT NULL PRIMARY KEY,kind TEXT NOT NULL,sourceId TEXT NOT NULL,occurrenceId TEXT NOT NULL,at INTEGER NOT NULL,day INTEGER NOT NULL,value INTEGER NOT NULL,onTime INTEGER NOT NULL,active INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_events_kind_sourceId ON activity_events(kind,sourceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_events_day_kind ON activity_events(day,kind)")
                db.execSQL("CREATE TABLE IF NOT EXISTS xp_ledger (eventId TEXT NOT NULL PRIMARY KEY,catalogVersion INTEGER NOT NULL,points INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS activity_preferences (slot INTEGER NOT NULL PRIMARY KEY,enabled INTEGER NOT NULL,notifications INTEGER NOT NULL,enabledSince INTEGER NOT NULL)")
            }
        }
        val MIGRATION_7_8 = object : Migration(7,8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS mission_definitions (metric TEXT NOT NULL PRIMARY KEY,cycle TEXT NOT NULL,target INTEGER NOT NULL,weekdays INTEGER NOT NULL,solarMonth INTEGER NOT NULL,enabled INTEGER NOT NULL,sourceId TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS mission_periods (id TEXT NOT NULL PRIMARY KEY,metric TEXT NOT NULL,cycle TEXT NOT NULL,target INTEGER NOT NULL,weekdays INTEGER NOT NULL,solarMonth INTEGER NOT NULL,sourceId TEXT,catalogVersion INTEGER NOT NULL,zoneId TEXT NOT NULL,firstDay INTEGER NOT NULL,lastDay INTEGER NOT NULL,startAt INTEGER NOT NULL,endAt INTEGER NOT NULL,acceptedAt INTEGER NOT NULL,decision TEXT NOT NULL,declinedAt INTEGER)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_mission_periods_metric_startAt ON mission_periods(metric,startAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mission_periods_endAt ON mission_periods(endAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS mission_rest (periodId TEXT NOT NULL,day INTEGER NOT NULL,PRIMARY KEY(periodId,day),FOREIGN KEY(periodId) REFERENCES mission_periods(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_events_kind_at ON activity_events(kind,at)")
            }
        }
        fun create(context: Context): ClockDatabase =
            Room.databaseBuilder(context.applicationContext, ClockDatabase::class.java, "clock.db")
                .addMigrations(MIGRATION_1_2,MIGRATION_2_3,MIGRATION_3_4,MIGRATION_4_5,MIGRATION_5_6,MIGRATION_6_7,MIGRATION_7_8)
                .build()
    }
}
