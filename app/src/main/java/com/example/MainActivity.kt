package com.example

import android.Manifest
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.ui.components.AndroidCallInfoSheet
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KothaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            KothaTheme {
                KothaApp()
            }
        }
    }
}

@Composable
private fun KothaApp(
    viewModel: KothaViewModel = viewModel(),
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voicePhase by viewModel.voicePhase.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val pendingCallAction by viewModel.pendingCallAction.collectAsStateWithLifecycle()
    val savedContacts by viewModel.savedContacts.collectAsStateWithLifecycle()
    val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val callPrepDraft by viewModel.callPrepDraft.collectAsStateWithLifecycle()
    val isPreparingScript by viewModel.isPreparingScript.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val showCallInfoSheet by viewModel.showCallInfoSheet.collectAsStateWithLifecycle()
    val debugAppCheckToken by viewModel.debugAppCheckToken.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var lastRequestedPermission by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val perm = lastRequestedPermission
        viewModel.refreshPermissions()
        when (perm) {
            Manifest.permission.RECORD_AUDIO -> {
                if (granted) {
                    viewModel.onMicPermissionGranted()
                } else {
                    viewModel.dismissError()
                    viewModel.notify("Microphone permission denied. You can still type below.")
                }
            }
            Manifest.permission.READ_CONTACTS -> {
                if (!granted) {
                    viewModel.notify("Contacts permission denied. You can still add Quick Contacts.")
                }
            }
            Manifest.permission.CALL_PHONE -> {
                if (!granted) {
                    viewModel.setDirectCallEnabled(false)
                    viewModel.notify("Switched to Open Dialer mode (no Phone permission needed).")
                }
            }
        }
        lastRequestedPermission = null
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.permissionRequestEvent.collect { permission ->
            lastRequestedPermission = permission
            permissionLauncher.launch(permission)
        }
    }

    BackHandler(enabled = selectedTab != AppTab.VOICE) {
        viewModel.selectTab(AppTab.VOICE)
    }

    val requestPermission: (String) -> Unit = { permission ->
        lastRequestedPermission = permission
        permissionLauncher.launch(permission)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                AppTab.VOICE -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
                                AppTab.CALLS -> if (selected) Icons.Rounded.Call else Icons.Outlined.Call
                                AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val icon = when (tab) {
                                AppTab.VOICE -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
                                AppTab.CALLS -> if (selected) Icons.Rounded.Call else Icons.Outlined.Call
                                AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                when (selectedTab) {
                    AppTab.VOICE -> AssistantScreen(
                        settings = settings,
                        voicePhase = voicePhase,
                        partialTranscript = partialTranscript,
                        rmsLevel = rmsLevel,
                        messages = messages,
                        pendingCallAction = pendingCallAction,
                        errorBanner = errorBanner,
                        onToggleListening = viewModel::toggleListening,
                        onStopSpeaking = viewModel::stopSpeaking,
                        onSubmitText = viewModel::submitUserCommand,
                        onLanguageChange = viewModel::setLanguage,
                        onSpeakText = viewModel::speakText,
                        onCopiedNotice = {
                            viewModel.notify("Copied to clipboard")
                        },
                        onSelectCallMatch = viewModel::selectMatchedContact,
                        onUpdatePendingPhone = viewModel::updatePendingPhoneNumber,
                        onExecuteCall = { action ->
                            viewModel.executeCall(
                                phoneNumber = action.phoneNumber,
                                contactName = action.contactName,
                                purpose = action.callPurpose,
                                talkingScript = action.talkingScript,
                                smsDraft = action.smsDraft,
                            )
                        },
                        onExecuteSms = { action ->
                            viewModel.executeSmsDraft(
                                phoneNumber = action.phoneNumber,
                                messageBody = action.smsDraft.ifBlank { action.talkingScript },
                                contactName = action.contactName,
                                purpose = action.callPurpose,
                                talkingScript = action.talkingScript,
                            )
                        },
                        onDismissCallCard = viewModel::dismissPendingCall,
                        onDismissError = viewModel::dismissError,
                        onShowCallInfo = { viewModel.showCallInfo(true) },
                        onClearChat = viewModel::clearChatHistory,
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.CALLS -> CallsScreen(
                        settings = settings,
                        permissions = permissions,
                        savedContacts = savedContacts,
                        deviceContacts = deviceContacts,
                        callLogs = callLogs,
                        callPrepDraft = callPrepDraft,
                        isPreparingScript = isPreparingScript,
                        onRequestContactsPermission = {
                            requestPermission(Manifest.permission.READ_CONTACTS)
                        },
                        onSearchDeviceContacts = viewModel::searchContacts,
                        onGenerateScript = viewModel::generateCallPrepScript,
                        onClearDraft = viewModel::clearCallPrepDraft,
                        onPlaceCall = viewModel::executeCall,
                        onDraftSms = viewModel::executeSmsDraft,
                        onSpeakScript = viewModel::speakText,
                        onSaveQuickContact = viewModel::saveQuickContact,
                        onDeleteQuickContact = viewModel::deleteQuickContact,
                        modifier = Modifier.weight(1f),
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        permissions = permissions,
                        debugAppCheckToken = debugAppCheckToken,
                        onCopiedNotice = { viewModel.notify("Debug token copied") },
                        onLanguageChange = viewModel::setLanguage,
                        onAutoSpeakChange = viewModel::setAutoSpeak,
                        onDirectCallChange = viewModel::setDirectCallEnabled,
                        onSpeechRateChange = viewModel::setSpeechRate,
                        onRequestPermission = requestPermission,
                        onShowCallInfo = { viewModel.showCallInfo(true) },
                        onClearHistory = viewModel::clearAllHistory,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showCallInfoSheet) {
        AndroidCallInfoSheet(onDismiss = { viewModel.showCallInfo(false) })
    }
}
