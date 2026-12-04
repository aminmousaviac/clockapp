package ir.clockapp.engine.music

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object LocalMusic {
    fun permission(): String = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    fun allowed(c: Context): Boolean = ContextCompat.checkSelfPermission(c, permission()) == PackageManager.PERMISSION_GRANTED
    suspend fun scan(c: Context): List<Track> = withContext(Dispatchers.IO) {
        check(allowed(c)) { "Music permission required" }
        val volumes = if (Build.VERSION.SDK_INT >= 29) MediaStore.getExternalVolumeNames(c) else setOf("external")
        val results = mutableListOf<Track>()
        for (volume in volumes) {
            val uri = MediaStore.Audio.Media.getContentUri(volume)
            val columns = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION,
                if (Build.VERSION.SDK_INT >= 29) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DISPLAY_NAME)
            c.contentResolver.query(uri, columns, "${MediaStore.Audio.Media.DURATION} > 0", null, null)?.use { cursor ->
                while(cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    val raw = cursor.getString(5).orEmpty()
                    val folder = if (Build.VERSION.SDK_INT >= 29) raw.trimEnd('/') else raw.substringBeforeLast('/', "")
                    val duration = cursor.getLong(4)
                    if (duration > 0) results.add(Track(ContentUris.withAppendedId(uri, cursor.getLong(0)).toString(),
                        cursor.getString(1)?.takeIf { it.isNotBlank() } ?: cursor.getString(6).orEmpty(),
                        cursor.getString(2).orEmpty(), cursor.getString(3).orEmpty(), folder, duration))
                }
            } ?: error("Media library unavailable")
        }
        results.distinctBy { it.uri }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }
}
