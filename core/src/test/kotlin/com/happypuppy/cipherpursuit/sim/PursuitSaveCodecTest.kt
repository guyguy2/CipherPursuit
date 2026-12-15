package com.happypuppy.cipherpursuit.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PursuitSaveCodecTest {

    @Test
    fun `round trip persists top 5 scores, stars, loadout, and settings`() {
        val store = InMemoryPreferencesStore()
        val codec = PursuitSaveCodec(store)

        val stars = List(12) { idx -> if (idx < 5) 2 else 0 } // 10 stars -> Kestrel-GT unlocked
        val snapshot = PursuitSettingsSnapshot(
            highScores = listOf(
                HighScoreEntry(12_400, Biome.ALPINE_ICE_PASS.ordinal, 1),
                HighScoreEntry(9_100, Biome.METRO_EXPRESSWAY.ordinal, 0),
            ),
            contractStars = stars,
            selectedChassisId = 1,
            slotAGadget = GadgetType.EMP_BURST,
            slotBGadget = GadgetType.NITRO_SHIELD,
            autoFire = false,
            leftHandedHud = true,
            steerSensitivity = 1.3f,
            soundEnabled = false,
            musicEnabled = false,
            hapticsEnabled = false,
            reducedMotion = true,
            difficulty = DifficultyMode.VETERAN,
        )
        codec.save(snapshot)

        val loaded = codec.load()
        assertEquals(2, loaded.highScores.size)
        assertEquals(12_400, loaded.highScores[0].score)
        assertEquals(10, loaded.totalStars)
        assertEquals(1, loaded.selectedChassisId)
        assertEquals(GadgetType.EMP_BURST, loaded.slotAGadget)
        assertEquals(GadgetType.NITRO_SHIELD, loaded.slotBGadget)
        assertEquals(false, loaded.autoFire)
        assertEquals(true, loaded.leftHandedHud)
        assertEquals(1.3f, loaded.steerSensitivity, 0.001f)
        assertEquals(false, loaded.soundEnabled)
        assertEquals(false, loaded.musicEnabled)
        assertEquals(false, loaded.hapticsEnabled)
        assertEquals(true, loaded.reducedMotion)
        assertEquals(DifficultyMode.VETERAN, loaded.difficulty)
    }

    @Test
    fun `locked chassis selection clamps safely back to Cipher-7`() {
        val store = InMemoryPreferencesStore()
        val codec = PursuitSaveCodec(store)
        store.putString(PursuitSaveCodec.KEY_CONTRACT_STARS, "1,0,0,0,0,0,0,0,0,0,0,0") // 1 star
        store.putInt(PursuitSaveCodec.KEY_SELECTED_CHASSIS, 2) // Bastion-R8 requires 20 stars

        val loaded = codec.load()
        assertEquals(0, loaded.selectedChassisId)
    }

    @Test
    fun `corrupt and truncated payloads fall back safely without throwing`() {
        val store = InMemoryPreferencesStore()
        store.putString(PursuitSaveCodec.KEY_HIGH_SCORES, "bad|9999,abc|1200,99,-5|-400,0,0")
        store.putString(PursuitSaveCodec.KEY_CONTRACT_STARS, "99,-3,2,xyz")
        store.putString(PursuitSaveCodec.KEY_SLOT_A_GADGET, "UNKNOWN_GADGET")
        store.putString(PursuitSaveCodec.KEY_DIFFICULTY, "nightmare")
        store.putFloat(PursuitSaveCodec.KEY_STEER_SENSITIVITY, Float.NaN)

        val loaded = PursuitSaveCodec(store).load()
        assertEquals(1, loaded.highScores.size)
        assertEquals(1200, loaded.highScores[0].score)
        assertEquals(12, loaded.contractStars.size)
        assertEquals(3, loaded.contractStars[0]) // clamped from 99
        assertEquals(0, loaded.contractStars[1]) // clamped from -3
        assertEquals(2, loaded.contractStars[2])
        assertEquals(GadgetType.HOMING_SAM, loaded.slotAGadget)
        assertEquals(DifficultyMode.AGENT, loaded.difficulty)
        assertEquals(1.0f, loaded.steerSensitivity, 0.001f)
    }

    @Test
    fun `recordEndlessScore keeps only top 5 sorted descending`() {
        val store = InMemoryPreferencesStore()
        val codec = PursuitSaveCodec(store)
        var snap = codec.load()
        for (s in listOf(1000, 5000, 2000, 8000, 3000, 9000, 4000)) {
            snap = codec.recordEndlessScore(snap, HighScoreEntry(s, 0, 0))
        }
        assertEquals(5, snap.highScores.size)
        assertEquals(listOf(9000, 8000, 5000, 4000, 3000), snap.highScores.map { it.score })
    }

    @Test
    fun `recordContractStars preserves highest stars achieved per mission`() {
        val store = InMemoryPreferencesStore()
        val codec = PursuitSaveCodec(store)
        var snap = codec.load()
        snap = codec.recordContractStars(snap, 1, 3)
        snap = codec.recordContractStars(snap, 1, 1)
        assertEquals(3, snap.contractStars[0])
        assertTrue(snap.isChassisUnlocked(ChassisSpec.CIPHER_7))
    }

    @Test
    fun `resetHighScores clears top 5 while retaining stars and settings`() {
        val store = InMemoryPreferencesStore()
        val codec = PursuitSaveCodec(store)
        var snap = codec.recordContractStars(codec.load(), 1, 3)
        snap = codec.recordEndlessScore(snap, HighScoreEntry(7500, 1, 0))
        snap = codec.resetHighScores(snap)
        assertTrue(snap.highScores.isEmpty())
        assertEquals(3, snap.contractStars[0])
    }
}
