package com.unpainllama.phone.data

import android.content.Context
import android.os.Build
import android.provider.CallLog
import android.provider.ContactsContract
import android.text.format.DateUtils

data class PhoneContact(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val number: String,
    val photoUri: String?,
    val dataId: Long
) {
    // Favorites are contact-level; UI row keys are phone-data-row-level.
    val favoriteKey: String get() = lookupKey.ifBlank { "contact:$id" }
    val rowKey: String get() = "phone-row:$dataId"
}

data class PhoneCallLogEntry(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val type: Int,
    val date: Long,
    val durationSeconds: Long,
    val voicemailUri: String?
) {
    val displayName: String get() = cachedName?.takeIf { it.isNotBlank() } ?: number.ifBlank { "Unknown" }
    val relativeDate: CharSequence get() = DateUtils.getRelativeTimeSpanString(
        date,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE
    )
}

object PhoneDataRepository {
    private const val FAVORITES_PREFS = "phone_favorites_v1"
    private const val FAVORITES_KEY = "favorite_contact_keys"

    fun loadContacts(context: Context): List<PhoneContact> {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )
        val rows = mutableListOf<PhoneContact>()
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC"
        )?.use { cursor ->
            val dataIdColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
            val idColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val lookupColumn = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            val nameColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberColumn = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoColumn = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameColumn).orEmpty()
                val number = cursor.getString(numberColumn).orEmpty()
                if (number.isNotBlank()) {
                    rows += PhoneContact(
                        id = cursor.getLong(idColumn),
                        lookupKey = if (lookupColumn >= 0) cursor.getString(lookupColumn).orEmpty() else "",
                        name = name,
                        number = number,
                        photoUri = if (photoColumn >= 0) cursor.getString(photoColumn) else null,
                        dataId = cursor.getLong(dataIdColumn)
                    )
                }
            }
        }
        return rows
    }

    fun loadCallLog(context: Context, missedOnly: Boolean = false): List<PhoneCallLogEntry> {
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.VOICEMAIL_URI
        )
        val callsUri = if (Build.VERSION.SDK_INT >= 37) {
            CallLog.Calls.CONTENT_URI_WITH_VOIP_CALLS
        } else {
            CallLog.Calls.CONTENT_URI
        }
        val uri = callsUri.buildUpon()
            .appendQueryParameter("limit", "200")
            .build()
        val selection = if (missedOnly) "${CallLog.Calls.TYPE}=?" else null
        val selectionArgs = if (missedOnly) arrayOf(CallLog.Calls.MISSED_TYPE.toString()) else null
        val rows = mutableListOf<PhoneCallLogEntry>()
        context.contentResolver.query(
            uri,
            projection,
            selection,
            selectionArgs,
            "${CallLog.Calls.DATE} DESC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndex(CallLog.Calls._ID)
            val numberColumn = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val nameColumn = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val typeColumn = cursor.getColumnIndex(CallLog.Calls.TYPE)
            val dateColumn = cursor.getColumnIndex(CallLog.Calls.DATE)
            val durationColumn = cursor.getColumnIndex(CallLog.Calls.DURATION)
            val voicemailColumn = cursor.getColumnIndex(CallLog.Calls.VOICEMAIL_URI)
            while (cursor.moveToNext()) {
                rows += PhoneCallLogEntry(
                    id = cursor.getLong(idColumn),
                    number = cursor.getString(numberColumn).orEmpty(),
                    cachedName = if (nameColumn >= 0) cursor.getString(nameColumn) else null,
                    type = cursor.getInt(typeColumn),
                    date = cursor.getLong(dateColumn),
                    durationSeconds = cursor.getLong(durationColumn),
                    voicemailUri = if (voicemailColumn >= 0) cursor.getString(voicemailColumn) else null
                )
            }
        }
        return rows
    }

    fun favoriteKeys(context: Context): Set<String> =
        context.getSharedPreferences(FAVORITES_PREFS, Context.MODE_PRIVATE)
            .getStringSet(FAVORITES_KEY, emptySet())
            ?.toSet()
            .orEmpty()

    fun toggleFavorite(context: Context, contact: PhoneContact): Set<String> {
        val prefs = context.getSharedPreferences(FAVORITES_PREFS, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(FAVORITES_KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!updated.add(contact.favoriteKey)) updated.remove(contact.favoriteKey)
        prefs.edit().putStringSet(FAVORITES_KEY, updated).apply()
        return updated
    }

    fun formatDuration(seconds: Long): String {
        val minutes = seconds / 60
        val remainder = seconds % 60
        return if (minutes > 0) "%d:%02d".format(minutes, remainder) else "0:%02d".format(remainder)
    }
}
