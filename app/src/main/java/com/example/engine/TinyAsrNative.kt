package com.example.engine

/**
 * Thin JNI binding over Telegram's TinyASR C API (`libtinyasr_jni.so`).
 */
internal object TinyAsrNative {
    private const val LIB_NAME = "tinyasr_jni"

    init {
        System.loadLibrary(LIB_NAME)
    }

    external fun nativeVersion(): Int

    external fun nativeLoad(asrPath: String, vadPath: String, threads: Int): Long

    external fun nativeFree(handle: Long)

    /**
     * Runs TinyASR's full-context file pass on 16 kHz mono float samples and returns
     * newline-delimited JSON arrays produced by `tinyasr_file_next()`.
     */
    external fun nativeTranscribeFile(handle: Long, lang: String, samples: FloatArray): String
}
