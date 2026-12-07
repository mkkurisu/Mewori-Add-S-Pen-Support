package com.mewori.app.core.util

import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PenToolType
import com.mewori.app.domain.model.StrokePoint
import kotlin.math.hypot

object StrokeHitTest {

    fun findTouchedStrokeIds(
        eraserPoints: List<StrokePoint>,
        strokes: List<DrawingStroke>,
        hitRadiusNorm: Float = 0.035f,
    ): Set<Long> {
        if (eraserPoints.isEmpty() || strokes.isEmpty()) return emptySet()

        var eraserMinX = Float.POSITIVE_INFINITY
        var eraserMaxX = Float.NEGATIVE_INFINITY
        var eraserMinY = Float.POSITIVE_INFINITY
        var eraserMaxY = Float.NEGATIVE_INFINITY
        for (e in eraserPoints) {
            if (e.x < eraserMinX) eraserMinX = e.x
            if (e.x > eraserMaxX) eraserMaxX = e.x
            if (e.y < eraserMinY) eraserMinY = e.y
            if (e.y > eraserMaxY) eraserMaxY = e.y
        }

        val touched = mutableSetOf<Long>()
        for (stroke in strokes) {
            if (stroke.tool == PenToolType.ERASER) continue
            if (strokeIntersectsEraser(
                    stroke = stroke,
                    eraserPoints = eraserPoints,
                    hitRadiusNorm = hitRadiusNorm,
                    eraserMinX = eraserMinX,
                    eraserMaxX = eraserMaxX,
                    eraserMinY = eraserMinY,
                    eraserMaxY = eraserMaxY,
                )
            ) {
                touched += stroke.id
            }
        }
        return touched
    }

    fun touchesAnyStroke(
        eraserPoints: List<StrokePoint>,
        strokes: List<DrawingStroke>,
        hitRadiusNorm: Float = 0.035f,
    ): Boolean {
        return findTouchedStrokeIds(eraserPoints, strokes, hitRadiusNorm).isNotEmpty()
    }

    private fun strokeIntersectsEraser(
        stroke: DrawingStroke,
        eraserPoints: List<StrokePoint>,
        hitRadiusNorm: Float,
        eraserMinX: Float,
        eraserMaxX: Float,
        eraserMinY: Float,
        eraserMaxY: Float,
    ): Boolean {
        val pts = stroke.points
        if (pts.isEmpty()) return false

        val strokePadding = (stroke.strokeWidthDp * 0.0012f).coerceIn(0.004f, 0.035f)
        val threshold = hitRadiusNorm + strokePadding

        var sMinX = Float.POSITIVE_INFINITY
        var sMaxX = Float.NEGATIVE_INFINITY
        var sMinY = Float.POSITIVE_INFINITY
        var sMaxY = Float.NEGATIVE_INFINITY
        for (p in pts) {
            if (p.x < sMinX) sMinX = p.x
            if (p.x > sMaxX) sMaxX = p.x
            if (p.y < sMinY) sMinY = p.y
            if (p.y > sMaxY) sMaxY = p.y
        }
        if (sMaxX + threshold < eraserMinX ||
            sMinX - threshold > eraserMaxX ||
            sMaxY + threshold < eraserMinY ||
            sMinY - threshold > eraserMaxY
        ) {
            return false
        }

        if (pts.size == 1) {
            val p = pts.first()
            return eraserPoints.any { e -> hypot(e.x - p.x, e.y - p.y) <= threshold }
        }

        val thresholdSq = threshold * threshold
        for (e in eraserPoints) {
            if (e.x < sMinX - threshold || e.x > sMaxX + threshold ||
                e.y < sMinY - threshold || e.y > sMaxY + threshold
            ) {
                continue
            }
            for (i in 0 until pts.lastIndex) {
                val a = pts[i]
                val b = pts[i + 1]
                if (pointToSegmentDistanceSq(e.x, e.y, a.x, a.y, b.x, b.y) <= thresholdSq) {
                    return true
                }
            }
        }
        return false
    }

    private fun pointToSegmentDistanceSq(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val abLenSq = abx * abx + aby * aby
        if (abLenSq <= 1e-9f) {
            val dx = px - ax
            val dy = py - ay
            return dx * dx + dy * dy
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / abLenSq).coerceIn(0f, 1f)
        val projX = ax + t * abx
        val projY = ay + t * aby
        val dx = px - projX
        val dy = py - projY
        return dx * dx + dy * dy
    }
}
