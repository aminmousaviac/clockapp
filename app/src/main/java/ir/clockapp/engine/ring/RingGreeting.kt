package ir.clockapp.engine.ring

enum class GreetingMode { DEFAULT, CUSTOM, HIDDEN }
data class RingGreeting(val mode:GreetingMode=GreetingMode.DEFAULT,val title:String="",val message:String=""){
    init{require(title.length<=100&&message.length<=200)}
    fun resolve(defaultTitle:String):Pair<String,String?> = when(mode){
        GreetingMode.DEFAULT->defaultTitle to null
        GreetingMode.CUSTOM->title.trim() to message.trim().takeIf{it.isNotEmpty()}
        GreetingMode.HIDDEN->"" to null
    }
}
