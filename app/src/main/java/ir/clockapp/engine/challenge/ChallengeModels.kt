package ir.clockapp.engine.challenge

import kotlin.random.Random

enum class ChallengeKind { MATH, MEMORY, PUZZLE, STEPS, TYPING, QR }
enum class ChallengeMode { SINGLE, RANDOM, COMBINED }
enum class QrMode { ONE, RANDOM, ALL }
data class ChallengeConfig(
    val kinds: List<ChallengeKind> = emptyList(),
    val mode: ChallengeMode = ChallengeMode.SINGLE,
    val difficulty: Int = 2,
    val rounds: Int = 1,
    val steps: Int = 30,
    val qrIds: List<String> = emptyList(),
    val qrMode: QrMode = QrMode.ONE,
    val difficultyByKind: Map<ChallengeKind,Int> = emptyMap(),
    val roundsByKind: Map<ChallengeKind,Int> = emptyMap()
) {
    init {
        require(kinds.distinct().size == kinds.size && difficulty in 1..4 && rounds in 1..5 && steps in 5..200)
        require(qrIds.distinct().size == qrIds.size)
        require(difficultyByKind.values.all{it in 1..4} && roundsByKind.values.all{it in 1..5})
    }
    val enabled get() = kinds.isNotEmpty()
    fun difficultyFor(kind:ChallengeKind):Int=difficultyByKind[kind]?:difficulty
    fun roundsFor(kind:ChallengeKind):Int=roundsByKind[kind]?:rounds
    val taskCount:Int get()=if(!enabled)0 else when(mode){
        ChallengeMode.SINGLE->roundsFor(kinds.first())
        ChallengeMode.RANDOM->rounds
        ChallengeMode.COMBINED->kinds.sumOf{roundsFor(it)}
    }
    fun sequence(random: Random = Random.Default): List<ChallengeKind> {
        if (!enabled) return emptyList()
        return when(mode) {
            ChallengeMode.SINGLE -> List(roundsFor(kinds.first())) { kinds.first() }
            ChallengeMode.RANDOM -> List(rounds) { kinds.random(random) }
            ChallengeMode.COMBINED -> if(roundsByKind.isEmpty()) List(rounds) { kinds }.flatten()
                else kinds.flatMap{kind->List(roundsFor(kind)){kind}}
        }
    }
}
data class MathQuestion(val prompt: String, val answer: Int)
object Challenges {
    fun math(level: Int, r: Random = Random.Default): MathQuestion {
        require(level in 1..4)
        return when(level) {
            1 -> { val a=r.nextInt(2,20);val b=r.nextInt(2,20); MathQuestion("$a + $b",a+b) }
            2 -> { val a=r.nextInt(3,20);val b=r.nextInt(2,13); MathQuestion("$a × $b",a*b) }
            3 -> { val a=r.nextInt(8,30);val b=r.nextInt(3,15);val c=r.nextInt(5,90); MathQuestion("$a × $b − $c",a*b-c) }
            else -> { val a=r.nextInt(12,40);val b=r.nextInt(4,17);val c=r.nextInt(5,30);val d=r.nextInt(2,9); MathQuestion("($a × $b + $c) − $d²",a*b+c-d*d) }
        }
    }
    fun memory(level:Int,r:Random=Random.Default):List<Int> = (0..8).shuffled(r).take(level+2).sorted()
    val solved = (1..8).toList()+0
    fun move(board:List<Int>,index:Int):List<Int> {
        require(board.size==9 && index in 0..8)
        val zero=board.indexOf(0)
        if(zero<0 || kotlin.math.abs(zero/3-index/3)+kotlin.math.abs(zero%3-index%3)!=1)return board
        return board.toMutableList().apply { this[zero]=this[index];this[index]=0 }
    }
    fun puzzle(level:Int,r:Random=Random.Default):List<Int> {
        var board=solved;var previous=-1
        repeat(level*5+5){
            val z=board.indexOf(0)
            val choices=(0..8).filter { i -> i!=previous && move(board,i)!=board }
            val i=choices.random(r);board=move(board,i);previous=z
        }
        if(board==solved)board=move(board,7)
        return board
    }
    fun phrase(fa:Boolean,level:Int,r:Random=Random.Default):String {
        val short=if(fa)listOf("صبح تازه آغاز شد","امروز روز خوبی است","من آماده شروع روز هستم")
            else listOf("A fresh morning begins","Today is a new day","I am ready to start")
        val long=if(fa)listOf("امروز با تمرکز و انرژی کارهایم را آغاز می کنم","من بیدار شده ام و برای شروع روز آماده هستم")
            else listOf("I will start this morning with focus and energy","I am awake and ready to begin my day")
        return (if(level>=3)long else short).random(r)
    }
    fun normalize(s:String)=s.trim().replace(Regex("\\s+")," ").replace('ي','ی').replace('ك','ک')
    fun number(s:String):Int? = s.map { c -> when(c){'−'->'-';else-> if(c.isDigit()) ('0'.code+(c.digitToIntOrNull()?:0)).toChar() else c} }.joinToString("").trim().toIntOrNull()
}
data class QrTarget(val id:String,val name:String,val token:String,val active:Boolean=false)
data class ChallengeEvent(val occurrence:String,val profileId:String?,val kind:ChallengeKind?,val outcome:String,val durationMs:Long,val at:Long)
