package ir.clockapp.core.permissions
import ir.clockapp.engine.challenge.*
import org.junit.Assert.*
import org.junit.Test
class ChallengeReadinessTest{
    @Test fun noUnrelatedPermissions(){
        val cfg=ChallengeConfig(listOf(ChallengeKind.MATH))
        assertTrue(ChallengeReadiness.issues(cfg,false,false,false,false,emptySet()).isEmpty())
    }
    @Test fun stepsAndQr(){
        val cfg=ChallengeConfig(listOf(ChallengeKind.STEPS,ChallengeKind.QR),ChallengeMode.COMBINED,qrIds=listOf("a","b"),qrMode=QrMode.COUNT,qrCount=2)
        assertEquals(setOf(ChallengeIssue.MOTION_PERMISSION,ChallengeIssue.CAMERA_PERMISSION,ChallengeIssue.QR_TARGETS),ChallengeReadiness.issues(cfg,true,false,true,false,setOf("a")))
        assertEquals(setOf(ChallengeIssue.MOTION_SENSOR,ChallengeIssue.CAMERA_HARDWARE),ChallengeReadiness.issues(cfg,false,true,false,true,setOf("a","b")))
        assertTrue(ChallengeReadiness.issues(cfg,true,true,true,true,setOf("a","b")).isEmpty())
    }
}
