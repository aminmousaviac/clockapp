package ir.clockapp.engine.smartwake
import org.junit.Assert.*
import org.junit.Test
import ir.clockapp.engine.alarm.AlarmSpec
import java.time.LocalDate
class SkipPolicyTest{
    @Test fun sharedAllowance(){assertTrue(SkipPolicy.allowed(3,2,true,true,false));assertFalse(SkipPolicy.allowed(3,3,true,true,false))}
    @Test fun lastAndCheck(){assertFalse(SkipPolicy.allowed(3,0,false,true,false));assertFalse(SkipPolicy.allowed(3,0,true,false,true));assertTrue(SkipPolicy.allowed(3,0,false,false,false))}
    @Test fun onceOnly(){val date=LocalDate.of(2026,12,5);val p=WakeProfile("id","Once",alarm=AlarmSpec(days=0),groupId=null,onceDate=date,generation="a");assertNotNull(p.target(date));assertNull(p.target(date.plusDays(1)));assertNotEquals(p.session(date),p.copy(generation="b").session(date))}
}
