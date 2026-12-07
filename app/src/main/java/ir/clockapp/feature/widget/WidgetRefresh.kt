package ir.clockapp.feature.widget
import android.content.Context
import android.os.Handler
import android.os.Looper
object WidgetRefresh{
    private val handler=Handler(Looper.getMainLooper())
    private var pending:Runnable?=null
    fun request(c:Context){
        val app=c.applicationContext
        handler.post{
            pending?.let{handler.removeCallbacks(it)}
            val job=Runnable{pending=null;runCatching{FlipWidgetProvider.refreshAll(app)}.onFailure{android.util.Log.w("SepidehWidget","Clock refresh failed",it)}}
            pending=job;handler.postDelayed(job,250)
        }
    }
}
