package ir.clockapp.feature.alarms

internal data class AlarmBatch(val saved:Int,val uncertain:Int,val attention:Int){
    fun summary(fa:Boolean)=alarmDigits(if(fa)
        "ذخیره‌شده $saved · از این تعداد نیازمند بررسی زمان‌بندی $attention · ذخیره تأیید نشد $uncertain"
        else "Saved $saved · of these, scheduling needs attention $attention · save unconfirmed $uncertain",fa)
}

internal fun <T> applyAlarmBatch(items:List<T>,save:(T)->Boolean):AlarmBatch{
    var saved=0
    var attention=0
    for(item in items){
        try{
            val scheduled=save(item)
            saved++
            if(!scheduled)attention++
        }catch(e:java.util.concurrent.CancellationException){throw e}
        catch(_:Exception){ /* A partial write may still require recovery. */ }
    }
    return AlarmBatch(saved,items.size-saved,attention)
}
