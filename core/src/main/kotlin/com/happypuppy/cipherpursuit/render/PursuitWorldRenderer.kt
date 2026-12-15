package com.happypuppy.cipherpursuit.render

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.cipherpursuit.sim.EnemyKind
import com.happypuppy.cipherpursuit.sim.HazardKind
import com.happypuppy.cipherpursuit.sim.ProjectileKind
import com.happypuppy.cipherpursuit.sim.PursuitEngine
import com.happypuppy.cipherpursuit.sim.VehicleMode
import com.happypuppy.cipherpursuit.sim.WeaponsRigPhase
import com.happypuppy.cipherpursuit.ui.GameUiPrimitives
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-allocation painter's order world renderer:
 * 1. Ground FX pass (ShapeRenderer): oil pools, wakes, bomb reticles, rockfall warnings, Rig ramp glow
 * 2. Sprite pass (SpriteBatch): hazards -> civilians -> enemies -> player -> Vanguard Rig -> gunship -> projectiles
 * 3. Vector Juice pass (ShapeRenderer): rotor blades, Overdrive speed lines, Nitro dome, EMP ring, sparks
 */
class PursuitWorldRenderer(
    private val sprites: PursuitSprites,
) {
    private val oilColor = Color(0.10f, 0.08f, 0.12f, 0.86f)
    private val fieryWakeColor = Color(0.98f, 0.45f, 0.12f, 0.78f)
    private val smokeColor = Color(0.75f, 0.82f, 0.92f, 0.50f)
    private val reticleColor = Color(0.98f, 0.44f, 0.52f, 0.68f)
    private val rockWarnColor = Color(0.96f, 0.62f, 0.04f, 0.55f)
    private val rigRampGlow = Color(0.13f, 0.83f, 0.93f, 0.45f)
    private val nitroDomeColor = Color(0.13f, 0.83f, 0.93f, 0.36f)
    private val empRingColor = Color(0.38f, 0.92f, 0.99f, 0.72f)
    private val wakeColor = Color(0.85f, 0.96f, 1.0f, 0.55f)
    private val bulletColor = Color.valueOf("FACC15")
    private val samColor = Color.valueOf("22D3EE")
    private val enemyBulletColor = Color.valueOf("FB7185")
    private val rotorColor = Color(0.88f, 0.93f, 0.98f, 0.65f)
    private val speedLineColor = Color(0.55f, 0.88f, 0.99f, 0.25f)
    private val sparkGold = Color.valueOf("F59E0B")
    private val sparkRose = Color.valueOf("FB7185")
    private val sparkCyan = Color.valueOf("22D3EE")

    fun render(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        engine: PursuitEngine,
        worldW: Float,
        worldH: Float,
        animClock: Float,
    ) {
        val playCenterX = worldW * 0.5f
        val hydrofoil = engine.player.mode == VehicleMode.HYDROFOIL

        // 1. Ground FX Pass
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Hydrofoil wake Vs
        if (hydrofoil) {
            shapes.color = wakeColor
            val px = playCenterX + engine.player.localX
            val py = engine.player.screenY - 38f
            shapes.triangle(px - 6f, py, px - 28f, py - 48f, px - 18f, py - 48f)
            shapes.triangle(px + 6f, py, px + 28f, py - 48f, px + 18f, py - 48f)
        }

        // Ground hazards (oil, smoke, reticles, rockfalls)
        for (h in engine.director.hazards) {
            if (!h.active) continue
            val hx = playCenterX + h.localX
            when (h.kind) {
                HazardKind.OIL_POOL -> {
                    shapes.color = if (hydrofoil) fieryWakeColor else oilColor
                    shapes.ellipse(hx - 24f, h.screenY - 34f, 48f, 68f)
                }
                HazardKind.SMOKE_CLOUD -> {
                    shapes.color = smokeColor
                    shapes.circle(hx, h.screenY, h.radius, 20)
                }
                HazardKind.BOMB_RETICLE -> {
                    shapes.color = reticleColor
                    shapes.circle(hx, h.screenY, h.radius * (0.65f + 0.35f * sin(animClock * 16f)), 24)
                }
                HazardKind.ROCKFALL_ZONE -> {
                    shapes.color = rockWarnColor
                    shapes.circle(hx, h.screenY, h.radius, 20)
                }
                else -> Unit
            }
        }

        // Weapons Rig lowered ramp chevron glow
        if (engine.weaponsRig.phase == WeaponsRigPhase.CRUISING && engine.weaponsRig.rampOpen) {
            shapes.color = rigRampGlow
            shapes.rect(
                playCenterX + engine.weaponsRig.rampCenterX - 26f,
                engine.weaponsRig.rampCenterY - 32f,
                52f,
                64f,
            )
        }
        shapes.end()

        // 2. Sprite Pass
        batch.begin()
        batch.setColor(1f, 1f, 1f, 1f)

        // Props (mines / barrels)
        for (h in engine.director.hazards) {
            if (!h.active) continue
            if (h.kind == HazardKind.ROAD_MINE) {
                drawAspectSprite(batch, sprites.propRoadMine, playCenterX + h.localX, h.screenY, 32f)
            } else if (h.kind == HazardKind.EXPLOSIVE_BARREL) {
                drawAspectSprite(batch, sprites.propBarrel, playCenterX + h.localX, h.screenY, 36f)
            }
        }

        // Civilians
        for (c in engine.director.civilians) {
            if (!c.active) continue
            val tex = sprites.civilianTexture(c.kind)
            drawAspectSprite(batch, tex, playCenterX + c.localX, c.screenY, tex.height.toFloat() * 0.92f)
        }

        // Ground & Water Enemies (non-gunship)
        for (e in engine.director.enemies) {
            if (!e.active || e.kind == EnemyKind.GUNSHIP) continue
            val tex = sprites.enemyTexture(e.kind)
            val tintRed = e.telegraphTimer > 0f
            if (tintRed) batch.setColor(1f, 0.65f, 0.55f, 1f)
            val rot = if (e.spinoutTimer > 0f) e.spinoutTimer * 480f else 0f
            drawAspectSprite(batch, tex, playCenterX + e.localX, e.screenY, tex.height.toFloat(), rotationDeg = rot)
            if (tintRed) batch.setColor(1f, 1f, 1f, 1f)
        }

        // Player (hidden while inside Weapons Rig bay or blinking during invuln)
        if (engine.weaponsRig.phase != WeaponsRigPhase.DOCKING) {
            val blinkVisible = engine.player.invulnTimer <= 0f || ((animClock * 16f).toInt() % 2 == 0)
            if (blinkVisible) {
                val pTex = sprites.playerTexture(engine.chassis, hydrofoil)
                val leanAngle = (-engine.player.vx * 0.032f).coerceIn(-12f, 12f)
                drawAspectSprite(
                    batch,
                    pTex,
                    playCenterX + engine.player.localX,
                    engine.player.screenY,
                    pTex.height.toFloat(),
                    rotationDeg = leanAngle,
                )
            }
        }

        // Vanguard Weapons Rig
        if (engine.weaponsRig.phase != WeaponsRigPhase.INACTIVE) {
            drawAspectSprite(
                batch,
                sprites.truckVanguardRig,
                playCenterX + engine.weaponsRig.localX,
                engine.weaponsRig.screenY,
                sprites.truckVanguardRig.height.toFloat(),
            )
        }

        // Overhead Gunship Helicopter
        for (e in engine.director.enemies) {
            if (!e.active || e.kind != EnemyKind.GUNSHIP) continue
            drawAspectSprite(
                batch,
                sprites.enemyGunship,
                playCenterX + e.localX,
                e.screenY,
                sprites.enemyGunship.height.toFloat(),
            )
        }
        batch.end()

        // 3. Vector Juice Pass (rotors, projectiles, Nitro dome, EMP ring, speed lines, sparks)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Gunship spinning rotor blades
        for (e in engine.director.enemies) {
            if (!e.active || e.kind != EnemyKind.GUNSHIP) continue
            val gx = playCenterX + e.localX
            val gy = e.screenY
            val ang = animClock * 18f
            val rx = cos(ang) * 46f
            val ry = sin(ang) * 46f
            shapes.color = rotorColor
            shapes.rectLine(gx - rx, gy - ry, gx + rx, gy + ry, 3f)
            shapes.rectLine(gx - ry, gy + rx, gx + ry, gy - rx, 3f)
        }

        // Projectiles
        for (p in engine.director.projectiles) {
            if (!p.active) continue
            val px = playCenterX + p.localX
            when (p.kind) {
                ProjectileKind.PLAYER_CANNON -> {
                    shapes.color = bulletColor
                    shapes.rect(px - 2f, p.screenY - 6f, 4f, 14f)
                }
                ProjectileKind.HOMING_SAM -> {
                    shapes.color = samColor
                    shapes.rect(px - 3.5f, p.screenY - 8f, 7f, 18f)
                    shapes.color = sparkGold
                    shapes.circle(px, p.screenY - 10f, 4f, 8)
                }
                ProjectileKind.ENEMY_BULLET, ProjectileKind.ENEMY_TORPEDO -> {
                    shapes.color = enemyBulletColor
                    shapes.rect(px - 3f, p.screenY - 7f, 6f, 14f)
                }
            }
        }

        // Nitro Shield Dome
        if (engine.player.nitroTimer > 0f) {
            shapes.color = nitroDomeColor
            shapes.circle(playCenterX + engine.player.localX, engine.player.screenY, 54f, 24)
        }

        // EMP expanding ring
        for (h in engine.director.hazards) {
            if (!h.active || h.kind != HazardKind.EMP_RING) continue
            shapes.color = empRingColor
            shapes.circle(playCenterX + h.localX, h.screenY, h.radius, 32)
        }

        // Overdrive speed streaks
        if (engine.player.forwardSpeed > 590f) {
            shapes.color = speedLineColor
            for (s in 0 until 6) {
                val lx = (playCenterX - 210f) + s * 84f
                val ly = ((animClock * 900f + s * 170f) % (worldH + 120f)) - 60f
                shapes.rect(lx, ly, 2.5f, 44f)
            }
        }

        // Pooled particle sparks
        for (pt in engine.particles) {
            if (!pt.active) continue
            val alpha = (1f - pt.life / pt.maxLife).coerceIn(0f, 1f)
            val c = when (pt.kind) {
                1 -> sparkRose
                0 -> sparkGold
                else -> sparkCyan
            }
            shapes.setColor(c.r, c.g, c.b, alpha)
            shapes.circle(playCenterX + pt.localX, pt.screenY, pt.size, 8)
        }

        shapes.end()
    }

    private fun drawAspectSprite(
        batch: SpriteBatch,
        tex: Texture,
        centerX: Float,
        centerY: Float,
        targetHeight: Float,
        rotationDeg: Float = 0f,
    ) {
        val aspect = tex.width.toFloat() / tex.height.coerceAtLeast(1).toFloat()
        val drawH = targetHeight
        val drawW = drawH * aspect
        batch.draw(
            tex,
            centerX - drawW * 0.5f,
            centerY - drawH * 0.5f,
            drawW * 0.5f,
            drawH * 0.5f,
            drawW,
            drawH,
            1f,
            1f,
            rotationDeg,
            0,
            0,
            tex.width,
            tex.height,
            false,
            false,
        )
    }
}
