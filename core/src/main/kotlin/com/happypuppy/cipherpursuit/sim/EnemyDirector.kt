package com.happypuppy.cipherpursuit.sim

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class EnemyEntity {
    var active: Boolean = false
    var id: Int = 0
    var kind: EnemyKind = EnemyKind.SIDE_RAMMER
    var localX: Float = 0f
    var screenY: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var hp: Int = 2
    var maxHp: Int = 2
    var stateTimer: Float = 0f
    var attackCooldown: Float = 1.0f
    var telegraphTimer: Float = 0f
    var telegraphDir: Float = 0f
    var spinoutTimer: Float = 0f
    var empDisabledTimer: Float = 0f
    var smokeBlindTimer: Float = 0f
    var passesCompleted: Int = 0
    var bossPhase: Int = 1
    var nearMissAwarded: Boolean = false
}

class CivilianEntity {
    var active: Boolean = false
    var kind: CivilianKind = CivilianKind.SEDAN_BLUE
    var localX: Float = 0f
    var screenY: Float = 0f
    var vx: Float = 0f
    var forwardSpeed: Float = 360f
    var deflectTimer: Float = 0f
    var nearMissAwarded: Boolean = false
}

class ProjectileEntity {
    var active: Boolean = false
    var kind: ProjectileKind = ProjectileKind.PLAYER_CANNON
    var localX: Float = 0f
    var screenY: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var targetEnemyId: Int = -1
    var life: Float = 0f
}

class HazardEntity {
    var active: Boolean = false
    var kind: HazardKind = HazardKind.ROAD_MINE
    var localX: Float = 0f
    var screenY: Float = 0f
    var radius: Float = 18f
    var timer: Float = 0f
    var maxTimer: Float = 1.5f
}

/**
 * Pooled enemy, boss, civilian, projectile, and hazard director.
 * Zero per-frame allocations.
 */
class EnemyDirector {
    val enemies = Array(MAX_ENEMIES) { EnemyEntity() }
    val civilians = Array(MAX_CIVILIANS) { CivilianEntity() }
    val projectiles = Array(MAX_PROJECTILES) { ProjectileEntity() }
    val hazards = Array(MAX_HAZARDS) { HazardEntity() }

    private var nextEnemyId = 1
    var viewportWorldHeight: Float = 960f
    var enemySpawnTimer: Float = 1.4f

    private val topEdgeY: Float
        get() = viewportWorldHeight.coerceAtLeast(960f)
    val rockfallSpawnY: Float
        get() = topEdgeY + 40f
    val enemySpawnTopY: Float
        get() = topEdgeY + 140f
    val aerialAndCivilianSpawnTopY: Float
        get() = topEdgeY + 160f
    val bossSpawnTopY: Float
        get() = topEdgeY + 160f
    private val despawnTopY: Float
        get() = topEdgeY + 340f
    var civilianSpawnTimer: Float = 1.8f
    var rockfallTimer: Float = 4.5f
    var bossSpawned: Boolean = false
    var bossDefeated: Boolean = false

    fun reset() {
        for (e in enemies) e.active = false
        for (c in civilians) c.active = false
        for (p in projectiles) p.active = false
        for (h in hazards) h.active = false
        nextEnemyId = 1
        enemySpawnTimer = 1.1f
        civilianSpawnTimer = 1.6f
        rockfallTimer = 4.5f
        bossSpawned = false
        bossDefeated = false
    }

    fun hasActiveBoss(): Boolean {
        for (e in enemies) {
            if (e.active && e.kind.isBoss) return true
        }
        return false
    }

    fun spawnEnemy(
        kind: EnemyKind,
        localX: Float,
        screenY: Float,
        difficulty: DifficultyMode,
    ): EnemyEntity? {
        for (e in enemies) {
            if (!e.active) {
                e.active = true
                e.id = nextEnemyId++
                e.kind = kind
                e.localX = localX
                e.screenY = screenY
                e.vx = 0f
                e.vy = 0f
                e.hp = kind.baseHp
                e.maxHp = kind.baseHp
                e.stateTimer = 0f
                e.attackCooldown = if (kind.isBoss) 1.5f else (1.2f / difficulty.enemySpeedScale)
                e.telegraphTimer = 0f
                e.telegraphDir = 0f
                e.spinoutTimer = 0f
                e.empDisabledTimer = 0f
                e.smokeBlindTimer = 0f
                e.passesCompleted = 0
                e.bossPhase = 1
                e.nearMissAwarded = false
                return e
            }
        }
        return null
    }

    fun spawnCivilian(kind: CivilianKind, localX: Float, screenY: Float, speed: Float): CivilianEntity? {
        for (c in civilians) {
            if (!c.active) {
                c.active = true
                c.kind = kind
                c.localX = localX
                c.screenY = screenY
                c.vx = 0f
                c.forwardSpeed = speed
                c.deflectTimer = 0f
                c.nearMissAwarded = false
                return c
            }
        }
        return null
    }

    fun spawnProjectile(
        kind: ProjectileKind,
        localX: Float,
        screenY: Float,
        vx: Float,
        vy: Float,
        targetEnemyId: Int = -1,
    ): ProjectileEntity? {
        for (p in projectiles) {
            if (!p.active) {
                p.active = true
                p.kind = kind
                p.localX = localX
                p.screenY = screenY
                p.vx = vx
                p.vy = vy
                p.targetEnemyId = targetEnemyId
                p.life = if (kind == ProjectileKind.HOMING_SAM) 3.2f else 2.2f
                return p
            }
        }
        return null
    }

    fun spawnHazard(kind: HazardKind, localX: Float, screenY: Float, radius: Float, maxTimer: Float): HazardEntity? {
        for (h in hazards) {
            if (!h.active) {
                h.active = true
                h.kind = kind
                h.localX = localX
                h.screenY = screenY
                h.radius = radius
                h.timer = 0f
                h.maxTimer = maxTimer
                return h
            }
        }
        return null
    }

    fun findBestSamTarget(fromX: Float, fromY: Float): EnemyEntity? {
        var best: EnemyEntity? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (e in enemies) {
            if (!e.active) continue
            val priority = when {
                e.kind == EnemyKind.GUNSHIP -> 4000f
                e.kind.isBoss -> 3000f
                e.kind == EnemyKind.MINE_DROPPER -> 2000f
                else -> 1000f
            }
            val dist = abs(e.localX - fromX) + abs(e.screenY - fromY)
            val s = priority - dist
            if (s > bestScore) {
                bestScore = s
                best = e
            }
        }
        return best
    }

    fun stepSpawners(
        road: RoadSample,
        player: PlayerVehicleState,
        rig: WeaponsRigState,
        threatLevel: Int,
        contract: ContractSpec?,
        difficulty: DifficultyMode,
        rng: DeterministicRng,
        dt: Float,
        events: MutableList<SimEvent>,
    ) {
        if (hasActiveBoss()) return

        // Canyon falling boulder telegraph zones
        if (road.biome == Biome.CANYON_SWITCHBACKS && !road.isWaterChannel) {
            rockfallTimer -= dt
            if (rockfallTimer <= 0f) {
                rockfallTimer = (3.4f - threatLevel * 0.14f).coerceAtLeast(1.8f)
                val rx = road.centerOffsetX + rng.nextRange(-road.halfWidth * 0.65f, road.halfWidth * 0.65f)
                spawnHazard(HazardKind.ROCKFALL_ZONE, rx, rockfallSpawnY, 34f, 1.0f)
            }
        }

        // Enemies
        enemySpawnTimer -= dt * difficulty.enemySpawnRateScale
        if (enemySpawnTimer <= 0f && rig.phase != WeaponsRigPhase.DOCKING) {
            val baseInterval = (2.15f - threatLevel * 0.10f).coerceAtLeast(1.05f)
            enemySpawnTimer = baseInterval + rng.nextRange(0f, 0.7f)

            val laneCenter = road.centerOffsetX
            val laneSpread = (road.halfWidth - 36f).coerceAtLeast(40f)
            val spawnX = (laneCenter + rng.nextRange(-laneSpread, laneSpread)).coerceIn(-235f, 235f)
            val spawnY = if (rng.nextFloat() < 0.25f) -100f else enemySpawnTopY

            val kind = pickEnemyKind(road, contract, threatLevel, rng)
            if (kind == EnemyKind.GUNSHIP) {
                spawnEnemy(kind, laneCenter + rng.nextRange(-70f, 70f), aerialAndCivilianSpawnTopY, difficulty)
            } else {
                spawnEnemy(kind, spawnX, spawnY, difficulty)
            }
        }

        // Civilians
        civilianSpawnTimer -= dt
        if (civilianSpawnTimer <= 0f) {
            civilianSpawnTimer = rng.nextRange(2.1f, 3.6f)
            val spread = (road.halfWidth - 32f).coerceAtLeast(36f)
            val cx = (road.centerOffsetX + rng.nextRange(-spread, spread)).coerceIn(-235f, 235f)
            val civKind = if (road.isWaterChannel) {
                CivilianKind.CRUISER_WHITE
            } else if (rng.nextFloat() < 0.55f) {
                CivilianKind.SEDAN_BLUE
            } else {
                CivilianKind.COMPACT_TAN
            }
            spawnCivilian(civKind, cx, aerialAndCivilianSpawnTopY, rng.nextRange(320f, 390f))
        }
    }

    private fun pickEnemyKind(
        road: RoadSample,
        contract: ContractSpec?,
        threatLevel: Int,
        rng: DeterministicRng,
    ): EnemyKind {
        if (road.isWaterChannel) {
            return if (rng.nextFloat() < 0.52f) EnemyKind.BARREL_BARGE else EnemyKind.TORPEDO_SKIFF
        }
        val allowGunship = (contract == null && threatLevel >= 2) || (contract != null && contract.id >= 5)
        val allowMineVan = (contract == null) || (contract.id >= 4)
        val allowBlade = (contract == null) || (contract.id >= 2)

        val roll = rng.nextFloat()
        return when {
            allowGunship && roll < 0.16f -> EnemyKind.GUNSHIP
            allowMineVan && roll < 0.42f -> EnemyKind.MINE_DROPPER
            allowBlade && roll < 0.72f -> EnemyKind.BLADE_WHEEL
            else -> EnemyKind.SIDE_RAMMER
        }
    }

    fun stepEntities(
        player: PlayerVehicleState,
        road: RoadSample,
        difficulty: DifficultyMode,
        dt: Float,
        events: MutableList<SimEvent>,
        onEnemyScored: (EnemyKind, Float, Float) -> Unit,
        onBossDefeated: (EnemyKind) -> Unit,
    ) {
        val spdScale = difficulty.enemySpeedScale

        // Step enemies
        for (e in enemies) {
            if (!e.active) continue
            // Retire incompatible medium traffic cleanly during Boathouse road/water morph
            if (player.boathouseMorphTimer > 0f && !e.kind.isBoss) {
                if (road.isWaterChannel && e.kind.medium == EnemyMedium.ROAD) {
                    e.active = false
                    continue
                }
                if (!road.isWaterChannel && e.kind.medium == EnemyMedium.WATER) {
                    e.active = false
                    continue
                }
            }
            e.stateTimer += dt

            if (e.empDisabledTimer > 0f) {
                e.empDisabledTimer = (e.empDisabledTimer - dt).coerceAtLeast(0f)
                e.screenY -= player.forwardSpeed * 0.55f * dt
                if (e.screenY < -180f) e.active = false
                continue
            }

            if (e.spinoutTimer > 0f) {
                e.spinoutTimer = (e.spinoutTimer - dt).coerceAtLeast(0f)
                e.localX += e.vx * dt
                e.screenY -= 170f * dt
                val activeCenter = road.effectiveCenterAt(e.localX)
                val activeHalfW = road.effectiveHalfWidthAt(e.localX)
                if (abs(e.localX - activeCenter) > activeHalfW + 16f || e.spinoutTimer <= 0f && e.hp <= 0) {
                    e.active = false
                    onEnemyScored(e.kind, e.localX, e.screenY)
                    events.add(SimEvent.EnemyDestroyed(e.kind, e.localX, e.screenY))
                } else if (e.screenY < -180f) {
                    e.active = false
                }
                continue
            }

            if (e.smokeBlindTimer > 0f) {
                e.smokeBlindTimer = (e.smokeBlindTimer - dt).coerceAtLeast(0f)
                val pushDir = if (e.localX >= road.effectiveCenterAt(e.localX)) 1f else -1f
                e.localX += pushDir * 210f * dt
                e.screenY -= 120f * dt
                if (abs(e.localX - road.effectiveCenterAt(e.localX)) > road.effectiveHalfWidthAt(e.localX) + 20f) {
                    e.active = false
                    onEnemyScored(e.kind, e.localX, e.screenY)
                    events.add(SimEvent.EnemyDestroyed(e.kind, e.localX, e.screenY))
                }
                continue
            }

            when (e.kind) {
                EnemyKind.SIDE_RAMMER -> stepSideRammer(e, player, road, spdScale, dt)
                EnemyKind.BLADE_WHEEL -> stepBladeWheel(e, player, road, spdScale, dt)
                EnemyKind.MINE_DROPPER -> stepMineDropper(e, player, road, spdScale, dt)
                EnemyKind.GUNSHIP -> stepGunship(e, player, spdScale, dt)
                EnemyKind.BARREL_BARGE -> stepBarrelBarge(e, player, road, spdScale, dt)
                EnemyKind.TORPEDO_SKIFF -> stepTorpedoSkiff(e, player, road, spdScale, dt)
                EnemyKind.BOSS_GOLIATH -> stepBossGoliath(e, player, road, spdScale, dt)
                EnemyKind.BOSS_TYPHOON -> stepBossTyphoon(e, player, road, spdScale, dt)
            }

            if (!e.kind.isBoss && (e.screenY < -220f || e.screenY > despawnTopY)) {
                e.active = false
            }

            if (e.hp <= 0 && e.active) {
                e.active = false
                onEnemyScored(e.kind, e.localX, e.screenY)
                events.add(SimEvent.EnemyDestroyed(e.kind, e.localX, e.screenY))
                if (e.kind.isBoss) {
                    bossDefeated = true
                    onBossDefeated(e.kind)
                }
            }
        }

        // Step civilians
        for (c in civilians) {
            if (!c.active) continue
            if (player.boathouseMorphTimer > 0f && road.isWaterChannel != c.kind.isWatercraft) {
                c.active = false
                continue
            }
            if (c.deflectTimer > 0f) {
                c.deflectTimer = (c.deflectTimer - dt).coerceAtLeast(0f)
                c.localX += c.vx * dt
                c.vx *= 0.90f
            } else {
                val targetX = road.effectiveCenterAt(c.localX)
                c.localX += (targetX - c.localX) * 0.25f * dt
            }
            c.screenY += (c.forwardSpeed - player.forwardSpeed) * dt
            if (c.screenY < -180f || c.screenY > despawnTopY + 20f) c.active = false
        }

        // Step projectiles
        for (p in projectiles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            if (p.kind == ProjectileKind.HOMING_SAM) {
                val target = enemies.firstOrNull { it.active && it.id == p.targetEnemyId }
                    ?: findBestSamTarget(p.localX, p.screenY)?.also { p.targetEnemyId = it.id }
                if (target != null) {
                    val dx = target.localX - p.localX
                    val dy = target.screenY - p.screenY
                    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                    val desiredVx = (dx / len) * 680f
                    val desiredVy = (dy / len) * 680f
                    p.vx += (desiredVx - p.vx) * (10f * dt).coerceAtMost(1f)
                    p.vy += (desiredVy - p.vy) * (10f * dt).coerceAtMost(1f)
                }
            }
            p.localX += p.vx * dt
            p.screenY += p.vy * dt
            if (p.screenY < -160f || p.screenY > despawnTopY - 20f || abs(p.localX) > 340f) {
                p.active = false
            }
        }

        // Step hazards
        for (h in hazards) {
            if (!h.active) continue
            h.timer += dt
            if (h.kind != HazardKind.EMP_RING && h.kind != HazardKind.BOMB_RETICLE) {
                h.screenY -= player.forwardSpeed * 0.85f * dt
            } else if (h.kind == HazardKind.EMP_RING) {
                h.localX = player.localX
                h.screenY = player.screenY
                h.radius = 40f + (h.timer / h.maxTimer) * 140f
            }
            if (h.kind == HazardKind.BOMB_RETICLE || h.kind == HazardKind.ROCKFALL_ZONE) {
                if (h.timer >= h.maxTimer) {
                    // Detonate once at end of timer; collision handled in PursuitEngine before deactivation
                    if (h.timer >= h.maxTimer + 0.14f) {
                        h.active = false
                    }
                }
            } else if (h.timer >= h.maxTimer || h.screenY < -180f) {
                h.active = false
            }
        }
    }

    private fun stepSideRammer(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val targetY = player.screenY
        val dy = targetY - e.screenY
        e.vy = (dy * 2.4f).coerceIn(-220f, 240f) * spdScale
        e.screenY += e.vy * dt

        if (e.telegraphTimer > 0f) {
            e.telegraphTimer -= dt
            if (e.telegraphTimer <= 0f) {
                // Execute lateral lunge
                e.vx = e.telegraphDir * 340f * spdScale
                e.attackCooldown = 1.9f
            }
        } else {
            e.attackCooldown -= dt
            e.vx *= 0.88f
            val desiredSideX = player.localX + (if (e.localX >= player.localX) 54f else -54f)
            e.localX += (desiredSideX - e.localX) * 2.2f * dt + e.vx * dt
            if (abs(dy) < 42f && e.attackCooldown <= 0f) {
                e.telegraphTimer = 0.45f
                e.telegraphDir = if (player.localX >= e.localX) 1f else -1f
            }
        }
        clampToRoad(e, road)
    }

    private fun stepBladeWheel(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val targetY = player.screenY + 18f
        val dy = targetY - e.screenY
        e.screenY += (dy * 2.2f).coerceIn(-210f, 250f) * spdScale * dt

        if (e.telegraphTimer > 0f) {
            e.telegraphTimer -= dt
        } else {
            e.attackCooldown -= dt
            if (e.attackCooldown <= 0f) {
                e.telegraphTimer = 0.50f
                e.attackCooldown = 2.4f
            }
        }
        val huntSpeed = if (e.telegraphTimer > 0f) 210f else 150f
        val dx = player.localX - e.localX
        e.localX += dx.coerceIn(-huntSpeed * spdScale, huntSpeed * spdScale) * dt
        clampToRoad(e, road)
    }

    private fun stepMineDropper(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val desiredY = (player.screenY + 230f).coerceIn(460f, 760f)
        e.screenY += ((desiredY - e.screenY) * 2.0f).coerceIn(-200f, 220f) * spdScale * dt
        val targetX = road.centerOffsetX + sin(e.stateTimer * 1.4f) * (road.halfWidth * 0.48f)
        e.localX += (targetX - e.localX) * 2.1f * dt
        clampToRoad(e, road)

        e.attackCooldown -= dt
        if (e.attackCooldown <= 0f && e.screenY in 380f..860f) {
            e.attackCooldown = 1.8f / spdScale
            spawnHazard(HazardKind.ROAD_MINE, e.localX, e.screenY - 56f, 16f, 5.0f)
        }
    }

    private fun stepGunship(e: EnemyEntity, player: PlayerVehicleState, spdScale: Float, dt: Float) {
        if (e.passesCompleted >= 2) {
            // Retreat off-screen cleanly if player has no SAM/EMP
            e.screenY += 360f * dt
            return
        }
        val patrolY = 740f - e.passesCompleted * 120f
        e.screenY += ((patrolY - e.screenY) * 2.2f).coerceIn(-240f, 240f) * dt
        val dx = player.localX - e.localX
        e.localX += dx.coerceIn(-190f * spdScale, 190f * spdScale) * dt

        e.attackCooldown -= dt
        if (e.attackCooldown <= 0f) {
            e.passesCompleted++
            e.attackCooldown = 3.2f
            spawnHazard(
                kind = HazardKind.BOMB_RETICLE,
                localX = player.localX,
                screenY = player.screenY.coerceIn(PlayerVehicleState.MIN_SCREEN_Y, PlayerVehicleState.MAX_SCREEN_Y),
                radius = 28f, // 56 u diameter
                maxTimer = 1.1f,
            )
        }
    }

    private fun stepBarrelBarge(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val desiredY = (player.screenY + 260f).coerceIn(480f, 820f)
        e.screenY += ((desiredY - e.screenY) * 1.6f).coerceIn(-160f, 180f) * spdScale * dt
        val targetX = road.centerOffsetX + cos(e.stateTimer * 0.9f) * (road.halfWidth * 0.42f)
        e.localX += (targetX - e.localX) * 1.5f * dt
        clampToRoad(e, road)

        e.attackCooldown -= dt
        if (e.attackCooldown <= 0f) {
            e.attackCooldown = 2.0f / spdScale
            spawnHazard(HazardKind.EXPLOSIVE_BARREL, e.localX, e.screenY - 62f, 18f, 5.0f)
        }
    }

    private fun stepTorpedoSkiff(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val desiredY = (player.screenY + 240f).coerceIn(480f, 840f)
        e.screenY += ((desiredY - e.screenY) * 2.1f).coerceIn(-210f, 220f) * spdScale * dt
        val targetX = player.localX + sin(e.stateTimer * 2.3f) * 75f
        e.localX += (targetX - e.localX) * 2.4f * dt
        clampToRoad(e, road)

        e.attackCooldown -= dt
        if (e.attackCooldown <= 0f) {
            e.attackCooldown = 1.85f / spdScale
            spawnProjectile(ProjectileKind.ENEMY_TORPEDO, e.localX - 10f, e.screenY - 40f, 0f, -380f * spdScale)
            spawnProjectile(ProjectileKind.ENEMY_TORPEDO, e.localX + 10f, e.screenY - 40f, 0f, -380f * spdScale)
        }
    }

    private fun stepBossGoliath(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val desiredY = 740f
        e.screenY += ((desiredY - e.screenY) * 2.0f).coerceIn(-180f, 180f) * dt
        val hpRatio = e.hp.toFloat() / e.maxHp.toFloat()
        e.bossPhase = when {
            hpRatio > 0.66f -> 1
            hpRatio > 0.33f -> 2
            else -> 3
        }
        val sweepAmp = if (e.bossPhase == 1) 70f else 105f
        val targetX = road.centerOffsetX + sin(e.stateTimer * (0.9f + e.bossPhase * 0.35f)) * sweepAmp
        e.localX += (targetX - e.localX) * 2.2f * dt

        e.attackCooldown -= dt
        if (e.attackCooldown <= 0f) {
            when (e.bossPhase) {
                1 -> {
                    e.attackCooldown = 1.5f / spdScale
                    spawnHazard(HazardKind.ROAD_MINE, e.localX - 24f, e.screenY - 82f, 16f, 4.5f)
                    spawnHazard(HazardKind.ROAD_MINE, e.localX + 24f, e.screenY - 82f, 16f, 4.5f)
                }
                2 -> {
                    e.attackCooldown = 1.15f / spdScale
                    spawnProjectile(ProjectileKind.ENEMY_BULLET, e.localX - 30f, e.screenY - 76f, -60f, -430f * spdScale)
                    spawnProjectile(ProjectileKind.ENEMY_BULLET, e.localX + 30f, e.screenY - 76f, 60f, -430f * spdScale)
                }
                else -> {
                    e.attackCooldown = 0.95f / spdScale
                    spawnProjectile(ProjectileKind.ENEMY_BULLET, e.localX, e.screenY - 82f, 0f, -490f * spdScale)
                    spawnHazard(HazardKind.ROAD_MINE, e.localX + sin(e.stateTimer * 5f) * 32f, e.screenY - 82f, 16f, 4.0f)
                }
            }
        }
    }

    private fun stepBossTyphoon(e: EnemyEntity, player: PlayerVehicleState, road: RoadSample, spdScale: Float, dt: Float) {
        val desiredY = 740f
        e.screenY += ((desiredY - e.screenY) * 2.0f).coerceIn(-180f, 180f) * dt
        val hpRatio = e.hp.toFloat() / e.maxHp.toFloat()
        e.bossPhase = when {
            hpRatio > 0.66f -> 1
            hpRatio > 0.33f -> 2
            else -> 3
        }
        val targetX = road.centerOffsetX + sin(e.stateTimer * (1.1f + e.bossPhase * 0.3f)) * 110f
        e.localX += (targetX - e.localX) * 2.0f * dt

        e.attackCooldown -= dt
        if (e.attackCooldown <= 0f) {
            when (e.bossPhase) {
                1 -> {
                    e.attackCooldown = 1.5f / spdScale
                    spawnHazard(HazardKind.EXPLOSIVE_BARREL, e.localX - 28f, e.screenY - 82f, 18f, 4.5f)
                    spawnHazard(HazardKind.EXPLOSIVE_BARREL, e.localX + 28f, e.screenY - 82f, 18f, 4.5f)
                }
                2 -> {
                    e.attackCooldown = 1.15f / spdScale
                    spawnProjectile(ProjectileKind.ENEMY_TORPEDO, e.localX - 32f, e.screenY - 80f, -45f, -410f * spdScale)
                    spawnProjectile(ProjectileKind.ENEMY_TORPEDO, e.localX + 32f, e.screenY - 80f, 45f, -410f * spdScale)
                }
                else -> {
                    e.attackCooldown = 0.90f / spdScale
                    spawnProjectile(ProjectileKind.ENEMY_TORPEDO, e.localX, e.screenY - 84f, 0f, -450f * spdScale)
                    spawnHazard(
                        HazardKind.BOMB_RETICLE,
                        player.localX,
                        player.screenY.coerceIn(PlayerVehicleState.MIN_SCREEN_Y, PlayerVehicleState.MAX_SCREEN_Y),
                        28f,
                        1.05f,
                    )
                }
            }
        }
    }

    private fun clampToRoad(e: EnemyEntity, road: RoadSample) {
        val c = road.effectiveCenterAt(e.localX)
        val hw = (road.effectiveHalfWidthAt(e.localX) - e.kind.halfWidth).coerceAtLeast(24f)
        e.localX = e.localX.coerceIn(c - hw, c + hw)
    }

    companion object {
        const val MAX_ENEMIES = 16
        const val MAX_CIVILIANS = 12
        const val MAX_PROJECTILES = 64
        const val MAX_HAZARDS = 24
    }
}
