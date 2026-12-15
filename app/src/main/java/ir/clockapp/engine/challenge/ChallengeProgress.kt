package ir.clockapp.engine.challenge

/** Only observed movement counts. An activity re-registration never re-counts the sensor's lifetime total. */
internal object StepProgress {
    fun detector(steps:Int,target:Int):Int = (steps.coerceIn(0,target) + 1).coerceAtMost(target)
    fun counter(steps:Int,target:Int,previous:Float?,current:Float):Int {
        val safe=steps.coerceIn(0,target)
        if(previous==null || !previous.isFinite() || !current.isFinite() || previous<0f || current<previous)return safe
        return safe+(current-previous).toInt().coerceIn(0,target-safe)
    }
}

internal object MemoryReveal {
    fun remaining(deadlineElapsed:Long,nowElapsed:Long,durationMs:Long):Long =
        (deadlineElapsed-nowElapsed).coerceIn(0L,durationMs)
}
