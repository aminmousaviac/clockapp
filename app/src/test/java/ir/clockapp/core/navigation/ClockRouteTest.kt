package ir.clockapp.core.navigation
import org.junit.Assert.*
import org.junit.Test
class ClockRouteTest{
    @Test fun tabsAndParents(){
        assertEquals(4,ClockRoute.tabs.size)
        ClockRoute.entries.forEach{r->
            var p=r;var hops=0
            while(p.parent!=null){p=p.parent!!;hops++;assertTrue(hops<=3)}
            assertEquals(r.tab,p)
            assertTrue(p in ClockRoute.tabs)
        }
    }
}
