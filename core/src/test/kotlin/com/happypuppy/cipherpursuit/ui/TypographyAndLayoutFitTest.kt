package com.happypuppy.cipherpursuit.ui

import com.happypuppy.cipherpursuit.sim.Biome
import com.happypuppy.cipherpursuit.sim.ChassisSpec
import com.happypuppy.cipherpursuit.sim.ContractCatalog
import com.happypuppy.cipherpursuit.sim.DifficultyMode
import com.happypuppy.cipherpursuit.sim.GadgetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Glyph-accurate typography and layout fit guard parsing real `arcade_ui.fnt` advances.
 * Verifies token ranges, crisp downsampling (`totalScale <= 1.00`), non-overlap,
 * card containment, and touch target floors across all screens and viewports.
 */
class TypographyAndLayoutFitTest {

    private data class FontMetrics(
        val lineHeight: Float,
        val capHeight: Float,
        val advances: Map<Int, Int>,
    ) {
        fun textWidth(text: String, relScale: Float): Float {
            val scale = PursuitTypography.totalScale(relScale)
            var sum = 0
            for (ch in text) {
                sum += advances[ch.code] ?: 22
            }
            return sum * scale
        }

        fun capInkHeight(relScale: Float): Float = capHeight * PursuitTypography.totalScale(relScale)

        fun multilineHeight(lines: Int, relScale: Float): Float {
            val scale = PursuitTypography.totalScale(relScale)
            return (capHeight + (lines - 1) * lineHeight) * scale
        }
    }

    private data class ViewportCase(
        val label: String,
        val worldW: Float,
        val worldH: Float,
        val screenW: Int,
        val screenH: Int,
        val density: Float,
        val safe: SafeWorldMargins,
    )

    private val viewports = listOf(
        ViewportCase("Pixel 10", 540f, 1200f, 1080, 2400, 2.625f, SafeWorldMargins(top = 36f, bottom = 24f)),
        ViewportCase(
            "iPhone 17",
            540f,
            1174f,
            402,
            874,
            1.0f,
            SafeWorldMargins(top = (62f / 874f) * 1174f, bottom = (34f / 874f) * 1174f),
        ),
        ViewportCase("iPad 4:3", 720f, 960f, 1668, 2224, 2.0f, SafeWorldMargins(top = 36f, bottom = 24f)),
        ViewportCase(
            "iPad Pro 13-inch",
            720f,
            960f,
            1032,
            1376,
            1.0f,
            SafeWorldMargins(top = (24f / 1376f) * 960f, bottom = (20f / 1376f) * 960f),
        ),
    )

    private fun loadArcadeFontMetrics(): FontMetrics {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val fntFile = listOf(
            File(cwd, "app/src/main/assets/fonts/arcade_ui.fnt"),
            File(cwd, "../app/src/main/assets/fonts/arcade_ui.fnt"),
            File(cwd, "src/main/assets/fonts/arcade_ui.fnt"),
        ).firstOrNull { it.exists() }
            ?: error("arcade_ui.fnt not found from ${cwd.absolutePath}")

        var lineHeight = 44f
        val advances = HashMap<Int, Int>(96)
        val kvRegex = Regex("""(\w+)=(-?\d+)""")
        for (line in fntFile.readLines()) {
            if (line.startsWith("common ")) {
                kvRegex.findAll(line).forEach { m ->
                    if (m.groupValues[1] == "lineHeight") lineHeight = m.groupValues[2].toFloat()
                }
            } else if (line.startsWith("char id=")) {
                var id = -1
                var xadv = 0
                kvRegex.findAll(line).forEach { m ->
                    when (m.groupValues[1]) {
                        "id" -> id = m.groupValues[2].toInt()
                        "xadvance" -> xadv = m.groupValues[2].toInt()
                    }
                }
                if (id >= 0) advances[id] = xadv
            }
        }
        assertTrue("Parsed arcade_ui.fnt must include ASCII 32..126", advances.size >= 95)
        return FontMetrics(
            lineHeight = lineHeight,
            capHeight = PursuitTypography.ARCADE_FONT_CAP_HEIGHT,
            advances = advances,
        )
    }

    private fun RectBounds.top(): Float = y + h
    private fun RectBounds.right(): Float = x + w

    private fun assertContainsRect(label: String, container: RectBounds, child: RectBounds) {
        assertTrue(
            "$label left (${child.x}) < container (${container.x})",
            child.x >= container.x - 0.01f,
        )
        assertTrue(
            "$label right (${child.right()}) > container (${container.right()})",
            child.right() <= container.right() + 0.01f,
        )
        assertTrue(
            "$label bottom (${child.y}) < container (${container.y})",
            child.y >= container.y - 0.01f,
        )
        assertTrue(
            "$label top (${child.top()}) > container (${container.top()})",
            child.top() <= container.top() + 0.01f,
        )
    }

    private fun assertNoOverlap(labelA: String, a: RectBounds, labelB: String, b: RectBounds) {
        val separated = a.right() <= b.x + 0.01f ||
            b.right() <= a.x + 0.01f ||
            a.top() <= b.y + 0.01f ||
            b.top() <= a.y + 0.01f
        assertTrue("$labelA ($a) overlaps $labelB ($b)", separated)
    }

    @Test
    fun `typography tokens honor enlarged floors and crisp totalScale ceiling`() {
        assertEquals(0.80f, PursuitTypography.FONT_SCALE_BASE, 0.0001f)
        assertTrue(
            "TITLE_HERO (${PursuitTypography.TITLE_HERO}) must be capped <= 1.20f",
            PursuitTypography.TITLE_HERO <= 1.20f,
        )
        assertTrue(
            "SPLASH_TITLE (${PursuitTypography.SPLASH_TITLE}) must be capped <= 1.20f",
            PursuitTypography.SPLASH_TITLE <= 1.20f,
        )
        assertTrue(
            "BUTTON_PRIMARY (${PursuitTypography.BUTTON_PRIMARY}) must be >= 0.82f",
            PursuitTypography.BUTTON_PRIMARY >= 0.82f,
        )
        assertTrue(
            "SETTINGS_ROW_HALF (${PursuitTypography.SETTINGS_ROW_HALF}) must be >= 0.70f",
            PursuitTypography.SETTINGS_ROW_HALF >= 0.70f,
        )
        assertTrue(
            "HUD_STEER_CAPTION (${PursuitTypography.HUD_STEER_CAPTION}) must be >= 0.56f",
            PursuitTypography.HUD_STEER_CAPTION >= 0.56f,
        )

        for ((name, rel) in PursuitTypography.ALL_REL_SCALES) {
            val total = PursuitTypography.totalScale(rel)
            assertTrue(
                "Token $name totalScale ($total) must be <= ${PursuitTypography.MAX_TOTAL_SCALE}",
                total <= PursuitTypography.MAX_TOTAL_SCALE + 0.0001f,
            )
            assertTrue(
                "Token $name relScale ($rel) must meet minimum steer-caption floor (0.56f)",
                rel >= PursuitTypography.HUD_STEER_CAPTION - 0.0001f,
            )
        }
    }

    @Test
    fun `all screens fit real arcade_ui glyph bounds with zero overlap and valid touch targets`() {
        val metrics = loadArcadeFontMetrics()

        for (vp in viewports) {
            for (autoFire in listOf(true, false)) {
                for (leftHanded in listOf(false, true)) {
                    val tag = "[${vp.label} af=$autoFire lh=$leftHanded]"
                    val l = UiLayoutCalculator.compute(
                        worldW = vp.worldW,
                        worldH = vp.worldH,
                        safe = vp.safe,
                        screenWpx = vp.screenW,
                        screenHpx = vp.screenH,
                        densityScale = vp.density,
                        leftHandedHud = leftHanded,
                        autoFire = autoFire,
                    )

                    fun assertFitsBox(name: String, text: String, rel: Float, box: RectBounds, hPad: Float = 10f) {
                        val w = metrics.textWidth(text, rel)
                        val h = metrics.capInkHeight(rel)
                        assertTrue(
                            "$tag $name '$text' width $w > available ${box.w - hPad} (box=${box.w})",
                            w <= box.w - hPad,
                        )
                        assertTrue(
                            "$tag $name '$text' capHeight $h > box height ${box.h}",
                            h <= box.h - 4f,
                        )
                    }

                    // 1. Title screen
                    assertFitsBox("titleHero", "CIPHER PURSUIT", PursuitTypography.TITLE_HERO, l.titleBadgeScrim, 16f)
                    assertFitsBox("titleStats", "BEST 999999  |  STARS 36/36", PursuitTypography.TITLE_STATS, l.titleBadgeScrim, 16f)
                    assertTrue(
                        "$tag title hero clears stats",
                        l.titleHeroY - metrics.capInkHeight(PursuitTypography.TITLE_HERO) * 0.5f >
                            l.titleStatsY + metrics.capInkHeight(PursuitTypography.TITLE_STATS) * 0.5f + 6f,
                    )
                    assertTrue(
                        "$tag title badge stays below safe top",
                        l.titleBadgeScrim.top() <= vp.worldH - vp.safe.top + 0.01f,
                    )
                    assertFitsBox("titleContracts", "CONTRACTS", PursuitTypography.BUTTON_PRIMARY, l.titlePlayContractsBtn)
                    assertFitsBox("titleEndless", "ENDLESS PURSUIT", PursuitTypography.BUTTON_PRIMARY, l.titlePlayEndlessBtn)
                    assertFitsBox("titleGarage", "GARAGE & LOADOUT", PursuitTypography.BUTTON_PRIMARY, l.titleGarageBtn, 36f)
                    assertFitsBox("titleScores", "SCORES", PursuitTypography.BUTTON_SECONDARY_HALF, l.titleHighScoresBtn, 36f)
                    assertFitsBox("titleSettings", "SETTINGS", PursuitTypography.BUTTON_SECONDARY_HALF, l.titleSettingsBtn, 36f)
                    listOf(
                        "titlePlayContractsBtn" to l.titlePlayContractsBtn,
                        "titlePlayEndlessBtn" to l.titlePlayEndlessBtn,
                        "titleGarageBtn" to l.titleGarageBtn,
                        "titleHighScoresBtn" to l.titleHighScoresBtn,
                        "titleSettingsBtn" to l.titleSettingsBtn,
                    ).forEach { (n, r) -> assertContainsRect("$tag $n", l.titleCard, r) }

                    // 2. Settings screen
                    assertFitsBox("settingsTitle", "SETTINGS", PursuitTypography.SETTINGS_TITLE, l.listCard, 24f)
                    val settingsHalfChecks = listOf(
                        Triple("sound", "SFX", l.settingsSoundRow),
                        Triple("music", "MUSIC", l.settingsMusicRow),
                        Triple("haptics", "HAPTIC", l.settingsHapticsRow),
                        Triple("motion", "RED.MOT", l.settingsMotionRow),
                        Triple("autoFire", "AUTO-FIRE", l.settingsAutoFireRow),
                        Triple("leftHud", "LEFT HUD", l.settingsLeftHandRow),
                    )
                    for ((name, text, rect) in settingsHalfChecks) {
                        assertFitsBox("settings.$name", text, PursuitTypography.SETTINGS_ROW_HALF, rect, 46f)
                        assertContainsRect("$tag settings.$name", l.listCard, rect)
                    }
                    assertFitsBox("settings.sens", "STEER SENSITIVITY: 1.6x", PursuitTypography.SETTINGS_ROW_FULL, l.settingsSensRow, 36f)
                    for (diff in DifficultyMode.entries) {
                        assertFitsBox("settings.diff.${diff.name}", "DIFFICULTY: ${diff.label.uppercase()}", PursuitTypography.SETTINGS_ROW_FULL, l.settingsDiffRow, 36f)
                    }
                    assertFitsBox("settings.about", "ABOUT & PRIVACY", PursuitTypography.SETTINGS_ABOUT, l.settingsAboutBtn, 36f)
                    assertFitsBox("settings.done", "DONE", PursuitTypography.BUTTON_PRIMARY, l.listBackBtn)

                    val settingsRows = listOf(
                        "closeX" to l.settingsModalCloseX,
                        "sound" to l.settingsSoundRow,
                        "music" to l.settingsMusicRow,
                        "haptics" to l.settingsHapticsRow,
                        "motion" to l.settingsMotionRow,
                        "autoFire" to l.settingsAutoFireRow,
                        "leftHand" to l.settingsLeftHandRow,
                        "sens" to l.settingsSensRow,
                        "diff" to l.settingsDiffRow,
                        "about" to l.settingsAboutBtn,
                        "done" to l.listBackBtn,
                    )
                    for (i in settingsRows.indices) {
                        assertContainsRect("$tag settings.${settingsRows[i].first}", l.listCard, settingsRows[i].second)
                        for (j in i + 1 until settingsRows.size) {
                            assertNoOverlap(
                                "$tag ${settingsRows[i].first}",
                                settingsRows[i].second,
                                settingsRows[j].first,
                                settingsRows[j].second,
                            )
                        }
                    }

                    // 3. About screen (top-to-bottom non-overlap stack + trust pill containment)
                    val aboutStack = listOf(
                        Triple("cardTop", l.listCard.top(), l.listCard.top()),
                        Triple("logo", l.aboutLogoRect.top(), l.aboutLogoRect.y),
                        Triple(
                            "title",
                            l.aboutTitleY + metrics.capInkHeight(PursuitTypography.ABOUT_TITLE) * 0.5f,
                            l.aboutTitleY - metrics.capInkHeight(PursuitTypography.ABOUT_TITLE) * 0.5f,
                        ),
                        Triple(
                            "version",
                            l.aboutVersionY + metrics.capInkHeight(PursuitTypography.ABOUT_VERSION) * 0.5f,
                            l.aboutVersionY - metrics.capInkHeight(PursuitTypography.ABOUT_VERSION) * 0.5f,
                        ),
                        Triple(
                            "tagline",
                            l.aboutTaglineY + metrics.capInkHeight(PursuitTypography.ABOUT_TAGLINE) * 0.5f,
                            l.aboutTaglineY - metrics.capInkHeight(PursuitTypography.ABOUT_TAGLINE) * 0.5f,
                        ),
                        Triple("trustPill", l.aboutTrustPill.top(), l.aboutTrustPill.y),
                        Triple("privacyBtn", l.aboutPrivacyBtn.top(), l.aboutPrivacyBtn.y),
                        Triple("rateBtn", l.aboutRateBtn.top(), l.aboutRateBtn.y),
                        Triple(
                            "studio",
                            l.aboutStudioY + metrics.capInkHeight(PursuitTypography.ABOUT_STUDIO) * 0.5f,
                            l.aboutStudioY - metrics.capInkHeight(PursuitTypography.ABOUT_STUDIO) * 0.5f,
                        ),
                        Triple("closeBtn", l.aboutCloseBtn.top(), l.aboutCloseBtn.y),
                        Triple("cardBottom", l.listCard.y, l.listCard.y),
                    )
                    for (i in 0 until aboutStack.size - 1) {
                        val (upper, _, upperBottom) = aboutStack[i]
                        val (lower, lowerTop, _) = aboutStack[i + 1]
                        assertTrue(
                            "$tag About $upper bottom ($upperBottom) must sit above $lower top ($lowerTop)",
                            upperBottom >= lowerTop + 4f,
                        )
                    }
                    assertContainsRect("$tag aboutTrustPill", l.listCard, l.aboutTrustPill)
                    assertFitsBox("aboutTitle", "CIPHER PURSUIT", PursuitTypography.ABOUT_TITLE, l.listCard, 24f)
                    assertFitsBox("aboutVersion", "v10.10.10 (1000)", PursuitTypography.ABOUT_VERSION, l.listCard, 24f)
                    assertFitsBox("aboutTagline", "16-bit offline spy pursuit", PursuitTypography.ABOUT_TAGLINE, l.listCard, 24f)
                    assertFitsBox("aboutTrust", "Offline - Ad-free - No data collected", PursuitTypography.ABOUT_TRUST, l.aboutTrustPill, 20f)
                    assertFitsBox("aboutPrivacy", "PRIVACY POLICY", PursuitTypography.ABOUT_ACTION, l.aboutPrivacyBtn)
                    assertFitsBox("aboutRatePlay", "RATE ON GOOGLE PLAY", PursuitTypography.ABOUT_ACTION, l.aboutRateBtn)
                    assertFitsBox("aboutRateAppStore", "RATE ON APP STORE", PursuitTypography.ABOUT_ACTION, l.aboutRateBtn)
                    assertFitsBox("aboutStudio", "Happy Puppy Apps", PursuitTypography.ABOUT_STUDIO, l.listCard, 24f)
                    assertFitsBox("aboutClose", "CLOSE", PursuitTypography.BUTTON_PRIMARY, l.aboutCloseBtn)

                    // 4. Contracts screen (4 tabs + all 12 contracts)
                    assertFitsBox("contractsHdr", "CONTRACT MISSIONS (36/36)", PursuitTypography.SCREEN_TITLE, l.listCard, 24f)
                    val tabNames = listOf("METRO", "CANYON", "ALPINE", "COAST")
                    for (i in 0 until 4) {
                        val tab = l.biomeTabRects[i]
                        assertTrue("$tag biomeTab[$i] >= touchFloor", tab.w >= l.touchFloorWorld && tab.h >= l.touchFloorWorld)
                        assertContainsRect("$tag biomeTab[$i]", l.listCard, tab)
                        assertFitsBox("biomeTab.${tabNames[i]}", tabNames[i], PursuitTypography.CONTRACTS_TAB, tab, 8f)
                        if (i > 0) assertNoOverlap("$tag tab${i - 1}", l.biomeTabRects[i - 1], "tab$i", tab)
                    }
                    for (i in 0 until 3) {
                        val cRect = l.contractCardRects[i]
                        assertTrue("$tag contractCard[$i] >= touchFloor", cRect.w >= l.touchFloorWorld && cRect.h >= l.touchFloorWorld)
                        assertContainsRect("$tag contractCard[$i]", l.listCard, cRect)
                        assertNoOverlap("$tag contractCard[$i]", cRect, "listBackBtn", l.listBackBtn)
                        assertNoOverlap("$tag contractCard[$i]", cRect, "biomeTab[0]", l.biomeTabRects[0])
                        if (i > 0) assertNoOverlap("$tag contractCard[${i - 1}]", l.contractCardRects[i - 1], "contractCard[$i]", cRect)
                    }
                    val cardRef = l.contractCardRects[0]
                    for (spec in ContractCatalog.contracts) {
                        val titleW = metrics.textWidth("${spec.code}  ${spec.title}", PursuitTypography.CARD_ITEM_TITLE)
                        val starClusterW = 68f
                        assertTrue(
                            "$tag contract ${spec.code} title ($titleW) + stars ($starClusterW) exceed card width (${cardRef.w})",
                            titleW + starClusterW + 32f <= cardRef.w,
                        )
                        val sub = "2-Star Target: ${spec.scoreTargetFor2Stars}" + (if (spec.bossKind != null) " | BOSS" else "")
                        assertFitsBox("contractSub.${spec.code}", sub, PursuitTypography.CARD_ITEM_SUB, cardRef, 28f)
                    }

                    // 5. Garage screen (3 chassis cards + 2 gadget slots)
                    assertFitsBox("garageHdr", "GARAGE & LOADOUT", PursuitTypography.SCREEN_TITLE, l.listCard, 24f)
                    assertTrue("$tag garageSlotA >= touchFloor", l.garageSlotARect.w >= l.touchFloorWorld && l.garageSlotARect.h >= l.touchFloorWorld)
                    assertTrue("$tag garageSlotB >= touchFloor", l.garageSlotBRect.w >= l.touchFloorWorld && l.garageSlotBRect.h >= l.touchFloorWorld)
                    assertContainsRect("$tag garageSlotA", l.listCard, l.garageSlotARect)
                    assertContainsRect("$tag garageSlotB", l.listCard, l.garageSlotBRect)
                    assertNoOverlap("$tag garageSlotA", l.garageSlotARect, "garageSlotB", l.garageSlotBRect)
                    assertNoOverlap("$tag garageSlotA", l.garageSlotARect, "listBackBtn", l.listBackBtn)
                    for (gadget in GadgetType.entries) {
                        assertFitsBox("garageSlotA.${gadget.name}", "A: ${gadget.shortLabel}", PursuitTypography.BUTTON_SECONDARY_HALF, l.garageSlotARect, 40f)
                        assertFitsBox("garageSlotB.${gadget.name}", "B: ${gadget.shortLabel}", PursuitTypography.BUTTON_SECONDARY_HALF, l.garageSlotBRect, 40f)
                    }
                    for (i in 0 until 3) {
                        val gRect = l.garageChassisRects[i]
                        assertTrue("$tag garageChassis[$i] >= touchFloor", gRect.w >= l.touchFloorWorld && gRect.h >= l.touchFloorWorld)
                        assertContainsRect("$tag garageChassis[$i]", l.listCard, gRect)
                        assertNoOverlap("$tag garageChassis[$i]", gRect, "garageSlotA", l.garageSlotARect)
                        if (i > 0) assertNoOverlap("$tag garageChassis[${i - 1}]", l.garageChassisRects[i - 1], "garageChassis[$i]", gRect)
                        val spec = ChassisSpec.entries[i]
                        // Player sprites are <= 44u wide at sH=76f; text begins at r.x + 68f.
                        val textAvailW = gRect.w - 68f - 12f
                        assertTrue(
                            "$tag garage name ${spec.displayName} fits",
                            metrics.textWidth(spec.displayName, PursuitTypography.CARD_ITEM_TITLE) <= textAvailW,
                        )
                        val statusVariants = listOf(
                            "EQUIPPED | ${spec.maxArmor} ARMOR",
                            "EQUIP | ${spec.roleLabel}",
                            "LOCKED: ${spec.unlockStars} STARS (19/${spec.unlockStars})",
                        )
                        for (st in statusVariants) {
                            val w = metrics.textWidth(st, PursuitTypography.GARAGE_STATUS)
                            assertTrue(
                                "$tag garage status '$st' ($w) exceeds available ($textAvailW)",
                                w <= textAvailW,
                            )
                        }
                    }

                    // 6. High Scores screen
                    assertFitsBox("highScoreHdr", "HIGH SCORES (ENDLESS)", PursuitTypography.SCREEN_TITLE, l.listCard, 24f)
                    assertFitsBox("highScoreSub", "TOTAL CONTRACT STARS: 36 / 36", PursuitTypography.HIGH_SCORE_SUB, l.listCard, 24f)
                    assertFitsBox("highScoreEmpty", "NO RUNS RECORDED YET", PursuitTypography.HIGH_SCORE_EMPTY, l.listCard, 24f)
                    assertFitsBox("highScoreReset", "RESET SCORES", PursuitTypography.BUTTON_PRIMARY, l.highScoreResetBtn)
                    val scoreLeftW = metrics.textWidth("#5  999999", PursuitTypography.HIGH_SCORE_VALUE)
                    for (chassis in ChassisSpec.entries) {
                        for (biome in Biome.entries) {
                            val meta = "${chassis.displayName} | ${biome.displayName.substringBefore(' ')}"
                            val metaW = metrics.textWidth(meta, PursuitTypography.HIGH_SCORE_META)
                            assertTrue(
                                "$tag high score row '$meta' collides with score",
                                scoreLeftW + metaW + 56f <= l.listCard.w,
                            )
                        }
                    }

                    // 7. Pause, Result, Confirm modals
                    listOf(
                        "pauseResumeBtn" to l.pauseResumeBtn,
                        "pauseRestartBtn" to l.pauseRestartBtn,
                        "pauseSettingsBtn" to l.pauseSettingsBtn,
                        "pauseMenuBtn" to l.pauseMenuBtn,
                        "resultPrimaryBtn" to l.resultPrimaryBtn,
                        "resultMenuBtn" to l.resultMenuBtn,
                    ).forEach { (n, r) -> assertContainsRect("$tag $n", l.modalCard, r) }
                    assertFitsBox("pauseTitle", "MISSION PAUSED", PursuitTypography.MODAL_TITLE, l.modalCard, 24f)
                    assertFitsBox("pauseRestart", "RESTART SECTOR", PursuitTypography.BUTTON_PRIMARY, l.pauseRestartBtn, 36f)
                    assertFitsBox("pauseSettings", "SETTINGS", PursuitTypography.BUTTON_PRIMARY, l.pauseSettingsBtn, 36f)
                    assertFitsBox("pauseMenu", "MAIN MENU", PursuitTypography.BUTTON_PRIMARY, l.pauseMenuBtn, 36f)
                    assertFitsBox("resultTitle", "INTERCEPTOR DOWN", PursuitTypography.MODAL_TITLE, l.modalCard, 24f)
                    assertFitsBox("resultScore", "SCORE: 999999", PursuitTypography.RESULT_SCORE, l.modalCard, 24f)
                    assertFitsBox("resultStars", "STARS EARNED: 3 / 3", PursuitTypography.RESULT_BADGE, l.modalCard, 24f)
                    assertFitsBox("resultSub", "TAKEDOWNS: 99  |  CIV PENALTIES: 9", PursuitTypography.RESULT_SUB, l.modalCard, 24f)
                    assertContainsRect("$tag confirmCancelBtn", l.confirmCard, l.confirmCancelBtn)
                    assertContainsRect("$tag confirmAcceptBtn", l.confirmCard, l.confirmAcceptBtn)
                    assertNoOverlap("$tag confirmCancelBtn", l.confirmCancelBtn, "confirmAcceptBtn", l.confirmAcceptBtn)
                    assertFitsBox("confirmTitle", "QUIT TO MAIN MENU?", PursuitTypography.CONFIRM_TITLE, l.confirmCard, 24f)
                    assertFitsBox("confirmCancel", "STAY IN MISSION", PursuitTypography.BUTTON_PRIMARY, l.confirmCancelBtn)
                    assertFitsBox("confirmAccept", "ERASE SCORES", PursuitTypography.BUTTON_PRIMARY, l.confirmAcceptBtn)

                    // 8. HUD (top bar, steer deck, gadgets, rig swap, banners)
                    val hudLeftEnd = l.hudBar.x + 14f + metrics.textWidth("HYDROFOIL", PursuitTypography.HUD_SUB)
                    val hudSubW = metrics.textWidth("x4  |  THREAT 10", PursuitTypography.HUD_SUB)
                    val hudCenterX = l.hudBar.x + l.hudBar.w * 0.5f
                    assertTrue(
                        "$tag HUD mode label ($hudLeftEnd) overlaps center subtext (${hudCenterX - hudSubW * 0.5f})",
                        hudLeftEnd + 8f <= hudCenterX - hudSubW * 0.5f,
                    )
                    assertTrue(
                        "$tag HUD center subtext overlaps pause button",
                        hudCenterX + hudSubW * 0.5f + 8f <= l.pauseBtn.x,
                    )
                    assertFitsBox("hudPause", "II", PursuitTypography.HUD_PAUSE, l.pauseBtn)
                    for (gadget in GadgetType.entries) {
                        // Rig swap chips pair swap arrows (16u) + gadget icon (20u) + 2 gaps (12u) + "A: XXX"
                        assertFitsBox("hudRigSwapA.${gadget.name}", "A: ${gadget.shortLabel}", PursuitTypography.HUD_RIG_SWAP, l.rigSwapABtn, 60f)
                        assertFitsBox("hudRigSwapB.${gadget.name}", "B: ${gadget.shortLabel}", PursuitTypography.HUD_RIG_SWAP, l.rigSwapBBtn, 60f)
                    }
                    // Gadget buttons show vector icon + compact corner numeric ammo badge ("0".."99")
                    val ammoBadgeW = metrics.textWidth("99", PursuitTypography.HUD_GADGET_B)
                    assertTrue("$tag HUD gadget ammo badge '99' ($ammoBadgeW) fits 32u pill", ammoBadgeW <= 32f - 4f)
                    assertTrue(
                        "$tag HUD gadget ammo badge capHeight fits 22u pill",
                        metrics.capInkHeight(PursuitTypography.HUD_GADGET_B) <= 22f - 4f,
                    )
                    assertTrue(
                        "$tag HUD gadget A icon + badge clearance fits",
                        l.gadgetABtn.w >= 72f && l.gadgetABtn.h >= 72f,
                    )
                    assertTrue(
                        "$tag HUD gadget B icon + badge clearance fits",
                        l.gadgetBBtn.w >= 72f && l.gadgetBBtn.h >= 72f,
                    )
                    // Fire button is now Tier 1 icon-only centered reticle (diameter ~36.6u at scale 1.55)
                    assertTrue(
                        "$tag hudFire icon fits centered inside fireBtn",
                        l.fireBtn.w >= 48f && l.fireBtn.h >= 48f && l.fireBtn.h >= 37f + 16f,
                    )
                    assertFitsBox("hudSteerCaption", "DRAG STEER / THROTTLE", PursuitTypography.HUD_STEER_CAPTION, l.steerDeck, 36f)
                    assertTrue(
                        "$tag HUD long banner fits viewport width",
                        metrics.textWidth("BAY DOCKED - ARMOR & AMMO RESTORED", PursuitTypography.HUD_BANNER_LONG) <= vp.worldW - 24f,
                    )
                }
            }
        }
    }
}
