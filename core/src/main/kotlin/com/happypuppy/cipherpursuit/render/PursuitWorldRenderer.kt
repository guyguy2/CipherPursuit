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
 * Zero-allocation painter's order 16-bit world renderer:
 * 1. Ground FX pass (ShapeRenderer): contact shadows, headlight cones, oil/smoke/reticles, wakes, Rig ramp chevrons
 * 2. Sprite pass (SpriteBatch): props -> civilians -> enemies -> player -> Vanguard Rig -> gunship
 * 3. Vector Juice pass (ShapeRenderer): exhaust flames, spinning rotors, tracers/SAMs, Nitro dome, EMP rings, speed lines, sparks
 */
class PursuitWorldRenderer(
    private val sprites: PursuitSprites,
) {
    private val shadowColor = Color(0f, 0f, 0f, 0.42f)
    private val heliShadowColor = Color(0f, 0f, 0f, 0.30f)
    private val headlightColor = Color(0.98f, 0.96f, 0.72f, 0.14f)
    private val oilColor = Color(0.06f, 0.05f, 0.09f, 0.90f)
    private val oilSheenColor = Color(0.24f, 0.72f, 0.88f, 0.28f)
    private val fieryWakeOuter = Color(0.96f, 0.36f, 0.08f, 0.84f)
    private val fieryWakeCore = Color(0.99f, 0.86f, 0.28f, 0.85f)
    private val smokeOuter = Color(0.66f, 0.74f, 0.86f, 0.42f)
    private val smokeCore = Color(0.88f, 0.92f, 0.98f, 0.56f)
    private val reticleOuter = Color(0.98f, 0.28f, 0.40f, 0.40f)
    private val reticleRing = Color(1.00f, 0.52f, 0.58f, 0.85f)
    private val rockWarnColor = Color(0.96f, 0.62f, 0.04f, 0.55f)
    private val rigRampGlow = Color(0.13f, 0.85f, 0.96f, 0.36f)
    private val rigChevronColor = Color(0.45f, 0.98f, 1.00f, 0.88f)
    private val nitroDomeColor = Color(0.13f, 0.83f, 0.95f, 0.26f)
    private val nitroRimColor = Color(0.60f, 0.96f, 1.00f, 0.78f)
    private val empRingColor = Color(0.38f, 0.92f, 0.99f, 0.72f)
    private val empCoreColor = Color(0.88f, 0.99f, 1.00f, 0.45f)
    private val wakeColor = Color(0.88f, 0.97f, 1.00f, 0.60f)
    private val wakeFoam = Color(0.40f, 0.88f, 1.00f, 0.42f)
    private val flameBlue = Color(0.22f, 0.86f, 1.00f, 0.90f)
    private val flameGold = Color(1.00f, 0.68f, 0.14f, 0.92f)
    private val flameWhite = Color(1.00f, 0.98f, 0.86f, 0.96f)
    private val bulletColor = Color.valueOf("FACC15")
    private val bulletCore = Color(1f, 0.98f, 0.85f, 1f)
    private val samColor = Color.valueOf("22D3EE")
    private val enemyBulletColor = Color.valueOf("FB7185")
    private val enemyBulletCore = Color(1f, 0.88f, 0.90f, 1f)
    private val rotorColor = Color(0.90f, 0.95f, 1.00f, 0.62f)
    private val rotorBlur = Color(0.75f, 0.84f, 0.94f, 0.16f)
    private val speedLineColor = Color(0.60f, 0.90f, 1.00f, 0.28f)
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
        reducedMotion: Boolean = false,
    ) {
        val playCenterX = worldW * 0.5f
        val hydrofoil = engine.player.mode == VehicleMode.HYDROFOIL
        val px = playCenterX + engine.player.localX
        val py = engine.player.screenY

        // 1. Ground FX Pass (shadows, headlight cones, wakes, hazards, Weapons Rig ramp chevrons)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Player headlight cones (car mode)
        if (!hydrofoil && engine.weaponsRig.phase != WeaponsRigPhase.DOCKING) {
            shapes.color = headlightColor
            shapes.triangle(px - 14f, py + 44f, px - 58f, py + 230f, px - 4f, py + 230f)
            shapes.triangle(px + 14f, py + 44f, px + 4f, py + 230f, px + 58f, py + 230f)
        }

        // Hydrofoil dual foam wake Vs
        if (hydrofoil) {
            shapes.color = wakeFoam
            shapes.triangle(px - 10f, py - 32f, px - 46f, py - 110f, px - 22f, py - 110f)
            shapes.triangle(px + 10f, py - 32f, px + 22f, py - 110f, px + 46f, py - 110f)
            shapes.color = wakeColor
            shapes.triangle(px - 6f, py - 36f, px - 30f, py - 88f, px - 16f, py - 88f)
            shapes.triangle(px + 6f, py - 36f, px + 16f, py - 88f, px + 30f, py - 88f)
        }

        // Ground hazards (oil, smoke, reticles, rockfalls)
        for (h in engine.director.hazards) {
            if (!h.active) continue
            val hx = playCenterX + h.localX
            when (h.kind) {
                HazardKind.OIL_POOL -> {
                    if (hydrofoil) {
                        val pulse = WorldVisualEffects.oilWakePulseScale(animClock, reducedMotion)
                        shapes.color = fieryWakeOuter
                        shapes.ellipse(hx - 26f * pulse, h.screenY - 36f * pulse, 52f * pulse, 72f * pulse, 18)
                        shapes.color = fieryWakeCore
                        shapes.ellipse(hx - 14f * pulse, h.screenY - 22f * pulse, 28f * pulse, 44f * pulse, 14)
                    } else {
                        shapes.color = oilColor
                        shapes.ellipse(hx - 25f, h.screenY - 35f, 50f, 70f, 20)
                        shapes.color = oilSheenColor
                        shapes.ellipse(hx - 12f, h.screenY - 12f, 20f, 28f, 12)
                    }
                }
                HazardKind.SMOKE_CLOUD -> {
                    shapes.color = smokeOuter
                    shapes.circle(hx - 10f, h.screenY - 6f, h.radius * 0.95f, 18)
                    shapes.circle(hx + 12f, h.screenY + 8f, h.radius * 0.85f, 18)
                    shapes.color = smokeCore
                    shapes.circle(hx, h.screenY, h.radius * 0.62f, 16)
                }
                HazardKind.BOMB_RETICLE -> {
                    val pulseR = WorldVisualEffects.bombReticleInnerRadius(h.radius, animClock, reducedMotion)
                    shapes.color = reticleOuter
                    shapes.circle(hx, h.screenY, h.radius, 24)
                    shapes.color = reticleRing
                    shapes.circle(hx, h.screenY, pulseR, 20)
                    shapes.color = reticleOuter
                    shapes.circle(hx, h.screenY, pulseR * 0.72f, 18)
                }
                HazardKind.ROCKFALL_ZONE -> {
                    shapes.color = rockWarnColor
                    shapes.circle(hx, h.screenY, h.radius, 20)
                    shapes.color = shadowColor
                    shapes.circle(hx, h.screenY, h.radius * 0.55f, 16)
                }
                else -> Unit
            }
        }

        // Ground contact shadows under civilians, enemies, player, rig, and gunship
        for (c in engine.director.civilians) {
            if (!c.active) continue
            shapes.color = shadowColor
            shapes.ellipse(playCenterX + c.localX - 24f + 5f, c.screenY - 46f - 6f, 48f, 92f, 14)
        }
        for (e in engine.director.enemies) {
            if (!e.active) continue
            val ex = playCenterX + e.localX
            if (e.kind == EnemyKind.GUNSHIP) {
                shapes.color = heliShadowColor
                shapes.ellipse(ex - 36f + 22f, e.screenY - 52f - 28f, 72f, 104f, 14)
            } else {
                val sw = e.kind.halfWidth * 2.2f
                val sh = e.kind.halfHeight * 2.0f
                shapes.color = shadowColor
                shapes.ellipse(ex - sw * 0.5f + 6f, e.screenY - sh * 0.5f - 7f, sw, sh, 16)
            }
        }
        if (engine.weaponsRig.phase != WeaponsRigPhase.DOCKING) {
            shapes.color = shadowColor
            shapes.ellipse(px - 28f + 6f, py - 54f - 6f, 56f, 108f, 16)
        }
        if (engine.weaponsRig.phase != WeaponsRigPhase.INACTIVE) {
            val rx = playCenterX + engine.weaponsRig.localX
            val ry = engine.weaponsRig.screenY
            shapes.color = shadowColor
            shapes.rect(rx - 36f + 8f, ry - 108f - 8f, 72f, 216f)
        }

        // Weapons Rig lowered ramp glowing animated entry chevrons
        if (engine.weaponsRig.phase == WeaponsRigPhase.CRUISING && engine.weaponsRig.rampOpen) {
            val rx = playCenterX + engine.weaponsRig.rampCenterX
            val ry = engine.weaponsRig.rampCenterY
            shapes.color = rigRampGlow
            shapes.rect(rx - 26f, ry - 34f, 52f, 68f)
            shapes.color = rigChevronColor
            val scroll = WorldVisualEffects.rigChevronScroll(animClock, reducedMotion)
            for (k in 0 until 3) {
                val cy = ry - 26f + ((k * 20f + scroll) % 52f)
                shapes.triangle(rx, cy + 9f, rx - 16f, cy - 3f, rx - 10f, cy - 3f)
                shapes.triangle(rx, cy + 9f, rx + 10f, cy - 3f, rx + 16f, cy - 3f)
            }
        }
        shapes.end()

        // 2. Sprite Pass
        batch.begin()
        batch.setColor(1f, 1f, 1f, 1f)

        // Props (mines / barrels)
        for (h in engine.director.hazards) {
            if (!h.active) continue
            if (h.kind == HazardKind.ROAD_MINE) {
                drawAspectSprite(batch, sprites.propRoadMine, playCenterX + h.localX, h.screenY, 36f)
            } else if (h.kind == HazardKind.EXPLOSIVE_BARREL) {
                drawAspectSprite(batch, sprites.propBarrel, playCenterX + h.localX, h.screenY, 40f)
            }
        }

        // Civilians
        for (c in engine.director.civilians) {
            if (!c.active) continue
            val tex = sprites.civilianTexture(c.kind)
            drawAspectSprite(batch, tex, playCenterX + c.localX, c.screenY, 96f)
        }

        // Ground & Water Enemies (non-gunship)
        for (e in engine.director.enemies) {
            if (!e.active || e.kind == EnemyKind.GUNSHIP) continue
            val tex = sprites.enemyTexture(e.kind)
            val tintRed = e.telegraphTimer > 0f
            if (tintRed) batch.setColor(1f, 0.58f, 0.48f, 1f)
            val rot = WorldVisualEffects.enemySpinoutRotationDeg(e.spinoutTimer, reducedMotion)
            val targetH = when (e.kind) {
                EnemyKind.BOSS_GOLIATH -> 220f
                EnemyKind.BOSS_TYPHOON -> 228f
                EnemyKind.BARREL_BARGE -> 148f
                EnemyKind.MINE_DROPPER -> 136f
                else -> 112f
            }
            drawAspectSprite(batch, tex, playCenterX + e.localX, e.screenY, targetH, rotationDeg = rot)
            if (tintRed) batch.setColor(1f, 1f, 1f, 1f)
        }

        // Player (hidden while inside Weapons Rig bay; steady translucent tint under Reduced Motion)
        if (engine.weaponsRig.phase != WeaponsRigPhase.DOCKING) {
            val invulnAlpha = WorldVisualEffects.playerInvulnAlpha(engine.player.invulnTimer, animClock, reducedMotion)
            if (invulnAlpha > 0f) {
                val pTex = sprites.playerTexture(engine.chassis, hydrofoil)
                val leanAngle = (-engine.player.vx * 0.022f).coerceIn(-14f, 14f)
                if (invulnAlpha < 1f) batch.setColor(1f, 1f, 1f, invulnAlpha)
                drawAspectSprite(batch, pTex, px, py, 114f, rotationDeg = leanAngle)
                if (invulnAlpha < 1f) batch.setColor(1f, 1f, 1f, 1f)
            }
        }

        // Vanguard Weapons Rig
        if (engine.weaponsRig.phase != WeaponsRigPhase.INACTIVE) {
            drawAspectSprite(
                batch,
                sprites.truckVanguardRig,
                playCenterX + engine.weaponsRig.localX,
                engine.weaponsRig.screenY,
                224f,
            )
        }

        // Overhead Gunship Helicopter
        for (e in engine.director.enemies) {
            if (!e.active || e.kind != EnemyKind.GUNSHIP) continue
            drawAspectSprite(batch, sprites.enemyGunship, playCenterX + e.localX, e.screenY, 122f)
        }
        batch.end()

        // 3. Vector Juice Pass (exhaust flames, rotors, projectiles, Nitro dome, EMP ring, speed lines, sparks)
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)

        // Player twin turbo exhaust / jet flames
        if (engine.weaponsRig.phase != WeaponsRigPhase.DOCKING) {
            val thrustFactor = ((engine.player.forwardSpeed - 240f) / 480f).coerceIn(0.25f, 1.5f)
            val flicker = WorldVisualEffects.exhaustFlickerScale(animClock, reducedMotion)
            val fLen = 14f + 22f * thrustFactor * flicker
            val outer = if (engine.player.nitroTimer > 0f || hydrofoil) flameBlue else flameGold
            shapes.color = outer
            shapes.triangle(px - 14f, py - 50f, px - 6f, py - 50f, px - 10f, py - 50f - fLen)
            shapes.triangle(px + 6f, py - 50f, px + 14f, py - 50f, px + 10f, py - 50f - fLen)
            shapes.color = flameWhite
            shapes.triangle(px - 12f, py - 50f, px - 8f, py - 50f, px - 10f, py - 50f - fLen * 0.55f)
            shapes.triangle(px + 8f, py - 50f, px + 12f, py - 50f, px + 10f, py - 50f - fLen * 0.55f)
        }

        // Gunship spinning rotor blades + motion blur disc
        for (e in engine.director.enemies) {
            if (!e.active || e.kind != EnemyKind.GUNSHIP) continue
            val gx = playCenterX + e.localX
            val gy = e.screenY + 4f
            shapes.color = rotorBlur
            shapes.circle(gx, gy, 52f, 20)
            val ang = WorldVisualEffects.gunshipRotorAngleRad(animClock, reducedMotion)
            val rx = cos(ang) * 52f
            val ry = sin(ang) * 52f
            shapes.color = rotorColor
            shapes.rectLine(gx - rx, gy - ry, gx + rx, gy + ry, 3.5f)
            shapes.rectLine(gx - ry, gy + rx, gx + ry, gy - rx, 3.5f)
        }

        // Projectiles with glowing cores & trails
        for (p in engine.director.projectiles) {
            if (!p.active) continue
            val tx = playCenterX + p.localX
            when (p.kind) {
                ProjectileKind.PLAYER_CANNON -> {
                    shapes.color = bulletColor
                    shapes.rect(tx - 3f, p.screenY - 9f, 6f, 20f)
                    shapes.color = bulletCore
                    shapes.rect(tx - 1.5f, p.screenY - 5f, 3f, 14f)
                }
                ProjectileKind.HOMING_SAM -> {
                    shapes.color = sparkGold
                    shapes.triangle(tx - 4f, p.screenY - 10f, tx + 4f, p.screenY - 10f, tx, p.screenY - 26f)
                    shapes.color = samColor
                    shapes.rect(tx - 4f, p.screenY - 10f, 8f, 22f)
                    shapes.color = bulletCore
                    shapes.triangle(tx - 4f, p.screenY + 12f, tx + 4f, p.screenY + 12f, tx, p.screenY + 20f)
                }
                ProjectileKind.ENEMY_BULLET, ProjectileKind.ENEMY_TORPEDO -> {
                    shapes.color = enemyBulletColor
                    shapes.circle(tx, p.screenY, 6f, 10)
                    shapes.color = enemyBulletCore
                    shapes.circle(tx, p.screenY, 3f, 8)
                }
            }
        }

        // Nitro Shield Dome with crisp luminous rim
        if (engine.player.nitroTimer > 0f) {
            shapes.color = nitroRimColor
            shapes.circle(px, py, 58f, 28)
            shapes.color = nitroDomeColor
            shapes.circle(px, py, 53f, 28)
        }

        // EMP expanding shockwave rings
        for (h in engine.director.hazards) {
            if (!h.active || h.kind != HazardKind.EMP_RING) continue
            shapes.color = empRingColor
            shapes.circle(playCenterX + h.localX, h.screenY, h.radius, 32)
            shapes.color = empCoreColor
            shapes.circle(playCenterX + h.localX, h.screenY, (h.radius - 10f).coerceAtLeast(4f), 28)
        }

        // Overdrive speed streaks
        if (WorldVisualEffects.shouldDrawSpeedLines(engine.player.forwardSpeed, reducedMotion)) {
            shapes.color = speedLineColor
            for (s in 0 until 8) {
                val lx = (playCenterX - 235f) + s * 67f
                val ly = ((animClock * 1050f + s * 170f) % (worldH + 140f)) - 70f
                shapes.rect(lx, ly, 2.5f, 54f)
            }
        }

        // Pooled particle sparks & explosion puffs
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
            if (pt.kind == 1 && alpha > 0.45f) {
                shapes.setColor(1f, 0.94f, 0.68f, alpha * 0.85f)
                shapes.circle(playCenterX + pt.localX, pt.screenY, pt.size * 0.48f, 6)
            }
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
