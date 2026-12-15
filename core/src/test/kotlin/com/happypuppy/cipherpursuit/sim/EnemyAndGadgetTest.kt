package com.happypuppy.cipherpursuit.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EnemyAndGadgetTest {

    @Test
    fun `side rammer flashes telegraph then lunges laterally`() {
        val engine = PursuitEngine()
        engine.startContract(1)
        val v = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, 55f, engine.player.screenY, DifficultyMode.AGENT)!!
        v.attackCooldown = 0f

        repeat(4) { engine.stepFrame(1f / 60f) }
        assertTrue("Expected telegraphTimer > 0", v.telegraphTimer > 0f)

        repeat(35) { engine.stepFrame(1f / 60f) }
        assertTrue("Expected lateral lunge velocity", abs(v.vx) > 20f || v.attackCooldown > 0.5f)
    }

    @Test
    fun `blade wheel hunts player horizontally with hub telegraph`() {
        val engine = PursuitEngine()
        engine.startContract(2)
        val b = engine.director.spawnEnemy(EnemyKind.BLADE_WHEEL, 100f, 320f, DifficultyMode.AGENT)!!
        val startX = b.localX
        repeat(30) { engine.stepFrame(1f / 60f) }
        assertTrue(b.localX < startX)
    }

    @Test
    fun `mine dropper rear armor deflects straight cannon shot with clang event`() {
        val engine = PursuitEngine()
        engine.startContract(4)
        val sapper = engine.director.spawnEnemy(EnemyKind.MINE_DROPPER, 0f, 520f, DifficultyMode.AGENT)!!
        engine.player.localX = 0f
        engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, 0f, 460f, 0f, 920f)

        val events = mutableListOf<SimEvent>()
        repeat(8) {
            engine.stepFrame(1f / 60f)
            engine.drainEvents(events)
        }
        assertEquals(EnemyKind.MINE_DROPPER.baseHp, sapper.hp)
        assertTrue(events.any { it is SimEvent.ArmorClang })
    }

    @Test
    fun `mine dropper takes damage from angled flank shot`() {
        val engine = PursuitEngine()
        engine.startContract(4)
        val sapper = engine.director.spawnEnemy(EnemyKind.MINE_DROPPER, 0f, 520f, DifficultyMode.AGENT)!!
        engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, -15f, 515f, 120f, 40f)

        repeat(8) { engine.stepFrame(1f / 60f) }
        assertTrue(sapper.hp < EnemyKind.MINE_DROPPER.baseHp)
    }

    @Test
    fun `gunship ignores road cannons and retreats after 2 bomb passes`() {
        val engine = PursuitEngine()
        engine.startContract(5)
        val heli = engine.director.spawnEnemy(EnemyKind.GUNSHIP, 0f, 740f, DifficultyMode.AGENT)!!
        val origId = heli.id
        engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, 0f, 720f, 0f, 920f)

        repeat(10) { engine.stepFrame(1f / 60f) }
        assertEquals(EnemyKind.GUNSHIP.baseHp, heli.hp)

        // Advance past 2 passes while keeping player alive for the retreat window
        repeat(600) {
            engine.player.invulnTimer = 1.0f
            engine.stepFrame(1f / 60f)
        }
        assertTrue(
            "Gunship should retreat off-screen after 2 passes",
            !heli.active || heli.id != origId,
        )
    }

    @Test
    fun `homing sam prioritizes and destroys gunship`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.HOMING_SAM, GadgetType.OIL_SLICK, true, DifficultyMode.AGENT, 0)
        engine.startContract(5)
        val heli = engine.director.spawnEnemy(EnemyKind.GUNSHIP, 40f, 700f, DifficultyMode.AGENT)!!

        assertTrue(engine.activateGadgetSlotA())
        repeat(90) { engine.stepFrame(1f / 60f) }
        assertFalse("Twin SAMs should destroy Skyhammer", heli.active)
    }

    @Test
    fun `oil slick spins out trailing road enemy`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.OIL_SLICK, GadgetType.SMOKE_SCREEN, true, DifficultyMode.AGENT, 0)
        engine.startContract(1)
        val enemy = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, 0f, engine.player.screenY - 56f, DifficultyMode.AGENT)!!

        assertTrue(engine.activateGadgetSlotA())
        repeat(5) { engine.stepFrame(1f / 60f) }
        assertTrue("Enemy crossing oil slick should spin out", enemy.spinoutTimer > 0f || !enemy.active)
    }

    @Test
    fun `smoke screen blinds pursuing enemy outward`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.SMOKE_SCREEN, GadgetType.OIL_SLICK, true, DifficultyMode.AGENT, 0)
        engine.startContract(1)
        val enemy = engine.director.spawnEnemy(EnemyKind.BLADE_WHEEL, 10f, engine.player.screenY - 56f, DifficultyMode.AGENT)!!

        assertTrue(engine.activateGadgetSlotA())
        repeat(6) { engine.stepFrame(1f / 60f) }
        assertTrue("Enemy inside smoke plume should lose tracking", enemy.smokeBlindTimer > 0f || !enemy.active)
    }

    @Test
    fun `emp burst disables nearby vehicles, clears mines, and damages gunship`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.EMP_BURST, GadgetType.OIL_SLICK, true, DifficultyMode.AGENT, 0)
        engine.startContract(5)
        val rammer = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, 60f, engine.player.screenY + 40f, DifficultyMode.AGENT)!!
        val heli = engine.director.spawnEnemy(EnemyKind.GUNSHIP, 0f, engine.player.screenY + 100f, DifficultyMode.AGENT)!!
        val mine = engine.director.spawnHazard(HazardKind.ROAD_MINE, 20f, engine.player.screenY + 30f, 16f, 5f)!!

        assertTrue(engine.activateGadgetSlotA())
        assertTrue(rammer.empDisabledTimer > 0f)
        assertEquals(1, heli.hp) // 3 - 2 = 1
        assertFalse(mine.active)
    }

    @Test
    fun `nitro shield boosts speed and destroys enemy rammer on contact`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.NITRO_SHIELD, GadgetType.OIL_SLICK, true, DifficultyMode.AGENT, 0)
        engine.startContract(1)
        val enemy = engine.director.spawnEnemy(EnemyKind.SIDE_RAMMER, 0f, engine.player.screenY, DifficultyMode.AGENT)!!

        assertTrue(engine.activateGadgetSlotA())
        repeat(18) { engine.stepFrame(1f / 60f) }
        assertFalse("Nitro Shield contact must destroy non-boss enemy", enemy.active)
        assertEquals(3, engine.player.armor)
        assertTrue(engine.player.forwardSpeed > PlayerVehicleState.OVERDRIVE_SPEED)
    }

    @Test
    fun `watercraft barrel barge and torpedo skiff spawn and fire hazards`() {
        val engine = PursuitEngine()
        engine.startContract(10)
        val barge = engine.director.spawnEnemy(EnemyKind.BARREL_BARGE, 0f, 600f, DifficultyMode.AGENT)!!
        val skiff = engine.director.spawnEnemy(EnemyKind.TORPEDO_SKIFF, 40f, 600f, DifficultyMode.AGENT)!!
        barge.attackCooldown = 0.05f
        skiff.attackCooldown = 0.05f

        repeat(15) { engine.stepFrame(1f / 60f) }
        assertTrue(engine.director.hazards.any { it.active && it.kind == HazardKind.EXPLOSIVE_BARREL })
        assertTrue(engine.director.projectiles.any { it.active && it.kind == ProjectileKind.ENEMY_TORPEDO })
    }

    @Test
    fun `goliath boss transitions through all 3 phases as hp drops`() {
        val engine = PursuitEngine()
        engine.startContract(3)
        val boss = engine.director.spawnEnemy(EnemyKind.BOSS_GOLIATH, 0f, 740f, DifficultyMode.AGENT)!!
        engine.stepFrame(1f / 60f)
        assertEquals(1, boss.bossPhase)

        boss.hp = boss.maxHp / 2
        engine.stepFrame(1f / 60f)
        assertEquals(2, boss.bossPhase)

        boss.hp = 3
        engine.stepFrame(1f / 60f)
        assertEquals(3, boss.bossPhase)
    }

    @Test
    fun `typhoon gunboat boss defeat marks bossDefeated true`() {
        val engine = PursuitEngine()
        engine.startContract(12)
        val boss = engine.director.spawnEnemy(EnemyKind.BOSS_TYPHOON, 0f, 740f, DifficultyMode.AGENT)!!
        boss.hp = 1
        engine.director.spawnProjectile(ProjectileKind.PLAYER_CANNON, 0f, 700f, 0f, 920f)
        repeat(10) { engine.stepFrame(1f / 60f) }
        assertTrue(engine.director.bossDefeated)
    }

    @Test
    fun `auto fire off suppresses cannon until manual fire is held`() {
        val engine = PursuitEngine()
        engine.configureLoadout(ChassisSpec.CIPHER_7, GadgetType.HOMING_SAM, GadgetType.OIL_SLICK, autoFire = false, DifficultyMode.AGENT, 0)
        engine.startContract(1)

        engine.setControlInputs(0f, 0f, held = false, manualFire = false)
        repeat(20) { engine.stepFrame(1f / 60f) }
        assertFalse(engine.director.projectiles.any { it.active && it.kind == ProjectileKind.PLAYER_CANNON })

        engine.setControlInputs(0f, 0f, held = false, manualFire = true)
        engine.stepFrame(1f / 60f)
        assertTrue(engine.director.projectiles.any { it.active && it.kind == ProjectileKind.PLAYER_CANNON })
    }
}
