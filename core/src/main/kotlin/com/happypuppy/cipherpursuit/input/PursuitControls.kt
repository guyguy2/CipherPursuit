package com.happypuppy.cipherpursuit.input

import com.happypuppy.cipherpursuit.ui.PursuitLayoutSnapshot
import kotlin.math.abs

/**
 * Multi-touch pointer-isolated portrait controls:
 * - Responsive 1:1-feel relative horizontal drag (initial touch-slop only, zero per-event deadzone loss)
 *   + direct world-delta channel (`consumePendingSteerDelta`) so slow & fast finger drags track crisply
 * - Vertical throttle deck + edge-anchored Gadget A / Gadget B triggers + optional manual FIRE button
 * - Hardware keyboard parity (WASD / Arrows, Space, 1/J, 2/K)
 */
class PursuitControls {

    var steerSensitivity: Float = 1.0f
    var autoFire: Boolean = true

    private var steerPointerId: Int = -1
    private var steerLastX: Float = 0f
    private var steerOriginX: Float = 0f
    private var steerOriginY: Float = 0f
    private var steerSlopCleared: Boolean = false
    private var touchSteerAccum: Float = 0f
    private var pendingSteerDeltaX: Float = 0f
    private var touchThrottle: Float = 0f

    private var firePointerId: Int = -1
    private var keyLeft: Boolean = false
    private var keyRight: Boolean = false
    private var keyUp: Boolean = false
    private var keyDown: Boolean = false
    private var keyFire: Boolean = false

    val isSteeringHeld: Boolean
        get() = steerPointerId != -1 || keyLeft || keyRight || keyUp || keyDown

    val steerOutput: Float
        get() {
            var keyS = 0f
            if (keyLeft) keyS -= 1f
            if (keyRight) keyS += 1f
            return (touchSteerAccum + keyS).coerceIn(-1f, 1f)
        }

    val throttleOutput: Float
        get() {
            var keyT = 0f
            if (keyUp) keyT += 1f
            if (keyDown) keyT -= 1f
            return (touchThrottle + keyT).coerceIn(-1f, 1f)
        }

    val isManualFireHeld: Boolean
        get() = firePointerId != -1 || keyFire

    val currentThrottleNorm: Float
        get() = throttleOutput

    fun reset() {
        steerPointerId = -1
        firePointerId = -1
        steerSlopCleared = false
        touchSteerAccum = 0f
        pendingSteerDeltaX = 0f
        touchThrottle = 0f
        keyLeft = false
        keyRight = false
        keyUp = false
        keyDown = false
        keyFire = false
    }

    fun consumePendingSteerDelta(): Float {
        val dx = pendingSteerDeltaX
        pendingSteerDeltaX = 0f
        return dx
    }

    fun decayPerFrame(dt: Float) {
        // Decay visual/lean steer pulse smoothly when finger stops moving
        touchSteerAccum *= (1f - (10f * dt).coerceAtMost(0.9f))
        if (abs(touchSteerAccum) < 0.01f) touchSteerAccum = 0f
    }

    fun onTouchDown(
        pointer: Int,
        worldX: Float,
        worldY: Float,
        layout: PursuitLayoutSnapshot,
        onGadgetA: () -> Unit,
        onGadgetB: () -> Unit,
    ): Boolean {
        if (layout.gadgetABtn.contains(worldX, worldY)) {
            onGadgetA()
            return true
        }
        if (layout.gadgetBBtn.contains(worldX, worldY)) {
            onGadgetB()
            return true
        }
        if (!autoFire && layout.fireBtn.contains(worldX, worldY)) {
            firePointerId = pointer
            return true
        }
        if (steerPointerId == -1 && layout.steerDeck.contains(worldX, worldY)) {
            steerPointerId = pointer
            steerOriginX = worldX
            steerLastX = worldX
            steerOriginY = worldY
            steerSlopCleared = false
            touchSteerAccum = 0f
            pendingSteerDeltaX = 0f
            touchThrottle = 0f
            return true
        }
        // Fallback: allow steering touch anywhere below HUD outside buttons
        if (steerPointerId == -1 && worldY < layout.hudBar.y) {
            steerPointerId = pointer
            steerOriginX = worldX
            steerLastX = worldX
            steerOriginY = worldY
            steerSlopCleared = false
            touchSteerAccum = 0f
            pendingSteerDeltaX = 0f
            touchThrottle = 0f
            return true
        }
        return false
    }

    fun onTouchDragged(pointer: Int, worldX: Float, worldY: Float): Boolean {
        if (pointer != steerPointerId) return pointer == firePointerId

        val dx = worldX - steerLastX
        steerLastX = worldX

        if (!steerSlopCleared) {
            if (abs(worldX - steerOriginX) > JITTER_DEADZONE_U) {
                steerSlopCleared = true
                val initDx = (worldX - steerOriginX) * DIRECT_STEER_GAIN * steerSensitivity
                pendingSteerDeltaX += initDx
                touchSteerAccum = (touchSteerAccum + (worldX - steerOriginX) / 10f * steerSensitivity).coerceIn(-1f, 1f)
            }
        } else if (dx != 0f) {
            // Zero per-event deadzone subtraction so smooth 60-120 Hz drags track 1:1
            pendingSteerDeltaX += dx * DIRECT_STEER_GAIN * steerSensitivity
            touchSteerAccum = (touchSteerAccum + (dx / 10f) * steerSensitivity).coerceIn(-1f, 1f)
        }

        val dy = worldY - steerOriginY
        touchThrottle = if (abs(dy) < 10f) 0f else (dy / 68f).coerceIn(-1f, 1f)
        return true
    }

    fun onTouchUp(pointer: Int): Boolean {
        var handled = false
        if (pointer == steerPointerId) {
            steerPointerId = -1
            steerSlopCleared = false
            touchSteerAccum = 0f
            pendingSteerDeltaX = 0f
            touchThrottle = 0f
            handled = true
        }
        if (pointer == firePointerId) {
            firePointerId = -1
            handled = true
        }
        return handled
    }

    fun setKeyState(
        left: Boolean? = null,
        right: Boolean? = null,
        up: Boolean? = null,
        down: Boolean? = null,
        fire: Boolean? = null,
    ) {
        if (left != null) keyLeft = left
        if (right != null) keyRight = right
        if (up != null) keyUp = up
        if (down != null) keyDown = down
        if (fire != null) keyFire = fire
    }

    companion object {
        const val JITTER_DEADZONE_U = 1.5f
        const val DIRECT_STEER_GAIN = 1.0f
    }
}
