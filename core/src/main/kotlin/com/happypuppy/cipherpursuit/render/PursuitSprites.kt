package com.happypuppy.cipherpursuit.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.utils.Disposable
import com.happypuppy.cipherpursuit.sim.ChassisSpec
import com.happypuppy.cipherpursuit.sim.CivilianKind
import com.happypuppy.cipherpursuit.sim.EnemyKind

/**
 * Loads and owns all 16-bit PNG sprites, title backdrop, and Happy Puppy mascot texture.
 */
class PursuitSprites : Disposable {
    val bgTitleHighway: Texture = loadTex("sprites/bg_title_highway.png", nearest = false)
    val happyPuppyLogo: Texture = loadTex("images/happy_puppy_logo.png", nearest = false)

    val carCipher7: Texture = loadTex("sprites/car_cipher7.png", nearest = false)
    val carKestrel: Texture = loadTex("sprites/car_kestrel.png", nearest = false)
    val carBastion: Texture = loadTex("sprites/car_bastion.png", nearest = false)
    val boatHydrofoil: Texture = loadTex("sprites/boat_hydrofoil.png", nearest = false)
    val truckVanguardRig: Texture = loadTex("sprites/truck_vanguard_rig.png", nearest = false)

    val enemyRammer: Texture = loadTex("sprites/enemy_rammer.png", nearest = false)
    val enemyBlade: Texture = loadTex("sprites/enemy_blade.png", nearest = false)
    val enemyMineVan: Texture = loadTex("sprites/enemy_mine_van.png", nearest = false)
    val enemyGunship: Texture = loadTex("sprites/enemy_gunship.png", nearest = false)
    val enemyBarge: Texture = loadTex("sprites/enemy_barge.png", nearest = false)
    val enemyTorpedoSkiff: Texture = loadTex("sprites/enemy_torpedo_skiff.png", nearest = false)
    val bossGoliath: Texture = loadTex("sprites/boss_goliath.png", nearest = false)
    val bossTyphoon: Texture = loadTex("sprites/boss_typhoon.png", nearest = false)

    val civSedanBlue: Texture = loadTex("sprites/civ_sedan_blue.png", nearest = false)
    val civCompactTan: Texture = loadTex("sprites/civ_compact_tan.png", nearest = false)
    val civCruiserWhite: Texture = loadTex("sprites/civ_cruiser_white.png", nearest = false)

    val propRoadMine: Texture = loadTex("sprites/prop_road_mine.png", nearest = false)
    val propBarrel: Texture = loadTex("sprites/prop_barrel.png", nearest = false)

    private val allTextures = listOf(
        bgTitleHighway, happyPuppyLogo,
        carCipher7, carKestrel, carBastion, boatHydrofoil, truckVanguardRig,
        enemyRammer, enemyBlade, enemyMineVan, enemyGunship, enemyBarge, enemyTorpedoSkiff,
        bossGoliath, bossTyphoon, civSedanBlue, civCompactTan, civCruiserWhite,
        propRoadMine, propBarrel,
    )

    fun playerTexture(chassis: ChassisSpec, hydrofoil: Boolean): Texture {
        if (hydrofoil) return boatHydrofoil
        return when (chassis) {
            ChassisSpec.CIPHER_7 -> carCipher7
            ChassisSpec.KESTREL_GT -> carKestrel
            ChassisSpec.BASTION_R8 -> carBastion
        }
    }

    fun enemyTexture(kind: EnemyKind): Texture = when (kind) {
        EnemyKind.SIDE_RAMMER -> enemyRammer
        EnemyKind.BLADE_WHEEL -> enemyBlade
        EnemyKind.MINE_DROPPER -> enemyMineVan
        EnemyKind.GUNSHIP -> enemyGunship
        EnemyKind.BARREL_BARGE -> enemyBarge
        EnemyKind.TORPEDO_SKIFF -> enemyTorpedoSkiff
        EnemyKind.BOSS_GOLIATH -> bossGoliath
        EnemyKind.BOSS_TYPHOON -> bossTyphoon
    }

    fun civilianTexture(kind: CivilianKind): Texture = when (kind) {
        CivilianKind.SEDAN_BLUE -> civSedanBlue
        CivilianKind.COMPACT_TAN -> civCompactTan
        CivilianKind.CRUISER_WHITE -> civCruiserWhite
    }

    private fun loadTex(path: String, nearest: Boolean): Texture {
        val tex = Texture(Gdx.files.internal(path))
        val filter = if (nearest) Texture.TextureFilter.Nearest else Texture.TextureFilter.Linear
        tex.setFilter(filter, filter)
        return tex
    }

    override fun dispose() {
        for (tex in allTextures) {
            tex.dispose()
        }
    }

    companion object {
        val REQUIRED_ASSETS = listOf(
            "sprites/bg_title_highway.png",
            "sprites/car_cipher7.png",
            "sprites/car_kestrel.png",
            "sprites/car_bastion.png",
            "sprites/boat_hydrofoil.png",
            "sprites/truck_vanguard_rig.png",
            "sprites/enemy_rammer.png",
            "sprites/enemy_blade.png",
            "sprites/enemy_mine_van.png",
            "sprites/enemy_gunship.png",
            "sprites/enemy_barge.png",
            "sprites/enemy_torpedo_skiff.png",
            "sprites/boss_goliath.png",
            "sprites/boss_typhoon.png",
            "sprites/civ_sedan_blue.png",
            "sprites/civ_compact_tan.png",
            "sprites/civ_cruiser_white.png",
            "sprites/prop_road_mine.png",
            "sprites/prop_barrel.png",
            "images/happy_puppy_logo.png",
            "fonts/arcade_ui.fnt",
            "fonts/arcade_ui.png",
        )
    }
}
