package ir.clockapp.feature.alarms

import ir.clockapp.engine.smartwake.WakePlanner
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class EvenWindowTest {
    @Test fun usualChoicesAlwaysFit(){
        listOf(Triple(20,0,5),Triple(20,10,4),Triple(10,10,2),Triple(15,15,7),Triple(180,0,2),Triple(30,30,30)).forEach{(before,after,count)->
            val window=evenWindow(before,after,count)
            assertEquals(count,window.count)
            assertNotNull("$before/$after/$count",WakePlanner.plan(window,Random(3)))
        }
    }
}
