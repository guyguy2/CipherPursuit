package com.happypuppy.cipherpursuit.render

import com.happypuppy.cipherpursuit.audio.PursuitAudioController
import com.happypuppy.cipherpursuit.platform.HeadlessPlatformBridge
import com.happypuppy.cipherpursuit.sim.Biome
import com.happypuppy.cipherpursuit.sim.ContractCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WorldVisualEffectsAndShakeTest {

    @Test
    fun `reduced motion disables 8hz invuln blink reticle pulse speed lines and spinout`() {
        // Invulnerability under Reduced Motion is a steady translucent alpha (never disappears at 8 Hz)
        for (i in 0 until 40) {
            val t = i * 0.03f
            assertEquals(
                WorldVisualEffects.REDUCED_MOTION_INVULN_ALPHA,
                WorldVisualEffects.playerInvulnAlpha(invulnTimer = 0.8f, animClock = t, reducedMotion = true),
                0.0001f,
            )
            assertEquals(
                28f,
                WorldVisualEffects.bombReticleInnerRadius(28f, animClock = t, reducedMotion = true),
                0.0001f,
            )
            assertEquals(
                WorldVisualEffects.STATIC_ROTOR_ANGLE_RAD,
                WorldVisualEffects.gunshipRotorAngleRad(animClock = t, reducedMotion = true),
                0.0001f,
            )
            assertEquals(1f, WorldVisualEffects.exhaustFlickerScale(animClock = t, reducedMotion = true), 0.0001f)
            assertEquals(1f, WorldVisualEffects.oilWakePulseScale(animClock = t, reducedMotion = true), 0.0001f)
            assertEquals(0f, WorldVisualEffects.rigChevronScroll(animClock = t, reducedMotion = true), 0.0001f)
        }
        assertFalse(WorldVisualEffects.shouldDrawSpeedLines(forwardSpeed = 696f, reducedMotion = true))
        assertTrue(WorldVisualEffects.shouldDrawSpeedLines(forwardSpeed = 696f, reducedMotion = false))
        assertEquals(0f, WorldVisualEffects.enemySpinoutRotationDeg(spinoutTimer = 1.2f, reducedMotion = true), 0.0001f)
        assertTrue(WorldVisualEffects.enemySpinoutRotationDeg(spinoutTimer = 1.2f, reducedMotion = false) > 0f)
    }

    @Test
    fun `clearing trauma resets camera shake offset to zero immediately`() {
        val audio = PursuitAudioController(HeadlessPlatformBridge())
        val offset = FloatArray(2)
        audio.addTrauma(0.8f)
        audio.stepShake(1f / 60f, offset)
        assertTrue("Expected non-zero shake while trauma active", offset[0] != 0f || offset[1] != 0f)

        audio.clearTrauma()
        audio.stepShake(1f / 60f, offset)
        assertEquals(0f, offset[0], 0.0001f)
        assertEquals(0f, offset[1], 0.0001f)
    }

    @Test
    fun `contract catalog pre-groups contracts by biome cleanly`() {
        for (biome in Biome.entries) {
            val grouped = ContractCatalog.forBiome(biome)
            assertEquals(3, grouped.size)
            assertTrue(grouped.all { it.biome == biome })
        }
    }

    @Test
    fun `gdx game loop caches system reduced motion and gates shake and control decay`() {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val gameFile = listOf(
            File(cwd, "src/main/kotlin/com/happypuppy/cipherpursuit/CipherPursuitGdxGame.kt"),
            File(cwd, "core/src/main/kotlin/com/happypuppy/cipherpursuit/CipherPursuitGdxGame.kt"),
        ).firstOrNull { it.exists() } ?: error("CipherPursuitGdxGame.kt not found")
        val src = gameFile.readText()

        // F5: render() must not invoke bridge.isSystemReducedMotion() per frame
        val renderBody = src.substringAfter("override fun render()").substringBefore("private fun dispatchAction")
        assertFalse("render() must not call bridge.isSystemReducedMotion() per frame", renderBody.contains("isSystemReducedMotion"))

        // F4: decayPerFrame must be gated on steps > 0
        assertTrue("render() must gate controls.decayPerFrame on steps > 0", renderBody.contains("if (steps > 0)"))

        // F9: camera must be restored to baseCamX/baseCamY before UI overlay
        val restoreIdx = renderBody.indexOf("camera.position.set(baseCamX, baseCamY, 0f)")
        val uiIdx = renderBody.indexOf("uiOverlay.renderOverlay(")
        assertTrue("Camera must be restored to unshaken center", restoreIdx >= 0)
        assertTrue("Camera must be restored before uiOverlay.renderOverlay", restoreIdx < uiIdx)
    }
}
