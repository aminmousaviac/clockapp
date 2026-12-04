package ir.clockapp.engine.tools
import android.content.Context
import android.provider.Settings
object TimerMath{
    fun boot(c:Context)=runCatching{Settings.Global.getInt(c.contentResolver,Settings.Global.BOOT_COUNT,-1)}.getOrDefault(-1)
    fun remaining(deadline:Long,elapsed:Long)=maxOf(0L,deadline-elapsed)
    fun millis(hours:Int,minutes:Int,seconds:Int):Long{
        require(hours in 0..99&&minutes in 0..59&&seconds in 0..59)
        return (hours*3600L+minutes*60+seconds)*1000L
    }
    fun format(ms:Long,centis:Boolean=false):String{
        val safe=ms.coerceAtLeast(0)
        val s=if(centis)safe/1000 else (safe+999)/1000
        val core=String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",s/3600,s/60%60,s%60)
        return if(centis)core+String.format(java.util.Locale.ROOT,".%02d",safe/10%100)else core
    }
}
