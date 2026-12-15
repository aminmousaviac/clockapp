package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.insights.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OverviewQueriesTest{
    @Test fun sourcesAreIndependentOfRewardsAndHonorBoundaries(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            fun task(id:String,stamp:Long)=PlannerTaskEntity(id,id,"",null,null,null,null,null,0,"COMPLETED",null,1,stamp,stamp,null)
            db.planner().saveTask(task("single",100))
            db.planner().saveTask(task("repeat",100))
            db.planner().saveTask(task("outside",200))
            db.plannerSchedule().saveRule(TaskRuleEntity("repeat","DAILY",1,127,null,"GREGORIAN","CLAMP",null,540))
            db.plannerSchedule().saveOccurrence(TaskOccurrenceEntity("repeat",1,"COMPLETED",null,150))
            assertEquals(1L,db.planner().reportSingleCompletions(100,200))
            assertEquals(1L,db.plannerSchedule().reportRecurringCompletions(100,200))
            assertEquals(2,db.planner().reportDetails(100,200,"",31,0).size)
            assertEquals(1,db.planner().reportDetails(100,200,"repeat",31,0).size)
            db.focus().insertHistory(FocusHistoryEntity("f1","Focus",1,100,60000,30000,"COMPLETED",null,null,null,"{}"))
            db.focus().insertHistory(FocusHistoryEntity("f2","Focus",1,199,90000,0,"ABANDONED",null,null,null,"{}"))
            db.focus().insertHistory(FocusHistoryEntity("f3","Focus",1,200,100000,0,"COMPLETED",null,null,null,"{}"))
            assertEquals(FocusTotals(2,1,150000,30000),db.focus().reportTotals(100,200))
            assertEquals(2,db.focus().reportDetails(100,200,"Focus",31,0).size)
            db.habits().save(HabitEntity("h","Habit","COUNT",1,"DAY",127,1,true,false,false))
            db.habits().putEntry(HabitEntryEntity("h","MANUAL","one",1,1))
            db.habits().putEntry(HabitEntryEntity("h","TASK","two",1,1))
            db.habits().putEntry(HabitEntryEntity("h","MANUAL","three",2,3))
            db.habits().putRest(HabitRestEntity("h",2))
            assertEquals(HabitTotals(1,1),db.habits().reportTotals(1,2))
            assertEquals(2L,db.habits().reportDetails(1,2,"Habit",31,0).single().amount)
            assertNull(db.activity().preferences())
        }finally{db.close()}
    }
}
