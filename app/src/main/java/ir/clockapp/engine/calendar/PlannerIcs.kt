package ir.clockapp.engine.calendar

import ir.clockapp.engine.planner.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.security.MessageDigest
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Conservative iCalendar interchange. Unsupported semantics are reported, never guessed.
 * No external URL, attendee, attachment, or alarm action is executed. */
object PlannerIcs {
    const val MAX_BYTES=4*1024*1024
    const val MAX_ITEMS=2000
    data class Issue(val component:Int,val code:String)
    data class Preview(val events:List<PlannerEvent>,val tasks:List<TaskDetails>,val issues:List<Issue>)
    data class Export(val text:String,val events:Int,val tasks:Int,val issues:List<Issue>)
    private data class Property(val name:String,val params:Map<String,String>,val value:String)
    private data class Civil(val date:LocalDate,val minute:Int?)
    private val dateFormat=DateTimeFormatter.BASIC_ISO_DATE
    private val stampFormat=DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)
    private val dayNames=listOf("MO","TU","WE","TH","FR","SA","SU")
    private val nativeId=Regex("[A-Za-z0-9_-]{1,160}")
    private fun fail(code:String):Nothing=throw IllegalArgumentException(code)
    private fun need(ok:Boolean,code:String){if(!ok)fail(code)}
    private fun hash(value:String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray(StandardCharsets.UTF_8)).joinToString(""){"%02x".format(Locale.ROOT,it.toInt() and 255)}
    private fun id(uid:String,kind:String):String{
        val suffix="@sepideh.local"
        val prefix="sepideh-$kind-"
        if(uid.startsWith(prefix)&&uid.endsWith(suffix)){
            val candidate=uid.removePrefix(prefix).removeSuffix(suffix)
            if(nativeId.matches(candidate))return candidate
        }
        return "ics-"+hash("$kind/$uid")
    }
    private fun uid(id:String,kind:String)="sepideh-$kind-"+(if(nativeId.matches(id))id else hash(id))+"@sepideh.local"
    private fun property(line:String):Property{
        // Parameters with quoted colons or semicolons are not supported; reject their components.
        val at=line.indexOf(':');need(at>0,"invalid property")
        val head=line.substring(0,at).split(';')
        val params=head.drop(1).associate{p->
            val i=p.indexOf('=');need(i>0,"invalid parameter")
            p.substring(0,i).uppercase(Locale.ROOT) to p.substring(i+1).trim('"')
        }
        return Property(head.first().uppercase(Locale.ROOT),params,line.substring(at+1))
    }
    private fun text(v:String):String{
        val out=StringBuilder();var i=0
        while(i<v.length){
            val c=v[i++]
            if(c!='\\'){out.append(c);continue}
            need(i<v.length,"invalid text escape")
            out.append(when(val n=v[i++]){'n','N'->'\n';'\\',',',';'->n;else->fail("unsupported text escape")})
        }
        return out.toString()
    }
    private fun escape(v:String)=v.replace("\\","\\\\").replace("\r\n","\n").replace("\r","\n").replace("\n","\\n").replace(";","\\;").replace(",","\\,")
    private fun parseCivil(p:Property,zone:ZoneId,recurring:Boolean):Civil{
        need(p.params.keys.all{it in setOf("VALUE","TZID")},"unsupported date parameter")
        if(p.params["VALUE"]=="DATE"||p.value.matches(Regex("[0-9]{8}"))){
            need(p.params["TZID"]==null&&(p.params["VALUE"]==null||p.params["VALUE"]=="DATE"),"invalid date parameter")
            return Civil(LocalDate.parse(p.value,dateFormat),null)
        }
        val utc=p.value.endsWith("Z")
        val tz=p.params["TZID"]
        need(!(utc&&tz!=null),"conflicting timezone")
        need(p.params["VALUE"]==null||p.params["VALUE"]=="DATE-TIME","unsupported date value")
        val dt=LocalDateTime.parse(p.value.removeSuffix("Z"),stampFormat)
        need(dt.second==0,"sub-minute time unsupported")
        val local=if(utc||tz!=null){
            val source=if(utc)ZoneOffset.UTC else ZoneId.of(tz)
            need(!recurring||source==zone,"recurring timezone not local")
            need(source.rules.getValidOffsets(dt).size==1,"ambiguous or nonexistent source time")
            dt.atZone(source).withZoneSameInstant(zone).toLocalDateTime()
        }else dt
        need(local.second==0,"sub-minute local time unsupported")
        return Civil(local.toLocalDate(),local.hour*60+local.minute)
    }
    private fun recurrence(p:Property?,anchor:Civil,zone:ZoneId):RecurrenceRule{
        if(p==null)return RecurrenceRule()
        val pairs=p.value.uppercase(Locale.ROOT).split(';').map{part->
            val a=part.split('=',limit=2);need(a.size==2,"invalid recurrence");a[0] to a[1]}
        need(pairs.map{it.first}.distinct().size==pairs.size,"duplicate recurrence key")
        val r=pairs.toMap()
        need(r.keys.all{it in setOf("FREQ","INTERVAL","UNTIL","BYDAY","WKST")},"unsupported recurrence rule")
        need(r["WKST"]==null||r["WKST"]=="MO","non-Monday recurrence week")
        val repeat=when(r["FREQ"]){"DAILY"->EventRepeat.DAILY;"WEEKLY"->EventRepeat.WEEKLY;"MONTHLY"->EventRepeat.MONTHLY;"YEARLY"->EventRepeat.YEARLY;else->fail("unsupported frequency")}
        val interval=r["INTERVAL"]?.toInt()?:1
        val until=r["UNTIL"]?.let{u->
            val x=parseCivil(Property("UNTIL",emptyMap(),u),zone,false)
            // Date-only UNTIL is inclusive. Timed UNTIL before the local start excludes that day.
            if(x.minute!=null&&anchor.minute!=null&&x.minute<anchor.minute)x.date.minusDays(1)else x.date
        }
        var mask=0;var nth:Int?=null
        r["BYDAY"]?.let{value->
            if(repeat==EventRepeat.WEEKLY){
                value.split(',').forEach{d->val index=dayNames.indexOf(d);need(index>=0,"unsupported weekday");mask=mask or (1 shl index)}
            }else if(repeat==EventRepeat.MONTHLY){
                val m=Regex("(-1|[1-5])([A-Z]{2})").matchEntire(value)?:fail("unsupported monthly BYDAY")
                need(dayNames[anchor.date.dayOfWeek.value-1]==m.groupValues[2],"weekday differs from anchor")
                nth=m.groupValues[1].toInt()
            }else fail("unsupported BYDAY")
        }
        val rule=RecurrenceRule(repeat,interval,mask,nth,RepeatCalendar.GREGORIAN,ShortMonthRule.SKIP,until)
        need(RecurrencePolicy.occurs(anchor.date,rule,anchor.date),"start does not match recurrence")
        return rule
    }
    private fun one(props:List<Property>,name:String):Property?{
        val rows=props.filter{it.name==name};need(rows.size<=1,"duplicate $name");return rows.firstOrNull()
    }
    fun parse(raw:String,zone:ZoneId,now:Long):Preview{
        need(raw.toByteArray(StandardCharsets.UTF_8).size<=MAX_BYTES,"file too large")
        val lines=mutableListOf<String>()
        raw.removePrefix("\uFEFF").replace("\r\n","\n").replace('\r','\n').split('\n').forEach{line->
            if(line.startsWith(' ')||line.startsWith('\t')){
                need(lines.isNotEmpty(),"orphan continuation")
                lines[lines.lastIndex]+=line.substring(1)
            }else if(line.isNotEmpty())lines+=line
            need((lines.lastOrNull()?.length?:0)<=65536,"line too long")
        }
        need(lines.firstOrNull()?.equals("BEGIN:VCALENDAR",true)==true&&lines.lastOrNull()?.equals("END:VCALENDAR",true)==true,"invalid VCALENDAR")
        val events=mutableListOf<PlannerEvent>();val tasks=mutableListOf<TaskDetails>();val issues=mutableListOf<Issue>()
        var versionSeen=false
        val seen=mutableSetOf<String>()
        var kind:String?=null;val nested=ArrayDeque<String>();var component=0;var props=mutableListOf<Property>();var invalid=false;var alarms=false
        fun issue(code:String){issues+=Issue(component,code)}
        fun finish(k:String){
            if(k !in setOf("VEVENT","VTODO")){issue("unsupported component");return}
            if(invalid){issue("invalid property");return}
            try{
                val uid=one(props,"UID")?.value?:fail("missing UID")
                need(uid.isNotBlank()&&uid.length<=1000,"invalid UID")
                val localId=id(uid,k)
                need("$k/$localId" !in seen,"duplicate UID")
                need(props.none{it.name in setOf("RECURRENCE-ID","RDATE","DURATION","EXRULE")},"unsupported occurrence or duration")
                need(one(props,"STATUS")?.value?.uppercase(Locale.ROOT)!="CANCELLED"||k=="VTODO","cancelled event")
                val title=text(one(props,"SUMMARY")?.value?:fail("missing summary"))
                val notes=text(one(props,"DESCRIPTION")?.value?:"")
                val recurring=one(props,"RRULE")!=null
                // VTIMEZONE definitions can override even familiar IANA names; no custom TZ evaluation.
                need(props.none{it.name in setOf("DTSTART","DTEND","DUE","EXDATE")&&it.params.containsKey("TZID")}||lines.none{it.equals("BEGIN:VTIMEZONE",true)},"custom timezone unsupported")
                val start=one(props,"DTSTART")?.let{parseCivil(it,zone,recurring)}
                if(props.any{it.name !in setOf("UID","SUMMARY","DESCRIPTION","DTSTART","DTEND","DUE","RRULE","EXDATE","DTSTAMP","STATUS","PRIORITY","COMPLETED","CREATED","LAST-MODIFIED","SEQUENCE","TRANSP")})issue("extra properties omitted")
                if(alarms)issue("alarms omitted and disabled")
                if(props.any{it.name in setOf("DTSTART","DTEND","DUE")&&(it.value.endsWith("Z")||"TZID" in it.params)})issue("timezone converted to local civil time")
                if(k=="VEVENT"){
                    val a=start?:fail("missing DTSTART")
                    val end=one(props,"DTEND")?.let{parseCivil(it,zone,recurring)}
                    val endMinute=if(end==null)null else if(a.minute==null){
                        need(end.minute==null&&end.date==a.date.plusDays(1),"multi-day all-day event unsupported");null
                    }else{
                        need(end.minute!=null,"mixed event date types")
                        if(end.date==a.date)end.minute else if(end.date==a.date.plusDays(1)&&end.minute==0)1440 else fail("multi-day timed event unsupported")
                    }
                    val rule=recurrence(one(props,"RRULE"),a,zone)
                    val exclusions=props.filter{it.name=="EXDATE"}.flatMap{p->p.value.split(',').map{v->
                        val d=parseCivil(p.copy(value=v),zone,recurring);need(d.minute==a.minute,"exception time differs from start");d.date
                    }}.toSet()
                    events+=PlannerEvent(localId,title,a.date,a.minute,endMinute,notes,repeat=rule.repeat,basis=rule.basis,
                        shortMonth=rule.shortMonth,until=rule.until,remindersEnabled=false,exceptions=exclusions,
                        interval=rule.interval,weekdaysMask=rule.weekdaysMask,nthWeekday=rule.nthWeekday)
                }else{
                    need(!recurring&&props.none{it.name=="EXDATE"},"recurring task unsupported")
                    val due=one(props,"DUE")?.let{parseCivil(it,zone,false)}
                    val status=when(one(props,"STATUS")?.value?.uppercase(Locale.ROOT)){
                        "COMPLETED"->TaskStatus.COMPLETED;"IN-PROCESS"->TaskStatus.IN_PROGRESS;"CANCELLED"->TaskStatus.CANCELLED
                        null,"NEEDS-ACTION"->TaskStatus.OPEN;else->fail("unsupported task status")
                    }
                    val priority=when(one(props,"PRIORITY")?.value?.toInt()?:0){0->TaskPriority.NONE;in 1..4->TaskPriority.HIGH;5->TaskPriority.MEDIUM;in 6..9->TaskPriority.LOW;else->fail("invalid priority")}
                    val stamp=one(props,"COMPLETED")?.value?.let{v->need(v.endsWith("Z"),"completion must be UTC");LocalDateTime.parse(v.removeSuffix("Z"),stampFormat).toInstant(ZoneOffset.UTC).toEpochMilli()}
                    val completed=if(status==TaskStatus.COMPLETED)stamp?:now else null
                    need(completed==null||completed in 0..now,"invalid completion time")
                    if(status==TaskStatus.COMPLETED&&stamp==null)issue("completion date set to import date")
                    tasks+=TaskDetails(PlannerTask(localId,title,notes,startDate=start?.date,startMinute=start?.minute,dueDate=due?.date,dueMinute=due?.minute,
                        priority=priority,status=status,createdAt=completed?:now,updatedAt=now,completedAt=completed))
                }
                seen+="$k/$localId"
            }catch(e:Exception){issue(if(e is IllegalArgumentException&&e.message in knownErrors)e.message!! else "unsupported or invalid values")}
        }
        for(line in lines.drop(1).dropLast(1)){
            val upper=line.uppercase(Locale.ROOT)
            if(upper.startsWith("BEGIN:")){
                if(kind==null){
                    kind=upper.substringAfter(':');component++;need(component<=MAX_ITEMS,"too many components")
                    nested.clear();props=mutableListOf();invalid=false;alarms=false
                }else{nested.addLast(upper.substringAfter(':'));if(upper=="BEGIN:VALARM")alarms=true else invalid=true}
            }else if(upper.startsWith("END:")){
                if(nested.isNotEmpty()){need(upper=="END:"+nested.removeLast(),"mismatched nested component")}
                else{
                    val k=kind?:fail("unexpected END")
                    need(upper=="END:$k","mismatched component")
                    finish(k);kind=null
                }
            }else if(kind!=null&&nested.isEmpty()){
                try{props+=property(line)}catch(_:Exception){invalid=true}
            }else if(kind==null){
                val p=property(line)
                if(p.name=="VERSION"){need(!versionSeen&&p.value=="2.0","unsupported calendar version");versionSeen=true}
                if(p.name=="METHOD")need(p.value.uppercase(Locale.ROOT)=="PUBLISH","unsupported calendar method")
                if(p.name=="CALSCALE")need(p.value.uppercase(Locale.ROOT)=="GREGORIAN","unsupported calendar scale")
            }
        }
        need(kind==null&&nested.isEmpty(),"unfinished component")
        need(versionSeen,"missing calendar version")
        return Preview(events,tasks,issues)
    }
    private val knownErrors=setOf("invalid property","missing UID","invalid UID","duplicate UID","unsupported occurrence or duration","cancelled event",
        "missing summary","missing DTSTART","multi-day all-day event unsupported","mixed event date types","multi-day timed event unsupported","exception time differs from start",
        "recurring task unsupported","unsupported recurrence rule","non-Monday recurrence week","unsupported frequency","unsupported weekday","unsupported monthly BYDAY",
        "weekday differs from anchor","unsupported BYDAY","start does not match recurrence","recurring timezone not local","ambiguous or nonexistent source time",
        "unsupported date parameter","custom timezone unsupported","sub-minute time unsupported","sub-minute local time unsupported","unsupported task status","invalid priority","invalid completion time")
    private fun civil(name:String,date:LocalDate,minute:Int?)=if(minute==null)"$name;VALUE=DATE:"+date.format(dateFormat)
        else "$name:"+date.atStartOfDay().plusMinutes(minute.toLong()).format(stampFormat)
    private fun rule(e:PlannerEvent):String?{
        if(e.repeat==EventRepeat.NONE)return null
        need(e.repeat in setOf(EventRepeat.DAILY,EventRepeat.WEEKLY)||e.basis==RepeatCalendar.GREGORIAN,"solar recurrence unsupported in ICS")
        need(e.repeat !in setOf(EventRepeat.MONTHLY,EventRepeat.YEARLY)||e.nthWeekday!=null||e.shortMonth==ShortMonthRule.SKIP||e.date.dayOfMonth<=28,"short-month clamp unsupported in ICS")
        need(e.nthWeekday==null||e.repeat==EventRepeat.MONTHLY,"yearly nth weekday unsupported in ICS")
        need(RecurrencePolicy.occurs(e.date,e.rule(),e.date),"start does not match recurrence")
        val out=mutableListOf("FREQ="+e.repeat.name,"INTERVAL="+e.interval)
        if(e.repeat==EventRepeat.WEEKLY){
            out+="WKST=MO"
            if(e.weekdaysMask!=0)out+="BYDAY="+dayNames.filterIndexed{i,_->e.weekdaysMask and (1 shl i)!=0}.joinToString(",")
        }
        e.nthWeekday?.let{out+="BYDAY="+it+dayNames[e.date.dayOfWeek.value-1]}
        e.until?.let{out+="UNTIL="+if(e.startMinute==null)it.format(dateFormat)else it.atStartOfDay().plusMinutes(requireNotNull(e.startMinute).toLong()).format(stampFormat)}
        return "RRULE:"+out.joinToString(";")
    }
    private fun fold(line:String):String{
        val out=StringBuilder();var bytes=0;var i=0
        while(i<line.length){
            val cp=line.codePointAt(i);val value=String(Character.toChars(cp));val n=value.toByteArray(StandardCharsets.UTF_8).size
            if(bytes+n>75){out.append("\r\n ");bytes=1}
            out.append(value);bytes+=n;i+=Character.charCount(cp)
        }
        return out.toString()
    }
    fun export(events:List<PlannerEvent>,tasks:List<TaskDetails>,now:Long):Export{
        need(events.size+tasks.size<=MAX_ITEMS,"too many components")
        val lines=mutableListOf("BEGIN:VCALENDAR","VERSION:2.0","PRODID:-//Sepideh//Planner//EN","CALSCALE:GREGORIAN")
        val stamp=Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).toLocalDateTime().format(stampFormat)+"Z"
        val issues=mutableListOf<Issue>();var ec=0;var tc=0
        events.forEachIndexed{i,e->
            try{
                val rr=rule(e)
                val part=mutableListOf("BEGIN:VEVENT","UID:"+uid(e.id,"VEVENT"),"DTSTAMP:$stamp","SUMMARY:"+escape(e.title),"DESCRIPTION:"+escape(e.notes),civil("DTSTART",e.date,e.startMinute))
                if(e.startMinute==null)part+=civil("DTEND",e.date.plusDays(1),null)
                else e.endMinute?.let{part+=civil("DTEND",e.date,it)}
                rr?.let{part+=it}
                e.exceptions.sorted().forEach{part+=civil("EXDATE",it,e.startMinute)}
                if(e.reminders.isNotEmpty()||e.category!=EventCategory.EVENT||e.color!=0xff7861c7.toInt()||e.allDayMinute!=540)issues+=Issue(i+1,"event reminders or local appearance omitted")
                lines+=part;lines+="END:VEVENT";ec++
            }catch(e:Exception){issues+=Issue(i+1,"event not representable: "+(e.message?.takeIf{it in setOf("solar recurrence unsupported in ICS","short-month clamp unsupported in ICS","yearly nth weekday unsupported in ICS","start does not match recurrence")}?: "invalid recurrence"))}
        }
        tasks.forEachIndexed{i,d->
            val n=events.size+i+1;val t=d.task
            if(d.recurrence.repeat!=EventRepeat.NONE||t.archivedAt!=null){issues+=Issue(n,"recurring or archived task omitted");return@forEachIndexed}
            val part=mutableListOf("BEGIN:VTODO","UID:"+uid(t.id,"VTODO"),"DTSTAMP:$stamp","SUMMARY:"+escape(t.title),"DESCRIPTION:"+escape(t.notes))
            t.startDate?.let{part+=civil("DTSTART",it,t.startMinute)}
            t.dueDate?.let{part+=civil("DUE",it,t.dueMinute)}
            part+="STATUS:"+when(t.status){TaskStatus.OPEN->"NEEDS-ACTION";TaskStatus.IN_PROGRESS->"IN-PROCESS";TaskStatus.COMPLETED->"COMPLETED";TaskStatus.CANCELLED->"CANCELLED"}
            part+="PRIORITY:"+when(t.priority){TaskPriority.NONE->0;TaskPriority.HIGH->1;TaskPriority.MEDIUM->5;TaskPriority.LOW->9}
            t.completedAt?.let{part+="COMPLETED:"+Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDateTime().format(stampFormat)+"Z"}
            if(d.reminders.isNotEmpty()||d.tags.isNotEmpty()||d.subtasks.isNotEmpty()||t.listId!=null||t.estimateMinutes!=null)issues+=Issue(n,"task local details omitted")
            lines+=part;lines+="END:VTODO";tc++
        }
        lines+="END:VCALENDAR"
        val raw=lines.joinToString("\r\n",postfix="\r\n",transform=::fold)
        need(raw.toByteArray(StandardCharsets.UTF_8).size<=MAX_BYTES,"export too large")
        return Export(raw,ec,tc,issues)
    }
}
