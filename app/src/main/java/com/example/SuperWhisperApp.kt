package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.DictionaryRepository
import com.example.data.PreferencesRepository
import com.example.data.TranscriptionRepository
import com.example.engine.ModelDownloader
import com.example.engine.SherpaOnnxTranscriptionEngine
import com.example.engine.SpeechModelBackend
import com.example.engine.SwitchableTranscriptionEngine
import com.example.engine.TinyAsrTranscriptionEngine
import com.example.engine.TranscriptionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.getInstance(application)
    val transcriptionRepository: TranscriptionRepository =
        TranscriptionRepository(database.transcriptionDao())
    val dictionaryRepository: DictionaryRepository =
        DictionaryRepository(database.dictionaryDao())
    val preferencesRepository: PreferencesRepository =
        PreferencesRepository(application)
    val modelDownloader: ModelDownloader =
        ModelDownloader(application, appScope)
    val switchableEngine: SwitchableTranscriptionEngine = SwitchableTranscriptionEngine(
        scope = appScope,
        engines = mapOf(
            SpeechModelBackend.WHISPER_BASE_EN to SherpaOnnxTranscriptionEngine(
                modelDir = modelDownloader.dirFor(SpeechModelBackend.WHISPER_BASE_EN),
                scope = appScope,
            ),
            SpeechModelBackend.TINYASR_EN_ES_IT_PT to TinyAsrTranscriptionEngine(
                modelDir = modelDownloader.dirFor(SpeechModelBackend.TINYASR_EN_ES_IT_PT),
                scope = appScope,
            ),
        ),
        initialBackend = modelDownloader.selectedBackend.value,
    )
    val transcriptionEngine: TranscriptionEngine = switchableEngine

    init {
        if (modelDownloader.hasAllFiles()) {
            transcriptionEngine.warmUp()
        }
        appScope.launch {
            transcriptionRepository.seedIfEmpty()
            dictionaryRepository.seedIfEmpty()
        }
    }
}

class SuperWhisperApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
