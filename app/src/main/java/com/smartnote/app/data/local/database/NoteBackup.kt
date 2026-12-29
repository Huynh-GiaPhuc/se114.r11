package com.smartnote.app.data.local.database

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class NoteBackup @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: SmartNoteDatabase
) {
    suspend fun exportTo(uri: Uri, password: String) = withContext(Dispatchers.IO) {
        val snapshot = database.withTransaction {
            JSONObject().apply {
                for ((table, columns) in tables) {
                    val rows = JSONArray()
                    database.query(SimpleSQLiteQuery("SELECT ${columns.joinToString()} FROM $table")).use { cursor ->
                        while (cursor.moveToNext()) {
                            rows.put(JSONArray().apply {
                                for (index in columns.indices) {
                                    put(when (cursor.getType(index)) {
                                        Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                                        Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
                                        Cursor.FIELD_TYPE_BLOB -> Base64.encodeToString(cursor.getBlob(index), Base64.NO_WRAP)
                                        else -> error("Unsupported column type")
                                    })
                                }
                            })
                        }
                    }
                    put(table, rows)
                }
            }
        }
        val data = snapshot.toString().toByteArray()
        require(data.size <= maxPayload)
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val nonce = ByteArray(12).also(random::nextBytes)
        val encrypted = cipher(Cipher.ENCRYPT_MODE, password, salt, nonce).doFinal(data)
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
            it.write(header + salt + nonce)
            it.write(encrypted)
        }
    }

    suspend fun restoreFrom(uri: Uri, password: String) = withContext(Dispatchers.IO) {
        val data = checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(output.size() + count <= maxPayload + header.size + 44)
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        require(data.size >= header.size + 44 && data.copyOfRange(0, header.size).contentEquals(header))
        val saltEnd = header.size + 16
        val nonceEnd = saltEnd + 12
        val cipher = cipher(Cipher.DECRYPT_MODE, password,
            data.copyOfRange(header.size, saltEnd), data.copyOfRange(saltEnd, nonceEnd))
        val snapshot = JSONObject(cipher.doFinal(data, nonceEnd, data.size - nonceEnd).decodeToString())
        database.withTransaction {
            val db = database.openHelper.writableDatabase
            val restored = tables.filterKeys { it != "note_templates" || snapshot.has(it) }
            for (table in restored.keys.reversed()) db.execSQL("DELETE FROM $table")
            for ((table, columns) in restored) {
                val rows = if (table == "note_photos" && !snapshot.has(table)) JSONArray() else snapshot.getJSONArray(table)
                val placeholders = columns.joinToString { "?" }
                val statement = "INSERT INTO $table (${columns.joinToString()}) VALUES ($placeholders)"
                for (index in 0 until rows.length()) {
                    val row = rows.getJSONArray(index)
                    require(row.length() == columns.size)
                    val args = Array<Any?>(columns.size) { column ->
                        val value = row.get(column)
                        if (table == "note_photos" && columns[column] == "jpeg") {
                            Base64.decode(row.getString(column), Base64.NO_WRAP)
                        } else when (value) {
                            JSONObject.NULL -> null
                            is String, is Int, is Long -> value
                            else -> error("Invalid backup column")
                        }
                    }
                    db.execSQL(statement, args)
                }
            }
        }
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, nonce: ByteArray): Cipher {
        val spec = PBEKeySpec(password.toCharArray(), salt, 600_000, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
            updateAAD(header)
            key.fill(0)
        }
    }

    private companion object {
        val header = "SAFENOTE1".toByteArray()
        const val maxPayload = 16 * 1024 * 1024
        val tables = linkedMapOf(
            "notes" to listOf("id", "title", "content", "colorHex", "isPinned", "isLocked",
                "isTrashed", "trashedAt", "createdAt", "updatedAt"),
            "categories" to listOf("id", "name", "colorHex", "iconName"),
            "note_category_cross_ref" to listOf("noteId", "categoryId"),
            "note_attachments" to listOf("id", "noteId", "filePath", "fileType", "createdAt"),
            "note_photos" to listOf("id", "noteId", "jpeg"),
            "note_templates" to listOf("id", "name", "title", "content", "dated")
        )
    }
}
