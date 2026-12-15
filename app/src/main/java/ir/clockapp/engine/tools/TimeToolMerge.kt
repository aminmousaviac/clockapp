package ir.clockapp.engine.tools

import java.util.UUID

/** Restore is additive: never deduplicate or rewrite records that already exist locally. */
internal object TimeToolMerge {
    data class Additions(val presets:List<TimerPreset>,val records:List<StopwatchRecord>)
    fun plan(oldPresets:List<TimerPreset>,oldRecords:List<StopwatchRecord>,incomingPresets:List<TimerPreset>,incomingRecords:List<StopwatchRecord>,
        newId:()->String={UUID.randomUUID().toString()}):Additions {
        val knownPresets=oldPresets.map{it.copy(id="compare")}.toHashSet()
        val knownRecords=oldRecords.map{it.copy(id="compare")}.toHashSet()
        val result=planIndexed(oldPresets.size,oldRecords.size,incomingPresets,incomingRecords,
            {it.copy(id="compare") in knownPresets},{it.copy(id="compare") in knownRecords},newId)
        require((oldPresets+result.presets).map{it.id}.distinct().size==oldPresets.size+result.presets.size)
        require((oldRecords+result.records).map{it.id}.distinct().size==oldRecords.size+result.records.size)
        return result
    }

    /** Query existing content using row indexes instead of decoding every historical session. */
    fun planIndexed(presetCount:Int,recordCount:Int,incomingPresets:List<TimerPreset>,incomingRecords:List<StopwatchRecord>,
        hasPreset:(TimerPreset)->Boolean,hasRecord:(StopwatchRecord)->Boolean,
        newId:()->String={UUID.randomUUID().toString()}):Additions {
        val presets=incomingPresets.distinctBy{it.copy(id="compare")}.filterNot(hasPreset).map{it.copy(id=newId())}
        val records=incomingRecords.distinctBy{it.copy(id="compare")}.filterNot(hasRecord).map{it.copy(id=newId())}
        require(presetCount+presets.size<=TimeToolCodec.PRESET_LIMIT){"Timer preset capacity exceeded"}
        require(recordCount+records.size<=TimeToolCodec.RECORD_LIMIT){"Stopwatch archive capacity exceeded"}
        require(presets.map{it.id}.distinct().size==presets.size&&records.map{it.id}.distinct().size==records.size)
        return Additions(presets,records)
    }
}
