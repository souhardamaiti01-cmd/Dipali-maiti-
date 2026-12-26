package com.example.data

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceEngine"

class VoiceEngine(
    private val context: Context,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit,
    private val onRmsChanged: (Float) -> Unit,
    private val onListeningEnded: () -> Unit,
    private val onSpeechError: (String) -> Unit,
    private val onTtsSpeakingChanged: (Boolean) -> Unit,
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var currentSpeechRate = 1.0f

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setSpeechRate(currentSpeechRate)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            onTtsSpeakingChanged(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            onTtsSpeakingChanged(false)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            onTtsSpeakingChanged(false)
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            onTtsSpeakingChanged(false)
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate.coerceIn(0.75f, 1.4f)
        tts?.setSpeechRate(currentSpeechRate)
    }

    fun speak(text: String, language: AssistantLanguage) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val engine = tts
        if (!ttsReady || engine == null) {
            Log.w(TAG, "TTS not ready yet")
            return
        }
        try {
            val preferred = Locale.forLanguageTag(language.speechLocaleTag)
            val fallback = Locale.forLanguageTag(language.ttsFallbackTag)
            val langResult = engine.isLanguageAvailable(preferred)
            when {
                langResult >= TextToSpeech.LANG_AVAILABLE -> engine.language = preferred
                engine.isLanguageAvailable(fallback) >= TextToSpeech.LANG_AVAILABLE -> engine.language = fallback
                else -> engine.language = Locale.US
            }
            engine.setSpeechRate(currentSpeechRate)
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            onTtsSpeakingChanged(false)
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "TTS stop failed", e)
        }
        onTtsSpeakingChanged(false)
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(language: AssistantLanguage): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onSpeechError("Voice recognition is unavailable on this device. You can type your request below.")
            return false
        }
        stopSpeaking()
        stopListening()

        return try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    onRmsChanged(normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    onListeningEnded()
                }

                override fun onError(error: Int) {
                    onRmsChanged(0f)
                    onListeningEnded()
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        -> "I did not catch that. Tap the mic and try again."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Please check your microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                        -> "Network needed for speech recognition."
                        else -> "Could not recognize speech. Please try again or type below."
                    }
                    onSpeechError(msg)
                }

                override fun onResults(results: Bundle?) {
                    onRmsChanged(0f)
                    onListeningEnded()
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    if (best.isNotEmpty()) {
                        onFinalText(best)
                    } else {
                        onSpeechError("I did not catch that. Tap the mic and try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()?.trim().orEmpty()
                    if (partial.isNotEmpty()) {
                        onPartialText(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer = recognizer
            recognizer.startListening(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            onListeningEnded()
            onSpeechError("Unable to start voice recognition right now.")
            false
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping SpeechRecognizer", e)
        }
        speechRecognizer = null
        onRmsChanged(0f)
    }

    fun release() {
        stopListening()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
        tts = null
        ttsReady = false
    }
}
