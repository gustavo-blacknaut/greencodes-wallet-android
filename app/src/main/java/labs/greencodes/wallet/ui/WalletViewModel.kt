package labs.greencodes.wallet.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import labs.greencodes.wallet.crypto.Bip39
import labs.greencodes.wallet.crypto.KeyDerivation
import labs.greencodes.wallet.data.VaultStore
import labs.greencodes.wallet.model.Accounts
import labs.greencodes.wallet.model.Asset
import labs.greencodes.wallet.model.FiatCurrency
import labs.greencodes.wallet.model.HistoryEntry
import labs.greencodes.wallet.model.MainTab
import labs.greencodes.wallet.model.NetId
import labs.greencodes.wallet.model.OnboardingStep
import labs.greencodes.wallet.model.Prefs
import labs.greencodes.wallet.model.PriceQuote
import labs.greencodes.wallet.network.WalletRepository
import java.security.SecureRandom
import java.text.NumberFormat
import java.util.Locale

data class WalletUiState(
    val hasVault: Boolean = false,
    val unlocked: Boolean = false,
    val onboardingStep: OnboardingStep = OnboardingStep.WELCOME,
    val pendingMnemonic: String = "",
    val confirmIndices: List<Int> = emptyList(),
    val accounts: Accounts? = null,
    val activeTab: MainTab = MainTab.PORTFOLIO,
    val assets: List<Asset> = Asset.defaultTracked(),
    val balances: Map<String, Double?> = emptyMap(),
    val prices: Map<String, PriceQuote> = emptyMap(),
    val loading: Boolean = false,
    val online: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val prefs: Prefs = Prefs(),
    val history: List<HistoryEntry> = emptyList(),
    val selectedSendAssetId: String = Asset.defaultTracked().first().id,
    val selectedReceiveNet: NetId = NetId.SOL,
    val revealedSeed: String? = null
)

class WalletViewModel(application: Application) : AndroidViewModel(application) {
    private val bip39 = Bip39(application)
    private val store = VaultStore(application)
    private val repo = WalletRepository()
    private val secureRandom = SecureRandom()

    private val _state = MutableStateFlow(
        WalletUiState(
            hasVault = store.hasVault(),
            onboardingStep = if (store.hasVault()) OnboardingStep.UNLOCK else OnboardingStep.WELCOME,
            prefs = store.loadPrefs(),
            history = store.getHistory()
        )
    )
    val state: StateFlow<WalletUiState> = _state.asStateFlow()

    private var refreshSequence = 0

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun clearToast() {
        _state.update { it.copy(toast = null) }
    }

    fun showToast(message: String) {
        _state.update { it.copy(toast = message) }
    }

    fun startCreate() {
        val mnemonic = bip39.generateMnemonic(24)
        _state.update {
            it.copy(
                pendingMnemonic = mnemonic,
                onboardingStep = OnboardingStep.CREATE_SEED,
                error = null
            )
        }
    }

    fun proceedToConfirmSeed() {
        val picked = mutableSetOf<Int>()
        while (picked.size < 3) {
            picked.add(secureRandom.nextInt(24))
        }
        _state.update {
            it.copy(
                confirmIndices = picked.sorted(),
                onboardingStep = OnboardingStep.CONFIRM_SEED,
                error = null
            )
        }
    }

    fun verifyConfirmWords(answers: Map<Int, String>) {
        val words = _state.value.pendingMnemonic.split(" ")
        val valid = _state.value.confirmIndices.all { idx ->
            answers[idx]?.trim()?.lowercase() == words.getOrNull(idx)
        }
        if (!valid) {
            _state.update { it.copy(error = "Alguma palavra não confere. Verifique sua anotação.") }
            return
        }
        _state.update { it.copy(onboardingStep = OnboardingStep.SET_PASSWORD, error = null) }
    }

    fun startImport() {
        _state.update { it.copy(onboardingStep = OnboardingStep.IMPORT_SEED, error = null) }
    }

    fun submitImportMnemonic(raw: String) {
        val normalized = bip39.normalize(raw)
        if (!bip39.isValidMnemonic(normalized)) {
            _state.update { it.copy(error = "Palavras inválidas. Confira a ortografia e a ordem.") }
            return
        }
        _state.update {
            it.copy(
                pendingMnemonic = normalized,
                onboardingStep = OnboardingStep.SET_PASSWORD,
                error = null
            )
        }
    }

    fun backInOnboarding() {
        val step = _state.value.onboardingStep
        val next = when (step) {
            OnboardingStep.CONFIRM_SEED -> OnboardingStep.CREATE_SEED
            OnboardingStep.SET_PASSWORD -> if (_state.value.confirmIndices.isNotEmpty()) OnboardingStep.CONFIRM_SEED else OnboardingStep.IMPORT_SEED
            else -> if (store.hasVault()) OnboardingStep.UNLOCK else OnboardingStep.WELCOME
        }
        _state.update { it.copy(onboardingStep = next, error = null) }
    }

    fun createVaultWithPassword(password: String, confirm: String) {
        if (password.length < 8) {
            _state.update { it.copy(error = "Use pelo menos 8 caracteres.") }
            return
        }
        if (password != confirm) {
            _state.update { it.copy(error = "As senhas não conferem.") }
            return
        }
        val mnemonic = _state.value.pendingMnemonic
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    store.createVault(mnemonic, password)
                    KeyDerivation.deriveAccounts(bip39.toSeed(mnemonic))
                }
            }.onSuccess { accounts ->
                _state.update {
                    it.copy(
                        hasVault = true,
                        unlocked = true,
                        pendingMnemonic = "",
                        confirmIndices = emptyList(),
                        accounts = accounts,
                        activeTab = MainTab.PORTFOLIO,
                        busy = false,
                        error = null
                    )
                }
                refresh(force = true)
            }.onFailure { err ->
                _state.update { it.copy(busy = false, error = err.message ?: "Erro ao criar carteira") }
            }
        }
    }

    fun unlock(password: String) {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    val mnemonic = store.unlock(password)
                    KeyDerivation.deriveAccounts(bip39.toSeed(mnemonic))
                }
            }.onSuccess { accounts ->
                _state.update {
                    it.copy(
                        unlocked = true,
                        accounts = accounts,
                        activeTab = MainTab.PORTFOLIO,
                        busy = false,
                        error = null
                    )
                }
                refresh(force = true)
            }.onFailure { err ->
                _state.update { it.copy(busy = false, error = err.message ?: "Senha incorreta") }
            }
        }
    }

    fun lock() {
        refreshSequence++
        _state.update {
            it.copy(
                unlocked = false,
                accounts = null,
                balances = emptyMap(),
                loading = false,
                revealedSeed = null,
                onboardingStep = OnboardingStep.UNLOCK,
                error = null
            )
        }
    }

    fun selectTab(tab: MainTab) {
        _state.update { it.copy(activeTab = tab, error = null) }
    }

    fun selectSendAsset(assetId: String) {
        _state.update { it.copy(selectedSendAssetId = assetId) }
    }

    fun selectReceiveNet(net: NetId) {
        _state.update { it.copy(selectedReceiveNet = net) }
    }

    fun refresh(force: Boolean = false) {
        val current = _state.value
        val accounts = current.accounts ?: return
        if (current.loading && !force) return
        val seq = ++refreshSequence
        _state.update { it.copy(loading = true) }

        viewModelScope.launch {
            var ok = 0
            val pricesDeferred = async {
                runCatching {
                    repo.getPrices(current.assets.mapNotNull { it.coingeckoId })
                }.onSuccess { ok++ }.getOrNull()
            }
            val balanceDeferreds = current.assets.map { asset ->
                async {
                    val bal = runCatching { repo.getBalance(asset, accounts) }
                        .onSuccess { ok++ }
                        .getOrNull()
                    asset.id to bal
                }
            }

            val nextPrices = pricesDeferred.await()
            val nextBalances = balanceDeferreds.awaitAll().toMap()

            if (seq != refreshSequence || _state.value.accounts !== accounts) return@launch
            _state.update { state ->
                val merged = state.balances.toMutableMap()
                nextBalances.forEach { (id, value) ->
                    if (value != null || !merged.containsKey(id)) {
                        merged[id] = value
                    }
                }
                state.copy(
                    loading = false,
                    online = ok > 0,
                    prices = nextPrices ?: state.prices,
                    balances = merged
                )
            }
        }
    }

    fun toggleHideZero(hide: Boolean) {
        updatePrefs { it.copy(hideZero = hide) }
    }

    fun setCurrency(currency: FiatCurrency) {
        updatePrefs { it.copy(currency = currency) }
    }

    fun toggleShield(on: Boolean) {
        updatePrefs { it.copy(shieldScreen = on) }
        showToast("Preferência salva")
    }

    fun toggleAskOnSend(on: Boolean) {
        updatePrefs { it.copy(askOnSend = on) }
        showToast("Preferência salva")
    }

    private fun updatePrefs(transform: (Prefs) -> Prefs) {
        val next = transform(_state.value.prefs)
        store.savePrefs(next)
        _state.update { it.copy(prefs = next) }
    }

    fun revealSeed(password: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                runCatching { store.unlock(password) }
            }
            result.onSuccess { mnemonic ->
                _state.update { it.copy(revealedSeed = mnemonic) }
                onDone(null)
            }.onFailure { err ->
                onDone(err.message ?: "Senha incorreta")
            }
        }
    }

    fun hideSeed() {
        _state.update { it.copy(revealedSeed = null) }
    }

    fun exportBackupJson(): String = store.exportBackupJson()

    fun isValidAddress(net: NetId, address: String): Boolean = KeyDerivation.isValidAddress(net, address)

    fun isSameAddress(net: NetId, address: String): Boolean {
        val own = _state.value.accounts?.addressFor(net) ?: return false
        return KeyDerivation.sameAddress(net, address, own)
    }

    fun isKnownAddress(net: NetId, address: String): Boolean = store.isKnownAddress(net, address)

    fun wipeWallet() {
        refreshSequence++
        store.wipe()
        _state.update {
            WalletUiState(
                hasVault = false,
                unlocked = false,
                onboardingStep = OnboardingStep.WELCOME,
                prefs = it.prefs
            )
        }
    }

    fun formatFiat(value: Double): String {
        val code = _state.value.prefs.currency.code.uppercase(Locale.US)
        val formatter = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        formatter.currency = java.util.Currency.getInstance(code)
        return formatter.format(value)
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (x in 0 until matrix.width) {
            for (y in 0 until matrix.height) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        return bmp
    }
}
