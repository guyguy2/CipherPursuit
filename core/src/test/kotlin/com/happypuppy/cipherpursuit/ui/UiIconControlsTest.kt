package com.happypuppy.cipherpursuit.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UiIconControlsTest {

    private fun overlaps(a: RectBounds, b: RectBounds): Boolean =
        a.x < b.x + b.w - 0.1f && a.x + a.w > b.x + 0.1f &&
            a.y < b.y + b.h - 0.1f && a.y + a.h > b.y + 0.1f

    private fun gapBetween(a: RectBounds, b: RectBounds): Float {
        val dx = maxOf(0f, b.x - (a.x + a.w), a.x - (b.x + b.w))
        val dy = maxOf(0f, b.y - (a.y + a.h), a.y - (b.y + b.h))
        return maxOf(dx, dy)
    }

    @Test
    fun registryHasUniqueIdsNonEmptyDescriptionsAndMeetsTouchFloor() {
        val cases = listOf(
            Triple(540f to 1200f, 1080 to 2400, 2.625f),
            Triple(540f to 1174f, 402 to 874, 1.0f),
            Triple(720f to 960f, 1668 to 2224, 2.0f),
        )
        val requiredIds = setOf(
            "gameplay_gadget_a",
            "gameplay_gadget_b",
            "gameplay_fire",
            "rig_swap_a",
            "rig_swap_b",
            "title_garage",
            "garage_slot_a",
            "garage_slot_b",
            "settings_sensitivity",
            "settings_difficulty",
        )
        for ((world, screen, density) in cases) {
            val layout = UiLayoutCalculator.compute(
                worldW = world.first,
                worldH = world.second,
                safe = SafeWorldMargins(top = 36f, bottom = 24f),
                screenWpx = screen.first,
                screenHpx = screen.second,
                densityScale = density,
                leftHandedHud = false,
                autoFire = false,
            )
            val controls = PursuitUiControls.controlsFor(layout)
            assertTrue(controls.isNotEmpty())
            assertEquals("Duplicate icon control IDs", controls.size, controls.map { it.id }.toSet().size)
            assertTrue("Missing required icon control IDs", controls.map { it.id }.toSet().containsAll(requiredIds))

            val byId = controls.associateBy { it.id }
            assertEquals(PursuitControlTier.ICON_ONLY, byId.getValue("gameplay_gadget_a").tier)
            assertEquals(PursuitControlTier.ICON_ONLY, byId.getValue("gameplay_gadget_b").tier)
            assertEquals(PursuitControlTier.ICON_ONLY, byId.getValue("gameplay_fire").tier)
            assertEquals(PursuitControlTier.ICON_AND_LABEL, byId.getValue("rig_swap_a").tier)
            assertEquals(PursuitControlTier.ICON_AND_LABEL, byId.getValue("rig_swap_b").tier)

            for (ctrl in controls) {
                assertTrue("${ctrl.id} must have contentDescription", ctrl.contentDescription.isNotBlank())
                assertTrue("${ctrl.id} w=${ctrl.rect.w} < ${layout.touchFloorWorld}", ctrl.rect.w >= layout.touchFloorWorld)
                assertTrue("${ctrl.id} h=${ctrl.rect.h} < ${layout.touchFloorWorld}", ctrl.rect.h >= layout.touchFloorWorld)
                assertTrue("${ctrl.id} w=${ctrl.rect.w} < 48", ctrl.rect.w >= 48f)
                assertTrue("${ctrl.id} h=${ctrl.rect.h} < 48", ctrl.rect.h >= 48f)
            }

            val byScreen = controls.groupBy { it.screen }
            for ((scr, items) in byScreen) {
                for (i in items.indices) {
                    for (j in i + 1 until items.size) {
                        assertFalse(
                            "$scr: ${items[i].id} overlaps ${items[j].id}",
                            overlaps(items[i].rect, items[j].rect),
                        )
                        val gap = gapBetween(items[i].rect, items[j].rect)
                        assertTrue(
                            "$scr: ${items[i].id} and ${items[j].id} gap=$gap < ${PursuitUiControls.MIN_GAP}",
                            gap >= PursuitUiControls.MIN_GAP - 0.01f,
                        )
                    }
                }
            }

            // Symmetric clearance for Settings & About close X buttons
            val cardCenterX = layout.listCard.x + layout.listCard.w * 0.5f
            val settingsGap = layout.settingsModalCloseX.x - (cardCenterX + 68f)
            assertTrue("Settings close X clears centered title: gap=$settingsGap", settingsGap >= 16f)
            val aboutLogoHalfW = layout.aboutLogoRect.w * 0.5f
            val aboutGap = layout.aboutModalCloseX.x - (cardCenterX + aboutLogoHalfW)
            assertTrue("About close X clears centered logo: gap=$aboutGap", aboutGap >= 16f)
        }
    }

    @Test
    fun overlayUsesVectorIconsWithoutLegacyDeckTextLabels() {
        val overlayFile = listOf(
            File("src/main/kotlin/com/happypuppy/cipherpursuit/ui/PursuitUiOverlay.kt"),
            File("core/src/main/kotlin/com/happypuppy/cipherpursuit/ui/PursuitUiOverlay.kt"),
        ).firstOrNull { it.exists() } ?: error("PursuitUiOverlay.kt not found")
        val text = overlayFile.readText()
        assertFalse("Must not render legacy FIRE text label on fireBtn", text.contains("\"FIRE\""))
        assertFalse("Must not use stacked text labels for gadget deck", text.contains("drawStackedButtonLabel"))
        assertFalse("Must not render verbose SWAP A:/SWAP B: text", text.contains("\"SWAP A:") || text.contains("\"SWAP B:"))
        assertFalse("Must not render legacy OIL\\n text", text.contains("\"OIL\\n"))
        assertTrue("Must render gadget vector icons", text.contains("UiIcons.drawGadgetIcon("))
        assertTrue("Must render swap arrows on rig swap buttons", text.contains("UiIcons.drawSwapArrowsIcon("))
        assertTrue("Must render wrench icon on garage button", text.contains("UiIcons.drawWrenchIcon("))
        assertTrue("Must render steering wheel icon in settings", text.contains("UiIcons.drawSteeringWheelIcon("))
        assertTrue("Must render difficulty bars icon in settings", text.contains("UiIcons.drawDifficultyBarsIcon("))
    }

    @Test
    fun pursuitUiControlsStaysPureKotlin() {
        val file = listOf(
            File("src/main/kotlin/com/happypuppy/cipherpursuit/ui/PursuitUiControls.kt"),
            File("core/src/main/kotlin/com/happypuppy/cipherpursuit/ui/PursuitUiControls.kt"),
        ).firstOrNull { it.exists() } ?: error("PursuitUiControls.kt not found")
        val text = file.readText()
        assertFalse(text.contains("import android."))
        assertFalse(text.contains("import androidx."))
        assertFalse(text.contains("import com.badlogic.gdx."))
    }
}
