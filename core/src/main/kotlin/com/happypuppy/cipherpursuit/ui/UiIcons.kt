package com.happypuppy.cipherpursuit.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.cipherpursuit.sim.GadgetType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation ShapeRenderer vector iconography for Cipher Pursuit HUD,
 * title/pause/end/subscreen controls, settings toggle pills, and modal close buttons.
 *
 * Caller must have an active ShapeRenderer.begin(ShapeType.Filled) pass
 * (with GameUiPrimitives.enableAlphaBlend() already called for translucent passes).
 */
object UiIcons {
    private const val DEG_TO_RAD = (PI / 180.0).toFloat()

    // Precomputed 8-tooth gear unit vectors (zero per-frame trig)
    private val GEAR_COS = FloatArray(8) { i -> cos(i * 45.0 * PI / 180.0).toFloat() }
    private val GEAR_SIN = FloatArray(8) { i -> sin(i * 45.0 * PI / 180.0).toFloat() }

    // Precomputed 5-point star unit vectors (10 alternating outer/inner vertices)
    private val STAR_COS = FloatArray(10) { i -> cos((90.0 + i * 36.0) * PI / 180.0).toFloat() }
    private val STAR_SIN = FloatArray(10) { i -> sin((90.0 + i * 36.0) * PI / 180.0).toFloat() }

    // Precomputed 45-degree unit vector component (zero per-frame trig for angled icons)
    private const val INV_SQRT2 = 0.70710677f

    // Precomputed symmetric pulse arc unit vectors (-48 deg .. +48 deg, step 16 deg)
    private val EMP_ARC_COS = FloatArray(7) { i -> cos((-48.0 + i * 16.0) * PI / 180.0).toFloat() }
    private val EMP_ARC_SIN = FloatArray(7) { i -> sin((-48.0 + i * 16.0) * PI / 180.0).toFloat() }

    fun drawPauseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val barW = 5.4f * scale
        val barH = 19.0f * scale
        val gap = 6.2f * scale
        val corner = 2.0f * scale
        val bottomY = cy - barH * 0.5f
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - gap * 0.5f - barW, bottomY, barW, barH, corner, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx + gap * 0.5f, bottomY, barW, barH, corner, color)
    }

    fun drawSettingsGearIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        val innerR = 7.4f * scale
        val outerR = 12.6f * scale
        val halfW = 2.4f * scale
        for (i in 0 until 8) {
            val ux = GEAR_COS[i]
            val uy = GEAR_SIN[i]
            val px = -uy * halfW
            val py = ux * halfW
            val x1 = cx + ux * innerR
            val y1 = cy + uy * innerR
            val x2 = cx + ux * outerR
            val y2 = cy + uy * outerR
            drawQuad(
                shapes,
                x1 - px, y1 - py,
                x1 + px, y1 + py,
                x2 + px * 0.82f, y2 + py * 0.82f,
                x2 - px * 0.82f, y2 - py * 0.82f,
            )
        }
        shapes.circle(cx, cy, 9.2f * scale, 22)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 4.3f * scale, 16)
    }

    fun drawTrophyIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx - 8.2f * scale, cy + 5.4f * scale, 4.4f * scale, 14)
        shapes.circle(cx + 8.2f * scale, cy + 5.4f * scale, 4.4f * scale, 14)
        shapes.color = bgCutout
        shapes.circle(cx - 8.2f * scale, cy + 5.4f * scale, 2.2f * scale, 12)
        shapes.circle(cx + 8.2f * scale, cy + 5.4f * scale, 2.2f * scale, 12)

        shapes.color = color
        drawQuad(
            shapes,
            cx - 8.4f * scale, cy + 11.2f * scale,
            cx + 8.4f * scale, cy + 11.2f * scale,
            cx + 5.4f * scale, cy - 1.2f * scale,
            cx - 5.4f * scale, cy - 1.2f * scale,
        )
        shapes.circle(cx, cy - 0.6f * scale, 5.4f * scale, 16)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 9.4f * scale, cy + 9.4f * scale, 18.8f * scale, 2.6f * scale, 1.2f * scale, color)
        shapes.rect(cx - 2.0f * scale, cy - 8.4f * scale, 4.0f * scale, 5.8f * scale)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 6.8f * scale, cy - 10.2f * scale, 13.6f * scale, 2.8f * scale, 1.2f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 8.6f * scale, cy - 12.2f * scale, 17.2f * scale, 2.6f * scale, 1.2f * scale, color)
    }

    fun drawSpeakerIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        shapes.rect(cx - 8.5f * scale, cy - 3.6f * scale, 4.2f * scale, 7.2f * scale)
        drawQuad(
            shapes,
            cx - 4.6f * scale, cy - 3.6f * scale,
            cx + 1.0f * scale, cy - 8.2f * scale,
            cx + 1.0f * scale, cy + 8.2f * scale,
            cx - 4.6f * scale, cy + 3.6f * scale,
        )
        if (!muted) {
            drawArcStroke(shapes, cx + 1.6f * scale, cy, 3.2f * scale, 5.0f * scale, startDeg = 48f, endDeg = -48f, segments = 8)
            drawArcStroke(shapes, cx + 1.6f * scale, cy, 6.8f * scale, 8.6f * scale, startDeg = 52f, endDeg = -52f, segments = 10)
        } else {
            drawThickLine(shapes, cx - 8.8f * scale, cy - 7.8f * scale, cx + 9.4f * scale, cy + 7.8f * scale, 2.4f * scale)
        }
    }

    fun drawMusicIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx - 5.2f * scale, cy - 5.2f * scale, 3.0f * scale, 12)
        shapes.circle(cx + 4.4f * scale, cy - 3.8f * scale, 3.0f * scale, 12)
        shapes.rect(cx - 3.2f * scale, cy - 5.2f * scale, 2.2f * scale, 12.2f * scale)
        shapes.rect(cx + 6.4f * scale, cy - 3.8f * scale, 2.2f * scale, 12.6f * scale)
        drawQuad(
            shapes,
            cx - 3.2f * scale, cy + 7.0f * scale,
            cx + 8.6f * scale, cy + 9.2f * scale,
            cx + 8.6f * scale, cy + 6.4f * scale,
            cx - 3.2f * scale, cy + 4.2f * scale,
        )
        if (muted) {
            drawThickLine(shapes, cx - 9.0f * scale, cy - 8.0f * scale, cx + 9.0f * scale, cy + 8.5f * scale, 2.4f * scale)
        }
    }

    fun drawHapticsIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, muted: Boolean, scale: Float = 1f) {
        shapes.color = color
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 4.6f * scale, cy - 8.2f * scale, 9.2f * scale, 16.4f * scale, 2.0f * scale, color)
        GameUiPrimitives.drawRoundedRectFilled(shapes, cx - 3.0f * scale, cy - 5.4f * scale, 6.0f * scale, 10.8f * scale, 1.0f * scale, bgCutout)
        shapes.color = color
        if (!muted) {
            shapes.rect(cx - 7.8f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx + 6.0f * scale, cy - 5.2f * scale, 1.8f * scale, 10.4f * scale)
            shapes.rect(cx - 10.6f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
            shapes.rect(cx + 9.0f * scale, cy - 2.8f * scale, 1.6f * scale, 5.6f * scale)
        } else {
            drawThickLine(shapes, cx - 8.8f * scale, cy - 7.8f * scale, cx + 8.8f * scale, cy + 7.8f * scale, 2.4f * scale)
        }
    }

    fun drawMotionIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, reduced: Boolean, scale: Float = 1f) {
        shapes.color = color
        val r = 5.4f * scale
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale + r, cy, cx + 3.0f * scale, cy - r)
        shapes.triangle(cx + 3.0f * scale, cy + r, cx + 3.0f * scale - r, cy, cx + 3.0f * scale, cy - r)
        if (!reduced) {
            shapes.rect(cx - 9.4f * scale, cy + 3.2f * scale, 6.6f * scale, 2.0f * scale)
            shapes.rect(cx - 10.8f * scale, cy - 1.0f * scale, 7.6f * scale, 2.0f * scale)
            shapes.rect(cx - 8.4f * scale, cy - 5.2f * scale, 5.6f * scale, 2.0f * scale)
        } else {
            shapes.rect(cx - 9.2f * scale, cy - 1.0f * scale, 5.8f * scale, 2.0f * scale)
        }
    }

    fun drawReticleIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, muted: Boolean = false, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx, cy, 9.2f * scale, 20)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 6.6f * scale, 18)
        shapes.color = color
        val t = 2.3f * scale
        shapes.rect(cx - 11.8f * scale, cy - t * 0.5f, 6.6f * scale, t)
        shapes.rect(cx + 5.2f * scale, cy - t * 0.5f, 6.6f * scale, t)
        shapes.rect(cx - t * 0.5f, cy + 5.2f * scale, t, 6.6f * scale)
        shapes.rect(cx - t * 0.5f, cy - 11.8f * scale, t, 6.6f * scale)
        shapes.circle(cx, cy, 2.4f * scale, 10)
        if (muted) {
            drawThickLine(shapes, cx - 9.2f * scale, cy - 8.8f * scale, cx + 9.2f * scale, cy + 8.8f * scale, 2.4f * scale)
        }
    }

    fun drawSwapArrowsIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, muted: Boolean = false, scale: Float = 1f) {
        shapes.color = color
        shapes.rect(cx - 7.8f * scale, cy + 2.4f * scale, 10.2f * scale, 2.3f * scale)
        shapes.triangle(cx + 2.2f * scale, cy + 7.0f * scale, cx + 2.2f * scale, cy + 0.0f * scale, cx + 8.0f * scale, cy + 3.5f * scale)
        shapes.rect(cx - 2.4f * scale, cy - 4.7f * scale, 10.2f * scale, 2.3f * scale)
        shapes.triangle(cx - 2.2f * scale, cy + 0.0f * scale, cx - 2.2f * scale, cy - 7.0f * scale, cx - 8.0f * scale, cy - 3.5f * scale)
        if (muted) {
            drawThickLine(shapes, cx - 9.2f * scale, cy - 8.4f * scale, cx + 9.2f * scale, cy + 8.4f * scale, 2.3f * scale)
        }
    }

    fun drawInfoIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx, cy, 12.2f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 9.8f * scale, 22)

        shapes.color = color
        shapes.circle(cx, cy + 5.2f * scale, 1.85f * scale, 12)
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 1.65f * scale,
            cy - 6.6f * scale,
            3.3f * scale,
            8.8f * scale,
            1.4f * scale,
            color,
        )
    }

    fun drawRestartIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        val rMid = 10.0f * scale
        val halfThick = 2.0f * scale
        shapes.color = color
        drawArcStroke(shapes, cx, cy, rMid - halfThick, rMid + halfThick, startDeg = -20f, endDeg = -310f, segments = 20)
        drawClockwiseArrowhead(shapes, cx, cy, rMid, angleDeg = 50f, tipLen = 6.8f * scale, backLen = 1.6f * scale, barbHalfW = 5.4f * scale)
    }

    fun drawHomeIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.triangle(
            cx - 13.0f * scale, cy + 0.5f * scale,
            cx + 13.0f * scale, cy + 0.5f * scale,
            cx, cy + 12.0f * scale,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 9.4f * scale,
            cy - 11.0f * scale,
            18.8f * scale,
            12.4f * scale,
            2.0f * scale,
            color,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 3.2f * scale,
            cy - 11.2f * scale,
            6.4f * scale,
            7.6f * scale,
            1.4f * scale,
            bgCutout,
        )
    }

    fun drawBackArrowIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 3.2f * scale
        val leftX = cx - 9.2f * scale
        val rightX = cx + 9.4f * scale
        drawThickLine(shapes, leftX + 2.0f * scale, cy, rightX, cy, thick)
        drawThickLine(shapes, leftX, cy, cx - 1.2f * scale, cy + 7.6f * scale, thick)
        drawThickLine(shapes, leftX, cy, cx - 1.2f * scale, cy - 7.6f * scale, thick)
        shapes.circle(leftX, cy, thick * 0.5f, 8)
        shapes.circle(rightX, cy, thick * 0.5f, 8)
        shapes.circle(cx - 1.2f * scale, cy + 7.6f * scale, thick * 0.5f, 8)
        shapes.circle(cx - 1.2f * scale, cy - 7.6f * scale, thick * 0.5f, 8)
    }

    fun drawLeftChevronIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 2.8f * scale
        drawThickLine(shapes, cx + 3.2f * scale, cy + 6.4f * scale, cx - 3.8f * scale, cy, thick)
        drawThickLine(shapes, cx + 3.2f * scale, cy - 6.4f * scale, cx - 3.8f * scale, cy, thick)
        shapes.circle(cx - 3.8f * scale, cy, thick * 0.5f, 8)
    }

    fun drawRightChevronIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val thick = 2.8f * scale
        drawThickLine(shapes, cx - 3.2f * scale, cy + 6.4f * scale, cx + 3.8f * scale, cy, thick)
        drawThickLine(shapes, cx - 3.2f * scale, cy - 6.4f * scale, cx + 3.8f * scale, cy, thick)
        shapes.circle(cx + 3.8f * scale, cy, thick * 0.5f, 8)
    }

    fun drawCloseIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val d = 8.4f * scale
        val thick = 3.2f * scale
        drawThickLine(shapes, cx - d, cy - d, cx + d, cy + d, thick)
        drawThickLine(shapes, cx - d, cy + d, cx + d, cy - d, thick)
        shapes.circle(cx - d, cy - d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx - d, cy + d, thick * 0.5f, 8)
        shapes.circle(cx + d, cy - d, thick * 0.5f, 8)
    }

    fun drawStarIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        val rOut = 11.8f * scale
        val rIn = 5.0f * scale
        for (i in 0 until 10) {
            val next = (i + 1) % 10
            val r1 = if (i % 2 == 0) rOut else rIn
            val r2 = if (next % 2 == 0) rOut else rIn
            shapes.triangle(
                cx, cy,
                cx + STAR_COS[i] * r1, cy + STAR_SIN[i] * r1,
                cx + STAR_COS[next] * r2, cy + STAR_SIN[next] * r2,
            )
        }
    }

    fun drawGadgetIcon(
        shapes: ShapeRenderer,
        gadget: GadgetType,
        cx: Float,
        cy: Float,
        color: Color,
        bgCutout: Color,
        scale: Float = 1f,
    ) {
        when (gadget) {
            GadgetType.OIL_SLICK -> drawOilSlickIcon(shapes, cx, cy, color, bgCutout, scale)
            GadgetType.SMOKE_SCREEN -> drawSmokeScreenIcon(shapes, cx, cy, color, bgCutout, scale)
            GadgetType.HOMING_SAM -> drawHomingSamIcon(shapes, cx, cy, color, bgCutout, scale)
            GadgetType.EMP_BURST -> drawEmpBurstIcon(shapes, cx, cy, color, scale)
            GadgetType.NITRO_SHIELD -> drawNitroShieldIcon(shapes, cx, cy, color, bgCutout, scale)
        }
    }

    fun drawOilSlickIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        // Slick puddle base
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 10.6f * scale,
            cy - 10.0f * scale,
            21.2f * scale,
            4.2f * scale,
            2.1f * scale,
            color,
        )
        shapes.color = color
        // Teardrop oil drop above puddle
        shapes.circle(cx, cy - 0.6f * scale, 5.4f * scale, 18)
        shapes.triangle(
            cx - 4.7f * scale, cy + 1.9f * scale,
            cx + 4.7f * scale, cy + 1.9f * scale,
            cx, cy + 11.4f * scale,
        )
        // Small splash droplet to right
        shapes.circle(cx + 7.6f * scale, cy - 3.4f * scale, 1.6f * scale, 10)
        // Specular gloss cutout inside drop
        shapes.color = bgCutout
        shapes.circle(cx - 2.0f * scale, cy - 0.9f * scale, 1.45f * scale, 10)
        shapes.circle(cx - 1.4f * scale, cy + 1.3f * scale, 0.9f * scale, 8)
    }

    fun drawSmokeScreenIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 9.0f * scale,
            cy - 7.8f * scale,
            18.0f * scale,
            6.2f * scale,
            3.0f * scale,
            color,
        )
        shapes.color = color
        shapes.circle(cx - 6.6f * scale, cy - 2.4f * scale, 4.9f * scale, 16)
        shapes.circle(cx - 1.4f * scale, cy + 3.0f * scale, 6.2f * scale, 18)
        shapes.circle(cx + 4.8f * scale, cy + 0.8f * scale, 5.0f * scale, 16)
        shapes.circle(cx + 8.0f * scale, cy - 3.2f * scale, 4.2f * scale, 14)
        shapes.circle(cx - 10.6f * scale, cy + 5.2f * scale, 1.9f * scale, 10)
        // Inner cloud swirl cutouts so silhouette reads clearly as billowing smoke
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 5.2f * scale,
            cy - 4.8f * scale,
            10.4f * scale,
            1.9f * scale,
            0.9f * scale,
            bgCutout,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 3.0f * scale,
            cy + 0.6f * scale,
            6.4f * scale,
            1.8f * scale,
            0.9f * scale,
            bgCutout,
        )
    }

    fun drawHomingSamIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        val ux = INV_SQRT2
        val uy = INV_SQRT2
        val px = -INV_SQRT2
        val py = INV_SQRT2
        val bx = cx - 1.4f * scale
        val by = cy - 1.4f * scale

        shapes.color = color
        // Missile fuselage
        val rTail = -6.4f * scale
        val rNoseBase = 4.2f * scale
        val halfW = 2.7f * scale
        drawQuad(
            shapes,
            bx + ux * rTail - px * halfW, by + uy * rTail - py * halfW,
            bx + ux * rTail + px * halfW, by + uy * rTail + py * halfW,
            bx + ux * rNoseBase + px * halfW, by + uy * rNoseBase + py * halfW,
            bx + ux * rNoseBase - px * halfW, by + uy * rNoseBase - py * halfW,
        )
        // Nose cone
        val rTip = 10.4f * scale
        shapes.triangle(
            bx + ux * rNoseBase - px * halfW, by + uy * rNoseBase - py * halfW,
            bx + ux * rNoseBase + px * halfW, by + uy * rNoseBase + py * halfW,
            bx + ux * rTip, by + uy * rTip,
        )
        // Swept rear fins
        val rFinFront = -2.2f * scale
        val rFinRear = -7.0f * scale
        val finOut = 7.0f * scale
        shapes.triangle(
            bx + ux * rFinFront + px * halfW, by + uy * rFinFront + py * halfW,
            bx + ux * rFinRear + px * halfW, by + uy * rFinRear + py * halfW,
            bx + ux * rFinRear + px * finOut, by + uy * rFinRear + py * finOut,
        )
        shapes.triangle(
            bx + ux * rFinFront - px * halfW, by + uy * rFinFront - py * halfW,
            bx + ux * rFinRear - px * halfW, by + uy * rFinRear - py * halfW,
            bx + ux * rFinRear - px * finOut, by + uy * rFinRear - py * finOut,
        )
        // Exhaust jet tail
        val rFlameBase = -7.4f * scale
        val rFlameTip = -11.4f * scale
        val flameHalfW = 2.0f * scale
        shapes.triangle(
            bx + ux * rFlameBase - px * flameHalfW, by + uy * rFlameBase - py * flameHalfW,
            bx + ux * rFlameBase + px * flameHalfW, by + uy * rFlameBase + py * flameHalfW,
            bx + ux * rFlameTip, by + uy * rFlameTip,
        )
        // Homing lock corner chevron in upper-right
        val lx = cx + 10.6f * scale
        val ly = cy + 10.6f * scale
        val leg = 5.4f * scale
        val t = 2.0f * scale
        shapes.rect(lx - leg, ly - t, leg, t)
        shapes.rect(lx - t, ly - leg, t, leg)
        // Subtle warhead band cutout for crisp readability
        shapes.color = bgCutout
        val rBand1 = 1.0f * scale
        val rBand2 = 2.4f * scale
        val bandW = halfW + 0.1f * scale
        drawQuad(
            shapes,
            bx + ux * rBand1 - px * bandW, by + uy * rBand1 - py * bandW,
            bx + ux * rBand1 + px * bandW, by + uy * rBand1 + py * bandW,
            bx + ux * rBand2 + px * bandW, by + uy * rBand2 + py * bandW,
            bx + ux * rBand2 - px * bandW, by + uy * rBand2 - py * bandW,
        )
    }

    fun drawEmpBurstIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, scale: Float = 1f) {
        shapes.color = color
        // Central high-contrast lightning bolt
        shapes.triangle(
            cx + 2.2f * scale, cy + 10.8f * scale,
            cx - 5.0f * scale, cy - 1.2f * scale,
            cx + 1.4f * scale, cy - 1.2f * scale,
        )
        shapes.triangle(
            cx - 2.2f * scale, cy - 10.8f * scale,
            cx + 5.0f * scale, cy + 1.2f * scale,
            cx - 1.4f * scale, cy + 1.2f * scale,
        )
        // Symmetric inner & outer pulse arcs (precomputed trig tables)
        drawPrecomputedSideArcs(shapes, cx, cy, 7.6f * scale, 9.6f * scale, startIdx = 0, endIdx = 6)
        drawPrecomputedSideArcs(shapes, cx, cy, 11.0f * scale, 12.6f * scale, startIdx = 1, endIdx = 5)
    }

    fun drawNitroShieldIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        // Outer shield silhouette
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            cx - 9.4f * scale,
            cy + 5.0f * scale,
            18.8f * scale,
            5.6f * scale,
            2.2f * scale,
            color,
        )
        shapes.color = color
        shapes.rect(cx - 9.4f * scale, cy - 1.2f * scale, 18.8f * scale, 7.4f * scale)
        drawQuad(
            shapes,
            cx - 9.4f * scale, cy - 1.2f * scale,
            cx + 9.4f * scale, cy - 1.2f * scale,
            cx + 5.6f * scale, cy - 7.4f * scale,
            cx - 5.6f * scale, cy - 7.4f * scale,
        )
        shapes.triangle(
            cx - 5.6f * scale, cy - 7.4f * scale,
            cx + 5.6f * scale, cy - 7.4f * scale,
            cx, cy - 11.4f * scale,
        )
        // Inner shield cutout
        shapes.color = bgCutout
        shapes.rect(cx - 7.0f * scale, cy - 0.8f * scale, 14.0f * scale, 8.8f * scale)
        drawQuad(
            shapes,
            cx - 7.0f * scale, cy - 0.8f * scale,
            cx + 7.0f * scale, cy - 0.8f * scale,
            cx + 4.1f * scale, cy - 5.6f * scale,
            cx - 4.1f * scale, cy - 5.6f * scale,
        )
        shapes.triangle(
            cx - 4.1f * scale, cy - 5.6f * scale,
            cx + 4.1f * scale, cy - 5.6f * scale,
            cx, cy - 8.6f * scale,
        )
        // Double upward nitro boost chevrons inside shield
        shapes.color = color
        val ct = 2.2f * scale
        drawThickLine(shapes, cx - 4.4f * scale, cy + 1.6f * scale, cx, cy + 5.4f * scale, ct)
        drawThickLine(shapes, cx + 4.4f * scale, cy + 1.6f * scale, cx, cy + 5.4f * scale, ct)
        drawThickLine(shapes, cx - 4.4f * scale, cy - 3.6f * scale, cx, cy + 0.2f * scale, ct)
        drawThickLine(shapes, cx + 4.4f * scale, cy - 3.6f * scale, cx, cy + 0.2f * scale, ct)
    }

    fun drawWrenchIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        val hX = cx + 5.2f * scale
        val hY = cy + 5.2f * scale
        val tX = cx - 8.0f * scale
        val tY = cy - 8.0f * scale
        shapes.color = color
        drawThickLine(shapes, tX, tY, hX, hY, 4.6f * scale)
        shapes.circle(tX, tY, 2.8f * scale, 12)
        shapes.circle(hX, hY, 6.0f * scale, 18)
        shapes.color = bgCutout
        // Open jaw notch angled at 45 degrees
        drawThickLine(
            shapes,
            hX - 0.6f * INV_SQRT2 * scale,
            hY - 0.6f * INV_SQRT2 * scale,
            hX + 8.6f * INV_SQRT2 * scale,
            hY + 8.6f * INV_SQRT2 * scale,
            4.8f * scale,
        )
        shapes.circle(tX, tY, 1.1f * scale, 8)
    }

    fun drawSteeringWheelIcon(shapes: ShapeRenderer, cx: Float, cy: Float, color: Color, bgCutout: Color, scale: Float = 1f) {
        shapes.color = color
        shapes.circle(cx, cy, 10.6f * scale, 24)
        shapes.color = bgCutout
        shapes.circle(cx, cy, 7.6f * scale, 20)
        shapes.color = color
        shapes.rect(cx - 8.4f * scale, cy - 0.4f * scale, 16.8f * scale, 2.8f * scale)
        shapes.rect(cx - 1.5f * scale, cy - 8.6f * scale, 3.0f * scale, 9.6f * scale)
        shapes.circle(cx, cy + 0.8f * scale, 3.2f * scale, 14)
    }

    fun drawDifficultyBarsIcon(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        activeColor: Color,
        inactiveColor: Color,
        activeLevel: Int,
        scale: Float = 1f,
    ) {
        val barW = 4.6f * scale
        val gap = 3.2f * scale
        val totalW = barW * 3f + gap * 2f
        val startX = cx - totalW * 0.5f
        val baseY = cy - 9.2f * scale
        val h0 = 7.0f * scale
        val h1 = 12.8f * scale
        val h2 = 18.6f * scale
        val corner = 1.4f * scale
        GameUiPrimitives.drawRoundedRectFilled(shapes, startX, baseY, barW, h0, corner, if (activeLevel >= 1) activeColor else inactiveColor)
        GameUiPrimitives.drawRoundedRectFilled(shapes, startX + barW + gap, baseY, barW, h1, corner, if (activeLevel >= 2) activeColor else inactiveColor)
        GameUiPrimitives.drawRoundedRectFilled(shapes, startX + (barW + gap) * 2f, baseY, barW, h2, corner, if (activeLevel >= 3) activeColor else inactiveColor)
    }

    private fun drawPrecomputedSideArcs(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        startIdx: Int,
        endIdx: Int,
    ) {
        for (i in startIdx until endIdx) {
            val c1 = EMP_ARC_COS[i]
            val s1 = EMP_ARC_SIN[i]
            val c2 = EMP_ARC_COS[i + 1]
            val s2 = EMP_ARC_SIN[i + 1]
            // Right arc
            drawQuad(
                shapes,
                cx + c1 * rIn, cy + s1 * rIn,
                cx + c1 * rOut, cy + s1 * rOut,
                cx + c2 * rOut, cy + s2 * rOut,
                cx + c2 * rIn, cy + s2 * rIn,
            )
            // Mirrored left arc
            drawQuad(
                shapes,
                cx - c1 * rIn, cy + s1 * rIn,
                cx - c1 * rOut, cy + s1 * rOut,
                cx - c2 * rOut, cy + s2 * rOut,
                cx - c2 * rIn, cy + s2 * rIn,
            )
        }
    }

    private fun drawArcStroke(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rIn: Float,
        rOut: Float,
        startDeg: Float,
        endDeg: Float,
        segments: Int,
    ) {
        val step = (endDeg - startDeg) / segments
        var prevRad = startDeg * DEG_TO_RAD
        var prevCos = cos(prevRad)
        var prevSin = sin(prevRad)
        for (i in 1..segments) {
            val nextRad = (startDeg + step * i) * DEG_TO_RAD
            val nextCos = cos(nextRad)
            val nextSin = sin(nextRad)
            drawQuad(
                shapes,
                cx + prevCos * rIn, cy + prevSin * rIn,
                cx + prevCos * rOut, cy + prevSin * rOut,
                cx + nextCos * rOut, cy + nextSin * rOut,
                cx + nextCos * rIn, cy + nextSin * rIn,
            )
            prevCos = nextCos
            prevSin = nextSin
        }
    }

    private fun drawClockwiseArrowhead(
        shapes: ShapeRenderer,
        cx: Float,
        cy: Float,
        rMid: Float,
        angleDeg: Float,
        tipLen: Float,
        backLen: Float,
        barbHalfW: Float,
    ) {
        val rad = angleDeg * DEG_TO_RAD
        val ux = cos(rad)
        val uy = sin(rad)
        val tx = uy
        val ty = -ux
        val ax = cx + ux * rMid
        val ay = cy + uy * rMid
        shapes.triangle(
            ax + tx * tipLen, ay + ty * tipLen,
            ax - tx * backLen + ux * barbHalfW, ay - ty * backLen + uy * barbHalfW,
            ax - tx * backLen - ux * barbHalfW, ay - ty * backLen - uy * barbHalfW,
        )
    }

    private fun drawThickLine(shapes: ShapeRenderer, x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-4f) return
        val nx = -dy / len * (thickness * 0.5f)
        val ny = dx / len * (thickness * 0.5f)
        drawQuad(
            shapes,
            x1 - nx, y1 - ny,
            x1 + nx, y1 + ny,
            x2 + nx, y2 + ny,
            x2 - nx, y2 - ny,
        )
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
    ) {
        shapes.triangle(x1, y1, x2, y2, x3, y3)
        shapes.triangle(x1, y1, x3, y3, x4, y4)
    }
}
