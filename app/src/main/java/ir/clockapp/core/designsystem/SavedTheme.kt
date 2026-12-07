package ir.clockapp.core.designsystem

import org.json.JSONArray
import org.json.JSONObject

data class SavedTheme(val id:String,val name:String,val palette:CustomPalette,val ink:Long?=null){
    init{require(id.isNotBlank()&&id.length<=200&&name.isNotBlank()&&name.length<=100);require(ink==null||ink in 0xff000000L..0xffffffffL)}
}
object SavedThemesCodec{
    const val LIMIT=100
    fun encode(items:List<SavedTheme>):String{
        require(items.size<=LIMIT&&items.map{it.id}.distinct().size==items.size)
        return JSONArray().apply{items.forEach{put(JSONObject().put("id",it.id).put("name",it.name).put("palette",it.palette.encode()).put("ink",it.ink?.let(ColorHex::format)?:JSONObject.NULL))}}.toString()
    }
    fun decode(raw:String):List<SavedTheme>{
        val a=JSONArray(raw);require(a.length()<=LIMIT)
        return List(a.length()){i->a.getJSONObject(i).let{SavedTheme(it.getString("id"),it.getString("name"),requireNotNull(CustomPalette.decode(it.getString("palette"))),if(it.isNull("ink"))null else requireNotNull(ColorHex.parse(it.getString("ink"))))}}
            .also{require(it.map{p->p.id}.distinct().size==it.size)}
    }
}
