package labs.greencodes.wallet.model

import kotlinx.serialization.Serializable

enum class NetKind {
    UTXO,
    SOL,
    EVM
}

@Serializable
enum class NetId(
    val displayName: String,
    val kind: NetKind,
    val symbol: String,
    val coinName: String,
    val decimals: Int,
    val coingeckoId: String?,
    val rpcOrApi: String,
    val explorerAddressPrefix: String,
    val explorerTxPrefix: String
) {
    BTC(
        displayName = "Bitcoin",
        kind = NetKind.UTXO,
        symbol = "BTC",
        coinName = "Bitcoin",
        decimals = 8,
        coingeckoId = "bitcoin",
        rpcOrApi = "https://mempool.space/api",
        explorerAddressPrefix = "https://mempool.space/address/",
        explorerTxPrefix = "https://mempool.space/tx/"
    ),
    LTC(
        displayName = "Litecoin",
        kind = NetKind.UTXO,
        symbol = "LTC",
        coinName = "Litecoin",
        decimals = 8,
        coingeckoId = "litecoin",
        rpcOrApi = "https://litecoinspace.org/api",
        explorerAddressPrefix = "https://litecoinspace.org/address/",
        explorerTxPrefix = "https://litecoinspace.org/tx/"
    ),
    SOL(
        displayName = "Solana",
        kind = NetKind.SOL,
        symbol = "SOL",
        coinName = "Solana",
        decimals = 9,
        coingeckoId = "solana",
        rpcOrApi = "https://api.mainnet-beta.solana.com",
        explorerAddressPrefix = "https://solscan.io/account/",
        explorerTxPrefix = "https://solscan.io/tx/"
    ),
    ETH(
        displayName = "Ethereum",
        kind = NetKind.EVM,
        symbol = "ETH",
        coinName = "Ether",
        decimals = 18,
        coingeckoId = "ethereum",
        rpcOrApi = "https://ethereum-rpc.publicnode.com",
        explorerAddressPrefix = "https://etherscan.io/address/",
        explorerTxPrefix = "https://etherscan.io/tx/"
    ),
    BSC(
        displayName = "BNB Chain",
        kind = NetKind.EVM,
        symbol = "BNB",
        coinName = "BNB",
        decimals = 18,
        coingeckoId = "binancecoin",
        rpcOrApi = "https://bsc-rpc.publicnode.com",
        explorerAddressPrefix = "https://bscscan.com/address/",
        explorerTxPrefix = "https://bscscan.com/tx/"
    ),
    POL(
        displayName = "Polygon",
        kind = NetKind.EVM,
        symbol = "POL",
        coinName = "Polygon",
        decimals = 18,
        coingeckoId = "polygon-ecosystem-token",
        rpcOrApi = "https://polygon-bor-rpc.publicnode.com",
        explorerAddressPrefix = "https://polygonscan.com/address/",
        explorerTxPrefix = "https://polygonscan.com/tx/"
    );

    fun addressUrl(address: String): String = "$explorerAddressPrefix$address"
    fun txUrl(hash: String): String = "$explorerTxPrefix$hash"
}

@Serializable
enum class FiatCurrency(val code: String) {
    BRL("brl"),
    USD("usd")
}

data class Asset(
    val id: String,
    val net: NetId,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val coingeckoId: String?,
    val native: Boolean,
    val contractAddress: String? = null
) {
    companion object {
        fun native(net: NetId): Asset = Asset(
            id = "${net.name.lowercase()}:native",
            net = net,
            symbol = net.symbol,
            name = net.coinName,
            decimals = net.decimals,
            coingeckoId = net.coingeckoId,
            native = true
        )

        fun defaultTracked(): List<Asset> = listOf(
            native(NetId.SOL),
            Asset(
                id = "sol:Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB",
                net = NetId.SOL,
                symbol = "USDT",
                name = "Tether",
                decimals = 6,
                coingeckoId = "tether",
                native = false,
                contractAddress = "Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB"
            ),
            Asset(
                id = "sol:EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
                net = NetId.SOL,
                symbol = "USDC",
                name = "USDC",
                decimals = 6,
                coingeckoId = "usd-coin",
                native = false,
                contractAddress = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
            ),
            native(NetId.ETH),
            Asset(
                id = "eth:0xdAC17F958D2ee523a2206206994597C13D831ec7",
                net = NetId.ETH,
                symbol = "USDT",
                name = "Tether",
                decimals = 6,
                coingeckoId = "tether",
                native = false,
                contractAddress = "0xdAC17F958D2ee523a2206206994597C13D831ec7"
            ),
            Asset(
                id = "eth:0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48",
                net = NetId.ETH,
                symbol = "USDC",
                name = "USDC",
                decimals = 6,
                coingeckoId = "usd-coin",
                native = false,
                contractAddress = "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48"
            ),
            native(NetId.BTC),
            native(NetId.LTC),
            native(NetId.BSC),
            native(NetId.POL)
        )
    }
}

data class Accounts(
    val btcAddress: String,
    val ltcAddress: String,
    val solAddress: String,
    val evmAddress: String
) {
    fun addressFor(net: NetId): String = when (net) {
        NetId.BTC -> btcAddress
        NetId.LTC -> ltcAddress
        NetId.SOL -> solAddress
        NetId.ETH, NetId.BSC, NetId.POL -> evmAddress
    }
}

data class PriceQuote(
    val brl: Double? = null,
    val brlChange24h: Double? = null,
    val usd: Double? = null,
    val usdChange24h: Double? = null
) {
    fun price(cur: FiatCurrency): Double? = when (cur) {
        FiatCurrency.BRL -> brl
        FiatCurrency.USD -> usd
    }

    fun change24h(cur: FiatCurrency): Double? = when (cur) {
        FiatCurrency.BRL -> brlChange24h
        FiatCurrency.USD -> usdChange24h
    }
}

@Serializable
data class VaultPayload(
    val salt: String,
    val iv: String,
    val ct: String
)

@Serializable
data class BackupPayload(
    val app: String = "cofre",
    val version: Int = 1,
    val salt: String,
    val iv: String,
    val ct: String
)

@Serializable
data class Prefs(
    val currency: FiatCurrency = FiatCurrency.BRL,
    val hideZero: Boolean = false,
    val askOnSend: Boolean = true,
    val shieldScreen: Boolean = false,
    val lockMinutes: Int = 15
)

@Serializable
data class HistoryEntry(
    val net: NetId,
    val symbol: String,
    val amount: Double,
    val to: String,
    val hash: String,
    val fee: Double? = null,
    val feeSymbol: String,
    val timestamp: Long
)

enum class OnboardingStep {
    WELCOME,
    CREATE_SEED,
    CONFIRM_SEED,
    IMPORT_SEED,
    SET_PASSWORD,
    UNLOCK
}

enum class MainTab {
    PORTFOLIO,
    SEND,
    RECEIVE,
    HISTORY,
    SETTINGS
}
