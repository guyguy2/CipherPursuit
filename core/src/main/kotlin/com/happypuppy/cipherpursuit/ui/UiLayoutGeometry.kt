package com.happypuppy.cipherpursuit.ui

import kotlin.math.max

/**
 * Pure-Kotlin Option A visual tokens & responsive layout geometry calculator
 * (zero libGDX / Android imports) so JVM unit tests verify >= 48dp touch floors
 * and <= 420u modal card bounds across phones and iPads.
 */
object PursuitUiTokens {
    const val BG_CANVAS_HEX = 0x0B1020
    const val SURFACE_HUD_HEX = 0x11182C
    const val SURFACE_CARD_HEX = 0x11182C
    const val SURFACE_ELEVATED_HEX = 0x18223D
    const val BORDER_SUBTLE_HEX = 0x2B3A5C
    const val SCRIM_MODAL_HEX = 0x070B16

    const val TEXT_PRIMARY_HEX = 0xF8FAFC
    const val TEXT_SECONDARY_HEX = 0x94A3B8
    const val DARK_INK_HEX = 0x06101C

    const val ACCENT_PRIMARY_HEX = 0x22D3EE
    const val ACCENT_WARN_HEX = 0xF59E0B
    const val ACCENT_DANGER_HEX = 0xFB7185
    const val ACCENT_SUCCESS_HEX = 0x34D399

    const val BASE_WORLD_W = 540f
    const val BASE_WORLD_H = 960f
    const val TOUCH_DP_FLOOR = 48f
    const val TOUCH_WORLD_FLOOR = 72f
    const val TOUCH_GAP_MIN = 12f
    const val CARD_MAX_W = 420f
}

data class RectBounds(
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
) {
    fun contains(px: Float, py: Float): Boolean =
        px >= x && px <= x + w && py >= y && py <= y + h
}

data class SafeWorldMargins(
    val top: Float = 0f,
    val bottom: Float = 0f,
    val left: Float = 0f,
    val right: Float = 0f,
)

data class PursuitLayoutSnapshot(
    val worldW: Float,
    val worldH: Float,
    val safe: SafeWorldMargins,
    val touchFloorWorld: Float,
    val hudBar: RectBounds,
    val pauseBtn: RectBounds,
    val steerDeck: RectBounds,
    val gadgetABtn: RectBounds,
    val gadgetBBtn: RectBounds,
    val fireBtn: RectBounds,
    val rigSwapABtn: RectBounds,
    val rigSwapBBtn: RectBounds,
    val titleCard: RectBounds,
    val titlePlayContractsBtn: RectBounds,
    val titlePlayEndlessBtn: RectBounds,
    val titleGarageBtn: RectBounds,
    val titleHighScoresBtn: RectBounds,
    val titleSettingsBtn: RectBounds,
    val modalCard: RectBounds,
    val pauseResumeBtn: RectBounds,
    val pauseRestartBtn: RectBounds,
    val pauseSettingsBtn: RectBounds,
    val pauseMenuBtn: RectBounds,
    val resultPrimaryBtn: RectBounds,
    val resultMenuBtn: RectBounds,
    val confirmCard: RectBounds,
    val confirmCancelBtn: RectBounds,
    val confirmAcceptBtn: RectBounds,
    val listCard: RectBounds,
    val listBackBtn: RectBounds,
    val settingsSoundRow: RectBounds,
    val settingsMusicRow: RectBounds,
    val settingsHapticsRow: RectBounds,
    val settingsAutoFireRow: RectBounds,
    val settingsLeftHandRow: RectBounds,
    val settingsSensRow: RectBounds,
    val settingsDiffRow: RectBounds,
    val settingsMotionRow: RectBounds,
    val settingsAboutBtn: RectBounds,
    val aboutPrivacyBtn: RectBounds,
    val aboutRateBtn: RectBounds,
    val aboutCloseBtn: RectBounds,
    val highScoreResetBtn: RectBounds,
)

object UiLayoutCalculator {

    fun dpToWorldUnits(
        dp: Float,
        worldW: Float,
        worldH: Float,
        screenWpx: Int,
        screenHpx: Int,
        densityScale: Float,
    ): Float {
        val safeWpx = screenWpx.coerceAtLeast(1).toFloat()
        val safeHpx = screenHpx.coerceAtLeast(1).toFloat()
        val px = dp * densityScale.coerceAtLeast(1f)
        val wuPerPxX = worldW / safeWpx
        val wuPerPxY = worldH / safeHpx
        return px * max(wuPerPxX, wuPerPxY)
    }

    fun compute(
        worldW: Float,
        worldH: Float,
        safe: SafeWorldMargins,
        screenWpx: Int,
        screenHpx: Int,
        densityScale: Float,
        leftHandedHud: Boolean,
        autoFire: Boolean,
    ): PursuitLayoutSnapshot {
        val minTouch = max(
            PursuitUiTokens.TOUCH_WORLD_FLOOR,
            dpToWorldUnits(PursuitUiTokens.TOUCH_DP_FLOOR, worldW, worldH, screenWpx, screenHpx, densityScale),
        )
        val minGap = max(
            PursuitUiTokens.TOUCH_GAP_MIN,
            dpToWorldUnits(8f, worldW, worldH, screenWpx, screenHpx, densityScale),
        )

        val playLeft = safe.left + 12f
        val playRight = worldW - safe.right - 12f
        val usableW = (playRight - playLeft).coerceAtLeast(300f)

        // Top HUD bar
        val hudH = max(72f, minTouch)
        val hudY = worldH - safe.top - hudH - 8f
        val hudBar = RectBounds(playLeft, hudY, usableW, hudH)
        val pauseSize = minTouch
        val pauseBtn = RectBounds(playRight - pauseSize, hudY + (hudH - pauseSize) * 0.5f, pauseSize, pauseSize)

        // Lower Steering Deck + Edge-Anchored Gadget Column
        val deckBottom = safe.bottom + 12f
        val deckTop = deckBottom + 244f
        val gadgetASize = max(84f, minTouch)
        val gadgetBSize = max(76f, minTouch)
        val fireSize = max(76f, minTouch)
        val gadgetGap = max(14f, minGap)

        val gadgetAX = if (leftHandedHud) playLeft else playRight - gadgetASize
        val gadgetBX = if (leftHandedHud) playLeft else playRight - gadgetBSize
        val gadgetAY = deckBottom
        val gadgetBY = gadgetAY + gadgetASize + gadgetGap

        val fireX = if (leftHandedHud) {
            gadgetAX + gadgetASize + gadgetGap
        } else {
            gadgetAX - gadgetGap - fireSize
        }

        val deckX = if (leftHandedHud) {
            (if (autoFire) gadgetAX + gadgetASize else fireX + fireSize) + gadgetGap
        } else {
            playLeft
        }
        val deckRight = if (leftHandedHud) {
            playRight
        } else {
            (if (autoFire) gadgetAX else fireX) - gadgetGap
        }
        val steerDeck = RectBounds(deckX, deckBottom, (deckRight - deckX).coerceAtLeast(160f), deckTop - deckBottom)

        val gadgetABtn = RectBounds(gadgetAX, gadgetAY, gadgetASize, gadgetASize)
        val gadgetBBtn = RectBounds(gadgetBX, gadgetBY, gadgetBSize, gadgetBSize)
        val fireBtn = RectBounds(fireX, gadgetAY, fireSize, fireSize)

        // Weapons Rig bay swap chips
        val swapW = max(144f, minTouch * 1.8f)
        val swapH = minTouch
        val centerX = worldW * 0.5f
        val rigSwapABtn = RectBounds(centerX - swapW - minGap * 0.5f, worldH * 0.56f, swapW, swapH)
        val rigSwapBBtn = RectBounds(centerX + minGap * 0.5f, worldH * 0.56f, swapW, swapH)

        // Card widths clamped <= 420 u
        val cardW = minOf(PursuitUiTokens.CARD_MAX_W, usableW - 12f)
        val cardX = (worldW - cardW) * 0.5f
        val innerPad = 20f
        val btnW = cardW - innerPad * 2f
        val btnH = minTouch

        // Title CTA panel (4 button rows)
        val titleCardH = btnH * 4f + minGap * 3f + 48f
        val titleCardY = max(safe.bottom + 24f, worldH * 0.08f)
        val titleCard = RectBounds(cardX, titleCardY, cardW, titleCardH)
        val tTop = titleCardY + titleCardH - 24f
        val titlePlayContractsBtn = RectBounds(cardX + innerPad, tTop - btnH, btnW, btnH)
        val titlePlayEndlessBtn = RectBounds(cardX + innerPad, tTop - btnH * 2f - minGap, btnW, btnH)
        val titleGarageBtn = RectBounds(cardX + innerPad, tTop - btnH * 3f - minGap * 2f, btnW, btnH)
        val halfBtnW = (btnW - minGap) * 0.5f
        val bottomRowY = tTop - btnH * 4f - minGap * 3f
        val titleHighScoresBtn = RectBounds(cardX + innerPad, bottomRowY, halfBtnW, btnH)
        val titleSettingsBtn = RectBounds(cardX + innerPad + halfBtnW + minGap, bottomRowY, halfBtnW, btnH)

        // Pause / Game Over / Level Complete modal card
        val modalH = 440f
        val modalY = (worldH - modalH) * 0.5f
        val modalCard = RectBounds(cardX, modalY, cardW, modalH)
        val pauseTop = modalY + modalH - 110f
        val pauseResumeBtn = RectBounds(cardX + innerPad, pauseTop - btnH, btnW, btnH)
        val pauseRestartBtn = RectBounds(cardX + innerPad, pauseTop - btnH * 2f - minGap, btnW, btnH)
        val pauseSettingsBtn = RectBounds(cardX + innerPad, pauseTop - btnH * 3f - minGap * 2f, btnW, btnH)
        val pauseMenuBtn = RectBounds(cardX + innerPad, pauseTop - btnH * 4f - minGap * 3f, btnW, btnH)

        val resultPrimaryBtn = RectBounds(cardX + innerPad, modalY + 96f + minGap, btnW, btnH)
        val resultMenuBtn = RectBounds(cardX + innerPad, modalY + 24f, btnW, btnH)

        // Confirmation card (safe default first)
        val confirmH = 260f
        val confirmY = (worldH - confirmH) * 0.5f
        val confirmCard = RectBounds(cardX, confirmY, cardW, confirmH)
        val confirmCancelBtn = RectBounds(cardX + innerPad, confirmY + 24f + btnH + minGap, btnW, btnH)
        val confirmAcceptBtn = RectBounds(cardX + innerPad, confirmY + 24f, btnW, btnH)

        // Full list card (Contracts, Garage, High Scores, Settings, About)
        val listCardH = (worldH - safe.top - safe.bottom - 24f).coerceIn(660f, 880f)
        val listCardY = (worldH - listCardH) * 0.5f
        val listCard = RectBounds(cardX, listCardY, cardW, listCardH)
        val listBackBtn = RectBounds(cardX + innerPad, listCardY + 18f, btnW, btnH)

        // Settings rows (2-column compact Option A cards so all controls fit cleanly on 960u & 1200u)
        val rowH = minTouch
        val rowGap = max(10f, minGap)
        val sStartY = listCardY + listCardH - 72f
        val sHalfW = (btnW - minGap) * 0.5f
        fun sRowFull(rowIdx: Int): RectBounds =
            RectBounds(cardX + innerPad, sStartY - (rowIdx + 1) * rowH - rowIdx * rowGap, btnW, rowH)
        fun sRowLeft(rowIdx: Int): RectBounds =
            RectBounds(cardX + innerPad, sStartY - (rowIdx + 1) * rowH - rowIdx * rowGap, sHalfW, rowH)
        fun sRowRight(rowIdx: Int): RectBounds =
            RectBounds(cardX + innerPad + sHalfW + minGap, sStartY - (rowIdx + 1) * rowH - rowIdx * rowGap, sHalfW, rowH)

        val settingsSoundRow = sRowLeft(0)
        val settingsMusicRow = sRowRight(0)
        val settingsHapticsRow = sRowLeft(1)
        val settingsMotionRow = sRowRight(1)
        val settingsAutoFireRow = sRowLeft(2)
        val settingsLeftHandRow = sRowRight(2)
        val settingsSensRow = sRowFull(3)
        val settingsDiffRow = sRowFull(4)
        val settingsAboutBtn = RectBounds(cardX + innerPad, listBackBtn.y + listBackBtn.h + rowGap, btnW, rowH)

        // About modal actions
        val aboutPrivacyBtn = RectBounds(cardX + innerPad, listCardY + listCardH * 0.42f, btnW, btnH)
        val aboutRateBtn = RectBounds(cardX + innerPad, aboutPrivacyBtn.y - btnH - minGap, btnW, btnH)
        val aboutCloseBtn = listBackBtn

        // High Scores reset button
        val highScoreResetBtn = RectBounds(cardX + innerPad, listBackBtn.y + listBackBtn.h + minGap, btnW, btnH)

        return PursuitLayoutSnapshot(
            worldW = worldW,
            worldH = worldH,
            safe = safe,
            touchFloorWorld = minTouch,
            hudBar = hudBar,
            pauseBtn = pauseBtn,
            steerDeck = steerDeck,
            gadgetABtn = gadgetABtn,
            gadgetBBtn = gadgetBBtn,
            fireBtn = fireBtn,
            rigSwapABtn = rigSwapABtn,
            rigSwapBBtn = rigSwapBBtn,
            titleCard = titleCard,
            titlePlayContractsBtn = titlePlayContractsBtn,
            titlePlayEndlessBtn = titlePlayEndlessBtn,
            titleGarageBtn = titleGarageBtn,
            titleHighScoresBtn = titleHighScoresBtn,
            titleSettingsBtn = titleSettingsBtn,
            modalCard = modalCard,
            pauseResumeBtn = pauseResumeBtn,
            pauseRestartBtn = pauseRestartBtn,
            pauseSettingsBtn = pauseSettingsBtn,
            pauseMenuBtn = pauseMenuBtn,
            resultPrimaryBtn = resultPrimaryBtn,
            resultMenuBtn = resultMenuBtn,
            confirmCard = confirmCard,
            confirmCancelBtn = confirmCancelBtn,
            confirmAcceptBtn = confirmAcceptBtn,
            listCard = listCard,
            listBackBtn = listBackBtn,
            settingsSoundRow = settingsSoundRow,
            settingsMusicRow = settingsMusicRow,
            settingsHapticsRow = settingsHapticsRow,
            settingsAutoFireRow = settingsAutoFireRow,
            settingsLeftHandRow = settingsLeftHandRow,
            settingsSensRow = settingsSensRow,
            settingsDiffRow = settingsDiffRow,
            settingsMotionRow = settingsMotionRow,
            settingsAboutBtn = settingsAboutBtn,
            aboutPrivacyBtn = aboutPrivacyBtn,
            aboutRateBtn = aboutRateBtn,
            aboutCloseBtn = aboutCloseBtn,
            highScoreResetBtn = highScoreResetBtn,
        )
    }
}
