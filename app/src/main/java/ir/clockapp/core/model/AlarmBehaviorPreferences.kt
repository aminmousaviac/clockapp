package ir.clockapp.core.model

/** Version-stable, conservative defaults. Consumed by the ring engine only in U06. */
enum class VolumeKeyAction { SYSTEM, MUTE_TEMPORARY, NEXT, SNOOZE }

data class AlarmBehaviorPreferences(
    val qrQuietEnabled:Boolean=false,
    val qrQuietSeconds:Int=15,
    val volumeKeyAction:VolumeKeyAction=VolumeKeyAction.SYSTEM,
    val restoreLockScreen:Boolean=true
) {
    companion object {
        val allowedQuietSeconds=listOf(5,10,15,20,30)
        fun decode(quiet:Boolean=false,seconds:Int=15,volume:String?=null,restore:Boolean=true)=
            AlarmBehaviorPreferences(quiet,seconds.takeIf{it in allowedQuietSeconds}?:15,
                VolumeKeyAction.entries.firstOrNull{it.name==volume}?:VolumeKeyAction.SYSTEM,restore)
    }
}
