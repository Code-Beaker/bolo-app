package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.DictionaryRepository
import com.example.data.PreferencesRepository
import com.example.data.TranscriptionRepository
import com.example.engine.ModelDownloader
import com.example.engine.SherpaOnnxTranscriptionEngine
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
    val transcriptionEngine: TranscriptionEngine =
        SherpaOnnxTranscriptionEngine(modelDownloader.modelDir, appScope)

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
