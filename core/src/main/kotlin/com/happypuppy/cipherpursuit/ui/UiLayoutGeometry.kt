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

/**
 * Pure-Kotlin typography tokens calibrated for `arcade_ui.fnt` (`Inter` size 34, lineHeight 44)
 * on the 540x960 ExtendViewport (`eqSp ~= 34 * 0.80 * 0.762 * relScale = 20.73 * relScale` on Pixel 10).
 * Every token keeps `totalScale = FONT_SCALE_BASE * relScale <= 1.00f` for crisp downsampling.
 */
object PursuitTypography {
    const val FONT_SCALE_BASE = 0.80f
    const val MAX_TOTAL_SCALE = 1.00f
    const val ARCADE_FONT_LINE_HEIGHT = 44f
    const val ARCADE_FONT_CAP_HEIGHT = 25f
    const val ARCADE_FONT_DESCENT = 7f

    // Splash / Intro
    const val SPLASH_PRESENTER = 0.72f
    const val SPLASH_TITLE = 1.15f
    const val SPLASH_HINT = 0.66f

    // Title
    const val TITLE_HERO = 1.20f
    const val TITLE_STATS = 0.72f

    // Shared headers & buttons
    const val SCREEN_TITLE = 0.86f
    const val SETTINGS_TITLE = 0.92f
    const val MODAL_TITLE = 0.92f
    const val CONFIRM_TITLE = 0.84f
    const val BUTTON_PRIMARY = 0.82f
    const val BUTTON_SECONDARY_HALF = 0.78f

    // Settings
    const val SETTINGS_ROW_HALF = 0.70f
    const val SETTINGS_ROW_FULL = 0.76f
    const val SETTINGS_ABOUT = 0.80f

    // About
    const val ABOUT_TITLE = 0.96f
    const val ABOUT_VERSION = 0.72f
    const val ABOUT_TAGLINE = 0.72f
    const val ABOUT_TRUST = 0.70f
    const val ABOUT_STUDIO = 0.68f
    const val ABOUT_ACTION = 0.78f

    // Contracts / Garage / High Scores
    const val CONTRACTS_TAB = 0.64f
    const val CARD_ITEM_TITLE = 0.74f
    const val CARD_ITEM_SUB = 0.64f
    const val GARAGE_STATUS = 0.64f
    const val HIGH_SCORE_SUB = 0.68f
    const val HIGH_SCORE_EMPTY = 0.76f
    const val HIGH_SCORE_VALUE = 0.80f
    const val HIGH_SCORE_META = 0.64f

    // HUD & Result
    const val HUD_SCORE = 0.92f
    const val HUD_PAUSE = 0.84f
    const val HUD_SUB = 0.60f
    const val HUD_GADGET_A = 0.66f
    const val HUD_GADGET_B = 0.62f
    const val HUD_FIRE = 0.68f
    const val HUD_RIG_SWAP = 0.62f
    const val HUD_STEER_CAPTION = 0.56f
    const val HUD_BANNER = 0.72f
    const val HUD_BANNER_LONG = 0.64f
    const val RESULT_SCORE = 1.00f
    const val RESULT_BADGE = 0.76f
    const val RESULT_SUB = 0.62f

    fun totalScale(relScale: Float): Float = FONT_SCALE_BASE * relScale

    val ALL_REL_SCALES: Map<String, Float> = mapOf(
        "SPLASH_PRESENTER" to SPLASH_PRESENTER,
        "SPLASH_TITLE" to SPLASH_TITLE,
        "SPLASH_HINT" to SPLASH_HINT,
        "TITLE_HERO" to TITLE_HERO,
        "TITLE_STATS" to TITLE_STATS,
        "SCREEN_TITLE" to SCREEN_TITLE,
        "SETTINGS_TITLE" to SETTINGS_TITLE,
        "MODAL_TITLE" to MODAL_TITLE,
        "CONFIRM_TITLE" to CONFIRM_TITLE,
        "BUTTON_PRIMARY" to BUTTON_PRIMARY,
        "BUTTON_SECONDARY_HALF" to BUTTON_SECONDARY_HALF,
        "SETTINGS_ROW_HALF" to SETTINGS_ROW_HALF,
        "SETTINGS_ROW_FULL" to SETTINGS_ROW_FULL,
        "SETTINGS_ABOUT" to SETTINGS_ABOUT,
        "ABOUT_TITLE" to ABOUT_TITLE,
        "ABOUT_VERSION" to ABOUT_VERSION,
        "ABOUT_TAGLINE" to ABOUT_TAGLINE,
        "ABOUT_TRUST" to ABOUT_TRUST,
        "ABOUT_STUDIO" to ABOUT_STUDIO,
        "ABOUT_ACTION" to ABOUT_ACTION,
        "CONTRACTS_TAB" to CONTRACTS_TAB,
        "CARD_ITEM_TITLE" to CARD_ITEM_TITLE,
        "CARD_ITEM_SUB" to CARD_ITEM_SUB,
        "GARAGE_STATUS" to GARAGE_STATUS,
        "HIGH_SCORE_SUB" to HIGH_SCORE_SUB,
        "HIGH_SCORE_EMPTY" to HIGH_SCORE_EMPTY,
        "HIGH_SCORE_VALUE" to HIGH_SCORE_VALUE,
        "HIGH_SCORE_META" to HIGH_SCORE_META,
        "HUD_SCORE" to HUD_SCORE,
        "HUD_PAUSE" to HUD_PAUSE,
        "HUD_SUB" to HUD_SUB,
        "HUD_GADGET_A" to HUD_GADGET_A,
        "HUD_GADGET_B" to HUD_GADGET_B,
        "HUD_FIRE" to HUD_FIRE,
        "HUD_RIG_SWAP" to HUD_RIG_SWAP,
        "HUD_STEER_CAPTION" to HUD_STEER_CAPTION,
        "HUD_BANNER" to HUD_BANNER,
        "HUD_BANNER_LONG" to HUD_BANNER_LONG,
        "RESULT_SCORE" to RESULT_SCORE,
        "RESULT_BADGE" to RESULT_BADGE,
        "RESULT_SUB" to RESULT_SUB,
    )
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
    val settingsModalCloseX: RectBounds,
    val aboutPrivacyBtn: RectBounds,
    val aboutRateBtn: RectBounds,
    val aboutCloseBtn: RectBounds,
    val aboutModalCloseX: RectBounds,
    val highScoreResetBtn: RectBounds,
    val titleBadgeScrim: RectBounds,
    val titleHeroY: Float,
    val titleStatsY: Float,
    val biomeTabRects: List<RectBounds>,
    val contractCardRects: List<RectBounds>,
    val garageChassisRects: List<RectBounds>,
    val garageSlotARect: RectBounds,
    val garageSlotBRect: RectBounds,
    val aboutLogoRect: RectBounds,
    val aboutTitleY: Float,
    val aboutVersionY: Float,
    val aboutTaglineY: Float,
    val aboutTrustPill: RectBounds,
    val aboutStudioY: Float,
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
        val titleScrimH = 96f
        val titleBadgeScrim = RectBounds(cardX, titleCardY + titleCardH + 186f, cardW, titleScrimH)
        val titleHeroY = titleBadgeScrim.y + titleBadgeScrim.h - 28f
        val titleStatsY = titleBadgeScrim.y + 24f

        // Pause / Game Over / Level Complete modal card
        val modalH = max(448f, btnH * 4f + minGap * 3f + 124f)
        val modalY = (worldH - modalH) * 0.5f
        val modalCard = RectBounds(cardX, modalY, cardW, modalH)
        val pauseTop = modalY + modalH - 96f
        val pauseResumeBtn = RectBounds(cardX + innerPad, pauseTop - btnH, btnW, btnH)
        val pauseRestartBtn = RectBounds(cardX + innerPad, pauseTop - btnH * 2f - minGap, btnW, btnH)
        val pauseSettingsBtn = RectBounds(cardX + innerPad, pauseTop - btnH * 3f - minGap * 2f, btnW, btnH)
        val pauseMenuBtn = RectBounds(cardX + innerPad, pauseTop - btnH * 4f - minGap * 3f, btnW, btnH)

        val resultPrimaryBtn = RectBounds(cardX + innerPad, modalY + 24f + btnH + minGap, btnW, btnH)
        val resultMenuBtn = RectBounds(cardX + innerPad, modalY + 24f, btnW, btnH)

        // Confirmation card (safe default first)
        val confirmH = max(264f, btnH * 2f + minGap + 108f)
        val confirmY = (worldH - confirmH) * 0.5f
        val confirmCard = RectBounds(cardX, confirmY, cardW, confirmH)
        val confirmCancelBtn = RectBounds(cardX + innerPad, confirmY + 24f + btnH + minGap, btnW, btnH)
        val confirmAcceptBtn = RectBounds(cardX + innerPad, confirmY + 24f, btnW, btnH)

        // Full list card (Contracts, Garage, High Scores, Settings, About)
        val safeBottom = safe.bottom + 12f
        val safeTop = worldH - safe.top - 12f
        val availH = (safeTop - safeBottom).coerceAtLeast(1f)
        val listCardH = availH.coerceIn(minOf(660f, availH), 880f)
        val listCardY = safeBottom + (availH - listCardH) * 0.5f
        val listCard = RectBounds(cardX, listCardY, cardW, listCardH)
        val listBackBtn = RectBounds(cardX + innerPad, listCardY + 18f, btnW, btnH)

        // Contracts sub-layout (4 biome tabs + 3 mission cards inside listCard)
        val tabPad = 14f
        val tabGap = 8f
        val tabInnerW = listCard.w - tabPad * 2f
        val tabW = (tabInnerW - tabGap * 3f) / 4f
        val tabH = minTouch
        val tabY = listCardY + listCardH - 76f - tabH
        val biomeTabRects = List(4) { i ->
            RectBounds(listCard.x + tabPad + i * (tabW + tabGap), tabY, tabW, tabH)
        }
        val cPad = 16f
        val cGap = 10f
        val cInnerW = listCard.w - cPad * 2f
        val cAvailTop = tabY - cGap
        val cAvailBottom = listBackBtn.y + listBackBtn.h + 18f
        val cAvailH = (cAvailTop - cAvailBottom).coerceAtLeast(minTouch * 3f + cGap * 2f)
        val cH = ((cAvailH - cGap * 2f) / 3f).coerceIn(minTouch, 140f)
        val contractCardRects = List(3) { i ->
            val cy = cAvailTop - (i + 1) * cH - i * cGap
            RectBounds(listCard.x + cPad, cy, cInnerW, cH)
        }

        // Garage sub-layout (3 chassis cards + 2 gadget slot buttons inside listCard)
        val gPad = 16f
        val gGap = 10f
        val gInnerW = listCard.w - gPad * 2f
        val slotW = (gInnerW - gGap) * 0.5f
        val slotY = listBackBtn.y + listBackBtn.h + 14f
        val garageSlotARect = RectBounds(listCard.x + gPad, slotY, slotW, minTouch)
        val garageSlotBRect = RectBounds(listCard.x + gPad + slotW + gGap, slotY, slotW, minTouch)
        val gTop = listCardY + listCardH - 76f
        val gAvailH = (gTop - (slotY + minTouch + 14f)).coerceAtLeast(minTouch * 3f + gGap * 2f)
        val gChassisH = ((gAvailH - gGap * 2f) / 3f).coerceIn(max(minTouch, 96f), 116f)
        val garageChassisRects = List(3) { i ->
            val cy = gTop - (i + 1) * gChassisH - i * gGap
            RectBounds(listCard.x + gPad, cy, gInnerW, gChassisH)
        }

        // Settings rows (2-column compact Option A cards so all controls fit cleanly on 960u & 1200u)
        val rowH = minTouch
        val rowGap = max(10f, minGap)
        val sStartY = listCardY + listCardH - 90f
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
        val modalCloseXSize = minTouch
        val settingsModalCloseX = RectBounds(
            listCard.x + listCard.w - 8f - modalCloseXSize,
            listCard.y + listCard.h - 8f - modalCloseXSize,
            modalCloseXSize,
            modalCloseXSize,
        )
        val aboutModalCloseX = settingsModalCloseX

        // About modal layout (optically balanced stack with zero overlap across 660u..880u card heights)
        val aboutLogoH = 88f
        val aboutLogoW = aboutLogoH * 1.5015f
        val aboutTopPad = ((listCardH - 620f) * 0.22f).coerceIn(24f, 64f)
        val aboutLogoY = listCardY + listCardH - aboutTopPad - aboutLogoH
        val aboutLogoRect = RectBounds(centerX - aboutLogoW * 0.5f, aboutLogoY, aboutLogoW, aboutLogoH)
        val aboutTitleY = aboutLogoY - 34f
        val aboutVersionY = aboutTitleY - 38f
        val aboutTaglineY = aboutVersionY - 36f
        val trustPillW = listCard.w - 28f
        val trustPillH = 40f
        val aboutTrustPill = RectBounds(centerX - trustPillW * 0.5f, aboutTaglineY - 22f - trustPillH, trustPillW, trustPillH)

        val aboutCloseBtn = listBackBtn
        val aboutStudioY = aboutCloseBtn.y + aboutCloseBtn.h + 26f
        val aboutMidBottom = aboutStudioY + 24f
        val aboutMidTop = aboutTrustPill.y - 24f
        val aboutPairH = btnH * 2f + minGap
        val aboutPairBottom = aboutMidBottom + ((aboutMidTop - aboutMidBottom - aboutPairH) * 0.5f).coerceAtLeast(0f)
        val aboutRateBtn = RectBounds(cardX + innerPad, aboutPairBottom, btnW, btnH)
        val aboutPrivacyBtn = RectBounds(cardX + innerPad, aboutRateBtn.y + btnH + minGap, btnW, btnH)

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
            settingsModalCloseX = settingsModalCloseX,
            aboutPrivacyBtn = aboutPrivacyBtn,
            aboutRateBtn = aboutRateBtn,
            aboutCloseBtn = aboutCloseBtn,
            aboutModalCloseX = aboutModalCloseX,
            highScoreResetBtn = highScoreResetBtn,
            titleBadgeScrim = titleBadgeScrim,
            titleHeroY = titleHeroY,
            titleStatsY = titleStatsY,
            biomeTabRects = biomeTabRects,
            contractCardRects = contractCardRects,
            garageChassisRects = garageChassisRects,
            garageSlotARect = garageSlotARect,
            garageSlotBRect = garageSlotBRect,
            aboutLogoRect = aboutLogoRect,
            aboutTitleY = aboutTitleY,
            aboutVersionY = aboutVersionY,
            aboutTaglineY = aboutTaglineY,
            aboutTrustPill = aboutTrustPill,
            aboutStudioY = aboutStudioY,
        )
    }
}
