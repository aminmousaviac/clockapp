package ir.clockapp.engine.ring

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.UserManager
import ir.clockapp.core.model.AppTheme
import ir.clockapp.engine.alarm.AlarmSpec
import ir.clockapp.engine.smartwake.WakeStore
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object RingAppearanceStore {
    const val DEFAULT="default"
    fun alarm(id:String)="alarm:$id"
    fun group(id:String)="group:$id"
    private fun unlocked(c:Context)=c.getSystemService(UserManager::class.java).isUserUnlocked
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("ring_appearance_v1",Context.MODE_PRIVATE)
    private fun dir(c:Context)=File(c.filesDir,"ring_images").apply{mkdirs()}
    private fun JSONObject.color(k:String)=if(isNull(k))null else getLong(k)
    fun encode(o:RingAppearance)=JSONObject().put("theme",o.theme.name).put("bg",o.background?:JSONObject.NULL)
        .put("fg",o.foreground?:JSONObject.NULL).put("button",o.button?:JSONObject.NULL).put("image",o.image?:JSONObject.NULL)
        .put("dim",o.dim).put("zoom",o.zoom).put("x",o.panX).put("y",o.panY).put("style",o.style.name)
        .put("position",o.position.name).put("font",o.font.name).put("size",o.size).put("rounded",o.rounded)
        .put("date",o.date).put("track",o.track).put("remaining",o.remaining)
        .put("blur",o.blur).put("buttonLayout",o.buttonLayout.name).put("challengeLayout",o.challengeLayout.name).put("titleVisible",o.titleVisible).put("greeting",encodeGreeting(o.greeting)).put("titleSize",o.titleSize).put("buttonSize",o.buttonSize).put("buttonTextSize",o.buttonTextSize).put("labelVisible",o.labelVisible)
    fun decode(j:JSONObject)=RingAppearance(AppTheme.valueOf(j.optString("theme","MIDNIGHT")),
        j.color("bg"),j.color("fg"),j.color("button"),j.optString("image").takeUnless{it.isBlank()||it=="null"},
        j.optInt("dim",45),j.optInt("zoom",100),j.optInt("x",0),j.optInt("y",0),
        RingClockStyle.valueOf(j.optString("style","DIGITAL")),RingClockPosition.valueOf(j.optString("position","TOP")),
        RingClockFont.valueOf(j.optString("font","APP")),j.optInt("size",72),j.optBoolean("rounded",true),
        j.optBoolean("date",true),j.optBoolean("track",true),j.optBoolean("remaining",true),
        j.optInt("blur",0),RingButtonLayout.valueOf(j.optString("buttonLayout","STACKED")),
        RingChallengeLayout.valueOf(j.optString("challengeLayout","WITH_CLOCK")),j.optBoolean("titleVisible",true),decodeGreeting(j.optJSONObject("greeting")),j.optInt("titleSize",20),j.optInt("buttonSize",60),j.optInt("buttonTextSize",16),j.optBoolean("labelVisible",true))
    fun encodeGreeting(g:RingGreeting)=JSONObject().put("mode",g.mode.name).put("title",g.title).put("message",g.message)
    fun decodeGreeting(j:JSONObject?)=if(j==null)RingGreeting()else RingGreeting(GreetingMode.valueOf(j.optString("mode","DEFAULT")),j.optString("title"),j.optString("message"))
    const val LOOK_LIMIT=100
    private fun lookKey(id:String)="look:"+id
    fun encodeLook(v:SavedRingLook)=JSONObject().put("id",v.id).put("name",v.name).put("appearance",encode(v.appearance))
    fun decodeLook(j:JSONObject)=SavedRingLook(j.getString("id"),j.getString("name"),decode(j.getJSONObject("appearance")))
    @Synchronized fun looks(c:Context):List<SavedRingLook>{
        if(!unlocked(c))return emptyList()
        return prefs(c).all.filterKeys{it.startsWith("look:")}.values.mapNotNull{v->runCatching{decodeLook(JSONObject(v as String))}.getOrNull()}.sortedBy{it.name.lowercase()}
    }
    @Synchronized fun saveLook(c:Context,v:SavedRingLook){
        check(unlocked(c));require(looks(c).size<LOOK_LIMIT||looks(c).any{it.id==v.id})
        val old=looks(c).firstOrNull{it.id==v.id}?.appearance?.image
        check(prefs(c).edit().putString(lookKey(v.id),encodeLook(v).toString()).commit())
        discardUnused(c,old)
    }
    @Synchronized fun deleteLook(c:Context,id:String,keepImage:String?=null){
        val old=looks(c).firstOrNull{it.id==id}?.appearance?.image
        clear(c,lookKey(id));if(old!=keepImage)discardUnused(c,old)
    }
    fun explicit(c:Context,key:String):RingAppearance? {
        if(!unlocked(c))return null
        return runCatching{prefs(c).getString(key,null)?.let{decode(JSONObject(it))}}.getOrNull()
    }
    fun resolve(c:Context,key:String,groupKey:String?=null):RingAppearance =
        explicit(c,key)?:groupKey?.let{explicit(c,it)}?:explicit(c,DEFAULT)?:RingAppearance()
    fun forAlarm(c:Context,a:AlarmSpec):RingAppearance{
        if(!unlocked(c))return RingAppearance()
        if(a.test||a.timerDurationMs>0)return resolve(c,DEFAULT)
        val p=WakeStore.profiles(c).firstOrNull{it.id==a.profileId}
        return resolve(c,alarm(p?.id?:"legacy-"+a.id),p?.groupId?.let(::group))
    }
    @Synchronized fun save(c:Context,key:String,o:RingAppearance){
        check(unlocked(c));check(prefs(c).edit().putString(key,encode(o).toString()).commit())
    }
    @Synchronized fun clear(c:Context,key:String){
        if(unlocked(c))check(prefs(c).edit().remove(key).commit())
    }
    fun load(c:Context,name:String?):Bitmap? {
        if(!unlocked(c)||name==null||!name.matches(Regex("[a-f0-9-]{36}\\.jpg")))return null
        return runCatching{BitmapFactory.decodeFile(File(dir(c),name).absolutePath)}.getOrNull()
    }
    /** Copy a bounded decoded image into private storage, never rely on a remote/gallery URI at alarm time. */
    fun importImage(c:Context,uri:Uri):String {
        check(unlocked(c));val cr=c.contentResolver
        val bitmap=if(Build.VERSION.SDK_INT>=28){
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr,uri)){decoder,info,_->
                val w=info.size.width;val h=info.size.height
                require(w>0&&h>0)
                val ratio=minOf(1.0,1600.0/max(w,h))
                decoder.setTargetSize((w*ratio).roundToInt().coerceAtLeast(1),(h*ratio).roundToInt().coerceAtLeast(1))
                decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }else{
            val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            requireNotNull(cr.openInputStream(uri)).use{BitmapFactory.decodeStream(it,null,bounds)}
            require(bounds.outWidth>0&&bounds.outHeight>0)
            var sample=1
            while(max(bounds.outWidth,bounds.outHeight)/sample>1600)sample*=2
            requireNotNull(requireNotNull(cr.openInputStream(uri)).use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})})
        }
        val name=UUID.randomUUID().toString()+".jpg"
        val file=File(dir(c),name)
        try{
            file.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.JPEG,88,it))}
            require(file.length() in 1..5_000_000L)
            return name
        }catch(e:Exception){file.delete();throw e}finally{bitmap.recycle()}
    }
    fun readImageBytes(c:Context,name:String):ByteArray?{
        if(!unlocked(c)||!name.matches(Regex("[a-f0-9-]{36}\\.jpg")))return null
        return runCatching{File(dir(c),name).takeIf{it.length() in 1..5_000_000L}?.readBytes()}.getOrNull()
    }
    fun restoreImage(c:Context,bytes:ByteArray):String{
        require(bytes.size in 1..5_000_000)
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        require(bounds.outMimeType=="image/jpeg"&&bounds.outWidth in 1..1600&&bounds.outHeight in 1..1600)
        val name=UUID.randomUUID().toString()+".jpg"
        val file=File(dir(c),name)
        try{file.writeBytes(bytes);return name}catch(e:Exception){file.delete();throw e}
    }
    fun copyOverride(c:Context,from:String,to:String){
        explicit(c,from)?.let{save(c,to,it)}
    }
    fun removeOverride(c:Context,key:String){
        val old=explicit(c,key)?.image
        clear(c,key);discardUnused(c,old)
    }
    /** Remove unused imported photos only on explicit editor cleanup, leaving shared references intact. */
    @Synchronized fun discardUnused(c:Context,name:String?){
        if(!unlocked(c)||name==null||!name.matches(Regex("[a-f0-9-]{36}\\.jpg")))return
        if(prefs(c).all.values.any{v->runCatching{JSONObject(v as String).let{j->if(j.has("appearance"))decodeLook(j).appearance.image else decode(j).image}==name}.getOrDefault(false)})return
        File(dir(c),name).delete()
    }
}
