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
                val biomeContracts = ContractCatalog.contracts.filter { it.biome == selectedContractBiome }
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
                layout.listBackBtn.contains(wx, wy) -> UiAction.Back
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
                layout.aboutCloseBtn.contains(wx, wy) -> UiAction.Back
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

            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "HAPPY PUPPY APPS PRESENTS",
                cx, cy - logoH * 0.5f - 30f, fontScaleBase * PursuitTypography.SPLASH_PRESENTER,
                Color(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, ca),
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "CIPHER PURSUIT",
                cx, cy - logoH * 0.5f - 74f, fontScaleBase * PursuitTypography.SPLASH_TITLE,
                Color(GameUiPalette.ACCENT_PRIMARY.r, GameUiPalette.ACCENT_PRIMARY.g, GameUiPalette.ACCENT_PRIMARY.b, ca),
            )
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "TAP TO SKIP",
                cx, worldH * 0.14f, fontScaleBase * PursuitTypography.SPLASH_HINT,
                Color(GameUiPalette.TEXT_SECONDARY.r, GameUiPalette.TEXT_SECONDARY.g, GameUiPalette.TEXT_SECONDARY.b, ca * 0.85f),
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
        GameUiPrimitives.drawButton(shapes, layout.titleHighScoresBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.titleSettingsBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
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
        drawButtonLabel(batch, font, layout.titleGarageBtn, "GARAGE & LOADOUT", GameUiPalette.TEXT_PRIMARY)
        drawButtonLabel(batch, font, layout.titleHighScoresBtn, "SCORES", GameUiPalette.TEXT_PRIMARY, PursuitTypography.BUTTON_SECONDARY_HALF)
        drawButtonLabel(batch, font, layout.titleSettingsBtn, "SETTINGS", GameUiPalette.TEXT_PRIMARY, PursuitTypography.BUTTON_SECONDARY_HALF)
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
        val biomeContracts = ContractCatalog.contracts.filter { it.biome == selectedContractBiome }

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
                GameUiPrimitives.drawButton(
                    shapes,
                    layout.contractCardRects[i],
                    GameUiPalette.SURFACE_ELEVATED,
                    GameUiPalette.BORDER_SUBTLE,
                    radius = 12f,
                )
            }
        }
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph,
            "CONTRACT MISSIONS (${settings.totalStars}/36)",
            cx, card.y + card.h - 38f, fontScaleBase * PursuitTypography.SCREEN_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        val tabNames = arrayOf("METRO", "CANYON", "ALPINE", "COAST")
        for (i in 0 until 4) {
            val active = Biome.entries[i] == selectedContractBiome
            drawButtonLabel(
                batch, font, layout.biomeTabRects[i], tabNames[i],
                if (active) GameUiPalette.DARK_INK else GameUiPalette.TEXT_PRIMARY,
                PursuitTypography.CONTRACTS_TAB,
            )
        }
        for (i in biomeContracts.indices) {
            if (i >= 3) break
            val spec = biomeContracts[i]
            val r = layout.contractCardRects[i]
            val stars = settings.contractStars.getOrElse(spec.id - 1) { 0 }
            GameUiPrimitives.drawLeftText(
                batch, font, layoutGlyph,
                "${spec.code}  ${spec.title}",
                r.x + 14f, r.y + r.h * 0.68f, fontScaleBase * PursuitTypography.CARD_ITEM_TITLE, GameUiPalette.TEXT_PRIMARY,
            )
            GameUiPrimitives.drawRightText(
                batch, font, layoutGlyph,
                "$stars/3 *",
                r.x + r.w - 14f, r.y + r.h * 0.68f, fontScaleBase * PursuitTypography.CARD_ITEM_TITLE,
                if (stars > 0) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY,
            )
            GameUiPrimitives.drawLeftText(
                batch, font, layoutGlyph,
                "2* Target: ${spec.scoreTargetFor2Stars}" + (if (spec.bossKind != null) " | BOSS" else ""),
                r.x + 14f, r.y + r.h * 0.30f, fontScaleBase * PursuitTypography.CARD_ITEM_SUB, GameUiPalette.TEXT_SECONDARY,
            )
        }
        drawButtonLabel(batch, font, layout.listBackBtn, "BACK", GameUiPalette.TEXT_PRIMARY)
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
                if (selected) Color(0.11f, 0.22f, 0.32f, 1f) else GameUiPalette.SURFACE_ELEVATED,
                if (selected) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
            )
        }
        GameUiPrimitives.drawButton(shapes, layout.garageSlotARect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.garageSlotBRect, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_WARN)
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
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
        drawButtonLabel(batch, font, layout.garageSlotARect, "A: ${settings.slotAGadget.shortLabel}", GameUiPalette.ACCENT_PRIMARY, PursuitTypography.BUTTON_SECONDARY_HALF)
        drawButtonLabel(batch, font, layout.garageSlotBRect, "B: ${settings.slotBGadget.shortLabel}", GameUiPalette.ACCENT_WARN, PursuitTypography.BUTTON_SECONDARY_HALF)
        drawButtonLabel(batch, font, layout.listBackBtn, "BACK", GameUiPalette.TEXT_PRIMARY)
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
        drawButtonLabel(batch, font, layout.listBackBtn, "BACK", GameUiPalette.TEXT_PRIMARY)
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

        drawTogglePill(shapes, layout.settingsSoundRow, settings.soundEnabled)
        drawTogglePill(shapes, layout.settingsMusicRow, settings.musicEnabled)
        drawTogglePill(shapes, layout.settingsHapticsRow, settings.hapticsEnabled)
        drawTogglePill(shapes, layout.settingsMotionRow, settings.reducedMotion)
        drawTogglePill(shapes, layout.settingsAutoFireRow, settings.autoFire)
        drawTogglePill(shapes, layout.settingsLeftHandRow, settings.leftHandedHud)
        GameUiPrimitives.drawButton(shapes, layout.settingsSensRow, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.settingsDiffRow, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.BORDER_SUBTLE)
        GameUiPrimitives.drawButton(shapes, layout.settingsAboutBtn, GameUiPalette.SURFACE_ELEVATED, GameUiPalette.ACCENT_PRIMARY)
        GameUiPrimitives.drawButton(shapes, layout.listBackBtn, GameUiPalette.ACCENT_PRIMARY)
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "SETTINGS",
            cx, card.y + card.h - 38f, fontScaleBase * PursuitTypography.SETTINGS_TITLE, GameUiPalette.TEXT_PRIMARY,
        )

        drawButtonLabel(batch, font, layout.settingsSoundRow, "SFX: ${onOff(settings.soundEnabled)}", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_HALF)
        drawButtonLabel(batch, font, layout.settingsMusicRow, "MUSIC: ${onOff(settings.musicEnabled)}", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_HALF)
        drawButtonLabel(batch, font, layout.settingsHapticsRow, "HAPTIC: ${onOff(settings.hapticsEnabled)}", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_HALF)
        drawButtonLabel(batch, font, layout.settingsMotionRow, "RED.MOT: ${onOff(settings.reducedMotion)}", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_HALF)
        drawButtonLabel(batch, font, layout.settingsAutoFireRow, "AUTO-FIRE: ${onOff(settings.autoFire)}", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_HALF)
        drawButtonLabel(batch, font, layout.settingsLeftHandRow, "LEFT HUD: ${onOff(settings.leftHandedHud)}", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_HALF)
        drawButtonLabel(batch, font, layout.settingsSensRow, "STEER SENSITIVITY: ${((settings.steerSensitivity * 10f).toInt() / 10f)}x", GameUiPalette.TEXT_PRIMARY, PursuitTypography.SETTINGS_ROW_FULL)
        drawButtonLabel(batch, font, layout.settingsDiffRow, "DIFFICULTY: ${settings.difficulty.label.uppercase()}", GameUiPalette.ACCENT_PRIMARY, PursuitTypography.SETTINGS_ROW_FULL)
        drawButtonLabel(batch, font, layout.settingsAboutBtn, "ABOUT & PRIVACY", GameUiPalette.ACCENT_PRIMARY, PursuitTypography.SETTINGS_ABOUT)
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

        // Steering deck & Gadget Buttons (only when PLAYING)
        if (engine.phase == GamePhase.PLAYING) {
            GameUiPrimitives.drawButton(shapes, layout.steerDeck, Color(0.067f, 0.094f, 0.173f, 0.34f), Color(0.169f, 0.227f, 0.361f, 0.55f), radius = 14f)
            // Vertical throttle bar indicator on steerDeck edge
            val barX = if (settings.leftHandedHud) layout.steerDeck.x + layout.steerDeck.w - 14f else layout.steerDeck.x + 8f
            val barH = layout.steerDeck.h - 28f
            val barY = layout.steerDeck.y + 14f
            shapes.color = GameUiPalette.SURFACE_ELEVATED
            shapes.rect(barX, barY, 6f, barH)
            val markerY = barY + barH * ((throttleNorm + 1f) * 0.5f).coerceIn(0.08f, 0.92f)
            shapes.color = GameUiPalette.ACCENT_PRIMARY
            shapes.rect(barX - 3f, markerY - 6f, 12f, 12f)

            drawGadgetButton(shapes, layout.gadgetABtn, engine.slotAAmmo, engine.slotACooldown, GameUiPalette.ACCENT_PRIMARY)
            drawGadgetButton(shapes, layout.gadgetBBtn, engine.slotBAmmo, engine.slotBCooldown, GameUiPalette.ACCENT_WARN)
            if (!settings.autoFire) {
                GameUiPrimitives.drawButton(shapes, layout.fireBtn, Color(0.18f, 0.08f, 0.14f, 0.88f), GameUiPalette.ACCENT_DANGER, radius = 14f)
            }

            if (engine.weaponsRig.phase == WeaponsRigPhase.DOCKING) {
                GameUiPrimitives.drawButton(shapes, layout.rigSwapABtn, GameUiPalette.SURFACE_CARD, GameUiPalette.ACCENT_PRIMARY)
                GameUiPrimitives.drawButton(shapes, layout.rigSwapBBtn, GameUiPalette.SURFACE_CARD, GameUiPalette.ACCENT_WARN)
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
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "${engine.score}",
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
            val subText = if (engine.gameMode == GameMode.CONTRACT && engine.activeContract != null) {
                val pct = ((engine.worldDist / engine.activeContract!!.targetDistance) * 100f).toInt().coerceIn(0, 100)
                "x${engine.comboMultiplier}  |  $pct%"
            } else {
                "x${engine.comboMultiplier}  |  THREAT ${engine.threatLevel}"
            }
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, subText, hudCenterX,
                layout.hudBar.y + layout.hudBar.h * 0.25f, fontScaleBase * PursuitTypography.HUD_SUB,
                if (engine.comboMultiplier > 1) GameUiPalette.ACCENT_WARN else GameUiPalette.TEXT_SECONDARY,
            )
        }

        drawButtonLabel(batch, font, layout.pauseBtn, "II", GameUiPalette.TEXT_PRIMARY, PursuitTypography.HUD_PAUSE)

        if (engine.phase == GamePhase.PLAYING) {
            drawStackedButtonLabel(
                batch, font, layout.gadgetABtn,
                engine.slotAGadget.shortLabel, "${engine.slotAAmmo}",
                GameUiPalette.TEXT_PRIMARY, PursuitTypography.HUD_GADGET_A,
            )
            drawStackedButtonLabel(
                batch, font, layout.gadgetBBtn,
                engine.slotBGadget.shortLabel, "${engine.slotBAmmo}",
                GameUiPalette.TEXT_PRIMARY, PursuitTypography.HUD_GADGET_B,
            )
            if (!settings.autoFire) {
                drawButtonLabel(batch, font, layout.fireBtn, "FIRE", GameUiPalette.ACCENT_DANGER, PursuitTypography.HUD_FIRE)
            }
            GameUiPrimitives.drawCenteredText(
                batch, font, layoutGlyph, "DRAG STEER / THROTTLE",
                layout.steerDeck.x + layout.steerDeck.w * 0.5f,
                layout.steerDeck.y + 24f,
                fontScaleBase * PursuitTypography.HUD_STEER_CAPTION,
                Color(0.58f, 0.64f, 0.72f, 0.55f),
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
                    drawButtonLabel(batch, font, layout.rigSwapABtn, "SWAP A: ${engine.slotAGadget.shortLabel}", GameUiPalette.ACCENT_PRIMARY, PursuitTypography.HUD_RIG_SWAP)
                    drawButtonLabel(batch, font, layout.rigSwapBBtn, "SWAP B: ${engine.slotBGadget.shortLabel}", GameUiPalette.ACCENT_WARN, PursuitTypography.HUD_RIG_SWAP)
                }
                engine.roadTrack.isForkGantryAhead(engine.worldDist) ->
                    GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, "<  FORK AHEAD  >", layout.worldW * 0.5f, bannerY, fontScaleBase * PursuitTypography.HUD_BANNER, GameUiPalette.ACCENT_WARN)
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
        shapes.end()

        batch.begin()
        GameUiPrimitives.drawCenteredText(
            batch, font, layoutGlyph, "MISSION PAUSED",
            cx, card.y + card.h - 48f, fontScaleBase * PursuitTypography.MODAL_TITLE, GameUiPalette.TEXT_PRIMARY,
        )
        drawButtonLabel(batch, font, layout.pauseResumeBtn, "RESUME", GameUiPalette.DARK_INK)
        drawButtonLabel(batch, font, layout.pauseRestartBtn, "RESTART SECTOR", GameUiPalette.TEXT_PRIMARY)
        drawButtonLabel(batch, font, layout.pauseSettingsBtn, "SETTINGS", GameUiPalette.TEXT_PRIMARY)
        drawButtonLabel(batch, font, layout.pauseMenuBtn, "MAIN MENU", GameUiPalette.ACCENT_DANGER)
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
        drawButtonLabel(batch, font, layout.resultMenuBtn, "MAIN MENU", GameUiPalette.TEXT_PRIMARY)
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

    private fun drawTogglePill(shapes: ShapeRenderer, rect: RectBounds, enabled: Boolean) {
        GameUiPrimitives.drawButton(
            shapes,
            rect,
            if (enabled) Color(0.10f, 0.22f, 0.28f, 1f) else GameUiPalette.SURFACE_ELEVATED,
            if (enabled) GameUiPalette.ACCENT_PRIMARY else GameUiPalette.BORDER_SUBTLE,
        )
    }

    private fun drawGadgetButton(
        shapes: ShapeRenderer,
        rect: RectBounds,
        ammo: Int,
        cooldown: Float,
        accent: Color,
    ) {
        val ready = ammo > 0 && cooldown <= 0f
        val bg = if (ready) Color(0.08f, 0.14f, 0.24f, 0.90f) else Color(0.08f, 0.10f, 0.16f, 0.72f)
        val border = if (ready) accent else GameUiPalette.BORDER_SUBTLE
        GameUiPrimitives.drawButton(shapes, rect, bg, border, radius = 14f)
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

    private fun drawStackedButtonLabel(
        batch: SpriteBatch,
        font: BitmapFont,
        rect: RectBounds,
        topText: String,
        bottomText: String,
        color: Color,
        relScale: Float,
    ) {
        val cx = rect.x + rect.w * 0.5f
        val scale = fontScaleBase * relScale
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, topText, cx, rect.y + rect.h * 0.66f, scale, color)
        GameUiPrimitives.drawCenteredText(batch, font, layoutGlyph, bottomText, cx, rect.y + rect.h * 0.32f, scale, color)
    }

    private fun onOff(v: Boolean): String = if (v) "ON" else "OFF"
}
