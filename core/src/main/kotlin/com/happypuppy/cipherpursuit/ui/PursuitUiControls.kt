package com.happypuppy.cipherpursuit.ui

/**
 * Pure-Kotlin registry of icon-backed controls for Cipher Pursuit (zero libGDX/Android imports).
 * Aligns with common_ui/STANDARDS.md Section 2.4 for JVM verification.
 */
enum class PursuitControlTier {
    ICON_ONLY,
    ICON_AND_LABEL,
}

data class PursuitIconControlSpec(
    val id: String,
    val contentDescription: String,
    val tier: PursuitControlTier,
    val screen: String,
    val rect: RectBounds,
)

object PursuitUiControls {
    const val MIN_GAP: Float = 8f

    fun controlsFor(layout: PursuitLayoutSnapshot): List<PursuitIconControlSpec> = listOf(
        // In-game HUD
        PursuitIconControlSpec("hud_pause", "Pause game", PursuitControlTier.ICON_ONLY, "hud", layout.pauseBtn),
        PursuitIconControlSpec("gameplay_gadget_a", "Use gadget slot A", PursuitControlTier.ICON_ONLY, "hud", layout.gadgetABtn),
        PursuitIconControlSpec("gameplay_gadget_b", "Use gadget slot B", PursuitControlTier.ICON_ONLY, "hud", layout.gadgetBBtn),
        PursuitIconControlSpec("gameplay_fire", "Fire weapon", PursuitControlTier.ICON_ONLY, "hud", layout.fireBtn),
        PursuitIconControlSpec("rig_swap_a", "Swap gadget slot A at weapons rig", PursuitControlTier.ICON_AND_LABEL, "hud", layout.rigSwapABtn),
        PursuitIconControlSpec("rig_swap_b", "Swap gadget slot B at weapons rig", PursuitControlTier.ICON_AND_LABEL, "hud", layout.rigSwapBBtn),

        // Title screen
        PursuitIconControlSpec("title_garage", "Open garage and loadout", PursuitControlTier.ICON_AND_LABEL, "title", layout.titleGarageBtn),
        PursuitIconControlSpec("title_scores", "Open high scores", PursuitControlTier.ICON_AND_LABEL, "title", layout.titleHighScoresBtn),
        PursuitIconControlSpec("title_settings", "Open settings", PursuitControlTier.ICON_AND_LABEL, "title", layout.titleSettingsBtn),

        // Garage subscreen
        PursuitIconControlSpec("garage_slot_a", "Cycle gadget slot A", PursuitControlTier.ICON_AND_LABEL, "garage", layout.garageSlotARect),
        PursuitIconControlSpec("garage_slot_b", "Cycle gadget slot B", PursuitControlTier.ICON_AND_LABEL, "garage", layout.garageSlotBRect),

        // Subscreen back buttons
        PursuitIconControlSpec("subscreen_back", "Back to previous screen", PursuitControlTier.ICON_AND_LABEL, "subscreen", layout.listBackBtn),

        // Pause modal
        PursuitIconControlSpec("pause_restart", "Restart sector", PursuitControlTier.ICON_AND_LABEL, "pause", layout.pauseRestartBtn),
        PursuitIconControlSpec("pause_settings", "Open settings", PursuitControlTier.ICON_AND_LABEL, "pause", layout.pauseSettingsBtn),
        PursuitIconControlSpec("pause_menu", "Return to main menu", PursuitControlTier.ICON_AND_LABEL, "pause", layout.pauseMenuBtn),

        // End / Result modal
        PursuitIconControlSpec("result_menu", "Return to main menu", PursuitControlTier.ICON_AND_LABEL, "result", layout.resultMenuBtn),

        // Settings modal
        PursuitIconControlSpec("settings_close_x", "Close settings", PursuitControlTier.ICON_ONLY, "settings", layout.settingsModalCloseX),
        PursuitIconControlSpec("settings_sound", "Toggle sound effects", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsSoundRow),
        PursuitIconControlSpec("settings_music", "Toggle music", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsMusicRow),
        PursuitIconControlSpec("settings_haptics", "Toggle haptics", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsHapticsRow),
        PursuitIconControlSpec("settings_motion", "Toggle reduced motion", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsMotionRow),
        PursuitIconControlSpec("settings_auto_fire", "Toggle auto-fire", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsAutoFireRow),
        PursuitIconControlSpec("settings_left_hud", "Toggle left-handed HUD", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsLeftHandRow),
        PursuitIconControlSpec("settings_sensitivity", "Cycle steering sensitivity", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsSensRow),
        PursuitIconControlSpec("settings_difficulty", "Cycle difficulty", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsDiffRow),
        PursuitIconControlSpec("settings_about", "About and privacy", PursuitControlTier.ICON_AND_LABEL, "settings", layout.settingsAboutBtn),

        // About modal
        PursuitIconControlSpec("about_close_x", "Close about dialog", PursuitControlTier.ICON_ONLY, "about", layout.aboutModalCloseX),
    )
}
