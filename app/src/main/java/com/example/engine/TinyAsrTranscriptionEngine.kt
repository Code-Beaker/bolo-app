package com.example.engine

import android.util.Log
import com.example.models.DictationDraft
import com.example.models.TranscriptionSource
import com.example.utils.TimeFormatter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

/**
 * Fully offline speech-to-text engine powered by Telegram's TinyASR (INT4)
 * runtime (`dkaraush/tinyasr`). Loads `en-es-it-pt.tzf` + `silero_vad.onnx`
 * from disk via `tinyasr_load_file` once on [Dispatchers.IO].
 */
class TinyAsrTranscriptionEngine(
    private val modelDir: File,
    private val scope: CoroutineScope,
    private val backend: SpeechModelBackend = SpeechModelBackend.TINYASR_EN_ES_IT_PT,
) : TranscriptionEngine {

    private val asrFileName: String = backend.files
        .firstOrNull { it.finalFileName.endsWith(".tzf") }
        ?.finalFileName
        ?: "en-es-it-pt.tzf"

    override val engineName: String = backend.displayName
    override val isSimulated: Boolean = false

    private val _modelState = MutableStateFlow<ModelLoadState>(
        if (ModelDownloader.hasAllModelFiles(modelDir, backend)) {
            ModelLoadState.Loading
        } else {
            ModelLoadState.NotDownloaded
        },
    )
    override val modelState: StateFlow<ModelLoadState> = _modelState.asStateFlow()

    private val recorder = PcmAudioRecorder(scope)
    private val initMutex = Mutex()
    private val decodeMutex = Mutex()
    private var modelHandle: Long = 0L
    private var loadDeferred: CompletableDeferred<Result<Long>>? = null

    override fun warmUp() {
        if (!ModelDownloader.hasAllModelFiles(modelDir, backend)) {
            _modelState.value = ModelLoadState.NotDownloaded
            return
        }
        scope.launch(Dispatchers.IO) {
            ensureModelLoaded()
        }
    }

    private suspend fun ensureModelLoaded(): Result<Long> {
        if (!ModelDownloader.hasAllModelFiles(modelDir, backend)) {
            _modelState.value = ModelLoadState.NotDownloaded
            return Result.failure(IllegalStateException("TinyASR model has not been downloaded yet."))
        }
        val deferred = initMutex.withLock {
            if (modelHandle != 0L) return Result.success(modelHandle)
            loadDeferred?.let { return@withLock it }
            val created = CompletableDeferred<Result<Long>>()
            loadDeferred = created
            _modelState.value = ModelLoadState.Loading
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val asrFile = File(modelDir, asrFileName)
                    val vadFile = File(modelDir, "silero_vad.onnx")
                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                    val handle = TinyAsrNative.nativeLoad(
                        asrPath = asrFile.absolutePath,
                        vadPath = vadFile.absolutePath,
                        threads = threads,
                    )
                    if (handle == 0L) {
                        error("TinyASR returned a null handle.")
                    }
                    handle
                }
                initMutex.withLock {
                    result.onSuccess { loaded ->
                        modelHandle = loaded
                        _modelState.value = ModelLoadState.Ready
                        Log.i(TAG, "Loaded TinyASR model from ${modelDir.absolutePath}")
                    }.onFailure { err ->
                        loadDeferred = null
                        val message = err.message ?: "Failed to load TinyASR model."
                        _modelState.value = ModelLoadState.Error(message)
                        Log.e(TAG, "Failed to load TinyASR model", err)
                    }
                }
                created.complete(result)
            }
            created
        }
        return deferred.await()
    }

    override fun startRecording(): Result<Unit> {
        if (_modelState.value != ModelLoadState.Ready) {
            return Result.failure(
                IllegalStateException(
                    when (val state = _modelState.value) {
                        ModelLoadState.NotDownloaded -> "Download the speech model first."
                        ModelLoadState.Loading -> "TinyASR model is still loading…"
                        is ModelLoadState.Error -> state.message
                        ModelLoadState.Ready -> ""
                    },
                ),
            )
        }
        return recorder.start()
    }

    override fun pauseRecording() {
        recorder.pause()
    }

    override fun resumeRecording() {
        recorder.resume()
    }

    override fun cancelRecording() {
        recorder.cancel()
    }

    override suspend fun stopAndTranscribe(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): Result<DictationDraft> = withContext(Dispatchers.IO) {
        val samples = recorder.stopAndConsumeSamples()
        if (samples.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("No audio recorded."))
        }

        val handle = ensureModelLoaded().getOrElse { err ->
            return@withContext Result.failure(err)
        }

        val lang = mapLanguageCode(languageCode, backend)
        val rawJsonLines = decodeMutex.withLock {
            runCatching {
                TinyAsrNative.nativeTranscribeFile(handle, lang, samples)
            }
        }.getOrElse { err ->
            return@withContext Result.failure(err)
        }

        val text = parseTranscriptJson(rawJsonLines)
        val measuredSeconds = (samples.size / PcmAudioRecorder.SAMPLE_RATE_HZ)
            .coerceAtLeast(durationSeconds)
            .coerceAtLeast(1)

        Result.success(
            DictationDraft(
                text = text,
                durationSeconds = measuredSeconds,
                wordCount = TimeFormatter.countWords(text),
                languageCode = languageCode,
                source = source,
            ),
        )
    }

    override fun sampleWaveformLevels(tick: Float, barCount: Int, isActive: Boolean): List<Float> {
        val amp = recorder.currentAmplitude
        return List(barCount) { index ->
            if (!isActive) {
                0.14f + 0.04f * abs(sin(tick * 0.8f + index * 0.7f))
            } else {
                val centerWeight = 1f - abs(index - (barCount - 1) / 2f) / ((barCount + 1) / 2f)
                val waveA = abs(sin(tick * 3.1f + index * 0.92f))
                val waveB = abs(sin(tick * 1.7f - index * 0.54f))
                val energy = if (amp > 0.01f) amp else (0.5f * waveA + 0.5f * waveB) * 0.55f
                (0.14f + energy * (0.42f + 0.48f * centerWeight) * (0.65f + 0.35f * waveA))
                    .coerceIn(0.12f, 1.0f)
            }
        }
    }

    override fun generateDraft(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): DictationDraft {
        return DictationDraft(
            text = "",
            durationSeconds = durationSeconds.coerceAtLeast(1),
            wordCount = 0,
            languageCode = languageCode,
            source = source,
        )
    }

    override fun release() {
        recorder.cancel()
        val toFree = modelHandle
        modelHandle = 0L
        loadDeferred = null
        if (toFree != 0L) {
            TinyAsrNative.nativeFree(toFree)
        }
    }

    companion object {
        private const val TAG = "TinyAsrEngine"

        internal fun mapLanguageCode(
            languageCode: String,
            backend: SpeechModelBackend = SpeechModelBackend.TINYASR_EN_ES_IT_PT,
        ): String {
            val supported = backend.supportedLanguages.ifEmpty { listOf("en", "es", "it", "pt") }
            val prefix = languageCode.substringBefore('-').lowercase()
            return if (prefix in supported) prefix else supported.first()
        }

        internal fun parseTranscriptJson(rawLines: String): String {
            if (rawLines.isBlank()) return ""
            val parts = mutableListOf<String>()
            rawLines.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { line ->
                    runCatching {
                        val arr = JSONArray(line)
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val word = obj.optString("text", "").trim()
                            if (word.isNotEmpty()) {
                                parts.add(word)
                            }
                        }
                    }
                }
            return parts.joinToString(" ")
                .replace(" ,", ",")
                .replace(" .", ".")
                .replace(" ?", "?")
                .replace(" !", "!")
                .trim()
        }
    }
}
