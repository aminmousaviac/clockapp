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
    @Test fun independentLevelsAndRounds(){
        val k=listOf(ChallengeKind.MATH,ChallengeKind.TYPING)
        val c=ChallengeConfig(k,ChallengeMode.COMBINED,difficultyByKind=mapOf(k[0] to 3,k[1] to 1),roundsByKind=mapOf(k[0] to 3,k[1] to 2))
        assertEquals(3,c.difficultyFor(k[0]));assertEquals(1,c.difficultyFor(k[1]))
        assertEquals(5,c.taskCount)
        assertEquals(List(3){k[0]}+List(2){k[1]},c.sequence(Random(4)))
        assertEquals(2,c.difficultyFor(ChallengeKind.PUZZLE))
        assertEquals(2,c.copy(mode=ChallengeMode.RANDOM,rounds=2).sequence(Random(4)).size)
        assertEquals(3,c.copy(mode=ChallengeMode.SINGLE).taskCount)
    }
    @Test fun overrideCodec(){
        val v=mapOf(ChallengeKind.MATH to 3,ChallengeKind.TYPING to 1)
        assertEquals(v,ChallengeOverrides.decode(ChallengeOverrides.encode(v),1..4))
        assertTrue(ChallengeOverrides.decode("",1..4).isEmpty())
        assertEquals(mapOf(ChallengeKind.MATH to 3),ChallengeOverrides.decode("MATH:3,TYPING:9,UNKNOWN:2",1..4))
        val old=ChallengeConfig(listOf(ChallengeKind.MATH),difficulty=4,rounds=2)
        assertEquals(old,ChallengeOverrides.read(org.json.JSONObject(),old))
        val new=old.copy(difficultyByKind=v,roundsByKind=mapOf(ChallengeKind.MATH to 5))
        assertEquals(new,ChallengeOverrides.read(ChallengeOverrides.write(org.json.JSONObject(),new),old))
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
