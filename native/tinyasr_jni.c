#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include "tinyasr.h"

static void throw_runtime(JNIEnv *env, const char *msg) {
    jclass ex = (*env)->FindClass(env, "java/lang/IllegalStateException");
    if (ex != NULL) {
        (*env)->ThrowNew(env, ex, msg != NULL ? msg : "tinyasr error");
    }
}

JNIEXPORT jint JNICALL
Java_com_example_engine_TinyAsrNative_nativeVersion(JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    return (jint)tinyasr_version();
}

JNIEXPORT jlong JNICALL
Java_com_example_engine_TinyAsrNative_nativeLoad(
    JNIEnv *env,
    jobject thiz,
    jstring asr_path,
    jstring vad_path,
    jint threads
) {
    (void)thiz;
    if (asr_path == NULL || vad_path == NULL) {
        throw_runtime(env, "Model path is null");
        return 0;
    }

    const char *c_asr = (*env)->GetStringUTFChars(env, asr_path, NULL);
    const char *c_vad = (*env)->GetStringUTFChars(env, vad_path, NULL);
    if (c_asr == NULL || c_vad == NULL) {
        if (c_asr) (*env)->ReleaseStringUTFChars(env, asr_path, c_asr);
        if (c_vad) (*env)->ReleaseStringUTFChars(env, vad_path, c_vad);
        throw_runtime(env, "Failed to read model path string");
        return 0;
    }

    char err[512];
    err[0] = '\0';
    tinyasr_models *m = tinyasr_load_file(c_asr, c_vad, err, sizeof(err));

    (*env)->ReleaseStringUTFChars(env, asr_path, c_asr);
    (*env)->ReleaseStringUTFChars(env, vad_path, c_vad);

    if (m == NULL) {
        throw_runtime(env, err[0] != '\0' ? err : "tinyasr_load_file failed");
        return 0;
    }

    if (threads > 0) {
        tinyasr_set_threads(m, (uint32_t)threads);
    }
    return (jlong)(intptr_t)m;
}

JNIEXPORT void JNICALL
Java_com_example_engine_TinyAsrNative_nativeFree(JNIEnv *env, jobject thiz, jlong handle) {
    (void)env;
    (void)thiz;
    if (handle != 0) {
        tinyasr_free((tinyasr_models *)(intptr_t)handle);
    }
}

/*
 * Transcribes 16 kHz mono float samples using tinyasr's full-context file pass.
 * Returns a newline-delimited stream of JSON array strings produced by tinyasr_file_next().
 */
JNIEXPORT jstring JNICALL
Java_com_example_engine_TinyAsrNative_nativeTranscribeFile(
    JNIEnv *env,
    jobject thiz,
    jlong handle,
    jstring lang,
    jfloatArray pcm_array
) {
    (void)thiz;
    if (handle == 0 || lang == NULL || pcm_array == NULL) {
        return (*env)->NewStringUTF(env, "");
    }

    tinyasr_models *m = (tinyasr_models *)(intptr_t)handle;
    const char *c_lang = (*env)->GetStringUTFChars(env, lang, NULL);
    if (c_lang == NULL) {
        return (*env)->NewStringUTF(env, "");
    }

    char err[512];
    err[0] = '\0';
    tinyasr_file *f = tinyasr_file_new(m, c_lang, 0, err, sizeof(err));
    (*env)->ReleaseStringUTFChars(env, lang, c_lang);

    if (f == NULL) {
        throw_runtime(env, err[0] != '\0' ? err : "tinyasr_file_new failed");
        return NULL;
    }

    jsize len = (*env)->GetArrayLength(env, pcm_array);
    jfloat *samples = (*env)->GetFloatArrayElements(env, pcm_array, NULL);
    if (samples != NULL && len > 0) {
        tinyasr_file_push(f, samples, (size_t)len);
    }
    if (samples != NULL) {
        (*env)->ReleaseFloatArrayElements(env, pcm_array, samples, JNI_ABORT);
    }
    tinyasr_file_finish(f);

    size_t cap = 4096;
    size_t used = 0;
    char *out = (char *)malloc(cap);
    if (out == NULL) {
        tinyasr_file_free(f);
        throw_runtime(env, "Out of memory allocating transcript buffer");
        return NULL;
    }
    out[0] = '\0';

    const char *chunk;
    while ((chunk = tinyasr_file_next(f)) != NULL) {
        size_t clen = strlen(chunk);
        if (clen == 0) continue;
        if (used + clen + 2 > cap) {
            size_t next_cap = cap * 2;
            while (next_cap < used + clen + 2) next_cap *= 2;
            char *grown = (char *)realloc(out, next_cap);
            if (grown == NULL) {
                free(out);
                tinyasr_file_free(f);
                throw_runtime(env, "Out of memory growing transcript buffer");
                return NULL;
            }
            out = grown;
            cap = next_cap;
        }
        if (used > 0) {
            out[used++] = '\n';
        }
        memcpy(out + used, chunk, clen);
        used += clen;
        out[used] = '\0';
    }

    tinyasr_file_free(f);
    jstring result = (*env)->NewStringUTF(env, out);
    free(out);
    return result;
}
