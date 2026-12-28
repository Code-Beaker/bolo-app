package com.example.engine

import android.util.Log
import com.example.models.DictationDraft
import com.example.models.TranscriptionSource
import com.example.utils.TimeFormatter
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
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
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

/**
 * Fully offline speech-to-text engine powered by sherpa-onnx and Whisper
 * `base.en` int8 files stored under `filesDir/model` (loaded via absolute file
 * paths with `assetManager = null`). Loads the model once on [Dispatchers.IO],
 * captures 16 kHz mono audio via [PcmAudioRecorder], and transcribes on stop.
 */
class SherpaOnnxTranscriptionEngine(
    private val modelDir: File,
    private val scope: CoroutineScope,
) : TranscriptionEngine {

    override val engineName: String = "sherpa-onnx Whisper base.en (int8)"
    override val isSimulated: Boolean = false

    private val _modelState = MutableStateFlow<ModelLoadState>(
        if (ModelDownloader.hasAllModelFiles(modelDir)) {
            ModelLoadState.Loading
        } else {
            ModelLoadState.NotDownloaded
        },
    )
    override val modelState: StateFlow<ModelLoadState> = _modelState.asStateFlow()

    private val recorder = PcmAudioRecorder(scope)
    private val initMutex = Mutex()
    private val decodeMutex = Mutex()
    private var recognizer: OfflineRecognizer? = null
    private var loadDeferred: CompletableDeferred<Result<OfflineRecognizer>>? = null

    override fun warmUp() {
        if (!ModelDownloader.hasAllModelFiles(modelDir)) {
            _modelState.value = ModelLoadState.NotDownloaded
            return
        }
        scope.launch(Dispatchers.IO) {
            ensureRecognizerLoaded()
        }
    }

    private suspend fun ensureRecognizerLoaded(): Result<OfflineRecognizer> {
        if (!ModelDownloader.hasAllModelFiles(modelDir)) {
            _modelState.value = ModelLoadState.NotDownloaded
            return Result.failure(IllegalStateException("Offline speech model has not been downloaded yet."))
        }
        val deferred = initMutex.withLock {
            recognizer?.let { return Result.success(it) }
            loadDeferred?.let { return@withLock it }
            val created = CompletableDeferred<Result<OfflineRecognizer>>()
            loadDeferred = created
            _modelState.value = ModelLoadState.Loading
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val encoderFile = File(modelDir, "base.en-encoder.int8.onnx")
                    val decoderFile = File(modelDir, "base.en-decoder.int8.onnx")
                    val tokensFile = File(modelDir, "base.en-tokens.txt")
                    val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
                    val config = OfflineRecognizerConfig(
                        featConfig = FeatureConfig(
                            sampleRate = PcmAudioRecorder.SAMPLE_RATE_HZ,
                            featureDim = 80,
                        ),
                        modelConfig = OfflineModelConfig(
                            whisper = OfflineWhisperModelConfig(
                                encoder = encoderFile.absolutePath,
                                decoder = decoderFile.absolutePath,
                                language = "en",
                                task = "transcribe",
                            ),
                            tokens = tokensFile.absolutePath,
                            numThreads = threads,
                            provider = "cpu",
                        ),
                    )
                    OfflineRecognizer(assetManager = null, config = config)
                }
                initMutex.withLock {
                    result.onSuccess { loaded ->
                        recognizer = loaded
                        _modelState.value = ModelLoadState.Ready
                        Log.i(TAG, "Loaded Whisper base.en int8 model from ${modelDir.absolutePath}")
                    }.onFailure { err ->
                        loadDeferred = null
                        val message = err.message ?: "Failed to load offline Whisper model."
                        _modelState.value = ModelLoadState.Error(message)
                        Log.e(TAG, "Failed to load sherpa-onnx model", err)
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
                        ModelLoadState.Loading -> "Speech model is still loading…"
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

        val loaded = ensureRecognizerLoaded().getOrElse { err ->
            return@withContext Result.failure(err)
        }

        val text = decodeMutex.withLock {
            val stream = loaded.createStream()
            try {
                stream.acceptWaveform(samples, PcmAudioRecorder.SAMPLE_RATE_HZ)
                loaded.decode(stream)
                loaded.getResult(stream).text.trim()
            } finally {
                stream.release()
            }
        }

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
        val toRelease = recognizer
        recognizer = null
        loadDeferred = null
        toRelease?.release()
    }

    companion object {
        private const val TAG = "SherpaWhisperEngine"
    }
}
