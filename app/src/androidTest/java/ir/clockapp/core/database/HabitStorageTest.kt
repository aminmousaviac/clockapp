package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.PlannerRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class HabitStorageTest{
    @Test fun contributionsAreIdempotentAndRestPreservesRawHistory(){
        val c=InstrumentationRegistry.getInstrumentation().targetContext
        val db=Room.inMemoryDatabaseBuilder(c,ClockDatabase::class.java).build()
        try{
            val d=LocalDate.of(2026,12,12)
            val h=Habit("h","Read",HabitUnit.TIME,1800,start=d)
            val dao=db.habits()
            PlannerRepository.tx(db){
                dao.save(HabitEntity.from(h))
                val e=HabitEntry(h.id,HabitSource.FOCUS,"session",d,600)
                HabitRepository.record(dao,h,e,d)
                HabitRepository.record(dao,h,e,d)
                HabitRepository.record(dao,h,e.copy(amount=900),d)
                HabitRepository.record(dao,h,HabitEntry(h.id,HabitSource.MANUAL,d.toString(),d,120),d)
            }
            assertEquals(2,dao.entryCount(h.id))
            assertEquals(1020L,HabitRepository.summary(dao,h,d).progress.recorded)
            dao.putRest(HabitRestEntity(h.id,d.toEpochDay()))
            val rested=HabitRepository.summary(dao,h,d)
            assertEquals(0L,rested.progress.recorded);assertEquals(1020L,rested.today.amount)
            dao.removeRest(h.id,d.toEpochDay())
            dao.save(HabitEntity.from(h.copy(archived=true)))
            assertEquals(2,dao.entryCount(h.id))
            dao.delete(h.id)
            assertEquals(0,dao.entryCount(h.id))
            assertFalse(dao.rest(h.id,d.toEpochDay()))
        }finally{db.close()}
    }
}
