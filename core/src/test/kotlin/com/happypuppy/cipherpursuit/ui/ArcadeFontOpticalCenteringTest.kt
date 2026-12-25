package com.happypuppy.cipherpursuit.ui

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.g2d.BitmapFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

/**
 * Verifies that `arcade_ui.fnt` + `arcade_ui.png` have tight vertical glyph bounds so libGDX
 * `BitmapFontData.capHeight` reflects actual capital-letter ink and
 * `drawY = centerY + layout.height * 0.5f` optically centers labels across all screens.
 */
class ArcadeFontOpticalCenteringTest {

    private fun assetFile(relPath: String): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(
            File(cwd, "app/src/main/assets/$relPath"),
            File(cwd, "../app/src/main/assets/$relPath"),
            File(cwd, "src/main/assets/$relPath"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("$relPath not found from ${cwd.absolutePath}")
    }

    @Test
    fun `cap ink is optically centered when drawn at centerY plus half capHeight`() {
        val fntFile = assetFile("fonts/arcade_ui.fnt")
        val pngFile = assetFile("fonts/arcade_ui.png")
        val data = BitmapFont.BitmapFontData(FileHandle(fntFile), false)
        val image = ImageIO.read(pngFile)
        assertNotNull("arcade_ui.png must be readable", image)

        assertEquals(PursuitTypography.ARCADE_FONT_CAP_HEIGHT, data.capHeight, 0.5f)
        assertEquals(-PursuitTypography.ARCADE_FONT_DESCENT, data.descent, 1.0f)
        assertTrue(
            "xHeight (${data.xHeight}) must be strictly smaller than capHeight (${data.capHeight})",
            data.xHeight < data.capHeight,
        )
        assertEquals(8f, data.spaceXadvance, 0.01f)

        val centerY = 100f
        val drawY = centerY + data.capHeight * 0.5f
        val yAfterAscent = drawY + data.ascent

        val capsAndDigits = ('A'..'Z') + ('0'..'9')
        for (ch in capsAndDigits) {
            val g = data.getGlyph(ch)
            assertNotNull("Missing glyph '$ch'", g)
            val solidRows = (0 until g.height).filter { ry ->
                (0 until g.width).any { rx ->
                    val argb = image.getRGB(g.srcX + rx, g.srcY + ry)
                    ((argb ushr 24) and 0xFF) >= 128
                }
            }
            assertTrue("Glyph '$ch' must contain visible ink", solidRows.isNotEmpty())
            val inkTopOffset = solidRows.first().toFloat()
            val inkBotOffset = (solidRows.last() + 1).toFloat()

            val quadBot = yAfterAscent + g.yoffset
            val quadTop = quadBot + g.height
            val inkTopY = quadTop - inkTopOffset
            val inkBotY = quadTop - inkBotOffset
            val inkMidY = (inkTopY + inkBotY) * 0.5f

            assertTrue(
                "Cap '$ch' ink mid ($inkMidY) must be within 1.0 atlas px of centerY ($centerY); " +
                    "error=${inkMidY - centerY} (capHeight=${data.capHeight}, ascent=${data.ascent}, yoffset=${g.yoffset})",
                abs(inkMidY - centerY) <= 1.0f,
            )
        }
    }

    @Test
    fun `all visible glyphs preserve full ink with 1px transparent vertical filter padding`() {
        val fntFile = assetFile("fonts/arcade_ui.fnt")
        val pngFile = assetFile("fonts/arcade_ui.png")
        val data = BitmapFont.BitmapFontData(FileHandle(fntFile), false)
        val image = ImageIO.read(pngFile)

        assertEquals(1f, data.padTop, 0.01f)
        assertEquals(1f, data.padBottom, 0.01f)
        assertEquals(0f, data.padLeft, 0.01f)
        assertEquals(0f, data.padRight, 0.01f)

        for (id in 33..126) {
            val ch = id.toChar()
            val g = data.getGlyph(ch)
            assertNotNull("Missing ASCII glyph '$ch' ($id)", g)
            assertTrue("Glyph '$ch' height must be > 2", g.height > 2)
            assertTrue(
                "Glyph '$ch' srcY in bounds (${g.srcY}..${g.srcY + g.height} vs ${image.height})",
                g.srcY >= 0 && g.srcY + g.height <= image.height,
            )

            // Top and bottom rows of each cropped glyph must be transparent for clean GL_LINEAR filtering.
            for (rx in 0 until g.width) {
                val topAlpha = (image.getRGB(g.srcX + rx, g.srcY) ushr 24) and 0xFF
                val botAlpha = (image.getRGB(g.srcX + rx, g.srcY + g.height - 1) ushr 24) and 0xFF
                assertEquals("Glyph '$ch' top padding row must be transparent at rx=$rx", 0, topAlpha)
                assertEquals("Glyph '$ch' bottom padding row must be transparent at rx=$rx", 0, botAlpha)
            }
        }
    }
}
