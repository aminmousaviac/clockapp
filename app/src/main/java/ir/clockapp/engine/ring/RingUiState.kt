package ir.clockapp.engine.ring

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RingReceipt(val token:String,val nextAt:Long?,val checkIndex:Int,val total:Int)
data class RingVisualState(val token:String="",val deadlineElapsed:Long=0,val audible:Boolean=false,val track:String?=null,val quietUntilElapsed:Long=0,val quietKind:String?=null)
object RingUiState{
    private val current=MutableStateFlow(RingVisualState())
    val visual=current.asStateFlow()
    private val result=MutableStateFlow<RingReceipt?>(null)
    val receipt=result.asStateFlow()
    // Main-thread lifecycle signal; no Activity reference is retained.
    var activityVisible=false
    fun quiet(token:String,until:Long,kind:String?){if(current.value.token==token)current.value=current.value.copy(quietUntilElapsed=until,quietKind=kind)}
    fun begin(token:String,deadlineElapsed:Long){current.value=RingVisualState(token,deadlineElapsed)}
    fun audible(token:String){if(current.value.token==token)current.value=current.value.copy(audible=true)}
    fun track(token:String,title:String?){if(current.value.token==token)current.value=current.value.copy(track=title)}
    fun confirmed(receipt:RingReceipt){result.value=receipt}
    fun reset(){current.value=RingVisualState()}
}
