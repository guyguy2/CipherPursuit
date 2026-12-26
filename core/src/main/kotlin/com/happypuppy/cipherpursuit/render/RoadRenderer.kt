package com.happypuppy.cipherpursuit.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.cipherpursuit.sim.Biome
import com.happypuppy.cipherpursuit.sim.RoadSample
import com.happypuppy.cipherpursuit.sim.RoadTrack
import com.happypuppy.cipherpursuit.ui.GameUiPrimitives
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

/**
 * Zero-allocation 16-bit SNES/Neo-Geo procedural biome road, water channel,
 * fork split/merge, ice sheet, boathouse gate, and parallax scenery renderer.
 */
class RoadRenderer {

    private val s0 = RoadSample()
    private val s1 = RoadSample()

    private val terrainColor = Color()
    private val terrainBandColor = Color()
    private val shoulderColor = Color()
    private val surfaceColor = Color()
    private val surfaceBandColor = Color()
    private val edgeColor = Color()
    private val rumbleAltColor = Color()
    private val dashColor = Color()

    private val waterTerrainColor = Color(0.03f, 0.17f, 0.29f, 1f)
    private val waterTerrainBandColor = Color(0.035f, 0.19f, 0.32f, 1f)
    private val waterShoulderColor = Color(0.28f, 0.36f, 0.45f, 1f)
    private val waterSurfaceColor = Color(0.04f, 0.33f, 0.56f, 1f)
    private val waterSurfaceBandColor = Color(0.05f, 0.355f, 0.59f, 1f)
    private val waterEdgeColor = Color(0.22f, 0.78f, 0.98f, 1f)
    private val waterFoamColor = Color(0.84f, 0.96f, 1.00f, 0.30f)
    private val waterRippleColor = Color(0.55f, 0.90f, 1.00f, 0.24f)

    private val iceColor = Color(0.58f, 0.90f, 1.00f, 0.34f)
    private val iceGlintColor = Color(0.92f, 0.98f, 1.00f, 0.46f)
    private val dividerBodyColor = Color(0.18f, 0.24f, 0.33f, 1f)
    private val dividerTopColor = Color(0.32f, 0.41f, 0.52f, 1f)
    private val hazardYellow = Color(0.96f, 0.68f, 0.09f, 1f)
    private val hazardDark = Color(0.09f, 0.11f, 0.15f, 1f)
    private val gateRoofColor = Color(0.06f, 0.66f, 0.82f, 0.88f)
    private val gateTrimColor = Color(0.08f, 0.15f, 0.24f, 0.95f)
    private val gateGlowColor = Color(0.38f, 0.95f, 1.00f, 0.70f)
    private val gantrySteel = Color(0.24f, 0.30f, 0.40f, 1f)
    private val gantryShadow = Color(0f, 0f, 0f, 0.32f)
    private val lampPoolOuter = Color(0.98f, 0.78f, 0.36f, 0.045f)
    private val lampPoolInner = Color(0.98f, 0.84f, 0.46f, 0.065f)
    private val shadowColor = Color(0f, 0f, 0f, 0.28f)
    private val postColor = Color(0.75f, 0.82f, 0.90f, 0.85f)
    private val railDark = Color(0.07f, 0.10f, 0.16f, 0.85f)

    // Prop palette colors (pre-allocated)
    private val bldgDark = Color(0.08f, 0.12f, 0.20f, 1f)
    private val bldgMid = Color(0.13f, 0.18f, 0.29f, 1f)
    private val bldgRoof = Color(0.20f, 0.27f, 0.38f, 1f)
    private val bldgWinCyan = Color(0.18f, 0.86f, 0.96f, 0.92f)
    private val bldgWinAmber = Color(0.98f, 0.68f, 0.18f, 0.90f)
    private val bldgWinWarm = Color(0.99f, 0.89f, 0.56f, 0.82f)
    private val bldgWinOff = Color(0.10f, 0.14f, 0.22f, 0.85f)
    private val mesaDark = Color(0.38f, 0.15f, 0.08f, 1f)
    private val mesaMid = Color(0.56f, 0.24f, 0.11f, 1f)
    private val mesaTop = Color(0.76f, 0.36f, 0.16f, 1f)
    private val mesaCap = Color(0.88f, 0.50f, 0.24f, 1f)
    private val cactusGreen = Color(0.15f, 0.45f, 0.22f, 1f)
    private val pineDark = Color(0.07f, 0.28f, 0.17f, 1f)
    private val pineMid = Color(0.11f, 0.42f, 0.24f, 1f)
    private val snowWhite = Color(0.90f, 0.95f, 1.00f, 1f)
    private val rockSlate = Color(0.34f, 0.42f, 0.52f, 1f)
    private val buoyRed = Color(0.92f, 0.24f, 0.28f, 1f)
    private val islandSand = Color(0.78f, 0.66f, 0.42f, 1f)
    private val palmGreen = Color(0.12f, 0.52f, 0.26f, 1f)
    private val palmDark = Color(0.08f, 0.36f, 0.18f, 1f)

    fun render(
        shapes: ShapeRenderer,
        track: RoadTrack,
        worldDist: Float,
        playerScreenY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val playCenterX = worldW * 0.5f
        val stepU = 20f
        val steps = ((worldH + 64f) / stepU).toInt() + 1

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Base terrain fill from bottom sample (overscanned by 16u so camera shake never exposes viewport edges)
        track.sampleAt(worldDist, s0)
        setBiomePalette(s0.biome, s0.isWaterChannel)
        shapes.color = terrainColor
        shapes.rect(-16f, -16f, worldW + 32f, worldH + 32f)

        // Horizontal subtle parallax terrain texture bands (adds strong SNES sense of speed)
        val bandSize = 64f
        val baseBand = floor(worldDist / bandSize).toInt()
        for (b in -1..(worldH / bandSize).toInt() + 2) {
            val dBand = (baseBand + b) * bandSize
            val yBand = playerScreenY + (dBand - worldDist)
            if (yBand < -bandSize || yBand > worldH + bandSize) continue
            if ((b + baseBand) % 2 == 0) {
                shapes.color = terrainBandColor
                shapes.rect(-16f, yBand, worldW + 32f, bandSize * 0.52f)
            }
            if (s0.isWaterChannel || s0.biome == Biome.COASTAL_CAUSEWAY) {
                // Distant ocean whitecap shimmer streaks outside bridge/channel
                val waveShift = sin((dBand * 0.015f) + worldDist * 0.002f) * 24f
                shapes.color = waterRippleColor
                shapes.rect(24f + waveShift, yBand + 14f, 38f, 3f)
                shapes.rect(worldW - 76f - waveShift, yBand + 34f, 44f, 3f)
            }
        }

        // Longitudinal road/water strip pass (Pass 1: shoulders & shadow underneath bridge/road)
        for (i in 0 until steps) {
            val y0 = i * stepU - 24f
            val y1 = y0 + stepU + 1f
            val d0 = (worldDist + (y0 - playerScreenY)).coerceAtLeast(0f)
            val d1 = (worldDist + (y1 - playerScreenY)).coerceAtLeast(0f)
            track.sampleAt(d0, s0)
            track.sampleAt(d1, s1)
            setBiomePalette(s0.biome, s0.isWaterChannel)

            if (s0.forkActive && s1.forkActive) {
                drawBranchShoulders(shapes, playCenterX, y0, y1, s0.leftCenterX, s0.leftHalfWidth, s1.leftCenterX, s1.leftHalfWidth, s0.leftIsWater)
                drawBranchShoulders(shapes, playCenterX, y0, y1, s0.rightCenterX, s0.rightHalfWidth, s1.rightCenterX, s1.rightHalfWidth, s0.rightIsWater)
            } else if (!s0.forkActive && s1.forkActive) {
                drawBranchShoulders(shapes, playCenterX, y0, y1, s0.centerOffsetX - s0.halfWidth * 0.5f, s0.halfWidth * 0.5f, s1.leftCenterX, s1.leftHalfWidth, s1.leftIsWater)
                drawBranchShoulders(shapes, playCenterX, y0, y1, s0.centerOffsetX + s0.halfWidth * 0.5f, s0.halfWidth * 0.5f, s1.rightCenterX, s1.rightHalfWidth, s1.rightIsWater)
            } else if (s0.forkActive && !s1.forkActive) {
                val choseRight = abs(s1.centerOffsetX - s0.rightCenterX) < abs(s1.centerOffsetX - s0.leftCenterX)
                val bCenter = if (choseRight) s0.rightCenterX else s0.leftCenterX
                val bHalfW = if (choseRight) s0.rightHalfWidth else s0.leftHalfWidth
                val bWater = if (choseRight) s0.rightIsWater else s0.leftIsWater
                drawBranchShoulders(shapes, playCenterX, y0, y1, bCenter, bHalfW, s1.centerOffsetX, s1.halfWidth, bWater)
            } else {
                drawMainShoulders(shapes, playCenterX, y0, y1)
            }
        }

        // Longitudinal road/water strip pass (Pass 2: surfaces, rumble strips, lanes, dividers)
        for (i in 0 until steps) {
            val y0 = i * stepU - 24f
            val y1 = y0 + stepU + 1f
            val d0 = (worldDist + (y0 - playerScreenY)).coerceAtLeast(0f)
            val d1 = (worldDist + (y1 - playerScreenY)).coerceAtLeast(0f)
            track.sampleAt(d0, s0)
            track.sampleAt(d1, s1)
            setBiomePalette(s0.biome, s0.isWaterChannel)

            if (s0.forkActive && s1.forkActive) {
                drawBranchSurface(shapes, playCenterX, y0, y1, d0, s0.leftCenterX, s0.leftHalfWidth, s1.leftCenterX, s1.leftHalfWidth, s0.leftIsWater)
                drawBranchSurface(shapes, playCenterX, y0, y1, d0, s0.rightCenterX, s0.rightHalfWidth, s1.rightCenterX, s1.rightHalfWidth, s0.rightIsWater)
                // Clean tapered central divider island fitted strictly between branch inner edges
                val lIn0 = playCenterX + s0.leftCenterX + s0.leftHalfWidth
                val rIn0 = playCenterX + s0.rightCenterX - s0.rightHalfWidth
                val lIn1 = playCenterX + s1.leftCenterX + s1.leftHalfWidth
                val rIn1 = playCenterX + s1.rightCenterX - s1.rightHalfWidth
                if (rIn0 - lIn0 > 4f && rIn1 - lIn1 > 4f) {
                    shapes.color = dividerBodyColor
                    drawQuad(shapes, lIn0, y0, rIn0, y0, rIn1, y1, lIn1, y1)
                    val inset0 = ((rIn0 - lIn0) * 0.2f).coerceAtMost(4f)
                    val inset1 = ((rIn1 - lIn1) * 0.2f).coerceAtMost(4f)
                    shapes.color = dividerTopColor
                    drawQuad(shapes, lIn0 + inset0, y0, rIn0 - inset0, y0, rIn1 - inset1, y1, lIn1 + inset1, y1)
                    // Hazard chevron stripes down the divider spine
                    val chev = (d0 / 40f).toInt() % 2 == 0
                    val mid0 = (lIn0 + rIn0) * 0.5f
                    val hwDiv = ((rIn0 - lIn0) * 0.32f).coerceAtLeast(2f)
                    shapes.color = if (chev) hazardYellow else hazardDark
                    shapes.rect(mid0 - hwDiv, y0 + 2f, hwDiv * 2f, (y1 - y0) * 0.65f)
                }
            } else if (!s0.forkActive && s1.forkActive) {
                drawBranchSurface(shapes, playCenterX, y0, y1, d0, s0.centerOffsetX - s0.halfWidth * 0.5f, s0.halfWidth * 0.5f, s1.leftCenterX, s1.leftHalfWidth, s1.leftIsWater)
                drawBranchSurface(shapes, playCenterX, y0, y1, d0, s0.centerOffsetX + s0.halfWidth * 0.5f, s0.halfWidth * 0.5f, s1.rightCenterX, s1.rightHalfWidth, s1.rightIsWater)
                // Painted split nose arrow right before fork opens
                val nx = playCenterX + s0.centerOffsetX
                shapes.color = hazardYellow
                shapes.triangle(nx, y0 + 2f, nx - 14f, y1, nx + 14f, y1)
            } else if (s0.forkActive && !s1.forkActive) {
                val choseRight = abs(s1.centerOffsetX - s0.rightCenterX) < abs(s1.centerOffsetX - s0.leftCenterX)
                val bCenter = if (choseRight) s0.rightCenterX else s0.leftCenterX
                val bHalfW = if (choseRight) s0.rightHalfWidth else s0.leftHalfWidth
                val bWater = if (choseRight) s0.rightIsWater else s0.leftIsWater
                drawBranchSurface(shapes, playCenterX, y0, y1, d0, bCenter, bHalfW, s1.centerOffsetX, s1.halfWidth, bWater)
            } else {
                drawMainSurface(shapes, playCenterX, y0, y1, d0)
            }
        }

        // Roadside scrolling 16-bit architectural/nature scenery props & streetlamp pools
        val propSpacing = 148f
        val baseMarker = floor(worldDist / propSpacing).toInt()
        for (m in -1..(worldH / propSpacing).toInt() + 2) {
            val dMarker = (baseMarker + m) * propSpacing
            val yScreen = playerScreenY + (dMarker - worldDist)
            if (yScreen < -100f || yScreen > worldH + 100f) continue
            track.sampleAt(dMarker, s1)
            val hash = abs((baseMarker + m) * 73 + 17)

            val spanHalf = if (s1.forkActive) {
                maxOf(abs(s1.leftCenterX) + s1.leftHalfWidth, abs(s1.rightCenterX) + s1.rightHalfWidth)
            } else {
                s1.halfWidth
            }
            val leftX = playCenterX + s1.centerOffsetX - spanHalf - 30f
            val rightX = playCenterX + s1.centerOffsetX + spanHalf + 30f

            // Soft feathered amber streetlamp pools on Metro Expressway edges
            if (!s1.isWaterChannel && s1.biome == Biome.METRO_EXPRESSWAY) {
                shapes.color = lampPoolOuter
                shapes.circle(leftX + 34f, yScreen + 16f, 46f, 18)
                shapes.circle(rightX - 34f, yScreen + 16f, 46f, 18)
                shapes.color = lampPoolInner
                shapes.circle(leftX + 34f, yScreen + 16f, 24f, 14)
                shapes.circle(rightX - 34f, yScreen + 16f, 24f, 14)
                // Guardrail lamp posts
                shapes.color = postColor
                shapes.rect(leftX + 8f, yScreen + 12f, 4f, 12f)
                shapes.rect(rightX - 12f, yScreen + 12f, 4f, 12f)
            }

            drawBiomeProp(shapes, s1.biome, s1.isWaterChannel, leftX - 46f, yScreen, isLeft = true, hash = hash)
            drawBiomeProp(shapes, s1.biome, s1.isWaterChannel, rightX + 8f, yScreen, isLeft = false, hash = hash + 31)
        }

        // Overhead Boathouse Gate Archway (drawn over road/water edges for true overpass depth)
        val gateStep = 20f
        for (i in 0 until steps) {
            val y0 = i * gateStep - 24f
            val d0 = (worldDist + (y0 - playerScreenY)).coerceAtLeast(0f)
            track.sampleAt(d0, s0)
            if (s0.isBoathouseGate) {
                val cx = playCenterX + s0.centerOffsetX
                val hw = s0.halfWidth + 22f
                shapes.color = gantryShadow
                shapes.rect(cx - hw, y0 - 6f, hw * 2f, 14f)
                shapes.color = gateTrimColor
                shapes.rect(cx - hw, y0, hw * 2f, 14f)
                shapes.color = gateRoofColor
                shapes.rect(cx - hw + 6f, y0 + 2f, (hw - 6f) * 2f, 10f)
                shapes.color = gateGlowColor
                shapes.rect(cx - hw + 18f, y0 + 4f, 26f, 5f)
                shapes.rect(cx + hw - 44f, y0 + 4f, 26f, 5f)
            }
        }

        // Overhead Steel Fork Gantry Truss Cue when approaching split
        if (track.isForkGantryAhead(worldDist)) {
            val gy = worldH - 156f
            shapes.color = gantryShadow
            shapes.rect(playCenterX - 194f, gy - 10f, 388f, 16f)
            shapes.color = gantrySteel
            shapes.rect(playCenterX - 192f, gy, 384f, 18f)
            shapes.color = hazardYellow
            shapes.rect(playCenterX - 192f, gy, 384f, 4f)
            shapes.rect(playCenterX - 192f, gy + 14f, 384f, 4f)
            // Truss diagonal hazard ticks
            var gx = playCenterX - 178f
            while (gx < playCenterX + 178f) {
                shapes.color = hazardDark
                shapes.rect(gx, gy + 4f, 10f, 10f)
                gx += 24f
            }
        }

        shapes.end()
    }

    private fun drawMainShoulders(shapes: ShapeRenderer, playCenterX: Float, y0: Float, y1: Float) {
        val cx0 = playCenterX + s0.centerOffsetX
        val cx1 = playCenterX + s1.centerOffsetX
        val hw0 = s0.halfWidth
        val hw1 = s1.halfWidth
        val sh = 24f

        // Deep drop shadow under road/bridge deck
        shapes.color = shadowColor
        drawQuad(shapes, cx0 - hw0 - sh - 6f, y0, cx0 + hw0 + sh + 10f, y0, cx1 + hw1 + sh + 10f, y1, cx1 - hw1 - sh - 6f, y1)

        // Concrete / gravel / seawall shoulders
        shapes.color = shoulderColor
        drawQuad(shapes, cx0 - hw0 - sh, y0, cx0 + hw0 + sh, y0, cx1 + hw1 + sh, y1, cx1 - hw1 - sh, y1)
    }

    private fun drawBranchShoulders(
        shapes: ShapeRenderer,
        playCenterX: Float,
        y0: Float, y1: Float,
        c0: Float, hw0: Float,
        c1: Float, hw1: Float,
        isWater: Boolean,
    ) {
        val cx0 = playCenterX + c0
        val cx1 = playCenterX + c1
        val sh = 18f
        shapes.color = shadowColor
        drawQuad(shapes, cx0 - hw0 - sh - 4f, y0, cx0 + hw0 + sh + 6f, y0, cx1 + hw1 + sh + 6f, y1, cx1 - hw1 - sh - 4f, y1)
        shapes.color = if (isWater) waterShoulderColor else shoulderColor
        drawQuad(shapes, cx0 - hw0 - sh, y0, cx0 + hw0 + sh, y0, cx1 + hw1 + sh, y1, cx1 - hw1 - sh, y1)
    }

    private fun drawMainSurface(shapes: ShapeRenderer, playCenterX: Float, y0: Float, y1: Float, d0: Float) {
        val cx0 = playCenterX + s0.centerOffsetX
        val cx1 = playCenterX + s1.centerOffsetX
        val hw0 = s0.halfWidth
        val hw1 = s1.halfWidth
        val stripePhase = floor(d0 / 40f).toInt()
        val even = stripePhase % 2 == 0

        // Alternating depth-banded asphalt or animated water surface
        shapes.color = if (even) surfaceColor else surfaceBandColor
        drawQuad(shapes, cx0 - hw0, y0, cx0 + hw0, y0, cx1 + hw1, y1, cx1 - hw1, y1)

        // Subtle inner tire-wear darkening tracks on asphalt
        if (!s0.isWaterChannel) {
            shapes.color = shadowColor
            drawQuad(shapes, cx0 - hw0 * 0.36f - 10f, y0, cx0 - hw0 * 0.36f + 10f, y0, cx1 - hw1 * 0.36f + 10f, y1, cx1 - hw1 * 0.36f - 10f, y1)
            drawQuad(shapes, cx0 + hw0 * 0.36f - 10f, y0, cx0 + hw0 * 0.36f + 10f, y0, cx1 + hw1 * 0.36f + 10f, y1, cx1 + hw1 * 0.36f - 10f, y1)
        }

        // Ice sheen overlay with specular diagonal glints
        if (s0.isIceZone) {
            shapes.color = iceColor
            drawQuad(shapes, cx0 - hw0 + 6f, y0, cx0 + hw0 - 6f, y0, cx1 + hw1 - 6f, y1, cx1 - hw1 + 6f, y1)
            if (even) {
                shapes.color = iceGlintColor
                shapes.triangle(cx0 - 60f, y0 + 2f, cx0 - 20f, y0 + 2f, cx0 + 10f, y1 - 2f)
            }
        }

        // Alternating 16-bit arcade rumble strips + outer dark guardrail lip
        val curbColor = if (even) edgeColor else rumbleAltColor
        shapes.color = curbColor
        drawQuad(shapes, cx0 - hw0 - 6f, y0, cx0 - hw0 + 6f, y0, cx1 - hw1 + 6f, y1, cx1 - hw1 - 6f, y1)
        drawQuad(shapes, cx0 + hw0 - 6f, y0, cx0 + hw0 + 6f, y0, cx1 + hw1 + 6f, y1, cx1 + hw1 - 6f, y1)
        shapes.color = railDark
        drawQuad(shapes, cx0 - hw0 - 9f, y0, cx0 - hw0 - 6f, y0, cx1 - hw1 - 6f, y1, cx1 - hw1 - 9f, y1)
        drawQuad(shapes, cx0 + hw0 + 6f, y0, cx0 + hw0 + 9f, y0, cx1 + hw1 + 9f, y1, cx1 + hw1 + 6f, y1)

        // Dashed lane markings or whitecap water ripples
        val midX = (cx0 + cx1) * 0.5f
        if (s0.isWaterChannel) {
            if (even) {
                shapes.color = waterFoamColor
                shapes.rect(midX - 78f + (stripePhase % 3) * 14f, y0 + 4f, 34f, 4f)
                shapes.rect(midX + 36f - (stripePhase % 3) * 12f, y0 + 12f, 38f, 4f)
            } else {
                shapes.color = waterRippleColor
                shapes.rect(midX - 18f, y0 + 8f, 36f, 3f)
            }
        } else if (even) {
            shapes.color = dashColor
            shapes.rect(midX - 3f, y0 + 2f, 6f, (y1 - y0) * 0.72f)
            if (hw0 >= 136f) {
                shapes.rect(midX - hw0 * 0.5f - 2f, y0 + 2f, 4f, (y1 - y0) * 0.62f)
                shapes.rect(midX + hw0 * 0.5f - 2f, y0 + 2f, 4f, (y1 - y0) * 0.62f)
            }
        }
    }

    private fun drawBranchSurface(
        shapes: ShapeRenderer,
        playCenterX: Float,
        y0: Float, y1: Float, d0: Float,
        c0: Float, hw0: Float,
        c1: Float, hw1: Float,
        isWater: Boolean,
    ) {
        val cx0 = playCenterX + c0
        val cx1 = playCenterX + c1
        val stripePhase = floor(d0 / 40f).toInt()
        val even = stripePhase % 2 == 0

        shapes.color = when {
            isWater && even -> waterSurfaceColor
            isWater -> waterSurfaceBandColor
            even -> surfaceColor
            else -> surfaceBandColor
        }
        drawQuad(shapes, cx0 - hw0, y0, cx0 + hw0, y0, cx1 + hw1, y1, cx1 - hw1, y1)

        // Branch rumble curbs / water seawall trim
        val curb = if (isWater) {
            if (even) waterEdgeColor else waterFoamColor
        } else {
            if (even) edgeColor else rumbleAltColor
        }
        shapes.color = curb
        drawQuad(shapes, cx0 - hw0 - 4f, y0, cx0 - hw0 + 5f, y0, cx1 - hw1 + 5f, y1, cx1 - hw1 - 4f, y1)
        drawQuad(shapes, cx0 + hw0 - 5f, y0, cx0 + hw0 + 4f, y0, cx1 + hw1 + 4f, y1, cx1 + hw1 - 5f, y1)

        if (even) {
            val midX = (cx0 + cx1) * 0.5f
            if (isWater) {
                shapes.color = waterFoamColor
                shapes.rect(midX - 18f, y0 + 6f, 22f, 3f)
            } else {
                shapes.color = dashColor
                shapes.rect(midX - 2f, y0 + 2f, 4f, (y1 - y0) * 0.65f)
            }
        }
    }

    private fun drawQuad(
        shapes: ShapeRenderer,
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
    ) {
        shapes.triangle(x0, y0, x1, y1, x2, y2)
        shapes.triangle(x0, y0, x2, y2, x3, y3)
    }

    private fun drawBiomeProp(
        shapes: ShapeRenderer,
        biome: Biome,
        isWater: Boolean,
        x: Float,
        y: Float,
        isLeft: Boolean,
        hash: Int,
    ) {
        if (isWater) {
            // Channel buoy with halo + subtle sandbar palm on alternate rows
            if (hash % 3 == 0) {
                shapes.color = islandSand
                shapes.ellipse(x - 10f, y - 6f, 44f, 28f, 12)
                shapes.color = palmDark
                shapes.circle(x + 12f, y + 10f, 14f, 10)
                shapes.color = palmGreen
                shapes.circle(x + 10f, y + 12f, 10f, 10)
            } else {
                shapes.color = waterFoamColor
                shapes.circle(x + 12f, y + 10f, 12f, 12)
                shapes.color = buoyRed
                shapes.circle(x + 12f, y + 10f, 6f, 10)
                shapes.color = snowWhite
                shapes.circle(x + 12f, y + 10f, 2.5f, 8)
            }
            return
        }
        when (biome) {
            Biome.METRO_EXPRESSWAY -> {
                val bw = 54f + (hash % 3) * 10f
                val bh = 62f + (hash % 2) * 20f
                val bx = if (isLeft) x - bw + 36f else x
                // Ground shadow
                shapes.color = shadowColor
                shapes.rect(bx + 7f, y - 7f, bw, bh)
                // Building body + roof bevel
                shapes.color = if (hash % 2 == 0) bldgDark else bldgMid
                shapes.rect(bx, y, bw, bh)
                shapes.color = bldgRoof
                shapes.rect(bx + 3f, y + bh - 14f, bw - 6f, 11f)
                // Rooftop AC unit + neon roof trim accent
                shapes.color = bldgDark
                shapes.rect(bx + 10f, y + bh - 10f, 12f, 7f)
                shapes.color = if (isLeft) bldgWinCyan else bldgWinAmber
                shapes.rect(bx + 3f, y + bh - 4f, bw - 6f, 2f)
                // Lit 16-bit window grid
                val winAccent = if (isLeft) bldgWinCyan else bldgWinAmber
                val cols = if (bw >= 62f) 4 else 3
                for (row in 0 until 4) {
                    for (col in 0 until cols) {
                        val lit = (hash + row * 7 + col * 11) % 4
                        shapes.color = when (lit) {
                            0 -> winAccent
                            1 -> bldgWinWarm
                            else -> bldgWinOff
                        }
                        shapes.rect(bx + 7f + col * 12f, y + 7f + row * 12f, 7f, 7f)
                    }
                }
            }
            Biome.CANYON_SWITCHBACKS -> {
                // Stratified sandstone mesa formation + shadow
                shapes.color = shadowColor
                shapes.ellipse(x - 6f, y - 6f, 48f, 38f, 10)
                shapes.color = mesaDark
                shapes.rect(x - 4f, y, 42f, 34f)
                shapes.color = mesaMid
                shapes.rect(x, y + 4f, 34f, 26f)
                shapes.color = mesaTop
                shapes.rect(x + 4f, y + 9f, 26f, 16f)
                shapes.color = mesaCap
                shapes.rect(x + 8f, y + 12f, 16f, 8f)
                if (hash % 2 == 0) {
                    // Little desert cactus accent
                    val cx = if (isLeft) x + 44f else x - 12f
                    shapes.color = cactusGreen
                    shapes.rect(cx, y + 8f, 5f, 18f)
                    shapes.rect(cx - 4f, y + 14f, 4f, 4f)
                    shapes.rect(cx + 5f, y + 18f, 4f, 4f)
                }
            }
            Biome.ALPINE_ICE_PASS -> {
                // Layered snow-capped pine tree + boulder
                shapes.color = shadowColor
                shapes.ellipse(x - 2f, y - 6f, 36f, 16f, 10)
                shapes.color = pineDark
                shapes.triangle(x - 4f, y, x + 32f, y, x + 14f, y + 30f)
                shapes.color = pineMid
                shapes.triangle(x - 1f, y + 12f, x + 29f, y + 12f, x + 14f, y + 42f)
                shapes.color = snowWhite
                shapes.triangle(x + 5f, y + 28f, x + 23f, y + 28f, x + 14f, y + 44f)
                if (hash % 3 == 0) {
                    shapes.color = rockSlate
                    shapes.circle(x + 30f, y + 6f, 8f, 8)
                    shapes.color = snowWhite
                    shapes.circle(x + 29f, y + 8f, 4f, 8)
                }
            }
            Biome.COASTAL_CAUSEWAY -> {
                // Bridge pier / ocean foam wave / sandbar palm
                shapes.color = waterFoamColor
                shapes.ellipse(x - 8f, y - 4f, 42f, 18f, 10)
                shapes.color = islandSand
                shapes.ellipse(x - 4f, y, 34f, 22f, 10)
                shapes.color = palmDark
                shapes.circle(x + 12f, y + 12f, 13f, 10)
                shapes.color = palmGreen
                shapes.circle(x + 10f, y + 14f, 9f, 10)
            }
        }
    }

    private fun setBiomePalette(biome: Biome, isWater: Boolean) {
        if (isWater) {
            terrainColor.set(waterTerrainColor)
            terrainBandColor.set(waterTerrainBandColor)
            shoulderColor.set(waterShoulderColor)
            surfaceColor.set(waterSurfaceColor)
            surfaceBandColor.set(waterSurfaceBandColor)
            edgeColor.set(waterEdgeColor)
            rumbleAltColor.set(0.88f, 0.96f, 1.00f, 1f)
            dashColor.set(0.55f, 0.90f, 1.00f, 0.55f)
            return
        }
        when (biome) {
            Biome.METRO_EXPRESSWAY -> {
                terrainColor.set(0.04f, 0.06f, 0.13f, 1f)
                terrainBandColor.set(0.05f, 0.075f, 0.155f, 1f)
                shoulderColor.set(0.18f, 0.22f, 0.32f, 1f)
                surfaceColor.set(0.12f, 0.15f, 0.23f, 1f)
                surfaceBandColor.set(0.135f, 0.168f, 0.252f, 1f)
                edgeColor.set(0.13f, 0.85f, 0.96f, 1f)
                rumbleAltColor.set(0.95f, 0.98f, 1.00f, 1f)
                dashColor.set(0.98f, 0.68f, 0.10f, 0.92f)
            }
            Biome.CANYON_SWITCHBACKS -> {
                terrainColor.set(0.28f, 0.11f, 0.06f, 1f)
                terrainBandColor.set(0.34f, 0.14f, 0.08f, 1f)
                shoulderColor.set(0.58f, 0.27f, 0.13f, 1f)
                surfaceColor.set(0.20f, 0.17f, 0.18f, 1f)
                surfaceBandColor.set(0.24f, 0.20f, 0.20f, 1f)
                edgeColor.set(0.98f, 0.64f, 0.08f, 1f)
                rumbleAltColor.set(0.90f, 0.28f, 0.18f, 1f)
                dashColor.set(0.99f, 0.86f, 0.45f, 0.92f)
            }
            Biome.ALPINE_ICE_PASS -> {
                terrainColor.set(0.72f, 0.83f, 0.93f, 1f)
                terrainBandColor.set(0.80f, 0.89f, 0.96f, 1f)
                shoulderColor.set(0.52f, 0.66f, 0.80f, 1f)
                surfaceColor.set(0.20f, 0.26f, 0.36f, 1f)
                surfaceBandColor.set(0.24f, 0.31f, 0.42f, 1f)
                edgeColor.set(0.32f, 0.86f, 0.99f, 1f)
                rumbleAltColor.set(0.96f, 0.98f, 1.00f, 1f)
                dashColor.set(0.96f, 0.99f, 1.00f, 0.92f)
            }
            Biome.COASTAL_CAUSEWAY -> {
                terrainColor.set(0.03f, 0.23f, 0.40f, 1f)
                terrainBandColor.set(0.05f, 0.29f, 0.48f, 1f)
                shoulderColor.set(0.36f, 0.44f, 0.54f, 1f)
                surfaceColor.set(0.17f, 0.22f, 0.31f, 1f)
                surfaceBandColor.set(0.20f, 0.25f, 0.36f, 1f)
                edgeColor.set(0.18f, 0.86f, 0.64f, 1f)
                rumbleAltColor.set(0.96f, 0.98f, 1.00f, 1f)
                dashColor.set(0.98f, 0.98f, 1.00f, 0.92f)
            }
        }
    }
}
