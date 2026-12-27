package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.AssistantLanguage
import com.example.data.ContactMatch
import com.example.data.MessageEntity
import com.example.data.MessageSender
import com.example.data.PendingCallAction
import com.example.data.VoicePhase
import com.example.ui.components.CallActionCard
import com.example.ui.components.VoiceOrb

@Composable
fun AssistantScreen(
    settings: AppSettings,
    voicePhase: VoicePhase,
    partialTranscript: String,
    rmsLevel: Float,
    messages: List<MessageEntity>,
    pendingCallAction: PendingCallAction?,
    errorBanner: String?,
    onToggleListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSubmitText: (String) -> Unit,
    onLanguageChange: (AssistantLanguage) -> Unit,
    onSpeakText: (String) -> Unit,
    onCopiedNotice: () -> Unit,
    onSelectCallMatch: (ContactMatch) -> Unit,
    onUpdatePendingPhone: (String) -> Unit,
    onExecuteCall: (PendingCallAction) -> Unit,
    onExecuteSms: (PendingCallAction) -> Unit,
    onDismissCallCard: () -> Unit,
    onDismissError: () -> Unit,
    onShowCallInfo: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    var showLanguageMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val quickPrompts = remember(settings.language) {
        when (settings.language) {
            AssistantLanguage.BANGLISH -> listOf(
                "Ma ke phone koro",
                "Rahul ke call kore bolo ami 10 min e aschi",
                "Boss ke sick leave SMS likhe dao",
                "Ajker dinner er jonno sohoj idea dao",
            )
            AssistantLanguage.BENGALI -> listOf(
                "মাকে ফোন করো",
                "রাহুলকে কল করে বলো আমি ১০ মিনিটে আসছি",
                "বসের জন্য একটা ছুটির SMS লিখে দাও",
                "আজকে রাতের খাবারের সহজ আইডিয়া দাও",
            )
            AssistantLanguage.ENGLISH -> listOf(
                "Call Mom",
                "Call Rahul and say I'll be there in 10 min",
                "Draft a sick leave SMS for my boss",
                "Give me 3 quick dinner ideas",
            )
        }
    }

    LaunchedEffect(messages.size, pendingCallAction != null) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Box {
                    Surface(
                        onClick = { showLanguageMenu = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("language_selector_chip"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Language",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = settings.language.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false },
                    ) {
                        AssistantLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang.displayName) },
                                onClick = {
                                    onLanguageChange(lang)
                                    showLanguageMenu = false
                                },
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onShowCallInfo,
                    modifier = Modifier.testTag("header_call_info_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = stringResource(R.string.cd_call_info),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("clear_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Transparent error banner
            AnimatedVisibility(
                visible = errorBanner != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("error_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = errorBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.testTag("dismiss_error_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_dismiss),
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Main scrollable body (Orb + Call Action Card + Conversation Feed)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Hero Voice Orb section
                item(key = "orb_hero") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (messages.isEmpty()) 20.dp else 6.dp),
                    ) {
                        VoiceOrb(
                            phase = voicePhase,
                            rmsLevel = rmsLevel,
                            onClick = onToggleListening,
                            orbSize = if (messages.isEmpty()) 164.dp else 108.dp,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        val statusText = when {
                            voicePhase == VoicePhase.LISTENING && partialTranscript.isNotBlank() -> partialTranscript
                            voicePhase == VoicePhase.LISTENING -> stringResource(R.string.status_listening)
                            voicePhase == VoicePhase.THINKING -> stringResource(R.string.status_thinking)
                            voicePhase == VoicePhase.SPEAKING -> stringResource(R.string.status_speaking)
                            else -> stringResource(R.string.status_ready)
                        }

                        Text(
                            text = statusText,
                            style = if (voicePhase == VoicePhase.LISTENING && partialTranscript.isNotBlank()) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = when (voicePhase) {
                                VoicePhase.LISTENING -> MaterialTheme.colorScheme.primary
                                VoicePhase.THINKING -> MaterialTheme.colorScheme.secondary
                                VoicePhase.SPEAKING -> MaterialTheme.colorScheme.tertiary
                                VoicePhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        if (voicePhase == VoicePhase.SPEAKING) {
                            Spacer(modifier = Modifier.height(6.dp))
                            AssistChip(
                                onClick = onStopSpeaking,
                                label = { Text(stringResource(R.string.cd_stop_speaking)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("stop_speaking_chip"),
                            )
                        }
                    }
                }

                // Quick suggestion chips when empty
                if (messages.isEmpty()) {
                    item(key = "quick_prompts") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            Text(
                                text = "Try saying or tapping",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                            ) {
                                quickPrompts.forEachIndexed { idx, prompt ->
                                    AssistChip(
                                        onClick = { onSubmitText(prompt) },
                                        label = {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (idx < 2) Icons.Rounded.Call else Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            leadingIconContentColor = if (idx < 2) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.testTag("quick_prompt_$idx"),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Surface(
                                onClick = onShowCallInfo,
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("empty_state_call_info_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.call_limit_banner),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Call Action Card
                if (pendingCallAction != null) {
                    item(key = "pending_call_card") {
                        CallActionCard(
                            action = pendingCallAction,
                            directCallEnabled = settings.directCallEnabled,
                            onSelectMatch = onSelectCallMatch,
                            onPhoneChange = onUpdatePendingPhone,
                            onCallClick = { onExecuteCall(pendingCallAction) },
                            onSmsClick = { onExecuteSms(pendingCallAction) },
                            onSpeakScript = {
                                val script = pendingCallAction.talkingScript.ifBlank { pendingCallAction.smsDraft }
                                if (script.isNotBlank()) onSpeakText(script)
                            },
                            onDismiss = onDismissCallCard,
                            onShowInfo = onShowCallInfo,
                        )
                    }
                }

                // Transcript bubbles
                items(items = messages, key = { it.id }) { msg ->
                    MessageBubble(
                        message = msg,
                        onSpeak = { onSpeakText(msg.text) },
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(msg.text))
                            onCopiedNotice()
                        },
                    )
                }
            }

            // Bottom Input Dock
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.input_hint),
                                maxLines = 1,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() && voicePhase != VoicePhase.THINKING) {
                                    onSubmitText(inputText)
                                    inputText = ""
                                }
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_text_input"),
                    )

                    if (inputText.isNotBlank()) {
                        FilledIconButton(
                            onClick = {
                                if (voicePhase != VoicePhase.THINKING) {
                                    onSubmitText(inputText)
                                    inputText = ""
                                }
                            },
                            enabled = voicePhase != VoicePhase.THINKING,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_message_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                            )
                        }
                    } else {
                        FilledIconButton(
                            onClick = onToggleListening,
                            enabled = voicePhase != VoicePhase.THINKING,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (voicePhase == VoicePhase.LISTENING) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("bottom_mic_button"),
                        ) {
                            Icon(
                                imageVector = if (voicePhase == VoicePhase.LISTENING) {
                                    Icons.Rounded.Stop
                                } else {
                                    Icons.Rounded.Mic
                                },
                                contentDescription = if (voicePhase == VoicePhase.LISTENING) {
                                    stringResource(R.string.cd_mic_stop)
                                } else {
                                    stringResource(R.string.cd_mic_start)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
) {
    val isUser = message.sender == MessageSender.USER.name
    val isError = message.sender == MessageSender.SYSTEM_ERROR.name

    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp,
            ),
            color = when {
                isUser -> MaterialTheme.colorScheme.primaryContainer
                isError -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isUser -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outline
                },
            ),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        isUser -> MaterialTheme.colorScheme.onBackground
                        isError -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )

                if (!isUser && !isError) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Kotha AI",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.testTag("message_speak_${message.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_speak_reply),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.testTag("message_copy_${message.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_text),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
