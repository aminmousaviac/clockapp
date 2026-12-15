package ir.clockapp

import android.app.Application
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.database.ClockDatabase
import ir.clockapp.core.preferences.SettingsStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import ir.clockapp.feature.widget.DashboardWidgetProvider

class ClockApplication : Application() {
    private val widgetScope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    override fun onCreate(){
        super.onCreate();AppTime.initialize(this)
        widgetScope.launch{ir.clockapp.engine.planner.PlannerRepository.revision.collect{DashboardWidgetProvider.enqueue(this@ClockApplication)}}
        widgetScope.launch{ir.clockapp.engine.focus.FocusRepository.revision.collect{DashboardWidgetProvider.enqueue(this@ClockApplication)}}
        widgetScope.launch{ir.clockapp.engine.alarm.AlarmEngine.revision.collect{DashboardWidgetProvider.enqueue(this@ClockApplication)}}
    }
    val settings by lazy { SettingsStore(this) }
    val database by lazy { ClockDatabase.create(this) }
}
