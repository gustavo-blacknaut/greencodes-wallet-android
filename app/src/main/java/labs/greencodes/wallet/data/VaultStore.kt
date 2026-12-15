package labs.greencodes.wallet.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import labs.greencodes.wallet.crypto.VaultCrypto
import labs.greencodes.wallet.model.BackupPayload
import labs.greencodes.wallet.model.HistoryEntry
import labs.greencodes.wallet.model.NetId
import labs.greencodes.wallet.model.Prefs
import labs.greencodes.wallet.model.VaultPayload
import kotlin.math.min
import kotlin.math.pow

class VaultStore(context: Context) {
    private val prefsStorage = context.getSharedPreferences("greencodes_wallet_store", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val KEY_VAULT = "vault"
        private const val KEY_PREFS = "prefs"
        private const val KEY_HISTORY = "history"
        private const val KEY_BOOK = "book"
        private const val KEY_GUARD_FAILS = "guard_fails"
        private const val KEY_GUARD_UNTIL = "guard_until"
    }

    fun hasVault(): Boolean = getVault() != null

    fun getVault(): VaultPayload? {
        val raw = prefsStorage.getString(KEY_VAULT, null) ?: return null
        return try {
            json.decodeFromString<VaultPayload>(raw)
        } catch (_: Exception) {
            null
        }
    }

    fun createVault(mnemonic: String, password: String) {
        val encrypted = VaultCrypto.encrypt(mnemonic, password)
        prefsStorage.edit().putString(KEY_VAULT, json.encodeToString(encrypted)).apply()
    }

    fun unlock(password: String): String {
        val vault = getVault() ?: throw IllegalStateException("Nenhuma carteira encontrada")
        val now = System.currentTimeMillis()
        val until = prefsStorage.getLong(KEY_GUARD_UNTIL, 0L)
        if (until > now) {
            val waitSec = ((until - now) + 999L) / 1000L
            throw IllegalStateException("Muitas tentativas. Aguarde ${waitSec}s.")
        }
        return try {
            val mnemonic = VaultCrypto.decrypt(vault, password)
            prefsStorage.edit()
                .putInt(KEY_GUARD_FAILS, 0)
                .putLong(KEY_GUARD_UNTIL, 0L)
                .apply()
            mnemonic
        } catch (err: Exception) {
            val fails = prefsStorage.getInt(KEY_GUARD_FAILS, 0) + 1
            val lockUntil = if (fails >= 5) {
                now + min(300_000.0, 15_000.0 * 2.0.pow((fails - 5).toDouble())).toLong()
            } else {
                0L
            }
            prefsStorage.edit()
                .putInt(KEY_GUARD_FAILS, fails)
                .putLong(KEY_GUARD_UNTIL, lockUntil)
                .apply()
            throw err
        }
    }

    fun changePassword(current: String, next: String) {
        val mnemonic = unlock(current)
        createVault(mnemonic, next)
    }

    fun exportBackupJson(): String {
        val vault = getVault() ?: throw IllegalStateException("Nenhuma carteira encontrada")
        return json.encodeToString(BackupPayload(salt = vault.salt, iv = vault.iv, ct = vault.ct))
    }

    fun loadPrefs(): Prefs {
        val raw = prefsStorage.getString(KEY_PREFS, null) ?: return Prefs()
        return try {
            json.decodeFromString<Prefs>(raw)
        } catch (_: Exception) {
            Prefs()
        }
    }

    fun savePrefs(prefs: Prefs) {
        prefsStorage.edit().putString(KEY_PREFS, json.encodeToString(prefs)).apply()
    }

    fun getHistory(): List<HistoryEntry> {
        val raw = prefsStorage.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<HistoryEntry>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addHistory(entry: HistoryEntry) {
        val updated = (listOf(entry) + getHistory()).take(500)
        prefsStorage.edit().putString(KEY_HISTORY, json.encodeToString(updated)).apply()
    }

    private fun normalizeAddress(net: NetId, address: String): String {
        val a = address.trim()
        return when (net) {
            NetId.ETH, NetId.BSC, NetId.POL -> a.lowercase()
            NetId.BTC, NetId.LTC -> if (Regex("^(bc1|ltc1)", RegexOption.IGNORE_CASE).containsMatchIn(a)) a.lowercase() else a
            NetId.SOL -> a
        }
    }

    fun isKnownAddress(net: NetId, address: String): Boolean {
        val set = prefsStorage.getStringSet(KEY_BOOK, emptySet()) ?: emptySet()
        return set.contains("${net.name}:${normalizeAddress(net, address)}")
    }

    fun rememberAddress(net: NetId, address: String) {
        val existing = prefsStorage.getStringSet(KEY_BOOK, emptySet())?.toMutableSet() ?: mutableSetOf()
        existing.add("${net.name}:${normalizeAddress(net, address)}")
        prefsStorage.edit().putStringSet(KEY_BOOK, existing).apply()
    }

    fun wipe() {
        prefsStorage.edit()
            .remove(KEY_VAULT)
            .remove(KEY_HISTORY)
            .remove(KEY_BOOK)
            .remove(KEY_GUARD_FAILS)
            .remove(KEY_GUARD_UNTIL)
            .apply()
    }
}
