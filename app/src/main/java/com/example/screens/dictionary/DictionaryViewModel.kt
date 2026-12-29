package com.example.screens.dictionary

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SuperWhisperApp
import com.example.data.DictionaryWordEntity
import com.example.models.DEFAULT_CONTEXT_PROMPT
import com.example.models.DEFAULT_HOTWORDS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DictionaryUiState(
    val hotwords: String = DEFAULT_HOTWORDS,
    val contextPrompt: String = DEFAULT_CONTEXT_PROMPT,
    val savedHotwords: String = DEFAULT_HOTWORDS,
    val savedContextPrompt: String = DEFAULT_CONTEXT_PROMPT,
    val hasUnsavedChanges: Boolean = false,
    val replacements: List<DictionaryWordEntity> = emptyList(),
    val selectedReplacementId: Long? = null,
    val editingReplacement: DictionaryWordEntity? = null,
    val showAddDialog: Boolean = false,
    val justSaved: Boolean = false,
)

class DictionaryViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as SuperWhisperApp).container
    private val repo = container.dictionaryRepository
    private val prefsRepo = container.preferencesRepository

    private val _hotwordsDraft = MutableStateFlow<String?>(null)
    private val _contextDraft = MutableStateFlow<String?>(null)
    private val _selectedId = MutableStateFlow<Long?>(null)
    private val _editingWord = MutableStateFlow<DictionaryWordEntity?>(null)
    private val _showDialog = MutableStateFlow(false)
    private val _justSaved = MutableStateFlow(false)
    private var lastDeleted: DictionaryWordEntity? = null

    val uiState: StateFlow<DictionaryUiState> = combine(
        prefsRepo.preferencesFlow,
        repo.allWords,
        _hotwordsDraft,
        _contextDraft,
        _selectedId,
        _editingWord,
        _showDialog,
        _justSaved,
    ) { values ->
        val prefs = values[0] as com.example.models.AppPreferences
        @Suppress("UNCHECKED_CAST")
        val all = values[1] as List<DictionaryWordEntity>
        val hotwordsDraft = values[2] as String?
        val contextDraft = values[3] as String?
        val selectedId = values[4] as Long?
        val editing = values[5] as DictionaryWordEntity?
        val showDialog = values[6] as Boolean
        val justSaved = values[7] as Boolean

        val currentHotwords = hotwordsDraft ?: prefs.hotwords
        val currentContext = contextDraft ?: prefs.contextPrompt
        val dirty = currentHotwords != prefs.hotwords || currentContext != prefs.contextPrompt
        val resolvedSelection = if (all.any { it.id == selectedId }) selectedId else null

        DictionaryUiState(
            hotwords = currentHotwords,
            contextPrompt = currentContext,
            savedHotwords = prefs.hotwords,
            savedContextPrompt = prefs.contextPrompt,
            hasUnsavedChanges = dirty,
            replacements = all,
            selectedReplacementId = resolvedSelection,
            editingReplacement = editing,
            showAddDialog = showDialog,
            justSaved = justSaved && !dirty,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DictionaryUiState(),
    )

    fun updateHotwords(value: String) {
        _hotwordsDraft.value = value
        _justSaved.value = false
    }

    fun updateContextPrompt(value: String) {
        _contextDraft.value = value
        _justSaved.value = false
    }

    fun saveContextChanges() {
        val state = uiState.value
        val hotwordsToSave = state.hotwords.trim()
        val contextToSave = state.contextPrompt.trim()
        viewModelScope.launch {
            prefsRepo.setDictionaryContext(hotwordsToSave, contextToSave)
            _hotwordsDraft.value = null
            _contextDraft.value = null
            _justSaved.value = true
        }
    }

    fun selectRow(id: Long) {
        _selectedId.value = if (_selectedId.value == id) null else id
    }

    fun openAddDialog() {
        _editingWord.value = null
        _showDialog.value = true
    }

    fun openEditDialog(entry: DictionaryWordEntity) {
        _selectedId.value = entry.id
        _editingWord.value = entry
        _showDialog.value = true
    }

    fun dismissDialog() {
        _showDialog.value = false
        _editingWord.value = null
    }

    fun saveReplacement(heard: String, replaceWith: String): Boolean {
        val cleanedReplace = replaceWith.trim()
        val cleanedHeard = heard.trim()
        if (cleanedReplace.isEmpty()) return false
        val existing = _editingWord.value
        viewModelScope.launch {
            if (existing == null) {
                repo.addWord(term = cleanedReplace, spokenAs = cleanedHeard)
            } else {
                repo.updateWord(existing, term = cleanedReplace, spokenAs = cleanedHeard)
            }
        }
        dismissDialog()
        return true
    }

    fun removeSelectedReplacement(): DictionaryWordEntity? {
        val id = _selectedId.value ?: return null
        val target = uiState.value.replacements.firstOrNull { it.id == id } ?: return null
        lastDeleted = target
        _selectedId.value = null
        viewModelScope.launch {
            repo.deleteById(target.id)
        }
        return target
    }

    fun undoRemove() {
        val entry = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            repo.restore(entry)
        }
    }

    suspend fun currentRules(): List<DictionaryWordEntity> = repo.allWords.first()
}
