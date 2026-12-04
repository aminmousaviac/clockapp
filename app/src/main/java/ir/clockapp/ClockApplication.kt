package ir.clockapp

import android.app.Application
import ir.clockapp.core.database.ClockDatabase
import ir.clockapp.core.preferences.SettingsStore

class ClockApplication : Application() {
    val settings by lazy { SettingsStore(this) }
    val database by lazy { ClockDatabase.create(this) }
}
