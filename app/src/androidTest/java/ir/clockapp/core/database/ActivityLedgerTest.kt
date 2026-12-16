package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.planner.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ActivityLedgerTest{
    private val day=LocalDate.of(2026,12,16)
    private fun event(kind:ActivityKind=ActivityKind.TASK,id:String="a")=ActivityEvent(kind,id,"single",1000,day)
    @Test fun optInReplayRevokeAndRestoreAreIdempotent(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            val dao=db.activity();val e=event()
            PlannerRepository.tx(db){ActivityRepository.record(db,e)}
            assertNull(dao.event(e.id))
            dao.savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=900))
            PlannerRepository.tx(db){repeat(10){ActivityRepository.record(db,e)}}
            assertEquals(1L,dao.count());assertEquals(5,dao.ledger(e.id)?.points)
            PlannerRepository.tx(db){ActivityRepository.revoke(db,ActivityKind.TASK,"a","single")}
            assertEquals(0L,dao.activeCount());assertTrue(dao.buckets().isEmpty())
            PlannerRepository.tx(db){ActivityRepository.record(db,e.copy(at=2000,day=day.plusDays(1)))}
            assertEquals(1L,dao.activeCount());assertEquals(day.toEpochDay(),dao.event(e.id)?.day)
            assertEquals(5L,dao.buckets().single().points)
            dao.savePreferences(ActivityPreferencesEntity(enabled=false,notifications=false,enabledSince=900))
            PlannerRepository.tx(db){ActivityRepository.revokeSource(db,ActivityKind.TASK,"a");ActivityRepository.record(db,event(id="b"))}
            assertEquals(0L,dao.activeCount());assertEquals(1L,dao.count())
        }finally{db.close()}
    }
    @Test fun achievementsUseOnlyActiveLedgerAndFrozenDay(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            val dao=db.activity()
            dao.savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=0))
            PlannerRepository.tx(db){
                repeat(5){i->ActivityRepository.record(db,event(id="task-$i"))}
                ActivityRepository.record(db,event(ActivityKind.WAKE,"wake").copy(onTime=true))
                ActivityRepository.record(db,event(ActivityKind.FOCUS,"focus").copy(value=1_500_000L))
            }
            val first=AchievementCatalog.snapshot(dao.achievementDays(),day)
            assertEquals(40L,first.level.xp)
            assertTrue(first.medals.first{it.metric==AchievementMetric.TASKS}.reached)
            assertTrue(first.medals.first{it.metric==AchievementMetric.WAKE_DAYS}.reached)
            assertTrue(first.medals.first{it.metric==AchievementMetric.FOCUS_MINUTES}.reached)
            PlannerRepository.tx(db){ActivityRepository.revoke(db,ActivityKind.TASK,"task-0","single")}
            assertFalse(AchievementCatalog.snapshot(dao.achievementDays(),day).medals.first{it.metric==AchievementMetric.TASKS}.reached)
            PlannerRepository.tx(db){repeat(2){ActivityRepository.record(db,event(id="task-0").copy(day=day.plusDays(1),at=2000))}}
            assertEquals(5L,dao.achievementDays().first{it.kind==ActivityKind.TASK.name}.events)
            assertEquals(40L,AchievementCatalog.snapshot(dao.achievementDays(),day).level.xp)
        }finally{db.close()}
    }
    @Test fun sourceAndLedgerRollBackTogether(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            val e=event();db.activity().savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=0))
            try{
                PlannerRepository.tx(db){ActivityRepository.record(db,e);error("simulated source failure")}
                fail("transaction should fail")
            }catch(_:IllegalStateException){}
            assertNull(db.activity().event(e.id));assertNull(db.activity().ledger(e.id))
        }finally{db.close()}
    }
    @Test fun legacyCompletedTaskDoesNotCreateRewardButActualTransitionDoes(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            db.activity().savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=0))
            val open=PlannerTask("t","Task",createdAt=1)
            val done=open.copy(status=TaskStatus.COMPLETED,updatedAt=1000,completedAt=1000)
            PlannerRepository.saveDetails(db,TaskDetails(done))
            assertEquals(0L,db.activity().count())
            PlannerRepository.saveDetails(db,TaskDetails(open.copy(updatedAt=1001)))
            PlannerRepository.saveDetails(db,TaskDetails(done.copy(updatedAt=2000,completedAt=2000)))
            assertEquals(1L,db.activity().activeCount())
            PlannerRepository.saveDetails(db,TaskDetails(open.copy(updatedAt=3000)))
            assertEquals(0L,db.activity().activeCount())
        }finally{db.close()}
    }

    @Test fun replayDoesNotSignalNewRewardButReactivationDoes(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            val e=event()
            assertFalse(PlannerRepository.tx(db){ActivityRepository.record(db,e)})
            db.activity().savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=0))
            assertTrue(PlannerRepository.tx(db){ActivityRepository.record(db,e)})
            assertFalse(PlannerRepository.tx(db){ActivityRepository.record(db,e)})
            PlannerRepository.tx(db){ActivityRepository.revoke(db,ActivityKind.TASK,"a","single")}
            assertTrue(PlannerRepository.tx(db){ActivityRepository.record(db,e)})
            assertEquals(1L,db.activity().count())
        }finally{db.close()}
    }
}
