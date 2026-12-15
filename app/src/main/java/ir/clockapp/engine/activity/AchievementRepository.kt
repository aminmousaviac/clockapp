package ir.clockapp.engine.activity

import android.content.Context
import ir.clockapp.ClockApplication
import ir.clockapp.core.database.ClockDatabase
import ir.clockapp.core.time.AppTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.Callable

object AchievementRepository{
    internal fun calculate(db:ClockDatabase)=AchievementCatalog.snapshot(db.activity().achievementDays(),AppTime.localDate())
    suspend fun snapshot(c:Context):AchievementSnapshot?=withContext(Dispatchers.IO){
        val d=(c.applicationContext as ClockApplication).database
        d.runInTransaction(Callable{
            if(d.activity().preferences()?.enabled!=true)null else calculate(d)
        })
    }
}
