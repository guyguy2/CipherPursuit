package com.happypuppy.cipherpursuit.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.TimeUtils
import com.happypuppy.cipherpursuit.platform.HapticKind
import com.happypuppy.cipherpursuit.platform.PlatformBridge
import com.happypuppy.cipherpursuit.sim.GadgetType
import com.happypuppy.cipherpursuit.sim.PursuitSettingsSnapshot
import com.happypuppy.cipherpursuit.sim.SimEvent
import com.happypuppy.cipherpursuit.sim.VehicleMode
import kotlin.random.Random

/**
 * Cooldown-throttled SFX, pitch-modulated engine/hydrofoil loops,
 * D-Dorian pursuit/boss music, haptics, and reduced-motion trauma camera shake.
 */
class PursuitAudioController(
    private val bridge: PlatformBridge,
    private val minRepeatMs: Long = 45L,
) : Disposable {

    var soundEnabled: Boolean = true
    var musicEnabled: Boolean = true
    var hapticsEnabled: Boolean = true
    var reducedMotion: Boolean = false

    private val sounds = mutableMapOf<String, Sound>()
    private val lastPlayedMs = mutableMapOf<String, Long>()
    private var mainMusic: Music? = null
    private var bossMusic: Music? = null
    private var activeBossTrack: Boolean = false

    private var activeLoopKey: String? = null
    private var activeLoopId: Long = -1L
    private var trauma: Float = 0f

    fun loadAssets() {
        registerSound("cannon", "sfx/sfx_cannon.wav")
        registerSound("missile", "sfx/sfx_missile.wav")
        registerSound("oil", "sfx/sfx_oil.wav")
        registerSound("smoke", "sfx/sfx_smoke.wav")
        registerSound("emp", "sfx/sfx_emp.wav")
        registerSound("nitro", "sfx/sfx_nitro.wav")
        registerSound("hit", "sfx/sfx_hit.wav")
        registerSound("explosion", "sfx/sfx_explosion.wav")
        registerSound("civilian_alert", "sfx/sfx_civilian_alert.wav")
        registerSound("rig_dock", "sfx/sfx_rig_dock.wav")
        registerSound("tire_screech", "sfx/sfx_tire_screech.wav")
        registerSound("ui_tap", "sfx/sfx_ui_tap.wav")
        registerSound("engine_loop", "sfx/sfx_engine_loop.wav")
        registerSound("boat_loop", "sfx/sfx_boat_loop.wav")

        mainMusic = loadMusic("music/pursuit_theme.wav", volume = 0.44f)
        bossMusic = loadMusic("music/boss_alert.wav", volume = 0.48f)
    }

    private fun registerSound(key: String, path: String) {
        val fh = Gdx.files.internal(path)
        if (fh.exists()) {
            sounds[key] = Gdx.audio.newSound(fh)
        }
    }

    private fun loadMusic(path: String, volume: Float): Music? {
        val fh = Gdx.files.internal(path)
        if (!fh.exists()) return null
        return Gdx.audio.newMusic(fh).apply {
            isLooping = true
            this.volume = volume
        }
    }

    fun applySettings(snapshot: PursuitSettingsSnapshot, effectiveReducedMotion: Boolean) {
        soundEnabled = snapshot.soundEnabled
        musicEnabled = snapshot.musicEnabled
        hapticsEnabled = snapshot.hapticsEnabled
        reducedMotion = effectiveReducedMotion
        if (!soundEnabled) {
            stopLoop()
        }
    }

    fun playUiTap() {
        playSfx("ui_tap", volume = 0.72f)
        haptic(HapticKind.UI_TAP)
    }

    fun playSfx(key: String, volume: Float = 0.90f, pitchJitter: Float = 0.04f) {
        if (!soundEnabled) return
        val sfx = sounds[key] ?: return
        val now = TimeUtils.millis()
        val prev = lastPlayedMs[key] ?: 0L
        if (now - prev < minRepeatMs) return
        lastPlayedMs[key] = now
        val pitch = if (pitchJitter > 0f) 1f + (Random.nextFloat() * 2f - 1f) * pitchJitter else 1f
        sfx.play(volume, pitch.coerceIn(0.6f, 1.8f), 0f)
    }

    fun syncVehicleLoop(active: Boolean, mode: VehicleMode, forwardSpeed: Float) {
        if (!active || !soundEnabled) {
            stopLoop()
            return
        }
        val key = if (mode == VehicleMode.HYDROFOIL) "boat_loop" else "engine_loop"
        val sfx = sounds[key] ?: return
        val norm = ((forwardSpeed - 264f) / (696f - 264f)).coerceIn(0f, 1.2f)
        val pitch = (0.78f + norm * 0.56f).coerceIn(0.75f, 1.45f)
        val vol = 0.24f + norm * 0.14f

        if (activeLoopKey == key && activeLoopId != -1L) {
            sfx.setPitch(activeLoopId, pitch)
            sfx.setVolume(activeLoopId, vol)
            return
        }
        stopLoop()
        activeLoopKey = key
        activeLoopId = sfx.loop(vol, pitch, 0f)
    }

    fun stopLoop() {
        val key = activeLoopKey
        if (key != null && activeLoopId != -1L) {
            sounds[key]?.stop(activeLoopId)
        }
        activeLoopKey = null
        activeLoopId = -1L
    }

    fun syncMusic(shouldPlay: Boolean, bossActive: Boolean) {
        activeBossTrack = bossActive
        val wantMain = shouldPlay && musicEnabled && !bossActive
        val wantBoss = shouldPlay && musicEnabled && bossActive

        mainMusic?.let { m ->
            if (wantMain) {
                if (!m.isPlaying) m.play()
            } else if (m.isPlaying) {
                m.pause()
            }
        }
        bossMusic?.let { b ->
            if (wantBoss) {
                if (!b.isPlaying) b.play()
            } else if (b.isPlaying) {
                b.pause()
            }
        }
    }

    fun onSimEvents(events: List<SimEvent>) {
        for (ev in events) {
            when (ev) {
                SimEvent.CannonFired -> playSfx("cannon", volume = 0.42f, pitchJitter = 0.05f)
                is SimEvent.GadgetActivated -> when (ev.gadget) {
                    GadgetType.HOMING_SAM -> {
                        playSfx("missile", 0.90f)
                        haptic(HapticKind.GADGET_FIRE)
                    }
                    GadgetType.OIL_SLICK -> {
                        playSfx("oil", 0.85f)
                        haptic(HapticKind.GADGET_FIRE)
                    }
                    GadgetType.SMOKE_SCREEN -> {
                        playSfx("smoke", 0.85f)
                        haptic(HapticKind.GADGET_FIRE)
                    }
                    GadgetType.EMP_BURST -> {
                        playSfx("emp", 0.92f)
                        haptic(HapticKind.GADGET_FIRE)
                        addTrauma(0.35f)
                    }
                    GadgetType.NITRO_SHIELD -> {
                        playSfx("nitro", 0.92f)
                        haptic(HapticKind.GADGET_FIRE)
                    }
                }
                is SimEvent.EnemyHit -> playSfx("hit", 0.65f)
                is SimEvent.EnemyDestroyed -> {
                    playSfx("explosion", 0.92f)
                    haptic(if (ev.kind.isBoss) HapticKind.EXPLOSION else HapticKind.HIT_IMPACT)
                    addTrauma(if (ev.kind.isBoss) 0.70f else 0.28f)
                }
                SimEvent.ArmorClang -> playSfx("hit", 0.75f, pitchJitter = 0.12f)
                SimEvent.CivilianPenalty -> {
                    playSfx("civilian_alert", 0.95f, pitchJitter = 0f)
                    haptic(HapticKind.CIVILIAN_PENALTY)
                    addTrauma(0.35f)
                }
                SimEvent.CivilianDeflected -> playSfx("ui_tap", 0.60f)
                is SimEvent.PlayerDamaged -> {
                    playSfx("hit", 0.95f)
                    haptic(HapticKind.HIT_IMPACT)
                    addTrauma(0.45f)
                }
                SimEvent.RigDocked -> {
                    playSfx("rig_dock", 0.95f, pitchJitter = 0f)
                    haptic(HapticKind.RIG_DOCK)
                }
                is SimEvent.BoathouseMorph -> playSfx("nitro", 0.78f)
                SimEvent.ForkWarning -> playSfx("ui_tap", 0.65f)
                SimEvent.IceWarning -> playSfx("tire_screech", 0.65f)
                SimEvent.BossAlert -> {
                    playSfx("civilian_alert", 0.90f)
                    addTrauma(0.4f)
                }
                SimEvent.NearMiss -> playSfx("ui_tap", 0.50f)
                SimEvent.TireScreech -> playSfx("tire_screech", 0.65f)
                is SimEvent.LevelComplete -> {
                    playSfx("rig_dock", 0.95f)
                    stopLoop()
                }
                is SimEvent.GameOver -> {
                    playSfx("explosion", 0.95f)
                    haptic(HapticKind.GAME_OVER)
                    stopLoop()
                }
            }
        }
    }

    private fun haptic(kind: HapticKind) {
        if (hapticsEnabled) bridge.triggerHaptic(kind)
    }

    fun addTrauma(amount: Float) {
        if (reducedMotion) return
        trauma = (trauma + amount).coerceIn(0f, 1f)
    }

    fun clearTrauma() {
        trauma = 0f
    }

    fun stepShake(dt: Float, outOffset: FloatArray) {
        if (reducedMotion || trauma <= 0f) {
            trauma = 0f
            outOffset[0] = 0f
            outOffset[1] = 0f
            return
        }
        trauma = (trauma - 2.6f * dt.coerceAtMost(0.05f)).coerceAtLeast(0f)
        val mag = trauma * trauma * 10f
        outOffset[0] = (Random.nextFloat() * 2f - 1f) * mag
        outOffset[1] = (Random.nextFloat() * 2f - 1f) * mag
    }

    override fun dispose() {
        stopLoop()
        sounds.values.forEach { it.dispose() }
        sounds.clear()
        mainMusic?.dispose()
        mainMusic = null
        bossMusic?.dispose()
        bossMusic = null
    }
}
