package ir.clockapp.engine.challenge

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random
class ChallengesTest {
    @Test fun sequence(){
        val k=listOf(ChallengeKind.MATH,ChallengeKind.QR)
        assertEquals(k+k,ChallengeConfig(k,ChallengeMode.COMBINED,rounds=2).sequence(Random(2)))
        assertEquals(List(3){k.first()},ChallengeConfig(k,rounds=3).sequence())
        assertTrue(ChallengeConfig(k,ChallengeMode.RANDOM,rounds=5).sequence(Random(2)).all{it in k})
    }
    @Test fun puzzleLegalAndSolvable(){
        for(level in 1..4)repeat(100){i->
            val b=Challenges.puzzle(level,Random(i))
            assertEquals((0..8).toSet(),b.toSet());assertNotEquals(Challenges.solved,b)
            val n=b.filter{it!=0};val inversions=n.indices.sumOf{x->(x+1 until n.size).count{y->n[x]>n[y]}}
            assertEquals(0,inversions%2)
        }
        assertEquals(Challenges.solved,Challenges.move(Challenges.solved,0))
        assertEquals(Challenges.solved,Challenges.move(Challenges.move(Challenges.solved,7),8))
    }
    @Test fun digitsAndMemory(){
        assertEquals(-123,Challenges.number("−۱۲۳"));assertEquals("یک کتاب",Challenges.normalize(" يك  كتاب "))
        for(level in 1..4){val m=Challenges.memory(level,Random(2));assertEquals(level+2,m.distinct().size)}
    }
    @Test fun gateOneShot(){
        ChallengeGate.grant("a","stop");assertFalse(ChallengeGate.consume("b","stop"))
        assertFalse(ChallengeGate.consume("a","confirm"));assertTrue(ChallengeGate.consume("a","stop"))
        assertFalse(ChallengeGate.consume("a","stop"))
    }
}
