package ir.clockapp.core.permissions

import android.content.Context
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.time.TimeModeStore
import android.media.AudioManager
import android.os.Build
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.smartwake.*
import ir.clockapp.engine.challenge.ChallengeStore
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.prayer.*
import ir.clockapp.feature.widget.*
import java.time.*

data class HealthFinding(val code:String,val count:Int=1)
data class IntegrationReport(val findings:List<HealthFinding>,val profiles:Int,val timers:Int,val widgets:Int,val pending:Int){
    /** Deliberately excludes labels, dates, locations, media paths, QR tokens and device identifiers. */
    fun safeText()=buildString{
        appendLine("Sepideh diagnostics / Android API "+Build.VERSION.SDK_INT)
        appendLine("profiles=$profiles; timers=$timers; widgets=$widgets; pending=$pending")
        findings.forEach{appendLine(it.code+"="+it.count)}
    }
}
object IntegrationHealth{
    fun journalFindings(s:AlarmState,profileIds:Set<String>):List<HealthFinding> = buildList{
        val ids=s.alarms.map{it.id}
        val dup=ids.size-ids.distinct().size
        if(dup>0)add(HealthFinding("DUPLICATE_IDS",dup))
        val orphan=s.active.count{it.id !in ids}
        if(orphan>0)add(HealthFinding("ORPHAN_ACTIVE",orphan))
        val slots=s.alarms.count{it.profileId!=null&&it.profileId !in profileIds}
        if(slots>0)add(HealthFinding("ORPHAN_PROFILE",slots))
        if(s.nextId<= (ids.maxOrNull()?:0L))add(HealthFinding("ID_COUNTER"))
    }
    fun inspect(c:Context):IntegrationReport{
        val findings=mutableListOf<HealthFinding>()
        fun <T> read(code:String,block:()->T):T?=runCatching(block).onFailure{findings+=HealthFinding(code)}.getOrNull()
        fun issue(code:String,n:Int){if(n>0)findings+=HealthFinding(code,n)}
        val health=read("PERMISSION_READ"){AlarmHealthCheck.read(c)}
        if(health!=null){
            if(!health.exact)issue("EXACT",1)
            if(!health.notifications)issue("NOTIFICATIONS",1)
            if(!health.fullscreen)issue("FULLSCREEN",1)
            if(!health.batteryUnrestricted)issue("BATTERY",1)
        }
        read("VOLUME_READ"){c.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_ALARM)}?.let{if(it==0)issue("VOLUME",1)}
        val state=read("JOURNAL_READ"){AlarmEngine.state(c)}
        val profiles=read("PROFILE_READ"){AlarmEngine.profiles(c)}
        val enabled=profiles.orEmpty().filter{it.alarm.enabled}
        read("TIME_POLICY_READ"){TimeModeStore.pending(c)}?.let{issue("TIME_POLICY_PENDING",1)}
        read("HOLIDAY_COVERAGE_READ"){enabled.count{p->
            p.holidayRule.behavior!=HolidayBehavior.NORMAL&&(0L..30L).any{n->
                val date=LocalDate.now(p.scheduleZone(AppTime.localZone())).plusDays(n)
                IranHolidays.coverage(PersianCalendar.fromGregorian(date).year)!=IranHolidays.Coverage.SCHEDULING
            }
        }}?.let{issue("HOLIDAY_COVERAGE",it)}
        if(state!=null&&profiles!=null){
            findings+=journalFindings(state,profiles.map{it.id}.toSet())
            val now=System.currentTimeMillis();val zone=AppTime.localZone()
            // Check only targets predicted in a short horizon; paused/closed/unknown prayer dates are not missing slots.
            val expected=read("FORECAST_READ"){WakeSchedule.rows(enabled,Instant.ofEpochMilli(now),zone,7){p,d->WakeStore.closed(c,p.session(d))}}
            if(expected!=null){
                val missing=expected.groupBy{it.profileId}.count{(id,_)->state.alarms.none{it.profileId==id&&(it.nextAt>now||it.snoozeAt>now||state.active.any{o->o.id==it.id})}}
                issue("NO_FUTURE_SLOT",missing)
            }
        }
        val library=read("MUSIC_READ"){MusicStore.playlists(c)}
        if(library!=null)issue("MUSIC_LINK",enabled.count{p->p.playlistId!=null&&library.none{it.id==p.playlistId&&it.entries.any{e->!e.track.uri.startsWith("unlinked:")}}})
        val challengeProblems=read("CHALLENGE_READ"){enabled.count{p->
            val cfg=ChallengeStore.config(c,"p_"+p.id)
            val check=if(p.checks.count>0)ChallengeStore.config(c,"check_p_"+p.id)else null
            ChallengeReadiness.read(c,cfg).isNotEmpty()||check?.let{ChallengeReadiness.read(c,it).isNotEmpty()}==true
        }}
        challengeProblems?.let{issue("CHALLENGE",it)}
        read("CALENDAR_READ"){PlannerStore.events(c)}
        read("PRAYER_READ"){PrayerStore.read(c);PrayerStore.notices(c)}
        val widgets=read("WIDGET_READ"){FlipWidgetProvider.ids(c).size+PrayerWidgetProvider.ids(c).size+CalendarWidgetProvider.ids(c).size}?:0
        return IntegrationReport(findings,profiles?.size?:0,state?.alarms?.count{it.timerDurationMs>0}?:0,widgets,state?.alarms?.count{it.nextAt>0||it.snoozeAt>0}?:0)
    }
    /** Each subsystem gets its own attempt. No alarm definition or permission is changed. */
    fun refresh(c:Context):List<HealthFinding> = buildList{
        fun step(code:String,block:()->Boolean){if(!runCatching(block).getOrDefault(false))add(HealthFinding(code))}
        step("ALARM_REFRESH"){AlarmEngine.reconcile(c)}
        step("PRAYER_REFRESH"){PrayerReminderScheduler.reschedule(c);true}
        step("PLANNER_REFRESH"){PlannerReminderScheduler.refresh(c);true}
        step("PRAYER_WIDGET_REFRESH"){PrayerWidgetProvider.refreshAll(c);true}
        step("CALENDAR_WIDGET_REFRESH"){CalendarWidgetProvider.refreshAll(c);true}
        step("CLOCK_WIDGET_REFRESH"){FlipWidgetProvider.refreshAll(c);true}
    }
}
