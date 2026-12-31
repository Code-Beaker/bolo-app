package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.models.AccentColorOption
import com.example.models.AppPreferences
import com.example.models.DEFAULT_CONTEXT_PROMPT
import com.example.models.DEFAULT_HOTWORDS
import com.example.models.DictationLanguage
import com.example.models.DockSide
import com.example.models.FontMode
import com.example.models.MicPermissionMode
import com.example.models.OverlaySize
import com.example.models.OverlayStyle
import com.example.models.ThemeMode
import com.example.models.WhisperModelOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.superWhisperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "superwhisper_preferences",
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_STYLE = stringPreferencesKey("overlay_style")
        val DOCK_SIDE = stringPreferencesKey("dock_side")
        val BUTTON_SIZE = stringPreferencesKey("button_size")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_MODE = stringPreferencesKey("font_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val WHISPER_MODEL = stringPreferencesKey("whisper_model")
        val HOTWORDS = stringPreferencesKey("hotwords")
        val CONTEXT_PROMPT = stringPreferencesKey("context_prompt")
        val DEFAULT_LANGUAGE = stringPreferencesKey("default_language")
        val MIC_PERMISSION_MODE = stringPreferencesKey("mic_permission_mode")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_SAVE_HISTORY = booleanPreferencesKey("auto_save_history")
        val AUTO_PASTE_ON_STOP = booleanPreferencesKey("auto_paste_on_stop")
        val MINIMAL_RECORDING_PILL = booleanPreferencesKey("minimal_recording_pill")
        val BLUR_EFFECTS_ENABLED = booleanPreferencesKey("blur_effects_enabled")
        val NEW_YEAR_DECORATIONS_ENABLED = booleanPreferencesKey("new_year_decorations_enabled")
        val LAUNCH_AT_STARTUP_UI = booleanPreferencesKey("launch_at_startup_ui")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val preferencesFlow: Flow<AppPreferences> = context.superWhisperDataStore.data.map { prefs ->
        AppPreferences(
            overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            overlayStyle = OverlayStyle.entries.firstOrNull { it.name == prefs[Keys.OVERLAY_STYLE] }
                ?: OverlayStyle.PILL,
            dockSide = DockSide.entries.firstOrNull { it.name == prefs[Keys.DOCK_SIDE] }
                ?: DockSide.RIGHT,
            buttonSize = OverlaySize.entries.firstOrNull { it.name == prefs[Keys.BUTTON_SIZE] }
                ?: OverlaySize.STANDARD,
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.LIGHT,
            fontMode = FontMode.entries.firstOrNull { it.name == prefs[Keys.FONT_MODE] }
                ?: FontMode.EDITORIAL,
            accentColor = AccentColorOption.entries.firstOrNull { it.name == prefs[Keys.ACCENT_COLOR] }
                ?: AccentColorOption.TERRACOTTA,
            selectedWhisperModel = WhisperModelOption.entries.firstOrNull {
                it.id == prefs[Keys.WHISPER_MODEL]
            } ?: WhisperModelOption.TINY_EN,
            hotwords = prefs[Keys.HOTWORDS] ?: DEFAULT_HOTWORDS,
            contextPrompt = prefs[Keys.CONTEXT_PROMPT] ?: DEFAULT_CONTEXT_PROMPT,
            defaultLanguage = DictationLanguage.entries.firstOrNull {
                it.code == prefs[Keys.DEFAULT_LANGUAGE]
            } ?: DictationLanguage.ENGLISH,
            micPermissionMode = MicPermissionMode.entries.firstOrNull {
                it.name == prefs[Keys.MIC_PERMISSION_MODE]
            } ?: MicPermissionMode.OPTIONAL_MIC,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoSaveHistory = prefs[Keys.AUTO_SAVE_HISTORY] ?: true,
            autoPasteOnStop = prefs[Keys.AUTO_PASTE_ON_STOP] ?: true,
            minimalRecordingPill = prefs[Keys.MINIMAL_RECORDING_PILL] ?: false,
            blurEffectsEnabled = prefs[Keys.BLUR_EFFECTS_ENABLED] ?: true,
            newYearDecorationsEnabled = prefs[Keys.NEW_YEAR_DECORATIONS_ENABLED] ?: true,
            launchAtStartupUiOnly = prefs[Keys.LAUNCH_AT_STARTUP_UI] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun setOverlayStyle(style: OverlayStyle) {
        context.superWhisperDataStore.edit { it[Keys.OVERLAY_STYLE] = style.name }
    }

    suspend fun setDockSide(side: DockSide) {
        context.superWhisperDataStore.edit { it[Keys.DOCK_SIDE] = side.name }
    }

    suspend fun setButtonSize(size: OverlaySize) {
        context.superWhisperDataStore.edit { it[Keys.BUTTON_SIZE] = size.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.superWhisperDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFontMode(mode: FontMode) {
        context.superWhisperDataStore.edit { it[Keys.FONT_MODE] = mode.name }
    }

    suspend fun setAccentColor(accent: AccentColorOption) {
        context.superWhisperDataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
    }

    suspend fun setWhisperModel(model: WhisperModelOption) {
        context.superWhisperDataStore.edit { it[Keys.WHISPER_MODEL] = model.id }
    }

    suspend fun setDictionaryContext(hotwords: String, contextPrompt: String) {
        context.superWhisperDataStore.edit {
            it[Keys.HOTWORDS] = hotwords
            it[Keys.CONTEXT_PROMPT] = contextPrompt
        }
    }

    suspend fun setDefaultLanguage(language: DictationLanguage) {
        context.superWhisperDataStore.edit { it[Keys.DEFAULT_LANGUAGE] = language.code }
    }

    suspend fun setMicPermissionMode(mode: MicPermissionMode) {
        context.superWhisperDataStore.edit { it[Keys.MIC_PERMISSION_MODE] = mode.name }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setAutoSaveHistory(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.AUTO_SAVE_HISTORY] = enabled }
    }

    suspend fun setAutoPasteOnStop(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.AUTO_PASTE_ON_STOP] = enabled }
    }

    suspend fun setMinimalRecordingPill(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.MINIMAL_RECORDING_PILL] = enabled }
    }

    suspend fun setBlurEffectsEnabled(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.BLUR_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setNewYearDecorationsEnabled(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.NEW_YEAR_DECORATIONS_ENABLED] = enabled }
    }

    suspend fun setLaunchAtStartupUiOnly(enabled: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.LAUNCH_AT_STARTUP_UI] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.superWhisperDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
