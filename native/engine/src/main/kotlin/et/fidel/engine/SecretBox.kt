package et.fidel.engine

import java.security.InvalidAlgorithmParameterException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM for personal memory and calendar events.
 *
 * The Android app supplies a key held by the Android Keystore; tests supply an
 * ordinary in-memory key. Keeping this class free of Android APIs lets the
 * same round-trip tests run on the JVM.
 */
object SecretBox {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128

    fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance("AES")
        generator.init(256)
        return generator.generateKey()
    }

    fun encrypt(plaintext: String, key: SecretKey): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        var nonce = ByteArray(0)
        var ciphertext = ByteArray(0)
        try {
            // JVM test keys accept an explicit nonce. Android Keystore keys are
            // randomized-encryption-only by default, so fall through to the
            // Keystore-generated IV path on those devices.
            nonce = ByteArray(NONCE_BYTES).also { SecureRandom().nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        } catch (error: InvalidAlgorithmParameterException) {
            val generated = Cipher.getInstance(TRANSFORMATION)
            generated.init(Cipher.ENCRYPT_MODE, key)
            nonce = generated.iv
            ciphertext = generated.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        }
        val packed = ByteArray(nonce.size + ciphertext.size)
        System.arraycopy(nonce, 0, packed, 0, nonce.size)
        System.arraycopy(ciphertext, 0, packed, nonce.size, ciphertext.size)
        return Base64.getEncoder().encodeToString(packed)
    }

    fun decrypt(payload: String, key: SecretKey): String {
        val packed = Base64.getDecoder().decode(payload)
        require(packed.size > NONCE_BYTES) { "ciphertext is too short" }
        val nonce = packed.copyOfRange(0, NONCE_BYTES)
        val ciphertext = packed.copyOfRange(NONCE_BYTES, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }
}
