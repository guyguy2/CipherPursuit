package com.happypuppy.cipherpursuit.sim

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

class PlayerVehicleState {
    var localX: Float = 0f
    var screenY: Float = CRUISE_SCREEN_Y
    var vx: Float = 0f
    var forwardSpeed: Float = CRUISE_SPEED
    var targetSpeed: Float = CRUISE_SPEED
    var mode: VehicleMode = VehicleMode.SUPERCAR
    var gear: ThrottleGear = ThrottleGear.CRUISE
    var armor: Int = 3
    var maxArmor: Int = 3
    var invulnTimer: Float = 0f
    var spinoutTimer: Float = 0f
    var nitroTimer: Float = 0f
    var smokeActiveTimer: Float = 0f
    var cannonHeat: Float = 0f
    var cannonOverheated: Boolean = false
    var cannonFireCooldown: Float = 0f
    var boathouseMorphTimer: Float = 0f
    var barrierBounceCooldown: Float = 0f
    var rigPushCooldown: Float = 0f
    var offRoadRumbleTimer: Float = 0f
    var steeringActive: Boolean = false
    var cruiseDecayActive: Boolean = false
    var cruiseDecayElapsed: Float = 0f
    var cruiseDecayStartSpeed: Float = CRUISE_SPEED

    fun reset(chassis: ChassisSpec) {
        localX = 0f
        screenY = CRUISE_SCREEN_Y
        vx = 0f
        forwardSpeed = CRUISE_SPEED
        targetSpeed = CRUISE_SPEED
        mode = VehicleMode.SUPERCAR
        gear = ThrottleGear.CRUISE
        maxArmor = chassis.maxArmor
        armor = chassis.maxArmor
        invulnTimer = 0f
        spinoutTimer = 0f
        nitroTimer = 0f
        smokeActiveTimer = 0f
        cannonHeat = 0f
        cannonOverheated = false
        cannonFireCooldown = 0f
        boathouseMorphTimer = 0f
        barrierBounceCooldown = 0f
        rigPushCooldown = 0f
        offRoadRumbleTimer = 0f
        steeringActive = false
        cruiseDecayActive = false
        cruiseDecayElapsed = 0f
        cruiseDecayStartSpeed = CRUISE_SPEED
    }

    companion object {
        const val LOW_SPEED = 264f
        const val CRUISE_SPEED = 480f
        const val OVERDRIVE_SPEED = 696f
        const val NITRO_SPEED = 744f
        const val CRUISE_DECAY_DURATION = 0.35f
        const val MIN_SCREEN_Y = 280f
        const val CRUISE_SCREEN_Y = 320f
        const val MAX_SCREEN_Y = 410f
    }
}

class WeaponsRigState {
    var phase: WeaponsRigPhase = WeaponsRigPhase.INACTIVE
    var localX: Float = 130f
    var screenY: Float = -180f
    var timer: Float = 0f
    var cooldownTimer: Float = 18f
    var rampOpen: Boolean = false
    var baySwapUsed: Boolean = false

    val rampCenterX: Float get() = localX
    val rampCenterY: Float get() = screenY - RAMP_OFFSET_Y

    fun reset(preSpawnDelay: Float?) {
        phase = WeaponsRigPhase.INACTIVE
        localX = 130f
        screenY = -180f
        timer = 0f
        cooldownTimer = preSpawnDelay ?: REGULAR_SPAWN_INTERVAL
        rampOpen = false
        baySwapUsed = false
    }

    companion object {
        const val REGULAR_SPAWN_INTERVAL = 45f
        const val CAB_HALF_WIDTH = 30f
        const val CAB_HALF_HEIGHT = 76f
        const val RAMP_OFFSET_Y = 86f
        const val RAMP_HALF_WIDTH = 26f // 52 u total
        const val RAMP_HALF_LENGTH = 32f // 64 u total
        const val DOCK_DURATION = 1.2f
        const val EXIT_INVULN_DURATION = 0.8f
        const val CRUISING_TARGET_Y = 460f // 140 u ahead of cruise player (320 u)
        const val MAX_DOCK_LATERAL_VX = 150f
    }
}

/**
 * Pure-Kotlin vehicle lateral & longitudinal physics, ice/water/shoulder traction,
 * barrier & divider deflection, and Vanguard Weapons Rig docking.
 */
object VehiclePhysics {

    fun stepPlayer(
        player: PlayerVehicleState,
        chassis: ChassisSpec,
        road: RoadSample,
        steerInput: Float,
        throttleInput: Float, // -1 (Low) .. 0 (Cruise) .. +1 (Overdrive)
        inputActive: Boolean,
        dt: Float,
        events: MutableList<SimEvent>,
        directSteerDeltaX: Float = 0f,
    ) {
        if (player.invulnTimer > 0f) player.invulnTimer = (player.invulnTimer - dt).coerceAtLeast(0f)
        if (player.spinoutTimer > 0f) player.spinoutTimer = (player.spinoutTimer - dt).coerceAtLeast(0f)
        if (player.nitroTimer > 0f) player.nitroTimer = (player.nitroTimer - dt).coerceAtLeast(0f)
        if (player.smokeActiveTimer > 0f) player.smokeActiveTimer = (player.smokeActiveTimer - dt).coerceAtLeast(0f)
        if (player.boathouseMorphTimer > 0f) player.boathouseMorphTimer = (player.boathouseMorphTimer - dt).coerceAtLeast(0f)
        if (player.barrierBounceCooldown > 0f) player.barrierBounceCooldown = (player.barrierBounceCooldown - dt).coerceAtLeast(0f)
        if (player.rigPushCooldown > 0f) player.rigPushCooldown = (player.rigPushCooldown - dt).coerceAtLeast(0f)
        if (player.cannonFireCooldown > 0f) player.cannonFireCooldown = (player.cannonFireCooldown - dt).coerceAtLeast(0f)

        // Cannon heat dissipation
        player.cannonHeat = (player.cannonHeat - 0.34f * dt).coerceAtLeast(0f)
        if (player.cannonOverheated && player.cannonHeat <= 0.25f) {
            player.cannonOverheated = false
        }

        // Boathouse mode transitions
        val desiredMode = if (road.isWaterChannel) VehicleMode.HYDROFOIL else VehicleMode.SUPERCAR
        if (desiredMode != player.mode) {
            player.mode = desiredMode
            player.boathouseMorphTimer = 1.0f
            events.add(SimEvent.BoathouseMorph(desiredMode))
        }

        // Smooth speed modulation and cruise decay on finger lift
        if (player.nitroTimer > 0f) {
            player.targetSpeed = PlayerVehicleState.NITRO_SPEED
            player.forwardSpeed = moveToward(player.forwardSpeed, player.targetSpeed, 1400f * dt)
            player.cruiseDecayActive = false
        } else if (inputActive) {
            player.steeringActive = true
            player.cruiseDecayActive = false
            val clampedThrottle = throttleInput.coerceIn(-1f, 1f)
            player.targetSpeed = if (clampedThrottle >= 0f) {
                PlayerVehicleState.CRUISE_SPEED +
                    (PlayerVehicleState.OVERDRIVE_SPEED - PlayerVehicleState.CRUISE_SPEED) * clampedThrottle
            } else {
                PlayerVehicleState.CRUISE_SPEED +
                    (PlayerVehicleState.CRUISE_SPEED - PlayerVehicleState.LOW_SPEED) * clampedThrottle
            }
            player.forwardSpeed = moveToward(player.forwardSpeed, player.targetSpeed, 920f * dt)
        } else {
            if (player.steeringActive) {
                player.steeringActive = false
                player.cruiseDecayActive = true
                player.cruiseDecayElapsed = 0f
                player.cruiseDecayStartSpeed = player.forwardSpeed
            }
            if (player.cruiseDecayActive) {
                player.cruiseDecayElapsed += dt
                val t = (player.cruiseDecayElapsed / PlayerVehicleState.CRUISE_DECAY_DURATION).coerceIn(0f, 1f)
                player.targetSpeed = PlayerVehicleState.CRUISE_SPEED
                player.forwardSpeed = player.cruiseDecayStartSpeed +
                    (PlayerVehicleState.CRUISE_SPEED - player.cruiseDecayStartSpeed) * t
                if (t >= 1f) {
                    player.cruiseDecayActive = false
                    player.forwardSpeed = PlayerVehicleState.CRUISE_SPEED
                }
            } else {
                player.targetSpeed = PlayerVehicleState.CRUISE_SPEED
                player.forwardSpeed = moveToward(player.forwardSpeed, PlayerVehicleState.CRUISE_SPEED, 480f * dt)
            }
        }

        // Check off-road shoulder drag
        val laneCenter = road.effectiveCenterAt(player.localX)
        val laneHalfW = road.effectiveHalfWidthAt(player.localX)
        val distFromCenter = abs(player.localX - laneCenter)
        val onShoulder = distFromCenter > (laneHalfW - chassis.hitboxWidth * 0.3f) &&
            distFromCenter <= (laneHalfW + BARRIER_MARGIN)
        if (onShoulder && !road.isWaterChannel && player.nitroTimer <= 0f) {
            player.forwardSpeed *= (0.68f).pow(dt) // ~1.45x drag feel
            player.forwardSpeed = player.forwardSpeed.coerceAtLeast(PlayerVehicleState.LOW_SPEED * 0.85f)
            player.offRoadRumbleTimer += dt
        } else {
            player.offRoadRumbleTimer = 0f
        }

        // Gear badge
        player.gear = when {
            player.forwardSpeed >= 585f -> ThrottleGear.OVERDRIVE
            player.forwardSpeed <= 360f -> ThrottleGear.LOW
            else -> ThrottleGear.CRUISE
        }

        // Screen Y tracks speed smoothly within [280, 410]
        val speedNorm = ((player.forwardSpeed - PlayerVehicleState.LOW_SPEED) /
            (PlayerVehicleState.OVERDRIVE_SPEED - PlayerVehicleState.LOW_SPEED)).coerceIn(0f, 1.15f)
        val desiredY = (PlayerVehicleState.MIN_SCREEN_Y +
            (PlayerVehicleState.MAX_SCREEN_Y - PlayerVehicleState.MIN_SCREEN_Y) * (speedNorm * 0.82f))
            .coerceIn(PlayerVehicleState.MIN_SCREEN_Y, PlayerVehicleState.MAX_SCREEN_Y)
        player.screenY += (desiredY - player.screenY) * (1f - 0.002f.pow(dt))

        // Lateral steering with biome traction & damping
        var traction = chassis.lateralAgility
        var dampingPerSec = 0.0005f
        when {
            road.isIceZone -> {
                val baseIce = 0.34f + chassis.iceTractionBonus
                traction *= baseIce.coerceAtMost(0.85f)
                dampingPerSec = 0.25f
                if (player.forwardSpeed > 570f && abs(steerInput) > 0.35f) {
                    // Overdrive on ice nudges slide outward
                    player.vx += sign(player.vx + steerInput * 0.01f) * 85f * dt
                }
            }
            road.isWaterChannel -> {
                traction *= 0.82f
                dampingPerSec = 0.012f
            }
            road.biome == Biome.CANYON_SWITCHBACKS && onShoulder -> {
                traction *= 0.72f
                dampingPerSec = 0.01f
            }
        }

        val maxVx = MAX_LATERAL_SPEED * chassis.lateralAgility
        if (player.spinoutTimer > 0f) {
            player.vx += sign(player.vx + 1f) * 180f * dt
            player.vx = player.vx.coerceIn(-maxVx, maxVx)
            player.localX += player.vx * dt
        } else if (abs(directSteerDeltaX) > 0.001f) {
            // Crisp direct touch-drag tracking scaled by biome surface & chassis agility
            val directFactor = when {
                road.isIceZone -> (0.42f + chassis.iceTractionBonus).coerceAtMost(0.90f) * chassis.lateralAgility
                road.isWaterChannel -> 0.90f * chassis.lateralAgility
                road.biome == Biome.CANYON_SWITCHBACKS && onShoulder -> 0.78f * chassis.lateralAgility
                else -> chassis.lateralAgility
            }
            val clampedDelta = (directSteerDeltaX * directFactor).coerceIn(-MAX_DIRECT_STEP_X, MAX_DIRECT_STEP_X)
            if (road.isIceZone) {
                // On ice, blend direct delta into slip velocity so black-ice inertia stays tactile
                player.localX += clampedDelta * 0.60f
                val targetVx = (clampedDelta / dt.coerceAtLeast(1f / 120f)).coerceIn(-maxVx, maxVx)
                player.vx += (targetVx - player.vx) * 0.45f
            } else {
                player.localX += clampedDelta
                // Reflect instantaneous lateral velocity for sprite lean angle, tire screech, and rig docking
                val instantVx = (clampedDelta / dt.coerceAtLeast(1f / 120f)).coerceIn(-maxVx, maxVx)
                player.vx = player.vx * 0.25f + instantVx * 0.75f
            }
        } else {
            val clampedSteer = steerInput.coerceIn(-1f, 1f)
            // Boost turn-in when reversing direction so lane snaps feel instant
            val reversing = clampedSteer != 0f && player.vx != 0f && sign(clampedSteer) != sign(player.vx)
            val reversalBoost = if (reversing && !road.isIceZone) 1.65f else 1.0f
            val accel = clampedSteer * BASE_LATERAL_ACCEL * traction * reversalBoost
            // Use lighter drag while actively steering on dry grip so full lateral speed is reachable
            val activeDamping = if (!road.isIceZone && abs(clampedSteer) > 0.01f && !reversing) 0.12f else dampingPerSec
            player.vx += accel * dt
            player.vx *= activeDamping.pow(dt)
            if (abs(clampedSteer) < 0.01f && abs(player.vx) < 8f && !road.isIceZone) {
                player.vx = 0f
            }
            player.vx = player.vx.coerceIn(-maxVx, maxVx)
            player.localX += player.vx * dt
        }

        // Fork central divider nose/median deflection
        if (road.forkActive && road.dividerHalfWidth > 6f) {
            val relToSpine = player.localX - road.centerOffsetX
            val minClearance = road.dividerHalfWidth + chassis.hitboxWidth * 0.42f
            if (abs(relToSpine) < minClearance) {
                val pushDir = if (relToSpine >= 0f) 1f else -1f
                player.localX = road.centerOffsetX + pushDir * (minClearance + 4f)
                player.vx = pushDir * 190f
                if (player.invulnTimer <= 0f && player.nitroTimer <= 0f && player.barrierBounceCooldown <= 0f) {
                    applyPlayerDamage(player, 1, events)
                    player.barrierBounceCooldown = 0.75f
                }
            }
        }

        // Hard cliff / guardrail barrier boundary
        val activeCenter = road.effectiveCenterAt(player.localX)
        val activeHalfW = road.effectiveHalfWidthAt(player.localX)
        val maxOffset = activeHalfW + BARRIER_MARGIN
        val delta = player.localX - activeCenter
        if (abs(delta) > maxOffset) {
            val dir = sign(delta)
            player.localX = activeCenter + dir * (maxOffset - 4f)
            player.vx = -dir * 210f
            if (player.invulnTimer <= 0f && player.nitroTimer <= 0f && player.barrierBounceCooldown <= 0f) {
                applyPlayerDamage(player, 1, events)
                player.barrierBounceCooldown = 0.75f
            }
        }

        player.localX = player.localX.coerceIn(-RoadTrack.CORRIDOR_HALF_WIDTH + 20f, RoadTrack.CORRIDOR_HALF_WIDTH - 20f)
    }

    fun applyPlayerDamage(player: PlayerVehicleState, amount: Int, events: MutableList<SimEvent>): Boolean {
        if (player.invulnTimer > 0f || player.nitroTimer > 0f || player.rigPushCooldown > 0f) return false
        player.armor = (player.armor - amount).coerceAtLeast(0)
        player.invulnTimer = 1.1f
        events.add(SimEvent.PlayerDamaged(player.armor))
        return true
    }

    fun stepWeaponsRig(
        rig: WeaponsRigState,
        player: PlayerVehicleState,
        road: RoadSample,
        chassis: ChassisSpec,
        slotAAmmo: IntArray, // [slotA, slotB]
        dt: Float,
        events: MutableList<SimEvent>,
        viewportWorldHeight: Float = 960f,
    ): Boolean {
        var didDockNow = false
        when (rig.phase) {
            WeaponsRigPhase.INACTIVE -> {
                if (!road.isWaterChannel) {
                    rig.cooldownTimer -= dt
                    if (player.armor == 1 && rig.cooldownTimer > 4f) {
                        // Emergency rescue spawn when armor critical
                        rig.cooldownTimer = 4f
                    }
                    if (rig.cooldownTimer <= 0f) {
                        rig.phase = WeaponsRigPhase.ENTERING
                        rig.localX = (road.centerOffsetX + 100f).coerceIn(-210f, 210f)
                        rig.screenY = -120f
                        rig.timer = 0f
                        rig.rampOpen = false
                        rig.baySwapUsed = false
                    }
                }
            }

            WeaponsRigPhase.ENTERING -> {
                rig.timer += dt
                val targetX = road.centerOffsetX + 46f
                rig.localX += (targetX - rig.localX) * (1f - 0.02f.pow(dt))
                rig.screenY += 320f * dt
                if (rig.screenY >= WeaponsRigState.CRUISING_TARGET_Y) {
                    rig.screenY = WeaponsRigState.CRUISING_TARGET_Y
                    rig.phase = WeaponsRigPhase.CRUISING
                    rig.timer = 0f
                    rig.rampOpen = true
                }
                checkRigCollisions(rig, player, chassis, slotAAmmo, events) { didDockNow = true }
            }

            WeaponsRigPhase.CRUISING -> {
                rig.timer += dt
                val targetX = road.effectiveCenterAt(rig.localX)
                rig.localX += (targetX - rig.localX) * (1f - 0.05f.pow(dt))
                rig.screenY = (rig.screenY + (PlayerVehicleState.CRUISE_SPEED - player.forwardSpeed) * 0.45f * dt)
                    .coerceIn(330f, 490f)
                if (road.isWaterChannel || rig.timer >= 11f) {
                    rig.phase = WeaponsRigPhase.EXITING
                    rig.timer = 0f
                    rig.rampOpen = false
                } else {
                    checkRigCollisions(rig, player, chassis, slotAAmmo, events) { didDockNow = true }
                }
            }

            WeaponsRigPhase.DOCKING -> {
                rig.timer += dt
                player.invulnTimer = 0.3f
                player.localX += (rig.localX - player.localX) * (1f - 0.001f.pow(dt))
                player.screenY += (rig.screenY - player.screenY) * (1f - 0.001f.pow(dt))
                player.vx = 0f
                if (rig.timer >= WeaponsRigState.DOCK_DURATION) {
                    rig.phase = WeaponsRigPhase.EXITING
                    rig.timer = 0f
                    rig.rampOpen = false
                    player.forwardSpeed = PlayerVehicleState.OVERDRIVE_SPEED
                    player.invulnTimer = WeaponsRigState.EXIT_INVULN_DURATION
                    player.screenY = PlayerVehicleState.CRUISE_SCREEN_Y
                }
            }

            WeaponsRigPhase.EXITING -> {
                rig.timer += dt
                rig.screenY += 540f * dt
                if (rig.screenY > viewportWorldHeight.coerceAtLeast(960f) + 320f) {
                    rig.phase = WeaponsRigPhase.INACTIVE
                    rig.cooldownTimer = WeaponsRigState.REGULAR_SPAWN_INTERVAL
                }
            }
        }
        return didDockNow
    }

    private fun checkRigCollisions(
        rig: WeaponsRigState,
        player: PlayerVehicleState,
        chassis: ChassisSpec,
        ammoPair: IntArray,
        events: MutableList<SimEvent>,
        onDocked: () -> Unit,
    ) {
        if (rig.rampOpen) {
            val dxRamp = abs(player.localX - rig.rampCenterX)
            val dyRamp = abs(player.screenY - rig.rampCenterY)
            if (dxRamp <= WeaponsRigState.RAMP_HALF_WIDTH + 6f &&
                dyRamp <= WeaponsRigState.RAMP_HALF_LENGTH + 8f &&
                abs(player.vx) < WeaponsRigState.MAX_DOCK_LATERAL_VX
            ) {
                rig.phase = WeaponsRigPhase.DOCKING
                rig.timer = 0f
                player.armor = (player.armor + 2).coerceAtMost(chassis.maxArmor)
                player.invulnTimer = WeaponsRigState.DOCK_DURATION
                ammoPair[0] = -1 // Sentinel telling PursuitEngine to refill slot A & B to max
                ammoPair[1] = -1
                events.add(SimEvent.RigDocked)
                onDocked()
                return
            }
        }

        // Harmless cab / side push-out with zero armor damage
        val dxCab = player.localX - rig.localX
        val dyCab = abs(player.screenY - rig.screenY)
        val minW = WeaponsRigState.CAB_HALF_WIDTH + chassis.hitboxWidth * 0.45f
        val minH = WeaponsRigState.CAB_HALF_HEIGHT
        if (abs(dxCab) < minW && dyCab < minH) {
            val pushDir = if (dxCab >= 0f) 1f else -1f
            player.localX = rig.localX + pushDir * (minW + 4f)
            player.vx = pushDir * 160f
            player.rigPushCooldown = 0.30f
        }
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        val diff = target - current
        return if (abs(diff) <= maxDelta) target else current + sign(diff) * maxDelta
    }

    const val BARRIER_MARGIN = 28f
    const val BASE_LATERAL_ACCEL = 3600f
    const val MAX_LATERAL_SPEED = 620f
    const val MAX_DIRECT_STEP_X = 68f
}
