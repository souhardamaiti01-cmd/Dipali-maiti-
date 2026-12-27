package com.example

import android.Manifest
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAssistantRepository
import com.example.data.AppSettings
import com.example.data.AppTab
import com.example.data.AssistantIntentType
import com.example.data.AssistantLanguage
import com.example.data.CallLogEntity
import com.example.data.CallPrepDraft
import com.example.data.ContactMatch
import com.example.data.ContactsAndCallHelper
import com.example.data.KothaDatabase
import com.example.data.LaunchActionResult
import com.example.data.MessageEntity
import com.example.data.MessageSender
import com.example.data.PendingCallAction
import com.example.data.SavedContactEntity
import com.example.data.SettingsStore
import com.example.data.VoiceEngine
import com.example.data.VoicePhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "KothaViewModel"

data class PermissionSnapshot(
    val hasMic: Boolean = false,
    val hasContacts: Boolean = false,
    val hasCallPhone: Boolean = false,
)

class KothaViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val dao = KothaDatabase.getInstance(appContext).kothaDao()
    private val settingsStore = SettingsStore(appContext)
    private val aiRepository = AiAssistantRepository()

    val settings: StateFlow<AppSettings> = settingsStore.settings

    val messages: StateFlow<List<MessageEntity>> = dao.observeMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedContacts: StateFlow<List<SavedContactEntity>> = dao.observeSavedContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = dao.observeCallLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedTab = MutableStateFlow(AppTab.VOICE)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _voicePhase = MutableStateFlow(VoicePhase.IDLE)
    val voicePhase: StateFlow<VoicePhase> = _voicePhase.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _pendingCallAction = MutableStateFlow<PendingCallAction?>(null)
    val pendingCallAction: StateFlow<PendingCallAction?> = _pendingCallAction.asStateFlow()

    private val _callPrepDraft = MutableStateFlow<CallPrepDraft?>(null)
    val callPrepDraft: StateFlow<CallPrepDraft?> = _callPrepDraft.asStateFlow()

    private val _isPreparingScript = MutableStateFlow(false)
    val isPreparingScript: StateFlow<Boolean> = _isPreparingScript.asStateFlow()

    private val _deviceContacts = MutableStateFlow<List<ContactMatch>>(emptyList())
    val deviceContacts: StateFlow<List<ContactMatch>> = _deviceContacts.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _showCallInfoSheet = MutableStateFlow(false)
    val showCallInfoSheet: StateFlow<Boolean> = _showCallInfoSheet.asStateFlow()

    private val _debugAppCheckToken = MutableStateFlow<String?>(null)
    val debugAppCheckToken: StateFlow<String?> = _debugAppCheckToken.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _permissionRequestEvent = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val permissionRequestEvent: SharedFlow<String> = _permissionRequestEvent.asSharedFlow()

    private val voiceEngine = VoiceEngine(
        context = appContext,
        onPartialText = { text ->
            viewModelScope.launch { _partialTranscript.value = text }
        },
        onFinalText = { text ->
            viewModelScope.launch {
                _partialTranscript.value = ""
                submitUserCommand(text)
            }
        },
        onRmsChanged = { rms ->
            _rmsLevel.value = rms
        },
        onListeningEnded = {
            viewModelScope.launch {
                if (_voicePhase.value == VoicePhase.LISTENING) {
                    _voicePhase.value = VoicePhase.IDLE
                }
            }
        },
        onSpeechError = { message ->
            viewModelScope.launch {
                _partialTranscript.value = ""
                if (_voicePhase.value == VoicePhase.LISTENING) {
                    _voicePhase.value = VoicePhase.IDLE
                }
                _errorBanner.value = message
            }
        },
        onTtsSpeakingChanged = { isSpeaking ->
            viewModelScope.launch {
                if (isSpeaking) {
                    _voicePhase.value = VoicePhase.SPEAKING
                } else if (_voicePhase.value == VoicePhase.SPEAKING) {
                    _voicePhase.value = VoicePhase.IDLE
                }
            }
        },
    )

    init {
        voiceEngine.setSpeechRate(settings.value.speechRate)
        refreshDeviceContactsIfAllowed()
        refreshDebugAppCheckToken()
    }

    fun refreshDebugAppCheckToken() {
        _debugAppCheckToken.value = readCurrentDebugAppCheckToken(appContext)
    }

    private fun readPermissions(): PermissionSnapshot = PermissionSnapshot(
        hasMic = ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.RECORD_AUDIO),
        hasContacts = ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.READ_CONTACTS),
        hasCallPhone = ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.CALL_PHONE),
    )

    fun refreshPermissions() {
        _permissions.value = readPermissions()
        refreshDeviceContactsIfAllowed()
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.SETTINGS) {
            refreshDebugAppCheckToken()
        }
    }

    fun showCallInfo(visible: Boolean) {
        _showCallInfoSheet.value = visible
    }

    fun dismissError() {
        _errorBanner.value = null
    }

    fun notify(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun dismissPendingCall() {
        _pendingCallAction.value = null
    }

    fun setLanguage(language: AssistantLanguage) {
        settingsStore.setLanguage(language)
    }

    fun setAutoSpeak(enabled: Boolean) {
        settingsStore.setAutoSpeak(enabled)
        if (!enabled && _voicePhase.value == VoicePhase.SPEAKING) {
            voiceEngine.stopSpeaking()
        }
    }

    fun setDirectCallEnabled(enabled: Boolean) {
        settingsStore.setDirectCallEnabled(enabled)
        if (enabled && !ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.CALL_PHONE)) {
            _permissionRequestEvent.tryEmit(Manifest.permission.CALL_PHONE)
        }
    }

    fun setSpeechRate(rate: Float) {
        settingsStore.setSpeechRate(rate)
        voiceEngine.setSpeechRate(rate)
    }

    fun toggleListening() {
        _errorBanner.value = null
        when (_voicePhase.value) {
            VoicePhase.LISTENING -> {
                voiceEngine.stopListening()
                _partialTranscript.value = ""
                _voicePhase.value = VoicePhase.IDLE
            }
            VoicePhase.SPEAKING -> {
                voiceEngine.stopSpeaking()
                _voicePhase.value = VoicePhase.IDLE
            }
            VoicePhase.THINKING -> {
                // Ignore tap while waiting for AI response
            }
            VoicePhase.IDLE -> {
                if (!ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.RECORD_AUDIO)) {
                    _permissionRequestEvent.tryEmit(Manifest.permission.RECORD_AUDIO)
                    return
                }
                startListeningInternal()
            }
        }
    }

    fun onMicPermissionGranted() {
        refreshPermissions()
        startListeningInternal()
    }

    private fun startListeningInternal() {
        _partialTranscript.value = ""
        val started = voiceEngine.startListening(settings.value.language)
        if (started) {
            _voicePhase.value = VoicePhase.LISTENING
        }
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
        if (_voicePhase.value == VoicePhase.SPEAKING) {
            _voicePhase.value = VoicePhase.IDLE
        }
    }

    fun speakText(text: String) {
        _errorBanner.value = null
        voiceEngine.speak(text, settings.value.language)
    }

    fun submitUserCommand(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        _errorBanner.value = null
        voiceEngine.stopSpeaking()
        _voicePhase.value = VoicePhase.THINKING

        viewModelScope.launch {
            try {
                val recentHistory = messages.value
                val pinned = dao.getSavedContactsOnce()
                dao.insertMessage(MessageEntity(sender = MessageSender.USER.name, text = text))

                val parsed = aiRepository.processVoiceCommand(
                    userText = text,
                    language = settings.value.language,
                    recentHistory = recentHistory,
                    savedContacts = pinned,
                )

                val matchedContacts = if (
                    parsed.intentType == AssistantIntentType.MAKE_CALL ||
                    parsed.intentType == AssistantIntentType.DRAFT_MESSAGE
                ) {
                    withContext(Dispatchers.IO) {
                        ContactsAndCallHelper.matchContacts(
                            context = appContext,
                            queryName = parsed.contactName,
                            pinnedContacts = pinned,
                        )
                    }
                } else {
                    emptyList()
                }

                val resolvedNumber = parsed.phoneNumber
                    .takeIf { it.isNotBlank() }
                    ?: matchedContacts.firstOrNull()?.phoneNumber.orEmpty()

                val replyText = parsed.assistantReply.ifBlank {
                    when (parsed.intentType) {
                        AssistantIntentType.MAKE_CALL -> "Call card ready kore diyechi."
                        AssistantIntentType.DRAFT_MESSAGE -> "Message draft ready kore diyechi."
                        AssistantIntentType.CHAT -> "Ami sahajjo korte prostut."
                    }
                }

                dao.insertMessage(
                    MessageEntity(
                        sender = MessageSender.ASSISTANT.name,
                        text = replyText,
                        relatedContact = parsed.contactName.ifBlank { null },
                        relatedPhone = resolvedNumber.ifBlank { null },
                    ),
                )

                if (parsed.intentType == AssistantIntentType.MAKE_CALL ||
                    parsed.intentType == AssistantIntentType.DRAFT_MESSAGE
                ) {
                    _pendingCallAction.value = PendingCallAction(
                        intentType = parsed.intentType,
                        contactName = parsed.contactName.ifBlank {
                            matchedContacts.firstOrNull()?.name.orEmpty()
                        },
                        phoneNumber = resolvedNumber,
                        callPurpose = parsed.callPurpose,
                        talkingScript = parsed.talkingScript,
                        smsDraft = parsed.smsDraft,
                        matchedContacts = matchedContacts,
                    )
                }

                _voicePhase.value = VoicePhase.IDLE
                if (settings.value.autoSpeakReplies) {
                    voiceEngine.speak(replyText, settings.value.language)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI command timed out", e)
                val msg = "Response timed out. Please check your connection and try again."
                _voicePhase.value = VoicePhase.IDLE
                _errorBanner.value = msg
                dao.insertMessage(MessageEntity(sender = MessageSender.SYSTEM_ERROR.name, text = msg))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI command failed", e)
                refreshDebugAppCheckToken()
                val rawMsg = e.localizedMessage ?: "Failed to connect to Gemini AI."
                val msg = if (rawMsg.contains("App Check", ignoreCase = true) && BuildConfig.DEBUG) {
                    "$rawMsg Open Settings → Debug App Check Token to copy and add this phone's token in Firebase Console."
                } else {
                    rawMsg
                }
                _voicePhase.value = VoicePhase.IDLE
                _errorBanner.value = msg
                dao.insertMessage(MessageEntity(sender = MessageSender.SYSTEM_ERROR.name, text = msg))
            }
        }
    }

    fun selectMatchedContact(match: ContactMatch) {
        val current = _pendingCallAction.value ?: return
        _pendingCallAction.value = current.copy(
            contactName = match.name,
            phoneNumber = match.phoneNumber,
        )
    }

    fun updatePendingPhoneNumber(phone: String) {
        val current = _pendingCallAction.value ?: return
        _pendingCallAction.value = current.copy(phoneNumber = phone)
    }

    fun executeCall(
        phoneNumber: String,
        contactName: String = "",
        purpose: String = "",
        talkingScript: String = "",
        smsDraft: String = "",
    ) {
        val result = ContactsAndCallHelper.placeCall(
            context = appContext,
            rawPhoneNumber = phoneNumber,
            directCallEnabled = settings.value.directCallEnabled,
        )
        when (result) {
            is LaunchActionResult.Success -> {
                viewModelScope.launch {
                    dao.insertCallLog(
                        CallLogEntity(
                            contactName = contactName.ifBlank { phoneNumber },
                            phoneNumber = phoneNumber,
                            purpose = purpose,
                            talkingScript = talkingScript,
                            smsDraft = smsDraft,
                            actionMode = result.mode,
                        ),
                    )
                }
                _snackbarEvents.tryEmit(
                    if (result.mode == "DIRECT_CALL") "Calling $phoneNumber…"
                    else "Opening dialer for $phoneNumber…",
                )
            }
            is LaunchActionResult.MissingPermission -> {
                _snackbarEvents.tryEmit("Grant Phone permission for Direct Call, or switch to Open Dialer mode.")
                _permissionRequestEvent.tryEmit(result.permission)
            }
            is LaunchActionResult.Error -> {
                _snackbarEvents.tryEmit(result.message)
            }
        }
    }

    fun executeSmsDraft(
        phoneNumber: String,
        messageBody: String,
        contactName: String = "",
        purpose: String = "",
        talkingScript: String = "",
    ) {
        val result = ContactsAndCallHelper.draftSms(
            context = appContext,
            rawPhoneNumber = phoneNumber,
            messageBody = messageBody,
        )
        when (result) {
            is LaunchActionResult.Success -> {
                viewModelScope.launch {
                    dao.insertCallLog(
                        CallLogEntity(
                            contactName = contactName.ifBlank { phoneNumber.ifBlank { "SMS Draft" } },
                            phoneNumber = phoneNumber,
                            purpose = purpose,
                            talkingScript = talkingScript,
                            smsDraft = messageBody,
                            actionMode = "SMS_DRAFT",
                        ),
                    )
                }
                _snackbarEvents.tryEmit("Opening messaging app with your draft…")
            }
            is LaunchActionResult.MissingPermission -> Unit
            is LaunchActionResult.Error -> _snackbarEvents.tryEmit(result.message)
        }
    }

    fun generateCallPrepScript(contactName: String, phoneNumber: String, purpose: String) {
        if (purpose.isBlank()) {
            _snackbarEvents.tryEmit("Write briefly what you want to tell them.")
            return
        }
        _isPreparingScript.value = true
        _errorBanner.value = null
        viewModelScope.launch {
            try {
                val draft = aiRepository.generateCallScript(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    purpose = purpose,
                    language = settings.value.language,
                )
                _callPrepDraft.value = draft
                dao.insertCallLog(
                    CallLogEntity(
                        contactName = contactName.ifBlank { phoneNumber.ifBlank { "Prepared Call" } },
                        phoneNumber = phoneNumber,
                        purpose = purpose,
                        talkingScript = draft.talkingScript,
                        smsDraft = draft.smsDraft,
                        actionMode = "SCRIPT_ONLY",
                    ),
                )
                if (settings.value.autoSpeakReplies && draft.talkingScript.isNotBlank()) {
                    voiceEngine.speak(draft.talkingScript, settings.value.language)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script prep timed out", e)
                _snackbarEvents.tryEmit("Script generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script prep failed", e)
                _snackbarEvents.tryEmit(e.localizedMessage ?: "Failed to generate call script.")
            } finally {
                _isPreparingScript.value = false
            }
        }
    }

    fun clearCallPrepDraft() {
        _callPrepDraft.value = null
    }

    fun searchContacts(query: String) {
        if (!ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.READ_CONTACTS)) {
            _deviceContacts.value = emptyList()
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val found = ContactsAndCallHelper.searchDeviceContacts(appContext, query)
            _deviceContacts.value = found
        }
    }

    fun refreshDeviceContactsIfAllowed() {
        if (ContactsAndCallHelper.hasPermission(appContext, Manifest.permission.READ_CONTACTS)) {
            searchContacts("")
        }
    }

    fun saveQuickContact(name: String, phoneNumber: String, relationTag: String) {
        val cleanName = name.trim()
        val cleanPhone = ContactsAndCallHelper.normalizePhone(phoneNumber)
        if (cleanName.isBlank() || cleanPhone.isBlank()) {
            _snackbarEvents.tryEmit("Enter both a contact name and phone number.")
            return
        }
        viewModelScope.launch {
            dao.insertSavedContact(
                SavedContactEntity(
                    name = cleanName,
                    phoneNumber = cleanPhone,
                    relationTag = relationTag.trim().ifBlank { "Quick Dial" },
                ),
            )
            _snackbarEvents.tryEmit("Saved $cleanName to Quick Contacts.")
        }
    }

    fun deleteQuickContact(id: Long) {
        viewModelScope.launch {
            dao.deleteSavedContact(id)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            dao.clearMessages()
            _pendingCallAction.value = null
            _snackbarEvents.tryEmit("Conversation cleared")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            dao.clearMessages()
            dao.clearCallLogs()
            _pendingCallAction.value = null
            _callPrepDraft.value = null
            _snackbarEvents.tryEmit("Local history cleared")
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
