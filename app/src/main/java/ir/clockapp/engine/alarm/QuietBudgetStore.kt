package ir.clockapp.engine.alarm

import android.content.Context

/** Persist the consumed bit before muting. Service/process restart resumes audible playback. */
internal object QuietBudgetStore {
    private fun prefs(c:Context)=c.applicationContext.createDeviceProtectedStorageContext()
        .getSharedPreferences("ring_quiet_budget_v1",Context.MODE_PRIVATE)
    @Synchronized fun consume(c:Context,token:String,kind:QuietKind):Boolean{
        val p=prefs(c)
        val same=p.getString("token",null)==token
        val key=kind.name
        if(same&&p.getBoolean(key,false))return false
        val edit=p.edit()
        if(!same)edit.clear().putString("token",token)
        return edit.putBoolean(key,true).commit()
    }
}
