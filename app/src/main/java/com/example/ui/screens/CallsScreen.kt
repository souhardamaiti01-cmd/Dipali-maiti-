package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.PermissionSnapshot
import com.example.R
import com.example.data.AppSettings
import com.example.data.CallLogEntity
import com.example.data.CallPrepDraft
import com.example.data.ContactMatch
import com.example.data.SavedContactEntity

@Composable
fun CallsScreen(
    settings: AppSettings,
    permissions: PermissionSnapshot,
    savedContacts: List<SavedContactEntity>,
    deviceContacts: List<ContactMatch>,
    callLogs: List<CallLogEntity>,
    callPrepDraft: CallPrepDraft?,
    isPreparingScript: Boolean,
    onRequestContactsPermission: () -> Unit,
    onSearchDeviceContacts: (String) -> Unit,
    onGenerateScript: (name: String, phone: String, purpose: String) -> Unit,
    onClearDraft: () -> Unit,
    onPlaceCall: (phone: String, name: String, purpose: String, script: String, sms: String) -> Unit,
    onDraftSms: (phone: String, body: String, name: String, purpose: String, script: String) -> Unit,
    onSpeakScript: (String) -> Unit,
    onSaveQuickContact: (name: String, phone: String, tag: String) -> Unit,
    onDeleteQuickContact: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var prepName by remember { mutableStateOf("") }
    var prepPhone by remember { mutableStateOf("") }
    var prepPurpose by remember { mutableStateOf("") }
    var contactSearch by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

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
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            item(key = "calls_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Call Hub",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Prepare what to say, then dial or draft an SMS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_quick_contact_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_contact),
                        )
                    }
                }
            }

            // AI Call Prep Card
            item(key = "call_prep_card") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AI Call Script Assistant",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = prepName,
                                onValueChange = { prepName = it },
                                label = { Text("Who") },
                                placeholder = { Text("e.g. Ma, Rahul") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prep_name_input"),
                                shape = MaterialTheme.shapes.small,
                            )
                            OutlinedTextField(
                                value = prepPhone,
                                onValueChange = { prepPhone = it },
                                label = { Text("Number") },
                                placeholder = { Text("Optional") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prep_phone_input"),
                                shape = MaterialTheme.shapes.small,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = prepPurpose,
                            onValueChange = { prepPurpose = it },
                            label = { Text("What should you say?") },
                            placeholder = { Text("e.g. Ajke bari firte deri hobe, raat er khabar rekho") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prep_purpose_input"),
                            shape = MaterialTheme.shapes.small,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onGenerateScript(prepName, prepPhone, prepPurpose) },
                                enabled = !isPreparingScript,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("prepare_script_button"),
                            ) {
                                if (isPreparingScript) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Prepare Script",
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (prepPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        onPlaceCall(
                                            prepPhone,
                                            prepName,
                                            prepPurpose,
                                            callPrepDraft?.talkingScript.orEmpty(),
                                            callPrepDraft?.smsDraft.orEmpty(),
                                        )
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("prep_quick_dial_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(R.string.cd_call_now),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        if (callPrepDraft != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.call_card_script_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onSpeakScript(callPrepDraft.talkingScript) },
                                            modifier = Modifier.testTag("prep_speak_script_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VolumeUp,
                                                contentDescription = stringResource(R.string.action_speak_script),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = callPrepDraft.talkingScript,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (callPrepDraft.smsDraft.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "SMS: ${callPrepDraft.smsDraft}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onPlaceCall(
                                                    prepPhone.ifBlank { callPrepDraft.phoneNumber },
                                                    prepName.ifBlank { callPrepDraft.contactName },
                                                    prepPurpose,
                                                    callPrepDraft.talkingScript,
                                                    callPrepDraft.smsDraft,
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("prep_result_call_button"),
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (settings.directCallEnabled) {
                                                    stringResource(R.string.action_call_now)
                                                } else {
                                                    stringResource(R.string.action_open_dialer)
                                                },
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onDraftSms(
                                                    prepPhone.ifBlank { callPrepDraft.phoneNumber },
                                                    callPrepDraft.smsDraft.ifBlank { callPrepDraft.talkingScript },
                                                    prepName.ifBlank { callPrepDraft.contactName },
                                                    prepPurpose,
                                                    callPrepDraft.talkingScript,
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("prep_result_sms_button"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_draft_sms))
                                        }
                                    }
                                    TextButton(
                                        onClick = onClearDraft,
                                        modifier = Modifier.align(Alignment.End),
                                    ) {
                                        Text(stringResource(R.string.action_dismiss))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Dial Contacts (Local Room)
            item(key = "quick_contacts_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Quick Contacts",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("quick_contacts_add_text_button"),
                    ) {
                        Text("+ Add")
                    }
                }
            }

            if (savedContacts.isEmpty()) {
                item(key = "quick_contacts_empty") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Pin favorites like Ma, Baba, or Rahul so Kotha AI matches them instantly when you speak.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(items = savedContacts, key = { "pin_${it.id}" }) { contact ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = contact.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${contact.name} · ${contact.relationTag}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = contact.phoneNumber,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    onPlaceCall(contact.phoneNumber, contact.name, "", "", "")
                                },
                                modifier = Modifier.testTag("call_saved_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = stringResource(R.string.cd_call_now),
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            IconButton(
                                onClick = {
                                    prepName = contact.name
                                    prepPhone = contact.phoneNumber
                                },
                                modifier = Modifier.testTag("prep_saved_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.action_prepare_script),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteQuickContact(contact.id) },
                                modifier = Modifier.testTag("delete_saved_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_contact),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Device Contacts Search
            item(key = "device_contacts_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Phone Contacts",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!permissions.hasContacts) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Contacts,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Allow Contacts access so Kotha AI can look up names when you ask to call someone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onRequestContactsPermission,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("request_contacts_permission_button"),
                                ) {
                                    Text(stringResource(R.string.action_grant))
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = contactSearch,
                            onValueChange = {
                                contactSearch = it
                                onSearchDeviceContacts(it)
                            },
                            placeholder = { Text("Search device contacts…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("device_contact_search_input"),
                        )
                    }
                }
            }

            if (permissions.hasContacts && deviceContacts.isNotEmpty()) {
                items(items = deviceContacts.take(10), key = { it.id }) { contact ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${contact.phoneNumber} · ${contact.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    prepName = contact.name
                                    prepPhone = contact.phoneNumber
                                },
                                modifier = Modifier.testTag("prep_device_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.action_prepare_script),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = {
                                    onPlaceCall(contact.phoneNumber, contact.name, "", "", "")
                                },
                                modifier = Modifier.testTag("call_device_${contact.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = stringResource(R.string.cd_call_now),
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
            }

            // Recent AI Call Actions
            if (callLogs.isNotEmpty()) {
                item(key = "logs_header") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recent Call Actions",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                items(items = callLogs, key = { "log_${it.id}" }) { log ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.contactName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = buildString {
                                        if (log.phoneNumber.isNotBlank()) append(log.phoneNumber).append(" · ")
                                        append(log.actionMode.replace('_', ' '))
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (log.talkingScript.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = log.talkingScript,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                    )
                                }
                            }
                            if (log.phoneNumber.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onPlaceCall(
                                            log.phoneNumber,
                                            log.contactName,
                                            log.purpose,
                                            log.talkingScript,
                                            log.smsDraft,
                                        )
                                    },
                                    modifier = Modifier.testTag("redial_log_${log.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(R.string.cd_call_now),
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddQuickContactDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, tag ->
                onSaveQuickContact(name, phone, tag)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun AddQuickContactDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("Family") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Quick Contact") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g. Ma, Rahul") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_contact_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    placeholder = { Text("+8801... or +91...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.testTag("dialog_contact_phone_input"),
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("Label / Relation") },
                    placeholder = { Text("Family, Work, Friend") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_contact_tag_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, relation) },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                modifier = Modifier.testTag("dialog_save_contact_button"),
            ) {
                Text(stringResource(R.string.action_add_quick_contact))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
