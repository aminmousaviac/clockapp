package ir.clockapp.engine.music

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Decode actual PCM and bin peak amplitudes by presentation time. No synthetic waveform. */
object Waveform {
    suspend fun decode(c: Context, track: Track, bins: Int = 120): List<Float> = withContext(Dispatchers.IO) {
        require(bins in 16..512 && track.durationMs > 0)
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            extractor.setDataSource(c, Uri.parse(track.uri), null)
            val idx = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: error("No audio track")
            val format = extractor.getTrackFormat(idx)
            extractor.selectTrack(idx)
            val codec = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
            decoder = codec
            codec.configure(format, null, null, 0)
            codec.start()
            val peaks = FloatArray(bins)
            val info = MediaCodec.BufferInfo()
            var inputEnded = false
            var ended = false
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
            var idle = 0
            var decoded = false
            val durationUs = track.durationMs * 1000L
            while (!ended) {
                coroutineContext.ensureActive()
                var progress = false
                if (!inputEnded) {
                    val input = codec.dequeueInputBuffer(5000)
                    if (input >= 0) {
                        val buffer = requireNotNull(codec.getInputBuffer(input)); buffer.clear()
                        val size = extractor.readSampleData(buffer, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEnded = true
                        } else {
                            codec.queueInputBuffer(input, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                        progress = true
                    }
                }
                val output = codec.dequeueOutputBuffer(info, 5000)
                if (output == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val f = codec.outputFormat
                    if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) encoding = f.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    if (f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
                    progress = true
                } else if (output >= 0) {
                    val buf = codec.getOutputBuffer(output)
                    try {
                        if (buf != null && info.size > 0) {
                            buf.order(java.nio.ByteOrder.LITTLE_ENDIAN)
                            buf.clear(); buf.limit(info.offset + info.size); buf.position(info.offset)
                            val bytes = when(encoding) {
                                AudioFormat.ENCODING_PCM_16BIT -> 2
                                AudioFormat.ENCODING_PCM_FLOAT -> 4
                                AudioFormat.ENCODING_PCM_8BIT -> 1
                                else -> error("Unsupported decoded PCM format")
                            }
                            var sample = 0L
                            while (buf.remaining() >= bytes) {
                                val amplitude = when(encoding) {
                                    AudioFormat.ENCODING_PCM_FLOAT -> abs(buf.float).coerceIn(0f, 1f)
                                    AudioFormat.ENCODING_PCM_8BIT -> abs((buf.get().toInt() and 255) - 128) / 128f
                                    else -> abs(buf.short.toInt()) / 32768f
                                }
                                val us = info.presentationTimeUs + (sample / channels) * 1_000_000L / rate
                                val bin = (us.toDouble() / durationUs * bins).toInt().coerceIn(0, bins - 1)
                                if (amplitude.isFinite()) peaks[bin] = max(peaks[bin], amplitude)
                                sample++
                            }
                            decoded = true
                        }
                    } finally { codec.releaseOutputBuffer(output, false) }
                    ended = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    progress = true
                }
                idle = if (progress) 0 else idle + 1
                check(idle < 600) { "Audio decoder stalled" }
            }
            check(decoded) { "No PCM decoded" }
            peaks.map { sqrt(it) } // display compression, derived from actual decoded peaks
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            extractor.release()
        }
    }
}
