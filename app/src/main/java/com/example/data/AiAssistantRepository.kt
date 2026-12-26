package com.example.data

import android.util.Log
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

private const val TAG = "AiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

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

class AiAssistantRepository {

    private val assistantResponseSchema = Schema.obj(
        properties = mapOf(
            "intentType" to Schema.enumeration(
                values = listOf("CHAT", "MAKE_CALL", "DRAFT_MESSAGE"),
                description = "Use MAKE_CALL if user asks to call/phone/dial someone (e.g. 'ma ke phone koro', 'call Rahul'). Use DRAFT_MESSAGE if user asks to write an SMS/message to someone. Otherwise CHAT.",
            ),
            "assistantReply" to Schema.string(
                description = "Friendly, concise spoken reply directly answering the user or confirming the call card was prepared. Do not claim you can talk inside the cellular call yourself; note gently if asked that you dial and prepare the script.",
            ),
            "contactName" to Schema.string(
                description = "Extracted recipient name or relation such as Ma, Baba, Rahul, Boss, or empty string if none.",
            ),
            "phoneNumber" to Schema.string(
                description = "Extracted digits/+ phone number if user spoke/typed one, otherwise empty string.",
            ),
            "callPurpose" to Schema.string(
                description = "Short summary of why the user is calling or messaging, otherwise empty string.",
            ),
            "talkingScript" to Schema.string(
                description = "Natural 1-3 sentence ready-to-say phone script for MAKE_CALL or DRAFT_MESSAGE in the requested language, otherwise empty string.",
            ),
            "smsDraft" to Schema.string(
                description = "Short backup SMS text for MAKE_CALL or full message for DRAFT_MESSAGE, otherwise empty string.",
            ),
        ),
        optionalProperties = listOf(
            "contactName",
            "phoneNumber",
            "callPurpose",
            "talkingScript",
            "smsDraft",
        ),
    )

    private val callPrepSchema = Schema.obj(
        properties = mapOf(
            "talkingScript" to Schema.string(
                description = "A polite, natural spoken script (2-4 sentences) to say when the person answers the call.",
            ),
            "smsDraft" to Schema.string(
                description = "A concise SMS draft summarizing the same message in case they do not pick up.",
            ),
        ),
    )

    private val sharedSystemInstruction: Content = content {
        text(
            """
            You are Kotha AI, a warm, capable personal voice assistant for Android users who speak Banglish (Bengali in Latin script), Bengali (বাংলা), and English.
            You can understand phone call requests in all three languages (for example: "Ma ke phone koro", "Rahul ke call dao bole ami 10 min e aschi", "কল করো বাবাকে", "Call Sarah about dinner").
            Important honesty rule: Android does not allow apps to speak directly inside regular cellular phone calls to the other person. Never pretend you can talk directly on the live cellular line—when a user asks you to call and talk to someone, set intentType to MAKE_CALL, prepare a natural talkingScript and smsDraft, and clearly offer to open the dialer/place the call.
            """.trimIndent(),
        )
    }

    private fun buildJsonConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAssistantModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(assistantResponseSchema, ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val fallbackAssistantModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(assistantResponseSchema, ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val primaryCallPrepModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = buildJsonConfig(callPrepSchema, ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction,
        )
    }

    private val fallbackCallPrepModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = buildJsonConfig(callPrepSchema, ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction,
        )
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun processVoiceCommand(
        userText: String,
        language: AssistantLanguage,
        recentHistory: List<MessageEntity>,
        savedContacts: List<SavedContactEntity>,
    ): AssistantParsedResponse {
        val contactsHint = if (savedContacts.isEmpty()) {
            "No pinned quick contacts yet."
        } else {
            savedContacts.joinToString("; ") { "${it.name} (${it.phoneNumber})" }
        }

        val conversationContext = recentHistory
            .filter { it.sender != MessageSender.SYSTEM_ERROR.name }
            .takeLast(8)
            .joinToString("\n") { msg ->
                val role = if (msg.sender == MessageSender.USER.name) "User" else "Kotha"
                "$role: ${msg.text}"
            }

        val prompt = """
            Language rule: ${language.promptInstruction}
            Pinned quick contacts (use exact number if matched): $contactsHint
            Recent conversation:
            $conversationContext

            Latest user command: $userText
        """.trimIndent()

        val jsonText = runWithFallback(
            primary = primaryAssistantModel,
            fallback = fallbackAssistantModel,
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

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }

        val json = JSONObject(jsonText)
        val rawIntent = json.optString("intentType", "CHAT").uppercase()
        val intentType = when (rawIntent) {
            "MAKE_CALL" -> AssistantIntentType.MAKE_CALL
            "DRAFT_MESSAGE" -> AssistantIntentType.DRAFT_MESSAGE
            else -> AssistantIntentType.CHAT
        }

        return AssistantParsedResponse(
            intentType = intentType,
            assistantReply = json.optString("assistantReply").trim(),
            contactName = json.optString("contactName").trim(),
            phoneNumber = json.optString("phoneNumber").trim(),
            callPurpose = json.optString("callPurpose").trim(),
            talkingScript = json.optString("talkingScript").trim(),
            smsDraft = json.optString("smsDraft").trim(),
        )
    }

    suspend fun generateCallScript(
        contactName: String,
        phoneNumber: String,
        purpose: String,
        language: AssistantLanguage,
    ): CallPrepDraft {
        val target = contactName.ifBlank { phoneNumber.ifBlank { "them" } }
        val prompt = """
            Language rule: ${language.promptInstruction}
            Write a polite, natural phone call talking script and a short backup SMS for calling "$target".
            Call purpose / what to say: $purpose
        """.trimIndent()

        val jsonText = runWithFallback(
            primary = primaryCallPrepModel,
            fallback = fallbackCallPrepModel,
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

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty script. Please try again.")
        }

        val json = JSONObject(jsonText)
        return CallPrepDraft(
            contactName = contactName.trim(),
            phoneNumber = phoneNumber.trim(),
            talkingScript = json.optString("talkingScript").trim(),
            smsDraft = json.optString("smsDraft").trim(),
        )
    }
}
