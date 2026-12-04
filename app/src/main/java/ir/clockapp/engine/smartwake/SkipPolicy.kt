package ir.clockapp.engine.smartwake

/** Shared skip/snooze budget; a final slot with a challenge cannot be skipped normally. */
object SkipPolicy{
    fun allowed(limit:Int,used:Int,hasLater:Boolean,challenge:Boolean,check:Boolean):Boolean =
        !check && used<limit && (hasLater || !challenge)
}
