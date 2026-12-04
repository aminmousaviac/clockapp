package ir.clockapp.core.model

import org.junit.Assert.*
import org.junit.Test

class AlarmTimeTest {
    @Test fun allMinutesRoundTrip() {
        for (minute in 0..1439) assertEquals(minute, AlarmTime.fromMinuteOfDay(minute).minuteOfDay)
    }
    @Test(expected = IllegalArgumentException::class) fun rejectInvalidHour() { AlarmTime(24, 0) }
    @Test(expected = IllegalArgumentException::class) fun rejectInvalidMinute() { AlarmTime(6, 60) }
    @Test(expected = IllegalArgumentException::class) fun rejectInvalidMinuteOfDay() { AlarmTime.fromMinuteOfDay(-1) }
}
