package ir.clockapp.engine.tools
import org.junit.Assert.*
import org.junit.Test
class TimerMathTest{
    @Test fun duration(){assertEquals(3_723_000L,TimerMath.millis(1,2,3));assertEquals(359_999_000L,TimerMath.millis(99,59,59))}
    @Test fun countdown(){assertEquals(500L,TimerMath.remaining(1500,1000));assertEquals(0L,TimerMath.remaining(1000,1500))}
    @Test fun format(){assertEquals("00:00:01",TimerMath.format(1));assertEquals("01:02:03.45",TimerMath.format(3723456,true))}
    @Test fun stopwatch(){val s=StopwatchState(1000,2000,true);assertEquals(2500L,s.elapsed(3500));assertEquals(1000L,s.copy(running=false).elapsed(3500))}
    @Test(expected=IllegalArgumentException::class)fun invalid(){TimerMath.millis(1,60,0)}
}
