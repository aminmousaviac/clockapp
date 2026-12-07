package ir.clockapp.engine.challenge

/** Keep stored schema compatible; the editor exposes explicit single/random/ordered modes. */
object ChallengeEditing {
    fun toggle(kinds:List<ChallengeKind>,kind:ChallengeKind,mode:ChallengeMode):List<ChallengeKind> =
        if(mode==ChallengeMode.SINGLE)if(kinds.firstOrNull()==kind)emptyList()else listOf(kind)
        else if(kind in kinds)kinds-kind else kinds+kind
    fun move(kinds:List<ChallengeKind>,kind:ChallengeKind,delta:Int):List<ChallengeKind>{
        val i=kinds.indexOf(kind);val j=i+delta
        return if(i<0||j !in kinds.indices)kinds else kinds.toMutableList().apply{java.util.Collections.swap(this,i,j)}
    }
    fun normalized(config:ChallengeConfig):ChallengeConfig =
        config.copy(kinds=if(config.mode==ChallengeMode.SINGLE)config.kinds.take(1)else config.kinds,
            qrIds=if(config.qrMode==QrMode.ONE)config.qrIds.take(1)else config.qrIds)
    fun valid(config:ChallengeConfig,activeIds:Set<String>):Boolean {
        val c=normalized(config)
        return ChallengeKind.QR !in c.kinds || (c.qrIds.isNotEmpty()&&c.qrIds.all{it in activeIds}&&
            (c.qrMode!=QrMode.COUNT||c.qrCount<=c.qrIds.size))
    }
    fun toggleQr(ids:List<String>,id:String,mode:QrMode):List<String> =
        if(id in ids)ids-id else if(mode==QrMode.ONE)listOf(id)else ids+id
}
