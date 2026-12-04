package ir.clockapp.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import ir.clockapp.core.model.*
import ir.clockapp.core.designsystem.CustomPalette
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore("clock_settings")
class SettingsStore(context: Context) {
    private val store = context.applicationContext.settingsDataStore
    private val language = stringPreferencesKey("language")
    private val theme = stringPreferencesKey("theme")
    private val custom = stringPreferencesKey("custom_palette")
    val customPalette=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}.map{it[custom]?.let{raw->CustomPalette.decode(raw)}}
    suspend fun custom(value:CustomPalette?){store.edit{if(value==null)it.remove(custom)else it[custom]=value.encode()}}
    private val setup = booleanPreferencesKey("setup_seen")
    val values = store.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map {
        AppSettings(
            runCatching { AppLanguage.valueOf(it[language] ?: "EN") }.getOrDefault(AppLanguage.EN),
            runCatching { AppTheme.valueOf(it[theme] ?: "SYSTEM") }.getOrDefault(AppTheme.SYSTEM),
            it[setup] ?: false
        )
    }
    suspend fun language(value: AppLanguage) { store.edit { it[language] = value.name } }
    suspend fun theme(value: AppTheme) { store.edit { it[theme] = value.name;it.remove(custom) } }
    suspend fun restoreAppearance(l:AppLanguage,t:AppTheme,p:CustomPalette?=null) { store.edit { it[language]=l.name;it[theme]=t.name;if(p==null)it.remove(custom)else it[custom]=p.encode() } }
    suspend fun finishSetup() { store.edit { it[setup] = true } }
}
