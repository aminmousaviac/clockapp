package ir.clockapp.engine.backup

import org.junit.Assert.*
import org.junit.Test

class BackupJsonGuardTest{
    @Test fun depthAndUtf8AreBounded(){
        BackupJsonGuard.checkDepth("{\"label\":\"{[}]\"}")
        assertTrue(runCatching{BackupJsonGuard.checkDepth("[".repeat(65)+"]".repeat(65))}.isFailure)
        assertTrue(runCatching{BackupJsonGuard.utf8(byteArrayOf(0xc3.toByte(),0x28))}.isFailure)
        assertEquals("سپیده",BackupJsonGuard.utf8("سپیده".toByteArray()))
    }

    @Test fun rejectsLenientSyntaxAndMismatchedContainers(){
        listOf("{'label':'x'}","{/*comment*/\"label\":1}","[}", "{\"label\":\"\\x\"}").forEach{
            assertTrue(runCatching{BackupJsonGuard.checkDepth(it)}.isFailure)
        }
        BackupJsonGuard.checkDepth("{\"label\":\"it's a / path # label\"}")
    }
}
