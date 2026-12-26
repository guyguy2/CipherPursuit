package com.happypuppy.cipherpursuit.sim

import kotlin.math.abs
import kotlin.math.min

/**
 * Fixed-timestep accumulator ensuring identical arcade physics on 60 Hz, 90 Hz,
 * and 120 Hz displays while preventing tunneling after app pauses.
 */
class FixedTimestepDriver(
    private val stepSeconds: Float = STEP_SECONDS,
    private val maxFrameDelta: Float = MAX_FRAME_DELTA,
    private val maxSubStepsPerFrame: Int = MAX_SUBSTEPS,
) {
    private var accumulator: Float = 0f

    fun advance(rawDeltaSeconds: Float, onFixedStep: (dt: Float) -> Unit): Int {
        val clamped = min(rawDeltaSeconds.coerceAtLeast(0f), maxFrameDelta)
        accumulator += clamped
        var steps = 0
        while (accumulator >= stepSeconds && steps < maxSubStepsPerFrame) {
            onFixedStep(stepSeconds)
            accumulator -= stepSeconds
            steps++
        }
        if (steps == maxSubStepsPerFrame) {
            accumulator = 0f
        }
        return steps
    }

    fun reset() {
        accumulator = 0f
    }

    companion object {
        const val STEP_SECONDS = 1f / 60f
        const val MAX_FRAME_DELTA = 0.05f
        const val MAX_SUBSTEPS = 4
    }
}

/**
 * Pure-Kotlin game simulation engine for Cipher Pursuit.
 * Contains ZERO android.* / androidx.* / com.badlogic.gdx.* imports.
 */
class PursuitEngine {
    var phase: GamePhase = GamePhase.READY
        private set
    var gameMode: GameMode = GameMode.ENDLESS
        private set
    var activeContract: ContractSpec? = null
        private set

    var chassis: ChassisSpec = ChassisSpec.CIPHER_7
        private set
    var difficulty: DifficultyMode = DifficultyMode.AGENT
        private set
    var autoFireEnabled: Boolean = true

    var slotAGadget: GadgetType = GadgetType.HOMING_SAM
        private set
    var slotBGadget: GadgetType = GadgetType.OIL_SLICK
        private set
    var slotAAmmo: Int = 3
        private set
    var slotBAmmo: Int = 4
        private set
    var slotACooldown: Float = 0f
        private set
    var slotBCooldown: Float = 0f

    var score: Int = 0
        private set
    var highScore: Int = 0
        private set
    var worldDist: Float = 0f
        private set
    var elapsedTime: Float = 0f
        private set
    var threatLevel: Int = 1
        private set
    var comboMultiplier: Int = 1
        private set
    var comboStepCount: Int = 0
        private set
    var comboTimer: Float = 0f
        private set
    var noPointsTimer: Float = 0f
        private set
    var enemiesDestroyedCount: Int = 0
        private set
    var civilianPenaltiesCount: Int = 0
        private set
    var starsEarned: Int = 0
        private set
    var lastBossSectorIndex: Int = 0
        private set
    var viewportWorldHeight: Float = 960f
        private set

    fun setViewportWorldHeight(worldHeight: Float) {
        val clamped = worldHeight.coerceAtLeast(960f)
        viewportWorldHeight = clamped
        director.viewportWorldHeight = clamped
    }

    val roadTrack = RoadTrack()
    val player = PlayerVehicleState()
    val weaponsRig = WeaponsRigState()
    val director = EnemyDirector()
    val rng = DeterministicRng()
    val currentRoadSample = RoadSample()

    val particles = Array(MAX_PARTICLES) { ParticleCue() }
    private var particleCursor = 0
    private val pendingEvents = ArrayList<SimEvent>(24)
    private val timestep = FixedTimestepDriver()
    private var distanceScoreCarry: Float = 0f

    // Per-frame input state
    private var steerInput: Float = 0f
    private var throttleInput: Float = 0f
    private var inputHeld: Boolean = false
    private var manualFireHeld: Boolean = false
    private var pendingDirectSteerDeltaX: Float = 0f

    private var lastForkWarningDist: Float = -1000f
    private var lastIceWarningDist: Float = -1000f

    fun configureLoadout(
        chassis: ChassisSpec,
        slotA: GadgetType,
        slotB: GadgetType,
        autoFire: Boolean,
        difficulty: DifficultyMode,
        savedHighScore: Int,
    ) {
        this.chassis = chassis
        this.slotAGadget = slotA
        this.slotBGadget = slotB
        this.autoFireEnabled = autoFire
        this.difficulty = difficulty
        if (savedHighScore > highScore) highScore = savedHighScore
    }

    fun startContract(contractId: Int, customSeed: Long? = null) {
        val spec = ContractCatalog.byId(contractId)
        gameMode = GameMode.CONTRACT
        activeContract = spec
        val seed = customSeed ?: (0x710000L + spec.id * 104729L)
        resetRun(seed = seed, startBiome = spec.biome, preSpawnRig = spec.preSpawnRigAtSeconds)
    }

    fun startEndless(seed: Long = DeterministicRng.DEFAULT_SEED, startBiome: Biome = Biome.METRO_EXPRESSWAY) {
        gameMode = GameMode.ENDLESS
        activeContract = null
        resetRun(seed = seed, startBiome = startBiome, preSpawnRig = null)
    }

    private fun resetRun(seed: Long, startBiome: Biome, preSpawnRig: Float?) {
        rng.reseed(seed)
        if (gameMode == GameMode.CONTRACT) {
            roadTrack.configureContract(activeContract!!)
        } else {
            roadTrack.configureEndless(seed, startBiome)
        }
        player.reset(chassis)
        weaponsRig.reset(preSpawnRig)
        director.reset()

        slotAAmmo = slotAGadget.maxAmmoFor(chassis)
        slotBAmmo = slotBGadget.maxAmmoFor(chassis)
        slotACooldown = 0f
        slotBCooldown = 0f

        score = 0
        worldDist = 0f
        elapsedTime = 0f
        threatLevel = 1
        comboMultiplier = 1
        comboStepCount = 0
        comboTimer = 0f
        noPointsTimer = 0f
        enemiesDestroyedCount = 0
        civilianPenaltiesCount = 0
        starsEarned = 0
        lastBossSectorIndex = 0
        distanceScoreCarry = 0f
        lastForkWarningDist = -1000f
        lastIceWarningDist = -1000f

        steerInput = 0f
        throttleInput = 0f
        inputHeld = false
        manualFireHeld = false
        pendingDirectSteerDeltaX = 0f

        for (p in particles) p.active = false
        pendingEvents.clear()
        timestep.reset()
        roadTrack.sampleAt(0f, currentRoadSample)
        phase = GamePhase.PLAYING
    }

    fun pauseIfPlaying() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            timestep.reset()
        }
    }

    fun resumeIfPaused() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun returnToReady() {
        phase = GamePhase.READY
        timestep.reset()
    }

    fun setControlInputs(steer: Float, throttle: Float, held: Boolean, manualFire: Boolean) {
        steerInput = steer.coerceIn(-1f, 1f)
        throttleInput = throttle.coerceIn(-1f, 1f)
        inputHeld = held
        manualFireHeld = manualFire
    }

    fun addDirectSteerDelta(deltaWorldX: Float) {
        pendingDirectSteerDeltaX = (pendingDirectSteerDeltaX + deltaWorldX).coerceIn(-220f, 220f)
    }

    fun swapSlotGadget(isSlotA: Boolean, newGadget: GadgetType) {
        if (isSlotA) {
            slotAGadget = newGadget
            slotAAmmo = newGadget.maxAmmoFor(chassis)
            slotACooldown = 0f
        } else {
            slotBGadget = newGadget
            slotBAmmo = newGadget.maxAmmoFor(chassis)
            slotBCooldown = 0f
        }
        if (weaponsRig.phase == WeaponsRigPhase.DOCKING) {
            weaponsRig.baySwapUsed = true
        }
    }

    fun activateGadgetSlotA(): Boolean = activateGadget(isSlotA = true)

    fun activateGadgetSlotB(): Boolean = activateGadget(isSlotA = false)

    private fun activateGadget(isSlotA: Boolean): Boolean {
        if (phase != GamePhase.PLAYING || weaponsRig.phase == WeaponsRigPhase.DOCKING) return false
        val type = if (isSlotA) slotAGadget else slotBGadget
        val ammo = if (isSlotA) slotAAmmo else slotBAmmo
        val cd = if (isSlotA) slotACooldown else slotBCooldown
        if (ammo <= 0 || cd > 0f) return false

        if (isSlotA) {
            slotAAmmo--
            slotACooldown = type.cooldownFor(chassis)
        } else {
            slotBAmmo--
            slotBCooldown = type.cooldownFor(chassis)
        }

        triggerGadgetEffect(type)
        pendingEvents.add(SimEvent.GadgetActivated(type))
        return true
    }

    private fun triggerGadgetEffect(type: GadgetType) {
        when (type) {
            GadgetType.OIL_SLICK -> {
                director.spawnHazard(
                    kind = HazardKind.OIL_POOL,
                    localX = player.localX,
                    screenY = player.screenY - 56f,
                    radius = 28f, // 48x68 zone
                    maxTimer = 4.2f,
                )
            }
            GadgetType.SMOKE_SCREEN -> {
                player.smokeActiveTimer = 1.8f
                director.spawnHazard(
                    kind = HazardKind.SMOKE_CLOUD,
                    localX = player.localX,
                    screenY = player.screenY - 64f,
                    radius = 52f,
                    maxTimer = 1.8f,
                )
            }
            GadgetType.HOMING_SAM -> {
                val target = director.findBestSamTarget(player.localX, player.screenY)
                val targetId = target?.id ?: -1
                director.spawnProjectile(
                    kind = ProjectileKind.HOMING_SAM,
                    localX = player.localX - 12f,
                    screenY = player.screenY + 30f,
                    vx = -65f,
                    vy = 540f,
                    targetEnemyId = targetId,
                )
                director.spawnProjectile(
                    kind = ProjectileKind.HOMING_SAM,
                    localX = player.localX + 12f,
                    screenY = player.screenY + 30f,
                    vx = 65f,
                    vy = 540f,
                    targetEnemyId = targetId,
                )
            }
            GadgetType.EMP_BURST -> {
                director.spawnHazard(
                    kind = HazardKind.EMP_RING,
                    localX = player.localX,
                    screenY = player.screenY,
                    radius = 40f,
                    maxTimer = 0.38f,
                )
                // Instant 160 u shockwave
                val empRadius = 160f
                for (h in director.hazards) {
                    if (!h.active) continue
                    if (h.kind == HazardKind.ROAD_MINE || h.kind == HazardKind.EXPLOSIVE_BARREL || h.kind == HazardKind.BOMB_RETICLE) {
                        val dx = h.localX - player.localX
                        val dy = h.screenY - player.screenY
                        if (dx * dx + dy * dy <= empRadius * empRadius) {
                            h.active = false
                        }
                    }
                }
                for (p in director.projectiles) {
                    if (!p.active) continue
                    if (p.kind == ProjectileKind.ENEMY_BULLET || p.kind == ProjectileKind.ENEMY_TORPEDO) {
                        val dx = p.localX - player.localX
                        val dy = p.screenY - player.screenY
                        if (dx * dx + dy * dy <= empRadius * empRadius) {
                            p.active = false
                        }
                    }
                }
                for (e in director.enemies) {
                    if (!e.active) continue
                    val dx = e.localX - player.localX
                    val dy = e.screenY - player.screenY
                    if (dx * dx + dy * dy <= empRadius * empRadius) {
                        if (e.kind == EnemyKind.GUNSHIP) {
                            e.hp -= 2
                            pendingEvents.add(SimEvent.EnemyHit(e.kind))
                        } else if (!e.kind.isBoss) {
                            e.empDisabledTimer = 1.5f
                        } else {
                            e.hp -= 2
                            pendingEvents.add(SimEvent.EnemyHit(e.kind))
                        }
                    }
                }
            }
            GadgetType.NITRO_SHIELD -> {
                player.nitroTimer = 2.8f
                player.invulnTimer = player.invulnTimer.coerceAtLeast(2.8f)
            }
        }
    }

    fun stepFrame(rawDeltaSeconds: Float): Int {
        if (phase != GamePhase.PLAYING) return 0
        return timestep.advance(rawDeltaSeconds) { dt ->
            if (phase == GamePhase.PLAYING) {
                stepFixed(dt)
            }
        }
    }

    private val ammoScratch = IntArray(2)

    private fun stepFixed(dt: Float) {
        elapsedTime += dt
        if (slotACooldown > 0f) slotACooldown = (slotACooldown - dt).coerceAtLeast(0f)
        if (slotBCooldown > 0f) slotBCooldown = (slotBCooldown - dt).coerceAtLeast(0f)
        if (noPointsTimer > 0f) noPointsTimer = (noPointsTimer - dt).coerceAtLeast(0f)

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                comboMultiplier = 1
                comboStepCount = 0
            }
        }

        // Advance world distance
        val deltaDist = player.forwardSpeed * dt
        worldDist += deltaDist
        roadTrack.updateEndlessProgress(worldDist, player.localX)
        roadTrack.sampleAt(worldDist, currentRoadSample)

        // Update Threat Level in Endless
        threatLevel = if (gameMode == GameMode.ENDLESS) {
            ContractCatalog.computeEndlessThreatLevel(worldDist)
        } else {
            (1 + ((activeContract?.id ?: 1) - 1) / 3).coerceIn(1, 5)
        }

        // Warnings
        if (roadTrack.isForkGantryAhead(worldDist) && worldDist - lastForkWarningDist > 1000f) {
            lastForkWarningDist = worldDist
            pendingEvents.add(SimEvent.ForkWarning)
        }
        if (roadTrack.isIceAhead(worldDist) && worldDist - lastIceWarningDist > 1200f) {
            lastIceWarningDist = worldDist
            pendingEvents.add(SimEvent.IceWarning)
        }

        // Step Player
        val directDx = pendingDirectSteerDeltaX
        pendingDirectSteerDeltaX = 0f
        VehiclePhysics.stepPlayer(
            player = player,
            chassis = chassis,
            road = currentRoadSample,
            steerInput = steerInput,
            throttleInput = throttleInput,
            inputActive = inputHeld,
            dt = dt,
            events = pendingEvents,
            directSteerDeltaX = directDx,
        )

        // Step Weapons Rig
        ammoScratch[0] = slotAAmmo
        ammoScratch[1] = slotBAmmo
        val docked = VehiclePhysics.stepWeaponsRig(
            rig = weaponsRig,
            player = player,
            road = currentRoadSample,
            chassis = chassis,
            slotAAmmo = ammoScratch,
            dt = dt,
            events = pendingEvents,
            viewportWorldHeight = viewportWorldHeight,
        )
        if (docked) {
            slotAAmmo = slotAGadget.maxAmmoFor(chassis)
            slotBAmmo = slotBGadget.maxAmmoFor(chassis)
            slotACooldown = 0f
            slotBCooldown = 0f
        }

        // Primary Twin Autocannon fire
        val shouldFire = if (autoFireEnabled) true else manualFireHeld
        if (shouldFire && !player.cannonOverheated && weaponsRig.phase != WeaponsRigPhase.DOCKING &&
            player.cannonFireCooldown <= 0f
        ) {
            val fireInterval = if (autoFireEnabled) 0.22f else 0.16f
            player.cannonFireCooldown = fireInterval
            player.cannonHeat = (player.cannonHeat + 0.08f * chassis.cannonHeatRate).coerceAtMost(1f)
            if (player.cannonHeat >= 1f) {
                player.cannonOverheated = true
            }
            val cannonVx = (player.vx * 0.35f).coerceIn(-160f, 160f)
            director.spawnProjectile(ProjectileKind.PLAYER_CANNON, player.localX - 9f, player.screenY + 38f, cannonVx, 920f)
            director.spawnProjectile(ProjectileKind.PLAYER_CANNON, player.localX + 9f, player.screenY + 38f, cannonVx, 920f)
            pendingEvents.add(SimEvent.CannonFired)
        }

        // Boss Triggers
        val spec = activeContract
        if (spec != null && spec.bossKind != null && !director.bossSpawned &&
            worldDist >= spec.targetDistance * 0.76f
        ) {
            director.bossSpawned = true
            director.spawnEnemy(spec.bossKind, currentRoadSample.centerOffsetX, director.bossSpawnTopY, difficulty)
            pendingEvents.add(SimEvent.BossAlert)
        } else if (gameMode == GameMode.ENDLESS) {
            val sectorIndex = (worldDist / 12_000f).toInt()
            if (sectorIndex > 0 && sectorIndex % 5 == 0 && sectorIndex > lastBossSectorIndex && !director.hasActiveBoss()) {
                lastBossSectorIndex = sectorIndex
                val bossKind = if (currentRoadSample.isWaterChannel) EnemyKind.BOSS_TYPHOON else EnemyKind.BOSS_GOLIATH
                director.spawnEnemy(bossKind, currentRoadSample.centerOffsetX, director.bossSpawnTopY, difficulty)
                pendingEvents.add(SimEvent.BossAlert)
            }
        }

        // Step Spawners & Entities
        director.stepSpawners(
            road = currentRoadSample,
            player = player,
            rig = weaponsRig,
            threatLevel = threatLevel,
            contract = spec,
            difficulty = difficulty,
            rng = rng,
            dt = dt,
            events = pendingEvents,
        )

        director.stepEntities(
            player = player,
            road = currentRoadSample,
            difficulty = difficulty,
            dt = dt,
            events = pendingEvents,
            onEnemyScored = { kind, x, y ->
                enemiesDestroyedCount++
                awardPoints(kind.scoreValue)
                advanceCombo()
                spawnParticles(x, y, count = if (kind.isBoss) 14 else 7, kind = 1)
            },
            onBossDefeated = { _ ->
                if (gameMode == GameMode.ENDLESS) {
                    // Reward pre-resupply after endless boss
                    weaponsRig.cooldownTimer = 3f
                }
            },
        )

        // Resolve Collisions & Near-Misses
        resolveCombatAndCollisions()

        // Distance Scoring
        val distPtsPer100u = if (player.mode == VehicleMode.HYDROFOIL) 15f else 10f
        distanceScoreCarry += (deltaDist / 100f) * distPtsPer100u
        if (distanceScoreCarry >= 1f) {
            val whole = distanceScoreCarry.toInt()
            distanceScoreCarry -= whole.toFloat()
            awardPoints(whole)
        }

        // Step pooled particles
        for (p in particles) {
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
            } else {
                p.localX += p.vx * dt
                p.screenY += p.vy * dt
            }
        }

        // Check End Conditions
        if (player.armor <= 0) {
            phase = GamePhase.GAME_OVER
            timestep.reset()
            pendingEvents.add(SimEvent.GameOver(score))
            return
        }

        if (spec != null && worldDist >= spec.targetDistance) {
            val bossClear = spec.bossKind == null || director.bossDefeated
            if (bossClear) {
                starsEarned = computeContractStars(spec)
                phase = GamePhase.LEVEL_COMPLETE
                timestep.reset()
                pendingEvents.add(SimEvent.LevelComplete(starsEarned, score))
            }
        }
    }

    private fun resolveCombatAndCollisions() {
        val playerHalfW = chassis.hitboxWidth * 0.5f
        val playerHalfH = 44f

        // 1. Projectiles vs Enemies & Civilians & Player
        for (p in director.projectiles) {
            if (!p.active) continue
            if (p.kind == ProjectileKind.PLAYER_CANNON || p.kind == ProjectileKind.HOMING_SAM) {
                // Vs Enemies
                var hit = false
                for (e in director.enemies) {
                    if (!e.active) continue
                    if (e.kind == EnemyKind.GUNSHIP && p.kind == ProjectileKind.PLAYER_CANNON) {
                        // Gunship is immune to road cannons!
                        continue
                    }
                    if (abs(p.localX - e.localX) <= e.kind.halfWidth + 8f &&
                        abs(p.screenY - e.screenY) <= e.kind.halfHeight + 10f
                    ) {
                        p.active = false
                        hit = true
                        // Mine-dropper rear armor deflects straight front cannon bullets
                        val isRearArmoredDeflect = e.kind == EnemyKind.MINE_DROPPER &&
                            p.kind == ProjectileKind.PLAYER_CANNON &&
                            abs(p.vx) < 35f &&
                            p.screenY < e.screenY
                        if (isRearArmoredDeflect) {
                            pendingEvents.add(SimEvent.ArmorClang)
                            spawnParticles(p.localX, p.screenY, count = 3, kind = 0)
                        } else {
                            val dmg = if (p.kind == ProjectileKind.HOMING_SAM) 3 else 1
                            e.hp -= dmg
                            pendingEvents.add(SimEvent.EnemyHit(e.kind))
                            spawnParticles(p.localX, p.screenY, count = 3, kind = 0)
                            if (e.hp <= 0) {
                                e.active = false
                                enemiesDestroyedCount++
                                awardPoints(e.kind.scoreValue)
                                advanceCombo()
                                pendingEvents.add(SimEvent.EnemyDestroyed(e.kind, e.localX, e.screenY))
                                spawnParticles(e.localX, e.screenY, count = if (e.kind.isBoss) 14 else 7, kind = 1)
                                if (e.kind.isBoss) director.bossDefeated = true
                            }
                        }
                        break
                    }
                }
                if (hit) continue

                // Vs Civilians (player cannon can hit civilians!)
                if (p.kind == ProjectileKind.PLAYER_CANNON) {
                    for (c in director.civilians) {
                        if (!c.active) continue
                        if (abs(p.localX - c.localX) <= c.kind.halfWidth + 4f &&
                            abs(p.screenY - c.screenY) <= c.kind.halfHeight + 6f
                        ) {
                            p.active = false
                            c.active = false
                            triggerCivilianPenalty(c.localX, c.screenY)
                            break
                        }
                    }
                }
            } else {
                // Enemy bullet / torpedo vs Player
                if (weaponsRig.phase != WeaponsRigPhase.DOCKING &&
                    abs(p.localX - player.localX) <= playerHalfW + 6f &&
                    abs(p.screenY - player.screenY) <= playerHalfH + 6f
                ) {
                    p.active = false
                    VehiclePhysics.applyPlayerDamage(player, 1, pendingEvents)
                }
            }
        }

        // 2. Player vs Enemies & Near-Misses
        for (e in director.enemies) {
            if (!e.active || e.kind == EnemyKind.GUNSHIP) continue
            val dx = player.localX - e.localX
            val dy = player.screenY - e.screenY
            val overlapX = playerHalfW + e.kind.halfWidth
            val overlapY = playerHalfH + e.kind.halfHeight
            if (abs(dx) < overlapX && abs(dy) < overlapY) {
                if (player.nitroTimer > 0f && !e.kind.isBoss) {
                    // Nitro Shield obliterates regular interceptors on contact!
                    e.active = false
                    enemiesDestroyedCount++
                    awardPoints(e.kind.scoreValue)
                    advanceCombo()
                    pendingEvents.add(SimEvent.EnemyDestroyed(e.kind, e.localX, e.screenY))
                    spawnParticles(e.localX, e.screenY, count = 8, kind = 1)
                } else {
                    val pushDir = if (dx >= 0f) 1f else -1f
                    player.localX += pushDir * 14f
                    player.vx = pushDir * 180f
                    e.localX -= pushDir * 14f * chassis.ramMass
                    e.vx = -pushDir * 240f * chassis.ramMass
                    if (e.kind == EnemyKind.SIDE_RAMMER && chassis.ramMass >= 1.3f) {
                        // Bastion-R8 heavy ramming mass damages Side-Rammer
                        e.hp -= 1
                    }
                    VehiclePhysics.applyPlayerDamage(player, 1, pendingEvents)
                }
            } else if (!e.nearMissAwarded && abs(dy) < overlapY && abs(dx) in overlapX..(overlapX + 16f) &&
                player.forwardSpeed >= 460f
            ) {
                e.nearMissAwarded = true
                advanceCombo()
                awardPoints(50)
                pendingEvents.add(SimEvent.NearMiss)
            }
        }

        // 3. Player vs Civilians
        for (c in director.civilians) {
            if (!c.active) continue
            val dx = player.localX - c.localX
            val dy = player.screenY - c.screenY
            val overlapX = playerHalfW + c.kind.halfWidth
            val overlapY = playerHalfH + c.kind.halfHeight
            if (abs(dx) < overlapX && abs(dy) < overlapY && weaponsRig.phase != WeaponsRigPhase.DOCKING) {
                if (player.nitroTimer > 0f) {
                    // Nitro Shield harmless magnetic deflection ("CIVILIAN CLEAR")
                    if (c.deflectTimer <= 0f) {
                        c.deflectTimer = 0.25f
                        val pushDir = if (c.localX >= player.localX) 1f else -1f
                        c.vx = pushDir * 260f
                        pendingEvents.add(SimEvent.CivilianDeflected)
                    }
                } else {
                    c.active = false
                    triggerCivilianPenalty(c.localX, c.screenY)
                }
            } else if (!c.nearMissAwarded && abs(dy) < overlapY && abs(dx) in overlapX..(overlapX + 16f) &&
                player.forwardSpeed >= 460f
            ) {
                c.nearMissAwarded = true
                advanceCombo()
                awardPoints(40)
                pendingEvents.add(SimEvent.NearMiss)
            }
        }

        // 4. Hazards vs Enemies & Player
        for (h in director.hazards) {
            if (!h.active) continue
            when (h.kind) {
                HazardKind.OIL_POOL -> {
                    for (e in director.enemies) {
                        if (!e.active || e.kind == EnemyKind.GUNSHIP || e.kind.isBoss || e.spinoutTimer > 0f) continue
                        if (abs(e.localX - h.localX) <= h.radius + e.kind.halfWidth &&
                            abs(e.screenY - h.screenY) <= 34f + e.kind.halfHeight
                        ) {
                            e.spinoutTimer = 1.6f
                            e.vx = if (e.localX >= currentRoadSample.effectiveCenterAt(e.localX)) 240f else -240f
                            e.hp = 0
                        }
                    }
                }
                HazardKind.SMOKE_CLOUD -> {
                    for (e in director.enemies) {
                        if (!e.active || e.kind == EnemyKind.GUNSHIP || e.kind.isBoss || e.smokeBlindTimer > 0f) continue
                        if (abs(e.localX - h.localX) <= h.radius + e.kind.halfWidth &&
                            abs(e.screenY - h.screenY) <= h.radius + e.kind.halfHeight
                        ) {
                            e.smokeBlindTimer = 1.6f
                        }
                    }
                }
                HazardKind.ROAD_MINE, HazardKind.EXPLOSIVE_BARREL -> {
                    if (weaponsRig.phase != WeaponsRigPhase.DOCKING &&
                        abs(player.localX - h.localX) <= playerHalfW + h.radius * 0.8f &&
                        abs(player.screenY - h.screenY) <= playerHalfH + h.radius * 0.8f
                    ) {
                        h.active = false
                        VehiclePhysics.applyPlayerDamage(player, 1, pendingEvents)
                        spawnParticles(h.localX, h.screenY, count = 8, kind = 1)
                    }
                }
                HazardKind.BOMB_RETICLE, HazardKind.ROCKFALL_ZONE -> {
                    if (h.timer >= h.maxTimer && weaponsRig.phase != WeaponsRigPhase.DOCKING) {
                        val dx = player.localX - h.localX
                        val dy = player.screenY - h.screenY
                        val hitDist = h.radius + playerHalfW * 0.7f
                        if (dx * dx + dy * dy <= hitDist * hitDist) {
                            h.active = false
                            VehiclePhysics.applyPlayerDamage(player, 1, pendingEvents)
                            spawnParticles(h.localX, h.screenY, count = 8, kind = 1)
                        }
                    }
                }
                HazardKind.EMP_RING -> Unit
            }
        }
    }

    private fun triggerCivilianPenalty(x: Float, y: Float) {
        noPointsTimer = CIVILIAN_PENALTY_DURATION
        comboMultiplier = 1
        comboStepCount = 0
        comboTimer = 0f
        civilianPenaltiesCount++
        pendingEvents.add(SimEvent.CivilianPenalty)
        spawnParticles(x, y, count = 6, kind = 1)
    }

    private fun awardPoints(basePoints: Int) {
        if (noPointsTimer > 0f) return
        score += basePoints * comboMultiplier
        if (score > highScore) {
            highScore = score
        }
    }

    private fun advanceCombo() {
        if (noPointsTimer > 0f) return
        comboStepCount++
        comboTimer = COMBO_DECAY_DURATION
        comboMultiplier = when {
            comboStepCount >= 6 -> 8
            comboStepCount >= 4 -> 5
            comboStepCount >= 2 -> 3
            comboStepCount >= 1 -> 2
            else -> 1
        }
    }

    fun computeContractStars(spec: ContractSpec): Int {
        var stars = 1
        if (score >= spec.scoreTargetFor2Stars) {
            stars = 2
            if (civilianPenaltiesCount == 0) {
                stars = 3
            }
        }
        return stars
    }

    private fun spawnParticles(x: Float, y: Float, count: Int, kind: Int) {
        for (i in 0 until count) {
            val p = particles[particleCursor]
            particleCursor = (particleCursor + 1) % MAX_PARTICLES
            p.active = true
            p.localX = x
            p.screenY = y
            p.vx = rng.nextRange(-180f, 180f)
            p.vy = rng.nextRange(-180f, 180f)
            p.life = 0f
            p.maxLife = rng.nextRange(0.22f, 0.45f)
            p.size = if (kind == 1) rng.nextRange(6f, 12f) else rng.nextRange(3f, 6f)
            p.kind = kind
        }
    }

    fun drainEvents(out: MutableList<SimEvent>) {
        if (pendingEvents.isEmpty()) return
        out.addAll(pendingEvents)
        pendingEvents.clear()
    }

    companion object {
        const val CIVILIAN_PENALTY_DURATION = 4.0f
        const val COMBO_DECAY_DURATION = 4.5f
        const val MAX_PARTICLES = 64
    }
}
