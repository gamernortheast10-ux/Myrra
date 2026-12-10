package com.example.core

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedEnvelope(
    val cipherBase64: String,
    val ivBase64: String,
    val keyFingerprint: String
)

object E2eeCryptoManager {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128
    private const val IV_LENGTH_BYTES = 12

    fun deriveSessionKey(threadSeed: String): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("vibelink-e2ee-$threadSeed".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    fun fingerprintForSeed(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray(Charsets.UTF_8))
        val hex = digest.take(4).joinToString("") { "%02X".format(it) }
        return "AES256-GCM-$hex"
    }

    fun encryptMessage(plaintext: String, threadId: String): EncryptedEnvelope {
        val key = deriveSessionKey(threadId)
        val iv = ByteArray(IV_LENGTH_BYTES).apply { SecureRandom().nextBytes(this) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedEnvelope(
            cipherBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            keyFingerprint = fingerprintForSeed(threadId)
        )
    }

    fun decryptMessage(cipherBase64: String, ivBase64: String, threadId: String): String? {
        return try {
            val key = deriveSessionKey(threadId)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val encrypted = Base64.decode(cipherBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
