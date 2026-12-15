package ir.clockapp

import android.app.Application
import ir.clockapp.core.time.AppTime
import ir.clockapp.core.database.ClockDatabase
import ir.clockapp.core.preferences.SettingsStore

class ClockApplication : Application() {
    override fun onCreate(){super.onCreate();AppTime.initialize(this)}
    val settings by lazy { SettingsStore(this) }
    val database by lazy { ClockDatabase.create(this) }
}
