package com.quantbit.valuecore

import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Assume.assumeTrue

class AnvilIntegrationTest {
    private val rpcUrl = System.getenv("ANVIL_RPC")
    private val factory = System.getenv("ANVIL_FACTORY")
    private val token = System.getenv("ANVIL_TOKEN")
    private val recipient = System.getenv("ANVIL_RECIPIENT")
    private val ownerKey = System.getenv("ANVIL_OWNER_PK")
    private val enabled = listOf(rpcUrl, factory, token, recipient, ownerKey).all { !it.isNullOrBlank() }

    @Test
    fun createDepositTransferAndWithdraw() {
        assumeTrue("ANVIL_* variables are not set", enabled)
        val privateKey = Hex.decode(ownerKey!!)
        val owner = Secp256k1.address(privateKey)
        val rpc = JsonRpcClient(rpcUrl!!, clock = { System.currentTimeMillis() })
        assertEquals(46630L, rpc.chainId())

        val seed = ByteArray(32) { index -> (index * 11 + 3).toByte() }
        val head = OtpChain.head(seed)
        send(rpc, privateKey, factory!!, call("createSafe(bytes32)", Abi.bytes32(head)))
        val safe = readAddress(rpc, factory, call("getSafe(address)", Abi.address(owner)))
        assertNotEquals("0x0000000000000000000000000000000000000000", safe)

        val approve = call("approve(address,uint256)", Abi.address(safe), Abi.uint256(BigInteger.valueOf(1_000_000)))
        send(rpc, privateKey, token!!, approve)

        val deposit = call(
            "deposit(address,uint256,bytes32)",
            Abi.address(token),
            Abi.uint256(BigInteger.valueOf(1_000_000)),
            Abi.bytes32(OtpChain.proof(seed, 99)),
        )
        commitAndReveal(rpc, privateKey, safe, CommitHashes.deposit(OtpChain.proof(seed, 99), token, BigInteger.valueOf(1_000_000)), deposit)
        assertEquals(BigInteger.valueOf(1_000_000), readUint(rpc, safe, call("getReceiptBalance(address)", Abi.address(token))))

        val transfer = call(
            "finalizeTransfer(address,address,uint256,bytes32,uint256)",
            Abi.address(token),
            Abi.address(recipient!!),
            Abi.uint256(BigInteger.valueOf(500_000)),
            Abi.bytes32(OtpChain.proof(seed, 98)),
            Abi.uint256(BigInteger.valueOf(99)),
        )
        commitAndReveal(
            rpc,
            privateKey,
            safe,
            CommitHashes.transfer(
                OtpChain.proof(seed, 98),
                BigInteger.valueOf(99),
                token,
                recipient,
                BigInteger.valueOf(500_000),
            ),
            transfer,
        )
        assertEquals(BigInteger.valueOf(500_000), readUint(rpc, token, call("balanceOf(address)", Abi.address(recipient))))

        val withdraw = call(
            "withdraw(address,uint256,bytes32)",
            Abi.address(token),
            Abi.uint256(BigInteger.valueOf(500_000)),
            Abi.bytes32(OtpChain.proof(seed, 97)),
        )
        commitAndReveal(
            rpc,
            privateKey,
            safe,
            CommitHashes.withdraw(OtpChain.proof(seed, 97), token, BigInteger.valueOf(500_000)),
            withdraw,
        )
        assertEquals(BigInteger.ZERO, readUint(rpc, safe, call("getReceiptBalance(address)", Abi.address(token))))
        assertEquals(BigInteger.valueOf(1_500_000), readUint(rpc, token, call("balanceOf(address)", Abi.address(owner))))
    }

    private fun commitAndReveal(
        rpc: JsonRpcClient,
        privateKey: ByteArray,
        safe: String,
        actionHash: ByteArray,
        revealData: String,
    ) {
        val commitTx = send(rpc, privateKey, safe, call("commitAction(bytes32)", Abi.bytes32(actionHash)))
        val commitBlock = rpc.blockByNumber("0x${commitTx.blockNumber.toString(16)}")
        while (true) {
            val latest = rpc.blockByNumber()
            if (latest.timestamp > commitBlock.timestamp) break
            Thread.sleep(500)
        }
        send(rpc, privateKey, safe, revealData)
    }

    private fun send(rpc: JsonRpcClient, privateKey: ByteArray, to: String, data: String): RpcReceipt {
        val owner = Secp256k1.address(privateKey)
        val fees = rpc.refreshFees().value
        val transaction = TransactionRequest(
            chainId = 46630,
            nonce = rpc.transactionCount(owner),
            maxPriorityFeePerGas = fees.maxPriorityFeePerGas,
            maxFeePerGas = fees.maxFeePerGas,
            gasLimit = BigInteger.valueOf(3_000_000),
            to = to,
            value = BigInteger.ZERO,
            data = Hex.decode(data),
        )
        val signed = Eip1559.sign(transaction, privateKey)
        val hash = rpc.sendRawTransaction(Hex.encode0x(signed.raw))
        val deadline = System.currentTimeMillis() + 120_000
        while (System.currentTimeMillis() < deadline) {
            val receipt = rpc.transactionReceipt(hash)
            if (receipt != null) {
                assertEquals(BigInteger.ONE, receipt.status, "transaction reverted")
                return receipt
            }
            Thread.sleep(500)
        }
        error("transaction was not mined")
    }

    private fun readAddress(rpc: JsonRpcClient, to: String, data: String): String {
        val result = rpc.call(to, data)
        return "0x" + result.takeLast(40)
    }

    private fun readUint(rpc: JsonRpcClient, to: String, data: String): BigInteger {
        val result = rpc.call(to, data)
        return BigInteger(result.removePrefix("0x").ifEmpty { "0" }, 16)
    }

    private fun call(signature: String, vararg words: ByteArray): String {
        val selector = Keccak.hash256(signature.toByteArray(Charsets.UTF_8)).copyOfRange(0, 4)
        return Hex.encode0x(selector + Abi.encode(words.toList()))
    }
}
