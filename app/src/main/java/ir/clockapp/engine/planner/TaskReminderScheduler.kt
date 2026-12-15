package ir.clockapp.engine.planner

import android.app.*
import android.content.*
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import ir.clockapp.MainActivity
import ir.clockapp.core.database.*
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.calendar.EventRepeat
import ir.clockapp.engine.prayer.PrayerReminderScheduler
import ir.clockapp.engine.prayer.PrayerStore
import java.time.LocalDate
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Single task-reminder boundary. Separate from wake alarms and existing event notifications.
 * Serialized IO worker; no continuous service, no network and no full-screen intent. */
object TaskReminderScheduler{
    private const val ACTION="ir.clockapp.TASK_NOTICE"
    private const val DONE="ir.clockapp.TASK_DONE"
    private const val SNOOZE="ir.clockapp.TASK_SNOOZE"
    private const val NORMAL="planner_tasks"
    private const val IMPORTANT="planner_tasks_important"
    private const val TAG="sepideh-task:"
    private const val GRACE=600_000L
    private const val SNOOZE_MS=600_000L
    private const val BATCH=100
    private val worker=Executors.newSingleThreadExecutor()
    private val queued=AtomicBoolean(false)
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("planner_task_schedule_v1",Context.MODE_PRIVATE)
    private fun pending(c:Context,at:Long)=PendingIntent.getBroadcast(c,743,
        Intent(c,TaskReminderReceiver::class.java).setAction(ACTION).putExtra("at",at),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun action(c:Context,row:TaskDeliveryEntity,action:String)=PendingIntent.getBroadcast(c,0,
        Intent(c,TaskReminderReceiver::class.java).setAction(action)
            .setData(Uri.Builder().scheme("sepideh").authority("task-notice").appendPath(row.key)
                .appendPath(action).appendPath(row.firedAt.toString()).build())
            .putExtra("key",row.key).putExtra("fired",row.firedAt?:0L),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    fun request(c:Context){
        val app=c.applicationContext
        if(queued.compareAndSet(false,true))worker.execute{
            queued.set(false)
            runCatching{refresh(app)}.onFailure{Log.w("SepidehPlanner","Task reminder reconciliation failed",it)}
        }
    }
    internal fun receive(c:Context,intent:Intent,finished:()->Unit){
        val app=c.applicationContext
        worker.execute{
            try{
                if(!PrayerReminderScheduler.unlocked(app))return@execute
                when(intent.action){
                    ACTION->{
                        val at=intent.getLongExtra("at",0L)
                        if(at>0&&prefs(app).getLong("planned",0L)==at&&System.currentTimeMillis()>=at)refresh(app)
                    }
                    DONE,SNOOZE->{
                        handleAction(app,intent.getStringExtra("key"),intent.getLongExtra("fired",0L),intent.action==DONE)
                        refresh(app)
                    }
                    else->refresh(app)
                }
            }catch(e:Exception){Log.w("SepidehPlanner","Task reminder receiver failed",e)}
            finally{finished()}
        }
    }
    private fun detailsForSchedule(db:ClockDatabase,id:String):TaskDetails?{
        val dao=db.planner()
        val task=dao.task(id)?.model()?:return null
        val rule=db.plannerSchedule().rule(id)
        // Avoid loading checklist/tag payloads while scheduling.
        return TaskDetails(task,reminders=dao.reminders(id).map{it.model()},recurrence=rule?.rule()?:ir.clockapp.engine.calendar.RecurrenceRule(),
            allDayMinute=rule?.allDayMinute?:540)
    }
    private fun eachCandidate(db:ClockDatabase,after:Long,through:Long?=null,visit:(PlannedTaskNotice)->Unit){
        val dao=db.plannerSchedule()
        var cursor=""
        while(true){
            val ids=dao.scheduledTaskIds(cursor,BATCH)
            if(ids.isEmpty())return
            for(id in ids){
                val d=detailsForSchedule(db,id)?:continue
                val overrides=dao.occurrences(id).map{it.model()}
                d.reminders.forEach{r->
                    while(true){
                        val next=TaskReminderPolicy.next(d,r,after,{year->AppTime.localZone(year)},overrides){key->dao.delivery(key)!=null}?:break
                        if(through!=null&&next.at>through)break
                        visit(next)
                        // A range visitor must claim each item so the next lookup skips its identity.
                        if(through==null)break
                        check(dao.delivery(next.key)!=null)
                    }
                }
            }
            cursor=ids.last()
        }
    }
    private fun current(db:ClockDatabase,row:TaskDeliveryEntity):PlannedTaskNotice?{
        val d=detailsForSchedule(db,row.taskId)?:return null
        val date=LocalDate.ofEpochDay(row.occurrenceDay)
        val r=d.reminders.firstOrNull{it.id==row.reminderId}?:return null
        val override=db.plannerSchedule().occurrence(row.taskId,row.occurrenceDay)?.model()
        val n=TaskReminderPolicy.notice(d,r,date,{year->AppTime.localZone(year)},override)?:return null
        return n.takeIf{it.key==row.key&&it.at==row.originalAt}
    }
    private fun refresh(c:Context){
        if(!PrayerReminderScheduler.unlocked(c))return
        val am=c.getSystemService(AlarmManager::class.java)
        if(!PrayerReminderScheduler.canNotify(c)){
            am.cancel(pending(c,0));check(prefs(c).edit().putLong("planned",0).commit());return
        }
        val db=PlannerRepository.database(c)
        val now=System.currentTimeMillis()
        val previous=prefs(c).getLong("planned",0L)
        val manager=c.getSystemService(NotificationManager::class.java)
        // Revoke stale notifications after deletion, completion, rule edit or reminder disabling.
        manager.activeNotifications.filter{it.tag?.startsWith(TAG)==true}.forEach{active->
            val tag=active.tag?:return@forEach
            val row=db.plannerSchedule().delivery(tag.removePrefix(TAG))
            if(row==null||row.actioned||row.firedAt==null||current(db,row)==null)manager.cancel(tag,active.id)
        }
        // Claim and post one occurrence at a time; no large list of future occurrences.
        if(previous>0&&now-previous in 0L..GRACE){
            PlannerRepository.tx(db){
                eachCandidate(db,previous-1,now){n->
                    val row=TaskDeliveryEntity(n.key,n.taskId,n.reminderId,n.occurrence.toEpochDay(),n.at,n.at,now)
                    db.plannerSchedule().insertDelivery(row)
                }
            }
            // Posting happens after commit; a crash between claim and post is at-most-once, not exactly-once.
            postClaimed(c,db,now)
        }
        // Snoozed rows are persistent and use an absolute instant (independent of DST).
        val dao=db.plannerSchedule()
        while(true){
            val expired=dao.expiredSnoozes(now-GRACE,BATCH)
            if(expired.isEmpty())break
            PlannerRepository.tx(db){expired.forEach{dao.updateDelivery(it.copy(actioned=true))}}
        }
        while(true){
            val rows=dao.snoozed(now-GRACE,BATCH,0).takeWhile{it.dueAt<=now}
            if(rows.isEmpty())break
            val claimed=PlannerRepository.tx(db){
                rows.mapNotNull{row->
                    val live=dao.delivery(row.key)
                    if(live==null||live.firedAt!=null||live.actioned)return@mapNotNull null
                    val n=current(db,live)
                    if(n==null){dao.updateDelivery(live.copy(actioned=true));null}
                    else live.copy(firedAt=now).also{dao.updateDelivery(it)} to n
                }
            }
            claimed.forEach{(row,n)->post(c,row,n)}
        }
        var earliest=Long.MAX_VALUE
        PlannerRepository.tx(db){
            eachCandidate(db,now){n->if(n.at<earliest)earliest=n.at}
            var offset=0
            while(true){
                val rows=dao.snoozed(now+1,BATCH,offset)
                if(rows.isEmpty())break
                val valid=rows.firstOrNull{current(db,it)!=null}
                if(valid!=null){earliest=minOf(earliest,valid.dueAt);break}
                offset+=rows.size
            }
        }
        val next=if(earliest==Long.MAX_VALUE)0L else earliest
        am.cancel(pending(c,0))
        check(prefs(c).edit().putLong("planned",next).commit())
        if(next==0L)return
        val pi=pending(c,next)
        if(PrayerReminderScheduler.exact(c)){
            try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi);return}catch(_:SecurityException){}
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi)
    }
    private fun postClaimed(c:Context,db:ClockDatabase,stamp:Long){
        var offset=0
        while(true){
            val rows=db.plannerSchedule().claimed(stamp,BATCH,offset)
            if(rows.isEmpty())return
            rows.forEach{row->current(db,row)?.let{post(c,row,it)}}
            offset+=rows.size
        }
    }
    private fun post(c:Context,row:TaskDeliveryEntity,n:PlannedTaskNotice){
        if(!PrayerReminderScheduler.canNotify(c))return
        val fa=PrayerStore.fa(c)
        val manager=c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(NORMAL,if(fa)"یادآوری کارها" else "Task reminders",NotificationManager.IMPORTANCE_DEFAULT))
        manager.createNotificationChannel(NotificationChannel(IMPORTANT,if(fa)"یادآوری‌های مهم" else "Important task reminders",NotificationManager.IMPORTANCE_HIGH))
        val open=PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java)
            .setData(Uri.Builder().scheme("sepideh").authority("task").appendPath(n.taskId).appendPath(n.occurrence.toString()).build())
            .putExtra("open_calendar",true).putExtra("calendar_date",n.actualDate.toString()).putExtra("planner_task_id",n.taskId)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val note=NotificationCompat.Builder(c,if(n.mode==ReminderMode.IMPORTANT)IMPORTANT else NORMAL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(n.title)
            .setContentText(if(fa)"یادآوری برنامه‌ریز سپیده" else "Sepideh task reminder")
            .setContentIntent(open).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0,if(fa)"انجام شد" else "Done",action(c,row,DONE))
            .addAction(0,if(fa)"۱۰ دقیقه بعد" else "Snooze 10 min",action(c,row,SNOOZE)).build()
        try{manager.notify(TAG+row.key,0,note)}catch(e:SecurityException){Log.w("SepidehPlanner","Notification not permitted",e)}
    }
    private fun handleAction(c:Context,key:String?,fired:Long,complete:Boolean){
        if(key==null||key.length>500||fired<=0)return
        val db=PlannerRepository.database(c)
        val applied=PlannerRepository.tx(db){
            val dao=db.plannerSchedule()
            val row=dao.delivery(key)?:return@tx false
            if(row.firedAt!=fired||row.actioned)return@tx false
            val notice=current(db,row)?:return@tx false
            val detail=detailsForSchedule(db,row.taskId)?:return@tx false
            val now=System.currentTimeMillis()
            if(complete){
                if(detail.recurrence.repeat!=EventRepeat.NONE){
                    PlannerRepository.saveOccurrence(db,row.taskId,TaskOccurrenceOverride(notice.occurrence,TaskOccurrenceStatus.COMPLETED,changedAt=now))
                }else{
                    val task=detail.task;val at=maxOf(now,task.updatedAt)
                    val next=task.copy(status=TaskStatus.COMPLETED,completedAt=at,updatedAt=at)
                    db.planner().saveTask(PlannerTaskEntity.from(next))
                    ir.clockapp.engine.activity.ActivityRepository.task(db,task,next,false)
                }
                dao.updateDelivery(row.copy(actioned=true))
            }else dao.updateDelivery(row.copy(dueAt=now+SNOOZE_MS,firedAt=null))
            true
        }
        if(applied){c.getSystemService(NotificationManager::class.java).cancel(TAG+key,0);PlannerRepository.notifyChange()}
    }
}
class TaskReminderReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,intent:Intent){
        if(!PrayerReminderScheduler.unlocked(c))return
        val pending=goAsync()
        TaskReminderScheduler.receive(c,intent){pending.finish()}
    }
}
