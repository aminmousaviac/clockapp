package ir.clockapp.core.model

/** A local wall-clock time, independent of timezone and date. */
data class AlarmTime(val hour: Int, val minute: Int) {
    init { require(hour in 0..23); require(minute in 0..59) }
    val minuteOfDay: Int get() = hour * 60 + minute
    companion object {
        fun fromMinuteOfDay(value: Int): AlarmTime {
            require(value in 0..1439)
            return AlarmTime(value / 60, value % 60)
        }
    }
}
// Keep legacy identifiers for persisted settings and version-1 backups.
enum class AppTheme { SYSTEM, DARK, LIGHT, AMOLED, BLUE, GREEN, MIDNIGHT, OCEAN, FOREST, LAVENDER, SUNRISE, ROSE, NORDIC, SAND, MONOCHROME, ARCTIC, EMERALD, AURORA, GALAXY, DESERT, SAKURA, ROYAL, COFFEE, NEON, MIST, OLIVE, CORAL, ICE, GRAPHITE }
enum class AppLanguage { EN, FA }
data class AppSettings(
    val language: AppLanguage = AppLanguage.EN,
    val theme: AppTheme = AppTheme.SYSTEM,
    val setupSeen: Boolean = false
)
