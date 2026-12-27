package ir.clockapp.feature.widget

import android.app.*
import android.appwidget.*
import android.content.*
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import ir.clockapp.MainActivity
import ir.clockapp.R
import ir.clockapp.core.time.AppTime
import ir.clockapp.engine.calendar.*
import ir.clockapp.engine.focus.*
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.prayer.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class DashboardWidgetProvider:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){enqueue(c)}
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:android.os.Bundle){enqueue(c)}
    override fun onDeleted(c:Context,ids:IntArray){ids.forEach{WidgetProfiles.delete(c,it)};enqueue(c)}
    override fun onDisabled(c:Context){c.getSystemService(AlarmManager::class.java).cancel(midnight(c))}
    override fun onReceive(c:Context,i:Intent){
        // Own async lifetime for broadcasts including host updates. Avoid duplicate super dispatch.
        when(i.action){
            AppWidgetManager.ACTION_APPWIDGET_DELETED->i.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)?.forEach{WidgetProfiles.delete(c,it)}
                ?:i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1).takeIf{it>0}?.let{WidgetProfiles.delete(c,it)}
            AppWidgetManager.ACTION_APPWIDGET_DISABLED->{onDisabled(c);return}
        }
        val pending=goAsync()
        val app=c.applicationContext
        scope.launch{
            try{
                if(PrayerReminderScheduler.unlocked(app)){
                    if(i.action==AppWidgetManager.ACTION_APPWIDGET_RESTORED){
                        val old=i.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS)
                        val new=i.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                        if(old!=null&&new!=null)WidgetProfiles.restoreIds(app,old,new,3)
                    }
                    if(i.action==CONTROL)runCatching{control(app,i)}.onFailure{android.util.Log.w("SepidehWidget","Focus action unavailable",it)}
                    refresh(app)
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){android.util.Log.w("SepidehWidget","Dashboard refresh failed",e)}
            finally{pending.finish()}
        }
    }
    companion object{
        private const val CONTROL="ir.clockapp.DASHBOARD_CONTROL"
        private const val REFRESH="ir.clockapp.DASHBOARD_REFRESH"
        private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
        private val lock=Mutex()
        private var job:Job?=null
        private var requested=false
        fun ids(c:Context)=AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,DashboardWidgetProvider::class.java))
        @Synchronized fun enqueue(c:Context){
            val app=c.applicationContext
            requested=true
            if(job?.isActive==true)return
            job=scope.launch{
                delay(200)
                while(true){
                    val pending=synchronized(Companion){if(!requested){job=null;false}else{requested=false;true}}
                    if(!pending)break
                    runCatching{refresh(app)}.onFailure{if(it !is CancellationException)android.util.Log.w("SepidehWidget","Dashboard refresh failed",it)}
                    delay(200)
                }
            }
        }
        private fun midnight(c:Context)=PendingIntent.getBroadcast(c,1892,Intent(c,DashboardWidgetProvider::class.java).setAction(REFRESH),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        private suspend fun refresh(c:Context)=lock.withLock{
            if(!PrayerReminderScheduler.unlocked(c))return@withLock
            val ids=ids(c);val am=c.getSystemService(AlarmManager::class.java);val pi=midnight(c)
            if(ids.isEmpty()){am.cancel(pi);return@withLock}
            val manager=AppWidgetManager.getInstance(c)
            val date=AppTime.localDate()
            val fa=PrayerStore.fa(c)
            val snapshots=mutableMapOf<DashboardOptions,Data>()
            for(id in ids){
                try{
                    val o=WidgetProfiles.dashboard(c,id)
                    val data=snapshots.getOrPut(o){load(c,o,date,fa)}
                    val sizes=WidgetBounds.reported(c,id)
                    val v=when{
                        Build.VERSION.SDK_INT>=31&&sizes.isNotEmpty()->RemoteViews(sizes.associateWith{render(c,id,o,data,it.width,it.height,fa)})
                        sizes.size>=2->RemoteViews(render(c,id,o,data,sizes[1].width,sizes[1].height,fa),render(c,id,o,data,sizes[0].width,sizes[0].height,fa))
                        else->render(c,id,o,data,sizes.firstOrNull()?.width?:180f,sizes.firstOrNull()?.height?:120f,fa)
                    }
                    manager.updateAppWidget(id,v)
                }catch(e:CancellationException){throw e}
                catch(_:Exception){manager.updateAppWidget(id,error(c,id,fa))}
            }
            am.cancel(pi)
            am.set(AlarmManager.RTC,date.plusDays(1).atStartOfDay(AppTime.localZone()).toInstant().toEpochMilli()+1000,pi)
        }
        internal data class Line(val text:String,val task:String?=null)
        internal data class Data(val title:String,val primary:String="",val lines:List<Line> = emptyList(),
            val session:FocusSession?=null,val alarm:Boolean=false)
        internal fun label(k:DashboardKind,fa:Boolean)=when(k){
            DashboardKind.TODAY->if(fa)"امروز" else "Today"
            DashboardKind.TASKS->if(fa)"کارهای امروز" else "Today's tasks"
            DashboardKind.HABITS->if(fa)"عادت‌ها و اهداف" else "Habits & goals"
            DashboardKind.FOCUS->if(fa)"تمرکز" else "Focus"
            DashboardKind.COUNTDOWN->if(fa)"شمارش معکوس" else "Countdown"
        }
        private fun number(n:Long,fa:Boolean)=ClockFormat.digits(n.toString(),if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN)
        internal suspend fun load(c:Context,o:DashboardOptions,date:LocalDate,appFa:Boolean):Data{
            val fa=o.fa(appFa);val title=label(o.kind,fa)
            return when(o.kind){
                DashboardKind.TODAY,DashboardKind.TASKS->{
                    // Bounded result list; never display a page count as the total.
                    if(o.listId!=null){
                        val list=PlannerRepository.list(c,o.listId)?:return Data(title,if(fa)"فهرست ناموجود" else "List unavailable")
                        if(list.archivedAt!=null)return Data(title,if(fa)"فهرست آرشیوشده" else "Archived list")
                    }
                    val page=PlannerRepository.widgetToday(c,date,o.listId,o.rows)
                    val lines=page.rows.mapIndexed{i,row->Line(if(o.showPrivate)row.task.title else (if(fa)"کار " else "Task ")+number((i+1).toLong(),fa),row.task.id)}
                    val summary=if(page.nextCursor!=null&&lines.isEmpty())if(fa)"فهرست را باز کن" else "Open list" else number(lines.size.toLong(),fa)+(if(page.nextCursor!=null)"+" else "")+(if(fa)" کار" else " tasks")
                    val dateText=ClockFormat.date(date,CalendarMode.PERSIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa)
                    Data(if(o.kind==DashboardKind.TODAY)dateText else title,summary,lines)
                }
                DashboardKind.HABITS->{
                    val selected=o.habitId
                    val values=if(selected==null)HabitRepository.activeSummary(c,date,o.rows)
                        else listOfNotNull(HabitRepository.get(c,selected,date)).filter{!it.habit.archived&&!it.habit.paused}
                    val lines=values.mapIndexed{i,h->
                        val name=if(o.showPrivate)h.habit.title else (if(fa)"هدف " else "Goal ")+number((i+1).toLong(),fa)
                        val p=h.progress
                        val value=if(p.restToday)if(fa)"استراحت" else "Rest" else if(p.target<=0)"—" else number((p.ratio*100).toLong(),fa)+"%"
                        Line(name+" · "+value)
                    }
                    if(selected!=null&&values.isEmpty())return Data(title,if(fa)"هدف در دسترس نیست" else "Goal unavailable")
                    Data(title,if(values.size==1&&values[0].progress.target>0)number((values[0].progress.ratio*100).toLong(),fa)+"%" else "",lines)
                }
                DashboardKind.COUNTDOWN->{
                    val target=o.countdownDate
                    if(target==null)Data(title,if(fa)"تاریخ انتخاب نشده" else "Choose date")
                    else{
                        val days=DashboardPolicy.days(date,target)
                        val n=if(days==0L)if(fa)"امروز" else "Today" else number(kotlin.math.abs(days),fa)+(if(fa) " روز" else " days")+
                            (if(days<0)if(fa)" گذشته" else " ago" else "")
                        Data(if(o.showPrivate&&o.countdownName.isNotBlank())o.countdownName else title,n,
                            listOf(Line(ClockFormat.date(target,CalendarMode.PERSIAN,DateStyle.SHORT,if(fa)ClockDigits.PERSIAN else ClockDigits.LATIN,fa))))
                    }
                }
                DashboardKind.FOCUS->{
                    val saved=FocusRepository.snapshot(c)
                    val now=FocusRepository.now(c)
                    val live=saved?.let{FocusPolicy.advance(it,now)}?.takeIf{it.active}
                    val alarm=runCatching{ir.clockapp.engine.alarm.AlarmEngine.state(c).active.isNotEmpty()}.getOrDefault(true)
                    val name=if(o.showPrivate)live?.title?:o.focusPreset.title else title
                    val phase=live?.let{when(it.current.kind){PhaseKind.WORK->if(fa)"تمرکز" else "Focus";PhaseKind.SHORT_BREAK->if(fa)"استراحت کوتاه" else "Short break";PhaseKind.LONG_BREAK->if(fa)"استراحت بلند" else "Long break"}}
                    Data(name,if(live==null)if(fa)"آماده" else "Ready" else "",listOfNotNull(live?.let{Line(phase.orEmpty()+" · "+(it.phase+1)+"/"+it.preset.phases.size)}),live,alarm)
                }
            }
        }
        private fun open(c:Context,id:Int,o:DashboardOptions,task:String?=null):PendingIntent{
            val i=Intent(c,MainActivity::class.java).setData(Uri.Builder().scheme("sepideh").authority("dashboard").appendPath(id.toString()).appendPath(o.kind.name).appendPath(task?:"open").build())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            when(o.kind){
                DashboardKind.FOCUS->i.putExtra("open_focus",true)
                DashboardKind.HABITS->i.putExtra("open_calendar",true).putExtra("open_habits",true)
                DashboardKind.TODAY->if(task==null)i.putExtra("open_today",true)else i.putExtra("open_calendar",true).putExtra("planner_task_id",task)
                else->i.putExtra("open_calendar",true).putExtra("calendar_date",(o.countdownDate?:AppTime.localDate()).toString()).putExtra("planner_task_id",task)
            }
            return PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        private fun settings(c:Context,id:Int)=PendingIntent.getActivity(c,id,Intent(c,DashboardConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        private fun action(c:Context,id:Int,o:DashboardOptions,s:FocusSession?):PendingIntent{
            val command=if(s==null)"START" else if(s.status==FocusStatus.RUNNING)"PAUSE" else "RESUME"
            val i=Intent(c,DashboardWidgetProvider::class.java).setAction(CONTROL)
                .setData(Uri.Builder().scheme("sepideh").authority("dashboard-action").appendPath(id.toString()).appendPath(command).appendPath(s?.id?:"idle").appendPath(s?.revision?.toString()?:"0").appendPath(o.hashCode().toString()).build())
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("command",command).putExtra("session",s?.id)
                .putExtra("revision",s?.revision?:-1L).putExtra("options",o.hashCode())
            return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        private suspend fun control(c:Context,i:Intent){
            val id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1)
            if(id !in ids(c))return
            val o=WidgetProfiles.dashboard(c,id)
            if(o.kind!=DashboardKind.FOCUS||o.hashCode()!=i.getIntExtra("options",0))return
            when(i.getStringExtra("command")){
                "START"->if(FocusRepository.active(c)==null)FocusRepository.start(c,o.focusPreset)
                "PAUSE","RESUME"->{
                    val session=i.getStringExtra("session")?:return
                    val revision=i.getLongExtra("revision",-1L)
                    if(revision<0)return
                    if(i.getStringExtra("command")=="PAUSE")FocusRepository.pauseNow(c,session,revision)
                    else FocusRepository.resumeNow(c,session,revision)
                }
            }
        }
        internal fun render(c:Context,id:Int,o:DashboardOptions,d:Data,w:Float,h:Float,appFa:Boolean,preview:Boolean=false):RemoteViews{
            val v=RemoteViews(c.packageName,R.layout.dashboard_widget);val fa=o.fa(appFa)
            val colors=WidgetDesignPolicy.colors(o.theme);val ink=colors.ink;val accent=ClockColors.safe(colors.accent,colors.background)
            val font=c.resources.configuration.fontScale.coerceAtLeast(1f)
            fun show(view:Int,visible:Boolean){v.setViewVisibility(view,if(visible)View.VISIBLE else View.GONE)}
            fun text(view:Int,value:String,size:Float,color:Int){v.setTextViewText(view,value);v.setTextColor(view,color);v.setTextViewTextSize(view,TypedValue.COMPLEX_UNIT_SP,size);show(view,value.isNotBlank())}
            v.setImageViewBitmap(R.id.dashboard_bg,FlipWidgetProvider.rounded(colors.background,22f,w,h,panel=true))
            v.setInt(R.id.dashboard_content,"setLayoutDirection",if(fa)View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR)
            text(R.id.dashboard_title,d.title,12f,accent)
            val s=d.session
            val controls=DashboardPolicy.canControl(w,h,font)
            val showConfig=controls&&o.showSettings
            val act=controls&&o.kind==DashboardKind.FOCUS&&!d.alarm
            val footer=showConfig||act
            show(R.id.dashboard_footer,footer)
            show(R.id.dashboard_settings,showConfig);v.setTextColor(R.id.dashboard_settings,ink)
            v.setContentDescription(R.id.dashboard_settings,if(fa)"تنظیمات این ویجت" else "Widget settings")
            text(R.id.dashboard_action,if(!act)"" else if(s==null)if(fa)"شروع" else "Start" else if(s.status==FocusStatus.RUNNING)if(fa)"مکث" else "Pause" else if(fa)"ادامه" else "Resume",13f,accent)
            val primarySize=minOf(28f,(w-16)/8f/font,(h-30-(if(footer)40 else 0))/1.5f/font).coerceAtLeast(10f)
            text(R.id.dashboard_primary,d.primary,primarySize,ink)
            show(R.id.dashboard_chrono,s!=null&&s.status==FocusStatus.RUNNING)
            if(s!=null){
                val remaining=s.current.durationMs?.minus(s.phaseMs)
                if(s.status==FocusStatus.RUNNING){
                    val base=s.clock.elapsed+(remaining?:-s.phaseMs)
                    v.setChronometer(R.id.dashboard_chrono,base,null,true)
                    v.setChronometerCountDown(R.id.dashboard_chrono,remaining!=null)
                    v.setTextColor(R.id.dashboard_chrono,ink)
                    v.setTextViewTextSize(R.id.dashboard_chrono,TypedValue.COMPLEX_UNIT_SP,primarySize)
                }else text(R.id.dashboard_primary,ir.clockapp.engine.tools.TimerMath.format(remaining?:s.phaseMs),primarySize,ink)
            }
            val rowIds=intArrayOf(R.id.dashboard_row_0,R.id.dashboard_row_1,R.id.dashboard_row_2,R.id.dashboard_row_3,R.id.dashboard_row_4)
            val reserved=if(d.primary.isNotBlank()||s!=null)primarySize*1.6f*font else 0f
            val rows=DashboardPolicy.rowCount(o,w,h-reserved,font,footer)
            rowIds.forEachIndexed{i,view->
                val line=d.lines.getOrNull(i)?.takeIf{i<rows}
                text(view,line?.text.orEmpty(),12f,ink)
                if(!preview)v.setOnClickPendingIntent(view,line?.let{open(c,id,o,it.task)})
            }
            if(!preview){
                v.setOnClickPendingIntent(R.id.dashboard_root,open(c,id,o))
                v.setOnClickPendingIntent(R.id.dashboard_settings,if(showConfig)settings(c,id)else null)
                v.setOnClickPendingIntent(R.id.dashboard_action,if(act)action(c,id,o,s)else null)
            }
            return v
        }
        private fun error(c:Context,id:Int,fa:Boolean)=RemoteViews(c.packageName,R.layout.dashboard_widget).apply{
            setImageViewBitmap(R.id.dashboard_bg,FlipWidgetProvider.rounded(0xff141820.toInt(),22f,180f,120f,panel=true))
            setTextViewText(R.id.dashboard_title,if(fa)"اطلاعات در دسترس نیست" else "Data unavailable")
            setTextColor(R.id.dashboard_title,0xfff3f5fa.toInt())
            setOnClickPendingIntent(R.id.dashboard_root,settings(c,id))
        }
    }
}
