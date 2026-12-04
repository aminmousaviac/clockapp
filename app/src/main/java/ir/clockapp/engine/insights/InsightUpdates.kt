package ir.clockapp.engine.insights
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
object InsightUpdates{
    private val changes=MutableStateFlow(0L)
    val revision=changes.asStateFlow()
    fun changed(){changes.update{it+1}}
}
