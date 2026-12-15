package com.happypuppy.cipherpursuit.sim

enum class GamePhase {
    READY,
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER,
}

enum class GameMode {
    CONTRACT,
    ENDLESS,
}

enum class Biome(
    val displayName: String,
    val baseHalfWidth: Float,
    val laneCount: Int,
) {
    METRO_EXPRESSWAY("Metro Expressway", 156f, 4),
    CANYON_SWITCHBACKS("Canyon Switchbacks", 124f, 3),
    ALPINE_ICE_PASS("Alpine Ice Pass", 140f, 3),
    COASTAL_CAUSEWAY("Coastal Causeway", 160f, 4),
}

enum class RoadSurface {
    ASPHALT,
    DIRT_SHOULDER,
    ICE_SHEET,
    BRIDGE_DECK,
    WATER_CHANNEL,
    BOATHOUSE_GATE,
}

enum class VehicleMode {
    SUPERCAR,
    HYDROFOIL,
}

enum class ThrottleGear(val label: String) {
    LOW("LOW"),
    CRUISE("CRUISE"),
    OVERDRIVE("TURBO"),
}

enum class ChassisSpec(
    val id: Int,
    val displayName: String,
    val roleLabel: String,
    val unlockStars: Int,
    val maxArmor: Int,
    val lateralAgility: Float,
    val iceTractionBonus: Float,
    val cooldownScale: Float,
    val ramMass: Float,
    val hitboxWidth: Float,
    val bonusAmmo: Int,
    val cannonHeatRate: Float,
) {
    CIPHER_7(
        id = 0,
        displayName = "Cipher-7",
        roleLabel = "Balanced Interceptor",
        unlockStars = 0,
        maxArmor = 3,
        lateralAgility = 1.00f,
        iceTractionBonus = 0.00f,
        cooldownScale = 1.00f,
        ramMass = 1.00f,
        hitboxWidth = 34f,
        bonusAmmo = 0,
        cannonHeatRate = 1.00f,
    ),
    KESTREL_GT(
        id = 1,
        displayName = "Kestrel-GT",
        roleLabel = "Agile Recon",
        unlockStars = 10,
        maxArmor = 3,
        lateralAgility = 1.22f,
        iceTractionBonus = 0.30f,
        cooldownScale = 0.80f,
        ramMass = 1.00f,
        hitboxWidth = 30.6f,
        bonusAmmo = 0,
        cannonHeatRate = 1.00f,
    ),
    BASTION_R8(
        id = 2,
        displayName = "Bastion-R8",
        roleLabel = "Heavy Enforcer",
        unlockStars = 20,
        maxArmor = 4,
        lateralAgility = 0.92f,
        iceTractionBonus = 0.00f,
        cooldownScale = 1.00f,
        ramMass = 1.35f,
        hitboxWidth = 36f,
        bonusAmmo = 1,
        cannonHeatRate = 0.95f,
    );

    companion object {
        fun fromId(id: Int): ChassisSpec = entries.firstOrNull { it.id == id } ?: CIPHER_7
    }
}

enum class GadgetType(
    val displayName: String,
    val shortLabel: String,
    val baseAmmo: Int,
    val cooldownSeconds: Float,
) {
    OIL_SLICK("Oil Slick", "OIL", 4, 1.2f),
    SMOKE_SCREEN("Smoke Screen", "SMK", 4, 1.5f),
    HOMING_SAM("Homing SAM", "SAM", 3, 1.4f),
    EMP_BURST("EMP Burst", "EMP", 2, 3.0f),
    NITRO_SHIELD("Nitro Shield", "N2O", 2, 3.5f);

    fun maxAmmoFor(chassis: ChassisSpec): Int = baseAmmo + chassis.bonusAmmo

    fun cooldownFor(chassis: ChassisSpec): Float = cooldownSeconds * chassis.cooldownScale

    companion object {
        fun fromNameOrNull(raw: String): GadgetType? =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class EnemyMedium {
    ROAD,
    WATER,
    AIR,
}

enum class EnemyKind(
    val displayName: String,
    val baseHp: Int,
    val scoreValue: Int,
    val medium: EnemyMedium,
    val halfWidth: Float,
    val halfHeight: Float,
) {
    SIDE_RAMMER("Vandal", 2, 200, EnemyMedium.ROAD, 17f, 44f),
    BLADE_WHEEL("Razorback", 3, 300, EnemyMedium.ROAD, 18f, 44f),
    MINE_DROPPER("Sapper", 4, 400, EnemyMedium.ROAD, 21f, 54f),
    GUNSHIP("Skyhammer", 3, 750, EnemyMedium.AIR, 28f, 46f),
    BARREL_BARGE("Barrel Barge", 3, 250, EnemyMedium.WATER, 26f, 58f),
    TORPEDO_SKIFF("Torpedo Skiff", 2, 500, EnemyMedium.WATER, 18f, 42f),
    BOSS_GOLIATH("Goliath APC", 22, 2500, EnemyMedium.ROAD, 42f, 88f),
    BOSS_TYPHOON("Typhoon Gunboat", 24, 2500, EnemyMedium.WATER, 46f, 92f);

    val isBoss: Boolean
        get() = this == BOSS_GOLIATH || this == BOSS_TYPHOON
}

enum class CivilianKind(
    val isWatercraft: Boolean,
    val halfWidth: Float,
    val halfHeight: Float,
) {
    SEDAN_BLUE(false, 16f, 40f),
    COMPACT_TAN(false, 15f, 36f),
    CRUISER_WHITE(true, 18f, 42f),
}

enum class HazardKind {
    ROAD_MINE,
    EXPLOSIVE_BARREL,
    BOMB_RETICLE,
    ROCKFALL_ZONE,
    OIL_POOL,
    SMOKE_CLOUD,
    EMP_RING,
}

enum class ProjectileKind {
    PLAYER_CANNON,
    HOMING_SAM,
    ENEMY_BULLET,
    ENEMY_TORPEDO,
}

enum class DifficultyMode(
    val key: String,
    val label: String,
    val enemySpeedScale: Float,
    val enemySpawnRateScale: Float,
    val playerDamageScale: Float,
) {
    ROOKIE("rookie", "Rookie", 0.86f, 0.85f, 1.0f),
    AGENT("agent", "Agent", 1.00f, 1.00f, 1.0f),
    VETERAN("veteran", "Veteran", 1.18f, 1.22f, 1.0f);

    companion object {
        fun fromKey(raw: String): DifficultyMode =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) } ?: AGENT
    }
}

enum class WeaponsRigPhase {
    INACTIVE,
    ENTERING,
    CRUISING,
    DOCKING,
    EXITING,
}

data class ContractSpec(
    val id: Int,
    val code: String,
    val title: String,
    val biome: Biome,
    val targetDistance: Float,
    val scoreTargetFor2Stars: Int,
    val bossKind: EnemyKind?,
    val preSpawnRigAtSeconds: Float?,
    val hasFork: Boolean,
    val hasWaterSection: Boolean,
    val summary: String,
)

data class HighScoreEntry(
    val score: Int,
    val biomeOrdinal: Int,
    val chassisId: Int,
) {
    val biome: Biome
        get() = Biome.entries[biomeOrdinal.coerceIn(0, Biome.entries.lastIndex)]

    val chassis: ChassisSpec
        get() = ChassisSpec.fromId(chassisId)
}

data class PursuitSettingsSnapshot(
    val highScores: List<HighScoreEntry> = emptyList(),
    val contractStars: List<Int> = List(12) { 0 },
    val selectedChassisId: Int = 0,
    val slotAGadget: GadgetType = GadgetType.HOMING_SAM,
    val slotBGadget: GadgetType = GadgetType.OIL_SLICK,
    val autoFire: Boolean = true,
    val leftHandedHud: Boolean = false,
    val steerSensitivity: Float = 1.0f,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val difficulty: DifficultyMode = DifficultyMode.AGENT,
) {
    val highScore: Int
        get() = highScores.maxOfOrNull { it.score } ?: 0

    val totalStars: Int
        get() = contractStars.sum()

    fun isChassisUnlocked(spec: ChassisSpec): Boolean = totalStars >= spec.unlockStars
}

sealed interface SimEvent {
    data object CannonFired : SimEvent
    data class GadgetActivated(val gadget: GadgetType) : SimEvent
    data class EnemyHit(val kind: EnemyKind) : SimEvent
    data class EnemyDestroyed(val kind: EnemyKind, val worldX: Float, val screenY: Float) : SimEvent
    data object ArmorClang : SimEvent
    data object CivilianPenalty : SimEvent
    data object CivilianDeflected : SimEvent
    data class PlayerDamaged(val remainingArmor: Int) : SimEvent
    data object RigDocked : SimEvent
    data class BoathouseMorph(val toMode: VehicleMode) : SimEvent
    data object ForkWarning : SimEvent
    data object IceWarning : SimEvent
    data object BossAlert : SimEvent
    data object NearMiss : SimEvent
    data object TireScreech : SimEvent
    data class LevelComplete(val starsEarned: Int, val finalScore: Int) : SimEvent
    data class GameOver(val finalScore: Int) : SimEvent
}

data class ParticleCue(
    var active: Boolean = false,
    var localX: Float = 0f,
    var screenY: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.4f,
    var size: Float = 6f,
    var kind: Int = 0, // 0=spark, 1=explosion, 2=smoke, 3=splash, 4=emp
)
