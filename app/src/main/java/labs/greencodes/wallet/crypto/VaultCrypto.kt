package labs.greencodes.wallet.crypto

import android.util.Base64
import labs.greencodes.wallet.model.VaultPayload
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object VaultCrypto {
    private const val ITERATIONS = 600_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128

    private val random = SecureRandom()

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun encrypt(plaintext: String, password: String): VaultPayload {
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val chars = password.toCharArray()
        return try {
            val key = deriveKey(chars, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            VaultPayload(
                salt = Base64.encodeToString(salt, Base64.NO_WRAP),
                iv = Base64.encodeToString(iv, Base64.NO_WRAP),
                ct = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            )
        } finally {
            chars.fill('\u0000')
        }
    }

    fun decrypt(vault: VaultPayload, password: String): String {
        val salt = Base64.decode(vault.salt, Base64.DEFAULT)
        val iv = Base64.decode(vault.iv, Base64.DEFAULT)
        val ct = Base64.decode(vault.ct, Base64.DEFAULT)
        val chars = password.toCharArray()
        return try {
            val key = deriveKey(chars, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plain = cipher.doFinal(ct)
            String(plain, Charsets.UTF_8)
        } catch (_: Exception) {
            throw IllegalArgumentException("Senha incorreta")
        } finally {
            chars.fill('\u0000')
        }
    }
}
