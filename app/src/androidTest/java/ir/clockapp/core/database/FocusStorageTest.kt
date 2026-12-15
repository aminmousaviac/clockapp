package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.focus.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FocusStorageTest{
    @Test fun activeAndHistoryCommitTogetherAndDuplicateCannotOverwrite(){
        val c=InstrumentationRegistry.getInstrumentation().targetContext
        val db=Room.inMemoryDatabaseBuilder(c,ClockDatabase::class.java).build()
        try{
            val dao=db.focus()
            val initial=FocusPolicy.start("s","Study",FocusPresets.deep(45),FocusLink(taskId="task"),FocusClock(0,1000,1,"p"))
            FocusRepository.tx(db){FocusRepository.persist(dao,initial)}
            assertEquals(initial,dao.active()?.model())
            val ended=FocusPolicy.finish(initial,FocusClock(1000,2000,1,"p"))
            FocusRepository.tx(db){FocusRepository.persist(dao,ended)}
            assertNull(dao.active());assertEquals(ended,dao.history("s")?.model())
            assertEquals(1,dao.historyCount())
            assertThrows(Exception::class.java){FocusRepository.tx(db){FocusRepository.persist(dao,ended)}}
            assertEquals(1,dao.historyCount())
        }finally{db.close()}
    }
}
