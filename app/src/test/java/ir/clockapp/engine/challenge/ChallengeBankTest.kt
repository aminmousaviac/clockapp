package ir.clockapp.engine.challenge

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ChallengeBankTest {
    @Test fun phraseBanksAreLargeDistinctAndGraded(){
        for(fa in listOf(true,false)){
            val banks=(1..4).map{ChallengeBank.phrases(fa,it)}
            assertTrue(banks.flatten().distinct().size>=300)
            banks.forEach{assertEquals(80,it.distinct().size)}
            val lengths=banks.map{bank->bank.map{it.length}.average()}
            assertTrue(lengths.zipWithNext().all{(a,b)->b>a})
        }
    }
    @Test fun arithmeticIsDiverseAndCorrect(){
        for(level in 1..4){
            val r=Random(182+level)
            val questions=List(2500){Challenges.math(level,r)}
            assertTrue("level $level",questions.map{it.prompt}.distinct().size>300)
            questions.forEach{q->assertEquals(q.prompt,eval(q.prompt),q.answer)}
        }
    }
    // Independent integer expression evaluator: parentheses, exponent, multiply/divide, add/subtract.
    private fun eval(text:String):Int{
        val s=text.replace(" ","").replace('−','-').replace('×','*').replace('÷','/')
        var i=0
        return expression(s,{i},{i=it}).also{assertEquals(s.length,i)}
    }
    private fun expression(s:String,get:()->Int,set:(Int)->Unit):Int{
        fun peek():Char=s.getOrNull(get())?:'\u0000'
        fun take():Char=peek().also{set(get()+1)}
        fun factor():Int{
            var v=if(peek()=='('){take();val n=expression(s,get,set);assertEquals(')',take());n}
                else{val start=get();while(peek().isDigit())take();s.substring(start,get()).toInt()}
            if(peek()=='²'){take();v*=v}
            return v
        }
        fun term():Int{
            var v=factor()
            while(peek()=='*'||peek()=='/'){
                val op=take();val b=factor()
                if(op=='*')v*=b else {assertNotEquals(0,b);assertEquals(0,v%b);v/=b}
            }
            return v
        }
        var v=term()
        while(peek()=='+'||peek()=='-'){val op=take();val b=term();v=if(op=='+')v+b else v-b}
        return v
    }
    @Test fun memoryAndPuzzleLevels(){
        val ranges=listOf(2..6,7..11,12..16,17..22)
        for(level in 1..4){
            for(grid in 3..5){
                val p=Challenges.memory(level,Random(9),grid)
                assertEquals(p.size,p.distinct().size)
                assertTrue(p.all{it in 0 until grid*grid})
                assertEquals(level+2+(grid-3)*2,p.size)
            }
            for(seed in 0..15){
                val b=Challenges.puzzle(level,Random(seed))
                assertEquals((0..8).toList(),b.sorted())
                val tiles=b.filter{it!=0}
                assertEquals(0,tiles.indices.sumOf{i->(i+1 until tiles.size).count{tiles[i]>tiles[it]}}%2)
                assertTrue("level $level seed $seed",Challenges.puzzleDistance(b) in ranges[level-1])
            }
            assertEquals(6-level,Challenges.memoryDisplaySeconds(level))
            assertEquals(10,Challenges.memoryDisplaySeconds(level,10))
        }
    }
    @Test fun boundedRecentSelection(){
        var n=0
        assertEquals(3,ChallengePromptHistory.pickFresh(setOf("1","2"),{++n},{it.toString()}))
        assertEquals("a",ChallengePromptHistory.pickFresh(setOf("a"),{"a"},{it}))
    }
    @Test fun memoryCodecCompatibility(){
        val old=ChallengeConfig(listOf(ChallengeKind.MEMORY))
        assertEquals(old,ChallengeOverrides.read(org.json.JSONObject(),old))
        val new=old.copy(memoryGrid=5,memorySeconds=12)
        assertEquals(new,ChallengeOverrides.read(ChallengeOverrides.write(org.json.JSONObject(),new),old))
    }
}
