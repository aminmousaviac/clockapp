package ir.clockapp.core.designsystem
import org.junit.Assert.*
import org.junit.Test
class SafePagePolicyTest{
    @Test fun nativeInsetsGuard(){
        assertEquals(56,SafePagePolicy.guardedInset(0,56))
        assertEquals(56,SafePagePolicy.guardedInset(24,56))
        assertEquals(72,SafePagePolicy.guardedInset(72,56))
        assertEquals(0,SafePagePolicy.guardedInset(-1,0))
    }
    @Test fun normalAndCompact(){
        assertTrue(SafePagePolicy.pinned(500f,1f))
        assertFalse(SafePagePolicy.pinned(240f,1f))
        assertFalse(SafePagePolicy.pinned(320f,1.5f))
        assertTrue(SafePagePolicy.pinned(650f,2f))
        assertFalse(SafePagePolicy.pinned(0f,1f))
    }
}
