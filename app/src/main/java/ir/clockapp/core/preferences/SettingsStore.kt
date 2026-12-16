package ir.clockapp.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import ir.clockapp.core.model.*
import ir.clockapp.core.navigation.TourStatus
import ir.clockapp.core.navigation.HomePreferences
import ir.clockapp.core.designsystem.CustomPalette
import ir.clockapp.core.designsystem.SavedTheme
import ir.clockapp.core.designsystem.SavedThemesCodec
import ir.clockapp.core.designsystem.ColorCollection
import java.util.UUID
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore("clock_settings")
class SettingsStore(context: Context) {
    private val store = context.applicationContext.settingsDataStore
    private val language = stringPreferencesKey("language")
    private val theme = stringPreferencesKey("theme")
    private val custom = stringPreferencesKey("custom_palette")
    private val savedThemeKey=stringPreferencesKey("saved_themes_v1")
    private val recentColorKey=stringPreferencesKey("recent_colors_v1")
    private val favoriteColorKey=stringPreferencesKey("favorite_colors_v1")
    private fun colors(p:Preferences)=ColorCollection(ColorCollection.decode(p[recentColorKey],12),ColorCollection.decode(p[favoriteColorKey],48))
    val colorCollection=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}.map{colors(it)}
    suspend fun recordColor(c:Long){store.edit{it[recentColorKey]=ColorCollection.encode(colors(it).used(c).recent)}}
    suspend fun toggleFavoriteColor(c:Long){store.edit{it[favoriteColorKey]=ColorCollection.encode(colors(it).toggle(c).favorites)}}
    suspend fun mergeColors(value:ColorCollection){store.edit{
        val old=colors(it)
        it[recentColorKey]=ColorCollection.encode((old.recent+value.recent).distinct().take(12))
        it[favoriteColorKey]=ColorCollection.encode((old.favorites+value.favorites).distinct().take(48))
    }}
    private fun themes(p:Preferences)=SavedThemesCodec.decode(p[savedThemeKey]?:"[]")
    val savedThemes=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}.map{themes(it)}
    suspend fun saveTheme(value:SavedTheme,apply:Boolean=false){store.edit{
        val old=themes(it)
        val next=if(old.any{p->p.id==value.id})old.map{p->if(p.id==value.id)value else p}else old+value
        it[savedThemeKey]=SavedThemesCodec.encode(next)
        if(apply)it[custom]=value.palette.encode()
    }}
    suspend fun deleteTheme(id:String){store.edit{it[savedThemeKey]=SavedThemesCodec.encode(themes(it).filterNot{p->p.id==id})}}
    suspend fun mergeThemes(items:List<SavedTheme>){store.edit{
        val old=themes(it)
        val unique=items.filter{incoming->old.none{it.name==incoming.name&&it.palette==incoming.palette&&it.ink==incoming.ink}}.distinctBy{Triple(it.name,it.palette,it.ink)}
        require(old.size+unique.size<=SavedThemesCodec.LIMIT){"Personal palette library is full"}
        it[savedThemeKey]=SavedThemesCodec.encode(old+unique.map{p->p.copy(id=UUID.randomUUID().toString())})
    }}
    val customPalette=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}.map{it[custom]?.let{raw->CustomPalette.decode(raw)}}
    suspend fun custom(value:CustomPalette?){store.edit{if(value==null)it.remove(custom)else it[custom]=value.encode()}}
    private val startToday=booleanPreferencesKey("home_start_today_v2")
    private val homeEvents=booleanPreferencesKey("home_show_events_v2")
    private val homeTimers=booleanPreferencesKey("home_show_timers_v2")
    private val homeFocus=booleanPreferencesKey("home_show_focus_v2")
    private val homeCountdowns=booleanPreferencesKey("home_show_countdowns_v2")
    private val homeProgress=booleanPreferencesKey("home_show_progress_v2")
    val homePreferences=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}
        .map{HomePreferences(it[startToday]?:false,it[homeEvents]?:true,it[homeTimers]?:true,it[homeFocus]?:true,it[homeCountdowns]?:true,it[homeProgress]?:true)}
    suspend fun saveHome(value:HomePreferences){store.edit{
        it[startToday]=value.startToday;it[homeEvents]=value.showEvents;it[homeTimers]=value.showTimers;it[homeFocus]=value.showFocus;it[homeCountdowns]=value.showCountdowns;it[homeProgress]=value.showProgress
    }}
    private val setup = booleanPreferencesKey("setup_seen")
    private val firstTour = booleanPreferencesKey("first_tour_pending")
    private val releaseSeen = intPreferencesKey("tour_release_seen")
    private val spotlightNext=stringPreferencesKey("spotlight_next_v1")
    private val dismissedHints=stringSetPreferencesKey("context_hints_dismissed_v1")
    val hiddenHints=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}.map{it[dismissedHints]?:emptySet<String>()}
    suspend fun dismissHint(id:String){store.edit{it[dismissedHints]=(it[dismissedHints]?:emptySet())+id}}
    val tourStatus=store.data.catch{if(it is IOException)emit(emptyPreferences())else throw it}
        .map{TourStatus(it[firstTour]?:false,it[releaseSeen]?:0,it[setup]?:false,it[spotlightNext])}
    suspend fun completeTour(version:Int){store.edit{it[firstTour]=false;it[releaseSeen]=maxOf(it[releaseSeen]?:0,version)}}
    suspend fun saveSpotlight(step:ir.clockapp.core.navigation.SpotlightStep?,version:Int){store.edit{
        if(step==null)it.remove(spotlightNext)else it[spotlightNext]=step.name
        it[firstTour]=false;it[releaseSeen]=maxOf(it[releaseSeen]?:0,version)
    }}
    suspend fun acknowledgeRelease(version:Int){store.edit{it[releaseSeen]=maxOf(it[releaseSeen]?:0,version)}}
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
    suspend fun finishSetup() { store.edit { if(it[setup]!=true)it[firstTour]=true;it[setup] = true } }
}
