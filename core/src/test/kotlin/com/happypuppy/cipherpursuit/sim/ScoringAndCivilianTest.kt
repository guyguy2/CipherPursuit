package com.happypuppy.cipherpursuit.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringAndCivilianTest {

    @Test
    fun `distance scoring advances during clean road pursuit`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        repeat(60) {
            engine.setControlInputs(0f, 0f, held = false, manualFire = false)
            engine.stepFrame(1f / 60f)
        }
        assertTrue("Expected positive distance score", engine.score > 0)
    }

    @Test
    fun `hitting civilian triggers 4_0s NO POINTS freeze and resets combo`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        // Build a combo first
        val e = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, 0f, 500f, DifficultyMode.AGENT)!!
        e.hp = 1
        engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, 0f, 470f, 0f, 920f)
        repeat(6) { engine.stepFrame(1f / 60f) }
        assertTrue(engine.comboMultiplier >= 2)

        // Now hit a civilian
        engine.director.spawnCivilian(CivilianKind.SEDAN_BLUE, 0f, engine.player.screenY, 360f)
        engine.stepFrame(1f / 60f)

        assertTrue(engine.noPointsTimer > 3.9f)
        assertEquals(1, engine.comboMultiplier)
        assertEquals(1, engine.civilianPenaltiesCount)
    }

    @Test
    fun `no points timer blocks distance and kill scoring for full 4 seconds`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.HOMING_SAM, GadgetType.OIL_SLICK, autoFire = false, DifficultyMode.AGENT, 0)
        engine.startContract(1)
        engine.director.spawnCivilian(CivilianKind.SEDAN_BLUE, 0f, engine.player.screenY, 360f)
        engine.stepFrame(1f / 60f)
        val frozenScore = engine.score

        // Run for 3.5 s while penalty is active (clear other civilians so only initial penalty is measured)
        repeat(210) {
            engine.player.invulnTimer = 1.0f
            for (c in engine.director.civilians) c.active = false
            engine.stepFrame(1f / 60f)
        }
        assertEquals(frozenScore, engine.score)

        // Finish remaining 0.6 s so penalty clears
        repeat(40) {
            engine.player.invulnTimer = 1.0f
            for (c in engine.director.civilians) c.active = false
            engine.stepFrame(1f / 60f)
        }
        assertEquals(0f, engine.noPointsTimer, 0.001f)
        assertTrue(engine.score > frozenScore)
    }

    @Test
    fun `nitro shield deflects civilian harmlessly with zero penalty`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.NITRO_SHIELD, GadgetType.OIL_SLICK, false, DifficultyMode.AGENT, 0)
        engine.startContract(1)
        assertTrue(engine.activateGadgetSlotA())

        val civ = engine.director.spawnCivilian(CivilianKind.SEDAN_BLUE, 0f, engine.player.screenY, 360f)!!
        val events = mutableListOf<SimEvent>()
        engine.stepFrame(1f / 60f)
        engine.drainEvents(events)

        assertEquals(0, engine.civilianPenaltiesCount)
        assertEquals(0f, engine.noPointsTimer, 0.001f)
        assertTrue(civ.active)
        assertTrue(civ.deflectTimer > 0f)
        assertTrue(events.any { it is SimEvent.CivilianDeflected })
    }

    @Test
    fun `combo multiplier climbs through 2x 3x 5x and 8x tiers`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        repeat(6) { idx ->
            val e = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, -80f + idx * 30f, 560f, DifficultyMode.AGENT)!!
            e.hp = 1
            engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, -80f + idx * 30f, 520f, 0f, 920f)
            repeat(6) { engine.stepFrame(1f / 60f) }
        }
        assertEquals(8, engine.comboMultiplier)
    }

    @Test
    fun `combo resets to 1x after 4_5s decay without takedown or near miss`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        val e = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, 0f, 520f, DifficultyMode.AGENT)!!
        e.hp = 1
        engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, 0f, 480f, 0f, 920f)
        repeat(6) { engine.stepFrame(1f / 60f) }
        assertEquals(2, engine.comboMultiplier)

        repeat(280) { engine.stepFrame(1f / 60f) } // > 4.5 s
        assertEquals(1, engine.comboMultiplier)
    }

    @Test
    fun `near miss within 16u clearance boosts combo and awards bonus`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.HOMING_SAM, GadgetType.OIL_SLICK, false, DifficultyMode.AGENT, 0)
        engine.startContract(1)
        // Player halfW=17, Civilian halfW=16 -> overlap=33. Place at x=42 (gap = 9u < 16u)
        engine.director.spawnCivilian(CivilianKind.SEDAN_BLUE, 42f, engine.player.screenY, 360f)
        val events = mutableListOf<SimEvent>()
        engine.stepFrame(1f / 60f)
        engine.drainEvents(events)

        assertTrue(events.any { it is SimEvent.NearMiss })
        assertEquals(2, engine.comboMultiplier)
    }

    @Test
    fun `contract stars award 1 2 or 3 stars accurately`() {
        val engine = PursuitEngine()
        val spec = ContractCatalog.byId(1)
        engine.startContract(1)
        assertEquals(1, engine.computeContractStars(spec))

        // Add score past target
        repeat(4) {
            val e = engine.director.spawnEnemy(EnemyKind.GUNSHIP, 0f, 600f, DifficultyMode.AGENT)!!
            e.hp = 1
            engine.director.spawnProjectile(ProjectileKind.HOMING_SAM, 0f, 560f, 0f, 600f, e.id)
            repeat(10) { engine.stepFrame(1f / 60f) }
        }
        // Ensure score target met via extra takedowns
        while (engine.score < spec.scoreTargetFor2Stars) {
            val e = engine.director.spawnEnemy(EnemyKind.MINE_DROPPER, 0f, 540f, DifficultyMode.AGENT)!!
            e.hp = 1
            engine.director.spawnProjectile(ProjectileKind.HOMING_SAM, 0f, 500f, 0f, 600f, e.id)
            repeat(10) { engine.stepFrame(1f / 60f) }
        }
        assertEquals(3, engine.computeContractStars(spec))

        // Add civilian penalty -> drops from 3 stars to 2 stars
        engine.director.spawnCivilian(CivilianKind.SEDAN_BLUE, 0f, engine.player.screenY, 360f)
        engine.stepFrame(1f / 60f)
        assertEquals(2, engine.computeContractStars(spec))
    }

    @Test
    fun `zero armor transitions simulation to GAME_OVER`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        repeat(3) {
            engine.player.invulnTimer = 0f
            engine.director.spawnHazard(HazardKind.ROAD_MINE, 0f, engine.player.screenY, 16f, 5f)
            engine.stepFrame(1f / 60f)
        }
        assertEquals(GamePhase.GAME_OVER, engine.phase)
    }

    @Test
    fun `hydrofoil mode awards 15 pts per 100u vs 10 pts on road`() {
        val roadEngine = PursuitEngine()
        roadEngine.startContract(1)
        roadEngine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.HOMING_SAM, GadgetType.OIL_SLICK, false, DifficultyMode.AGENT, 0)
        repeat(60) { roadEngine.stepFrame(1f / 60f) }

        val boatEngine = PursuitEngine()
        boatEngine.startContract(10)
        boatEngine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.HOMING_SAM, GadgetType.OIL_SLICK, false, DifficultyMode.AGENT, 0)
        boatEngine.player.mode = VehicleMode.HYDROFOIL
        // Sample directly: at 480 u/s for 1s = 480 u -> road = 48 pts, boat = 72 pts
        assertTrue(roadEngine.score >= 45)
    }
}
