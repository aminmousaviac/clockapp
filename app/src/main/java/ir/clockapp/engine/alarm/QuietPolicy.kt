package ir.clockapp.engine.alarm

import ir.clockapp.core.model.AlarmBehaviorPreferences

enum class QuietKind { QR, VOLUME }
object QuietPolicy {
    const val VOLUME_SECONDS=15
    fun deadline(now:Long,expires:Long,seconds:Int):Long =
        minOf(expires,now+seconds*1000L).coerceAtLeast(now)
    fun duration(kind:QuietKind,p:AlarmBehaviorPreferences):Int=when(kind){
        QuietKind.QR->if(p.qrQuietEnabled&&p.qrQuietSeconds in AlarmBehaviorPreferences.allowedQuietSeconds)p.qrQuietSeconds else 0
        QuietKind.VOLUME->if(p.volumeKeyAction==ir.clockapp.core.model.VolumeKeyAction.MUTE_TEMPORARY)VOLUME_SECONDS else 0
    }
    fun eligible(audible:Boolean,alreadyQuiet:Boolean,used:Boolean,seconds:Int,now:Long,expires:Long):Boolean =
        audible&&!alreadyQuiet&&!used&&seconds>0&&expires>now
}
