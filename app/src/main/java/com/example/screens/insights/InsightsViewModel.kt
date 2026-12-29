package com.example.screens.insights

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SuperWhisperApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class InsightsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as SuperWhisperApp).container

    val stats: StateFlow<InsightsStats> = container.transcriptionRepository.allEntries
        .map { entries -> InsightsStats.compute(entries) }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = InsightsStats(),
        )
}
