package com.happypuppy.cipherpursuit.ui

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer

object GameUiPalette {
    val BG_CANVAS: Color = Color.valueOf("0B1020")
    val SURFACE_HUD: Color = Color(0.067f, 0.094f, 0.173f, 0.95f)
    val SURFACE_CARD: Color = Color(0.067f, 0.094f, 0.173f, 0.96f)
    val SURFACE_ELEVATED: Color = Color.valueOf("18223D")
    val BORDER_SUBTLE: Color = Color.valueOf("2B3A5C")
    val SCRIM_MODAL: Color = Color(0.027f, 0.043f, 0.086f, 0.72f)

    val TEXT_PRIMARY: Color = Color.valueOf("F8FAFC")
    val TEXT_SECONDARY: Color = Color.valueOf("94A3B8")
    val DARK_INK: Color = Color.valueOf("06101C")

    val ACCENT_PRIMARY: Color = Color.valueOf("22D3EE")
    val ACCENT_WARN: Color = Color.valueOf("F59E0B")
    val ACCENT_DANGER: Color = Color.valueOf("FB7185")
    val ACCENT_SUCCESS: Color = Color.valueOf("34D399")
}

object GameUiPrimitives {
    fun enableAlphaBlend() {
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun drawRoundedRectFilled(
        shapes: ShapeRenderer,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        radius: Float,
        color: Color,
    ) {
        val r = radius.coerceAtMost(minOf(w, h) * 0.5f).coerceAtLeast(0f)
        shapes.color = color
        shapes.rect(x + r, y, (w - 2f * r).coerceAtLeast(0f), h)
        shapes.rect(x, y + r, r, (h - 2f * r).coerceAtLeast(0f))
        shapes.rect(x + w - r, y + r, r, (h - 2f * r).coerceAtLeast(0f))
        if (r > 0.5f) {
            shapes.arc(x + r, y + r, r, 180f, 90f, 10)
            shapes.arc(x + w - r, y + r, r, 270f, 90f, 10)
            shapes.arc(x + r, y + h - r, r, 90f, 90f, 10)
            shapes.arc(x + w - r, y + h - r, r, 0f, 90f, 10)
        }
    }

    fun drawCard(
        shapes: ShapeRenderer,
        rect: RectBounds,
        borderColor: Color = GameUiPalette.BORDER_SUBTLE,
        fillColor: Color = GameUiPalette.SURFACE_CARD,
        radius: Float = 16f,
    ) {
        drawRoundedRectFilled(shapes, rect.x - 2f, rect.y - 2f, rect.w + 4f, rect.h + 4f, radius + 2f, borderColor)
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, fillColor)
    }

    fun drawButton(
        shapes: ShapeRenderer,
        rect: RectBounds,
        fillColor: Color,
        borderColor: Color? = null,
        radius: Float = 12f,
    ) {
        if (borderColor != null) {
            drawRoundedRectFilled(shapes, rect.x - 1.5f, rect.y - 1.5f, rect.w + 3f, rect.h + 3f, radius + 1.5f, borderColor)
        }
        drawRoundedRectFilled(shapes, rect.x, rect.y, rect.w, rect.h, radius, fillColor)
    }

    fun drawCenteredText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        centerX: Float,
        centerY: Float,
        scale: Float,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, centerX - layout.width * 0.5f, centerY + layout.height * 0.5f)
    }

    fun drawLeftText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        x: Float,
        centerY: Float,
        scale: Float,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, x, centerY + layout.height * 0.5f)
    }

    fun drawRightText(
        batch: SpriteBatch,
        font: BitmapFont,
        layout: GlyphLayout,
        text: String,
        rightX: Float,
        centerY: Float,
        scale: Float,
        color: Color = GameUiPalette.TEXT_PRIMARY,
    ) {
        font.data.setScale(scale)
        font.color = color
        layout.setText(font, text)
        font.draw(batch, layout, rightX - layout.width, centerY + layout.height * 0.5f)
    }
}
