package ir.clockapp.engine.alarm

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

internal object AlarmToneFile {
    /** Generate a self-contained, copyright-free PCM alert for direct boot and fallback. */
    @Synchronized fun file(context:Context): File {
        val dir = context.createDeviceProtectedStorageContext().filesDir
        val file = File(dir, "clockapp_alarm_v1.wav")
        val rate = 22050
        val samples = rate * 2
        if (file.length() == 44L + samples * 2L) return file
        val temp = File(dir, "clockapp_alarm_v1.tmp")
        FileOutputStream(temp).buffered().use { out ->
            fun ascii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
            fun le(value: Int, bytes: Int) { repeat(bytes) { out.write((value shr (8 * it)) and 255) } }
            ascii("RIFF"); le(36 + samples * 2, 4); ascii("WAVEfmt "); le(16, 4)
            le(1, 2); le(1, 2); le(rate, 4); le(rate * 2, 4); le(2, 2); le(16, 2)
            ascii("data"); le(samples * 2, 4)
            for (i in 0 until samples) {
                val t = i.toDouble() / rate
                val phase = t % 0.5
                val envelope = if (phase < 0.32) minOf(1.0, phase / 0.025, (0.32 - phase) / 0.025).coerceAtLeast(0.0) else 0.0
                val frequency = if (t < 1) 660.0 else 880.0
                le((sin(2 * PI * frequency * t) * envelope * 23000).toInt(), 2)
            }
        }
        check(temp.renameTo(file))
        return file
    }

}
