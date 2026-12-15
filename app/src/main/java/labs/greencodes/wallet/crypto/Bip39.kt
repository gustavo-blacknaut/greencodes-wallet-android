package labs.greencodes.wallet.crypto

import android.content.Context
import labs.greencodes.wallet.R
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class Bip39(context: Context) {
    private val words: List<String> = context.resources
        .openRawResource(R.raw.bip39_english)
        .bufferedReader()
        .readLines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    private val wordIndex: Map<String, Int> = words.withIndex().associate { it.value to it.index }
    private val random = SecureRandom()

    fun normalize(mnemonic: String): String =
        mnemonic.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    fun generateMnemonic(wordCount: Int = 24): String {
        require(wordCount == 12 || wordCount == 24)
        val entropyBits = if (wordCount == 24) 256 else 128
        val entropy = ByteArray(entropyBits / 8).also { random.nextBytes(it) }
        val hash = MessageDigest.getInstance("SHA-256").digest(entropy)
        val checksumBits = entropyBits / 32

        val bits = BooleanArray(entropyBits + checksumBits)
        for (i in 0 until entropyBits) {
            bits[i] = ((entropy[i / 8].toInt() ushr (7 - (i % 8))) and 1) == 1
        }
        for (i in 0 until checksumBits) {
            bits[entropyBits + i] = ((hash[i / 8].toInt() ushr (7 - (i % 8))) and 1) == 1
        }

        val result = ArrayList<String>(wordCount)
        for (w in 0 until wordCount) {
            var idx = 0
            for (b in 0 until 11) {
                idx = (idx shl 1) or if (bits[w * 11 + b]) 1 else 0
            }
            result.add(words[idx])
        }
        entropy.fill(0)
        return result.joinToString(" ")
    }

    fun isValidMnemonic(mnemonic: String): Boolean {
        val parts = normalize(mnemonic).split(" ").filter { it.isNotEmpty() }
        if (parts.size != 12 && parts.size != 24) return false
        val totalBits = parts.size * 11
        val checksumBits = parts.size / 3
        val entropyBits = totalBits - checksumBits

        val bits = BooleanArray(totalBits)
        for ((i, word) in parts.withIndex()) {
            val idx = wordIndex[word] ?: return false
            for (b in 0 until 11) {
                bits[i * 11 + b] = ((idx ushr (10 - b)) and 1) == 1
            }
        }

        val entropy = ByteArray(entropyBits / 8)
        for (i in 0 until entropyBits) {
            if (bits[i]) {
                entropy[i / 8] = (entropy[i / 8].toInt() or (1 shl (7 - (i % 8)))).toByte()
            }
        }
        val hash = MessageDigest.getInstance("SHA-256").digest(entropy)
        for (i in 0 until checksumBits) {
            val expected = ((hash[i / 8].toInt() ushr (7 - (i % 8))) and 1) == 1
            if (bits[entropyBits + i] != expected) return false
        }
        return true
    }

    fun toSeed(mnemonic: String, passphrase: String = ""): ByteArray {
        val normalized = normalize(mnemonic)
        val salt = ("mnemonic$passphrase").toByteArray(Charsets.UTF_8)
        val chars = normalized.toCharArray()
        val spec = PBEKeySpec(chars, salt, 2048, 512)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
