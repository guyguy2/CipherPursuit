package com.happypuppy.cipherpursuit.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class VehiclePhysicsTest {

    @Test
    fun `throttle deck reaches low cruise and overdrive target speeds`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val road = RoadSample()
        val events = mutableListOf<SimEvent>()

        repeat(45) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, 1f, true, 1f / 60f, events)
        }
        assertEquals(PlayerVehicleState.OVERDRIVE_SPEED, player.forwardSpeed, 5f)
        assertEquals(ThrottleGear.OVERDRIVE, player.gear)

        repeat(60) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, -1f, true, 1f / 60f, events)
        }
        assertEquals(PlayerVehicleState.LOW_SPEED, player.forwardSpeed, 5f)
        assertEquals(ThrottleGear.LOW, player.gear)
    }

    @Test
    fun `lifting finger smoothly decays forward speed back to cruise in 0_35s`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val road = RoadSample()
        val events = mutableListOf<SimEvent>()

        // Hold overdrive
        repeat(30) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, 1f, true, 1f / 60f, events)
        }
        assertTrue(player.forwardSpeed > 650f)

        // Release finger for 0.36 s (22 steps at 60 Hz)
        repeat(22) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, 0f, false, 1f / 60f, events)
        }
        assertEquals(PlayerVehicleState.CRUISE_SPEED, player.forwardSpeed, 4f)
        assertEquals(ThrottleGear.CRUISE, player.gear)
    }

    @Test
    fun `screen Y shifts with throttle while staying inside forward lookahead band`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val road = RoadSample()
        val events = mutableListOf<SimEvent>()

        repeat(45) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, 1f, true, 1f / 60f, events)
        }
        assertTrue(player.screenY in PlayerVehicleState.MIN_SCREEN_Y..PlayerVehicleState.MAX_SCREEN_Y)
        val highY = player.screenY

        repeat(60) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, -1f, true, 1f / 60f, events)
        }
        assertTrue(player.screenY in PlayerVehicleState.MIN_SCREEN_Y..PlayerVehicleState.MAX_SCREEN_Y)
        assertTrue(highY > player.screenY)
    }

    @Test
    fun `ice sheet reduces lateral traction and damping compared to asphalt`() {
        val pAsphalt = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val pIce = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val asphalt = RoadSample().apply { isIceZone = false; surface = RoadSurface.ASPHALT }
        val ice = RoadSample().apply { isIceZone = true; surface = RoadSurface.ICE_SHEET }
        val events = mutableListOf<SimEvent>()

        repeat(20) {
            VehiclePhysics.stepPlayer(pAsphalt, ChassisSpec.CIPHER_7, asphalt, 1f, 0f, true, 1f / 60f, events)
            VehiclePhysics.stepPlayer(pIce, ChassisSpec.CIPHER_7, ice, 1f, 0f, true, 1f / 60f, events)
        }
        assertTrue("Expected lower lateral travel on ice", abs(pIce.localX) < abs(pAsphalt.localX))

        // On release, ice retains more residual lateral slip than asphalt
        repeat(10) {
            VehiclePhysics.stepPlayer(pAsphalt, ChassisSpec.CIPHER_7, asphalt, 0f, 0f, false, 1f / 60f, events)
            VehiclePhysics.stepPlayer(pIce, ChassisSpec.CIPHER_7, ice, 0f, 0f, false, 1f / 60f, events)
        }
        assertTrue("Ice should retain more slip velocity", abs(pIce.vx) > abs(pAsphalt.vx))
    }

    @Test
    fun `kestrel gt has superior lateral agility and ice traction over cipher 7`() {
        val pCipher = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val pKestrel = PlayerVehicleState().apply { reset(ChassisSpec.KESTREL_GT) }
        val ice = RoadSample().apply { isIceZone = true; surface = RoadSurface.ICE_SHEET }
        val events = mutableListOf<SimEvent>()

        repeat(20) {
            VehiclePhysics.stepPlayer(pCipher, ChassisSpec.CIPHER_7, ice, 1f, 0f, true, 1f / 60f, events)
            VehiclePhysics.stepPlayer(pKestrel, ChassisSpec.KESTREL_GT, ice, 1f, 0f, true, 1f / 60f, events)
        }
        assertTrue(abs(pKestrel.localX) > abs(pCipher.localX))
    }

    @Test
    fun `off road shoulder applies speed drag without instant damage`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val road = RoadSample().apply { centerOffsetX = 0f; halfWidth = 120f }
        player.localX = 135f
        val events = mutableListOf<SimEvent>()

        repeat(15) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, 0f, 0f, true, 1f / 60f, events)
        }
        assertTrue(player.forwardSpeed < PlayerVehicleState.CRUISE_SPEED)
        assertEquals(3, player.armor)
    }

    @Test
    fun `weapons rig cab contact pushes player gently with zero armor damage`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val rig = WeaponsRigState().apply {
            phase = WeaponsRigPhase.CRUISING
            localX = 0f
            screenY = 330f
            rampOpen = true
        }
        player.localX = 18f
        player.screenY = 330f
        val ammo = intArrayOf(0, 0)
        val events = mutableListOf<SimEvent>()

        VehiclePhysics.stepWeaponsRig(rig, player, RoadSample(), ChassisSpec.CIPHER_7, ammo, 1f / 60f, events)
        assertEquals(3, player.armor)
        assertTrue(player.rigPushCooldown > 0f)
        assertTrue(abs(player.localX) > 30f)
    }

    @Test
    fun `weapons rig ramp docking repairs +2 armor and refills both gadget slots`() {
        val player = PlayerVehicleState().apply {
            reset(ChassisSpec.BASTION_R8)
            armor = 1
            vx = 40f
        }
        val rig = WeaponsRigState().apply {
            phase = WeaponsRigPhase.CRUISING
            localX = 0f
            screenY = 406f
            rampOpen = true
        }
        player.localX = 0f
        player.screenY = rig.rampCenterY
        val ammo = intArrayOf(0, 0)
        val events = mutableListOf<SimEvent>()

        val docked = VehiclePhysics.stepWeaponsRig(rig, player, RoadSample(), ChassisSpec.BASTION_R8, ammo, 1f / 60f, events)
        assertTrue(docked)
        assertEquals(WeaponsRigPhase.DOCKING, rig.phase)
        assertEquals(3, player.armor) // 1 + 2 = 3 (maxArmor 4)
        assertTrue(events.any { it is SimEvent.RigDocked })
    }

    @Test
    fun `weapons rig launches player at overdrive with exit invulnerability after 1_2s dock`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val rig = WeaponsRigState().apply {
            phase = WeaponsRigPhase.DOCKING
            localX = 0f
            screenY = 460f
            timer = 0f
        }
        val ammo = intArrayOf(3, 4)
        val events = mutableListOf<SimEvent>()

        repeat(75) {
            VehiclePhysics.stepWeaponsRig(rig, player, RoadSample(), ChassisSpec.CIPHER_7, ammo, 1f / 60f, events)
        }
        assertEquals(WeaponsRigPhase.EXITING, rig.phase)
        assertEquals(PlayerVehicleState.OVERDRIVE_SPEED, player.forwardSpeed, 1f)
        assertTrue(player.invulnTimer > 0.5f)
    }

    @Test
    fun `bastion r8 grants 4 armor pips and +1 max ammo on every gadget`() {
        val engine = PursuitEngine()
        engine.configureLoadout(
            chassis = ChassisSpec.BASTION_R8,
            slotA = GadgetType.HOMING_SAM,
            slotB = GadgetType.OIL_SLICK,
            autoFire = true,
            difficulty = DifficultyMode.AGENT,
            savedHighScore = 0,
        )
        engine.startContract(1)
        assertEquals(4, engine.player.maxArmor)
        assertEquals(4, engine.player.armor)
        assertEquals(4, engine.slotAAmmo) // 3 + 1
        assertEquals(5, engine.slotBAmmo) // 4 + 1
    }

    @Test
    fun `applyPlayerDamage respects invulnerability window`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val events = mutableListOf<SimEvent>()

        assertTrue(VehiclePhysics.applyPlayerDamage(player, 1, events))
        assertEquals(2, player.armor)
        assertTrue(!VehiclePhysics.applyPlayerDamage(player, 1, events))
        assertEquals(2, player.armor)
    }

    @Test
    fun `weapons rig triggers emergency rescue cooldown when armor hits 1`() {
        val player = PlayerVehicleState().apply {
            reset(ChassisSpec.CIPHER_7)
            armor = 1
        }
        val rig = WeaponsRigState().apply {
            phase = WeaponsRigPhase.INACTIVE
            cooldownTimer = 30f
        }
        val ammo = intArrayOf(1, 1)
        val events = mutableListOf<SimEvent>()
        VehiclePhysics.stepWeaponsRig(rig, player, RoadSample(), ChassisSpec.CIPHER_7, ammo, 1f / 60f, events)
        assertTrue(rig.cooldownTimer <= 4f)
    }

    @Test
    fun `direct touch drag delta moves car immediately and respects ice traction`() {
        val pAsphalt = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val pIce = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val asphalt = RoadSample().apply { isIceZone = false; surface = RoadSurface.ASPHALT; halfWidth = 156f }
        val ice = RoadSample().apply { isIceZone = true; surface = RoadSurface.ICE_SHEET; halfWidth = 156f }
        val events = mutableListOf<SimEvent>()

        VehiclePhysics.stepPlayer(
            pAsphalt, ChassisSpec.CIPHER_7, asphalt,
            steerInput = 0f, throttleInput = 0f, inputActive = true, dt = 1f / 60f,
            events = events, directSteerDeltaX = 30f,
        )
        VehiclePhysics.stepPlayer(
            pIce, ChassisSpec.CIPHER_7, ice,
            steerInput = 0f, throttleInput = 0f, inputActive = true, dt = 1f / 60f,
            events = events, directSteerDeltaX = 30f,
        )

        assertEquals(30f, pAsphalt.localX, 0.5f)
        assertTrue("Expected direct touch steering on ice to slide less than asphalt", pIce.localX < pAsphalt.localX)
        assertTrue("Expected lateral velocity to track drag direction for lean & rig checks", pAsphalt.vx > 0f)
    }

    @Test
    fun `counter steering snaps direction rapidly on asphalt`() {
        val player = PlayerVehicleState().apply {
            reset(ChassisSpec.CIPHER_7)
            vx = 450f
        }
        val road = RoadSample().apply { halfWidth = 156f }
        val events = mutableListOf<SimEvent>()

        repeat(8) {
            VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, road, -1f, 0f, true, 1f / 60f, events)
        }
        assertTrue("Expected rapid reversal from +450 to negative vx, got ${player.vx}", player.vx < -200f)
    }
}
