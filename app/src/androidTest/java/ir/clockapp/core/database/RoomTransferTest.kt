package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.backup.*
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.focus.*
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.tools.*
import ir.clockapp.core.navigation.HomePreferences
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RoomTransferTest{
    private fun db()=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
    private val date=LocalDate.of(2026,12,16)
    private fun seed(db:ClockDatabase){
        db.planner().saveList(PlannerListEntity.from(PlannerList("p","Project",ListKind.PROJECT)))
        db.planner().saveTask(PlannerTaskEntity.from(PlannerTask("t","Task",listId="p",dueDate=date,createdAt=1)))
        db.planner().insertReminders(listOf(PlannerTaskReminderEntity("t","r","DUE",0,"NOTIFICATION",true)))
        db.habits().save(HabitEntity.from(Habit("h","Habit",HabitUnit.COUNT,1,start=date)))
        db.habits().putEntry(HabitEntryEntity.from(HabitEntry("h",HabitSource.MANUAL,"manual",date,1)))
        val p=FocusPresets.flow("custom","Flow").copy(sound=FocusSound("content://source/sound"))
        db.focus().savePreset(FocusPresetEntity.from(p))
        val session=FocusPolicy.finish(FocusPolicy.start("f","Flow",p,FocusLink("t","p","h"),FocusClock(0,100,1,"boot")),FocusClock(60000,60100,1,"boot"))
        db.focus().insertHistory(FocusHistoryEntity.from(session))
        val event=ActivityEvent(ActivityKind.FOCUS,"f","session",60100,date,60000)
        db.activity().putEvent(ActivityEventEntity.from(event))
        db.activity().putLedger(XpLedgerEntity(event.id,ActivityCatalog.VERSION,ActivityCatalog.points(event)))
        db.activity().savePreferences(ActivityPreferencesEntity(enabled=true,notifications=true,enabledSince=1))
        db.timeTools().savePreset(TimerPresetEntity.from(TimerPreset("timer","Tea",60000)))
    }
    @Test fun roundTripPreservesLinksAndDisablesImportedActions(){
        val source=db();val target=db()
        try{
            seed(source);val data=RoomTransfer.snapshot(source);RoomTransfer.validate(data)
            val bytes=TransferPackageCodec.encode(TransferPackage(null,data,extras=PortableExtras(listOf(EventCountdown("c","Exam",date,0)),BedtimeConfig(true,1350),HomePreferences())))
            val decoded=requireNotNull(TransferPackageCodec.decode(bytes).library)
            val result=RoomTransfer.restore(target,decoded,LibrarySection.entries.toSet())
            assertTrue(result.inserted>0)
            assertEquals("p",target.planner().task("t")?.listId)
            assertFalse(target.planner().reminders("t").single().enabled)
            assertEquals("h",target.focus().history("f")?.model()?.link?.habitId)
            assertNull(target.focus().preset("custom")?.model()?.sound?.uri)
            assertFalse(requireNotNull(target.activity().preferences()).notifications)
            assertEquals(1L,target.activity().count())
            val repeated=RoomTransfer.restore(target,decoded,LibrarySection.entries.toSet())
            assertEquals(0,repeated.inserted);assertEquals(result.inserted,repeated.unchanged)
        }finally{source.close();target.close()}
    }
    @Test fun collisionRollsBackAllSelectedTables(){
        val source=db();val target=db()
        try{
            seed(source)
            target.planner().saveTask(PlannerTaskEntity.from(PlannerTask("t","Local task",createdAt=1)))
            val data=RoomTransfer.snapshot(source)
            assertTrue(runCatching{RoomTransfer.restore(target,data,LibrarySection.entries.toSet())}.exceptionOrNull() is LibraryConflict)
            assertEquals("Local task",target.planner().task("t")?.title)
            assertEquals(0,target.planner().listCount())
            assertEquals(0,target.focus().historyCount())
        }finally{source.close();target.close()}
    }
    @Test fun selectedSectionsAndTamperedLedger(){
        val source=db();val target=db()
        try{
            seed(source)
            val partial=RoomTransfer.snapshot(source,setOf(LibrarySection.TIME_TOOLS))
            RoomTransfer.restore(target,partial,setOf(LibrarySection.TIME_TOOLS))
            assertEquals(1,target.timeTools().presetCount());assertEquals(0,target.planner().taskCount())
            val full=RoomTransfer.snapshot(source)
            full.getJSONArray("xp_ledger").getJSONArray(0).put(2,12)
            assertTrue(runCatching{RoomTransfer.validate(full)}.isFailure)
        }finally{source.close();target.close()}
    }
}
