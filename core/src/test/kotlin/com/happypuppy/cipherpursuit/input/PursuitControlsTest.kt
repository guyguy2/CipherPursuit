package com.happypuppy.cipherpursuit.input

import com.happypuppy.cipherpursuit.sim.FixedTimestepDriver
import com.happypuppy.cipherpursuit.sim.PursuitEngine
import com.happypuppy.cipherpursuit.ui.SafeWorldMargins
import com.happypuppy.cipherpursuit.ui.UiLayoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PursuitControlsTest {

    @Test
    fun `smooth 120hz 2u drags accumulate steering and move player right`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        val layout = UiLayoutCalculator.compute(
            worldW = 540f,
            worldH = 1200f,
            safe = SafeWorldMargins(top = 36f, bottom = 24f),
            screenWpx = 1080,
            screenHpx = 2400,
            densityScale = 2.625f,
            leftHandedHud = false,
            autoFire = true,
        )
        val controls = PursuitControls()
        val startX = layout.steerDeck.x + 40f
        val startY = layout.steerDeck.y + 80f
        assertTrue(controls.onTouchDown(0, startX, startY, layout, {}, {}))

        var curX = startX
        var sawPositiveSteer = false
        repeat(30) {
            curX += 2.0f
            controls.onTouchDragged(0, curX, startY)
            if (controls.steerOutput > 0f) sawPositiveSteer = true
            engine.setControlInputs(
                steer = controls.steerOutput,
                throttle = controls.throttleOutput,
                held = controls.isSteeringHeld,
                manualFire = controls.isManualFireHeld,
            )
            val dx = controls.consumePendingSteerDelta()
            if (dx != 0f) engine.addDirectSteerDelta(dx)
            val steps = engine.stepFrame(1f / 120f)
            if (steps > 0) controls.decayPerFrame(steps * FixedTimestepDriver.STEP_SECONDS)
        }

        assertTrue("Expected positive steerOutput during smooth 120 Hz drag", sawPositiveSteer)
        assertTrue("Expected player to move right, got localX=${engine.player.localX}", engine.player.localX > 25f)
    }

    @Test
    fun `zero substep 120hz frame preserves steer impulse until physics step runs`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        val layout = UiLayoutCalculator.compute(
            worldW = 540f,
            worldH = 1200f,
            safe = SafeWorldMargins(),
            screenWpx = 1080,
            screenHpx = 2400,
            densityScale = 2.625f,
            leftHandedHud = false,
            autoFire = true,
        )
        val controls = PursuitControls()
        val startX = layout.steerDeck.x + 60f
        val startY = layout.steerDeck.y + 80f
        controls.onTouchDown(0, startX, startY, layout, {}, {})
        controls.onTouchDragged(0, startX + 8f, startY)
        val initialSteer = controls.steerOutput
        assertTrue(initialSteer > 0f)

        // First 120 Hz tick produces 0 fixed substeps; gating decay preserves steerOutput
        val steps1 = engine.stepFrame(1f / 120f)
        assertEquals(0, steps1)
        if (steps1 > 0) controls.decayPerFrame(steps1 * FixedTimestepDriver.STEP_SECONDS)
        assertEquals(initialSteer, controls.steerOutput, 0.0001f)

        // Second 120 Hz tick completes 1 fixed substep and decays
        val steps2 = engine.stepFrame(1f / 120f)
        assertEquals(1, steps2)
        if (steps2 > 0) controls.decayPerFrame(steps2 * FixedTimestepDriver.STEP_SECONDS)
        assertTrue(controls.steerOutput < initialSteer)
    }
}
