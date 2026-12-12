package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

private const val TAG = "VoiceCoachHelper"

class VoiceCoachHelper(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.US)
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            } else {
                Log.w(TAG, "TextToSpeech init failed with status $status")
            }
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        if (!ttsReady) {
            Log.w(TAG, "TTS not ready yet")
            return
        }
        val cleanText = text.substringBefore("💡 Tip:").trim()
        tts?.setSpeechRate(if (slow) 0.72f else 0.96f)
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "modalquest_${System.currentTimeMillis()}")
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(
        onPartialResult: (String) -> Unit,
        onRmsChanged: (Float) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Este dispositivo no tiene un servicio de reconocimiento de voz activo. Puedes escribir la frase para evaluarla con la IA.")
            return
        }

        stopListening()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                onRmsChanged(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                onRmsChanged(0f)
            }
            override fun onError(error: Int) {
                onRmsChanged(0f)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No se entendió el audio. Intenta hablar más claro y cerca del micrófono."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No detectamos voz. Toca el micrófono e intenta de nuevo."
                    SpeechRecognizer.ERROR_AUDIO -> "Error al capturar audio del micrófono."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Necesitamos permiso de micrófono para escucharte."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Revisa tu conexión para el reconocimiento de voz."
                    else -> "No se pudo completar el reconocimiento de voz (código $error)."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                onRmsChanged(0f)
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull().orEmpty().trim()
                if (transcript.isNotEmpty()) {
                    onFinalResult(transcript)
                } else {
                    onError("No logramos capturar palabras. Intenta nuevamente.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull().orEmpty().trim()
                if (partial.isNotEmpty()) {
                    onPartialResult(partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping speech recognizer", e)
        } finally {
            speechRecognizer = null
        }
    }

    fun release() {
        stopListening()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing TTS", e)
        } finally {
            tts = null
        }
    }
}
