package com.example.data

enum class AppTab(val label: String) {
    VOICE("Voice"),
    CALLS("Calls"),
    SETTINGS("Settings"),
}

enum class AssistantLanguage(
    val code: String,
    val displayName: String,
    val shortLabel: String,
    val speechLocaleTag: String,
    val ttsFallbackTag: String,
    val promptInstruction: String,
) {
    BANGLISH(
        code = "banglish",
        displayName = "Banglish",
        shortLabel = "Banglish",
        speechLocaleTag = "en-IN",
        ttsFallbackTag = "bn-IN",
        promptInstruction = "Always reply in natural, friendly Banglish (Bengali written in English letters, matching how users in Bangladesh and West Bengal text). Keep replies concise, warm, and easy to read aloud.",
    ),
    BENGALI(
        code = "bn",
        displayName = "বাংলা (Bengali)",
        shortLabel = "বাংলা",
        speechLocaleTag = "bn-BD",
        ttsFallbackTag = "bn-IN",
        promptInstruction = "Always reply in natural, polite Bengali script (বাংলা). Keep replies concise, warm, and easy to read aloud.",
    ),
    ENGLISH(
        code = "en",
        displayName = "English",
        shortLabel = "English",
        speechLocaleTag = "en-IN",
        ttsFallbackTag = "en-US",
        promptInstruction = "Always reply in clear, friendly, concise English suited for a spoken voice assistant.",
    );

    companion object {
        fun fromCode(code: String): AssistantLanguage =
            entries.firstOrNull { it.code == code } ?: BANGLISH
    }
}

enum class VoicePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
}

enum class MessageSender {
    USER,
    ASSISTANT,
    SYSTEM_ERROR,
}

enum class AssistantIntentType {
    CHAT,
    MAKE_CALL,
    DRAFT_MESSAGE,
}

data class ContactMatch(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val label: String = "Mobile",
    val isPinned: Boolean = false,
)

data class PendingCallAction(
    val intentType: AssistantIntentType,
    val contactName: String,
    val phoneNumber: String,
    val callPurpose: String,
    val talkingScript: String,
    val smsDraft: String,
    val matchedContacts: List<ContactMatch> = emptyList(),
)

data class AssistantParsedResponse(
    val intentType: AssistantIntentType,
    val assistantReply: String,
    val contactName: String,
    val phoneNumber: String,
    val callPurpose: String,
    val talkingScript: String,
    val smsDraft: String,
)

data class CallPrepDraft(
    val contactName: String,
    val phoneNumber: String,
    val talkingScript: String,
    val smsDraft: String,
)

data class AppSettings(
    val language: AssistantLanguage = AssistantLanguage.BANGLISH,
    val autoSpeakReplies: Boolean = true,
    val directCallEnabled: Boolean = false,
    val speechRate: Float = 1.0f,
)
