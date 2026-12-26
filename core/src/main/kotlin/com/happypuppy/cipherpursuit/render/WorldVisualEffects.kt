package com.happypuppy.cipherpursuit.render

import kotlin.math.sin

/**
 * Pure-Kotlin reduced-motion visual effect parameters for [PursuitWorldRenderer].
 * Zero libGDX / Android imports so JVM unit tests verify photosensitivity and motion guards.
 */
object WorldVisualEffects {
    const val REDUCED_MOTION_INVULN_ALPHA = 0.65f
    const val STATIC_ROTOR_ANGLE_RAD = 0.7853982f // 45 deg steady cross

    fun playerInvulnAlpha(invulnTimer: Float, animClock: Float, reducedMotion: Boolean): Float {
        if (invulnTimer <= 0f) return 1f
        if (reducedMotion) return REDUCED_MOTION_INVULN_ALPHA
        return if (((animClock * 16f).toInt() % 2) == 0) 1f else 0f
    }

    fun bombReticleInnerRadius(radius: Float, animClock: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) {
            radius
        } else {
            radius * (0.62f + 0.38f * sin(animClock * 18f))
        }

    fun shouldDrawSpeedLines(forwardSpeed: Float, reducedMotion: Boolean): Boolean =
        !reducedMotion && forwardSpeed > 590f

    fun enemySpinoutRotationDeg(spinoutTimer: Float, reducedMotion: Boolean): Float =
        if (reducedMotion || spinoutTimer <= 0f) 0f else spinoutTimer * 480f

    fun gunshipRotorAngleRad(animClock: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) STATIC_ROTOR_ANGLE_RAD else animClock * 20f

    fun exhaustFlickerScale(animClock: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) 1f else 0.85f + 0.30f * sin(animClock * 42f)

    fun oilWakePulseScale(animClock: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) 1f else 0.90f + 0.14f * sin(animClock * 18f)

    fun rigChevronScroll(animClock: Float, reducedMotion: Boolean): Float =
        if (reducedMotion) 0f else (animClock * 42f) % 24f
}
