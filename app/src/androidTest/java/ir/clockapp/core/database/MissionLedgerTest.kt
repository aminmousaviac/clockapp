package ir.clockapp.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.planner.PlannerRepository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.*

@RunWith(AndroidJUnit4::class)
class MissionLedgerTest{
    private val date=LocalDate.of(2026,12,16)
    private val zone=ZoneOffset.UTC
    private fun at(hour:Int)=date.atTime(hour,0).atZone(zone).toInstant().toEpochMilli()
    @Test fun actualEvidenceCutoffRestAndRevocation(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            val p=requireNotNull(MissionPolicy.open(MissionCatalog.defaults(MissionMetric.TASKS).copy(enabled=true),at(10),zone,null))
            db.missions().insert(MissionPeriodEntity.from(p))
            db.activity().savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=at(8)))
            val old=ActivityEvent(ActivityKind.TASK,"old","single",at(9),date)
            val e=ActivityEvent(ActivityKind.TASK,"new","single",at(11),date)
            PlannerRepository.tx(db){ActivityRepository.record(db,old);repeat(4){ActivityRepository.record(db,e)}}
            fun current()=PlannerRepository.tx(db){MissionRepository.progress(db,requireNotNull(db.missions().period(p.id)).model(),at(14))}
            assertEquals(1L,current().value)
            db.missions().rest(MissionRestEntity(p.id,date.toEpochDay()))
            assertEquals(MissionState.REST,current().state)
            db.missions().unRest(p.id,date.toEpochDay())
            db.missions().decline(p.id,at(12))
            PlannerRepository.tx(db){ActivityRepository.record(db,e.copy(sourceId="later",at=at(13)))}
            assertEquals(1L,current().value);assertEquals(MissionState.DECLINED,current().state)
            PlannerRepository.tx(db){ActivityRepository.revoke(db,ActivityKind.TASK,"new","single")}
            assertEquals(0L,current().value)
        }finally{db.close()}
    }
    @Test fun wakeMetricRequiresTargetAndSelectedSource(){
        val db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,ClockDatabase::class.java).build()
        try{
            val d=MissionCatalog.defaults(MissionMetric.WAKE_DAYS).copy(enabled=true,sourceId="a")
            val p=requireNotNull(MissionPolicy.open(d,at(7),zone,null))
            db.missions().insert(MissionPeriodEntity.from(p))
            db.activity().savePreferences(ActivityPreferencesEntity(enabled=true,notifications=false,enabledSince=at(6)))
            val rows=listOf(ActivityEvent(ActivityKind.WAKE,"a","late",at(8),date,onTime=false),
                ActivityEvent(ActivityKind.WAKE,"b","early",at(8),date,onTime=true))
            PlannerRepository.tx(db){rows.forEach{ActivityRepository.record(db,it)}}
            assertEquals(0L,MissionRepository.progress(db,p,at(10)).value)
            PlannerRepository.tx(db){ActivityRepository.record(db,ActivityEvent(ActivityKind.WAKE,"a","correct",at(9),date,onTime=true))}
            assertEquals(1L,MissionRepository.progress(db,p,at(10)).value)
        }finally{db.close()}
    }
}
