package com.mewori.app.core.spen

import com.mewori.app.core.util.StrokeHitTest
import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.StrokePoint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MeworiInkRecognizerTest {

    private fun strokeFrom(vararg pts: Pair<Float, Float>, id: Long = 1L): DrawingStroke {
        return DrawingStroke(
            id = id,
            tool = PenToolType.PEN,
            colorArgb = 0xFF000000L,
            strokeWidthDp = 3f,
            alpha = 1f,
            points = pts.map { (x, y) -> StrokePoint(x, y, 1f) },
        )
    }

    private fun circleStroke(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        id: Long = 1L,
    ): DrawingStroke {
        val pts = (0..24).map { i ->
            val rad = (-90f + 360f * (i / 24f)) * (PI.toFloat() / 180f)
            StrokePoint(cx + rx * cos(rad), cy + ry * sin(rad), 1f)
        }
        return DrawingStroke(
            id = id,
            tool = PenToolType.PEN,
            colorArgb = 0xFF000000L,
            strokeWidthDp = 3f,
            alpha = 1f,
            points = pts,
        )
    }

    @Test
    fun `recognizes letter A and checkmark and arrow`() {
        val aStrokes = listOf(
            strokeFrom(0.25f to 0.8f, 0.4f to 0.2f, 0.55f to 0.8f, id = 1L),
            strokeFrom(0.32f to 0.56f, 0.48f to 0.56f, id = 2L),
        )
        val resA = MeworiInkRecognizer.recognize(aStrokes, aspectRatio = 1f)
        assertEquals("A", resA.text)

        val checkStroke = listOf(strokeFrom(0.2f to 0.55f, 0.4f to 0.82f, 0.82f to 0.2f, id = 3L))
        val resCheck = MeworiInkRecognizer.recognize(checkStroke, aspectRatio = 1f)
        assertEquals("✓", resCheck.text)

        val arrowRight = listOf(
            strokeFrom(0.15f to 0.5f, 0.85f to 0.5f, id = 4L),
            strokeFrom(0.65f to 0.3f, 0.85f to 0.5f, 0.65f to 0.7f, id = 5L),
        )
        val resArrow = MeworiInkRecognizer.recognize(arrowRight, aspectRatio = 1f)
        assertEquals("→", resArrow.text)
    }

    @Test
    fun `recognizes Turkish diacritic characters i and o-umlaut`() {
        val letterI = listOf(
            strokeFrom(0.5f to 0.42f, 0.5f to 0.85f, id = 1L),
            strokeFrom(0.5f to 0.22f, 0.51f to 0.25f, id = 2L),
        )
        assertEquals("i", MeworiInkRecognizer.recognize(letterI, aspectRatio = 1f).text)

        val oUmlaut = listOf(
            circleStroke(0.5f, 0.65f, 0.18f, 0.2f, id = 3L),
            strokeFrom(0.4f to 0.32f, 0.41f to 0.34f, id = 4L),
            strokeFrom(0.6f to 0.32f, 0.61f to 0.34f, id = 5L),
        )
        val resultO = MeworiInkRecognizer.recognize(oUmlaut, aspectRatio = 1f)
        assertTrue(resultO.text == "ö" || resultO.text == "Ö")
    }

    @Test
    fun `recognizes smiley emoji from enclosed face strokes`() {
        val smiley = listOf(
            circleStroke(0.5f, 0.5f, 0.32f, 0.32f, id = 1L),
            strokeFrom(0.38f to 0.38f, 0.4f to 0.4f, id = 2L),
            strokeFrom(0.6f to 0.38f, 0.62f to 0.4f, id = 3L),
            strokeFrom(0.36f to 0.6f, 0.5f to 0.68f, 0.64f to 0.6f, id = 4L),
        )
        assertEquals("😊", MeworiInkRecognizer.recognize(smiley, aspectRatio = 1f).text)
    }

    @Test
    fun `aabb hit test rejects far strokes and matches overlapping strokes`() {
        val farStroke = strokeFrom(0.8f to 0.8f, 0.9f to 0.9f, id = 10L)
        val nearStroke = strokeFrom(0.2f to 0.2f, 0.3f to 0.3f, id = 11L)
        val eraser = listOf(StrokePoint(0.25f, 0.25f, 1f))

        val hit = StrokeHitTest.findTouchedStrokeIds(
            eraserPoints = eraser,
            strokes = listOf(farStroke, nearStroke),
            hitRadiusNorm = 0.025f,
        )
        assertTrue(11L in hit)
        assertFalse(10L in hit)
    }

    @Test
    fun `session reducer preserves independent width per tool`() {
        var state = DrawingUiState()
        state = DrawingSessionReducer.selectTool(state, PenToolType.ERASER)
        state = DrawingSessionReducer.setActiveWidth(state, 34f)
        assertEquals(34f, state.widthForTool(PenToolType.ERASER), 0.01f)

        state = DrawingSessionReducer.selectTool(state, PenToolType.PEN)
        assertEquals(PenToolType.PEN.defaultWidthDp, state.activeWidthDp, 0.01f)
        assertEquals(34f, state.widthForTool(PenToolType.ERASER), 0.01f)

        state = DrawingSessionReducer.selectTool(state, PenToolType.ERASER)
        assertEquals(34f, state.activeWidthDp, 0.01f)
    }
}
