package ir.clockapp.core.database

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PlannerMigrationTest{
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val date=LocalDate.of(2026,12,16)
    private fun db()=Room.inMemoryDatabaseBuilder(context,ClockDatabase::class.java).build()
    @Test fun migrationPreservesExactEventAndDoesNotResurrectDeletedEvent(){
        val db=db()
        try{
            val e=PlannerEvent("legacy","Event",date,540,600,"Private notes",EventCategory.MEETING,
                repeat=EventRepeat.MONTHLY,basis=RepeatCalendar.SOLAR,shortMonth=ShortMonthRule.SKIP,
                until=date.plusYears(1),reminders=setOf(0,15,1440),remindersEnabled=false,
                exceptions=setOf(date.plusMonths(1)))
            val allDay=PlannerEvent("day","All day",date)
            val raw=PlannerCodec.encodeAll(listOf(e,allDay)).toString()
            try{PlannerRepository.importLegacy(db){"not JSON"};fail("Invalid legacy must fail")}catch(_:org.json.JSONException){}
            assertNull(db.migrations().get(PlannerRepository.LEGACY_MIGRATION))
            assertEquals(0,db.planner().eventCount())
            PlannerRepository.importLegacy(db){raw}
            assertEquals(e,db.planner().event(e.id)?.model())
            assertEquals(allDay,db.planner().event(allDay.id)?.model())
            assertEquals(2,db.migrations().get(PlannerRepository.LEGACY_MIGRATION)?.sourceCount)
            db.planner().deleteEvent(e.id)
            PlannerRepository.importLegacy(db){error("Legacy must not be reread")}
            assertNull(db.planner().event(e.id));assertEquals(1,db.planner().eventCount())
        }finally{db.close()}
    }
    @Test fun aggregateUpdateAndListDeletionKeepTaskAndChildren(){
        val db=db()
        try{
            val dao=db.planner()
            PlannerRepository.importLegacy(db){"[]"}
            val list=PlannerList("p","Project",ListKind.PROJECT)
            dao.saveList(PlannerListEntity.from(list))
            val task=PlannerTask("t","Study",listId=list.id,dueDate=date,createdAt=1)
            val detail=TaskDetails(task,List(100){PlannerSubtask("s$it","Step $it",it%2==0)},
                setOf("work","study"),List(20){TaskReminder("r"+it.toString().padStart(2,'0'),ReminderAnchor.DUE,it)})
            PlannerRepository.saveDetails(db,detail)
            assertEquals(detail,PlannerRepository.details(db,task.id))
            // Parent update must not cascade-delete children; list delete moves tasks to inbox.
            dao.saveTask(PlannerTaskEntity.from(task.copy(title="Edited",updatedAt=2)))
            assertEquals(100,dao.subtasks(task.id).size)
            dao.deleteList(list.id)
            assertNull(dao.task(task.id)?.listId)
            assertEquals(20,dao.reminders(task.id).size)
            dao.deleteTask(task.id)
            assertTrue(dao.subtasks(task.id).isEmpty())
            assertTrue(dao.reminders(task.id).isEmpty())
            assertTrue(dao.tags(task.id).isEmpty())
        }finally{db.close()}
    }
    @Test fun occurrenceReplacementRollsBackOnFailure(){
        val db=db()
        try{
            val dao=db.planner()
            val old=PlannerEvent("e","Series",date,repeat=EventRepeat.DAILY)
            PlannerRepository.importLegacy(db){PlannerCodec.encodeAll(listOf(old)).toString()}
            try{
                PlannerRepository.tx(db){
                    PlannerRepository.putEvent(dao,old.copy(exceptions=setOf(date)))
                    error("simulated failure")
                }
                fail("must fail")
            }catch(_:IllegalStateException){}
            assertEquals(old,dao.event(old.id)?.model())
        }finally{db.close()}
    }
    @Test @LargeTest fun oneHundredThousandItemsPagedAndCapacityGuarded(){
        val db=db()
        try{
            PlannerRepository.importLegacy(db){"[]"}
            PlannerRepository.tx(db){
                val statement=db.openHelper.writableDatabase.compileStatement("INSERT INTO planner_tasks(id,title,notes,priority,status,createdAt,updatedAt,dueDay) VALUES (?,?,?,0,'OPEN',0,0,?)")
                try{
                    repeat(PlannerLimits.ITEMS){i->
                        statement.bindString(1,"t"+i.toString().padStart(6,'0'))
                        statement.bindString(2,"Task $i");statement.bindString(3,"")
                        statement.bindLong(4,date.toEpochDay())
                        statement.executeInsert()
                    }
                }finally{statement.close()}
            }
            val dao=db.planner()
            assertEquals(100000,dao.taskCount())
            val first=dao.tasks(null,false,null,false,null,null,50,0)
            val last=dao.tasks(null,false,null,false,null,null,50,99950)
            assertEquals("t000000",first.first().id)
            assertEquals("t099999",last.last().id)
            assertEquals(50,last.size)
            assertThrows(IllegalArgumentException::class.java){
                PlannerRepository.saveDetails(db,TaskDetails(PlannerTask("overflow","Overflow",createdAt=0)))
            }
            assertEquals(100000,dao.taskCount())
        }finally{db.close()}
    }
    @Test fun v2ToV3KeepsEarlierTables(){
        val name="planner-migration-${UUID.randomUUID()}.db"
        val file=context.getDatabasePath(name);file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file,null).use{old->
            old.execSQL("CREATE TABLE alarms (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, label TEXT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, enabled INTEGER NOT NULL, repeatDaysMask INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE timer_presets (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, duration INTEGER NOT NULL, volume INTEGER NOT NULL, vibrate INTEGER NOT NULL)")
            old.execSQL("CREATE INDEX index_timer_presets_name ON timer_presets(name)")
            old.execSQL("CREATE TABLE stopwatch_records (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, recordedAt INTEGER NOT NULL, duration INTEGER NOT NULL, lapsJson TEXT NOT NULL)")
            old.execSQL("CREATE INDEX index_stopwatch_records_recordedAt ON stopwatch_records(recordedAt)")
            old.execSQL("CREATE TABLE data_migrations (name TEXT NOT NULL PRIMARY KEY, sourceCount INTEGER NOT NULL)")
            old.execSQL("INSERT INTO timer_presets VALUES ('p','Study',60000,80,0)")
            old.execSQL("INSERT INTO stopwatch_records VALUES ('r','Session',123,456,'[]')")
            old.execSQL("INSERT INTO data_migrations VALUES ('time_tool_library_v1',2)")
            old.version=2
        }
        try{
            val db=Room.databaseBuilder(context,ClockDatabase::class.java,name).addMigrations(ClockDatabase.MIGRATION_1_2,ClockDatabase.MIGRATION_2_3,ClockDatabase.MIGRATION_3_4,ClockDatabase.MIGRATION_4_5,ClockDatabase.MIGRATION_5_6,ClockDatabase.MIGRATION_6_7,ClockDatabase.MIGRATION_7_8).build()
            try{
                assertEquals("p",db.timeTools().presets(50,0).single().id)
                assertEquals("r",db.timeTools().records(50,0).single().id)
                assertEquals(2,db.migrations().get("time_tool_library_v1")?.sourceCount)
                assertEquals(0,db.planner().taskCount())
                assertEquals(0,db.planner().eventCount())
            }finally{db.close()}
        }finally{context.deleteDatabase(name)}
    }
}
