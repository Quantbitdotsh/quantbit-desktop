package com.quantbit.valuecore

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.math.BigInteger
import java.util.concurrent.atomic.AtomicLong

class RpcException(val code: Int, message: String) : Exception(message)

data class RpcLog(
    val address: String,
    val topics: List<String>,
    val data: String,
    val blockNumber: BigInteger,
    val transactionHash: String,
    val logIndex: Int,
)

data class RpcReceipt(
    val transactionHash: String,
    val blockNumber: BigInteger,
    val status: BigInteger,
    val gasUsed: BigInteger,
)

data class FeeSnapshot(
    val maxPriorityFeePerGas: BigInteger,
    val maxFeePerGas: BigInteger,
    val baseFeePerGas: BigInteger,
    val blockNumber: BigInteger,
)

data class BlockReference(
    val number: BigInteger,
    val hash: String,
    val timestamp: BigInteger,
)

data class Cached<T>(val value: T, val fetchedAtMillis: Long) {
    fun ageMillis(now: Long = System.currentTimeMillis()): Long = (now - fetchedAtMillis).coerceAtLeast(0)
}

class ValueCaches {
    @Volatile var nonce: Cached<BigInteger>? = null
    @Volatile var fees: Cached<FeeSnapshot>? = null
    @Volatile var block: Cached<BlockReference>? = null
}

class JsonRpcClient(
    private val url: String,
    private val http: OkHttpClient = OkHttpClient(),
    private val gson: Gson = Gson(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val ids = AtomicLong(1)
    val caches = ValueCaches()

    fun chainId(): Long = parseQuantity(rpc("eth_chainId", emptyList()).asString).toLong()

    fun blockNumber(): BigInteger = parseQuantity(rpc("eth_blockNumber", emptyList()).asString)

    fun transactionCount(address: String, block: String = "latest"): BigInteger =
        parseQuantity(rpc("eth_getTransactionCount", listOf(address, block)).asString)

    fun call(to: String, data: String, block: String = "latest"): String =
        rpc("eth_call", listOf(mapOf("to" to to, "data" to data), block)).asString

    fun storageAt(address: String, slot: String, block: String = "latest"): String =
        rpc("eth_getStorageAt", listOf(address, slot, block)).asString

    fun estimateGas(
        from: String,
        to: String?,
        data: String,
        value: BigInteger = BigInteger.ZERO,
    ): BigInteger {
        val transaction = mutableMapOf<String, String>("from" to from, "data" to data)
        if (to != null) transaction["to"] = to
        if (value.signum() > 0) transaction["value"] = quantity(value)
        return parseQuantity(rpc("eth_estimateGas", listOf(transaction)).asString)
    }

    fun feeHistory(): FeeSnapshot {
        val result = rpc("eth_feeHistory", listOf("0x5", "latest", listOf(50))).asJsonObject
        val baseFees = result.getAsJsonArray("baseFeePerGas").map { parseQuantity(it.asString) }
        val rewards = result.getAsJsonArray("reward")?.mapNotNull { block ->
            block.asJsonArray.firstOrNull()?.asString?.let(::parseQuantity)
        }.orEmpty()
        val baseFee = baseFees.lastOrNull() ?: BigInteger.ZERO
        val priority = rewards.sorted().getOrNull((rewards.size - 1) / 2) ?: BigInteger.valueOf(1_000_000_000)
        val oldest = result.get("oldestBlock")?.asString?.let(::parseQuantity) ?: BigInteger.ZERO
        val block = if (baseFees.isEmpty()) oldest else oldest.add(BigInteger.valueOf(baseFees.size.toLong() - 1))
        return FeeSnapshot(
            maxPriorityFeePerGas = priority,
            maxFeePerGas = baseFee.multiply(BigInteger.TWO).add(priority),
            baseFeePerGas = baseFee,
            blockNumber = block,
        )
    }

    fun blockByNumber(number: String = "latest"): BlockReference {
        val result = rpc("eth_getBlockByNumber", listOf(number, false)).asJsonObject
        return BlockReference(
            number = parseQuantity(result.get("number").asString),
            hash = result.get("hash").asString,
            timestamp = parseQuantity(result.get("timestamp").asString),
        )
    }

    fun getLogs(address: String, fromBlock: BigInteger, toBlock: BigInteger): List<RpcLog> {
        val result = rpc(
            "eth_getLogs",
            listOf(
                mapOf(
                    "address" to address,
                    "fromBlock" to quantity(fromBlock),
                    "toBlock" to quantity(toBlock),
                ),
            ),
        ).asJsonArray
        return result.map { element ->
            val log = element.asJsonObject
            RpcLog(
                address = log.get("address").asString,
                topics = log.getAsJsonArray("topics").map { it.asString },
                data = log.get("data").asString,
                blockNumber = parseQuantity(log.get("blockNumber").asString),
                transactionHash = log.get("transactionHash").asString,
                logIndex = parseQuantity(log.get("logIndex").asString).toInt(),
            )
        }
    }

    fun sendRawTransaction(raw: String): String =
        rpc("eth_sendRawTransaction", listOf(raw)).asString

    fun transactionReceipt(hash: String): RpcReceipt? {
        val result = rpc("eth_getTransactionReceipt", listOf(hash))
        if (result.isJsonNull) return null
        val receipt = result.asJsonObject
        return RpcReceipt(
            transactionHash = receipt.get("transactionHash").asString,
            blockNumber = parseQuantity(receipt.get("blockNumber").asString),
            status = parseQuantity(receipt.get("status").asString),
            gasUsed = parseQuantity(receipt.get("gasUsed").asString),
        )
    }

    fun refreshNonce(address: String): Cached<BigInteger> {
        val value = transactionCount(address)
        return Cached(value, clock()).also { caches.nonce = it }
    }

    fun refreshFees(): Cached<FeeSnapshot> {
        val value = feeHistory()
        return Cached(value, clock()).also { caches.fees = it }
    }

    fun refreshBlock(): Cached<BlockReference> {
        val value = blockByNumber()
        return Cached(value, clock()).also { caches.block = it }
    }

    private fun rpc(method: String, params: List<Any?>): JsonElement {
        val payload = JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            addProperty("id", ids.getAndIncrement())
            addProperty("method", method)
            add("params", gson.toJsonTree(params))
        }
        val request = Request.Builder()
            .url(url)
            .post(gson.toJson(payload).toRequestBody(JSON))
            .build()
        http.newCall(request).execute().use { response ->
            val text = response.body.string()
            val json = JsonParser.parseString(text).asJsonObject
            val error = json.get("error")
            if (error != null && error.isJsonObject) {
                val objectError = error.asJsonObject
                throw RpcException(
                    objectError.get("code")?.asInt ?: -1,
                    objectError.get("message")?.asString ?: "RPC error",
                )
            }
            return json.get("result") ?: throw RpcException(-1, "Missing RPC result")
        }
    }

    private fun quantity(value: BigInteger): String = "0x${value.toString(16)}"

    private fun parseQuantity(value: String): BigInteger =
        if (value.startsWith("0x")) BigInteger(value.substring(2).ifEmpty { "0" }, 16)
        else BigInteger(value)

    private companion object {
        val JSON = "application/json".toMediaType()
    }
}
