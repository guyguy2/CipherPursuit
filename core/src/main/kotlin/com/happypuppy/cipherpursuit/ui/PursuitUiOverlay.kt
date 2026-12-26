package com.happypuppy.cipherpursuit.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.happypuppy.cipherpursuit.platform.PlatformBridge
import com.happypuppy.cipherpursuit.render.PursuitSprites
import com.happypuppy.cipherpursuit.sim.Biome
import com.happypuppy.cipherpursuit.sim.ChassisSpec
import com.happypuppy.cipherpursuit.sim.ContractCatalog
import com.happypuppy.cipherpursuit.sim.GadgetType
import com.happypuppy.cipherpursuit.sim.GameMode
import com.happypuppy.cipherpursuit.sim.GamePhase
import com.happypuppy.cipherpursuit.sim.PursuitEngine
import com.happypuppy.cipherpursuit.sim.PursuitSettingsSnapshot
import com.happypuppy.cipherpursuit.sim.VehicleMode
import com.happypuppy.cipherpursuit.sim.WeaponsRigPhase
import kotlin.math.max

sealed interface UiAction {
    data object PlayEndless : UiAction
    data class PlayContract(val contractId: Int) : UiAction
    data object OpenContracts : UiAction
    data object OpenGarage : UiAction
    data object OpenHighScores : UiAction
    data object OpenSettings : UiAction
    data object OpenAbout : UiAction
    data object Back : UiAction
    data object PauseGame : UiAction
    data object ResumeGame : UiAction
    data object RequestRestart : UiAction
    data object RequestMainMenu : UiAction
    data object RequestResetScores : UiAction
    data object ConfirmAccept : UiAction
    data object ConfirmCancel : UiAction
    data object NextSector : UiAction
    data object RetryRun : UiAction
    data class SelectBiomeTab(val biome: Biome) : UiAction
    data class SelectChassis(val chassisId: Int) : UiAction
    data object CycleSlotAGadget : UiAction
    data object CycleSlotBGadget : UiAction
    data object RigSwapSlotA : UiAction
    data object RigSwapSlotB : UiAction
    data object ToggleSound : UiAction
    data object ToggleMusic : UiAction
    data object ToggleHaptics : UiAction
    data object ToggleReducedMotion : UiAction
    data object ToggleAutoFire : UiAction
    data object ToggleLeftHanded : UiAction
    data object CycleSensitivity : UiAction
    data object CycleDifficulty : UiAction
    data object OpenPrivacyPolicy : UiAction
    data object RateApp : UiAction
}

class PursuitUiOverlay(
    private val sprites: PursuitSprites,
    private val fontScaleBase: Float,
    private val bridge: PlatformBridge,
) {
    private val layoutGlyph = GlyphLayout()
    private val titleBadgeScrim = Color(0.03f, 0.05f, 0.11f, 0.62f)
    private val introColorScratch = Color()
    private val garageSelectedBg = Color(0.11f, 0.22f, 0.32f, 1f)
    private val togglePillOnBg = Color(0.10f, 0.22f, 0.28f, 1f)
    private val steerDeckBg = Color(0.067f, 0.094f, 0.173f, 0.34f)
    private val steerDeckBorder = Color(0.169f, 0.227f, 0.361f, 0.55f)
    private val fireBtnBg = Color(0.18f, 0.08f, 0.14f, 0.88f)
    private val steerCaptionColor = Color(0.58f, 0.64f, 0.72f, 0.55f)
    private val gadgetReadyBg = Color(0.08f, 0.14f, 0.24f, 0.90f)
    private val gadgetCooldownBg = Color(0.08f, 0.10f, 0.16f, 0.72f)
    private val gadgetCooldownScrim = Color(0.02f, 0.04f, 0.09f, 0.56f)

    // Cached HUD formatted strings (dirty-checked on primitive keys to avoid per-frame allocations)
    private var cachedScore: Int = Int.MIN_VALUE
    private var cachedScoreText: String = "0"
    private var cachedSubIsContract: Boolean = false
    private var cachedSubCombo: Int = Int.MIN_VALUE
    private var cachedSubMetric: Int = Int.MIN_VALUE
    private var cachedSubText: String = "x1  |  THREAT 1"

    var selectedContractBiome: Biome = Biome.METRO_EXPRESSWAY
        private set

    fun setContractBiome(biome: Biome) {
        selectedContractBiome = biome
    }

    fun handleTouchDown(
        wx: Float,
        wy: Float,
        route: ScreenRoute,
        confirm: ConfirmKind,
        engine: PursuitEngine,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
    ): UiAction? {
        if (confirm != ConfirmKind.NONE) {
            if (layout.confirmCancelBtn.contains(wx, wy)) return UiAction.ConfirmCancel
            if (layout.confirmAcceptBtn.contains(wx, wy)) return UiAction.ConfirmAccept
            return null // Modal scrim consumes all taps
        }

        return when (route) {
            ScreenRoute.INTRO -> null
            ScreenRoute.TITLE -> when {
                layout.titlePlayContractsBtn.contains(wx, wy) -> UiAction.OpenContracts
                layout.titlePlayEndlessBtn.contains(wx, wy) -> UiAction.PlayEndless
                layout.titleGarageBtn.contains(wx, wy) -> UiAction.OpenGarage
                layout.titleHighScoresBtn.contains(wx, wy) -> UiAction.OpenHighScores
                layout.titleSettingsBtn.contains(wx, wy) -> UiAction.OpenSettings
                else -> null
            }
            ScreenRoute.CONTRACT_SELECT -> {
                if (layout.listBackBtn.contains(wx, wy)) return UiAction.Back
                for (i in 0 until 4) {
                    if (layout.biomeTabRects[i].contains(wx, wy)) {
                        return UiAction.SelectBiomeTab(Biome.entries[i])
                    }
                }
                val biomeContracts = ContractCatalog.forBiome(selectedContractBiome)
                for (i in biomeContracts.indices) {
                    if (i < 3 && layout.contractCardRects[i].contains(wx, wy)) {
                        return UiAction.PlayContract(biomeContracts[i].id)
                    }
                }
                null
            }
            ScreenRoute.GARAGE -> {
                if (layout.listBackBtn.contains(wx, wy)) return UiAction.Back
                for (i in 0 until 3) {
                    if (layout.garageChassisRects[i].contains(wx, wy)) return UiAction.SelectChassis(i)
                }
                if (layout.garageSlotARect.contains(wx, wy)) return UiAction.CycleSlotAGadget
                if (layout.garageSlotBRect.contains(wx, wy)) return UiAction.CycleSlotBGadget
                null
            }
            ScreenRoute.HIGH_SCORES -> when {
                layout.listBackBtn.contains(wx, wy) -> UiAction.Back
                settings.highScores.isNotEmpty() && layout.highScoreResetBtn.contains(wx, wy) -> UiAction.RequestResetScores
                else -> null
            }
            ScreenRoute.SETTINGS -> when {
                layout.listBackBtn.contains(wx, wy) || layout.settingsModalCloseX.contains(wx, wy) -> UiAction.Back
                layout.settingsSoundRow.contains(wx, wy) -> UiAction.ToggleSound
                layout.settingsMusicRow.contains(wx, wy) -> UiAction.ToggleMusic
                layout.settingsHapticsRow.contains(wx, wy) -> UiAction.ToggleHaptics
                layout.settingsMotionRow.contains(wx, wy) -> UiAction.ToggleReducedMotion
                layout.settingsAutoFireRow.contains(wx, wy) -> UiAction.ToggleAutoFire
                layout.settingsLeftHandRow.contains(wx, wy) -> UiAction.ToggleLeftHanded
                layout.settingsSensRow.contains(wx, wy) -> UiAction.CycleSensitivity
                layout.settingsDiffRow.contains(wx, wy) -> UiAction.CycleDifficulty
                layout.settingsAboutBtn.contains(wx, wy) -> UiAction.OpenAbout
                else -> null
            }
            ScreenRoute.ABOUT -> when {
                layout.aboutPrivacyBtn.contains(wx, wy) -> UiAction.OpenPrivacyPolicy
                layout.aboutRateBtn.contains(wx, wy) -> UiAction.RateApp
                layout.aboutCloseBtn.contains(wx, wy) || layout.aboutModalCloseX.contains(wx, wy) -> UiAction.Back
                else -> null
            }
            ScreenRoute.IN_GAME -> when (engine.phase) {
                GamePhase.PLAYING -> when {
                    layout.pauseBtn.contains(wx, wy) -> UiAction.PauseGame
                    engine.weaponsRig.phase == WeaponsRigPhase.DOCKING && layout.rigSwapABtn.contains(wx, wy) ->
                        UiAction.RigSwapSlotA
                    engine.weaponsRig.phase == WeaponsRigPhase.DOCKING && layout.rigSwapBBtn.contains(wx, wy) ->
                        UiAction.RigSwapSlotB
                    else -> null
                }
                GamePhase.PAUSED -> when {
                    layout.pauseResumeBtn.contains(wx, wy) -> UiAction.ResumeGame
                    layout.pauseRestartBtn.contains(wx, wy) -> UiAction.RequestRestart
                    layout.pauseSettingsBtn.contains(wx, wy) -> UiAction.OpenSettings
                    layout.pauseMenuBtn.contains(wx, wy) -> UiAction.RequestMainMenu
                    else -> null
                }
                GamePhase.LEVEL_COMPLETE -> when {
                    layout.resultPrimaryBtn.contains(wx, wy) -> {
                        val cid = engine.activeContract?.id ?: 1
                        if (cid < 12) UiAction.NextSector else UiAction.RetryRun
                    }
                    layout.resultMenuBtn.contains(wx, wy) -> UiAction.Back
                    else -> null
                }
                GamePhase.GAME_OVER -> when {
                    layout.resultPrimaryBtn.contains(wx, wy) -> UiAction.RetryRun
                    layout.resultMenuBtn.contains(wx, wy) -> UiAction.Back
                    else -> null
                }
                GamePhase.READY -> null
            }
        }
    }

    fun renderIntro(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        splash: StartupSplashController,
        worldW: Float,
        worldH: Float,
    ) {
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.setColor(
            GameUiPalette.BG_CANVAS.r,
            GameUiPalette.BG_CANVAS.g,
            GameUiPalette.BG_CANVAS.b,
            splash.backdropAlpha,
        )
        shapes.rect(0f, 0f, worldW, worldH)
        shapes.end()

        val ca = splash.contentAlpha
        if (ca > 0.01f) {
            val tex = sprites.happyPuppyLogo
            val aspect = tex.width.toFloat() / tex.height.coerceAtLeast(1).toFloat()
            val logoH = 128f * splash.contentScale
            val logoW = logoH * aspect
            val cx = worldW * 0.5f
            val cy = worldH * 0.56f

            batch.begin()
            batch.setColor(1f, 1f, 1f, ca)
            batch.draw(tex, cx - logoW * 0.5f, cy - logoH * 0.5f, logoW, logoH)
            batch.setColor(1f, 1f, 1f, 1f)

            introColorScratch.set(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, ca)
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "HAPPY PUPPY APPS PRESENTS",
                cx, cy - logoH * 0.5f - 30f, fontScaleBase * PursuitTypography.SPLASH_PRESENTER,
                introColorScratch,
            )
            introColorScratch.set(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, ca)
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "CIPHER PURSUIT",
                cx, cy - logoH * 0.5f - 74f, fontScaleBase * PursuitTypography.SPLASH_TITLE,
                introColorScratch,
            )
            introColorScratch.set(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, ca * 0.85f)
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "TAP TO SKIP",
                cx, worldH * 0.14f, fontScaleBase * PursuitTypography.SPLASH_HINT,
                introColorScratch,
            )
            batch.end()

            // Subtle progress bar
            val barW = 200f
            val barX = cx - barW * 0.5f
            val barY = worldH * 0.18f
            GameUiPrimitives.enableAlphaBlend()
            shapes.begin(ShapeRenderer.ShapeType.Filled)
            shapes.setColor(GameUiPalette.SURFACE_ELEVATED.r, GameUiPalette.SURFACE_ELEVATED.g, GameUiPalette.SURFACE_ELEVATED.b, ca)
            shapes.rect(barX, barY, barW, 6f)
            shapes.setColor(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, ca)
            shapes.rect(barX, barY, barW * splash.progress, 6f)
            shapes.end()
        }
    }

    fun renderOverlay(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        route: ScreenRoute,
        confirm: ConfirmKind,
        engine: PursuitEngine,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
        throttleNorm: Float,
        isNewBest: Boolean,
    ) {
        when (route) {
            ScreenRoute.INTRO -> Unit
            ScreenRoute.TITLE -> renderTitle(batch, shapes, font, settings, layout)
            ScreenRoute.CONTRACT_SELECT -> renderContracts(batch, shapes, font, settings, layout)
            ScreenRoute.GARAGE -> renderGarage(batch, shapes, font, settings, layout)
            ScreenRoute.HIGH_SCORES -> renderHighScores(batch, shapes, font, settings, layout)
            ScreenRoute.SETTINGS -> renderSettings(batch, shapes, font, settings, layout)
            ScreenRoute.ABOUT -> renderAbout(batch, shapes, font, layout)
            ScreenRoute.IN_GAME -> renderInGameUi(batch, shapes, font, engine, settings, layout, throttleNorm, isNewBest)
        }
        if (confirm != ConfirmKind.NONE) {
            renderConfirmModal(batch, shapes, font, confirm, layout)
        }
    }

    private fun renderCoverBackdrop(batch: SpriteBatch, worldW: Float, worldH: Float, dim: Float = 1f) {
        val tex = sprites.bgTitleHighway
        val scale = max(worldW / tex.width.toFloat(), worldH / tex.height.toFloat())
        val drawW = tex.width * scale
        val drawH = tex.height * scale
        batch.begin()
        batch.setColor(dim, dim, dim, 1f)
        batch.draw(tex, (worldW - drawW) * 0.5f, (worldH - drawH) * 0.5f, drawW, drawH)
        batch.setColor(1f, 1f, 1f, 1f)
        batch.end()
    }

    private fun renderTitle(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
    ) {
        renderCoverBackdrop(batch, layout.worldW, layout.worldH)

        val cx = layout.worldW * 0.5f
        val topAreaY = layout.titleCard.y + layout.titleCard.h + 76f
        val scrim = layout.titleBadgeScrim

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        // Subtle dark pill behind title badge so BEST / STARS read cleanly over neon horizon
        GameUiPrimitives.drawRoundedRectFilled(shapes, scrim.x, scrim.y, scrim.w, scrim.h, 18f, titleBadgeScrim)
        GameUiPrimitives.drawCard(shapes, layout.titleCard, GameUiPalette.BORDER_SUBTLE, GameUiPalette.SURFACE_CARD)
        GameUiPrimitives.drawButton(shapes, layout.titlePlayContractsBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.titlePlayEndlessBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.titleGarageBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val garageTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.titleGarageBtn, "GARAGE & LOADOUT", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawWrenchIcon(shapes, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.78f)
        }
        GameUiPrimitives.drawButton(shapes, layout.titleHighScoresBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.titleSettingsBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val hsTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.titleHighScoresBtn, "SCORES", PursuitTypography.BUTTON_SECONDARY_HALF, iconR = 9f, gap = 7f) { icx, icy ->
            UiIcons.drawTrophyIcon(shapes, icx, icy, GameUiPalette.ACCENT_WARN, GameUiPalette.SURFACE_ELEVATED, 0.72f)
        }
        val setTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.titleSettingsBtn, "SETTINGS", PursuitTypography.BUTTON_SECONDARY_HALF, iconR = 9f, gap = 7f) { icx, icy ->
            UiIcons.drawSettingsGearIcon(shapes, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.72f)
        }
        shapes.end()

        batch.begin()
        val pTex = sprites.playerTexture(ChassisSpec.fromId(settings.selectedChassisId), hydrofoil = false)
        val pScale = 112f / pTex.height.toFloat()
        batch.draw(pTex, cx - pTex.width * pScale * 0.5f, topAreaY - 26f, pTex.width * pScale, 112f)

        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "CIPHER PURSUIT",
            cx, layout.titleHeroY, fontScaleBase * PursuitTypography.TITLE_HERO, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "BEST ${settings.highScore}  |  STARS ${settings.totalStars}/36",
            cx, layout.titleStatsY, fontScaleBase * PursuitTypography.TITLE_STATS, GameUiPalette.ACCENT_PRIMARY,
        )

        drawButtonLabel(batch, font, layout.titlePlayContractsBtn, "CONTRACTS", GameUiPalette.DARK_INK)
        drawButtonLabel(batch, font, layout.titlePlayEndlessBtn, "ENDLESS PURSUIT", GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "GARAGE & LOADOUT", garageTextCx, layout.titleGarageBtn.y + layout.titleGarageBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "SCORES", hsTextCx, layout.titleHighScoresBtn.y + layout.titleHighScoresBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_SECONDARY_HALF, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "SETTINGS", setTextCx, layout.titleSettingsBtn.y + layout.titleSettingsBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_SECONDARY_HALF, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderContracts(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
    ) {
        renderCoverBackdrop(batch, layout.worldW, layout.worldH, 0.55f)
        val card = layout.listCard
        val cx = card.x + card.w * 0.5f
        val biomeContracts = ContractCatalog.forBiome(selectedContractBiome)

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_CARD)
        for (i in 0 until 4) {
            val active = Biome.entries[i] == selectedContractBiome
            GameUiPrimitives.drawButton(
                shapes,
                layout.biomeTabRects[i],
                if (active) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.SURFACE_ELEVATED,
                if (active) null else GameUiPalette.BORDER_SUBTLE,
                radius = 10f,
            )
        }
        for (i in biomeContracts.indices) {
            if (i < 3) {
                val spec = biomeContracts[i]
                val r = layout.contractCardRects[i]
                val stars = settings.contractStars.getOrElse(spec.id - 1) { 0 }
                GameUiPrimitives.drawButton(
                    shapes,
                    r,
                    GameUiPalette.SURFACE_ELEVATED,
                    GameUiPalette.BORDER_SUBTLE,
                    radius = 12f,
                )
                val starY = r.y + r.h * 0.68f
                val starStep = 20f
                val rightX = r.x + r.w - 22f
                for (s in 0 until 3) {
                    UiIcons.drawStarIcon(
                        shapes,
                        rightX - (2 - s) * starStep,
                        starY,
                        if (s < stars) GameUiPalette.ACCENT_WARN else GameUiPalette.BORDER_SUBTLE,
                        0.68f,
                    )
                }
            }
        }
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val backTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.listBackBtn, "BACK", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawBackArrowIcon(shapes, icx, icy, GameUiPalette.TEXT_PRIMARY, 0.78f)
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "CONTRACT MISSIONS (${settings.totalStars}/36)",
            cx, card.y + card.h - 38f, fontScaleBase * PursuitTypography.SCREEN_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        for (i in 0 until 4) {
            val active = Biome.entries[i] == selectedContractBiome
            drawButtonLabel(
                batch, font, layout.biomeTabRects[i], BIOME_TAB_NAMES[i],
                if (active) GameUiPalette.DARK_INK else GameUiPalette.TEXT_PRIMARY,
                PursuitTypography.CONTRACTS_TAB,
            )
        }
        for (i in biomeContracts.indices) {
            if (i >= 3) break
            val spec = biomeContracts[i]
            val r = layout.contractCardRects[i]
            GameUiPrimitives.drawLeftText(
                batch, font, layoutGlyph,
                "${spec.code}  ${spec.title}",
                r.x + 14f, r.y + r.h * 0.68f, fontScaleBase * PursuitTypography.CARD_ITEM_TITLE, GameUiPalette.TEXT_PRIMARY,
            )
            GameUiPrimitives.drawLeftText(
                batch, font, layoutGlyph,
                "2-Star Target: ${spec.scoreTargetFor2Stars}" + (if (spec.bossKind != null) " | BOSS" else ""),
                r.x + 14f, r.y + r.h * 0.30f, fontScaleBase * PursuitTypography.CARD_ITEM_SUB, GameUiPalette.TEXT_SECONDARY,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "BACK", backTextCx, layout.listBackBtn.y + layout.listBackBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderGarage(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
    ) {
        renderCoverBackdrop(batch, layout.worldW, layout.worldH, 0.55f)
        val card = layout.listCard
        val cx = card.x + card.w * 0.5f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_CARD)
        for (i in 0 until 3) {
            val spec = ChassisSpec.entries[i]
            val selected = settings.selectedChassisId == spec.id
            GameUiPrimitives.drawButton(
                shapes,
                layout.garageChassisRects[i],
                if (selected) garageSelectedBg else GameUiPalette.SURFACE_ELEVATED,
                if (selected) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
            )
        }
        val slotALabel = SLOT_A_LABELS[settings.slotAGadget.ordinal]
        val slotBLabel = SLOT_B_LABELS[settings.slotBGadget.ordinal]
        GameUiPrimitives.drawButton(shapes, layout.garageSlotARect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
        val slotATextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.garageSlotARect, slotALabel, PursuitTypography.BUTTON_SECONDARY_HALF, iconR = 11f, gap = 8f) { icx, icy ->
            UiIcons.drawGadgetIcon(shapes, settings.slotAGadget, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.90f)
        }
        GameUiPrimitives.drawButton(shapes, layout.garageSlotBRect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_WARN)
        val slotBTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.garageSlotBRect, slotBLabel, PursuitTypography.BUTTON_SECONDARY_HALF, iconR = 11f, gap = 8f) { icx, icy ->
            UiIcons.drawGadgetIcon(shapes, settings.slotBGadget, icx, icy, GameUiPalette.ACCENT_WARN, GameUiPalette.SURFACE_ELEVATED, 0.90f)
        }
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val garageBackTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.listBackBtn, "BACK", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawBackArrowIcon(shapes, icx, icy, GameUiPalette.TEXT_PRIMARY, 0.78f)
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "GARAGE & LOADOUT",
            cx, card.y + card.h - 38f, fontScaleBase * PursuitTypography.SCREEN_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        for (i in 0 until 3) {
            val spec = ChassisSpec.entries[i]
            val r = layout.garageChassisRects[i]
            val unlocked = settings.isChassisUnlocked(spec)
            val selected = settings.selectedChassisId == spec.id
            val tex = sprites.playerTexture(spec, hydrofoil = false)
            val sH = (r.h - 18f).coerceAtMost(76f)
            val sW = sH * (tex.width.toFloat() / tex.height.toFloat())
            batch.setColor(1f, 1f, 1f, if (unlocked) 1f else 0.45f)
            batch.draw(tex, r.x + 14f, r.y + (r.h - sH) * 0.5f, sW, sH)
            batch.setColor(1f, 1f, 1f, 1f)

            val tx = r.x + sW + 24f
            GameUiPrimitives.drawLeftText(
                batch, font, layoutGlyph, spec.displayName,
                tx, r.y + r.h * 0.68f, fontScaleBase * PursuitTypography.CARD_ITEM_TITLE, GameUiPalette.TEXT_PRIMARY,
            )
            val status = when {
                selected -> "EQUIPPED | ${spec.maxArmor} ARMOR"
                unlocked -> "EQUIP | ${spec.roleLabel}"
                else -> "LOCKED: ${spec.unlockStars} STARS (${settings.totalStars}/${spec.unlockStars})"
            }
            GameUiPrimitives.drawLeftText(
                batch, font, layoutGlyph, status, tx, r.y + r.h * 0.30f, fontScaleBase * PursuitTypography.GARAGE_STATUS,
                if (selected) GameUiPalette.ACCENT_PRIMARY else if (unlocked) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_WARN,
            )
        }
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, slotALabel, slotATextCx, layout.garageSlotARect.y + layout.garageSlotARect.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_SECONDARY_HALF, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, slotBLabel, slotBTextCx, layout.garageSlotBRect.y + layout.garageSlotBRect.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_SECONDARY_HALF, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "BACK", garageBackTextCx, layout.listBackBtn.y + layout.listBackBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderHighScores(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
    ) {
        renderCoverBackdrop(batch, layout.worldW, layout.worldH, 0.55f)
        val card = layout.listCard
        val cx = card.x + card.w * 0.5f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_CARD)
        if (settings.highScores.isNotEmpty()) {
            GameUiPrimitives.drawButton(shapes, layout.highScoreResetBtn, GameUiPalette.ACCENT_DANGER)
        }
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val hsBackTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.listBackBtn, "BACK", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawBackArrowIcon(shapes, icx, icy, GameUiPalette.TEXT_PRIMARY, 0.78f)
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "HIGH SCORES (ENDLESS)",
            cx, card.y + card.h - 42f, fontScaleBase * PursuitTypography.SCREEN_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "TOTAL CONTRACT STARS: ${settings.totalStars} / 36",
            cx, card.y + card.h - 86f, fontScaleBase * PursuitTypography.HIGH_SCORE_SUB, GameUiPalette.ACCENT_WARN,
        )

        if (settings.highScores.isEmpty()) {
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "NO RUNS RECORDED YET",
                cx, card.y + card.h * 0.54f, fontScaleBase * PursuitTypography.HIGH_SCORE_EMPTY, GameUiPalette.TEXT_SECONDARY,
            )
        } else {
            val startY = card.y + card.h - 150f
            for (i in settings.highScores.indices) {
                val e = settings.highScores[i]
                val rowY = startY - i * 64f
                GameUiPrimitives.drawLeftText(
                    batch, font, layoutGlyph, "#${i + 1}  ${e.score}",
                    card.x + 24f, rowY, fontScaleBase * PursuitTypography.HIGH_SCORE_VALUE, GameUiPalette.TEXT_PRIMARY,
                )
                GameUiPrimitives.drawRightText(
                    batch, font, layoutGlyph, "${e.chassis.displayName} | ${e.biome.displayName.substringBefore(' ')}",
                    card.x + card.w - 24f, rowY, fontScaleBase * PursuitTypography.HIGH_SCORE_META, GameUiPalette.TEXT_SECONDARY,
                )
            }
            drawButtonLabel(batch, font, layout.highScoreResetBtn, "RESET SCORES", GameUiPalette.DARK_INK)
        }
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "BACK", hsBackTextCx, layout.listBackBtn.y + layout.listBackBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderSettings(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
    ) {
        renderCoverBackdrop(batch, layout.worldW, layout.worldH, 0.45f)
        val card = layout.listCard
        val cx = card.x + card.w * 0.5f

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.BORDER_SUBTLE, GameUiPalette.SURFACE_CARD)
        GameUiPrimitives.drawButton(shapes, layout.settingsModalCloseX, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE, radius = 10f)
        UiIcons.drawCloseIcon(
            shapes,
            layout.settingsModalCloseX.x + layout.settingsModalCloseX.w * 0.5f,
            layout.settingsModalCloseX.y + layout.settingsModalCloseX.h * 0.5f,
            GameUiPalette.TEXT_PRIMARY,
            0.9f,
        )

        drawTogglePill(shapes, layout.settingsSoundRow, settings.soundEnabled)
        drawTogglePill(shapes, layout.settingsMusicRow, settings.musicEnabled)
        drawTogglePill(shapes, layout.settingsHapticsRow, settings.hapticsEnabled)
        drawTogglePill(shapes, layout.settingsMotionRow, settings.reducedMotion)
        drawTogglePill(shapes, layout.settingsAutoFireRow, settings.autoFire)
        drawTogglePill(shapes, layout.settingsLeftHandRow, settings.leftHandedHud)

        val onCol = GameUiPalette.ACCENT_PRIMARY
        val offCol = GameUiPalette.TEXT_SECONDARY
        val pillBgOn = togglePillOnBg
        val pillBgOff = GameUiPalette.SURFACE_ELEVATED

        val sfxCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsSoundRow, "SFX", PursuitTypography.SETTINGS_ROW_HALF, iconR = 8f, gap = 7f) { icx, icy ->
            UiIcons.drawSpeakerIcon(shapes, icx, icy, if (settings.soundEnabled) onCol else offCol, !settings.soundEnabled, 0.78f)
        }
        val musCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsMusicRow, "MUSIC", PursuitTypography.SETTINGS_ROW_HALF, iconR = 8f, gap = 7f) { icx, icy ->
            UiIcons.drawMusicIcon(shapes, icx, icy, if (settings.musicEnabled) onCol else offCol, !settings.musicEnabled, 0.78f)
        }
        val hapCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsHapticsRow, "HAPTIC", PursuitTypography.SETTINGS_ROW_HALF, iconR = 8f, gap = 7f) { icx, icy ->
            UiIcons.drawHapticsIcon(shapes, icx, icy, if (settings.hapticsEnabled) onCol else offCol, if (settings.hapticsEnabled) pillBgOn else pillBgOff, !settings.hapticsEnabled, 0.78f)
        }
        val motCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsMotionRow, "RED.MOT", PursuitTypography.SETTINGS_ROW_HALF, iconR = 8f, gap = 7f) { icx, icy ->
            UiIcons.drawMotionIcon(shapes, icx, icy, if (settings.reducedMotion) onCol else offCol, settings.reducedMotion, 0.78f)
        }
        val afCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsAutoFireRow, "AUTO-FIRE", PursuitTypography.SETTINGS_ROW_HALF, iconR = 8f, gap = 6f) { icx, icy ->
            UiIcons.drawReticleIcon(shapes, icx, icy, if (settings.autoFire) onCol else offCol, if (settings.autoFire) pillBgOn else pillBgOff, !settings.autoFire, 0.76f)
        }
        val lhCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsLeftHandRow, "LEFT HUD", PursuitTypography.SETTINGS_ROW_HALF, iconR = 8f, gap = 6f) { icx, icy ->
            UiIcons.drawSwapArrowsIcon(shapes, icx, icy, if (settings.leftHandedHud) onCol else offCol, !settings.leftHandedHud, 0.76f)
        }

        // Right-edge status dot on each toggle pill (filled cyan ON, hollow ring OFF)
        drawToggleDot(shapes, layout.settingsSoundRow, settings.soundEnabled)
        drawToggleDot(shapes, layout.settingsMusicRow, settings.musicEnabled)
        drawToggleDot(shapes, layout.settingsHapticsRow, settings.hapticsEnabled)
        drawToggleDot(shapes, layout.settingsMotionRow, settings.reducedMotion)
        drawToggleDot(shapes, layout.settingsAutoFireRow, settings.autoFire)
        drawToggleDot(shapes, layout.settingsLeftHandRow, settings.leftHandedHud)

        val sensLabel = "STEER SENSITIVITY: ${((settings.steerSensitivity * 10f).toInt() / 10f)}x"
        val diffLabel = "DIFFICULTY: ${settings.difficulty.label.uppercase()}"
        GameUiPrimitives.drawButton(shapes, layout.settingsSensRow, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val sensTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsSensRow, sensLabel, PursuitTypography.SETTINGS_ROW_FULL, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawSteeringWheelIcon(shapes, icx, icy, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.78f)
        }
        GameUiPrimitives.drawButton(shapes, layout.settingsDiffRow, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val diffTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsDiffRow, diffLabel, PursuitTypography.SETTINGS_ROW_FULL, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawDifficultyBarsIcon(shapes, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.BORDER_SUBTLE, settings.difficulty.ordinal + 1, 0.80f)
        }
        GameUiPrimitives.drawButton(shapes, layout.settingsAboutBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
        val aboutBtnTextCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.settingsAboutBtn, "ABOUT & PRIVACY", PursuitTypography.SETTINGS_ABOUT, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawInfoIcon(shapes, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.78f)
        }
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "SETTINGS",
            cx, layout.settingsModalCloseX.y + layout.settingsModalCloseX.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_TITLE, GameUiPalette.TEXT_PRIMARY,
        )

        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "SFX", sfxCx, layout.settingsSoundRow.y + layout.settingsSoundRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_HALF, if (settings.soundEnabled) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "MUSIC", musCx, layout.settingsMusicRow.y + layout.settingsMusicRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_HALF, if (settings.musicEnabled) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "HAPTIC", hapCx, layout.settingsHapticsRow.y + layout.settingsHapticsRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_HALF, if (settings.hapticsEnabled) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "RED.MOT", motCx, layout.settingsMotionRow.y + layout.settingsMotionRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_HALF, if (settings.reducedMotion) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "AUTO-FIRE", afCx, layout.settingsAutoFireRow.y + layout.settingsAutoFireRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_HALF, if (settings.autoFire) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "LEFT HUD", lhCx, layout.settingsLeftHandRow.y + layout.settingsLeftHandRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_HALF, if (settings.leftHandedHud) GameUiPalette.TEXT_PRIMARY else GameUiPalette.TEXT_SECONDARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, sensLabel, sensTextCx, layout.settingsSensRow.y + layout.settingsSensRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_FULL, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, diffLabel, diffTextCx, layout.settingsDiffRow.y + layout.settingsDiffRow.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ROW_FULL, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "ABOUT & PRIVACY", aboutBtnTextCx, layout.settingsAboutBtn.y + layout.settingsAboutBtn.h * 0.5f, fontScaleBase * PursuitTypography.SETTINGS_ABOUT, GameUiPalette.ACCENT_PRIMARY)
        drawButtonLabel(batch, font, layout.listBackBtn, "DONE", GameUiPalette.DARK_INK)
        batch.end()
    }

    private fun renderAbout(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        layout: PursuitLayoutSnapshot,
    ) {
        renderCoverBackdrop(batch, layout.worldW, layout.worldH, 0.45f)
        val card = layout.listCard
        val cx = card.x + card.w * 0.5f
        val trustPill = layout.aboutTrustPill

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_CARD)
        GameUiPrimitives.drawButton(shapes, layout.aboutModalCloseX, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE, radius = 10f)
        UiIcons.drawCloseIcon(
            shapes,
            layout.aboutModalCloseX.x + layout.aboutModalCloseX.w * 0.5f,
            layout.aboutModalCloseX.y + layout.aboutModalCloseX.h * 0.5f,
            GameUiPalette.TEXT_PRIMARY,
            0.9f,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes, trustPill.x, trustPill.y, trustPill.w, trustPill.h, trustPill.h * 0.5f, GameUiPalette.SURFACE_ELEVATED,
        )
        GameUiPrimitives.drawButton(shapes, layout.aboutPrivacyBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.aboutRateBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.aboutCloseBtn, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        val tex = sprites.happyPuppyLogo
        val logoH = layout.aboutLogoRect.h
        val logoW = logoH * (tex.width.toFloat() / tex.height.coerceAtLeast(1).toFloat())

        batch.begin()
        batch.draw(tex, cx - logoW * 0.5f, layout.aboutLogoRect.y, logoW, logoH)
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "CIPHER PURSUIT",
            cx, layout.aboutTitleY, fontScaleBase * PursuitTypography.ABOUT_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "v${bridge.appVersionName} (${bridge.appVersionCode})",
            cx, layout.aboutVersionY, fontScaleBase * PursuitTypography.ABOUT_VERSION, GameUiPalette.ACCENT_PRIMARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "16-bit offline spy pursuit",
            cx, layout.aboutTaglineY, fontScaleBase * PursuitTypography.ABOUT_TAGLINE, GameUiPalette.TEXT_SECONDARY,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "Offline - Ad-free - No data collected",
            cx, trustPill.y + trustPill.h * 0.5f, fontScaleBase * PursuitTypography.ABOUT_TRUST, GameUiPalette.ACCENT_SUCCESS,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "Happy Puppy Apps",
            cx, layout.aboutStudioY, fontScaleBase * PursuitTypography.ABOUT_STUDIO, GameUiPalette.TEXT_SECONDARY,
        )

        drawButtonLabel(batch, font, layout.aboutPrivacyBtn, "PRIVACY POLICY", GameUiPalette.TEXT_PRIMARY, PursuitTypography.ABOUT_ACTION)
        drawButtonLabel(batch, font, layout.aboutRateBtn, "RATE ON ${bridge.storeDisplayName.uppercase()}", GameUiPalette.ACCENT_PRIMARY, PursuitTypography.ABOUT_ACTION)
        drawButtonLabel(batch, font, layout.aboutCloseBtn, "CLOSE", GameUiPalette.DARK_INK)
        batch.end()
    }

    private fun renderInGameUi(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        engine: PursuitEngine,
        settings: PursuitSettingsSnapshot,
        layout: PursuitLayoutSnapshot,
        throttleNorm: Float,
        isNewBest: Boolean,
    ) {
        // 1. Top Safe HUD Bar
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        GameUiPrimitives.drawCard(shapes, layout.hudBar, GameUiPalette.BORDER_SUBTLE, GameUiPalette.SURFACE_HUD, radius = 12f)
        GameUiPrimitives.drawButton(shapes, layout.pauseBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE, radius = 10f)
        UiIcons.drawPauseIcon(
            shapes,
            layout.pauseBtn.x + layout.pauseBtn.w * 0.5f,
            layout.pauseBtn.y + layout.pauseBtn.h * 0.5f,
            GameUiPalette.TEXT_PRIMARY,
            1.0f,
        )

        // Armor pips
        val pipW = 20f
        val pipH = 14f
        val pipStartX = layout.hudBar.x + 14f
        val pipY = layout.hudBar.y + layout.hudBar.h * 0.60f
        for (i in 0 until engine.player.maxArmor) {
            shapes.color = when {
                i >= engine.player.armor -> GameUiPalette.SURFACE_ELEVATED
                engine.player.armor == 1 -> GameUiPalette.ACCENT_DANGER
                else -> GameUiPalette.ACCENT_PRIMARY
            }
            shapes.rect(pipStartX + i * (pipW + 5f), pipY, pipW, pipH)
        }

        // Boss health bar if active
        val activeBoss = engine.director.enemies.firstOrNull { it.active && it.kind.isBoss }
        if (activeBoss != null) {
            val bw = 240f
            val bx = layout.worldW * 0.5f - bw * 0.5f
            val by = layout.hudBar.y - 22f
            shapes.color = GameUiPalette.SURFACE_HUD
            shapes.rect(bx, by, bw, 10f)
            shapes.color = GameUiPalette.ACCENT_DANGER
            shapes.rect(bx, by, bw * (activeBoss.hp.toFloat() / activeBoss.maxHp.toFloat()).coerceIn(0f, 1f), 10f)
        }

        var rigSwapATextCx = 0f
        var rigSwapBTextCx = 0f
        val rigSwapALabel = SLOT_A_LABELS[engine.slotAGadget.ordinal]
        val rigSwapBLabel = SLOT_B_LABELS[engine.slotBGadget.ordinal]

        // Steering deck & Gadget Buttons (only when PLAYING)
        if (engine.phase == GamePhase.PLAYING) {
            GameUiPrimitives.drawButton(shapes, layout.steerDeck, steerDeckBg, steerDeckBorder, radius = 14f)
            // Vertical throttle bar indicator on steerDeck edge
            val barX = if (settings.leftHandedHud) layout.steerDeck.x + layout.steerDeck.w - 14f else layout.steerDeck.x + 8f
            val barH = layout.steerDeck.h - 28f
            val barY = layout.steerDeck.y + 14f
            shapes.color = GameUiPalette.SURFACE_ELEVATED
            shapes.rect(barX, barY, 6f, barH)
            val markerY = barY + barH * ((throttleNorm + 1f) * 0.5f).coerceIn(0.08f, 0.92f)
            shapes.color = GameUiPalette.ACCENT_PRIMARY
            shapes.rect(barX - 3f, markerY - 6f, 12f, 12f)

            drawGadgetButton(
                shapes,
                layout.gadgetABtn,
                engine.slotAGadget,
                engine.slotAAmmo,
                engine.slotACooldown,
                engine.slotAGadget.cooldownFor(engine.chassis),
                GameUiPalette.ACCENT_PRIMARY,
                iconScale = 1.28f,
            )
            drawGadgetButton(
                shapes,
                layout.gadgetBBtn,
                engine.slotBGadget,
                engine.slotBAmmo,
                engine.slotBCooldown,
                engine.slotBGadget.cooldownFor(engine.chassis),
                GameUiPalette.ACCENT_WARN,
                iconScale = 1.16f,
            )
            if (!settings.autoFire) {
                GameUiPrimitives.drawButton(shapes, layout.fireBtn, fireBtnBg, GameUiPalette.ACCENT_DANGER, radius = 14f)
                UiIcons.drawReticleIcon(
                    shapes,
                    layout.fireBtn.x + layout.fireBtn.w * 0.5f,
                    layout.fireBtn.y + layout.fireBtn.h * 0.5f,
                    GameUiPalette.ACCENT_DANGER,
                    fireBtnBg,
                    muted = false,
                    scale = 1.55f,
                )
            }

            if (engine.weaponsRig.phase == WeaponsRigPhase.DOCKING) {
                GameUiPrimitives.drawButton(shapes, layout.rigSwapABtn, GameUiPalette.SURFACE_CARD, GameUiPalette.ACCENT_PRIMARY)
                rigSwapATextCx = drawCenteredDualIconAndComputeTextCx(
                    shapes, font, layout.rigSwapABtn, rigSwapALabel, PursuitTypography.HUD_RIG_SWAP,
                    icon1R = 8f, icon2R = 10f, gap = 6f,
                    drawIcon1 = { icx, icy -> UiIcons.drawSwapArrowsIcon(shapes, icx, icy, GameUiPalette.ACCENT_PRIMARY, muted = false, scale = 0.72f) },
                    drawIcon2 = { icx, icy -> UiIcons.drawGadgetIcon(shapes, engine.slotAGadget, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_CARD, scale = 0.82f) },
                )
                GameUiPrimitives.drawButton(shapes, layout.rigSwapBBtn, GameUiPalette.SURFACE_CARD, GameUiPalette.ACCENT_WARN)
                rigSwapBTextCx = drawCenteredDualIconAndComputeTextCx(
                    shapes, font, layout.rigSwapBBtn, rigSwapBLabel, PursuitTypography.HUD_RIG_SWAP,
                    icon1R = 8f, icon2R = 10f, gap = 6f,
                    drawIcon1 = { icx, icy -> UiIcons.drawSwapArrowsIcon(shapes, icx, icy, GameUiPalette.ACCENT_WARN, muted = false, scale = 0.72f) },
                    drawIcon2 = { icx, icy -> UiIcons.drawGadgetIcon(shapes, engine.slotBGadget, icx, icy, GameUiPalette.ACCENT_WARN, GameUiPalette.SURFACE_CARD, scale = 0.82f) },
                )
            } else if (engine.roadTrack.isForkGantryAhead(engine.worldDist)) {
                val bannerY = layout.hudBar.y - 48f
                val forkHalfW = measureTextWidth(font, "FORK AHEAD", PursuitTypography.HUD_BANNER) * 0.5f
                UiIcons.drawLeftChevronIcon(shapes, layout.worldW * 0.5f - forkHalfW - 18f, bannerY, GameUiPalette.ACCENT_WARN, 1.0f)
                UiIcons.drawRightChevronIcon(shapes, layout.worldW * 0.5f + forkHalfW + 18f, bannerY, GameUiPalette.ACCENT_WARN, 1.0f)
            }
        }
        shapes.end()

        // HUD Text pass
        batch.begin()
        val modeLabel = if (engine.player.mode == VehicleMode.HYDROFOIL) "HYDROFOIL" else engine.player.gear.label
        GameUiPrimitives.drawLeftText(
            batch, font, layoutGlyph, modeLabel,
            pipStartX, layout.hudBar.y + layout.hudBar.h * 0.28f,
            fontScaleBase * PursuitTypography.HUD_SUB, GameUiPalette.TEXT_SECONDARY,
        )

        val hudCenterX = layout.hudBar.x + layout.hudBar.w * 0.5f
        if (engine.score != cachedScore) {
            cachedScore = engine.score
            cachedScoreText = engine.score.toString()
        }
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, cachedScoreText,
            hudCenterX, layout.hudBar.y + layout.hudBar.h * 0.68f,
            fontScaleBase * PursuitTypography.HUD_SCORE, GameUiPalette.TEXT_PRIMARY,
        )

        if (engine.noPointsTimer > 0f) {
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "NO POINTS!",
                hudCenterX, layout.hudBar.y + layout.hudBar.h * 0.25f,
                fontScaleBase * PursuitTypography.HUD_SUB, GameUiPalette.ACCENT_WARN,
            )
        } else {
            val isContract = engine.gameMode == GameMode.CONTRACT && engine.activeContract != null
            val metric = if (isContract) {
                ((engine.worldDist / engine.activeContract!!.targetDistance) * 100f).toInt().coerceIn(0, 100)
            } else {
                engine.threatLevel
            }
            if (isContract != cachedSubIsContract || engine.comboMultiplier != cachedSubCombo || metric != cachedSubMetric) {
                cachedSubIsContract = isContract
                cachedSubCombo = engine.comboMultiplier
                cachedSubMetric = metric
                cachedSubText = if (isContract) {
                    "x${engine.comboMultiplier}  |  $metric%"
                } else {
                    "x${engine.comboMultiplier}  |  THREAT $metric"
                }
            }
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, cachedSubText, hudCenterX,
                layout.hudBar.y + layout.hudBar.h * 0.25f, fontScaleBase * PursuitTypography.HUD_SUB,
                if (engine.comboMultiplier > 1) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY,
            )
        }

        if (engine.phase == GamePhase.PLAYING) {
            drawGadgetAmmoBadgeText(batch, font, layout.gadgetABtn, engine.slotAAmmo, engine.slotACooldown)
            drawGadgetAmmoBadgeText(batch, font, layout.gadgetBBtn, engine.slotBAmmo, engine.slotBCooldown)
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "DRAG STEER / THROTTLE",
                layout.steerDeck.x + layout.steerDeck.w * 0.5f,
                layout.steerDeck.y + 24f,
                fontScaleBase * PursuitTypography.HUD_STEER_CAPTION,
                steerCaptionColor,
            )

            // Transient alerts
            val bannerY = layout.hudBar.y - 48f
            when {
                engine.weaponsRig.phase == WeaponsRigPhase.DOCKING -> {
                    GameUiPrimitives.drawCenteredText(
                        batch, font, layoutGlyph, "BAY DOCKED - ARMOR & AMMO RESTORED",
                        layout.worldW * 0.5f, layout.rigSwapABtn.y + 92f,
                        fontScaleBase * PursuitTypography.HUD_BANNER_LONG, GameUiPalette.ACCENT_SUCCESS,
                    )
                    GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, rigSwapALabel, rigSwapATextCx, layout.rigSwapABtn.y + layout.rigSwapABtn.h * 0.5f, fontScaleBase * PursuitTypography.HUD_RIG_SWAP, GameUiPalette.ACCENT_PRIMARY)
                    GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, rigSwapBLabel, rigSwapBTextCx, layout.rigSwapBBtn.y + layout.rigSwapBBtn.h * 0.5f, fontScaleBase * PursuitTypography.HUD_RIG_SWAP, GameUiPalette.ACCENT_WARN)
                }
                engine.roadTrack.isForkGantryAhead(engine.worldDist) ->
                    GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "FORK AHEAD", layout.worldW * 0.5f, bannerY, fontScaleBase * PursuitTypography.HUD_BANNER, GameUiPalette.ACCENT_WARN)
                engine.currentRoadSample.isIceZone || engine.roadTrack.isIceAhead(engine.worldDist) ->
                    GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "ICE AHEAD - EASE THROTTLE", layout.worldW * 0.5f, bannerY, fontScaleBase * PursuitTypography.HUD_BANNER_LONG, GameUiPalette.ACCENT_PRIMARY)
                engine.player.boathouseMorphTimer > 0f ->
                    GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "BOATHOUSE MORPH", layout.worldW * 0.5f, bannerY, fontScaleBase * PursuitTypography.HUD_BANNER, GameUiPalette.ACCENT_PRIMARY)
            }
        }
        batch.end()

        // Modal overlays for PAUSED / LEVEL_COMPLETE / GAME_OVER
        if (engine.phase == GamePhase.PAUSED) {
            renderPauseModal(batch, shapes, font, layout)
        } else if (engine.phase == GamePhase.LEVEL_COMPLETE || engine.phase == GamePhase.GAME_OVER) {
            renderResultModal(batch, shapes, font, engine, layout, isNewBest)
        }
    }

    private fun renderPauseModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        layout: PursuitLayoutSnapshot,
    ) {
        val card = layout.modalCard
        val cx = card.x + card.w * 0.5f
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(0f, 0f, layout.worldW, layout.worldH)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_CARD)
        GameUiPrimitives.drawButton(shapes, layout.pauseResumeBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.pauseRestartBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.pauseSettingsBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.pauseMenuBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_DANGER)
        val pRestartCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.pauseRestartBtn, "RESTART SECTOR", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawRestartIcon(shapes, icx, icy, GameUiPalette.ACCENT_WARN, 0.78f)
        }
        val pSettingsCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.pauseSettingsBtn, "SETTINGS", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawSettingsGearIcon(shapes, icx, icy, GameUiPalette.ACCENT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.78f)
        }
        val pMenuCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.pauseMenuBtn, "MAIN MENU", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawHomeIcon(shapes, icx, icy, GameUiPalette.ACCENT_DANGER, GameUiPalette.SURFACE_ELEVATED, 0.78f)
        }
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "MISSION PAUSED",
            cx, card.y + card.h - 48f, fontScaleBase * PursuitTypography.MODAL_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        drawButtonLabel(batch, font, layout.pauseResumeBtn, "RESUME", GameUiPalette.DARK_INK)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "RESTART SECTOR", pRestartCx, layout.pauseRestartBtn.y + layout.pauseRestartBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "SETTINGS", pSettingsCx, layout.pauseSettingsBtn.y + layout.pauseSettingsBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "MAIN MENU", pMenuCx, layout.pauseMenuBtn.y + layout.pauseMenuBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.ACCENT_DANGER)
        batch.end()
    }

    private fun renderResultModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        engine: PursuitEngine,
        layout: PursuitLayoutSnapshot,
        isNewBest: Boolean,
    ) {
        val card = layout.modalCard
        val cx = card.x + card.w * 0.5f
        val victory = engine.phase == GamePhase.LEVEL_COMPLETE
        val borderColor = if (victory) GameUiPalette.ACCENT_SUCCESS else GameUiPalette.ACCENT_DANGER

        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(0f, 0f, layout.worldW, layout.worldH)
        GameUiPrimitives.drawCard(shapes, card, borderColor, GameUiPalette.SURFACE_CARD)
        GameUiPrimitives.drawButton(shapes, layout.resultPrimaryBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.resultMenuBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        val rMenuCx = drawCenteredIconAndComputeTextCx(shapes, font, layout.resultMenuBtn, "MAIN MENU", PursuitTypography.BUTTON_PRIMARY, iconR = 9f, gap = 8f) { icx, icy ->
            UiIcons.drawHomeIcon(shapes, icx, icy, GameUiPalette.TEXT_PRIMARY, GameUiPalette.SURFACE_ELEVATED, 0.78f)
        }
        shapes.end()

        batch.begin()
        val heading = if (victory) "SECTOR CLEARED" else "INTERCEPTOR DOWN"
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, heading,
            cx, card.y + card.h - 48f, fontScaleBase * PursuitTypography.MODAL_TITLE, borderColor,
        )
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "SCORE: ${engine.score}",
            cx, card.y + card.h - 104f, fontScaleBase * PursuitTypography.RESULT_SCORE, GameUiPalette.TEXT_PRIMARY,
        )
        if (isNewBest) {
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "NEW BEST!",
                cx, card.y + card.h - 148f, fontScaleBase * PursuitTypography.RESULT_BADGE, GameUiPalette.ACCENT_SUCCESS,
            )
        } else if (victory) {
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "STARS EARNED: ${engine.starsEarned} / 3",
                cx, card.y + card.h - 148f, fontScaleBase * PursuitTypography.RESULT_BADGE, GameUiPalette.ACCENT_WARN,
            )
        }
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "TAKEDOWNS: ${engine.enemiesDestroyedCount}  |  CIV PENALTIES: ${engine.civilianPenaltiesCount}",
            cx, card.y + card.h - 194f, fontScaleBase * PursuitTypography.RESULT_SUB, GameUiPalette.TEXT_SECONDARY,
        )

        val primaryLabel = when {
            victory && (engine.activeContract?.id ?: 12) < 12 -> "NEXT SECTOR"
            victory -> "REPLAY SECTOR"
            else -> "PLAY AGAIN"
        }
        drawButtonLabel(batch, font, layout.resultPrimaryBtn, primaryLabel, GameUiPalette.DARK_INK)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "MAIN MENU", rMenuCx, layout.resultMenuBtn.y + layout.resultMenuBtn.h * 0.5f, fontScaleBase * PursuitTypography.BUTTON_PRIMARY, GameUiPalette.TEXT_PRIMARY)
        batch.end()
    }

    private fun renderConfirmModal(
        batch: SpriteBatch,
        shapes: ShapeRenderer,
        font: BitmapFont,
        kind: ConfirmKind,
        layout: PursuitLayoutSnapshot,
    ) {
        val card = layout.confirmCard
        val cx = card.x + card.w * 0.5f
        GameUiPrimitives.enableAlphaBlend()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = GameUiPalette.SCRIM_MODAL
        shapes.rect(0f, 0f, layout.worldW, layout.worldH)
        GameUiPrimitives.drawCard(shapes, card, GameUiPalette.ACCENT_WARN, GameUiPalette.SURFACE_CARD)
        // Safe default on top
        GameUiPrimitives.drawButton(shapes, layout.confirmCancelBtn, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.confirmAcceptBtn, GameUiPalette.ACCENT_DANGER)
        shapes.end()

        val title = when (kind) {
            ConfirmKind.RESET_SCORES -> "RESET HIGH SCORES?"
            ConfirmKind.RESTART_RUN -> "RESTART SECTOR?"
            ConfirmKind.ABORT_TO_MENU -> "QUIT TO MAIN MENU?"
            ConfirmKind.NONE -> ""
        }
        val safeLabel = if (kind == ConfirmKind.RESET_SCORES) "CANCEL" else "STAY IN MISSION"
        val dangerLabel = when (kind) {
            ConfirmKind.RESET_SCORES -> "ERASE SCORES"
            ConfirmKind.RESTART_RUN -> "RESTART"
            ConfirmKind.ABORT_TO_MENU -> "EXIT RUN"
            ConfirmKind.NONE -> ""
        }
        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, title,
            cx, card.y + card.h - 48f, fontScaleBase * PursuitTypography.CONFIRM_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        drawButtonLabel(batch, font, layout.confirmCancelBtn, safeLabel, GameUiPalette.DARK_INK)
        drawButtonLabel(batch, font, layout.confirmAcceptBtn, dangerLabel, GameUiPalette.DARK_INK)
        batch.end()
    }

    private fun drawToggleDot(shapes: ShapeRenderer, rect: RectBounds, enabled: Boolean) {
        val cx = rect.x + rect.w - 14f
        val cy = rect.y + rect.h * 0.5f
        if (enabled) {
            shapes.color = GameUiPalette.ACCENT_PRIMARY
            shapes.circle(cx, cy, 4.4f, 12)
        } else {
            shapes.color = GameUiPalette.BORDER_SUBTLE
            shapes.circle(cx, cy, 4.4f, 12)
            shapes.color = GameUiPalette.SURFACE_ELEVATED
            shapes.circle(cx, cy, 2.4f, 10)
        }
    }

    private fun measureTextWidth(font: BitmapFont, text: String, relScale: Float): Float {
        font.data.setScale(fontScaleBase * relScale)
        layoutGlyph.setText(font, text)
        return layoutGlyph.width
    }

    private inline fun drawCenteredIconAndComputeTextCx(
        shapes: ShapeRenderer,
        font: BitmapFont,
        rect: RectBounds,
        text: String,
        relScale: Float,
        iconR: Float,
        gap: Float,
        drawIcon: (Float, Float) -> Unit,
    ): Float {
        val textW = measureTextWidth(font, text, relScale)
        val totalW = iconR * 2f + gap + textW
        val iconCx = rect.x + (rect.w - totalW) * 0.5f + iconR
        val iconCy = rect.y + rect.h * 0.5f
        drawIcon(iconCx, iconCy)
        return iconCx + iconR + gap + textW * 0.5f
    }

    private inline fun drawCenteredDualIconAndComputeTextCx(
        shapes: ShapeRenderer,
        font: BitmapFont,
        rect: RectBounds,
        text: String,
        relScale: Float,
        icon1R: Float,
        icon2R: Float,
        gap: Float,
        drawIcon1: (Float, Float) -> Unit,
        drawIcon2: (Float, Float) -> Unit,
    ): Float {
        val textW = measureTextWidth(font, text, relScale)
        val totalW = icon1R * 2f + gap + icon2R * 2f + gap + textW
        val startX = rect.x + (rect.w - totalW) * 0.5f
        val cy = rect.y + rect.h * 0.5f
        drawIcon1(startX + icon1R, cy)
        drawIcon2(startX + icon1R * 2f + gap + icon2R, cy)
        return startX + icon1R * 2f + gap + icon2R * 2f + gap + textW * 0.5f
    }

    private fun drawTogglePill(shapes: ShapeRenderer, rect: RectBounds, enabled: Boolean) {
        GameUiPrimitives.drawButton(
            shapes,
            rect,
            if (enabled) togglePillOnBg else GameUiPalette.SURFACE_ELEVATED,
            if (enabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
        )
    }

    private fun drawGadgetButton(
        shapes: ShapeRenderer,
        rect: RectBounds,
        gadget: GadgetType,
        ammo: Int,
        cooldown: Float,
        maxCooldown: Float,
        accent: Color,
        iconScale: Float,
    ) {
        val ready = ammo > 0 && cooldown <= 0f
        val bg = if (ready) gadgetReadyBg else gadgetCooldownBg
        val border = if (ready) accent else GameUiPalette.BORDER_SUBTLE
        GameUiPrimitives.drawButton(shapes, rect, bg, border, radius = 14f)

        if (ammo > 0 && cooldown > 0f) {
            val frac = (cooldown / maxCooldown.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            val veilH = (rect.h - 6f) * frac
            if (veilH > 2f) {
                GameUiPrimitives.drawRoundedRectFilled(
                    shapes,
                    rect.x + 3f,
                    rect.y + 3f,
                    rect.w - 6f,
                    veilH,
                    11f,
                    gadgetCooldownScrim,
                )
            }
            val barTrackW = rect.w - 16f
            val barX = rect.x + 8f
            val barY = rect.y + rect.h - 9f
            shapes.color = GameUiPalette.BORDER_SUBTLE
            shapes.rect(barX, barY, barTrackW, 3.5f)
            shapes.color = accent
            shapes.rect(barX, barY, barTrackW * (1f - frac), 3.5f)
        }

        UiIcons.drawGadgetIcon(
            shapes,
            gadget,
            rect.x + rect.w * 0.5f,
            rect.y + rect.h * 0.58f,
            if (ready) accent else GameUiPalette.TEXT_SECONDARY,
            bg,
            iconScale,
        )

        val badgeW = if (ammo >= 10) GADGET_BADGE_W_WIDE else GADGET_BADGE_W_NARROW
        val badgeX = rect.x + rect.w - badgeW - GADGET_BADGE_INSET
        val badgeY = rect.y + GADGET_BADGE_INSET
        val badgeBorder = when {
            ammo <= 0 -> GameUiPalette.ACCENT_DANGER
            ready -> accent
            else -> GameUiPalette.BORDER_SUBTLE
        }
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            badgeX - 1.2f,
            badgeY - 1.2f,
            badgeW + 2.4f,
            GADGET_BADGE_H + 2.4f,
            7.2f,
            badgeBorder,
        )
        GameUiPrimitives.drawRoundedRectFilled(
            shapes,
            badgeX,
            badgeY,
            badgeW,
            GADGET_BADGE_H,
            6f,
            GameUiPalette.BG_CANVAS,
        )
    }

    private fun drawGadgetAmmoBadgeText(
        batch: SpriteBatch,
        font: BitmapFont,
        rect: RectBounds,
        ammo: Int,
        cooldown: Float,
    ) {
        val badgeW = if (ammo >= 10) GADGET_BADGE_W_WIDE else GADGET_BADGE_W_NARROW
        val badgeCx = rect.x + rect.w - GADGET_BADGE_INSET - badgeW * 0.5f
        val badgeCy = rect.y + GADGET_BADGE_INSET + GADGET_BADGE_H * 0.5f
        val color = when {
            ammo <= 0 -> GameUiPalette.ACCENT_DANGER
            cooldown <= 0f -> GameUiPalette.TEXT_PRIMARY
            else -> GameUiPalette.TEXT_SECONDARY
        }
        GameUiPrimitives.drawCenteredText(
            batch,
            font,
            layoutGlyph,
            AMMO_TEXT_CACHE[ammo.coerceIn(0, 99)],
            badgeCx,
            badgeCy,
            fontScaleBase * PursuitTypography.HUD_GADGET_B,
            color,
        )
    }

    private fun drawButtonLabel(
        batch: SpriteBatch,
        font: BitmapFont,
        rect: RectBounds,
        text: String,
        color: Color,
        relScale: Float = PursuitTypography.BUTTON_PRIMARY,
    ) {
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, text,
            rect.x + rect.w * 0.5f,
            rect.y + rect.h * 0.5f,
            fontScaleBase * relScale,
            color,
        )
    }

    private fun onOff(v: Boolean): String = if (v) "ON" else "OFF"

    companion object {
        private const val GADGET_BADGE_W_NARROW = 22f
        private const val GADGET_BADGE_W_WIDE = 32f
        private const val GADGET_BADGE_H = 22f
        private const val GADGET_BADGE_INSET = 5f
        private val BIOME_TAB_NAMES = arrayOf("METRO", "CANYON", "ALPINE", "COAST")
        private val AMMO_TEXT_CACHE = Array(100) { it.toString() }
        private val SLOT_A_LABELS = Array(GadgetType.entries.size) { "A: ${GadgetType.entries[it].shortLabel}" }
        private val SLOT_B_LABELS = Array(GadgetType.entries.size) { "B: ${GadgetType.entries[it].shortLabel}" }
    }
}
