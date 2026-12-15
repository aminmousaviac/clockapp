package ir.clockapp.engine.planner

import org.junit.Assert.*
import org.junit.Test

class PlannerSearchTest{
    @Test fun persianNormalizationAndCrossFieldTerms(){
        assertTrue(PlannerSearchPolicy.matches("کتاب زبان","كتاب","تمرین زبان"))
        assertTrue(PlannerSearchPolicy.matches("برنامهریز","برنامه‌ریز"))
        assertFalse(PlannerSearchPolicy.matches("کتاب فیزیک","کتاب زبان"))
        assertTrue(PlannerSearchPolicy.matches("","anything"))
    }
    @Test fun bulkArchiveAndReopenPreserveOtherFields(){
        val t=PlannerTask("t","Task",notes="note",createdAt=1)
        val done=PlannerSearchPolicy.bulkValue(t,BulkTaskAction.COMPLETE,null,2)
        assertEquals(TaskStatus.COMPLETED,done.status)
        assertEquals(2L,done.completedAt)
        val archived=PlannerSearchPolicy.bulkValue(done,BulkTaskAction.ARCHIVE,null,3)
        assertEquals(3L,archived.archivedAt)
        assertEquals("note",archived.notes)
        val restored=PlannerSearchPolicy.bulkValue(archived,BulkTaskAction.RESTORE,null,4)
        val opened=PlannerSearchPolicy.bulkValue(restored,BulkTaskAction.REOPEN,null,5)
        assertNull(opened.archivedAt);assertNull(opened.completedAt);assertEquals(TaskStatus.OPEN,opened.status)
    }
}
