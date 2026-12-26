package com.example.data

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat

private const val TAG = "ContactsAndCallHelper"

sealed interface LaunchActionResult {
    data class Success(val mode: String) : LaunchActionResult
    data class MissingPermission(val permission: String) : LaunchActionResult
    data class Error(val message: String) : LaunchActionResult
}

object ContactsAndCallHelper {

    fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun normalizePhone(raw: String): String =
        raw.filter { it.isDigit() || it == '+' }.trim()

    fun searchDeviceContacts(context: Context, query: String): List<ContactMatch> {
        if (!hasPermission(context, Manifest.permission.READ_CONTACTS)) {
            return emptyList()
        }
        val cleanQuery = query.trim().lowercase()
        val results = mutableListOf<ContactMatch>()
        val seenNumbers = mutableSetOf<String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
        )

        val selection = if (cleanQuery.isNotEmpty()) {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        } else {
            null
        }
        val selectionArgs = if (cleanQuery.isNotEmpty()) {
            arrayOf("%$cleanQuery%", "%$cleanQuery%")
        } else {
            null
        }

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)

                while (cursor.moveToNext() && results.size < 25) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx) ?: "" else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    val rawNumber = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty() else ""
                    val normalized = normalizePhone(rawNumber)
                    if (name.isBlank() || normalized.isBlank() || !seenNumbers.add(normalized)) {
                        continue
                    }
                    val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else 0
                    val label = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        type,
                        "Mobile",
                    ).toString()
                    results.add(
                        ContactMatch(
                            id = "device_$id",
                            name = name,
                            phoneNumber = rawNumber.trim(),
                            label = label,
                            isPinned = false,
                        ),
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query device contacts", e)
        }
        return results
    }

    fun matchContacts(
        context: Context,
        queryName: String,
        pinnedContacts: List<SavedContactEntity>,
    ): List<ContactMatch> {
        val cleanQuery = queryName.trim().lowercase()
        val combined = mutableListOf<ContactMatch>()
        val seenNumbers = mutableSetOf<String>()

        if (cleanQuery.isNotEmpty()) {
            pinnedContacts.filter {
                it.name.lowercase().contains(cleanQuery) ||
                    cleanQuery.contains(it.name.lowercase()) ||
                    it.relationTag.lowercase().contains(cleanQuery)
            }.forEach { pinned ->
                val norm = normalizePhone(pinned.phoneNumber)
                if (norm.isNotEmpty() && seenNumbers.add(norm)) {
                    combined.add(
                        ContactMatch(
                            id = "pin_${pinned.id}",
                            name = pinned.name,
                            phoneNumber = pinned.phoneNumber,
                            label = pinned.relationTag,
                            isPinned = true,
                        ),
                    )
                }
            }

            searchDeviceContacts(context, queryName).forEach { deviceContact ->
                val norm = normalizePhone(deviceContact.phoneNumber)
                if (norm.isNotEmpty() && seenNumbers.add(norm)) {
                    combined.add(deviceContact)
                }
            }
        }
        return combined.take(8)
    }

    fun placeCall(
        context: Context,
        rawPhoneNumber: String,
        directCallEnabled: Boolean,
    ): LaunchActionResult {
        val number = normalizePhone(rawPhoneNumber)
        if (number.isBlank()) {
            return LaunchActionResult.Error("Please enter a valid phone number first.")
        }

        val useDirectCall = directCallEnabled &&
            hasPermission(context, Manifest.permission.CALL_PHONE)

        if (directCallEnabled && !hasPermission(context, Manifest.permission.CALL_PHONE)) {
            return LaunchActionResult.MissingPermission(Manifest.permission.CALL_PHONE)
        }

        val action = if (useDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(action, Uri.parse("tel:$number")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(intent)
            LaunchActionResult.Success(if (useDirectCall) "DIRECT_CALL" else "DIALED")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException starting call intent", e)
            LaunchActionResult.MissingPermission(Manifest.permission.CALL_PHONE)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No dialer app found", e)
            LaunchActionResult.Error("No phone dialer app was found on this device.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch call intent", e)
            LaunchActionResult.Error(e.localizedMessage ?: "Unable to start phone call.")
        }
    }

    fun draftSms(
        context: Context,
        rawPhoneNumber: String,
        messageBody: String,
    ): LaunchActionResult {
        val number = normalizePhone(rawPhoneNumber)
        val uri = if (number.isNotBlank()) Uri.parse("smsto:$number") else Uri.parse("smsto:")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", messageBody)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            LaunchActionResult.Success("SMS_DRAFT")
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No SMS app found", e)
            LaunchActionResult.Error("No messaging app was found on this device.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch SMS intent", e)
            LaunchActionResult.Error(e.localizedMessage ?: "Unable to open messaging app.")
        }
    }
}
