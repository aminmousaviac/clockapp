package ir.clockapp.engine.challenge

import org.junit.Assert.*
import org.junit.Test

class ChallengeProgressTest {
    @Test fun registrationBaselineDoesNotEraseOrAddSteps(){
        var count=8
        count=StepProgress.counter(count,30,null,1000f)
        assertEquals(8,count)
        count=StepProgress.counter(count,30,1000f,1003f)
        assertEquals(11,count)
        count=StepProgress.counter(count,30,null,1100f)
        assertEquals(11,count)
        assertEquals(14,StepProgress.counter(count,30,1100f,1103f))
    }
    @Test fun resetInvalidAndCap(){
        assertEquals(8,StepProgress.counter(8,10,100f,2f))
        assertEquals(8,StepProgress.counter(8,10,100f,Float.NaN))
        assertEquals(10,StepProgress.counter(8,10,100f,1000f))
        assertEquals(10,StepProgress.detector(10,10))
        assertEquals(9,StepProgress.detector(8,10))
    }
    @Test fun memoryDeadlineDoesNotRestartOnRecreation(){
        assertEquals(3000L,MemoryReveal.remaining(6000,3000,6000))
        assertEquals(0L,MemoryReveal.remaining(6000,7000,6000))
        assertEquals(6000L,MemoryReveal.remaining(60000,0,6000))
    }
}
