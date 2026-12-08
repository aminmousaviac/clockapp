package ir.clockapp.feature.challenges
import ir.clockapp.core.model.AlarmBehaviorPreferences
import ir.clockapp.engine.challenge.ChallengeKind
import org.junit.Assert.*
import org.junit.Test
class MathAlternativePolicyTest{
    @Test fun optInOnly(){
        assertFalse(AlarmBehaviorPreferences.decode().mathAlternativeEnabled)
        assertTrue(AlarmBehaviorPreferences.decode(mathAlternative=true).mathAlternativeEnabled)
        ChallengeKind.entries.forEach{kind->
            assertFalse(mathAlternativeAllowed(false,kind))
            assertEquals(kind==ChallengeKind.STEPS||kind==ChallengeKind.QR,mathAlternativeAllowed(true,kind))
        }
    }
}
