package com.quantbit.valuecore

import com.google.gson.Gson
import java.math.BigInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient

class JsonRpcClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: JsonRpcClient

    @BeforeTest
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = JsonRpcClient(server.url("/").toString(), OkHttpClient(), Gson()) { 1_000L }
    }

    @AfterTest
    fun tearDown() {
        server.close()
    }

    @Test
    fun readsChainIdAndSendsJsonRpc() {
        enqueue("\"0xb626\"")
        assertEquals(46630, client.chainId())

        val request = server.takeRequest()
        val body = request.body?.utf8() ?: ""
        assertTrue(body.contains("\"method\":\"eth_chainId\""))
        assertTrue(body.contains("\"jsonrpc\":\"2.0\""))
    }

    @Test
    fun refreshesAndAgesTheNonceCache() {
        enqueue("\"0x7\"")
        val cached = client.refreshNonce("0x1111111111111111111111111111111111111111")
        assertEquals(BigInteger.valueOf(7), cached.value)
        assertEquals(500L, cached.ageMillis(1_500L))
        assertEquals(cached, client.caches.nonce)
    }

    @Test
    fun parsesFeeHistoryAndBuildsMaxFee() {
        enqueue(
            """{"oldestBlock":"0x10","baseFeePerGas":["0x1","0x2"],"reward":[["0x3"],["0x4"]],"gasUsedRatio":[0.5,0.5]}""",
        )
        val cached = client.refreshFees()
        assertEquals(BigInteger.valueOf(2), cached.value.baseFeePerGas)
        assertEquals(BigInteger.valueOf(3), cached.value.maxPriorityFeePerGas)
        assertEquals(BigInteger.valueOf(7), cached.value.maxFeePerGas)
        assertEquals(BigInteger.valueOf(0x11), cached.value.blockNumber)
    }

    @Test
    fun parsesLogsAndReceipts() {
        enqueue(
            """[{"address":"0x1111111111111111111111111111111111111111","topics":["0xaa"],"data":"0x01","blockNumber":"0x5","transactionHash":"0xbb","logIndex":"0x2"}]""",
        )
        val logs = client.getLogs(
            "0x1111111111111111111111111111111111111111",
            BigInteger.valueOf(1),
            BigInteger.valueOf(5),
        )
        assertEquals(1, logs.size)
        assertEquals(BigInteger.valueOf(5), logs[0].blockNumber)
        assertEquals(2, logs[0].logIndex)

        enqueue(
            """{"transactionHash":"0xbb","blockNumber":"0x5","status":"0x1","gasUsed":"0x5208"}""",
        )
        val receipt = client.transactionReceipt("0xbb")
        assertNotNull(receipt)
        assertEquals(BigInteger.ONE, receipt.status)
        assertEquals(BigInteger.valueOf(21_000), receipt.gasUsed)
    }

    @Test
    fun rpcErrorsAreSurfaced() {
        server.enqueue(
            MockResponse.Builder()
                .body("""{"jsonrpc":"2.0","id":1,"error":{"code":-32000,"message":"boom"}}""")
                .build(),
        )
        val error = assertFailsWith<RpcException> { client.chainId() }
        assertEquals(-32000, error.code)
        assertEquals("boom", error.message)
    }

    private fun enqueue(result: String) {
        server.enqueue(
            MockResponse.Builder()
                .body("""{"jsonrpc":"2.0","id":1,"result":$result}""")
                .build(),
        )
    }
}
