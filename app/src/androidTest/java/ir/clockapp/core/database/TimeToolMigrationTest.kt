package ir.clockapp.core.database

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.tools.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class TimeToolMigrationTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun upgradeV1KeepsAlarmTableAndRows() {
        val name="migration-${UUID.randomUUID()}.db"
        val file=context.getDatabasePath(name);file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file,null).use{old->
            old.execSQL("CREATE TABLE alarms (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, label TEXT NOT NULL, hour INTEGER NOT NULL, minute INTEGER NOT NULL, enabled INTEGER NOT NULL, repeatDaysMask INTEGER NOT NULL)")
            old.execSQL("INSERT INTO alarms (id,label,hour,minute,enabled,repeatDaysMask) VALUES (9,'Old',6,30,1,31)")
            old.version=1
        }
        try {
            val db=Room.databaseBuilder(context,ClockDatabase::class.java,name).addMigrations(ClockDatabase.MIGRATION_1_2,ClockDatabase.MIGRATION_2_3,ClockDatabase.MIGRATION_3_4,ClockDatabase.MIGRATION_4_5,ClockDatabase.MIGRATION_5_6,ClockDatabase.MIGRATION_6_7,ClockDatabase.MIGRATION_7_8).build()
            try{
                assertEquals(AlarmEntity(9,"Old",6,30,true,31),runBlocking{db.alarms().observeAll().first().single()})
                assertEquals(0,db.timeTools().presetCount())
                assertEquals(0,db.timeTools().recordCount())
                assertNull(db.migrations().get(TimeToolLibrary.LEGACY_MIGRATION))
            }finally{db.close()}
        }finally{context.deleteDatabase(name)}
    }

    @Test fun importIsAtomicRetryableAndDoesNotResurrectDeletedRows(){
        val db=Room.inMemoryDatabaseBuilder(context,ClockDatabase::class.java).build()
        try{
            val p=TimerPreset("p","Study",60000,80,false)
            val r=StopwatchRecord("r","Session",1234,10000,listOf(1000L,3000L))
            val pRaw=TimeToolCodec.presets(listOf(p)).toString()
            val rRaw=TimeToolCodec.records(listOf(r)).toString()
            try{TimeToolLibrary.importLegacy(db,{pRaw},{"invalid"});fail("Invalid data must not import")}
            catch(_:org.json.JSONException){}
            assertEquals(0,db.timeTools().presetCount())
            assertEquals(0,db.timeTools().recordCount())
            assertNull(db.migrations().get(TimeToolLibrary.LEGACY_MIGRATION))
            TimeToolLibrary.importLegacy(db,{pRaw},{rRaw})
            assertEquals(p,db.timeTools().presets(50,0).single().model())
            assertEquals(r,db.timeTools().records(50,0).single().model())
            assertEquals(2,db.migrations().get(TimeToolLibrary.LEGACY_MIGRATION)?.sourceCount)
            db.timeTools().deleteRecord(r.id)
            TimeToolLibrary.importLegacy(db,{error("Must not reread legacy")},{error("Must not reread legacy")})
            assertEquals(0,db.timeTools().recordCount())
            assertEquals(1,db.timeTools().presetCount())
        }finally{db.close()}
    }

    @Test fun indexedPaginationKeepsStableRows(){
        val db=Room.inMemoryDatabaseBuilder(context,ClockDatabase::class.java).build()
        try{
            val rows=List(125){StopwatchRecordEntity.from(StopwatchRecord("r$it","Session",it+1L,1000,emptyList()))}
            db.timeTools().insertRecords(rows)
            val first=db.timeTools().records(50,0)
            val second=db.timeTools().records(50,50)
            val third=db.timeTools().records(50,100)
            assertEquals(125,db.timeTools().recordCount())
            assertEquals(125,(first+second+third).map{it.id}.distinct().size)
            assertEquals(125L,first.first().recordedAt)
            assertEquals(1L,third.last().recordedAt)
        }finally{db.close()}
    }
}
