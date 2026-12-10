package com.quantbit.valuecore

object OtpChain {
    const val DEPTH = 100

    fun hash(seed: ByteArray, steps: Int): ByteArray {
        require(steps >= 0) { "steps cannot be negative" }
        var current = seed.copyOf()
        repeat(steps) { current = Keccak.hash256(current) }
        return current
    }

    fun head(seed: ByteArray): ByteArray = hash(seed, DEPTH)

    fun proof(seed: ByteArray, position: Int): ByteArray = hash(seed, position)

    /** Next proof position for the on-chain head, or null when the head is from another seed. */
    fun resync(seed: ByteArray, head: ByteArray): Int? {
        for (index in DEPTH downTo 0) {
            if (hash(seed, index).contentEquals(head)) return if (index == 0) 0 else index - 1
        }
        return null
    }
}
