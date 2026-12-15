package labs.greencodes.wallet.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import labs.greencodes.wallet.model.Accounts
import labs.greencodes.wallet.model.Asset
import labs.greencodes.wallet.model.NetId
import labs.greencodes.wallet.model.NetKind
import labs.greencodes.wallet.model.PriceQuote
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.util.concurrent.TimeUnit

class WalletRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun getPrices(coingeckoIds: List<String>): Map<String, PriceQuote> = withContext(Dispatchers.IO) {
        val unique = coingeckoIds.distinct().filter { it.isNotBlank() }
        if (unique.isEmpty()) return@withContext emptyMap()
        val url = "https://api.coingecko.com/api/v3/simple/price?ids=${unique.joinToString(",")}&vs_currencies=brl,usd&include_24hr_change=true"
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Serviço de cotações indisponível (${res.code})")
            val root = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
            root.mapValues { (_, element) ->
                val obj = element.jsonObject
                PriceQuote(
                    brl = obj["brl"]?.jsonPrimitive?.doubleOrNull,
                    brlChange24h = obj["brl_24h_change"]?.jsonPrimitive?.doubleOrNull,
                    usd = obj["usd"]?.jsonPrimitive?.doubleOrNull,
                    usdChange24h = obj["usd_24h_change"]?.jsonPrimitive?.doubleOrNull
                )
            }
        }
    }

    suspend fun getBalance(asset: Asset, accounts: Accounts): Double = withContext(Dispatchers.IO) {
        when (asset.net.kind) {
            NetKind.UTXO -> fetchUtxoBalance(asset.net, accounts.addressFor(asset.net))
            NetKind.SOL -> {
                if (asset.native) fetchSolBalance(accounts.solAddress)
                else fetchSplTokenBalance(accounts.solAddress, asset.contractAddress!!)
            }
            NetKind.EVM -> {
                if (asset.native) fetchEvmNativeBalance(asset.net, accounts.evmAddress)
                else fetchErc20Balance(asset.net, accounts.evmAddress, asset.contractAddress!!, asset.decimals)
            }
        }
    }

    private fun fetchUtxoBalance(net: NetId, address: String): Double {
        val req = Request.Builder().url("${net.rpcOrApi}/address/$address").get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("Erro UTXO ${res.code}")
            val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
            val chain = obj["chain_stats"]!!.jsonObject
            val mempool = obj["mempool_stats"]!!.jsonObject
            val funded = (chain["funded_txo_sum"]?.jsonPrimitive?.longOrNull ?: 0L) +
                (mempool["funded_txo_sum"]?.jsonPrimitive?.longOrNull ?: 0L)
            val spent = (chain["spent_txo_sum"]?.jsonPrimitive?.longOrNull ?: 0L) +
                (mempool["spent_txo_sum"]?.jsonPrimitive?.longOrNull ?: 0L)
            return (funded - spent) / 100_000_000.0
        }
    }

    private fun jsonRpc(url: String, method: String, params: kotlinx.serialization.json.JsonArray): JsonObject {
        val payload = buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }.toString()
        val req = Request.Builder().url(url).post(payload.toRequestBody(jsonMedia)).build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("RPC indisponível (${res.code})")
            return json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
        }
    }

    private fun fetchSolBalance(address: String): Double {
        val res = jsonRpc(NetId.SOL.rpcOrApi, "getBalance", buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive(address)) })
        val lamports = res["result"]?.jsonObject?.get("value")?.jsonPrimitive?.longOrNull ?: 0L
        return lamports / 1_000_000_000.0
    }

    private fun fetchSplTokenBalance(owner: String, mint: String): Double {
        val params = buildJsonArray {
            add(kotlinx.serialization.json.JsonPrimitive(owner))
            add(buildJsonObject { put("mint", mint) })
            add(buildJsonObject { put("encoding", "jsonParsed") })
        }
        val res = jsonRpc(NetId.SOL.rpcOrApi, "getTokenAccountsByOwner", params)
        val accounts = res["result"]?.jsonObject?.get("value")?.jsonArray ?: return 0.0
        var total = 0.0
        for (item in accounts) {
            val amount = item.jsonObject["account"]
                ?.jsonObject?.get("data")
                ?.jsonObject?.get("parsed")
                ?.jsonObject?.get("info")
                ?.jsonObject?.get("tokenAmount")
                ?.jsonObject?.get("uiAmount")
                ?.jsonPrimitive?.doubleOrNull ?: 0.0
            total += amount
        }
        return total
    }

    private fun fetchEvmNativeBalance(net: NetId, address: String): Double {
        val params = buildJsonArray {
            add(kotlinx.serialization.json.JsonPrimitive(address))
            add(kotlinx.serialization.json.JsonPrimitive("latest"))
        }
        val res = jsonRpc(net.rpcOrApi, "eth_getBalance", params)
        val hex = res["result"]?.jsonPrimitive?.content ?: "0x0"
        return hexToTokenAmount(hex, 18)
    }

    private fun fetchErc20Balance(net: NetId, owner: String, contract: String, decimals: Int): Double {
        val paddedOwner = owner.removePrefix("0x").lowercase().padStart(64, '0')
        val callData = "0x70a08231$paddedOwner"
        val params = buildJsonArray {
            add(buildJsonObject {
                put("to", contract)
                put("data", callData)
            })
            add(kotlinx.serialization.json.JsonPrimitive("latest"))
        }
        val res = jsonRpc(net.rpcOrApi, "eth_call", params)
        val hex = res["result"]?.jsonPrimitive?.content ?: "0x0"
        return hexToTokenAmount(hex, decimals)
    }

    private fun hexToTokenAmount(hex: String, decimals: Int): Double {
        val clean = hex.removePrefix("0x").ifBlank { "0" }
        val raw = BigInteger(clean, 16)
        if (raw == BigInteger.ZERO) return 0.0
        val divisor = BigDecimal.TEN.pow(decimals)
        return BigDecimal(raw).divide(divisor, MathContext.DECIMAL64).toDouble()
    }
}
