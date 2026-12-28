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

data class ModelFileSpec(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
)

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
 * Downloads and verifies the offline Whisper `base.en` int8 model files into
 * `filesDir/model` using only standard JDK/Android APIs (no extra libraries).
 * Supports resuming interrupted downloads via `.part` files and verifies
 * SHA-256 checksums before moving files to their final paths.
 */
class ModelDownloader(
    private val context: Context,
    private val scope: CoroutineScope,
    val modelDir: File = File(context.filesDir, MODEL_DIR_NAME),
) {
    private val _state = MutableStateFlow<ModelDownloadState>(
        if (hasAllModelFiles(modelDir)) ModelDownloadState.Ready else ModelDownloadState.NeedsDownload,
    )
    val state: StateFlow<ModelDownloadState> = _state.asStateFlow()

    private var downloadJob: Job? = null

    fun hasAllFiles(): Boolean = hasAllModelFiles(modelDir)

    fun refreshReadiness() {
        if (downloadJob?.isActive == true) return
        _state.value = if (hasAllModelFiles(modelDir)) {
            ModelDownloadState.Ready
        } else {
            ModelDownloadState.NeedsDownload
        }
    }

    fun availableStorageBytes(): Long {
        return try {
            val target = if (modelDir.exists()) modelDir else context.filesDir
            val stat = StatFs(target.absolutePath)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    fun hasEnoughStorage(): Boolean {
        val remaining = (TOTAL_BYTES - alreadyDownloadedBytes()).coerceAtLeast(0L)
        return availableStorageBytes() >= remaining + SAFETY_BUFFER_BYTES
    }

    fun alreadyDownloadedBytes(): Long = computeDownloadedBytes(modelDir)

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

    fun startDownload(onReady: () -> Unit = {}) {
        if (downloadJob?.isActive == true) return
        if (hasAllModelFiles(modelDir)) {
            _state.value = ModelDownloadState.Ready
            onReady()
            return
        }
        if (!hasEnoughStorage()) {
            _state.value = ModelDownloadState.Error(
                message = "Not enough free storage. Please free up at least ${formatMb(REQUIRED_BYTES)} and retry.",
                bytesDownloaded = alreadyDownloadedBytes(),
                totalBytes = TOTAL_BYTES,
            )
            return
        }

        downloadJob = scope.launch(Dispatchers.IO) {
            try {
                if (!modelDir.exists() && !modelDir.mkdirs()) {
                    throw IOException("Could not create model directory.")
                }

                var completedBytes = 0L
                for ((index, spec) in MODEL_FILES.withIndex()) {
                    val finalFile = File(modelDir, spec.fileName)
                    if (finalFile.exists() && finalFile.length() == spec.sizeBytes) {
                        _state.value = ModelDownloadState.Verifying(
                            currentFileName = spec.fileName,
                            fileIndex = index + 1,
                            totalFiles = MODEL_FILES.size,
                        )
                        if (verifySha256(finalFile, spec.sha256)) {
                            completedBytes += spec.sizeBytes
                            continue
                        } else {
                            finalFile.delete()
                        }
                    }

                    downloadSingleFile(
                        spec = spec,
                        fileIndex = index + 1,
                        completedBytesBefore = completedBytes,
                    )
                    completedBytes += spec.sizeBytes
                }

                _state.value = ModelDownloadState.Ready
                withContext(Dispatchers.Main) {
                    onReady()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ModelDownloadState.Error(
                    message = e.message ?: "Download failed. Check your connection and try again.",
                    bytesDownloaded = alreadyDownloadedBytes(),
                    totalBytes = TOTAL_BYTES,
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
        spec: ModelFileSpec,
        fileIndex: Int,
        completedBytesBefore: Long,
    ) {
        val partFile = File(modelDir, "${spec.fileName}.part")
        val finalFile = File(modelDir, spec.fileName)
        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        if (existingBytes > spec.sizeBytes) {
            partFile.delete()
            existingBytes = 0L
        }

        if (existingBytes < spec.sizeBytes) {
            val url = "$BASE_URL${spec.fileName}"
            val conn = openWithRedirects(url, existingBytes)
            try {
                val code = conn.responseCode
                val append = when (code) {
                    HttpURLConnection.HTTP_PARTIAL -> existingBytes > 0L
                    HttpURLConnection.HTTP_OK -> {
                        existingBytes = 0L
                        false
                    }
                    416 -> {
                        // Range not satisfiable: assume .part reached/exceeded server size and verify below.
                        return
                    }
                    else -> throw IOException("Server returned HTTP $code for ${spec.fileName}.")
                }

                var fileDownloaded = existingBytes
                _state.value = ModelDownloadState.Downloading(
                    currentFileName = spec.fileName,
                    fileIndex = fileIndex,
                    totalFiles = MODEL_FILES.size,
                    bytesDownloaded = completedBytesBefore + fileDownloaded,
                    totalBytes = TOTAL_BYTES,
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
                                    totalFiles = MODEL_FILES.size,
                                    bytesDownloaded = completedBytesBefore + fileDownloaded,
                                    totalBytes = TOTAL_BYTES,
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
            totalFiles = MODEL_FILES.size,
        )

        if (!partFile.exists() || !verifySha256(partFile, spec.sha256)) {
            partFile.delete()
            throw IOException("Checksum verification failed for ${spec.fileName}. Please retry.")
        }

        if (finalFile.exists()) {
            finalFile.delete()
        }
        if (!partFile.renameTo(finalFile)) {
            throw IOException("Failed to finalize ${spec.fileName}.")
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
        const val MODEL_DIR_NAME = "model"
        const val BASE_URL =
            "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-base.en/resolve/main/"

        val MODEL_FILES = listOf(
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
        )

        val TOTAL_BYTES: Long = MODEL_FILES.sumOf { it.sizeBytes }
        const val SAFETY_BUFFER_BYTES: Long = 50L * 1024L * 1024L
        val REQUIRED_BYTES: Long = TOTAL_BYTES + SAFETY_BUFFER_BYTES

        private const val BUFFER_SIZE_BYTES = 64 * 1024
        private const val PROGRESS_THROTTLE_MS = 120L
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 6

        fun hasAllModelFiles(dir: File): Boolean {
            return MODEL_FILES.all { spec ->
                val f = File(dir, spec.fileName)
                f.exists() && f.isFile && f.length() == spec.sizeBytes
            }
        }

        internal fun computeDownloadedBytes(dir: File): Long {
            if (!dir.exists()) return 0L
            return MODEL_FILES.sumOf { spec ->
                val finalFile = File(dir, spec.fileName)
                if (finalFile.exists() && finalFile.length() == spec.sizeBytes) {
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
