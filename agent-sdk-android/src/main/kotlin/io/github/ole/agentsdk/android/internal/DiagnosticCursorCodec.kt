package io.github.ole.agentsdk.android.internal

import android.content.Context
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Private, authenticated cursor protocol. It protects integrity, not confidentiality. */
internal class DiagnosticCursorCodec private constructor(
    private val signingKey: ByteArray,
) {
    internal data class Cursor(
        val snapshotSequence: Long,
        val seekCompletedAtEpochMillis: Long,
        val seekRecordId: String,
    )

    fun encode(
        query: DiagnosticHistoryQuery,
        snapshotSequence: Long,
        seekCompletedAtEpochMillis: Long,
        seekRecordId: String,
    ): String {
        val payload = ByteArrayOutputStream().use { bytes ->
            DataOutputStream(bytes).use { output ->
                output.writeInt(CURSOR_VERSION)
                output.writeInt(ORDERING_VERSION)
                output.write(fingerprint(query))
                output.writeLong(snapshotSequence)
                output.writeLong(seekCompletedAtEpochMillis)
                output.writeUTF(seekRecordId)
            }
            bytes.toByteArray()
        }
        return "${base64.encodeToString(payload)}.${base64.encodeToString(mac(payload))}"
    }

    fun decode(token: String, query: DiagnosticHistoryQuery): Cursor? {
        return try {
            val pieces = token.split('.', limit = 3)
            if (pieces.size != 2) return null
            val payload = base64Decoder.decode(pieces[0])
            val suppliedMac = base64Decoder.decode(pieces[1])
            if (!MessageDigest.isEqual(mac(payload), suppliedMac)) return null
            DataInputStream(ByteArrayInputStream(payload)).use { input ->
                if (input.readInt() != CURSOR_VERSION || input.readInt() != ORDERING_VERSION) return null
                val storedFingerprint = ByteArray(FINGERPRINT_BYTES).also(input::readFully)
                if (!MessageDigest.isEqual(storedFingerprint, fingerprint(query))) return null
                val cursor = Cursor(
                    snapshotSequence = input.readLong(),
                    seekCompletedAtEpochMillis = input.readLong(),
                    seekRecordId = input.readUTF(),
                )
                if (cursor.snapshotSequence < 0L || input.available() != 0) null else cursor
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun mac(payload: ByteArray): ByteArray = Mac.getInstance(HMAC_ALGORITHM).run {
        init(SecretKeySpec(signingKey, HMAC_ALGORITHM))
        doFinal(payload)
    }

    private fun fingerprint(query: DiagnosticHistoryQuery): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { output ->
            writeNullableString(output, query.packageName)
            writeNullableString(output, query.functionId)
            writeNullableString(output, query.outcomeCategory?.name)
            writeNullableLong(output, query.startCompletedAtEpochMillis)
            writeNullableLong(output, query.endCompletedAtEpochMillis)
            output.writeInt(query.limit)
        }
        MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray())
    }

    private fun writeNullableString(output: DataOutputStream, value: String?) {
        output.writeBoolean(value != null)
        value?.let(output::writeUTF)
    }

    private fun writeNullableLong(output: DataOutputStream, value: Long?) {
        output.writeBoolean(value != null)
        value?.let(output::writeLong)
    }

    internal companion object {
        const val CURSOR_VERSION = 1
        const val ORDERING_VERSION = 1
        const val FINGERPRINT_BYTES = 32
        const val HMAC_ALGORITHM = "HmacSHA256"
        val base64: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
        val base64Decoder: Base64.Decoder = Base64.getUrlDecoder()

        private const val PREFERENCES_NAME = "agent_sdk_diagnostic_cursor"
        private const val SIGNING_KEY_NAME = "hmac_signing_key_v1"
        private const val KEY_BYTES = 32
        private val keyLock = Any()

        fun open(context: Context): DiagnosticCursorCodec = DiagnosticCursorCodec(loadOrCreateKey(context))

        private fun loadOrCreateKey(context: Context): ByteArray = synchronized(keyLock) {
            val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            preferences.getString(SIGNING_KEY_NAME, null)?.let(base64Decoder::decode)?.also { return@synchronized it }
            val generated = ByteArray(KEY_BYTES).also(SecureRandom()::nextBytes)
            check(preferences.edit().putString(SIGNING_KEY_NAME, base64.encodeToString(generated)).commit())
            generated
        }
    }
}
