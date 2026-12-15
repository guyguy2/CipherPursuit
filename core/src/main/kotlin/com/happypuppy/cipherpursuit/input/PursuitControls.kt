package com.happypuppy.cipherpursuit.input

import com.happypuppy.cipherpursuit.ui.PursuitLayoutSnapshot
import kotlin.math.abs

/**
 * Multi-touch pointer-isolated portrait controls:
 * - Relative horizontal drag (3.0 u deadzone, 0.7x..1.6x sensitivity) + vertical throttle deck
 * - Edge-anchored Gadget A / Gadget B triggers + optional manual FIRE button
 * - Hardware keyboard parity (WASD / Arrows, Space, 1/J, 2/K)
 */
class PursuitControls {

    var steerSensitivity: Float = 1.0f
    var autoFire: Boolean = true

    private var steerPointerId: Int = -1
    private var steerLastX: Float = 0f
    private var steerOriginY: Float = 0f
    private var touchSteerAccum: Float = 0f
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
        touchSteerAccum = 0f
        touchThrottle = 0f
        keyLeft = false
        keyRight = false
        keyUp = false
        keyDown = false
        keyFire = false
    }

    fun decayPerFrame(dt: Float) {
        // Decay accumulated relative steer pulse smoothly so finger stops don't drift
        touchSteerAccum *= (1f - (14f * dt).coerceAtMost(0.95f))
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
            steerLastX = worldX
            steerOriginY = worldY
            touchSteerAccum = 0f
            touchThrottle = 0f
            return true
        }
        // Fallback: allow steering touch anywhere below HUD outside buttons
        if (steerPointerId == -1 && worldY < layout.hudBar.y) {
            steerPointerId = pointer
            steerLastX = worldX
            steerOriginY = worldY
            touchSteerAccum = 0f
            touchThrottle = 0f
            return true
        }
        return false
    }

    fun onTouchDragged(pointer: Int, worldX: Float, worldY: Float): Boolean {
        if (pointer != steerPointerId) return pointer == firePointerId

        val dx = worldX - steerLastX
        steerLastX = worldX
        if (abs(dx) > JITTER_DEADZONE_U) {
            val net = dx - kotlin.math.sign(dx) * JITTER_DEADZONE_U
            touchSteerAccum = (touchSteerAccum + (net / 22f) * steerSensitivity).coerceIn(-1f, 1f)
        }

        val dy = worldY - steerOriginY
        touchThrottle = if (abs(dy) < 10f) 0f else (dy / 72f).coerceIn(-1f, 1f)
        return true
    }

    fun onTouchUp(pointer: Int): Boolean {
        var handled = false
        if (pointer == steerPointerId) {
            steerPointerId = -1
            touchSteerAccum = 0f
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
        const val JITTER_DEADZONE_U = 3.0f
    }
}
