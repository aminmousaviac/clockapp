package ir.clockapp.core.permissions

import ir.clockapp.engine.alarm.*
import org.junit.Assert.*
import org.junit.Test

class IntegrationHealthTest{
    @Test fun healthyJournal(){
        assertTrue(IntegrationHealth.journalFindings(AlarmState(nextId=2,alarms=listOf(AlarmSpec(id=1))),emptySet()).isEmpty())
    }
    @Test fun inconsistentJournalIsReportedWithoutMutation(){
        val state=AlarmState(nextId=1,alarms=listOf(AlarmSpec(id=1),AlarmSpec(id=1,profileId="missing")),active=listOf(Occurrence(9,AlarmKind.REGULAR,1000)))
        val codes=IntegrationHealth.journalFindings(state,emptySet()).map{it.code}.toSet()
        assertEquals(setOf("DUPLICATE_IDS","ORPHAN_ACTIVE","ORPHAN_PROFILE","ID_COUNTER"),codes)
        assertEquals(2,state.alarms.size)
    }
}
