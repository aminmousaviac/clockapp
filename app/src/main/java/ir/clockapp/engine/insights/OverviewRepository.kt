package ir.clockapp.engine.insights

import android.content.Context
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.ClockDatabase
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.alarm.AlarmEngine
import ir.clockapp.engine.smartwake.WakeStore
import ir.clockapp.engine.music.MusicStore
import ir.clockapp.engine.challenge.ChallengeStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.concurrent.Callable

object OverviewRepository{
    private inline fun <T> readOrNull(block:()->T):T?=try{block()}catch(e:CancellationException){throw e}catch(_:Exception){null}
    /** Two equal periods of completed civil days; no partial-today comparison. */
    suspend fun report(c:Context,days:Int,now:Long=System.currentTimeMillis()):OverviewReport=withContext(Dispatchers.IO){
        require(days in listOf(7,30,90))
        val instant=Instant.ofEpochMilli(now);val zone=AppTime.localZone(instant)
        val current=ReportWindow.ending(instant.atZone(zone).toLocalDate().minusDays(1),days)
        val previous=current.previous()
        // Snapshot alarm-side files before touching Room. Never call into the alarm engine inside a DB transaction.
        val archived=readOrNull{ir.clockapp.engine.backup.HistoryArchive.combined(c)}
        val a=archived?.alarms;val w=archived?.wakes
        val m=archived?.music;val ch=archived?.challenges
        fun wake(p:ReportWindow):InsightReport?{
            if(a==null||w==null)return null
            val end=p.end(zone)
            return readOrNull{InsightMath.report(a.filter{it.recordedAt<end},w.filter{it.at<end},
                m.orEmpty().filter{it.readyAt<end},ch.orEmpty().filter{it.at<end},p.start(zone),null,zone)}
        }
        val wa=wake(current);val wb=wake(previous)
        val db=readOrNull{(c.applicationContext as ClockApplication).database}
        if(db==null)return@withContext OverviewReport(OverviewSlice(current,wa,null,null,null),
            OverviewSlice(previous,wb,null,null,null),null,a.orEmpty().size>=2000||w.orEmpty().size>=2000)
        fun tasks(d:ClockDatabase,p:ReportWindow):TaskReport{
            val from=p.start(zone);val until=p.end(zone)
            val recurring=d.plannerSchedule().reportRecurringCompletions(from,until)
            return TaskReport(d.planner().reportSingleCompletions(from,until)+recurring,recurring)
        }
        fun focus(d:ClockDatabase,p:ReportWindow)=d.focus().reportTotals(p.start(zone),p.end(zone))
        fun habits(d:ClockDatabase,p:ReportWindow)=d.habits().reportTotals(p.first.toEpochDay(),p.last.toEpochDay())
        val result=readOrNull{db.runInTransaction(Callable{
            fun slice(p:ReportWindow,wake:InsightReport?)=OverviewSlice(p,wake,
                readOrNull{tasks(db,p)},readOrNull{focus(db,p)},readOrNull{habits(db,p)})
            val x=slice(current,wa);val y=slice(previous,wb)
            val trend=readOrNull{current.buckets().map{p->OverviewTrend(p,tasks(db,p).completed,focus(db,p).focusMs,habits(db,p).habitDays)}}
            OverviewReport(x,y,trend,a.orEmpty().size>=2000||w.orEmpty().size>=2000)
        })}
        result?:OverviewReport(OverviewSlice(current,wa,null,null,null),OverviewSlice(previous,wb,null,null,null),null,
            a.orEmpty().size>=2000||w.orEmpty().size>=2000)
    }

    suspend fun details(c:Context,window:ReportWindow,source:ReportSource,query:String,offset:Int=0):DetailPage=withContext(Dispatchers.IO){
        require(offset>=0&&query.length<=150)
        val zone=AppTime.localZone()
        val db=(c.applicationContext as ClockApplication).database
        val from=window.start(zone);val until=window.end(zone)
        fun date(at:Long)=Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
        val rows=db.runInTransaction(Callable{
            when(source){
                ReportSource.TASKS->db.planner().reportDetails(from,until,query.trim(),31,offset).map{
                    ReportDetail(it.title,date(it.at),source,1,if(it.recurring)"RECURRING" else "SINGLE")
                }
                ReportSource.FOCUS->db.focus().reportDetails(from,until,query.trim(),31,offset).map{
                    ReportDetail(it.title,date(it.at),source,it.focusMs,"MS",it.project,it.status,it.restMs)
                }
                ReportSource.HABITS->db.habits().reportDetails(window.first.toEpochDay(),window.last.toEpochDay(),query.trim(),31,offset).map{
                    ReportDetail(it.title,java.time.LocalDate.ofEpochDay(it.day),source,it.amount,it.unit)
                }
            }
        })
        DetailPage(rows.take(30),rows.size>30)
    }
}
