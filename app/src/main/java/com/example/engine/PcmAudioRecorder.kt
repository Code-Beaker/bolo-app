package com.example.engine

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Captures 16 kHz mono PCM16 audio via [AudioRecord] and returns normalized float samples
 * in `[-1f, 1f]` suitable for sherpa-onnx Whisper inference.
 */
class PcmAudioRecorder(
    private val scope: CoroutineScope,
) {
    private val lock = Any()
    private var audioRecord: AudioRecord? = null
    private var readJob: Job? = null
    private var buffer = ShortArray(INITIAL_CAPACITY_SAMPLES)
    private var sampleCount = 0

    @Volatile
    private var isPaused: Boolean = false

    @Volatile
    private var isRecording: Boolean = false

    @Volatile
    var currentAmplitude: Float = 0f
        private set

    @SuppressLint("MissingPermission")
    fun start(): Result<Unit> = synchronized(lock) {
        if (isRecording) return Result.success(Unit)

        val minBufferBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE_HZ,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
        )
        if (minBufferBytes <= 0) {
            return Result.failure(IllegalStateException("AudioRecord buffer size unavailable ($minBufferBytes)."))
        }

        val bufferBytes = maxOf(minBufferBytes, CHUNK_SAMPLES * BYTES_PER_SAMPLE * 2)
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE_HZ,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferBytes,
            )
        } catch (e: SecurityException) {
            return Result.failure(e)
        } catch (e: IllegalArgumentException) {
            return Result.failure(e)
        }

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return Result.failure(IllegalStateException("Failed to initialize AudioRecord."))
        }

        sampleCount = 0
        isPaused = false
        currentAmplitude = 0f
        audioRecord = record
        isRecording = true

        try {
            record.startRecording()
        } catch (e: Exception) {
            isRecording = false
            record.release()
            audioRecord = null
            return Result.failure(e)
        }

        readJob = scope.launch(Dispatchers.IO) {
            val readChunk = ShortArray(CHUNK_SAMPLES)
            while (isActive && isRecording) {
                val read = try {
                    record.read(readChunk, 0, readChunk.size)
                } catch (_: Exception) {
                    break
                }
                if (read > 0) {
                    if (!isPaused) {
                        appendSamples(readChunk, read)
                        val amp = computeRmsAmplitude(readChunk, read)
                        currentAmplitude = amp
                        AudioLevelState.update(amp)
                    } else {
                        currentAmplitude = 0f
                        AudioLevelState.reset()
                    }
                }
            }
        }
        return Result.success(Unit)
    }

    fun pause() {
        isPaused = true
        currentAmplitude = 0f
        AudioLevelState.reset()
    }

    fun resume() {
        isPaused = false
    }

    fun stopAndConsumeSamples(): FloatArray {
        val pcm16: ShortArray
        val jobToJoin: Job?
        synchronized(lock) {
            isRecording = false
            isPaused = false
            currentAmplitude = 0f
            AudioLevelState.reset()
            jobToJoin = readJob
            readJob = null
            val record = audioRecord
            audioRecord = null
            if (record != null) {
                runCatching { record.stop() }
                runCatching { record.release() }
            }
            pcm16 = buffer.copyOf(sampleCount)
            sampleCount = 0
            buffer = ShortArray(INITIAL_CAPACITY_SAMPLES)
        }
        jobToJoin?.cancel()
        return pcm16ToNormalizedFloat(pcm16)
    }

    fun cancel() {
        val jobToCancel: Job?
        synchronized(lock) {
            isRecording = false
            isPaused = false
            currentAmplitude = 0f
            AudioLevelState.reset()
            jobToCancel = readJob
            readJob = null
            val record = audioRecord
            audioRecord = null
            if (record != null) {
                runCatching { record.stop() }
                runCatching { record.release() }
            }
            sampleCount = 0
            buffer = ShortArray(INITIAL_CAPACITY_SAMPLES)
        }
        jobToCancel?.cancel()
    }

    private fun appendSamples(chunk: ShortArray, count: Int) {
        synchronized(lock) {
            if (!isRecording) return
            val required = sampleCount + count
            if (required > buffer.size) {
                val nextSize = maxOf(buffer.size * 2, required)
                if (nextSize <= MAX_BUFFER_SAMPLES) {
                    buffer = buffer.copyOf(nextSize)
                } else {
                    // Hard cap prevents unbounded heap growth on very long recordings
                    val remaining = (MAX_BUFFER_SAMPLES - sampleCount).coerceAtLeast(0)
                    if (remaining == 0) return
                    System.arraycopy(chunk, 0, buffer, sampleCount, remaining)
                    sampleCount += remaining
                    return
                }
            }
            System.arraycopy(chunk, 0, buffer, sampleCount, count)
            sampleCount += count
        }
    }

    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val BYTES_PER_SAMPLE = 2
        private const val CHUNK_SAMPLES = 1_600 // 100 ms at 16 kHz
        private const val INITIAL_CAPACITY_SAMPLES = SAMPLE_RATE_HZ * 15 // 15 seconds
        private const val MAX_BUFFER_SAMPLES = SAMPLE_RATE_HZ * 60 * 5 // 5 minutes max

        internal fun pcm16ToNormalizedFloat(samples: ShortArray): FloatArray {
            if (samples.isEmpty()) return FloatArray(0)
            return FloatArray(samples.size) { idx ->
                (samples[idx] / 32768.0f).coerceIn(-1.0f, 1.0f)
            }
        }

        internal fun computeRmsAmplitude(samples: ShortArray, count: Int): Float {
            if (count <= 0) return 0f
            var sumSq = 0.0
            for (i in 0 until count) {
                val norm = samples[i] / 32768.0
                sumSq += norm * norm
            }
            val rms = sqrt(sumSq / count).toFloat()
            return (rms * 4.0f).coerceIn(0f, 1f)
        }
    }
}
