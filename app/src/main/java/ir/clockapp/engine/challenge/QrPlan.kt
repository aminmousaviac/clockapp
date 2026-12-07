package ir.clockapp.engine.challenge

import kotlin.random.Random

/** Immutable per-stage plan. IDs, not camera callbacks, determine distinct progress. */
data class QrPlan(val ids:List<String>,val required:Int,val ordered:Boolean=false){
    fun remaining(scanned:Collection<String>):List<String> = ids.filterNot{it in scanned}
    fun accepts(id:String,scanned:Collection<String>):Boolean {
        if(scanned.size>=required||id in scanned||id !in ids)return false
        return !ordered||remaining(scanned).firstOrNull()==id
    }
    companion object {
        fun create(config:ChallengeConfig,activeIds:Set<String>,random:Random=Random.Default):QrPlan? {
            val selected=config.qrIds
            val available=selected.filter{it in activeIds}
            if(available.isEmpty())return null
            return when(config.qrMode){
                QrMode.ONE->selected.firstOrNull()?.takeIf{it in activeIds}?.let{QrPlan(listOf(it),1)}
                QrMode.RANDOM->QrPlan(listOf(available.random(random)),1)
                QrMode.ANY->QrPlan(available,1)
                QrMode.ALL, QrMode.ALL_UNORDERED->if(available.size==selected.size)
                    QrPlan(available,available.size,config.qrMode==QrMode.ALL) else null
                QrMode.COUNT->if(available.size>=config.qrCount)QrPlan(available,config.qrCount)else null
            }
        }
    }
}
