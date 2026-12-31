package com.example.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

enum class SpeechModelBackend(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val dirName: String,
    val baseUrl: String,
    val files: List<ModelFileSpec>,
    val supportedLanguages: List<String> = emptyList(),
) {
    WHISPER_BASE_EN(
        id = "whisper_base_en",
        displayName = "Whisper base.en (int8)",
        subtitle = "English · sherpa-onnx · higher memory",
        dirName = "model",
        baseUrl = "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-base.en/resolve/main/",
        files = listOf(
            ModelFileSpec(
                fileName = "base.en-encoder.int8.onnx",
                sizeBytes = 29_120_534L,
                sha256 = "ef6b936f4c9b1d90a3b68634b60c4ed8576b26172b33c2535ec0e933c9edb823",
            ),
            ModelFileSpec(
                fileName = "base.en-decoder.int8.onnx",
                sizeBytes = 130_669_978L,
                sha256 = "f7162ad6db2dbef16cfaeaa7f945b9d7dd9c1b8d472f6aca82f2273d185e4d41",
            ),
            ModelFileSpec(
                fileName = "base.en-tokens.txt",
                sizeBytes = 835_554L,
                sha256 = "306cd27f03c1a714eca7108e03d66b7dc042abe8c258b44c199a7ed9838dd930",
            ),
        ),
    ),
    TINYASR_EN_ES_IT_PT(
        id = "tinyasr_en_es_it_pt",
        displayName = "Telegram TinyASR (int4)",
        subtitle = "EN / ES / IT / PT · ultra-light & fast",
        dirName = "model_tinyasr",
        baseUrl = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/",
        supportedLanguages = listOf("en", "es", "it", "pt"),
        files = listOf(
            ModelFileSpec(
                fileName = "en-es-it-pt.tzf.gz",
                sizeBytes = 32_201_841L,
                sha256 = "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20",
                unzippedFileName = "en-es-it-pt.tzf",
            ),
            ModelFileSpec(
                fileName = "silero_vad.onnx.gz",
                sizeBytes = 1_936_861L,
                sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
                unzippedFileName = "silero_vad.onnx",
            ),
        ),
    ),
    TINYASR_TA_TE_KN_ML(
        id = "tinyasr_ta_te_kn_ml",
        displayName = "TinyASR South India (int4)",
        subtitle = "Malayalam / Tamil / Telugu / Kannada",
        dirName = "model_tinyasr_ta_te_kn_ml",
        baseUrl = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/",
        supportedLanguages = listOf("ml", "ta", "te", "kn"),
        files = listOf(
            ModelFileSpec(
                fileName = "ta-te-kn-ml.tzf.gz",
                sizeBytes = 38_749_394L,
                sha256 = "650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853",
                unzippedFileName = "ta-te-kn-ml.tzf",
            ),
            ModelFileSpec(
                fileName = "silero_vad.onnx.gz",
                sizeBytes = 1_936_861L,
                sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
                unzippedFileName = "silero_vad.onnx",
            ),
        ),
    ),
    TINYASR_HI_MR_UR(
        id = "tinyasr_hi_mr_ur",
        displayName = "TinyASR Hindi / Marathi / Urdu (int4)",
        subtitle = "Hindi / Marathi / Urdu",
        dirName = "model_tinyasr_hi_mr_ur",
        baseUrl = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/",
        supportedLanguages = listOf("hi", "mr", "ur"),
        files = listOf(
            ModelFileSpec(
                fileName = "hi-mr-ur.tzf.gz",
                sizeBytes = 31_845_582L,
                sha256 = "e3e961db0dfb0fc7508b70015280a1e7aae97d5a458840ca08b7d475e59a94ed",
                unzippedFileName = "hi-mr-ur.tzf",
            ),
            ModelFileSpec(
                fileName = "silero_vad.onnx.gz",
                sizeBytes = 1_936_861L,
                sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
                unzippedFileName = "silero_vad.onnx",
            ),
        ),
    ),
    TINYASR_GU_BN_PA_SI_OR_AS(
        id = "tinyasr_gu_bn_pa_si_or_as",
        displayName = "TinyASR East & West India (int4)",
        subtitle = "Gujarati / Bengali / Punjabi / Sinhala / Odia / Assamese",
        dirName = "model_tinyasr_gu_bn_pa_si_or_as",
        baseUrl = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/",
        supportedLanguages = listOf("gu", "bn", "pa", "si", "or", "as"),
        files = listOf(
            ModelFileSpec(
                fileName = "gu-bn-pa-si-or-as.tzf.gz",
                sizeBytes = 38_290_793L,
                sha256 = "5199fb8981ed019731d7baa1b078043607814b9c10ee76f0ef741a4583d9c83d",
                unzippedFileName = "gu-bn-pa-si-or-as.tzf",
            ),
            ModelFileSpec(
                fileName = "silero_vad.onnx.gz",
                sizeBytes = 1_936_861L,
                sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
                unzippedFileName = "silero_vad.onnx",
            ),
        ),
    ),
    TINYASR_BN(
        id = "tinyasr_bn",
        displayName = "TinyASR Bengali (int4)",
        subtitle = "Bengali · dedicated pack",
        dirName = "model_tinyasr_bn",
        baseUrl = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/",
        supportedLanguages = listOf("bn"),
        files = listOf(
            ModelFileSpec(
                fileName = "bn.tzf.gz",
                sizeBytes = 35_834_382L,
                sha256 = "acf676cdf33b97072f83224a5af7af105f1a4d86d7e448b6a4afc5d387cba791",
                unzippedFileName = "bn.tzf",
            ),
            ModelFileSpec(
                fileName = "silero_vad.onnx.gz",
                sizeBytes = 1_936_861L,
                sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
                unzippedFileName = "silero_vad.onnx",
            ),
        ),
    ),
    ;

    val totalDownloadBytes: Long get() = files.sumOf { it.sizeBytes }
    val requiredFreeBytes: Long get() = totalDownloadBytes + ModelDownloader.SAFETY_BUFFER_BYTES
}

data class ModelFileSpec(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val unzippedFileName: String? = null,
) {
    val finalFileName: String get() = unzippedFileName ?: fileName
    val isGzipped: Boolean get() = unzippedFileName != null
}

sealed interface ModelDownloadState {
    data object NeedsDownload : ModelDownloadState
    data class Downloading(
        val currentFileName: String,
        val fileIndex: Int,
        val totalFiles: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : ModelDownloadState
    data class Verifying(
        val currentFileName: String,
        val fileIndex: Int,
        val totalFiles: Int,
    ) : ModelDownloadState
    data object Ready : ModelDownloadState
    data class Error(
        val message: String,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : ModelDownloadState
}

/**
 * Downloads and verifies offline speech models into `filesDir/<backend.dirName>`
 * using only standard JDK/Android APIs (no extra libraries). Supports resuming
 * interrupted downloads via `.part` files, verifies SHA-256 checksums before
 * renaming, and decompresses `.gz` packs for Telegram TinyASR.
 */
class ModelDownloader(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedBackend = MutableStateFlow(loadInitialBackend())
    val selectedBackend: StateFlow<SpeechModelBackend> = _selectedBackend.asStateFlow()

    val modelDir: File
        get() = dirFor(SpeechModelBackend.WHISPER_BASE_EN)

    private val _state = MutableStateFlow<ModelDownloadState>(
        if (hasAllFiles(_selectedBackend.value)) {
            ModelDownloadState.Ready
        } else {
            ModelDownloadState.NeedsDownload
        },
    )
    val state: StateFlow<ModelDownloadState> = _state.asStateFlow()

    private var downloadJob: Job? = null

    private fun loadInitialBackend(): SpeechModelBackend {
        val savedId = prefs.getString(KEY_BACKEND, null)
        SpeechModelBackend.entries.firstOrNull { it.id == savedId }?.let { return it }
        if (hasAllFiles(SpeechModelBackend.TINYASR_EN_ES_IT_PT)) {
            return SpeechModelBackend.TINYASR_EN_ES_IT_PT
        }
        return SpeechModelBackend.WHISPER_BASE_EN
    }

    fun dirFor(backend: SpeechModelBackend): File = File(context.filesDir, backend.dirName)

    fun hasAllFiles(backend: SpeechModelBackend = _selectedBackend.value): Boolean {
        return hasAllModelFiles(dirFor(backend), backend)
    }

    fun selectBackend(backend: SpeechModelBackend) {
        if (downloadJob?.isActive == true) {
            downloadJob?.cancel()
            downloadJob = null
        }
        _selectedBackend.value = backend
        prefs.edit().putString(KEY_BACKEND, backend.id).apply()
        _state.value = if (hasAllFiles(backend)) {
            ModelDownloadState.Ready
        } else {
            ModelDownloadState.NeedsDownload
        }
    }

    fun refreshReadiness() {
        if (downloadJob?.isActive == true) return
        val backend = _selectedBackend.value
        _state.value = if (hasAllFiles(backend)) {
            ModelDownloadState.Ready
        } else {
            ModelDownloadState.NeedsDownload
        }
    }

    fun availableStorageBytes(): Long {
        return try {
            val target = dirFor(_selectedBackend.value).let { if (it.exists()) it else context.filesDir }
            StatFs(target.absolutePath).availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    fun hasEnoughStorage(backend: SpeechModelBackend = _selectedBackend.value): Boolean {
        val remaining = (backend.totalDownloadBytes - alreadyDownloadedBytes(backend)).coerceAtLeast(0L)
        return availableStorageBytes() >= remaining + SAFETY_BUFFER_BYTES
    }

    fun alreadyDownloadedBytes(backend: SpeechModelBackend = _selectedBackend.value): Long {
        return computeDownloadedBytes(dirFor(backend), backend)
    }

    fun isOnMeteredNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return cm.isActiveNetworkMetered
        return if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
            false
        } else {
            cm.isActiveNetworkMetered || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        }
    }

    fun startDownload(onReady: (SpeechModelBackend) -> Unit = {}) {
        val backend = _selectedBackend.value
        val targetDir = dirFor(backend)
        if (downloadJob?.isActive == true) return
        if (hasAllFiles(backend)) {
            _state.value = ModelDownloadState.Ready
            onReady(backend)
            return
        }
        if (!hasEnoughStorage(backend)) {
            _state.value = ModelDownloadState.Error(
                message = "Not enough free storage. Please free up at least ${formatMb(backend.requiredFreeBytes)} and retry.",
                bytesDownloaded = alreadyDownloadedBytes(backend),
                totalBytes = backend.totalDownloadBytes,
            )
            return
        }

        downloadJob = scope.launch(Dispatchers.IO) {
            try {
                if (!targetDir.exists() && !targetDir.mkdirs()) {
                    throw IOException("Could not create model directory.")
                }

                var completedBytes = 0L
                for ((index, spec) in backend.files.withIndex()) {
                    val finalFile = File(targetDir, spec.finalFileName)
                    if (isFinalFilePresent(finalFile, spec)) {
                        if (!spec.isGzipped) {
                            _state.value = ModelDownloadState.Verifying(
                                currentFileName = spec.fileName,
                                fileIndex = index + 1,
                                totalFiles = backend.files.size,
                            )
                            if (verifySha256(finalFile, spec.sha256)) {
                                completedBytes += spec.sizeBytes
                                continue
                            } else {
                                finalFile.delete()
                            }
                        } else {
                            completedBytes += spec.sizeBytes
                            continue
                        }
                    }

                    downloadSingleFile(
                        backend = backend,
                        targetDir = targetDir,
                        spec = spec,
                        fileIndex = index + 1,
                        completedBytesBefore = completedBytes,
                    )
                    completedBytes += spec.sizeBytes
                }

                _state.value = ModelDownloadState.Ready
                withContext(Dispatchers.Main) {
                    onReady(backend)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ModelDownloadState.Error(
                    message = e.message ?: "Download failed. Check your connection and try again.",
                    bytesDownloaded = alreadyDownloadedBytes(backend),
                    totalBytes = backend.totalDownloadBytes,
                )
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        refreshReadiness()
    }

    private suspend fun downloadSingleFile(
        backend: SpeechModelBackend,
        targetDir: File,
        spec: ModelFileSpec,
        fileIndex: Int,
        completedBytesBefore: Long,
    ) {
        val partFile = File(targetDir, "${spec.fileName}.part")
        val finalFile = File(targetDir, spec.finalFileName)
        val totalBytes = backend.totalDownloadBytes
        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        if (existingBytes > spec.sizeBytes) {
            partFile.delete()
            existingBytes = 0L
        }

        if (existingBytes < spec.sizeBytes) {
            val url = "${backend.baseUrl}${spec.fileName}"
            val conn = openWithRedirects(url, existingBytes)
            try {
                val code = conn.responseCode
                val append = when (code) {
                    HttpURLConnection.HTTP_PARTIAL -> existingBytes > 0L
                    HttpURLConnection.HTTP_OK -> {
                        existingBytes = 0L
                        false
                    }
                    416 -> return
                    else -> throw IOException("Server returned HTTP $code for ${spec.fileName}.")
                }

                var fileDownloaded = existingBytes
                _state.value = ModelDownloadState.Downloading(
                    currentFileName = spec.fileName,
                    fileIndex = fileIndex,
                    totalFiles = backend.files.size,
                    bytesDownloaded = completedBytesBefore + fileDownloaded,
                    totalBytes = totalBytes,
                )

                val buffer = ByteArray(BUFFER_SIZE_BYTES)
                var lastEmitTime = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(partFile, append).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            fileDownloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= PROGRESS_THROTTLE_MS || fileDownloaded >= spec.sizeBytes) {
                                lastEmitTime = now
                                _state.value = ModelDownloadState.Downloading(
                                    currentFileName = spec.fileName,
                                    fileIndex = fileIndex,
                                    totalFiles = backend.files.size,
                                    bytesDownloaded = completedBytesBefore + fileDownloaded,
                                    totalBytes = totalBytes,
                                )
                            }
                        }
                        output.flush()
                    }
                }
            } finally {
                conn.disconnect()
            }
        }

        _state.value = ModelDownloadState.Verifying(
            currentFileName = spec.fileName,
            fileIndex = fileIndex,
            totalFiles = backend.files.size,
        )

        if (!partFile.exists() || !verifySha256(partFile, spec.sha256)) {
            partFile.delete()
            throw IOException("Checksum verification failed for ${spec.fileName}. Please retry.")
        }

        if (spec.isGzipped) {
            val tempOut = File(targetDir, "${spec.finalFileName}.tmp")
            try {
                GZIPInputStream(FileInputStream(partFile)).use { gz ->
                    FileOutputStream(tempOut).use { out ->
                        gz.copyTo(out, BUFFER_SIZE_BYTES)
                    }
                }
                if (finalFile.exists()) finalFile.delete()
                if (!tempOut.renameTo(finalFile)) {
                    throw IOException("Failed to finalize ${spec.finalFileName}.")
                }
                partFile.delete()
            } catch (e: Exception) {
                tempOut.delete()
                throw e
            }
        } else {
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                throw IOException("Failed to finalize ${spec.finalFileName}.")
            }
        }
    }

    private fun openWithRedirects(initialUrl: String, rangeStart: Long): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept-Encoding", "identity")
                if (rangeStart > 0L) {
                    setRequestProperty("Range", "bytes=$rangeStart-")
                }
            }
            val code = conn.responseCode
            if (code in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308,
                )
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect without Location header.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while downloading model file.")
    }

    companion object {
        private const val PREFS_NAME = "superwhisper_model_prefs"
        private const val KEY_BACKEND = "selected_backend"

        const val MODEL_DIR_NAME = "model"
        val MODEL_FILES: List<ModelFileSpec> = SpeechModelBackend.WHISPER_BASE_EN.files
        val TOTAL_BYTES: Long = SpeechModelBackend.WHISPER_BASE_EN.totalDownloadBytes
        const val SAFETY_BUFFER_BYTES: Long = 50L * 1024L * 1024L
        val REQUIRED_BYTES: Long = TOTAL_BYTES + SAFETY_BUFFER_BYTES

        private const val BUFFER_SIZE_BYTES = 64 * 1024
        private const val PROGRESS_THROTTLE_MS = 120L
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 6

        private fun isFinalFilePresent(file: File, spec: ModelFileSpec): Boolean {
            if (!file.exists() || !file.isFile) return false
            return if (spec.isGzipped) file.length() > 0L else file.length() == spec.sizeBytes
        }

        fun hasAllModelFiles(
            dir: File,
            backend: SpeechModelBackend = SpeechModelBackend.WHISPER_BASE_EN,
        ): Boolean {
            return backend.files.all { spec ->
                isFinalFilePresent(File(dir, spec.finalFileName), spec)
            }
        }

        internal fun computeDownloadedBytes(
            dir: File,
            backend: SpeechModelBackend = SpeechModelBackend.WHISPER_BASE_EN,
        ): Long {
            if (!dir.exists()) return 0L
            return backend.files.sumOf { spec ->
                val finalFile = File(dir, spec.finalFileName)
                if (isFinalFilePresent(finalFile, spec)) {
                    spec.sizeBytes
                } else {
                    val partFile = File(dir, "${spec.fileName}.part")
                    if (partFile.exists()) partFile.length().coerceAtMost(spec.sizeBytes) else 0L
                }
            }
        }

        internal fun computeSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER_SIZE_BYTES)
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        internal fun verifySha256(file: File, expectedHex: String): Boolean {
            return computeSha256(file).equals(expectedHex, ignoreCase = true)
        }

        fun formatMb(bytes: Long): String {
            val mb = bytes / (1024.0 * 1024.0)
            return "%.1f MB".format(mb)
        }
    }
}
