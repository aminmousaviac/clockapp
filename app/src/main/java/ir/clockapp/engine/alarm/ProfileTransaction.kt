package ir.clockapp.engine.alarm

import android.content.Context
import android.content.SharedPreferences
import ir.clockapp.engine.challenge.ChallengeConfig
import ir.clockapp.engine.challenge.ChallengeStore
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.engine.smartwake.WakeProfile
import ir.clockapp.engine.smartwake.WakeStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Durable roll-forward intent. Device-protected data contains no private title, media or QR config. */
internal data class ProfileChange(
    val token:String, val id:String, val operational:JSONObject,
    val mainEnabled:Boolean, val checkEnabled:Boolean, val replaceIds:Set<Long>
) {
    fun encode():String=JSONObject().put("token",token).put("id",id).put("operational",operational)
        .put("main",mainEnabled).put("check",checkEnabled).put("replace",JSONArray(replaceIds.toList())).toString()
    /** Exact old IDs, never all slots for a profile: replay after a crash cannot clear newly allocated slots. */
    fun discardOldSlots(s:AlarmState):AlarmState {
        val remove=s.alarms.filter{it.id in replaceIds && it.profileId==id}.map{it.id}.toSet()
        return s.copy(alarms=s.alarms.filterNot{it.id in remove},active=s.active.filterNot{it.id in remove})
    }
    companion object {
        fun decode(raw:String):ProfileChange {
            val j=JSONObject(raw);val ids=j.getJSONArray("replace")
            val change=ProfileChange(j.getString("token"),j.getString("id"),j.getJSONObject("operational"),
                j.getBoolean("main"),j.getBoolean("check"),(0 until ids.length()).map{ids.getLong(it)}.toSet())
            require(change.token.isNotBlank()&&change.id.isNotBlank()&&change.operational.getString("id")==change.id)
            require(change.replaceIds.all{it>0})
            return change
        }
    }
}

/**
 * One pending profile save, serialized under AlarmEngine's monitor.
 * CP stage first, then DP intent (commit point). Reapply after interruption, even before first unlock.
 * DP phase is marked only after replacing slots/reconciling. CP payload is discarded only after DP completion.
 */
internal object ProfileTransaction {
    private fun dp(c:Context)=c.applicationContext.createDeviceProtectedStorageContext()
        .getSharedPreferences("profile_transaction_v1",Context.MODE_PRIVATE)
    private fun cp(c:Context)=c.applicationContext.getSharedPreferences("profile_transaction_private_v1",Context.MODE_PRIVATE)
    private fun pending(p:SharedPreferences)=p.getString("pending",null)?.let(ProfileChange::decode)
    fun hasPending(c:Context)=dp(c).contains("pending")

    fun stage(c:Context,p:WakeProfile,main:ChallengeConfig,checkConfig:ChallengeConfig,replaceIds:Set<Long>) {
        check(MusicStore.unlocked(c));check(!hasPending(c))
        val change=ProfileChange(UUID.randomUUID().toString(),p.id,WakeStore.encodeOperational(p),main.enabled,checkConfig.enabled,replaceIds)
        val privatePayload=JSONObject().put("token",change.token).put("profile",WakeStore.encodePrivate(p))
            .put("main",ChallengeStore.encode(main)).put("check",ChallengeStore.encode(checkConfig))
        check(cp(c).edit().putString("pending",privatePayload.toString()).commit()){"Could not stage private profile"}
        check(dp(c).edit().putString("pending",change.encode()).putBoolean("applied",false).commit()){"Could not stage profile transaction"}
    }

    /** Returns null when no transaction needs work, otherwise the reconciliation result. */
    fun recover(c:Context,applyJournal:(ProfileChange)->Unit,reconcile:()->Boolean):Boolean? {
        val store=dp(c);val change=pending(store)?:return null
        val unlocked=MusicStore.unlocked(c)
        val applied=store.getBoolean("applied",false)
        if(applied&&!unlocked)return null
        if(unlocked) {
            val p=JSONObject(requireNotNull(cp(c).getString("pending",null)){"Private profile transaction missing"})
            require(p.getString("token")==change.token){"Private profile transaction mismatch"}
            val main=p.getJSONObject("main");val checkConfig=p.getJSONObject("check")
            require(ChallengeStore.decode(main).enabled==change.mainEnabled&&ChallengeStore.decode(checkConfig).enabled==change.checkEnabled)
            WakeStore.installPrivate(c,change.id,p.getJSONObject("profile"))
            ChallengeStore.installProfilePrivate(c,change.id,main,checkConfig)
        }
        var scheduled=true
        if(!applied) {
            WakeStore.installOperational(c,change.id,change.operational)
            ChallengeStore.installProfileFlags(c,change.id,change.mainEnabled,change.checkEnabled)
            applyJournal(change)
            // A false result means saved but not fully registered (e.g. revoked exact-alarm permission).
            scheduled=reconcile()
            check(store.edit().putBoolean("applied",true).commit()){"Could not complete profile transaction phase"}
        }
        if(unlocked) {
            check(store.edit().remove("pending").remove("applied").commit()){"Could not finalize profile transaction"}
            // No DP intent remains; leftover CP staging is inert and may be overwritten by the next save.
            cp(c).edit().remove("pending").apply()
        }
        return scheduled
    }
}
