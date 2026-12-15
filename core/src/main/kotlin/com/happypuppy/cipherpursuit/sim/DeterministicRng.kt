package com.happypuppy.cipherpursuit.sim

/**
 * Pure-Kotlin deterministic SplitMix64 PRNG (zero libGDX / Android dependencies).
 */
class DeterministicRng(seed: Long = DEFAULT_SEED) {
    private var state: Long = seed

    fun reseed(seed: Long) {
        state = seed
    }

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL // 0x9E3779B97F4A7C15
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float {
        val bits = (nextLong() ushr 40).toInt() and 0xFFFFFF
        return bits / 16777216f
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        val r = (nextLong() ushr 1).toInt() and Int.MAX_VALUE
        return r % bound
    }

    fun nextRange(minInclusive: Float, maxInclusive: Float): Float =
        minInclusive + (maxInclusive - minInclusive) * nextFloat()

    companion object {
        const val DEFAULT_SEED = 0x5150C1F3L
    }
}
