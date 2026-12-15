package com.happypuppy.cipherpursuit.sim

/**
 * Pure-Kotlin persistence interface so save codec tests run on JVM without libGDX.
 */
interface PreferencesStore {
    fun getString(key: String, defaultValue: String): String
    fun putString(key: String, value: String)
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getFloat(key: String, defaultValue: Float): Float
    fun putFloat(key: String, value: Float)
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun flush()
}

class InMemoryPreferencesStore : PreferencesStore {
    private val strings = mutableMapOf<String, String>()
    private val ints = mutableMapOf<String, Int>()
    private val floats = mutableMapOf<String, Float>()
    private val booleans = mutableMapOf<String, Boolean>()

    override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue
    override fun putString(key: String, value: String) { strings[key] = value }
    override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue
    override fun putInt(key: String, value: Int) { ints[key] = value }
    override fun getFloat(key: String, defaultValue: Float): Float = floats[key] ?: defaultValue
    override fun putFloat(key: String, value: Float) { floats[key] = value }
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
    override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
    override fun flush() = Unit
}

/**
 * Corruption-safe serializer for high scores, contract stars, chassis unlocks,
 * gadget loadouts, and Settings toggles.
 */
class PursuitSaveCodec(private val store: PreferencesStore) {

    fun load(): PursuitSettingsSnapshot {
        val rawScores = safeGetString(KEY_HIGH_SCORES, "")
        val parsedScores = parseHighScores(rawScores).toMutableList()
        val legacyBest = safeGetInt(KEY_HIGH_SCORE, 0).coerceAtLeast(0)
        if (parsedScores.isEmpty() && legacyBest > 0) {
            parsedScores.add(HighScoreEntry(legacyBest, 0, 0))
        }
        val topScores = parsedScores.sortedByDescending { it.score }.take(MAX_HIGH_SCORES)

        val stars = parseStars(safeGetString(KEY_CONTRACT_STARS, ""))
        val totalStars = stars.sum()

        val rawChassisId = safeGetInt(KEY_SELECTED_CHASSIS, 0)
        val requestedChassis = ChassisSpec.fromId(rawChassisId)
        val clampedChassisId = if (totalStars >= requestedChassis.unlockStars) {
            requestedChassis.id
        } else {
            ChassisSpec.CIPHER_7.id
        }

        val slotA = GadgetType.fromNameOrNull(safeGetString(KEY_SLOT_A_GADGET, "")) ?: GadgetType.HOMING_SAM
        val slotB = GadgetType.fromNameOrNull(safeGetString(KEY_SLOT_B_GADGET, "")) ?: GadgetType.OIL_SLICK

        val sensitivity = safeGetFloat(KEY_STEER_SENSITIVITY, 1.0f)
            .let { if (it.isNaN() || it.isInfinite()) 1.0f else it }
            .coerceIn(0.7f, 1.6f)

        return PursuitSettingsSnapshot(
            highScores = topScores,
            contractStars = stars,
            selectedChassisId = clampedChassisId,
            slotAGadget = slotA,
            slotBGadget = slotB,
            autoFire = safeGetBoolean(KEY_AUTO_FIRE, true),
            leftHandedHud = safeGetBoolean(KEY_LEFT_HANDED_HUD, false),
            steerSensitivity = sensitivity,
            soundEnabled = safeGetBoolean(KEY_SOUND_ENABLED, true),
            musicEnabled = safeGetBoolean(KEY_MUSIC_ENABLED, true),
            hapticsEnabled = safeGetBoolean(KEY_HAPTICS_ENABLED, true),
            reducedMotion = safeGetBoolean(KEY_REDUCED_MOTION, false),
            difficulty = DifficultyMode.fromKey(safeGetString(KEY_DIFFICULTY, DifficultyMode.AGENT.key)),
        )
    }

    fun save(snapshot: PursuitSettingsSnapshot) {
        val sortedTop = snapshot.highScores
            .filter { it.score > 0 }
            .sortedByDescending { it.score }
            .take(MAX_HIGH_SCORES)
        val encodedScores = sortedTop.joinToString("|") {
            "${it.score},${it.biomeOrdinal.coerceIn(0, Biome.entries.lastIndex)},${it.chassisId.coerceIn(0, 2)}"
        }
        val normalizedStars = List(CONTRACT_COUNT) { idx ->
            snapshot.contractStars.getOrElse(idx) { 0 }.coerceIn(0, 3)
        }
        val totalStars = normalizedStars.sum()
        val requestedChassis = ChassisSpec.fromId(snapshot.selectedChassisId)
        val safeChassisId = if (totalStars >= requestedChassis.unlockStars) requestedChassis.id else 0

        store.putString(KEY_HIGH_SCORES, encodedScores)
        store.putInt(KEY_HIGH_SCORE, sortedTop.firstOrNull()?.score ?: 0)
        store.putString(KEY_CONTRACT_STARS, normalizedStars.joinToString(","))
        store.putInt(KEY_SELECTED_CHASSIS, safeChassisId)
        store.putString(KEY_SLOT_A_GADGET, snapshot.slotAGadget.name)
        store.putString(KEY_SLOT_B_GADGET, snapshot.slotBGadget.name)
        store.putBoolean(KEY_AUTO_FIRE, snapshot.autoFire)
        store.putBoolean(KEY_LEFT_HANDED_HUD, snapshot.leftHandedHud)
        store.putFloat(KEY_STEER_SENSITIVITY, snapshot.steerSensitivity.coerceIn(0.7f, 1.6f))
        store.putBoolean(KEY_SOUND_ENABLED, snapshot.soundEnabled)
        store.putBoolean(KEY_MUSIC_ENABLED, snapshot.musicEnabled)
        store.putBoolean(KEY_HAPTICS_ENABLED, snapshot.hapticsEnabled)
        store.putBoolean(KEY_REDUCED_MOTION, snapshot.reducedMotion)
        store.putString(KEY_DIFFICULTY, snapshot.difficulty.key)
        store.flush()
    }

    fun recordEndlessScore(snapshot: PursuitSettingsSnapshot, entry: HighScoreEntry): PursuitSettingsSnapshot {
        if (entry.score <= 0) return snapshot
        val updated = (snapshot.highScores + entry)
            .sortedByDescending { it.score }
            .take(MAX_HIGH_SCORES)
        return snapshot.copy(highScores = updated).also { save(it) }
    }

    fun recordContractStars(snapshot: PursuitSettingsSnapshot, contractId: Int, stars: Int): PursuitSettingsSnapshot {
        val idx = (contractId - 1).coerceIn(0, CONTRACT_COUNT - 1)
        val updatedStars = snapshot.contractStars.toMutableList()
        while (updatedStars.size < CONTRACT_COUNT) updatedStars.add(0)
        if (stars > updatedStars[idx]) {
            updatedStars[idx] = stars.coerceIn(0, 3)
        }
        return snapshot.copy(contractStars = updatedStars).also { save(it) }
    }

    fun resetHighScores(snapshot: PursuitSettingsSnapshot): PursuitSettingsSnapshot =
        snapshot.copy(highScores = emptyList()).also { save(it) }

    private fun parseHighScores(raw: String): List<HighScoreEntry> {
        if (raw.isBlank()) return emptyList()
        val result = ArrayList<HighScoreEntry>(MAX_HIGH_SCORES)
        for (token in raw.split('|')) {
            val parts = token.split(',')
            if (parts.size < 3) continue
            val score = parts[0].trim().toIntOrNull()?.takeIf { it > 0 } ?: continue
            val biomeOrd = parts[1].trim().toIntOrNull()?.coerceIn(0, Biome.entries.lastIndex) ?: 0
            val chassisId = parts[2].trim().toIntOrNull()?.coerceIn(0, ChassisSpec.entries.lastIndex) ?: 0
            result.add(HighScoreEntry(score, biomeOrd, chassisId))
        }
        return result
    }

    private fun parseStars(raw: String): List<Int> {
        if (raw.isBlank()) return List(CONTRACT_COUNT) { 0 }
        val parts = raw.split(',')
        return List(CONTRACT_COUNT) { idx ->
            parts.getOrNull(idx)?.trim()?.toIntOrNull()?.coerceIn(0, 3) ?: 0
        }
    }

    private fun safeGetString(key: String, def: String): String =
        try { store.getString(key, def) } catch (_: Throwable) { def }

    private fun safeGetInt(key: String, def: Int): Int =
        try { store.getInt(key, def) } catch (_: Throwable) { def }

    private fun safeGetFloat(key: String, def: Float): Float =
        try { store.getFloat(key, def) } catch (_: Throwable) { def }

    private fun safeGetBoolean(key: String, def: Boolean): Boolean =
        try { store.getBoolean(key, def) } catch (_: Throwable) { def }

    companion object {
        const val MAX_HIGH_SCORES = 5
        const val CONTRACT_COUNT = 12

        const val KEY_HIGH_SCORES = "high_scores"
        const val KEY_HIGH_SCORE = "high_score"
        const val KEY_CONTRACT_STARS = "contract_stars"
        const val KEY_SELECTED_CHASSIS = "selected_chassis"
        const val KEY_SLOT_A_GADGET = "slot_a_gadget"
        const val KEY_SLOT_B_GADGET = "slot_b_gadget"
        const val KEY_AUTO_FIRE = "auto_fire"
        const val KEY_LEFT_HANDED_HUD = "left_handed_hud"
        const val KEY_STEER_SENSITIVITY = "steer_sensitivity"
        const val KEY_SOUND_ENABLED = "sound_enabled"
        const val KEY_MUSIC_ENABLED = "music_enabled"
        const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        const val KEY_REDUCED_MOTION = "reduced_motion"
        const val KEY_DIFFICULTY = "difficulty"
    }
}
