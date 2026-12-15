package ir.clockapp.engine.tools

import java.util.UUID

/** Restore is additive: never deduplicate or rewrite records that already exist locally. */
internal object TimeToolMerge {
    data class Additions(val presets:List<TimerPreset>,val records:List<StopwatchRecord>)
    fun plan(oldPresets:List<TimerPreset>,oldRecords:List<StopwatchRecord>,incomingPresets:List<TimerPreset>,incomingRecords:List<StopwatchRecord>,
        newId:()->String={UUID.randomUUID().toString()}):Additions {
        val knownPresets=oldPresets.map{it.copy(id="compare")}.toHashSet()
        val knownRecords=oldRecords.map{it.copy(id="compare")}.toHashSet()
        val presets=incomingPresets.filter{knownPresets.add(it.copy(id="compare"))}.map{it.copy(id=newId())}
        val records=incomingRecords.filter{knownRecords.add(it.copy(id="compare"))}.map{it.copy(id=newId())}
        require(oldPresets.size+presets.size<=TimeToolCodec.PRESET_LIMIT){"Timer preset capacity exceeded"}
        require(oldRecords.size+records.size<=TimeToolCodec.RECORD_LIMIT){"Stopwatch archive capacity exceeded"}
        require((oldPresets+presets).map{it.id}.distinct().size==oldPresets.size+presets.size)
        require((oldRecords+records).map{it.id}.distinct().size==oldRecords.size+records.size)
        return Additions(presets,records)
    }
}
