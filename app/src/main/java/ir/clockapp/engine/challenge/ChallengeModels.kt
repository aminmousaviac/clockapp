package ir.clockapp.engine.challenge

import kotlin.random.Random

enum class ChallengeKind { MATH, MEMORY, PUZZLE, STEPS, TYPING, QR }
enum class ChallengeMode { SINGLE, RANDOM, COMBINED }
// Keep legacy enum names: ALL is ordered, ONE is a fixed target.
enum class QrMode { ONE, RANDOM, ALL, ANY, ALL_UNORDERED, COUNT }
data class ChallengeConfig(
    val kinds: List<ChallengeKind> = emptyList(),
    val mode: ChallengeMode = ChallengeMode.SINGLE,
    val difficulty: Int = 2,
    val rounds: Int = 1,
    val steps: Int = 30,
    val qrIds: List<String> = emptyList(),
    val qrMode: QrMode = QrMode.ONE,
    val difficultyByKind: Map<ChallengeKind,Int> = emptyMap(),
    val roundsByKind: Map<ChallengeKind,Int> = emptyMap(),
    val memoryGrid:Int=3,
    val memorySeconds:Int=0,
    val qrCount:Int=1,
    val sourcePlaylistId:String?=null
) {
    init {
        require(kinds.distinct().size == kinds.size && difficulty in 1..4 && rounds in 1..5 && steps in 5..200)
        require(qrIds.distinct().size == qrIds.size && qrCount in 1..100)
        require(difficultyByKind.values.all{it in 1..4} && roundsByKind.values.all{it in 1..5})
        require(memoryGrid in 3..5 && memorySeconds in 0..15)
        require(sourcePlaylistId==null||(sourcePlaylistId.isNotBlank()&&sourcePlaylistId.length<=200))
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
    fun math(level:Int,r:Random=Random.Default):MathQuestion=ChallengeBank.math(level,r)
    fun memory(level:Int,r:Random=Random.Default,grid:Int=3):List<Int>{
        require(level in 1..4&&grid in 3..5)
        return (0 until grid*grid).shuffled(r).take((level+2+(grid-3)*2).coerceAtMost(grid*grid-1)).sorted()
    }
    fun memoryDisplaySeconds(level:Int,override:Int=0):Int=if(override in 1..15)override else 6-level
    val solved = (1..8).toList()+0
    fun move(board:List<Int>,index:Int):List<Int> {
        require(board.size==9 && index in 0..8)
        val zero=board.indexOf(0)
        if(zero<0 || kotlin.math.abs(zero/3-index/3)+kotlin.math.abs(zero%3-index%3)!=1)return board
        return board.toMutableList().apply { this[zero]=this[index];this[index]=0 }
    }
    /** Solvable boards, graded by Manhattan distance (a lower bound on solution length). */
    fun puzzleDistance(board:List<Int>):Int=board.withIndex().sumOf{(i,n)->
        if(n==0)0 else kotlin.math.abs(i/3-(n-1)/3)+kotlin.math.abs(i%3-(n-1)%3)
    }
    fun puzzle(level:Int,r:Random=Random.Default):List<Int>{
        require(level in 1..4)
        val ranges=listOf(2..6,7..11,12..16,17..22)
        val target=ranges[level-1]
        var best=move(solved,7)
        fun error(b:List<Int>):Int {val d=puzzleDistance(b);return if(d in target)0 else minOf(kotlin.math.abs(d-target.first),kotlin.math.abs(d-target.last))}
        repeat(400){
            var b=solved;var previous=-1
            repeat(listOf(6,16,36,80)[level-1]){
                val z=b.indexOf(0)
                val choices=(0..8).filter{i->i!=previous&&move(b,i)!=b}
                b=move(b,choices.random(r));previous=z
            }
            if(b!=solved){
                if(error(b)==0)return b
                if(error(b)<error(best))best=b
            }
        }
        return best
    }
    fun phrase(fa:Boolean,level:Int,r:Random=Random.Default):String=ChallengeBank.phrases(fa,level).random(r)
    fun normalize(s:String)=s.trim().replace(Regex("\\s+")," ").replace('ي','ی').replace('ك','ک')
    fun number(s:String):Int? = s.map { c -> when(c){'−'->'-';else-> if(c.isDigit()) ('0'.code+(c.digitToIntOrNull()?:0)).toChar() else c} }.joinToString("").trim().toIntOrNull()
}
data class QrTarget(val id:String,val name:String,val token:String,val active:Boolean=false)
data class ChallengeEvent(val occurrence:String,val profileId:String?,val kind:ChallengeKind?,val outcome:String,val durationMs:Long,val at:Long)
