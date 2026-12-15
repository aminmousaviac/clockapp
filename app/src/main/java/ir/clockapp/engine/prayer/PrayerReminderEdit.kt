package ir.clockapp.engine.prayer

/** Keep legacy lead=0 (at-time reminder) meaningful without silently rewriting saved settings. */
object PrayerReminderEdit {
    fun atTime(c:PrayerNoticeConfig,e:PrayerEvent)=0 in c.minutes(e)
    fun before(c:PrayerNoticeConfig,e:PrayerEvent)=c.lead[e]?.takeIf{it>0}
    fun setAtTime(c:PrayerNoticeConfig,e:PrayerEvent,on:Boolean):PrayerNoticeConfig =
        if(on)c.copy(atTime=c.atTime+e)
        else c.copy(atTime=c.atTime-e,lead=if(c.lead[e]==0)c.lead-e else c.lead)
    fun setBefore(c:PrayerNoticeConfig,e:PrayerEvent,minutes:Int?):PrayerNoticeConfig{
        require(minutes==null||minutes in 1..60)
        val keepAt=atTime(c,e)
        val lead=if(minutes==null)c.lead-e else c.lead+(e to minutes)
        return c.copy(lead=lead,atTime=if(keepAt)c.atTime+e else c.atTime)
    }
}
