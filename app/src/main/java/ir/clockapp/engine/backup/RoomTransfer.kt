package ir.clockapp.engine.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import ir.clockapp.core.database.*
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.planner.*
import ir.clockapp.engine.focus.*
import ir.clockapp.engine.habits.*
import ir.clockapp.engine.calendar.RecurrenceRule
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.concurrent.Callable

enum class LibrarySection { PLANS, FOCUS, PROGRESS, TIME_TOOLS }
data class LibraryResult(val inserted:Int,val unchanged:Int)
class LibraryConflict:IllegalStateException("Conflicting local records; selected library transaction rolled back")

/** Portable logical rows, never a raw SQLite file, schema or SQL supplied by a backup.
 * Exact column allowlists, typed model validation, bound values, FK checks and one transaction.
 * Operational tables (alarm journal, pending deliveries, active focus, migrations) are excluded. */
object RoomTransfer{
    private const val MAX_ROWS=120_000
    private const val MAX_TEXT=100_000
    private data class Table(val name:String,val section:LibrarySection,val fields:String,val keys:String,val cap:Int,
        val check:(Row)->Unit){
        val columns=fields.split(' ').map{it.substringBefore(':')}
        val types=fields.split(' ').map{it.substringAfter(':')}
        val pk=keys.split(' ')
    }
    private class Row(val t:Table,val a:JSONArray){
        init{
            require(a.length()==t.columns.size)
            for(i in t.columns.indices){
                val v=a.get(i);val type=t.types[i]
                if(v===JSONObject.NULL){require(type.endsWith("?"));continue}
                if(type.startsWith("s")){
                    require(v is String&&v.length<=MAX_TEXT)
                    if(t.columns[i] in setOf("payload","remindersJson","exceptionsJson","lapsJson"))BackupJsonGuard.checkDepth(v)
                }
                else {
                    require(v is Int||v is Long)
                    val l=(v as Number).toLong()
                    if(type.startsWith("i"))require(l in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong())
                    if(type.startsWith("b"))require(l in 0L..1L)
                }
            }
        }
        private fun at(k:String)=t.columns.indexOf(k).also{require(it>=0)}
        fun s(k:String)=a.getString(at(k))
        fun sn(k:String)=if(a.isNull(at(k)))null else s(k)
        fun l(k:String)=a.getLong(at(k))
        fun ln(k:String)=if(a.isNull(at(k)))null else l(k)
        fun i(k:String)=a.getInt(at(k))
        fun intn(k:String)=if(a.isNull(at(k)))null else i(k)
        fun b(k:String)=i(k)==1
        fun key()=t.pk.map{a.get(at(it)).toString()}
        fun values():ContentValues=ContentValues().apply{
            for(i in t.columns.indices){
                val k=t.columns[i];val v=a.get(i)
                when(v){JSONObject.NULL->putNull(k);is String->put(k,v);is Number->put(k,v.toLong());else->error("Unsupported cell")}
            }
        }
        fun disable(k:String)=a.put(at(k),0)
        fun set(k:String,v:String)=a.put(at(k),v)
    }
    private val plans=LibrarySection.PLANS
    private val focus=LibrarySection.FOCUS
    private val progress=LibrarySection.PROGRESS
    private val tools=LibrarySection.TIME_TOOLS
    private fun day(v:Long)=LocalDate.ofEpochDay(v).also{PlannerLimits.date(it)}
    private val tables=listOf(
        Table("planner_events",plans,"id:s title:s day:l startMinute:i? endMinute:i? notes:s category:s color:i repeat:s basis:s shortMonth:s untilDay:l? remindersJson:s remindersEnabled:b exceptionsJson:s interval:i weekdaysMask:i nthWeekday:i? allDayMinute:i","id",500){v->
            PlannerEventEntity(v.s("id"),v.s("title"),v.l("day"),v.intn("startMinute"),v.intn("endMinute"),v.s("notes"),v.s("category"),v.i("color"),v.s("repeat"),v.s("basis"),v.s("shortMonth"),v.ln("untilDay"),v.s("remindersJson"),v.b("remindersEnabled"),v.s("exceptionsJson"),v.i("interval"),v.i("weekdaysMask"),v.intn("nthWeekday"),v.i("allDayMinute")).model()
        },
        Table("planner_lists",plans,"id:s title:s kind:s color:i archivedAt:l?","id",1000){v->PlannerListEntity(v.s("id"),v.s("title"),v.s("kind"),v.i("color"),v.ln("archivedAt")).model()},
        Table("planner_tasks",plans,"id:s title:s notes:s listId:s? startDay:l? startMinute:i? dueDay:l? dueMinute:i? priority:i status:s estimateMinutes:i? createdAt:l updatedAt:l completedAt:l? archivedAt:l?","id",100000){v->
            PlannerTaskEntity(v.s("id"),v.s("title"),v.s("notes"),v.sn("listId"),v.ln("startDay"),v.intn("startMinute"),v.ln("dueDay"),v.intn("dueMinute"),v.i("priority"),v.s("status"),v.intn("estimateMinutes"),v.l("createdAt"),v.l("updatedAt"),v.ln("completedAt"),v.ln("archivedAt")).model()
        },
        Table("planner_subtasks",plans,"taskId:s id:s title:s done:b position:i","taskId id",MAX_ROWS){v->PlannerLimits.id(v.s("taskId"));PlannerSubtask(v.s("id"),v.s("title"),v.b("done"));require(v.i("position") in 0..100)},
        Table("planner_tags",plans,"taskId:s label:s","taskId label",MAX_ROWS){v->PlannerLimits.id(v.s("taskId"));require(v.s("label").let{it.isNotBlank()&&it==it.trim()&&it.length<=50})},
        Table("planner_task_reminders",plans,"taskId:s id:s anchor:s leadMinutes:i mode:s enabled:b","taskId id",MAX_ROWS){v->PlannerLimits.id(v.s("taskId"));PlannerTaskReminderEntity(v.s("taskId"),v.s("id"),v.s("anchor"),v.i("leadMinutes"),v.s("mode"),v.b("enabled")).model()},
        Table("planner_task_rules",plans,"taskId:s repeat:s interval:i weekdaysMask:i nthWeekday:i? basis:s shortMonth:s untilDay:l? allDayMinute:i","taskId",100000){v->
            PlannerLimits.id(v.s("taskId"));require(v.i("allDayMinute") in 0..1439)
            TaskRuleEntity(v.s("taskId"),v.s("repeat"),v.i("interval"),v.i("weekdaysMask"),v.intn("nthWeekday"),v.s("basis"),v.s("shortMonth"),v.ln("untilDay"),v.i("allDayMinute")).rule()
        },
        Table("planner_occurrences",plans,"taskId:s day:l status:s movedDay:l? changedAt:l","taskId day",MAX_ROWS){v->
            PlannerLimits.id(v.s("taskId"));day(v.l("day"));v.ln("movedDay")?.let(::day);require(v.l("changedAt")>=0)
            TaskOccurrenceEntity(v.s("taskId"),v.l("day"),v.s("status"),v.ln("movedDay"),v.l("changedAt")).model()
        },
        Table("habits",plans,"id:s title:s unit:s target:i period:s weekdays:i startDay:l solarMonth:b paused:b archived:b","id",1000){v->HabitEntity(v.s("id"),v.s("title"),v.s("unit"),v.i("target"),v.s("period"),v.i("weekdays"),v.l("startDay"),v.b("solarMonth"),v.b("paused"),v.b("archived")).model()},
        Table("habit_entries",plans,"habitId:s source:s sourceId:s day:l amount:i","habitId source sourceId",MAX_ROWS){v->HabitEntryEntity(v.s("habitId"),v.s("source"),v.s("sourceId"),v.l("day"),v.i("amount")).model()},
        Table("habit_rest",plans,"habitId:s day:l","habitId day",MAX_ROWS){v->PlannerLimits.id(v.s("habitId"));day(v.l("day"))},
        Table("focus_presets",focus,"id:s title:s payload:s","id",200){v->require(!v.s("id").startsWith("builtin-"));FocusPresetEntity(v.s("id"),v.s("title"),v.s("payload")).model()},
        Table("focus_history",focus,"id:s title:s startedAt:l finishedAt:l focusMs:l restMs:l status:s taskId:s? projectId:s? habitId:s? payload:s","id",100000){v->
            require(v.l("focusMs")>=0&&v.l("restMs")>=0&&v.l("finishedAt")>=0)
            FocusHistoryEntity(v.s("id"),v.s("title"),v.l("startedAt"),v.l("finishedAt"),v.l("focusMs"),v.l("restMs"),v.s("status"),v.sn("taskId"),v.sn("projectId"),v.sn("habitId"),v.s("payload")).model()
        },
        Table("activity_events",progress,"id:s kind:s sourceId:s occurrenceId:s at:l day:l value:l onTime:b active:b","id",MAX_ROWS){v->
            val e=ActivityEventEntity(v.s("id"),v.s("kind"),v.s("sourceId"),v.s("occurrenceId"),v.l("at"),v.l("day"),v.l("value"),v.b("onTime"),v.b("active")).model()
            require(e.id==v.s("id"))
        },
        Table("xp_ledger",progress,"eventId:s catalogVersion:i points:i","eventId",MAX_ROWS){v->require(v.s("eventId").isNotBlank()&&v.i("catalogVersion")==ActivityCatalog.VERSION&&v.i("points") in 0..12)},
        Table("activity_preferences",progress,"slot:i enabled:b notifications:b enabledSince:l","slot",1){v->require(v.i("slot")==1&&v.l("enabledSince")>=0)},
        Table("mission_definitions",progress,"metric:s cycle:s target:i weekdays:i solarMonth:b enabled:b sourceId:s?","metric",5){v->
            MissionDefinitionEntity(v.s("metric"),v.s("cycle"),v.i("target"),v.i("weekdays"),v.b("solarMonth"),v.b("enabled"),v.sn("sourceId")).model()
        },
        Table("mission_periods",progress,"id:s metric:s cycle:s target:i weekdays:i solarMonth:b sourceId:s? catalogVersion:i zoneId:s firstDay:l lastDay:l startAt:l endAt:l acceptedAt:l decision:s declinedAt:l?","id",50000){v->
            require(v.i("catalogVersion")==MissionCatalog.VERSION)
            MissionPeriodEntity(v.s("id"),v.s("metric"),v.s("cycle"),v.i("target"),v.i("weekdays"),v.b("solarMonth"),v.sn("sourceId"),v.i("catalogVersion"),v.s("zoneId"),v.l("firstDay"),v.l("lastDay"),v.l("startAt"),v.l("endAt"),v.l("acceptedAt"),v.s("decision"),v.ln("declinedAt")).model()
        },
        Table("mission_rest",progress,"periodId:s day:l","periodId day",MAX_ROWS){v->require(v.s("periodId").isNotBlank());day(v.l("day"))},
        Table("timer_presets",tools,"id:s name:s duration:l volume:i vibrate:b","id",1000){v->TimerPresetEntity(v.s("id"),v.s("name"),v.l("duration"),v.i("volume"),v.b("vibrate")).model()},
        Table("stopwatch_records",tools,"id:s title:s recordedAt:l duration:l lapsJson:s","id",10000){v->StopwatchRecordEntity(v.s("id"),v.s("title"),v.l("recordedAt"),v.l("duration"),v.s("lapsJson")).model()}
    )
    private fun readRow(c:Cursor,t:Table):JSONArray=JSONArray().apply{
        t.columns.indices.forEach{i->put(if(c.isNull(i))JSONObject.NULL else if(t.types[i].startsWith("s"))c.getString(i)else c.getLong(i))}
    }
    private fun columns(t:Table)=t.columns.joinToString(","){"`$it`"}
    private fun count(db:SupportSQLiteDatabase,t:Table)=db.query("SELECT COUNT(*) FROM `${t.name}`").use{it.moveToFirst();it.getInt(0)}
    fun snapshot(db:ClockDatabase,selected:Set<LibrarySection> = LibrarySection.entries.toSet()):JSONObject=db.runInTransaction(Callable{
        val sql=db.openHelper.writableDatabase;val out=JSONObject();var total=0;var approx=0L
        tables.forEach{t->
            val rows=JSONArray()
            if(t.section !in selected){out.put(t.name,rows);return@forEach}
            sql.query("SELECT ${columns(t)} FROM `${t.name}` ORDER BY "+t.pk.joinToString(","){"`$it`"}).use{c->
                while(c.moveToNext()){
                    require(++total<=MAX_ROWS&&rows.length()<t.cap){"Library exceeds portable row limit"}
                    val a=readRow(c,t);val v=Row(t,a);t.check(v)
                    approx+=a.toString().toByteArray(Charsets.UTF_8).size+1L
                    require(approx<=TransferCrypto.MAX_PLAIN){"Library exceeds backup byte limit"}
                    rows.put(a)
                }
            }
            out.put(t.name,rows)
        };out
    })
    fun counts(data:JSONObject):Map<LibrarySection,Int> = LibrarySection.entries.associateWith{s->tables.filter{it.section==s}.sumOf{data.getJSONArray(it.name).length()}}
    private fun rows(data:JSONObject,t:Table):List<Row>{
        val a=data.getJSONArray(t.name);require(a.length()<=t.cap)
        val keys=HashSet<List<String>>()
        return List(a.length()){i->Row(t,a.getJSONArray(i)).also{v->require(keys.add(v.key()));t.check(v)}}
    }
    fun validate(data:JSONObject){
        require(data.keys().asSequence().toSet()==tables.map{it.name}.toSet())
        require(tables.sumOf{data.getJSONArray(it.name).length().toLong()}<=MAX_ROWS)
        val indexed=tables.associate{t->t.name to rows(data,t)}
        fun list(name:String)=indexed.getValue(name)
        fun ids(name:String,key:String)=list(name).map{it.s(key)}.toHashSet()
        val tasks=ids("planner_tasks","id");val lists=ids("planner_lists","id");val habits=ids("habits","id");val periods=ids("mission_periods","id")
        require(list("planner_tasks").all{it.sn("listId")==null||it.sn("listId") in lists})
        for(name in listOf("planner_subtasks","planner_tags","planner_task_reminders","planner_task_rules","planner_occurrences"))
            require(list(name).all{it.s("taskId") in tasks})
        for(name in listOf("habit_entries","habit_rest"))require(list(name).all{it.s("habitId") in habits})
        require(list("mission_rest").all{it.s("periodId") in periods})
        val habitMap=list("habits").associateBy{it.s("id")}
        list("habit_entries").forEach{v->
            val unit=HabitUnit.valueOf(habitMap.getValue(v.s("habitId")).s("unit"))
            val amount=v.i("amount");val source=HabitSource.valueOf(v.s("source"))
            require(amount<=if(unit==HabitUnit.COUNT)100000 else 31*86400)
            require(source!=HabitSource.TASK||unit==HabitUnit.COUNT&&amount in 0..1)
            require(source!=HabitSource.FOCUS||unit==HabitUnit.TIME||amount in 0..1)
        }
        val rules=list("planner_task_rules").associateBy{it.s("taskId")}
        val reminders=list("planner_task_reminders").groupBy{it.s("taskId")}
        val subtasks=list("planner_subtasks").groupBy{it.s("taskId")}
        val tags=list("planner_tags").groupBy{it.s("taskId")}
        list("planner_tasks").forEach{v->
            val task=PlannerTaskEntity(v.s("id"),v.s("title"),v.s("notes"),v.sn("listId"),v.ln("startDay"),v.intn("startMinute"),v.ln("dueDay"),v.intn("dueMinute"),v.i("priority"),v.s("status"),v.intn("estimateMinutes"),v.l("createdAt"),v.l("updatedAt"),v.ln("completedAt"),v.ln("archivedAt")).model()
            val rule=rules[task.id]
            val recurrence=rule?.let{q->TaskRuleEntity(q.s("taskId"),q.s("repeat"),q.i("interval"),q.i("weekdaysMask"),q.intn("nthWeekday"),q.s("basis"),q.s("shortMonth"),q.ln("untilDay"),q.i("allDayMinute")).rule()}?:RecurrenceRule()
            TaskDetails(task,subtasks[task.id].orEmpty().map{PlannerSubtask(it.s("id"),it.s("title"),it.b("done"))},
                tags[task.id].orEmpty().map{it.s("label")}.toSet(),
                reminders[task.id].orEmpty().map{PlannerTaskReminderEntity(it.s("taskId"),it.s("id"),it.s("anchor"),it.i("leadMinutes"),it.s("mode"),it.b("enabled")).model()},
                recurrence,rule?.i("allDayMinute")?:540)
        }
        val activity=list("activity_events").associateBy{it.s("id")}
        require(ids("xp_ledger","eventId")==activity.keys)
        list("xp_ledger").forEach{v->
            val a=activity.getValue(v.s("eventId"))
            val event=ActivityEvent(ActivityKind.valueOf(a.s("kind")),a.s("sourceId"),a.s("occurrenceId"),a.l("at"),day(a.l("day")),a.l("value"),a.b("onTime"))
            require(if(event.kind==ActivityKind.HABIT)v.i("points") in setOf(0,3)else v.i("points")==ActivityCatalog.points(event))
        }
        require(list("mission_periods").map{it.s("metric") to it.l("startAt")}.distinct().size==list("mission_periods").size)
        for((name,cap) in listOf("planner_subtasks" to 100,"planner_tags" to 20,"planner_task_reminders" to 20,"planner_occurrences" to 10000))
            require(list(name).groupingBy{it.s("taskId")}.eachCount().values.all{it<=cap})
    }
    private fun normalized(t:Table,v:Row):Row{
        val copy=Row(t,JSONArray(v.a.toString()))
        when(t.name){
            "planner_events"->copy.disable("remindersEnabled")
            "planner_task_reminders"->copy.disable("enabled")
            "activity_preferences"->copy.disable("notifications")
            "focus_presets","focus_history"->{
                val j=JSONObject(copy.s("payload"))
                val p=if(t.name=="focus_history")j.getJSONObject("preset")else j
                p.optJSONObject("sound")?.put("uri",JSONObject.NULL)
                copy.set("payload",j.toString())
            }
        }
        t.check(copy);return copy
    }
    private fun equivalent(t:Table,a:Row,b:Row)=normalized(t,a).a.toString()==normalized(t,b).a.toString()
    /** Existing identical rows are skipped; conflicting IDs abort the entire selected library write.
     * No REPLACE, no destructive clearing. Imported reminders/achievement alerts never auto-activate. */
    fun restore(db:ClockDatabase,data:JSONObject,selected:Set<LibrarySection>):LibraryResult{
        validate(data)
        return db.runInTransaction(Callable{
            val sql=db.openHelper.writableDatabase;var inserted=0;var same=0
            tables.filter{it.section in selected}.forEach{t->
                var size=count(sql,t)
                rows(data,t).forEach{source->
                    val v=normalized(t,source)
                    val existing=sql.query("SELECT ${columns(t)} FROM `${t.name}` WHERE "+t.pk.joinToString(" AND "){"`$it`=?"},v.key().map{it as Any}.toTypedArray()).use{c->if(c.moveToFirst())Row(t,readRow(c,t))else null}
                    if(existing!=null){
                        if(t.name!="activity_preferences"&&!equivalent(t,existing,v))throw LibraryConflict()
                        same++
                    }else{
                        require(size<t.cap){"Destination library capacity exceeded"}
                        val values=v.values()
                        if(t.name=="activity_preferences"&&v.b("enabled"))values.put("enabledSince",maxOf(v.l("enabledSince"),System.currentTimeMillis()))
                        check(sql.insert(t.name,SQLiteDatabase.CONFLICT_ABORT,values)!=-1L)
                        inserted++;size++
                    }
                }
            }
            for((name,cap) in listOf("planner_subtasks" to 100,"planner_tags" to 20,"planner_task_reminders" to 20,"planner_occurrences" to 10000))
                sql.query("SELECT taskId FROM $name GROUP BY taskId HAVING COUNT(*)>$cap LIMIT 1").use{require(!it.moveToFirst()){"Destination task capacity exceeded"}}
            sql.query("SELECT habitId FROM habit_entries GROUP BY habitId HAVING COUNT(*)>100000 LIMIT 1").use{require(!it.moveToFirst()){"Destination habit capacity exceeded"}}
            sql.query("PRAGMA foreign_key_check").use{require(!it.moveToFirst()){"Foreign key mismatch"}}
            LibraryResult(inserted,same)
        })
    }
}
