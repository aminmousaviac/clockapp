package ir.clockapp.engine.challenge
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
class ChallengeEditingTest{
    @Test fun singleKeepsOne(){
        val k=listOf(ChallengeKind.MATH,ChallengeKind.QR)
        assertEquals(listOf(ChallengeKind.MATH),ChallengeEditing.normalized(ChallengeConfig(k)).kinds)
        assertEquals(listOf(ChallengeKind.MEMORY),ChallengeEditing.toggle(k,ChallengeKind.MEMORY,ChallengeMode.SINGLE))
        assertTrue(ChallengeEditing.toggle(listOf(ChallengeKind.MATH),ChallengeKind.MATH,ChallengeMode.SINGLE).isEmpty())
    }
    @Test fun combinedOrder(){
        val k=listOf(ChallengeKind.MATH,ChallengeKind.QR,ChallengeKind.STEPS)
        val order=ChallengeEditing.move(k,ChallengeKind.QR,-1)
        assertEquals(listOf(ChallengeKind.QR,ChallengeKind.MATH,ChallengeKind.STEPS),order)
        assertEquals(order+order,ChallengeConfig(order,ChallengeMode.COMBINED,rounds=2).sequence(Random(1)))
        assertEquals(k,ChallengeEditing.move(k,ChallengeKind.MATH,-1))
    }
    @Test fun qrValidation(){
        val c=ChallengeConfig(listOf(ChallengeKind.QR),qrIds=listOf("a","b"),qrMode=QrMode.ALL)
        assertFalse(ChallengeEditing.valid(c,setOf("a")))
        assertTrue(ChallengeEditing.valid(c,setOf("a","b")))
        assertFalse(ChallengeEditing.valid(c.copy(qrIds=emptyList()),setOf("a")))
        assertTrue(ChallengeEditing.valid(c.copy(kinds=emptyList()),emptySet()))
        assertEquals(listOf("b"),ChallengeEditing.toggleQr(listOf("a"),"b",QrMode.ONE))
        assertEquals(listOf("a","b"),ChallengeEditing.toggleQr(listOf("a"),"b",QrMode.ALL))
    }
}
