package ir.clockapp.engine.challenge

import org.junit.Assert.*
import org.junit.Test

class QuickChallengeTest{
    @Test fun explicitChoiceRetainsPerKindSettingsButDetachesSnapshot(){
        val old=ChallengeConfig(kinds=listOf(ChallengeKind.MATH,ChallengeKind.STEPS),mode=ChallengeMode.COMBINED,
            difficultyByKind=mapOf(ChallengeKind.MATH to 4),roundsByKind=mapOf(ChallengeKind.STEPS to 3),
            steps=65,sourcePlaylistId="set")
        val chosen=QuickChallenge.select(old,ChallengeKind.STEPS)
        assertEquals(old.copy(kinds=listOf(ChallengeKind.STEPS),mode=ChallengeMode.SINGLE,sourcePlaylistId=null),chosen)
        assertEquals(3,chosen.taskCount)
        assertEquals(65,chosen.steps)
        assertEquals(2,old.kinds.size)
    }
    @Test fun qrRequiresConfiguredActiveCodes(){
        val chosen=QuickChallenge.select(ChallengeConfig(),ChallengeKind.QR)
        assertTrue(QuickChallenge.needsSetup(chosen,emptySet()))
        val set=chosen.copy(qrIds=listOf("a","b"),qrMode=QrMode.COUNT,qrCount=2)
        assertTrue(QuickChallenge.needsSetup(set,setOf("a")))
        assertFalse(QuickChallenge.needsSetup(set,setOf("a","b")))
        assertFalse(QuickChallenge.needsSetup(QuickChallenge.select(set,ChallengeKind.MATH),emptySet()))
    }
}
