package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.planner.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PlannerScheduleTest{
    @Test fun ruleOccurrencesAndDeliveryLedgerSurviveParentUpdate(){
        val c=InstrumentationRegistry.getInstrumentation().targetContext
        val db=Room.inMemoryDatabaseBuilder(c,ClockDatabase::class.java).build()
        try{
            PlannerRepository.importLegacy(db){"[]"}
            val date=LocalDate.of(2027,1,1)
            val task=PlannerTask("t","Task",dueDate=date,createdAt=0)
            val detail=TaskDetails(task,reminders=listOf(TaskReminder("r",ReminderAnchor.DUE,enabled=true)),
                recurrence=RecurrenceRule(EventRepeat.DAILY,2),allDayMinute=480)
            PlannerRepository.saveDetails(db,detail)
            val dao=db.plannerSchedule()
            PlannerRepository.tx(db){
                PlannerRepository.saveOccurrence(db,"t",TaskOccurrenceOverride(date,TaskOccurrenceStatus.COMPLETED,changedAt=1))
                dao.insertDelivery(TaskDeliveryEntity("key","t","r",date.toEpochDay(),100,100,101))
            }
            PlannerRepository.saveDetails(db,detail.copy(task=task.copy(title="Edited",updatedAt=2)))
            assertEquals(2,dao.rule("t")?.interval)
            assertEquals(TaskOccurrenceStatus.COMPLETED,dao.occurrence("t",date.toEpochDay())?.model()?.status)
            val row=dao.delivery("key")!!
            dao.updateDelivery(row.copy(firedAt=null,dueAt=700))
            assertEquals(listOf("key"),dao.snoozed(0,10,0).map{it.key})
            db.planner().deleteTask("t")
            assertNull(dao.rule("t"));assertNull(dao.delivery("key"));assertTrue(dao.occurrences("t").isEmpty())
        }finally{db.close()}
    }
}
