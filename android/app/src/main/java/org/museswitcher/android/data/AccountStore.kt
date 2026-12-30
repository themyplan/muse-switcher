package org.museswitcher.android.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.Os
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypted local JSON persistence inside app-private filesDir (`allowBackup=false`).
 *
 * On-disk format (v1): ASCII magic [MAGIC], one IV-length byte, the random
 * AES-256-GCM IV, then ciphertext with the GCM tag appended by the cipher.
 * The AES key lives in the Android Keystore and never leaves it.
 *
 * Legacy plaintext JSON files (written before encryption was added) are still
 * readable; the next [save] rewrites them in the encrypted format, so migration
 * happens automatically without losing accounts/settings.
 */
class AccountStore(context: Context) {
    private val stateFile = File(context.filesDir, "muse_switcher_android_v1.json")
    private val tmpFile = File(context.filesDir, "muse_switcher_android_v1.json.tmp")

    @Synchronized
    fun load(): PersistedAppState {
        if (!stateFile.exists()) return PersistedAppState()
        return try {
            val raw = stateFile.readBytes()
            val json = if (raw.startsWith(MAGIC)) {
                decrypt(raw).toString(Charsets.UTF_8)
            } else {
                // Legacy plaintext JSON; migrated to encrypted form on next save().
                raw.toString(Charsets.UTF_8)
            }
            MuseJson.decodeFromString(PersistedAppState.serializer(), json)
        } catch (_: Exception) {
            PersistedAppState()
        }
    }

    @Synchronized
    fun save(state: PersistedAppState) {
        val json = MuseJson.encodeToString(PersistedAppState.serializer(), state)
        // Fail closed: if encryption fails, nothing is written — never fall
        // back to storing the state (proxy credentials, WebDAV password) in
        // plaintext.
        val encrypted = encrypt(json.toByteArray(Charsets.UTF_8))
        FileOutputStream(tmpFile).use { out ->
            out.write(encrypted)
            out.flush()
            out.fd.sync()
        }
        // Atomic replace within the same directory; the old file stays intact
        // until the new one is fully written and synced.
        try {
            Os.rename(tmpFile.absolutePath, stateFile.absolutePath)
        } catch (_: Exception) {
            if (!tmpFile.renameTo(stateFile)) {
                tmpFile.delete()
                throw IOException("Failed to replace account state file")
            }
        }
    }

    private fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        require(iv.isNotEmpty() && iv.size <= 255) { "Unexpected GCM IV length" }
        val ciphertext = cipher.doFinal(plaintext)
        return MAGIC + byteArrayOf(iv.size.toByte()) + iv + ciphertext
    }

    private fun decrypt(data: ByteArray): ByteArray {
        val ivLengthOffset = MAGIC.size
        require(data.size > ivLengthOffset) { "Truncated encrypted state file" }
        val ivLength = data[ivLengthOffset].toInt() and 0xFF
        val ivStart = ivLengthOffset + 1
        val ciphertextStart = ivStart + ivLength
        require(ivLength > 0 && data.size > ciphertextStart) { "Truncated encrypted state file" }
        val iv = data.copyOfRange(ivStart, ciphertextStart)
        val ciphertext = data.copyOfRange(ciphertextStart, data.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(spec)
        return generator.generateKey()
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && copyOfRange(0, prefix.size).contentEquals(prefix)

    private companion object {
        // "MSWENC1\n" — prefix distinguishing encrypted state from legacy JSON.
        val MAGIC: ByteArray = "MSWENC1\n".toByteArray(Charsets.US_ASCII)
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "muse_switcher_account_store_v1"
    }
}
