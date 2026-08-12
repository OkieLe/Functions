package io.github.ole.functions.android.internal.diagnostics

import android.content.Context
import android.util.Base64
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Authenticates the full normalized selector and private namespace before Room seeks. */
internal class DiagnosticCursorCodec private constructor(private val key: ByteArray) {
    data class Cursor(val snapshotSequence: Long, val completedAtEpochMillis: Long, val recordSequence: Long)

    fun encode(namespaceDigest: String, query: DiagnosticHistoryQuery, snapshot: Long, timestamp: Long, sequence: Long): String {
        val payload = ByteArrayOutputStream().use { bytes -> DataOutputStream(bytes).use { out ->
            out.writeInt(VERSION); out.writeLong(System.currentTimeMillis()); out.writeUTF(namespaceDigest)
            out.write(fingerprint(query)); out.writeLong(snapshot); out.writeLong(timestamp); out.writeLong(sequence)
        }; bytes.toByteArray() }
        return Base64.encodeToString(payload, Base64.URL_SAFE or Base64.NO_WRAP) + "." +
            Base64.encodeToString(mac(payload), Base64.URL_SAFE or Base64.NO_WRAP)
    }

    fun decode(token: String, namespaceDigest: String, query: DiagnosticHistoryQuery): Cursor? {
        return try {
        val parts = token.split('.')
        if (parts.size != 2) return null
        val payload = Base64.decode(parts[0], Base64.URL_SAFE or Base64.NO_WRAP)
        val signature = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
        if (!MessageDigest.isEqual(mac(payload), signature)) return null
        DataInputStream(ByteArrayInputStream(payload)).use { input ->
            if (input.readInt() != VERSION) return null
            if (System.currentTimeMillis() - input.readLong() !in 0..MAX_AGE_MILLIS) return null
            if (input.readUTF() != namespaceDigest) return null
            val expected = fingerprint(query); val actual = ByteArray(expected.size); input.readFully(actual)
            if (!MessageDigest.isEqual(expected, actual)) return null
            Cursor(input.readLong(), input.readLong(), input.readLong()).also { if (input.available() != 0) return null }
        }
        } catch (_: Throwable) { null }
    }

    private fun fingerprint(query: DiagnosticHistoryQuery): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { out ->
            out.writeInt(query.limit); writeNullable(out, query.packageName); writeNullable(out, query.functionId)
            writeNullable(out, query.outcomeCategory?.name); writeNullable(out, query.correlationId)
            writeNullableLong(out, query.startCompletedAtEpochMillis); writeNullableLong(out, query.endCompletedAtEpochMillis)
        }
        MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray())
    }

    private fun mac(payload: ByteArray): ByteArray = Mac.getInstance("HmacSHA256").run {
        init(SecretKeySpec(key, "HmacSHA256")); doFinal(payload)
    }

    private fun writeNullable(out: DataOutputStream, value: String?) { out.writeBoolean(value != null); if (value != null) out.writeUTF(value) }
    private fun writeNullableLong(out: DataOutputStream, value: Long?) { out.writeBoolean(value != null); if (value != null) out.writeLong(value) }

    companion object {
        private const val VERSION = 2
        private const val MAX_AGE_MILLIS = 24 * 60 * 60 * 1000L
        private const val PREF_NAME = "functions-diagnostic"
        private const val KEY_PREFERENCE = "diagnostic.cursor.hmac.key"
        fun open(context: Context): DiagnosticCursorCodec {
            val preferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val encoded = preferences.getString(KEY_PREFERENCE, null) ?: ByteArray(32).also(SecureRandom()::nextBytes)
                .let { Base64.encodeToString(it, Base64.NO_WRAP) }.also { preferences.edit().putString(KEY_PREFERENCE, it).commit() }
            return DiagnosticCursorCodec(Base64.decode(encoded, Base64.NO_WRAP))
        }
    }
}
