package com.happypuppy.cipherpursuit.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.cipherpursuit.sim.Biome
import com.happypuppy.cipherpursuit.sim.RoadSample
import com.happypuppy.cipherpursuit.sim.RoadTrack
import com.happypuppy.cipherpursuit.ui.GameUiPrimitives
import kotlin.math.floor

/**
 * Zero-allocation procedural biome road, water channel, fork split, ice sheet,
 * and boathouse gate renderer.
 */
class RoadRenderer {

    private val s0 = RoadSample()
    private val s1 = RoadSample()

    private val terrainColor = Color()
    private val shoulderColor = Color()
    private val surfaceColor = Color()
    private val edgeColor = Color()
    private val dashColor = Color()
    private val iceColor = Color(0.55f, 0.88f, 0.98f, 0.34f)
    private val dividerColor = Color.valueOf("334155")
    private val gateRoofColor = Color(0.08f, 0.72f, 0.86f, 0.78f)
    private val waterRippleColor = Color(0.45f, 0.85f, 0.98f, 0.28f)
    private val gantryColor = Color.valueOf("F59E0B")

    fun render(
        shapes: ShapeRenderer,
        track: RoadTrack,
        worldDist: Float,
        playerScreenY: Float,
        worldW: Float,
        worldH: Float,
    ) {
        val playCenterX = worldW * 0.5f
        val stepU = 36f
        val steps = ((worldH + 72f) / stepU).toInt() + 1

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Base terrain fill from bottom sample
        track.sampleAt(worldDist, s0)
        setBiomePalette(s0.biome, s0.isWaterChannel)
        shapes.color = terrainColor
        shapes.rect(0f, 0f, worldW, worldH)

        // Draw scrolling roadside terrain markers (rooftops, canyon mesas, pines, buoys)
        val baseMarker = floor(worldDist / 180f).toInt()
        for (m in -1..(worldH / 180f).toInt() + 2) {
            val dMarker = (baseMarker + m) * 180f
            val yScreen = playerScreenY + (dMarker - worldDist)
            if (yScreen < -80f || yScreen > worldH + 80f) continue
            track.sampleAt(dMarker, s1)
            val leftEdge = playCenterX + s1.centerOffsetX - s1.halfWidth - 34f
            val rightEdge = playCenterX + s1.centerOffsetX + s1.halfWidth + 14f
            drawBiomeProp(shapes, s1.biome, s1.isWaterChannel, leftEdge, yScreen, isLeft = true)
            drawBiomeProp(shapes, s1.biome, s1.isWaterChannel, rightEdge, yScreen, isLeft = false)
        }

        // Longitudinal road/water strip pass
        for (i in 0 until steps) {
            val y0 = i * stepU - 24f
            val y1 = y0 + stepU + 1f
            val d0 = (worldDist + (y0 - playerScreenY)).coerceAtLeast(0f)
            val d1 = (worldDist + (y1 - playerScreenY)).coerceAtLeast(0f)
            track.sampleAt(d0, s0)
            track.sampleAt(d1, s1)
            setBiomePalette(s0.biome, s0.isWaterChannel)

            if (s0.forkActive && s1.forkActive) {
                drawBranchStrip(shapes, playCenterX, y0, y1, s0.leftCenterX, s0.leftHalfWidth, s1.leftCenterX, s1.leftHalfWidth, s0.leftIsWater)
                drawBranchStrip(shapes, playCenterX, y0, y1, s0.rightCenterX, s0.rightHalfWidth, s1.rightCenterX, s1.rightHalfWidth, s0.rightIsWater)
                if (s0.dividerHalfWidth > 3f) {
                    shapes.color = dividerColor
                    shapes.rect(
                        playCenterX + s0.centerOffsetX - s0.dividerHalfWidth,
                        y0,
                        s0.dividerHalfWidth * 2f,
                        y1 - y0,
                    )
                }
            } else if (!s0.forkActive && s1.forkActive) {
                // Seamless Y-fork entry strip
                drawBranchStrip(shapes, playCenterX, y0, y1, s0.centerOffsetX - s0.halfWidth * 0.5f, s0.halfWidth * 0.5f, s1.leftCenterX, s1.leftHalfWidth, s1.leftIsWater)
                drawBranchStrip(shapes, playCenterX, y0, y1, s0.centerOffsetX + s0.halfWidth * 0.5f, s0.halfWidth * 0.5f, s1.rightCenterX, s1.rightHalfWidth, s1.rightIsWater)
            } else if (s0.forkActive && !s1.forkActive) {
                // Seamless fork-to-segment exit strip connecting the chosen branch
                val choseRight = kotlin.math.abs(s1.centerOffsetX - s0.rightCenterX) < kotlin.math.abs(s1.centerOffsetX - s0.leftCenterX)
                val bCenter = if (choseRight) s0.rightCenterX else s0.leftCenterX
                val bHalfW = if (choseRight) s0.rightHalfWidth else s0.leftHalfWidth
                val bWater = if (choseRight) s0.rightIsWater else s0.leftIsWater
                drawBranchStrip(shapes, playCenterX, y0, y1, bCenter, bHalfW, s1.centerOffsetX, s1.halfWidth, bWater)
            } else {
                drawMainStrip(shapes, playCenterX, y0, y1, d0)
            }
        }

        // Overhead Fork Gantry Banner Cue when approaching split
        if (track.isForkGantryAhead(worldDist)) {
            shapes.color = gantryColor
            shapes.rect(playCenterX - 180f, worldH - 150f, 360f, 8f)
        }

        shapes.end()
    }

    private fun drawMainStrip(shapes: ShapeRenderer, playCenterX: Float, y0: Float, y1: Float, d0: Float) {
        val cx0 = playCenterX + s0.centerOffsetX
        val cx1 = playCenterX + s1.centerOffsetX
        val hw0 = s0.halfWidth
        val hw1 = s1.halfWidth
        val sh = 24f

        // Shoulders / riverbank
        shapes.color = shoulderColor
        drawQuad(shapes, cx0 - hw0 - sh, y0, cx0 + hw0 + sh, y0, cx1 + hw1 + sh, y1, cx1 - hw1 - sh, y1)

        // Active road / water surface
        shapes.color = surfaceColor
        drawQuad(shapes, cx0 - hw0, y0, cx0 + hw0, y0, cx1 + hw1, y1, cx1 - hw1, y1)

        // Ice sheen overlay
        if (s0.isIceZone) {
            shapes.color = iceColor
            drawQuad(shapes, cx0 - hw0 + 6f, y0, cx0 + hw0 - 6f, y0, cx1 + hw1 - 6f, y1, cx1 - hw1 + 6f, y1)
        }

        // Edge lines / guardrails
        shapes.color = edgeColor
        drawQuad(shapes, cx0 - hw0, y0, cx0 - hw0 + 5f, y0, cx1 - hw1 + 5f, y1, cx1 - hw1, y1)
        drawQuad(shapes, cx0 + hw0 - 5f, y0, cx0 + hw0, y0, cx1 + hw1, y1, cx1 + hw1 - 5f, y1)

        // Dashed lane markings or water ripples
        val stripePhase = (d0 / 64f).toInt()
        if (stripePhase % 2 == 0) {
            if (s0.isWaterChannel) {
                shapes.color = waterRippleColor
                shapes.rect(cx0 - 42f, y0 + 8f, 24f, 4f)
                shapes.rect(cx0 + 18f, y0 + 16f, 24f, 4f)
            } else {
                shapes.color = dashColor
                shapes.rect((cx0 + cx1) * 0.5f - 2.5f, y0 + 4f, 5f, (y1 - y0) * 0.6f)
                if (hw0 >= 140f) {
                    shapes.rect((cx0 + cx1) * 0.5f - hw0 * 0.5f, y0 + 4f, 3f, (y1 - y0) * 0.5f)
                    shapes.rect((cx0 + cx1) * 0.5f + hw0 * 0.5f, y0 + 4f, 3f, (y1 - y0) * 0.5f)
                }
            }
        }

        // Boathouse Gate archway bars
        if (s0.isBoathouseGate) {
            shapes.color = gateRoofColor
            shapes.rect(cx0 - hw0 - 10f, y0, (hw0 + 10f) * 2f, 10f)
        }
    }

    private fun drawBranchStrip(
        shapes: ShapeRenderer,
        playCenterX: Float,
        y0: Float,
        y1: Float,
        c0: Float,
        hw0: Float,
        c1: Float,
        hw1: Float,
        isWater: Boolean,
    ) {
        val cx0 = playCenterX + c0
        val cx1 = playCenterX + c1
        shapes.color = if (isWater) Color.valueOf("0C4A6E") else surfaceColor
        drawQuad(shapes, cx0 - hw0, y0, cx0 + hw0, y0, cx1 + hw1, y1, cx1 - hw1, y1)
        shapes.color = edgeColor
        drawQuad(shapes, cx0 - hw0, y0, cx0 - hw0 + 4f, y0, cx1 - hw1 + 4f, y1, cx1 - hw1, y1)
        drawQuad(shapes, cx0 + hw0 - 4f, y0, cx0 + hw0, y0, cx1 + hw1, y1, cx1 + hw1 - 4f, y1)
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
    ) {
        if (isWater) {
            shapes.color = Color.valueOf("0EA5E9")
            shapes.rect(x, y, 14f, 14f)
            return
        }
        when (biome) {
            Biome.METRO_EXPRESSWAY -> {
                shapes.color = Color.valueOf("1E293B")
                shapes.rect(x - 10f, y, 36f, 52f)
                shapes.color = if (isLeft) Color.valueOf("22D3EE") else Color.valueOf("F59E0B")
                shapes.rect(x - 4f, y + 12f, 6f, 6f)
                shapes.rect(x + 8f, y + 32f, 6f, 6f)
            }
            Biome.CANYON_SWITCHBACKS -> {
                shapes.color = Color.valueOf("7C2D12")
                shapes.rect(x - 8f, y, 32f, 34f)
                shapes.color = Color.valueOf("9A3412")
                shapes.rect(x - 2f, y + 6f, 18f, 18f)
            }
            Biome.ALPINE_ICE_PASS -> {
                shapes.color = Color.valueOf("166534")
                shapes.triangle(x, y, x + 26f, y, x + 13f, y + 42f)
                shapes.color = Color.valueOf("E2E8F0")
                shapes.triangle(x + 6f, y + 26f, x + 20f, y + 26f, x + 13f, y + 42f)
            }
            Biome.COASTAL_CAUSEWAY -> {
                shapes.color = Color.valueOf("0369A1")
                shapes.rect(x - 6f, y, 28f, 12f)
            }
        }
    }

    private fun setBiomePalette(biome: Biome, isWater: Boolean) {
        if (isWater) {
            terrainColor.set(0.05f, 0.22f, 0.34f, 1f)
            shoulderColor.set(0.24f, 0.35f, 0.42f, 1f)
            surfaceColor.set(0.04f, 0.34f, 0.56f, 1f)
            edgeColor.set(0.22f, 0.74f, 0.97f, 1f)
            dashColor.set(0.45f, 0.85f, 0.98f, 0.5f)
            return
        }
        when (biome) {
            Biome.METRO_EXPRESSWAY -> {
                terrainColor.set(0.04f, 0.06f, 0.13f, 1f)
                shoulderColor.set(0.16f, 0.20f, 0.30f, 1f)
                surfaceColor.set(0.11f, 0.14f, 0.22f, 1f)
                edgeColor.set(0.13f, 0.83f, 0.93f, 1f)
                dashColor.set(0.96f, 0.62f, 0.04f, 0.85f)
            }
            Biome.CANYON_SWITCHBACKS -> {
                terrainColor.set(0.24f, 0.11f, 0.07f, 1f)
                shoulderColor.set(0.49f, 0.24f, 0.14f, 1f)
                surfaceColor.set(0.19f, 0.16f, 0.17f, 1f)
                edgeColor.set(0.96f, 0.62f, 0.04f, 1f)
                dashColor.set(0.97f, 0.82f, 0.45f, 0.85f)
            }
            Biome.ALPINE_ICE_PASS -> {
                terrainColor.set(0.75f, 0.84f, 0.92f, 1f)
                shoulderColor.set(0.55f, 0.68f, 0.80f, 1f)
                surfaceColor.set(0.20f, 0.26f, 0.35f, 1f)
                edgeColor.set(0.38f, 0.86f, 0.98f, 1f)
                dashColor.set(0.95f, 0.98f, 1.00f, 0.85f)
            }
            Biome.COASTAL_CAUSEWAY -> {
                terrainColor.set(0.04f, 0.25f, 0.42f, 1f)
                shoulderColor.set(0.35f, 0.42f, 0.52f, 1f)
                surfaceColor.set(0.16f, 0.21f, 0.30f, 1f)
                edgeColor.set(0.20f, 0.83f, 0.60f, 1f)
                dashColor.set(0.96f, 0.96f, 0.98f, 0.85f)
            }
        }
    }
}
