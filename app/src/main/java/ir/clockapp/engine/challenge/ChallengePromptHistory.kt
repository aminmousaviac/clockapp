package ir.clockapp.engine.challenge

import android.content.Context
import org.json.JSONArray
import kotlin.random.Random

/** Bounded local recency cache; only generated prompt keys, no answers or user input. */
object ChallengePromptHistory {
    private const val LIMIT=24
    private val cache=mutableMapOf<String,List<String>>()
    private fun prefs(c:Context)=c.applicationContext.createDeviceProtectedStorageContext()
        .getSharedPreferences("challenge_recent_v2",Context.MODE_PRIVATE)
    private fun key(practice:Boolean,kind:String,level:Int)=
        (if(practice)"practice:" else "alarm:")+kind+":"+level

    @Synchronized private fun <T> pick(c:Context,key:String,generate:()->T,id:(T)->String):T{
        val recent=cache[key]?:runCatching{
            val a=JSONArray(prefs(c).getString(key,"[]"))
            List(a.length().coerceAtMost(LIMIT)){a.getString(it)}
        }.getOrDefault(emptyList())
        val result=pickFresh(recent.toSet(),generate,id)
        val next=(recent.filterNot{it==id(result)}+id(result)).takeLast(LIMIT)
        cache[key]=next
        runCatching{
            val a=JSONArray();next.forEach{a.put(it)}
            prefs(c).edit().putString(key,a.toString()).apply()
        }
        return result
    }
    /** Bounded retries keep even a pathological generator from blocking the alarm. */
    internal fun <T> pickFresh(recent:Set<String>,generate:()->T,id:(T)->String):T{
        var item=generate()
        repeat(127){
            if(id(item) !in recent)return item
            item=generate()
        }
        return item
    }
    fun math(c:Context,practice:Boolean,level:Int):MathQuestion=
        pick(c,key(practice,"math",level),{Challenges.math(level)},{it.prompt})
    fun phrase(c:Context,practice:Boolean,fa:Boolean,level:Int):String=
        pick(c,key(practice,if(fa)"typing-fa" else "typing-en",level),{Challenges.phrase(fa,level)},{it})
    fun memory(c:Context,practice:Boolean,level:Int,grid:Int):IntArray=
        pick(c,key(practice,"memory-$grid",level),{Challenges.memory(level,grid=grid).toIntArray()},{it.joinToString(",")})
    fun puzzle(c:Context,practice:Boolean,level:Int):IntArray=
        pick(c,key(practice,"puzzle",level),{Challenges.puzzle(level).toIntArray()},{it.joinToString(",")})
}
