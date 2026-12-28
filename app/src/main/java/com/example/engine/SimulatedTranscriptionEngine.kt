package com.example.engine

import com.example.models.DictationDraft
import com.example.models.TranscriptionSource
import com.example.utils.TimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sin

class SimulatedTranscriptionEngine : TranscriptionEngine {
    override val engineName: String = "Simulated Engine"
    override val isSimulated: Boolean = true
    override val modelState: StateFlow<ModelLoadState> =
        MutableStateFlow<ModelLoadState>(ModelLoadState.Ready).asStateFlow()

    private var phraseCursor = 0

    private val englishPhrases = listOf(
        "Testing day log notes with fast whisper on anti gravity — every whole-word replacement applies automatically right after stopping.",
        "Hey Maya, I wrapped up the Q4 roadmap slides and pushed the latest metrics to Linear. Let's review the mobile rollout timeline tomorrow.",
        "Quick reminder to pick up pour-over filters, oat milk, and sourdough on the way back from the studio before six thirty.",
        "Drafting the release note: We tightened overlay latency, smoothed out the waveform response, and added clipboard preview right after stopping.",
        "Sounds good—let's keep the architecture modular so we can swap in an offline model later without touching any Jetpack Compose screens.",
        "Can you send over the updated specs for the floating pill states? I want to double-check padding for compact and large screen densities.",
    )

    private val spanishPhrases = listOf(
        "Hola Sofía, ya terminé el borrador del proyecto y compartí el resumen en el canal del equipo. Revisamos los detalles mañana por la mañana.",
        "Recordatorio rápido: comprar café molido, leche de avena y revisar las notas de la reunión antes de las seis.",
    )

    private val frenchPhrases = listOf(
        "Salut Claire, j'ai mis à jour les slides de lancement et envoyé les derniers retours produit. On fait le point demain à dix heures.",
        "Petit rappel : réserver le billet de train tôt demain matin et relire les notes de conception.",
    )

    private val germanPhrases = listOf(
        "Hallo Jonas, ich habe den Entwurf für die Produktankündigung fertiggestellt und die wichtigsten Punkte im Team-Channel geteilt.",
        "Kurze Erinnerung: morgen früh die Roadmap prüfen und das Feedback zur neuen Oberfläche einarbeiten.",
    )

    private val japanesePhrases = listOf(
        "お疲れさまです。明日のデザインレビュー用の資料を更新して共有しました。気になる点があれば事前に教えてください。",
    )

    private val hindiPhrases = listOf(
        "नमस्ते टीम, मैंने आज के अपडेट के मुख्य बिंदु तैयार कर लिए हैं। कल सुबह की मीटिंग में हम अगले चरणों पर चर्चा करेंगे।",
    )

    override fun sampleWaveformLevels(tick: Float, barCount: Int, isActive: Boolean): List<Float> {
        return List(barCount) { index ->
            if (!isActive) {
                0.14f + 0.04f * abs(sin(tick * 0.8f + index * 0.7f))
            } else {
                val centerWeight = 1f - abs(index - (barCount - 1) / 2f) / ((barCount + 1) / 2f)
                val waveA = abs(sin(tick * 3.1f + index * 0.92f))
                val waveB = abs(sin(tick * 1.7f - index * 0.54f))
                val waveC = abs(sin(tick * 4.8f + index * 1.37f))
                val combined = (0.5f * waveA + 0.32f * waveB + 0.18f * waveC)
                (0.16f + combined * (0.45f + 0.48f * centerWeight)).coerceIn(0.12f, 1.0f)
            }
        }
    }

    override fun generateDraft(
        durationSeconds: Int,
        languageCode: String,
        source: TranscriptionSource,
    ): DictationDraft {
        val pool = when {
            languageCode.startsWith("es") -> spanishPhrases
            languageCode.startsWith("fr") -> frenchPhrases
            languageCode.startsWith("de") -> germanPhrases
            languageCode.startsWith("ja") -> japanesePhrases
            languageCode.startsWith("hi") -> hindiPhrases
            else -> englishPhrases
        }
        val text = pool[phraseCursor % pool.size]
        phraseCursor++
        return DictationDraft(
            text = text,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            wordCount = TimeFormatter.countWords(text),
            languageCode = languageCode,
            source = source,
        )
    }
}
