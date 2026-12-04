package ir.clockapp.engine.alarm

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AlarmTimesTest {
    private val utc = ZoneId.of("UTC")
    private fun ms(s: String) = Instant.parse(s).toEpochMilli()
    @Test fun oneShotToday() = assertEquals(ms("2026-12-04T06:30:00Z"),
        AlarmTimes.next(AlarmSpec(), ms("2026-12-04T06:29:00Z"), utc))
    @Test fun oneShotTomorrow() = assertEquals(ms("2026-12-05T06:30:00Z"),
        AlarmTimes.next(AlarmSpec(), ms("2026-12-04T06:30:00Z"), utc))
    @Test fun mondayOnly() = assertEquals(ms("2026-12-07T06:30:00Z"),
        AlarmTimes.next(AlarmSpec(days = 1), ms("2026-12-04T06:30:00Z"), utc))
    @Test fun sundayOnly() = assertEquals(ms("2026-12-06T06:30:00Z"),
        AlarmTimes.next(AlarmSpec(days = 64), ms("2026-12-04T06:30:00Z"), utc))
    @Test fun springGapMovesForward() = assertEquals(ms("2026-03-29T01:30:00Z"),
        AlarmTimes.next(AlarmSpec(hour=2, minute=30), ms("2026-03-28T22:00:00Z"), ZoneId.of("Europe/Berlin")))
    @Test fun autumnOverlapDoesNotRingTwice() = assertEquals(ms("2026-10-26T01:30:00Z"),
        AlarmTimes.next(AlarmSpec(hour=2, minute=30), ms("2026-10-25T00:31:00Z"), ZoneId.of("Europe/Berlin")))
    @Test fun graceBoundary() {
        assertFalse(AlarmTimes.isMissed(1000, 1000 + AlarmTimes.GRACE_MS))
        assertTrue(AlarmTimes.isMissed(1000, 1001 + AlarmTimes.GRACE_MS))
    }
}
