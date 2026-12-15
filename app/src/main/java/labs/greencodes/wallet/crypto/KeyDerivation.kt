package labs.greencodes.wallet.crypto

import labs.greencodes.wallet.model.Accounts
import labs.greencodes.wallet.model.NetId
import org.bouncycastle.asn1.sec.SECNamedCurves
import org.bouncycastle.crypto.digests.RIPEMD160Digest
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.jcajce.provider.digest.Keccak
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object KeyDerivation {
    private val secp256k1 = SECNamedCurves.getByName("secp256k1")
    private val curveN = secp256k1.n
    private const val BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private const val BECH32_CHARSET = "qpzry9x8gf2tvdw0s3jn54khce6mua7l"

    fun deriveAccounts(seed: ByteArray): Accounts {
        val solSeed = slip10Ed25519(seed, intArrayOf(44, 501, 0, 0))
        val solPub = Ed25519PrivateKeyParameters(solSeed, 0).generatePublicKey().encoded
        val solAddress = encodeBase58(solPub)

        val evmKey = deriveSecp256k1(seed, intArrayOf(44 or HARDENED, 60 or HARDENED, 0 or HARDENED, 0, 0))
        val evmAddress = evmAddressFromPrivKey(evmKey)

        val btcKey = deriveSecp256k1(seed, intArrayOf(84 or HARDENED, 0 or HARDENED, 0 or HARDENED, 0, 0))
        val btcAddress = segwitAddress("bc", compressedPubKey(btcKey))

        val ltcKey = deriveSecp256k1(seed, intArrayOf(84 or HARDENED, 2 or HARDENED, 0 or HARDENED, 0, 0))
        val ltcAddress = segwitAddress("ltc", compressedPubKey(ltcKey))

        return Accounts(
            btcAddress = btcAddress,
            ltcAddress = ltcAddress,
            solAddress = solAddress,
            evmAddress = evmAddress
        )
    }

    fun isValidAddress(net: NetId, address: String): Boolean {
        val a = address.trim()
        return when (net) {
            NetId.BTC -> isValidBech32(a, "bc") || isValidBase58Check(a, setOf(0x00, 0x05))
            NetId.LTC -> isValidBech32(a, "ltc") || isValidBase58Check(a, setOf(0x30, 0x32, 0x05))
            NetId.SOL -> {
                if (!Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$").matches(a)) return false
                try {
                    decodeBase58(a).size == 32
                } catch (_: Exception) {
                    false
                }
            }
            NetId.ETH, NetId.BSC, NetId.POL -> Regex("^0x[0-9a-fA-F]{40}$").matches(a)
        }
    }

    fun sameAddress(net: NetId, a: String, b: String): Boolean {
        val x = a.trim()
        val y = b.trim()
        if (x.isEmpty() || y.isEmpty()) return false
        return when (net) {
            NetId.ETH, NetId.BSC, NetId.POL -> x.equals(y, ignoreCase = true)
            NetId.BTC, NetId.LTC -> {
                val bech32 = Regex("^(bc1|ltc1)", RegexOption.IGNORE_CASE)
                if (bech32.containsMatchIn(x) && bech32.containsMatchIn(y)) x.equals(y, ignoreCase = true) else x == y
            }
            NetId.SOL -> x == y
        }
    }

    private const val HARDENED = 0x80000000.toInt()

    private fun hmacSha512(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA512")
        mac.init(SecretKeySpec(key, "HmacSHA512"))
        return mac.doFinal(data)
    }

    private fun slip10Ed25519(seed: ByteArray, hardenedIndices: IntArray): ByteArray {
        var digest = hmacSha512("ed25519 seed".toByteArray(Charsets.UTF_8), seed)
        var key = digest.copyOfRange(0, 32)
        var chain = digest.copyOfRange(32, 64)
        for (index in hardenedIndices) {
            val buf = ByteBuffer.allocate(37)
            buf.put(0.toByte())
            buf.put(key)
            buf.putInt(index or HARDENED)
            digest = hmacSha512(chain, buf.array())
            key = digest.copyOfRange(0, 32)
            chain = digest.copyOfRange(32, 64)
        }
        return key
    }

    private fun deriveSecp256k1(seed: ByteArray, path: IntArray): BigInteger {
        var digest = hmacSha512("Bitcoin seed".toByteArray(Charsets.UTF_8), seed)
        var priv = BigInteger(1, digest.copyOfRange(0, 32))
        var chain = digest.copyOfRange(32, 64)
        for (child in path) {
            val data = if ((child and HARDENED) != 0) {
                val pBytes = priv.toByteArray32()
                ByteBuffer.allocate(37).put(0.toByte()).put(pBytes).putInt(child).array()
            } else {
                val pub = compressedPubKey(priv)
                ByteBuffer.allocate(37).put(pub).putInt(child).array()
            }
            digest = hmacSha512(chain, data)
            val il = BigInteger(1, digest.copyOfRange(0, 32))
            priv = il.add(priv).mod(curveN)
            chain = digest.copyOfRange(32, 64)
        }
        return priv
    }

    private fun compressedPubKey(priv: BigInteger): ByteArray =
        secp256k1.g.multiply(priv).normalize().getEncoded(true)

    private fun uncompressedPubKey(priv: BigInteger): ByteArray =
        secp256k1.g.multiply(priv).normalize().getEncoded(false)

    private fun evmAddressFromPrivKey(priv: BigInteger): String {
        val pub = uncompressedPubKey(priv)
        val keccak = Keccak.Digest256()
        keccak.update(pub, 1, 64)
        val hash = keccak.digest()
        val addrBytes = hash.copyOfRange(12, 32)
        val hex = addrBytes.joinToString("") { "%02x".format(it) }
        val checksumDigest = Keccak.Digest256().digest(hex.toByteArray(Charsets.US_ASCII))
        val checksumHex = checksumDigest.joinToString("") { "%02x".format(it) }
        val sb = StringBuilder("0x")
        for (i in hex.indices) {
            val ch = hex[i]
            val upper = checksumHex[i].digitToInt(16) >= 8
            sb.append(if (upper) ch.uppercaseChar() else ch)
        }
        return sb.toString()
    }

    private fun hash160(data: ByteArray): ByteArray {
        val sha = MessageDigest.getInstance("SHA-256").digest(data)
        val ripemd = RIPEMD160Digest()
        ripemd.update(sha, 0, sha.size)
        val out = ByteArray(20)
        ripemd.doFinal(out, 0)
        return out
    }

    private fun segwitAddress(hrp: String, compressedPub: ByteArray): String {
        val program = hash160(compressedPub)
        val words = intArrayOf(0) + convertBits(program, 8, 5, true)
        return encodeBech32(hrp, words)
    }

    private fun convertBits(data: ByteArray, fromBits: Int, toBits: Int, pad: Boolean): IntArray {
        var acc = 0
        var bits = 0
        val out = ArrayList<Int>()
        val maxv = (1 shl toBits) - 1
        for (b in data) {
            val value = b.toInt() and 0xFF
            acc = (acc shl fromBits) or value
            bits += fromBits
            while (bits >= toBits) {
                bits -= toBits
                out.add((acc ushr bits) and maxv)
            }
        }
        if (pad && bits > 0) {
            out.add((acc shl (toBits - bits)) and maxv)
        }
        return out.toIntArray()
    }

    private fun bech32Polymod(values: IntArray): Int {
        val gen = intArrayOf(0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3)
        var chk = 1
        for (v in values) {
            val b = chk ushr 25
            chk = ((chk and 0x1ffffff) shl 5) xor v
            for (i in 0 until 5) {
                if (((b ushr i) and 1) != 0) chk = chk xor gen[i]
            }
        }
        return chk
    }

    private fun bech32HrpExpand(hrp: String): IntArray {
        val res = IntArray(hrp.length * 2 + 1)
        for (i in hrp.indices) res[i] = hrp[i].code ushr 5
        res[hrp.length] = 0
        for (i in hrp.indices) res[hrp.length + 1 + i] = hrp[i].code and 31
        return res
    }

    private fun encodeBech32(hrp: String, data: IntArray): String {
        val combined = bech32HrpExpand(hrp) + data + IntArray(6)
        val mod = bech32Polymod(combined) xor 1
        val checksum = IntArray(6) { (mod ushr (5 * (5 - it))) and 31 }
        val sb = StringBuilder(hrp).append('1')
        for (v in data + checksum) sb.append(BECH32_CHARSET[v])
        return sb.toString()
    }

    private fun isValidBech32(address: String, expectedHrp: String): Boolean {
        val lower = address.lowercase()
        val upper = address.uppercase()
        if (address != lower && address != upper) return false
        val pos = lower.lastIndexOf('1')
        if (pos < 1 || pos + 7 > lower.length || lower.length > 90) return false
        val hrp = lower.substring(0, pos)
        if (hrp != expectedHrp) return false
        val dataPart = lower.substring(pos + 1)
        val values = IntArray(dataPart.length)
        for (i in dataPart.indices) {
            val idx = BECH32_CHARSET.indexOf(dataPart[i])
            if (idx < 0) return false
            values[i] = idx
        }
        return bech32Polymod(bech32HrpExpand(hrp) + values) == 1
    }

    private fun encodeBase58(input: ByteArray): String {
        if (input.isEmpty()) return ""
        var zeros = 0
        while (zeros < input.size && input[zeros].toInt() == 0) zeros++
        val copy = input.copyOf()
        val out = ByteArrayOutputStream()
        var start = zeros
        while (start < copy.size) {
            var rem = 0
            for (i in start until copy.size) {
                val digit = copy[i].toInt() and 0xFF
                val temp = rem * 256 + digit
                copy[i] = (temp / 58).toByte()
                rem = temp % 58
            }
            out.write(BASE58_ALPHABET[rem].code)
            while (start < copy.size && copy[start].toInt() == 0) start++
        }
        val bytes = out.toByteArray().reversedArray()
        return "1".repeat(zeros) + String(bytes, Charsets.US_ASCII)
    }

    private fun decodeBase58(input: String): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        val input58 = ByteArray(input.length)
        for (i in input.indices) {
            val idx = BASE58_ALPHABET.indexOf(input[i])
            require(idx >= 0)
            input58[i] = idx.toByte()
        }
        var zeros = 0
        while (zeros < input58.size && input58[zeros].toInt() == 0) zeros++
        val decoded = ByteArray(input.length)
        var outStart = decoded.size
        var start = zeros
        while (start < input58.size) {
            var rem = 0
            for (i in start until input58.size) {
                val temp = rem * 58 + (input58[i].toInt() and 0xFF)
                input58[i] = (temp / 256).toByte()
                rem = temp % 256
            }
            decoded[--outStart] = rem.toByte()
            while (start < input58.size && input58[start].toInt() == 0) start++
        }
        while (outStart < decoded.size && decoded[outStart].toInt() == 0) outStart++
        return ByteArray(zeros) + decoded.copyOfRange(outStart, decoded.size)
    }

    private fun isValidBase58Check(address: String, versions: Set<Int>): Boolean {
        return try {
            val raw = decodeBase58(address)
            if (raw.size != 25) return false
            if (!versions.contains(raw[0].toInt() and 0xFF)) return false
            val sha = MessageDigest.getInstance("SHA-256")
            val check = sha.digest(sha.digest(raw.copyOfRange(0, 21)))
            check.copyOfRange(0, 4).contentEquals(raw.copyOfRange(21, 25))
        } catch (_: Exception) {
            false
        }
    }

    private fun BigInteger.toByteArray32(): ByteArray {
        val raw = toByteArray()
        return when {
            raw.size == 32 -> raw
            raw.size > 32 -> raw.copyOfRange(raw.size - 32, raw.size)
            else -> ByteArray(32 - raw.size) + raw
        }
    }
}
