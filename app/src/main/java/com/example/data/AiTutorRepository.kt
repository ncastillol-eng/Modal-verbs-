package com.example.data

import android.util.Log
import com.example.model.ChatMessageRecord
import com.example.model.EmojiCharacter
import com.example.model.PronunciationFeedback
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTutorRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiTutorRepository {

    private val pronunciationSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(description = "Pronunciation accuracy score from 0 to 100"),
            "accuracyLabel" to Schema.string(description = "Short Spanish label such as ¡Excelente!, Muy bien, Buen intento, or Sigue practicando"),
            "feedbackSummary" to Schema.string(description = "Encouraging, specific evaluation in Spanish comparing spoken transcript with the target sentence and modal verb pronunciation"),
            "phoneticTip" to Schema.string(description = "One actionable tip in Spanish for pronouncing the modal verb or linking words cleanly"),
            "phoneticGuide" to Schema.string(description = "Simple phonetic guide for Spanish speakers, e.g. /ʃʊd/ -> 'shud'")
        )
    )

    private fun pronunciationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = pronunciationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPronunciationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = pronunciationConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "Eres un coach amable y experto en fonética inglesa para hispanohablantes. " +
                        "Evalúas la pronunciación de oraciones con verbos modales comparando la frase objetivo en inglés con la transcripción reconocida por voz. " +
                        "Sé justo, motivador y preciso. Da explicaciones en español claro."
                )
            }
        )
    }

    private val fallbackPronunciationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = pronunciationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "Eres un coach amable y experto en fonética inglesa para hispanohablantes. " +
                        "Evalúas la pronunciación de oraciones con verbos modales comparando la frase objetivo en inglés con la transcripción reconocida por voz. " +
                        "Sé justo, motivador y preciso. Da explicaciones en español claro."
                )
            }
        )
    }

    private fun createChatModels(character: EmojiCharacter): Pair<GenerativeModel, GenerativeModel> {
        val sysPrompt = content { text(character.systemInstruction) }
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = sysPrompt
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = sysPrompt
        )
        return primary to fallback
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun evaluatePronunciation(
        targetPhrase: String,
        modalVerb: String,
        spokenTranscript: String,
    ): PronunciationFeedback {
        val prompt = """
            Frase objetivo en inglés: "$targetPhrase"
            Verbo modal clave: "$modalVerb"
            Transcripción reconocida de lo que dijo el estudiante: "$spokenTranscript"

            Evalúa qué tan cercana fue la pronunciación (considerando homófonos o pequeñas variaciones del reconocimiento de voz, pero penalizando si faltó el verbo modal o palabras clave).
            Responde únicamente con el JSON estructurado requerido.
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryPronunciationModel,
            fallback = fallbackPronunciationModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("La IA devolvió una respuesta vacía al evaluar la pronunciación.")
        }

        val json = JSONObject(jsonString)
        return PronunciationFeedback(
            score = json.optInt("score", 75).coerceIn(0, 100),
            accuracyLabel = json.optString("accuracyLabel", "¡Buen intento!"),
            feedbackSummary = json.optString("feedbackSummary", "Buena pronunciación general."),
            phoneticTip = json.optString("phoneticTip", "Practica el ritmo natural del verbo modal."),
            phoneticGuide = json.optString("phoneticGuide", "/$modalVerb/")
        )
    }

    suspend fun streamCharacterReply(
        character: EmojiCharacter,
        historyRecords: List<ChatMessageRecord>,
        userMessage: String,
        onStreamingChunk: (String) -> Unit,
    ): String {
        val (primary, fallback) = createChatModels(character)
        val history: List<Content> = historyRecords.takeLast(14).map { record ->
            val role = if (record.sender == "user") "user" else "model"
            content(role) { text(record.text) }
        }

        return runWithFallback(primary = primary, fallback = fallback) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamingChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
