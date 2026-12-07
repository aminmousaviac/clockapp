package ir.clockapp.engine.challenge
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class QrPlanTest {
    private val ids=listOf("a","b","c")
    private val active=ids.toSet()
    private fun config(mode:QrMode,count:Int=1)=ChallengeConfig(listOf(ChallengeKind.QR),qrIds=ids,qrMode=mode,qrCount=count)
    @Test fun legacyFixedAndOrdered(){
        val one=QrPlan.create(config(QrMode.ONE),active)!!
        assertEquals(listOf("a"),one.ids)
        assertNull(QrPlan.create(config(QrMode.ONE),setOf("b")))
        val all=QrPlan.create(config(QrMode.ALL),active)!!
        assertFalse(all.accepts("b",emptyList()))
        assertTrue(all.accepts("a",emptyList()))
        assertTrue(all.accepts("b",listOf("a")))
        assertNull(QrPlan.create(config(QrMode.ALL),setOf("a","b")))
    }
    @Test fun anyAndRandom(){
        val any=QrPlan.create(config(QrMode.ANY),active)!!
        assertTrue(any.accepts("c",emptyList()))
        assertFalse(any.accepts("a",listOf("c")))
        val random=QrPlan.create(config(QrMode.RANDOM),active,Random(9))!!
        assertEquals(random,QrPlan.create(config(QrMode.RANDOM),active,Random(9)))
        assertEquals(1,random.ids.size)
    }
    @Test fun unorderedAndCountRejectDuplicates(){
        val all=QrPlan.create(config(QrMode.ALL_UNORDERED),active)!!
        assertTrue(all.accepts("c",emptyList()))
        assertFalse(all.accepts("c",listOf("c")))
        assertTrue(all.accepts("a",listOf("c")))
        assertNull(QrPlan.create(config(QrMode.ALL_UNORDERED),setOf("a","b")))
        val count=QrPlan.create(config(QrMode.COUNT,2),active)!!
        assertFalse(count.accepts("other",emptyList()))
        assertTrue(count.accepts("b",listOf("c")))
        assertFalse(count.accepts("a",listOf("c","b")))
        assertNull(QrPlan.create(config(QrMode.COUNT,3),setOf("a","b")))
        assertFalse(ChallengeEditing.valid(config(QrMode.COUNT,4),active))
        assertTrue(ChallengeEditing.valid(config(QrMode.COUNT,2),active))
    }
    @Test fun additiveCountCodec(){
        val old=config(QrMode.ALL)
        assertEquals(old,ChallengeOverrides.read(org.json.JSONObject(),old))
        val fresh=config(QrMode.COUNT,2)
        assertEquals(fresh,ChallengeOverrides.read(ChallengeOverrides.write(org.json.JSONObject(),fresh),fresh.copy(qrCount=1)))
    }
}
