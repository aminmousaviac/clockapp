package ir.clockapp.engine.challenge

import org.json.JSONObject

/** Optional additive fields: old settings and backups continue to use shared values. */
object ChallengeOverrides {
    fun encode(values:Map<ChallengeKind,Int>):String=values.entries.sortedBy{it.key.ordinal}.joinToString(","){it.key.name+":"+it.value}
    fun decode(raw:String,range:IntRange):Map<ChallengeKind,Int>{
        if(raw.isBlank())return emptyMap()
        return raw.split(",").mapNotNull{entry->
            val pair=entry.split(":",limit=2)
            val kind=runCatching{ChallengeKind.valueOf(pair[0])}.getOrNull()
            val n=pair.getOrNull(1)?.toIntOrNull()
            if(kind!=null&&n!=null&&n in range)kind to n else null
        }.toMap()
    }
    fun write(j:JSONObject,c:ChallengeConfig):JSONObject=j
        .put("difficultyByKind",encode(c.difficultyByKind))
        .put("roundsByKind",encode(c.roundsByKind))
        .put("memoryGrid",c.memoryGrid).put("memorySeconds",c.memorySeconds).put("qrCount",c.qrCount).put("sourcePlaylistId",c.sourcePlaylistId?:JSONObject.NULL)
    fun read(j:JSONObject,c:ChallengeConfig):ChallengeConfig=c.copy(
        difficultyByKind=decode(j.optString("difficultyByKind",""),1..4),
        roundsByKind=decode(j.optString("roundsByKind",""),1..5),
        memoryGrid=j.optInt("memoryGrid",3).coerceIn(3,5),memorySeconds=j.optInt("memorySeconds",0).coerceIn(0,15),
        qrCount=j.optInt("qrCount",1).coerceIn(1,100),
        sourcePlaylistId=if(j.isNull("sourcePlaylistId"))null else j.optString("sourcePlaylistId").takeIf{it.isNotBlank()&&it.length<=200})
}
