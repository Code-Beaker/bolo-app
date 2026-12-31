package com.example.models

enum class OverlayStyle(val displayName: String, val shortLabel: String, val description: String) {
    PILL(
        displayName = "Pill Island",
        shortLabel = "Pill Island",
        description = "Compact waveform button that expands into a pill island with live waveform and stop button",
    ),
    CIRCULAR(
        displayName = "Circular Orb",
        shortLabel = "Orb",
        description = "Compact circular microphone button",
    ),
    EDGE_HANDLE(
        displayName = "Edge Handle",
        shortLabel = "Handle",
        description = "Slim translucent tab docked along the screen edge",
    ),
}

enum class DockSide(val displayName: String) {
    LEFT("Left"),
    RIGHT("Right"),
}

enum class OverlaySize(val displayName: String, val scale: Float) {
    COMPACT("Compact", 0.88f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.12f),
}

enum class ThemeMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED"),
    SYSTEM("System"),
}

enum class FontMode(val displayName: String) {
    EDITORIAL("Bolo!"),
    SYSTEM("System"),
}

enum class AccentColorOption(
    val displayName: String,
    val lightPrimary: Long,
    val lightContainer: Long,
    val darkPrimary: Long,
    val darkContainer: Long,
) {
    TERRACOTTA("Terracotta", 0xFFA84A2C, 0xFFF6E7E1, 0xFFD46F4E, 0xFF372119),
    ROYAL_BLUE("Bolo Blue", 0xFF1701AE, 0xFFE6E4FA, 0xFF7B6CFF, 0xFF211C4A),
    EMERALD("Emerald", 0xFF2E7D5B, 0xFFE4F2EC, 0xFF4AA67D, 0xFF182C23),
    INDIGO("Indigo", 0xFF3949AB, 0xFFE8EAF6, 0xFF7986CB, 0xFF1E2240),
    AMBER("Amber", 0xFF9E6B13, 0xFFFBF1DC, 0xFFDCA13C, 0xFF322714),
}

enum class WhisperModelOption(val id: String, val displayLabel: String) {
    TINY_EN("tiny.en", "tiny.en — Tiny (English) — fastest, lowest memory"),
    BASE_EN("base.en", "base.en — Base (English) — balanced speed"),
    SMALL_EN("small.en", "small.en — Small (English) — higher accuracy"),
    MEDIUM_EN("medium.en", "medium.en — Medium (English) — high accuracy"),
    LARGE_V3_TURBO("large-v3-turbo", "large-v3-turbo — Multilingual — best accuracy"),
}

enum class MicPermissionMode(val displayName: String, val description: String) {
    SIMULATED_ONLY(
        "Simulated only",
        "Never ask for microphone access; use animated mock waveforms",
    ),
    OPTIONAL_MIC(
        "Optional mic readiness",
        "Allow granting mic permission for future real-audio capture",
    ),
}

enum class TranscriptionSource(val label: String) {
    OVERLAY("Overlay"),
    IN_APP("In-App"),
    SAMPLE("Sample"),
}

enum class DictationLanguage(val code: String, val displayName: String) {
    ENGLISH("en-US", "English (US)"),
    ENGLISH_UK("en-GB", "English (UK)"),
    MALAYALAM("ml-IN", "Malayalam"),
    HINDI("hi-IN", "Hindi"),
    TAMIL("ta-IN", "Tamil"),
    TELUGU("te-IN", "Telugu"),
    KANNADA("kn-IN", "Kannada"),
    MARATHI("mr-IN", "Marathi"),
    URDU("ur-IN", "Urdu"),
    GUJARATI("gu-IN", "Gujarati"),
    BENGALI("bn-IN", "Bengali"),
    PUNJABI("pa-IN", "Punjabi"),
    SINHALA("si-LK", "Sinhala"),
    ODIA("or-IN", "Odia"),
    ASSAMESE("as-IN", "Assamese"),
    SPANISH("es-ES", "Spanish"),
    ITALIAN("it-IT", "Italian"),
    PORTUGUESE("pt-BR", "Portuguese"),
    FRENCH("fr-FR", "French"),
    GERMAN("de-DE", "German"),
    JAPANESE("ja-JP", "Japanese"),
}

enum class OverlayPhase {
    COLLAPSED,
    RECORDING,
    PAUSED,
    PROCESSING,
    PREVIEW,
}

const val DEFAULT_HOTWORDS =
    "Bolo!, Jetpack Compose, TailwindCSS, OpenAI, Anthropic, ChatGPT, Claude, DeepSeek, GitHub"

const val DEFAULT_CONTEXT_PROMPT =
    "This is a technical discussion about building mobile Android apps with Jetpack Compose, Kotlin, local Whisper dictation, and TailwindCSS."

data class AppPreferences(
    val overlayEnabled: Boolean = false,
    val overlayStyle: OverlayStyle = OverlayStyle.PILL,
    val dockSide: DockSide = DockSide.RIGHT,
    val buttonSize: OverlaySize = OverlaySize.STANDARD,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val fontMode: FontMode = FontMode.EDITORIAL,
    val accentColor: AccentColorOption = AccentColorOption.TERRACOTTA,
    val selectedWhisperModel: WhisperModelOption = WhisperModelOption.TINY_EN,
    val hotwords: String = DEFAULT_HOTWORDS,
    val contextPrompt: String = DEFAULT_CONTEXT_PROMPT,
    val defaultLanguage: DictationLanguage = DictationLanguage.ENGLISH,
    val micPermissionMode: MicPermissionMode = MicPermissionMode.OPTIONAL_MIC,
    val hapticFeedbackEnabled: Boolean = true,
    val autoSaveHistory: Boolean = true,
    val autoPasteOnStop: Boolean = true,
    val minimalRecordingPill: Boolean = false,
    val blurEffectsEnabled: Boolean = true,
    val newYearDecorationsEnabled: Boolean = true,
    val launchAtStartupUiOnly: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
)

data class DictationDraft(
    val text: String,
    val durationSeconds: Int,
    val wordCount: Int,
    val languageCode: String,
    val source: TranscriptionSource,
)

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val notificationGranted: Boolean = true,
    val microphoneGranted: Boolean = false,
    val autoPasteEnabled: Boolean = false,
)
