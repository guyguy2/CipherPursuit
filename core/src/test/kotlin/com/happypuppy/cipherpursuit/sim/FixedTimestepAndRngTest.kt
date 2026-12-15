package com.happypuppy.cipherpursuit.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FixedTimestepAndRngTest {

    @Test
    fun `splitMix64 produces identical sequences for identical seeds`() {
        val a = DeterministicRng(123456789L)
        val b = DeterministicRng(123456789L)
        repeat(50) {
            assertEquals(a.nextLong(), b.nextLong())
        }
    }

    @Test
    fun `splitMix64 produces distinct sequences for distinct seeds`() {
        val a = DeterministicRng(1L)
        val b = DeterministicRng(2L)
        assertNotEquals(a.nextLong(), b.nextLong())
    }

    @Test
    fun `nextFloat stays in unit interval`() {
        val rng = DeterministicRng(42L)
        repeat(200) {
            val v = rng.nextFloat()
            assertTrue("Value $v out of [0, 1)", v >= 0f && v < 1f)
        }
    }

    @Test
    fun `nextInt respects positive bound`() {
        val rng = DeterministicRng(99L)
        repeat(200) {
            val v = rng.nextInt(7)
            assertTrue("Value $v out of [0, 7)", v in 0..6)
        }
    }

    @Test
    fun `nextRange stays within bounds`() {
        val rng = DeterministicRng(777L)
        repeat(100) {
            val v = rng.nextRange(-25f, 40f)
            assertTrue("Value $v out of range", v in -25f..40f)
        }
    }

    @Test
    fun `fixedTimestepDriver steps once per 60hz frame`() {
        val driver = FixedTimestepDriver()
        var steps = 0
        driver.advance(1f / 60f) { steps++ }
        assertEquals(1, steps)
    }

    @Test
    fun `fixedTimestepDriver clamps large dt spikes to max 4 substeps`() {
        val driver = FixedTimestepDriver()
        var steps = 0
        driver.advance(2.5f) { steps++ }
        assertTrue("Expected <= 4 substeps, got $steps", steps in 1..4)
    }

    @Test
    fun `fixedTimestepDriver ignores negative delta`() {
        val driver = FixedTimestepDriver()
        var steps = 0
        driver.advance(-0.2f) { steps++ }
        assertEquals(0, steps)
    }

    @Test
    fun `pursuitEngine replays identical distance and score under same seed`() {
        val e1 = PursuitEngine()
        val e2 = PursuitEngine()
        e1.startContract(1, customSeed = 55555L)
        e2.startContract(1, customSeed = 55555L)

        repeat(240) {
            e1.setControlInputs(0.25f, 0.4f, held = true, manualFire = false)
            e2.setControlInputs(0.25f, 0.4f, held = true, manualFire = false)
            e1.stepFrame(1f / 60f)
            e2.stepFrame(1f / 60f)
        }

        assertEquals(e1.worldDist, e2.worldDist, 0.001f)
        assertEquals(e1.score, e2.score)
        assertEquals(e1.player.localX, e2.player.localX, 0.001f)
    }

    @Test
    fun `pursuitEngine stepFrame is no-op when paused or ready`() {
        val engine = PursuitEngine()
        assertEquals(GamePhase.READY, engine.phase)
        engine.stepFrame(0.016f)
        assertEquals(0f, engine.worldDist, 0.0001f)

        engine.startEndless(seed = 11L)
        engine.pauseIfPlaying()
        assertEquals(GamePhase.PAUSED, engine.phase)
        val before = engine.worldDist
        engine.stepFrame(0.016f)
        assertEquals(before, engine.worldDist, 0.0001f)
    }
}
