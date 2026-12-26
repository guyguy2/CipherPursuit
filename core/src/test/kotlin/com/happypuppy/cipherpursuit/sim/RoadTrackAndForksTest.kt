package com.happypuppy.cipherpursuit.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RoadTrackAndForksTest {

    @Test
    fun `road spine stays safely within 540u corridor bounds`() {
        val track = RoadTrack()
        val sample = RoadSample()
        for (spec in ContractCatalog.contracts) {
            track.configureContract(spec)
            var d = 0f
            while (d <= spec.targetDistance) {
                track.sampleAt(d, sample)
                assertTrue(
                    "Contract ${spec.id} centerOffsetX=${sample.centerOffsetX} too extreme at d=$d",
                    abs(sample.centerOffsetX) <= 150f,
                )
                d += 120f
            }
        }
    }

    @Test
    fun `contract fork splits into two parallel lanes and smoothly remerges`() {
        val track = RoadTrack()
        val spec = ContractCatalog.byId(2) // Steel Tollway (hasFork = true)
        track.configureContract(spec)
        val sample = RoadSample()

        track.sampleAt(0f, sample)
        assertFalse(sample.forkActive)

        val midFork = (track.contractForkStartDist + track.contractForkEndDist) * 0.5f
        track.sampleAt(midFork, sample)
        assertTrue("Fork must be active at midFork", sample.forkActive)
        assertTrue(sample.forkProgress > 0.9f)
        assertTrue(sample.leftCenterX < sample.centerOffsetX)
        assertTrue(sample.rightCenterX > sample.centerOffsetX)
        assertTrue(sample.dividerHalfWidth > 10f)

        track.sampleAt(track.contractForkEndDist + 100f, sample)
        assertFalse("Fork must re-merge cleanly before finish", sample.forkActive)
        assertEquals(0f, sample.dividerHalfWidth, 0.01f)
    }

    @Test
    fun `contract fork gantry cue triggers 600u ahead of split`() {
        val track = RoadTrack()
        track.configureContract(ContractCatalog.byId(2))
        val ahead = track.contractForkStartDist - 300f
        assertTrue(track.isForkGantryAhead(ahead))
        assertFalse(track.isForkGantryAhead(100f))
    }

    @Test
    fun `endless fork locks chosen left or right biome segment`() {
        val track = RoadTrack()
        track.configureEndless(seed = 101L, startBiome = Biome.METRO_EXPRESSWAY)
        track.selectEndlessBranch(500f, ForkBranchChoice.RIGHT)
        track.updateEndlessProgress(2600f, 100f)

        val sample = RoadSample()
        track.sampleAt(2500f, sample)
        assertEquals(Biome.COASTAL_CAUSEWAY, sample.biome)
        assertTrue(sample.isWaterChannel)
    }

    @Test
    fun `endless water channel guarantees exit boathouse back to land biome`() {
        val track = RoadTrack()
        track.configureEndless(seed = 202L, startBiome = Biome.METRO_EXPRESSWAY)
        track.selectEndlessBranch(500f, ForkBranchChoice.RIGHT)
        track.updateEndlessProgress(5000f, 100f)

        val inWater = RoadSample()
        track.sampleAt(2600f, inWater)
        assertTrue(inWater.isWaterChannel)

        val afterWater = RoadSample()
        track.sampleAt(4200f, afterWater)
        assertFalse("Water channel must exit back to land road", afterWater.isWaterChannel)
    }

    @Test
    fun `alpine ice pass includes black ice sheet zones`() {
        val track = RoadTrack()
        track.configureContract(ContractCatalog.byId(7))
        val sample = RoadSample()
        var foundIce = false
        var d = 0f
        while (d < 10_000f) {
            track.sampleAt(d, sample)
            if (sample.isIceZone && sample.surface == RoadSurface.ICE_SHEET) {
                foundIce = true
                break
            }
            d += 80f
        }
        assertTrue("Expected ICE_SHEET zone in Alpine contract", foundIce)
    }

    @Test
    fun `boathouse protocol contract transitions from road to water and back to road`() {
        val track = RoadTrack()
        track.configureContract(ContractCatalog.byId(10))
        val sStart = RoadSample()
        val sGate = RoadSample()
        val sWater = RoadSample()
        val sEnd = RoadSample()

        track.sampleAt(300f, sStart)
        track.sampleAt(track.contractWaterStartDist, sGate)
        track.sampleAt(track.contractWaterStartDist + 1000f, sWater)
        track.sampleAt(ContractCatalog.byId(10).targetDistance - 200f, sEnd)

        assertFalse(sStart.isWaterChannel)
        assertTrue(sGate.isBoathouseGate)
        assertTrue(sWater.isWaterChannel)
        assertFalse(sEnd.isWaterChannel)
    }

    @Test
    fun `blunt fork divider nose deflects player cleanly and applies 1 armor damage`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val sample = RoadSample().apply {
            forkActive = true
            forkProgress = 1f
            centerOffsetX = 0f
            leftCenterX = -80f
            rightCenterX = 80f
            leftHalfWidth = 62f
            rightHalfWidth = 62f
            dividerHalfWidth = 18f
        }
        player.localX = 4f
        val events = mutableListOf<SimEvent>()
        VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, sample, 0f, 0f, false, 1f / 60f, events)

        assertTrue("Player must be pushed off central divider", abs(player.localX) > 20f)
        assertEquals(2, player.armor)
        assertTrue(events.any { it is SimEvent.PlayerDamaged })
    }

    @Test
    fun `hard barrier clamps player back into lane and avoids instant shatter`() {
        val player = PlayerVehicleState().apply { reset(ChassisSpec.CIPHER_7) }
        val sample = RoadSample().apply {
            centerOffsetX = 0f
            halfWidth = 156f
        }
        player.localX = 210f
        val events = mutableListOf<SimEvent>()
        VehiclePhysics.stepPlayer(player, ChassisSpec.CIPHER_7, sample, 1f, 0f, true, 1f / 60f, events)

        assertEquals(2, player.armor)
        assertTrue(player.vx < 0f)
        assertTrue(player.barrierBounceCooldown > 0f)
    }

    @Test
    fun `hydrofoil morph fires BoathouseMorph event cleanly`() {
        val engine = PursuitEngine()
        engine.startContract(10) // Boathouse Protocol
        assertEquals(VehicleMode.SUPERCAR, engine.player.mode)

        // Advance until water channel starts
        val events = mutableListOf<SimEvent>()
        var morphedToHydrofoil = false
        for (i in 0 until 600) {
            engine.setControlInputs(0f, 0.8f, held = true, manualFire = false)
            engine.stepFrame(1f / 60f)
            engine.drainEvents(events)
            if (events.any { it is SimEvent.BoathouseMorph && it.toMode == VehicleMode.HYDROFOIL }) {
                morphedToHydrofoil = true
                break
            }
            events.clear()
        }
        assertTrue("Expected Supercar -> Hydrofoil morph", morphedToHydrofoil)
        assertEquals(VehicleMode.HYDROFOIL, engine.player.mode)
    }

    @Test
    fun `endless threat level scales from 1 up to 10`() {
        assertEquals(1, ContractCatalog.computeEndlessThreatLevel(0f))
        assertEquals(2, ContractCatalog.computeEndlessThreatLevel(16_000f))
        assertEquals(10, ContractCatalog.computeEndlessThreatLevel(300_000f))
    }

    @Test
    fun `all 12 contracts have unique ids and valid biome coverage`() {
        assertEquals(12, ContractCatalog.contracts.size)
        val ids = ContractCatalog.contracts.map { it.id }.toSet()
        assertEquals(12, ids.size)
        val biomes = ContractCatalog.contracts.map { it.biome }.toSet()
        assertEquals(4, biomes.size)
    }

    @Test
    fun `isIceAhead preserves determinism without mutating caller sampleAt output`() {
        val track = RoadTrack()
        track.configureContract(ContractCatalog.byId(7))
        val callerSample = RoadSample()
        track.sampleAt(300f, callerSample)
        val origCenter = callerSample.centerOffsetX
        val origIce = callerSample.isIceZone

        val iceAhead = track.isIceAhead(300f)
        assertTrue("Expected ice ahead at d=300+420=720 in Alpine contract 7", iceAhead)
        assertEquals(origCenter, callerSample.centerOffsetX, 0.0001f)
        assertEquals(origIce, callerSample.isIceZone)

        // Repeated calls are deterministic
        assertEquals(iceAhead, track.isIceAhead(300f))
    }
}
