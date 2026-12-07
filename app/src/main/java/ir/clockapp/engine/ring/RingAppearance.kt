package ir.clockapp.engine.ring

import ir.clockapp.core.designsystem.ClockPalettes
import ir.clockapp.core.model.AppTheme
import kotlin.math.pow

enum class RingClockStyle { DIGITAL, FLIP, MINIMAL }
enum class RingClockPosition { TOP, CENTER, BOTTOM }
enum class RingClockFont { APP, SYSTEM, MONO }
enum class RingButtonLayout { STACKED, COMPACT }
enum class RingChallengeLayout { WITH_CLOCK, FOCUSED }
data class RingAppearance(
    val theme:AppTheme=AppTheme.MIDNIGHT,
    val background:Long?=null,val foreground:Long?=null,val button:Long?=null,
    val image:String?=null,val dim:Int=45,val zoom:Int=100,val panX:Int=0,val panY:Int=0,
    val style:RingClockStyle=RingClockStyle.DIGITAL,val position:RingClockPosition=RingClockPosition.TOP,
    val font:RingClockFont=RingClockFont.APP,val size:Int=72,val rounded:Boolean=true,
    val date:Boolean=true,val track:Boolean=true,val remaining:Boolean=true,
    val blur:Int=0,val buttonLayout:RingButtonLayout=RingButtonLayout.STACKED,
    val challengeLayout:RingChallengeLayout=RingChallengeLayout.WITH_CLOCK,val titleVisible:Boolean=true,
    val greeting:RingGreeting=RingGreeting(),val titleSize:Int=20,val buttonSize:Int=60,val buttonTextSize:Int=16,val labelVisible:Boolean=true
){
    init {
        require(dim in 0..85&&zoom in 100..250&&panX in -100..100&&panY in -100..100&&size in 40..100&&blur in 0..24)
        require(titleSize in 14..36&&buttonSize in 52..88&&buttonTextSize in 14..24)
        require(image==null||image.matches(Regex("[a-f0-9-]{36}\\.jpg")))
        require(listOfNotNull(background,foreground,button).all{it in 0xFF000000L..0xFFFFFFFFL})
    }
    val palette get()=ClockPalettes.resolve(theme,true)
    val bg get()=background?:palette.background
    val accent get()=button?:palette.primary
    val requestedInk get()=foreground?:palette.onSurface
    // Buttons and clock text always use contrast-safe ink; photo text has a solid/near-opaque backing.
    fun inkOn(base:Long,preferred:Long=requestedInk):Long=if(ClockPalettes.contrast(base,preferred)>=4.5)preferred
        else if(ClockPalettes.contrast(base,0xFFFFFFFFL)>=ClockPalettes.contrast(base,0xFF000000L))0xFFFFFFFFL else 0xFF000000L
}
object WakePromptPolicy{
    fun remainingMs(promptAt:Long,seconds:Int,now:Long):Long =
        if(promptAt<=0)seconds*1000L else (promptAt+seconds*1000L-now).coerceIn(0L,seconds*1000L)
    fun silent(promptAt:Long,seconds:Int,now:Long)=promptAt>0&&remainingMs(promptAt,seconds,now)>0
    fun emergencyReady(startedElapsed:Long,nowElapsed:Long)=nowElapsed-startedElapsed>=5000
}

data class SavedRingLook(val id:String,val name:String,val appearance:RingAppearance){
    init{require(id.matches(Regex("[a-f0-9-]{36}"))&&name.isNotBlank()&&name.length<=100)}
}
