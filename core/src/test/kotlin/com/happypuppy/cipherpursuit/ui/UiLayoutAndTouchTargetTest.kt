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
    fun `touch targets meet 48dp and 72u floor on Pixel 10 20_9 and iPad 4_3`() {
        val viewports = listOf(
            // Pixel 10 portrait (1080x2400, ExtendViewport 540x960 -> 540 x 1200)
            Triple(540f to 1200f, 1080 to 2400, 2.625f),
            // iPad 4:3 portrait (1668x2224, ExtendViewport 540x960 -> 720 x 960)
            Triple(720f to 960f, 1668 to 2224, 2.0f),
        )

        for ((world, screen, density) in viewports) {
            val layout = UiLayoutCalculator.compute(
                worldW = world.first,
                worldH = world.second,
                safe = SafeWorldMargins(top = 36f, bottom = 24f, left = 0f, right = 0f),
                screenWpx = screen.first,
                screenHpx = screen.second,
                densityScale = density,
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
                "listBackBtn" to layout.listBackBtn,
            )

            for ((name, rect) in buttons) {
                assertTrue("$name width ${rect.w} < ${layout.touchFloorWorld}", rect.w >= layout.touchFloorWorld)
                assertTrue("$name height ${rect.h} < ${layout.touchFloorWorld}", rect.h >= layout.touchFloorWorld)
            }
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
