package ir.clockapp.feature.challenges

import ir.clockapp.engine.challenge.ChallengeConfig
import org.junit.Assert.*
import org.junit.Test

class ChallengeLevelsTest {
    @Test fun everyLevelIsRecognisedAndOnlyTheFirstIsOff(){
        assertEquals(4,ChallengeLevels.all.size)
        ChallengeLevels.all.forEachIndexed{index,config->
            assertEquals(index,ChallengeLevels.indexOf(config))
            assertEquals(index>0,config.enabled)
        }
        assertEquals(0,ChallengeLevels.indexOf(ChallengeConfig()))
    }
}
