package com.happypuppy.cipherpursuit.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class UiLayoutAndTouchTargetTest {

    @Test
    fun `touch targets meet 48dp and 72u floor on phones and iPads`() {
        data class ViewportCase(
            val label: String,
            val world: Pair<Float, Float>,
            val screen: Pair<Int, Int>,
            val density: Float,
            val safe: SafeWorldMargins,
        )

        val viewports = listOf(
            // Pixel 10 portrait (1080x2400, ExtendViewport 540x960 -> 540 x 1200)
            ViewportCase("Pixel 10", 540f to 1200f, 1080 to 2400, 2.625f, SafeWorldMargins(top = 36f, bottom = 24f)),
            // iPhone 17 logical points (402x874, density=1.0, ExtendViewport 540x960 -> 540 x 1174)
            ViewportCase(
                "iPhone 17",
                540f to 1174f,
                402 to 874,
                1.0f,
                SafeWorldMargins(top = (62f / 874f) * 1174f, bottom = (34f / 874f) * 1174f),
            ),
            // iPad 4:3 portrait (1668x2224, ExtendViewport 540x960 -> 720 x 960)
            ViewportCase("iPad 4:3", 720f to 960f, 1668 to 2224, 2.0f, SafeWorldMargins(top = 36f, bottom = 24f)),
            // iPad Pro 13-inch M5 logical points (1032x1376, density=1.0, ExtendViewport 540x960 -> 720 x 960)
            ViewportCase(
                "iPad Pro 13-inch",
                720f to 960f,
                1032 to 1376,
                1.0f,
                SafeWorldMargins(top = (24f / 1376f) * 960f, bottom = (20f / 1376f) * 960f),
            ),
        )

        for (case in viewports) {
            val layout = UiLayoutCalculator.compute(
                worldW = case.world.first,
                worldH = case.world.second,
                safe = case.safe,
                screenWpx = case.screen.first,
                screenHpx = case.screen.second,
                densityScale = case.density,
                leftHandedHud = false,
                autoFire = false,
            )

            val buttons = listOf(
                "pauseBtn" to layout.pauseBtn,
                "gadgetABtn" to layout.gadgetABtn,
                "gadgetBBtn" to layout.gadgetBBtn,
                "fireBtn" to layout.fireBtn,
                "rigSwapABtn" to layout.rigSwapABtn,
                "rigSwapBBtn" to layout.rigSwapBBtn,
                "titlePlayContractsBtn" to layout.titlePlayContractsBtn,
                "titlePlayEndlessBtn" to layout.titlePlayEndlessBtn,
                "titleGarageBtn" to layout.titleGarageBtn,
                "titleHighScoresBtn" to layout.titleHighScoresBtn,
                "titleSettingsBtn" to layout.titleSettingsBtn,
                "pauseResumeBtn" to layout.pauseResumeBtn,
                "pauseRestartBtn" to layout.pauseRestartBtn,
                "pauseSettingsBtn" to layout.pauseSettingsBtn,
                "pauseMenuBtn" to layout.pauseMenuBtn,
                "resultPrimaryBtn" to layout.resultPrimaryBtn,
                "resultMenuBtn" to layout.resultMenuBtn,
                "confirmCancelBtn" to layout.confirmCancelBtn,
                "confirmAcceptBtn" to layout.confirmAcceptBtn,
                "settingsSoundRow" to layout.settingsSoundRow,
                "settingsMusicRow" to layout.settingsMusicRow,
                "settingsHapticsRow" to layout.settingsHapticsRow,
                "settingsMotionRow" to layout.settingsMotionRow,
                "settingsAutoFireRow" to layout.settingsAutoFireRow,
                "settingsLeftHandRow" to layout.settingsLeftHandRow,
                "settingsSensRow" to layout.settingsSensRow,
                "settingsDiffRow" to layout.settingsDiffRow,
                "settingsAboutBtn" to layout.settingsAboutBtn,
                "settingsModalCloseX" to layout.settingsModalCloseX,
                "aboutPrivacyBtn" to layout.aboutPrivacyBtn,
                "aboutRateBtn" to layout.aboutRateBtn,
                "aboutCloseBtn" to layout.aboutCloseBtn,
                "aboutModalCloseX" to layout.aboutModalCloseX,
                "highScoreResetBtn" to layout.highScoreResetBtn,
                "listBackBtn" to layout.listBackBtn,
            )

            for ((name, rect) in buttons) {
                assertTrue(
                    "[${case.label}] $name width ${rect.w} < ${layout.touchFloorWorld}",
                    rect.w >= layout.touchFloorWorld,
                )
                assertTrue(
                    "[${case.label}] $name height ${rect.h} < ${layout.touchFloorWorld}",
                    rect.h >= layout.touchFloorWorld,
                )
            }

            // Ensure top HUD clears Dynamic Island / status bar safe margin and deck clears home indicator.
            assertTrue(
                "[${case.label}] hudBar top exceeds safe area",
                layout.hudBar.y + layout.hudBar.h <= case.world.second - case.safe.top + 0.01f,
            )
            assertTrue(
                "[${case.label}] steerDeck bottom intrudes on safe area",
                layout.steerDeck.y >= case.safe.bottom - 0.01f,
            )
        }
    }

    @Test
    fun `all modal cards respect 420u max width across tall phones and iPads`() {
        val iPadLayout = UiLayoutCalculator.compute(
            worldW = 720f,
            worldH = 960f,
            safe = SafeWorldMargins(top = 24f, bottom = 20f),
            screenWpx = 1668,
            screenHpx = 2224,
            densityScale = 2.0f,
            leftHandedHud = false,
            autoFire = true,
        )
        val cards = listOf(
            iPadLayout.titleCard,
            iPadLayout.modalCard,
            iPadLayout.confirmCard,
            iPadLayout.listCard,
        )
        for (card in cards) {
            assertTrue("Card width ${card.w} > 420", card.w <= PursuitUiTokens.CARD_MAX_W)
        }
    }

    @Test
    fun `settings rows do not overlap about or back buttons on 960u height`() {
        val layout = UiLayoutCalculator.compute(
            worldW = 720f,
            worldH = 960f,
            safe = SafeWorldMargins(top = 24f, bottom = 20f),
            screenWpx = 1668,
            screenHpx = 2224,
            densityScale = 2.0f,
            leftHandedHud = false,
            autoFire = true,
        )
        assertTrue(
            "settingsDiffRow (${layout.settingsDiffRow.y}) must sit above settingsAboutBtn (${layout.settingsAboutBtn.y + layout.settingsAboutBtn.h})",
            layout.settingsDiffRow.y >= layout.settingsAboutBtn.y + layout.settingsAboutBtn.h + 8f,
        )
        assertTrue(
            "settingsAboutBtn must sit above listBackBtn",
            layout.settingsAboutBtn.y >= layout.listBackBtn.y + layout.listBackBtn.h + 8f,
        )
    }

    @Test
    fun `left handed HUD mirrors gadget column to left edge and steer deck to right`() {
        val rightHanded = UiLayoutCalculator.compute(
            540f, 1200f, SafeWorldMargins(), 1080, 2400, 2.625f,
            leftHandedHud = false, autoFire = false,
        )
        val leftHanded = UiLayoutCalculator.compute(
            540f, 1200f, SafeWorldMargins(), 1080, 2400, 2.625f,
            leftHandedHud = true, autoFire = false,
        )
        assertTrue(rightHanded.gadgetABtn.x > rightHanded.steerDeck.x)
        assertTrue(leftHanded.gadgetABtn.x < leftHanded.steerDeck.x)
    }

    @Test
    fun `startup splash honors reduced motion and tap to skip`() {
        val normal = StartupSplashController()
        assertTrue(normal.isActive)
        repeat(10) { normal.step(0.05f, reducedMotion = false) }
        assertTrue(normal.isActive)
        assertTrue(normal.skip())
        assertFalse(normal.isActive)

        val reduced = StartupSplashController()
        reduced.step(0.05f, reducedMotion = true)
        assertTrue(reduced.contentScale == 1f)
        assertTrue(reduced.contentAlpha == 1f)
    }

    @Test
    fun `wcag contrast and pure kotlin sim isolation hold`() {
        val pairs = listOf(
            PursuitUiTokens.TEXT_PRIMARY_HEX to PursuitUiTokens.BG_CANVAS_HEX,
            PursuitUiTokens.TEXT_PRIMARY_HEX to PursuitUiTokens.SURFACE_CARD_HEX,
            PursuitUiTokens.TEXT_SECONDARY_HEX to PursuitUiTokens.SURFACE_CARD_HEX,
            PursuitUiTokens.DARK_INK_HEX to PursuitUiTokens.ACCENT_PRIMARY_HEX,
            PursuitUiTokens.DARK_INK_HEX to PursuitUiTokens.ACCENT_SUCCESS_HEX,
            PursuitUiTokens.DARK_INK_HEX to PursuitUiTokens.ACCENT_DANGER_HEX,
            PursuitUiTokens.DARK_INK_HEX to PursuitUiTokens.ACCENT_WARN_HEX,
        )
        for ((fg, bg) in pairs) {
            assertTrue("Contrast ratio too low", contrastRatio(fg, bg) >= 4.5)
        }

        val cwd = File(System.getProperty("user.dir") ?: ".")
        val simDir = if (File(cwd, "src/main/kotlin/com/happypuppy/cipherpursuit/sim").exists()) {
            File(cwd, "src/main/kotlin/com/happypuppy/cipherpursuit/sim")
        } else {
            File(cwd, "core/src/main/kotlin/com/happypuppy/cipherpursuit/sim")
        }
        val ktFiles = simDir.listFiles { f -> f.extension == "kt" }?.toList().orEmpty()
        assertTrue("Expected sim/ kotlin files", ktFiles.isNotEmpty())
        for (file in ktFiles) {
            val text = file.readText()
            assertFalse("${file.name} imports android.*", text.contains("import android."))
            assertFalse("${file.name} imports androidx.*", text.contains("import androidx."))
            assertFalse("${file.name} imports com.badlogic.gdx.*", text.contains("import com.badlogic.gdx."))
        }
    }

    @Test
    fun `pause result and confirm modals contain all buttons with padding at density 3_5`() {
        val layout = UiLayoutCalculator.compute(
            worldW = 540f,
            worldH = 1200f,
            safe = SafeWorldMargins(top = 36f, bottom = 24f),
            screenWpx = 1080,
            screenHpx = 2400,
            densityScale = 3.5f,
            leftHandedHud = false,
            autoFire = false,
        )

        val pauseButtons = listOf(
            "pauseResumeBtn" to layout.pauseResumeBtn,
            "pauseRestartBtn" to layout.pauseRestartBtn,
            "pauseSettingsBtn" to layout.pauseSettingsBtn,
            "pauseMenuBtn" to layout.pauseMenuBtn,
        )
        for ((name, rect) in pauseButtons) {
            assertTrue(
                "$name bottom (${rect.y}) must have >= 16u padding inside modalCard (${layout.modalCard.y})",
                rect.y >= layout.modalCard.y + 16f,
            )
            assertTrue(
                "$name top (${rect.y + rect.h}) must clear modal title header (${layout.modalCard.y + layout.modalCard.h - 68f})",
                rect.y + rect.h <= layout.modalCard.y + layout.modalCard.h - 68f,
            )
        }

        val resultButtons = listOf(
            "resultPrimaryBtn" to layout.resultPrimaryBtn,
            "resultMenuBtn" to layout.resultMenuBtn,
        )
        for ((name, rect) in resultButtons) {
            assertTrue(
                "$name bottom (${rect.y}) must have >= 16u padding inside modalCard (${layout.modalCard.y})",
                rect.y >= layout.modalCard.y + 16f,
            )
            assertTrue(
                "$name top (${rect.y + rect.h}) must clear result stats (${layout.modalCard.y + layout.modalCard.h - 210f})",
                rect.y + rect.h <= layout.modalCard.y + layout.modalCard.h - 210f,
            )
        }

        val confirmTitleBottom = layout.confirmCard.y + layout.confirmCard.h - 48f -
            (PursuitTypography.ARCADE_FONT_CAP_HEIGHT * PursuitTypography.totalScale(PursuitTypography.CONFIRM_TITLE) * 0.5f)
        assertTrue(
            "confirmAcceptBtn bottom (${layout.confirmAcceptBtn.y}) must have >= 16u padding inside confirmCard (${layout.confirmCard.y})",
            layout.confirmAcceptBtn.y >= layout.confirmCard.y + 16f,
        )
        assertTrue(
            "confirmCancelBtn top (${layout.confirmCancelBtn.y + layout.confirmCancelBtn.h}) must clear confirm title bottom ($confirmTitleBottom) by >= 16u",
            layout.confirmCancelBtn.y + layout.confirmCancelBtn.h <= confirmTitleBottom - 16f,
        )
    }

    @Test
    fun `listCard stays inside asymmetric safe area insets on 960u viewports`() {
        val cases = listOf(
            "3-button nav" to SafeWorldMargins(top = 36f, bottom = 72f),
            "tall notch" to SafeWorldMargins(top = 83f, bottom = 0f),
        )
        for ((label, safe) in cases) {
            val layout = UiLayoutCalculator.compute(
                worldW = 720f,
                worldH = 960f,
                safe = safe,
                screenWpx = 1668,
                screenHpx = 2224,
                densityScale = 2.0f,
                leftHandedHud = false,
                autoFire = true,
            )
            assertTrue(
                "[$label] listCard bottom (${layout.listCard.y}) intrudes into safe.bottom (${safe.bottom})",
                layout.listCard.y >= safe.bottom - 0.01f,
            )
            assertTrue(
                "[$label] listCard top (${layout.listCard.y + layout.listCard.h}) intrudes into safe.top (${960f - safe.top})",
                layout.listCard.y + layout.listCard.h <= 960f - safe.top + 0.01f,
            )
        }
    }

    private fun contrastRatio(fgHex: Int, bgHex: Int): Double {
        val l1 = relativeLuminance(fgHex)
        val l2 = relativeLuminance(bgHex)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(hex: Int): Double {
        val r = linearize(((hex shr 16) and 0xFF) / 255.0)
        val g = linearize(((hex shr 8) and 0xFF) / 255.0)
        val b = linearize((hex and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
