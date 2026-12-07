package com.mewori.app.core.spen

import com.mewori.app.domain.model.DrawingStroke
import com.mewori.app.domain.model.PenToolType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure-Kotlin offline handwriting-to-text, symbol, and emoji recognizer (100% FOSS).
 * Works independently of system IMEs (compatible with SwiftKey, Gboard, Samsung Keyboard, etc.).
 */
object MeworiInkRecognizer {

    data class RecognitionResult(
        val text: String,
        val candidates: List<String> = emptyList(),
        val primaryConfidence: Float = 0f,
    )

    private data class Pt(val x: Float, val y: Float)

    private data class InkStroke(
        val points: List<Pt>,
        val minX: Float,
        val maxX: Float,
        val minY: Float,
        val maxY: Float,
        val length: Float,
    ) {
        val width: Float get() = (maxX - minX).coerceAtLeast(1e-5f)
        val height: Float get() = (maxY - minY).coerceAtLeast(1e-5f)
        val cx: Float get() = (minX + maxX) * 0.5f
        val cy: Float get() = (minY + maxY) * 0.5f
        val diag: Float get() = hypot(width, height)
    }

    private data class GlyphCluster(
        val strokes: List<InkStroke>,
        val minX: Float,
        val maxX: Float,
        val minY: Float,
        val maxY: Float,
        val diacriticTopCount: Int = 0,
        val hasTopDot: Boolean = false,
        val hasDoubleTop: Boolean = false,
        val hasBottomCedilla: Boolean = false,
    ) {
        val width: Float get() = (maxX - minX).coerceAtLeast(1e-5f)
        val height: Float get() = (maxY - minY).coerceAtLeast(1e-5f)
        val cx: Float get() = (minX + maxX) * 0.5f
        val cy: Float get() = (minY + maxY) * 0.5f
    }

    private data class ResampledGlyph(
        val pts: List<Pt>,
        val angles: List<Float>,
        val aspect: Float,
        val closed: Boolean,
        val strokeCount: Int,
        val startRelX: Float,
        val startRelY: Float,
        val endRelX: Float,
        val endRelY: Float,
    )

    private data class GlyphTemplate(
        val label: String,
        val strokeCount: Int,
        val feature: ResampledGlyph,
        val reversedFeature: ResampledGlyph? = null,
        val isLetter: Boolean = false,
        val isDigit: Boolean = false,
        val isUpper: Boolean = false,
        val isSymbol: Boolean = false,
    )

    private const val RESAMPLE_N = 24

    private fun arcPts(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float,
        endDeg: Float,
        steps: Int = 18,
    ): List<Pt> {
        return List(steps + 1) { i ->
            val t = i.toFloat() / steps
            val rad = (startDeg + (endDeg - startDeg) * t) * (PI.toFloat() / 180f)
            Pt(cx + rx * cos(rad), cy + ry * sin(rad))
        }
    }

    private fun poly(vararg pairs: Pair<Float, Float>): List<Pt> = pairs.map { Pt(it.first, it.second) }

    private fun buildFeature(strokes: List<List<Pt>>): ResampledGlyph {
        val allRaw = ArrayList<Pt>()
        strokes.forEach { s ->
            if (s.isNotEmpty()) {
                allRaw.addAll(s)
            }
        }
        if (allRaw.isEmpty()) {
            val zero = List(RESAMPLE_N) { Pt(0f, 0f) }
            return ResampledGlyph(zero, List(RESAMPLE_N) { 0f }, 1f, false, strokes.size, 0f, 0f, 0f, 0f)
        }

        // Per-stroke equal resampling proportional to stroke count
        val merged = ArrayList<Pt>(RESAMPLE_N + 4)
        val lengths = strokes.map { pathLength(it).coerceAtLeast(1e-4f) }
        val totalLen = lengths.sum().coerceAtLeast(1e-4f)
        var allocated = 0
        strokes.forEachIndexed { idx, s ->
            val count = if (idx == strokes.lastIndex) {
                (RESAMPLE_N - allocated).coerceAtLeast(2)
            } else {
                ((lengths[idx] / totalLen) * RESAMPLE_N).toInt().coerceAtLeast(2)
            }
            allocated += count
            merged.addAll(resampleStroke(s, count))
        }
        val finalPts = resampleStroke(merged, RESAMPLE_N)

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in finalPts) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        val w = (maxX - minX).coerceAtLeast(1e-4f)
        val h = (maxY - minY).coerceAtLeast(1e-4f)
        val scale = max(w, h)
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f

        val normalized = finalPts.map { Pt((it.x - cx) / scale, (it.y - cy) / scale) }
        val angles = List(normalized.size) { i ->
            val a = normalized[max(0, i - 1)]
            val b = normalized[min(normalized.lastIndex, i + 1)]
            atan2(b.y - a.y, b.x - a.x)
        }
        val first = allRaw.first()
        val last = allRaw.last()
        val closed = hypot(last.x - first.x, last.y - first.y) <= scale * 0.34f
        return ResampledGlyph(
            pts = normalized,
            angles = angles,
            aspect = (w / h).coerceIn(0.08f, 12f),
            closed = closed,
            strokeCount = strokes.size,
            startRelX = ((first.x - minX) / w).coerceIn(0f, 1f),
            startRelY = ((first.y - minY) / h).coerceIn(0f, 1f),
            endRelX = ((last.x - minX) / w).coerceIn(0f, 1f),
            endRelY = ((last.y - minY) / h).coerceIn(0f, 1f),
        )
    }

    private fun tpl(
        label: String,
        strokes: List<List<Pt>>,
        isLetter: Boolean = false,
        isDigit: Boolean = false,
        isUpper: Boolean = false,
        isSymbol: Boolean = false,
        allowReverse: Boolean = false,
    ): GlyphTemplate {
        val fwd = buildFeature(strokes)
        val rev = if (allowReverse && strokes.size == 1) {
            buildFeature(listOf(strokes.first().reversed()))
        } else {
            null
        }
        return GlyphTemplate(
            label = label,
            strokeCount = strokes.size,
            feature = fwd,
            reversedFeature = rev,
            isLetter = isLetter,
            isDigit = isDigit,
            isUpper = isUpper,
            isSymbol = isSymbol,
        )
    }

    private val templates: List<GlyphTemplate> by lazy {
        buildList {
            // Lowercase letters
            add(tpl("a", listOf(arcPts(0.5f, 0.55f, 0.35f, 0.35f, -35f, 320f) + poly(0.85f to 0.25f, 0.85f to 0.9f)), isLetter = true))
            add(tpl("a", listOf(poly(0.25f to 0.28f, 0.65f to 0.22f, 0.8f to 0.5f, 0.8f to 0.9f) + arcPts(0.5f, 0.68f, 0.3f, 0.22f, 0f, 350f)), isLetter = true))
            add(tpl("b", listOf(poly(0.2f to 0.05f, 0.2f to 0.9f) + arcPts(0.5f, 0.65f, 0.3f, 0.25f, 180f, 540f)), isLetter = true))
            add(tpl("c", listOf(arcPts(0.55f, 0.5f, 0.35f, 0.4f, -45f, -315f)), isLetter = true, allowReverse = true))
            add(tpl("d", listOf(arcPts(0.45f, 0.65f, 0.3f, 0.25f, -20f, 320f) + poly(0.75f to 0.05f, 0.75f to 0.9f)), isLetter = true))
            add(tpl("e", listOf(poly(0.2f to 0.52f, 0.8f to 0.52f) + arcPts(0.5f, 0.52f, 0.32f, 0.38f, 0f, -315f)), isLetter = true))
            add(tpl("f", listOf(arcPts(0.65f, 0.22f, 0.2f, 0.16f, -30f, -180f) + poly(0.45f to 0.22f, 0.45f to 0.95f), poly(0.2f to 0.5f, 0.7f to 0.5f)), isLetter = true))
            add(tpl("g", listOf(arcPts(0.5f, 0.35f, 0.3f, 0.28f, -25f, 325f) + poly(0.8f to 0.12f, 0.8f to 0.82f) + arcPts(0.5f, 0.82f, 0.3f, 0.16f, 0f, 165f)), isLetter = true))
            add(tpl("h", listOf(poly(0.2f to 0.05f, 0.2f to 0.92f), arcPts(0.5f, 0.55f, 0.28f, 0.22f, 180f, 360f) + poly(0.78f to 0.55f, 0.78f to 0.92f)), isLetter = true))
            add(tpl("h", listOf(poly(0.2f to 0.05f, 0.2f to 0.92f, 0.2f to 0.55f) + arcPts(0.5f, 0.55f, 0.28f, 0.22f, 180f, 360f) + poly(0.78f to 0.55f, 0.78f to 0.92f)), isLetter = true))
            add(tpl("k", listOf(poly(0.22f to 0.05f, 0.22f to 0.92f), poly(0.75f to 0.35f, 0.25f to 0.62f, 0.78f to 0.92f)), isLetter = true))
            add(tpl("l", listOf(poly(0.5f to 0.05f, 0.5f to 0.95f)), isLetter = true))
            add(tpl("m", listOf(poly(0.1f to 0.9f, 0.1f to 0.3f) + arcPts(0.3f, 0.42f, 0.2f, 0.18f, 180f, 360f) + poly(0.5f to 0.42f, 0.5f to 0.9f, 0.5f to 0.42f) + arcPts(0.7f, 0.42f, 0.2f, 0.18f, 180f, 360f) + poly(0.9f to 0.42f, 0.9f to 0.9f)), isLetter = true))
            add(tpl("n", listOf(poly(0.2f to 0.9f, 0.2f to 0.3f) + arcPts(0.5f, 0.45f, 0.3f, 0.22f, 180f, 360f) + poly(0.8f to 0.45f, 0.8f to 0.9f)), isLetter = true))
            add(tpl("o", listOf(arcPts(0.5f, 0.5f, 0.38f, 0.38f, -90f, 270f)), isLetter = true, allowReverse = true))
            add(tpl("p", listOf(poly(0.22f to 0.2f, 0.22f to 0.95f), arcPts(0.52f, 0.42f, 0.3f, 0.24f, -160f, 175f)), isLetter = true))
            add(tpl("p", listOf(poly(0.22f to 0.95f, 0.22f to 0.2f) + arcPts(0.52f, 0.42f, 0.3f, 0.24f, -180f, 180f)), isLetter = true))
            add(tpl("q", listOf(arcPts(0.45f, 0.42f, 0.3f, 0.24f, 0f, -355f) + poly(0.75f to 0.22f, 0.75f to 0.95f, 0.92f to 0.82f)), isLetter = true))
            add(tpl("r", listOf(poly(0.25f to 0.25f, 0.25f to 0.9f, 0.25f to 0.48f) + arcPts(0.55f, 0.48f, 0.28f, 0.22f, 180f, 320f)), isLetter = true))
            add(tpl("s", listOf(arcPts(0.5f, 0.33f, 0.28f, 0.2f, -30f, -250f) + arcPts(0.5f, 0.68f, 0.28f, 0.2f, -100f, 155f)), isLetter = true))
            add(tpl("t", listOf(poly(0.48f to 0.1f, 0.48f to 0.88f, 0.68f to 0.9f), poly(0.22f to 0.38f, 0.76f to 0.38f)), isLetter = true))
            add(tpl("u", listOf(poly(0.2f to 0.22f, 0.2f to 0.72f) + arcPts(0.5f, 0.72f, 0.3f, 0.22f, 180f, 0f) + poly(0.8f to 0.22f, 0.8f to 0.9f)), isLetter = true))
            add(tpl("v", listOf(poly(0.15f to 0.22f, 0.5f to 0.9f, 0.85f to 0.22f)), isLetter = true))
            add(tpl("w", listOf(poly(0.1f to 0.22f, 0.3f to 0.9f, 0.5f to 0.42f, 0.7f to 0.9f, 0.9f to 0.22f)), isLetter = true))
            add(tpl("x", listOf(poly(0.18f to 0.2f, 0.82f to 0.88f), poly(0.82f to 0.2f, 0.18f to 0.88f)), isLetter = true))
            add(tpl("y", listOf(poly(0.2f to 0.2f, 0.5f to 0.6f), poly(0.82f to 0.2f, 0.32f to 0.95f)), isLetter = true))
            add(tpl("y", listOf(poly(0.2f to 0.2f, 0.2f to 0.58f, 0.78f to 0.58f, 0.78f to 0.2f, 0.78f to 0.85f) + arcPts(0.5f, 0.85f, 0.28f, 0.14f, 0f, 165f)), isLetter = true))
            add(tpl("z", listOf(poly(0.2f to 0.25f, 0.82f to 0.25f, 0.18f to 0.85f, 0.84f to 0.85f)), isLetter = true))

            // Uppercase letters
            add(tpl("A", listOf(poly(0.15f to 0.92f, 0.5f to 0.08f, 0.85f to 0.92f), poly(0.28f to 0.62f, 0.72f to 0.62f)), isLetter = true, isUpper = true))
            add(tpl("A", listOf(poly(0.15f to 0.92f, 0.5f to 0.08f), poly(0.5f to 0.08f, 0.85f to 0.92f), poly(0.28f to 0.62f, 0.72f to 0.62f)), isLetter = true, isUpper = true))
            add(tpl("B", listOf(poly(0.22f to 0.08f, 0.22f to 0.92f), poly(0.22f to 0.08f) + arcPts(0.45f, 0.29f, 0.32f, 0.21f, -90f, 90f) + poly(0.22f to 0.5f) + arcPts(0.48f, 0.71f, 0.35f, 0.21f, -90f, 90f) + poly(0.22f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("D", listOf(poly(0.22f to 0.08f, 0.22f to 0.92f), poly(0.22f to 0.08f) + arcPts(0.42f, 0.5f, 0.4f, 0.42f, -90f, 90f) + poly(0.22f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("E", listOf(poly(0.75f to 0.1f, 0.22f to 0.1f, 0.22f to 0.9f, 0.78f to 0.9f), poly(0.22f to 0.5f, 0.65f to 0.5f)), isLetter = true, isUpper = true))
            add(tpl("E", listOf(poly(0.22f to 0.1f, 0.22f to 0.9f), poly(0.22f to 0.1f, 0.78f to 0.1f), poly(0.22f to 0.5f, 0.65f to 0.5f), poly(0.22f to 0.9f, 0.78f to 0.9f)), isLetter = true, isUpper = true))
            add(tpl("F", listOf(poly(0.76f to 0.1f, 0.22f to 0.1f, 0.22f to 0.92f), poly(0.22f to 0.5f, 0.66f to 0.5f)), isLetter = true, isUpper = true))
            add(tpl("G", listOf(arcPts(0.5f, 0.5f, 0.36f, 0.4f, -35f, -355f) + poly(0.86f to 0.55f, 0.56f to 0.55f)), isLetter = true, isUpper = true))
            add(tpl("H", listOf(poly(0.2f to 0.08f, 0.2f to 0.92f), poly(0.8f to 0.08f, 0.8f to 0.92f), poly(0.2f to 0.5f, 0.8f to 0.5f)), isLetter = true, isUpper = true))
            add(tpl("J", listOf(poly(0.7f to 0.08f, 0.7f to 0.72f) + arcPts(0.45f, 0.72f, 0.25f, 0.2f, 0f, 170f)), isLetter = true, isUpper = true))
            add(tpl("K", listOf(poly(0.2f to 0.08f, 0.2f to 0.92f), poly(0.78f to 0.1f, 0.22f to 0.5f, 0.8f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("L", listOf(poly(0.24f to 0.08f, 0.24f to 0.9f, 0.8f to 0.9f)), isLetter = true, isUpper = true))
            add(tpl("M", listOf(poly(0.12f to 0.92f, 0.22f to 0.1f, 0.5f to 0.6f, 0.78f to 0.1f, 0.88f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("N", listOf(poly(0.18f to 0.92f, 0.18f to 0.1f, 0.82f to 0.92f, 0.82f to 0.1f)), isLetter = true, isUpper = true))
            add(tpl("P", listOf(poly(0.24f to 0.08f, 0.24f to 0.92f), poly(0.24f to 0.08f) + arcPts(0.45f, 0.3f, 0.32f, 0.22f, -90f, 90f) + poly(0.24f to 0.52f)), isLetter = true, isUpper = true))
            add(tpl("Q", listOf(arcPts(0.5f, 0.48f, 0.36f, 0.38f, -90f, 270f), poly(0.58f to 0.65f, 0.88f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("R", listOf(poly(0.24f to 0.08f, 0.24f to 0.92f), poly(0.24f to 0.08f) + arcPts(0.45f, 0.3f, 0.32f, 0.22f, -90f, 90f) + poly(0.24f to 0.52f, 0.8f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("T", listOf(poly(0.14f to 0.1f, 0.86f to 0.1f), poly(0.5f to 0.1f, 0.5f to 0.92f)), isLetter = true, isUpper = true))
            add(tpl("U", listOf(poly(0.2f to 0.1f, 0.2f to 0.68f) + arcPts(0.5f, 0.68f, 0.3f, 0.24f, 180f, 0f) + poly(0.8f to 0.1f)), isLetter = true, isUpper = true))
            add(tpl("Y", listOf(poly(0.18f to 0.1f, 0.5f to 0.52f, 0.82f to 0.1f), poly(0.5f to 0.52f, 0.5f to 0.92f)), isLetter = true, isUpper = true))

            // Digits
            add(tpl("0", listOf(arcPts(0.5f, 0.5f, 0.32f, 0.42f, -90f, 270f)), isDigit = true, allowReverse = true))
            add(tpl("1", listOf(poly(0.35f to 0.24f, 0.55f to 0.08f, 0.55f to 0.92f)), isDigit = true))
            add(tpl("1", listOf(poly(0.5f to 0.08f, 0.5f to 0.92f)), isDigit = true))
            add(tpl("2", listOf(arcPts(0.5f, 0.3f, 0.28f, 0.2f, -155f, 35f) + poly(0.2f to 0.88f, 0.82f to 0.88f)), isDigit = true))
            add(tpl("3", listOf(arcPts(0.46f, 0.3f, 0.28f, 0.2f, -145f, 90f) + arcPts(0.46f, 0.7f, 0.3f, 0.22f, -90f, 145f)), isDigit = true))
            add(tpl("4", listOf(poly(0.65f to 0.08f, 0.18f to 0.64f, 0.85f to 0.64f), poly(0.65f to 0.08f, 0.65f to 0.92f)), isDigit = true))
            add(tpl("4", listOf(poly(0.25f to 0.1f, 0.25f to 0.58f, 0.82f to 0.58f), poly(0.7f to 0.1f, 0.7f to 0.92f)), isDigit = true))
            add(tpl("5", listOf(poly(0.78f to 0.1f, 0.26f to 0.1f, 0.24f to 0.44f) + arcPts(0.48f, 0.68f, 0.32f, 0.24f, -120f, 145f)), isDigit = true))
            add(tpl("6", listOf(arcPts(0.52f, 0.22f, 0.26f, 0.14f, -35f, -180f) + poly(0.22f to 0.65f) + arcPts(0.5f, 0.68f, 0.28f, 0.24f, 180f, -180f)), isDigit = true))
            add(tpl("7", listOf(poly(0.18f to 0.1f, 0.82f to 0.1f, 0.36f to 0.92f)), isDigit = true))
            add(tpl("8", listOf(arcPts(0.5f, 0.3f, 0.24f, 0.2f, 90f, -270f) + arcPts(0.5f, 0.7f, 0.28f, 0.22f, -90f, 270f)), isDigit = true))
            add(tpl("9", listOf(arcPts(0.5f, 0.32f, 0.28f, 0.22f, 0f, -355f) + poly(0.78f to 0.32f, 0.72f to 0.92f)), isDigit = true))

            // Punctuation & operators
            add(tpl("?", listOf(arcPts(0.48f, 0.28f, 0.26f, 0.2f, -160f, 75f) + poly(0.48f to 0.68f), poly(0.48f to 0.86f, 0.48f to 0.92f)), isSymbol = true))
            add(tpl("!", listOf(poly(0.5f to 0.08f, 0.5f to 0.68f), poly(0.5f to 0.85f, 0.5f to 0.92f)), isSymbol = true))
            add(tpl("+", listOf(poly(0.5f to 0.18f, 0.5f to 0.82f), poly(0.18f to 0.5f, 0.82f to 0.5f)), isSymbol = true))
            add(tpl("=", listOf(poly(0.18f to 0.36f, 0.82f to 0.36f), poly(0.18f to 0.64f, 0.82f to 0.64f)), isSymbol = true))
            add(tpl("-", listOf(poly(0.12f to 0.5f, 0.88f to 0.5f)), isSymbol = true))

            // Shapes & Emojis
            add(tpl("✓", listOf(poly(0.15f to 0.55f, 0.38f to 0.85f, 0.88f to 0.15f)), isSymbol = true))
            add(
                tpl(
                    "❤️",
                    listOf(
                        poly(0.5f to 0.35f) +
                            arcPts(0.32f, 0.28f, 0.18f, 0.18f, 0f, -180f) +
                            poly(0.5f to 0.9f, 0.86f to 0.28f) +
                            arcPts(0.68f, 0.28f, 0.18f, 0.18f, 0f, -180f),
                    ),
                    isSymbol = true,
                    allowReverse = true,
                ),
            )
            add(
                tpl(
                    "❤️",
                    listOf(
                        poly(0.5f to 0.34f, 0.32f to 0.14f, 0.14f to 0.34f, 0.5f to 0.9f),
                        poly(0.5f to 0.34f, 0.68f to 0.14f, 0.86f to 0.34f, 0.5f to 0.9f),
                    ),
                    isSymbol = true,
                ),
            )
            add(
                tpl(
                    "⭐",
                    listOf(
                        poly(
                            0.5f to 0.08f,
                            0.22f to 0.9f,
                            0.9f to 0.38f,
                            0.1f to 0.38f,
                            0.78f to 0.9f,
                            0.5f to 0.08f,
                        ),
                    ),
                    isSymbol = true,
                    allowReverse = true,
                ),
            )
            add(
                tpl(
                    "→",
                    listOf(poly(0.12f to 0.5f, 0.88f to 0.5f), poly(0.66f to 0.26f, 0.88f to 0.5f, 0.66f to 0.74f)),
                    isSymbol = true,
                ),
            )
            add(
                tpl(
                    "→",
                    listOf(poly(0.12f to 0.5f, 0.88f to 0.5f, 0.66f to 0.26f, 0.88f to 0.5f, 0.66f to 0.74f)),
                    isSymbol = true,
                ),
            )
            add(
                tpl(
                    "←",
                    listOf(poly(0.88f to 0.5f, 0.12f to 0.5f), poly(0.34f to 0.26f, 0.12f to 0.5f, 0.34f to 0.74f)),
                    isSymbol = true,
                ),
            )
            add(
                tpl(
                    "↑",
                    listOf(poly(0.5f to 0.88f, 0.5f to 0.12f), poly(0.26f to 0.34f, 0.5f to 0.12f, 0.74f to 0.34f)),
                    isSymbol = true,
                ),
            )
            add(
                tpl(
                    "↓",
                    listOf(poly(0.5f to 0.12f, 0.5f to 0.88f), poly(0.26f to 0.66f, 0.5f to 0.88f, 0.74f to 0.66f)),
                    isSymbol = true,
                ),
            )
            add(
                tpl(
                    "△",
                    listOf(poly(0.5f to 0.12f, 0.12f to 0.88f, 0.88f to 0.88f, 0.5f to 0.12f)),
                    isSymbol = true,
                    allowReverse = true,
                ),
            )
            add(
                tpl(
                    "□",
                    listOf(poly(0.14f to 0.14f, 0.86f to 0.14f, 0.86f to 0.86f, 0.14f to 0.86f, 0.14f to 0.14f)),
                    isSymbol = true,
                    allowReverse = true,
                ),
            )
        }
    }

    /**
     * Recognizes handwriting strokes in isotropic coordinates and returns recognized text plus
     * top alternative interpretations so users can tap a chip if a letter/symbol is ambiguous.
     */
    fun recognize(
        strokes: List<DrawingStroke>,
        aspectRatio: Float = 1f,
    ): RecognitionResult {
        val ratio = aspectRatio.coerceIn(0.2f, 5f)
        val rawInk = strokes.mapNotNull { stroke ->
            if (stroke.tool == PenToolType.ERASER || stroke.points.isEmpty()) return@mapNotNull null
            val pts = stroke.points.map { Pt(it.x * ratio, it.y) }
            toInkStroke(pts)
        }
        if (rawInk.isEmpty()) return RecognitionResult(text = "")

        val lineGroups = groupIntoLines(rawInk)
        val primaryLines = ArrayList<String>(lineGroups.size)
        val altPool = LinkedHashSet<String>()

        lineGroups.forEach { lineStrokes ->
            val glyphs = clusterGlyphs(lineStrokes)
            if (glyphs.isEmpty()) return@forEach

            val avgGlyphW = glyphs.map { it.width }.sorted().let { it[it.size / 2] }.coerceAtLeast(0.02f)
            val lineMedianH = glyphs.map { it.height }.sorted().let { it[it.size / 2] }.coerceAtLeast(0.03f)
            val spaceThreshold = max(avgGlyphW * 0.72f, lineMedianH * 0.52f)

            val classified = glyphs.mapIndexed { idx, glyph ->
                classifyGlyph(glyph, lineMedianH, glyphs.size == 1 && lineGroups.size == 1)
            }

            // Contextual disambiguation within line (digits vs letters, lowercase l vs I)
            val resolvedChars = ArrayList<String>(classified.size)
            for (i in classified.indices) {
                val cur = classified[i]
                var chosen = cur.first().first
                val hasDigitNeighbor = (i > 0 && classified[i - 1].first().first.all { it.isDigit() }) ||
                    (i + 1 < classified.size && classified[i + 1].first().first.all { it.isDigit() })
                if (hasDigitNeighbor) {
                    val digitAlt = cur.firstOrNull { (lbl, score) ->
                        lbl.length == 1 && lbl[0].isDigit() && score <= cur.first().second + 0.14f
                    }
                    if (digitAlt != null) {
                        chosen = digitAlt.first
                    }
                } else if (chosen == "1" && !hasDigitNeighbor && cur.any { it.first == "l" || it.first == "I" }) {
                    val g = glyphs[i]
                    chosen = if (g.height >= lineMedianH * 1.15f && i == 0) "I" else "l"
                }
                resolvedChars += chosen
            }

            val lineBuilder = StringBuilder()
            for (i in glyphs.indices) {
                if (i > 0) {
                    val gap = glyphs[i].minX - glyphs[i - 1].maxX
                    val prevSym = resolvedChars[i - 1]
                    val curSym = resolvedChars[i]
                    val attachDirectly = curSym in setOf(".", ",", "!", "?", ":") ||
                        (prevSym == " " || curSym == " ")
                    if (gap > spaceThreshold && !attachDirectly) {
                        lineBuilder.append(' ')
                    }
                }
                lineBuilder.append(resolvedChars[i])
            }
            val lineText = lineBuilder.toString().trim()
            if (lineText.isNotEmpty()) {
                primaryLines += lineText
            }

            // Build meaningful single-glyph or last-word candidate chips
            if (glyphs.size == 1) {
                classified[0].take(4).forEach { altPool.add(it.first) }
            } else {
                val lastIdx = classified.lastIndex
                val prefix = primaryLines.lastOrNull()?.dropLast(resolvedChars[lastIdx].length) ?: ""
                classified[lastIdx].take(3).forEach { (altLbl, _) ->
                    altPool.add(prefix + altLbl)
                }
            }
        }

        val finalText = primaryLines.joinToString("\n").trim()
        val candidates = altPool
            .filter { it.isNotBlank() && it != finalText }
            .take(3)
        return RecognitionResult(
            text = finalText,
            candidates = listOf(finalText).filter { it.isNotEmpty() } + candidates,
            primaryConfidence = if (finalText.isNotEmpty()) 0.85f else 0f,
        )
    }

    private fun toInkStroke(pts: List<Pt>): InkStroke {
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in pts) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        return InkStroke(
            points = pts,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
            length = pathLength(pts),
        )
    }

    private fun groupIntoLines(strokes: List<InkStroke>): List<List<InkStroke>> {
        val maxH = strokes.maxOf { it.height }.coerceAtLeast(0.03f)
        val significant = strokes.filter { it.height >= maxH * 0.3f }
        val medianH = if (significant.isNotEmpty()) {
            significant.map { it.height }.sorted().let { it[it.size / 2] }
        } else {
            maxH
        }.coerceAtLeast(0.03f)

        val bodyStrokes = strokes.filter { it.diag >= medianH * 0.35f }.sortedBy { it.cy }
        val smallMarks = strokes.filter { it.diag < medianH * 0.35f }
        val lines = ArrayList<MutableList<InkStroke>>()
        val lineBounds = ArrayList<Pair<Float, Float>>() // minY..maxY

        for (s in bodyStrokes) {
            var targetIdx = -1
            var bestDist = Float.POSITIVE_INFINITY
            for (i in lines.indices) {
                val (lMinY, lMaxY) = lineBounds[i]
                val overlap = min(s.maxY, lMaxY) - max(s.minY, lMinY)
                val centerDist = abs(s.cy - ((lMinY + lMaxY) * 0.5f))
                if (overlap > -medianH * 0.35f && centerDist < medianH * 1.15f && centerDist < bestDist) {
                    bestDist = centerDist
                    targetIdx = i
                }
            }
            if (targetIdx >= 0) {
                lines[targetIdx].add(s)
                val (lMinY, lMaxY) = lineBounds[targetIdx]
                lineBounds[targetIdx] = min(lMinY, s.minY) to max(lMaxY, s.maxY)
            } else {
                lines += mutableListOf(s)
                lineBounds += s.minY to s.maxY
            }
        }

        val horizPad = medianH * 0.35f
        for (m in smallMarks) {
            var targetIdx = -1
            var bestDist = Float.POSITIVE_INFINITY
            for (i in lines.indices) {
                val (lMinY, lMaxY) = lineBounds[i]
                val hasHorizCompanion = lines[i].any { b ->
                    m.cx in (b.minX - horizPad)..(b.maxX + horizPad)
                }
                val fitsVertical = if (hasHorizCompanion) {
                    m.cy >= lMinY - medianH * 0.85f && m.cy <= lMaxY + medianH * 0.65f
                } else {
                    m.cy >= lMinY - medianH * 0.25f && m.cy <= lMaxY + medianH * 0.25f
                }
                if (fitsVertical) {
                    val dist = abs(m.cy - ((lMinY + lMaxY) * 0.5f))
                    if (dist < bestDist) {
                        bestDist = dist
                        targetIdx = i
                    }
                }
            }
            if (targetIdx >= 0) {
                lines[targetIdx].add(m)
            } else {
                lines += mutableListOf(m)
                lineBounds += m.minY to m.maxY
            }
        }

        return lines.sortedBy { group -> group.minOf { it.minY } }
    }

    private fun clusterGlyphs(lineStrokes: List<InkStroke>): List<GlyphCluster> {
        val sorted = lineStrokes.sortedWith(
            compareBy<InkStroke> { it.minX }.thenByDescending { it.height },
        )
        val rawGroups = ArrayList<MutableList<InkStroke>>()
        val groupXBounds = ArrayList<Pair<Float, Float>>()

        for (s in sorted) {
            var matchIdx = -1
            for (i in rawGroups.indices) {
                val (gMinX, gMaxX) = groupXBounds[i]
                val gW = (gMaxX - gMinX).coerceAtLeast(1e-4f)
                val sW = s.width.coerceAtLeast(1e-4f)
                val groupMaxH = rawGroups[i].maxOf { it.height }
                val overlap = min(gMaxX, s.maxX) - max(gMinX, s.minX)
                val minW = min(gW, sW)
                val pad = max(min(gW, sW) * 0.2f, max(groupMaxH, s.height) * 0.22f)
                val isSmallMarkForGroup = s.diag < max(gW, groupMaxH) * 0.55f &&
                    s.cx in (gMinX - pad)..(gMaxX + pad)
                val groupIsSmallMarkForS = rawGroups[i].all { it.diag < max(sW, s.height) * 0.55f } &&
                    rawGroups[i].all { it.cx in (s.minX - pad)..(s.maxX + pad) }
                if (overlap >= minW * 0.25f || isSmallMarkForGroup || groupIsSmallMarkForS) {
                    matchIdx = i
                    break
                }
            }
            if (matchIdx >= 0) {
                rawGroups[matchIdx].add(s)
                val (gMinX, gMaxX) = groupXBounds[matchIdx]
                groupXBounds[matchIdx] = min(gMinX, s.minX) to max(gMaxX, s.maxX)
            } else {
                rawGroups += mutableListOf(s)
                groupXBounds += s.minX to s.maxX
            }
        }

        // Convert each group to GlyphCluster and detect diacritics (dots / umlaut / cedilla)
        return rawGroups.map { group ->
            val primary = group.maxBy { it.diag }
            val enclosedCount = group.count { s ->
                s !== primary &&
                    s.minX >= primary.minX && s.maxX <= primary.maxX &&
                    s.minY >= primary.minY && s.maxY <= primary.maxY
            }
            val topMarks: List<InkStroke>
            val bottomMarks: List<InkStroke>
            val baseStrokes: List<InkStroke>
            if (enclosedCount >= 2) {
                topMarks = emptyList()
                bottomMarks = emptyList()
                baseStrokes = group
            } else {
                topMarks = group.filter { s ->
                    s !== primary &&
                        s.cy < primary.minY + primary.height * 0.12f &&
                        s.diag < primary.diag * 0.55f
                }
                bottomMarks = group.filter { s ->
                    s !== primary &&
                        s.cy > primary.maxY - primary.height * 0.12f &&
                        s.diag < primary.diag * 0.52f &&
                        s.height < primary.height * 0.45f
                }
                baseStrokes = if (topMarks.isNotEmpty() || bottomMarks.isNotEmpty()) {
                    val excluded = (topMarks + bottomMarks).toSet()
                    val kept = group.filterNot { it in excluded }
                    if (kept.isNotEmpty()) kept else group
                } else {
                    group
                }
            }

            val refW = max(primary.width, primary.height * 0.45f)
            val hasTopDot = topMarks.size == 1 && topMarks.first().width < refW * 0.65f
            val hasDoubleTop = topMarks.size >= 2 ||
                (topMarks.size == 1 && topMarks.first().width >= refW * 0.65f && primary.height > topMarks.first().height * 2.2f)
            val hasBottomCedilla = bottomMarks.isNotEmpty()

            GlyphCluster(
                strokes = baseStrokes,
                minX = group.minOf { it.minX },
                maxX = group.maxOf { it.maxX },
                minY = group.minOf { it.minY },
                maxY = group.maxOf { it.maxY },
                diacriticTopCount = topMarks.size,
                hasTopDot = hasTopDot,
                hasDoubleTop = hasDoubleTop,
                hasBottomCedilla = hasBottomCedilla,
            )
        }
    }

    private fun classifyGlyph(
        cluster: GlyphCluster,
        lineMedianH: Float,
        isIsolatedSingleGlyph: Boolean,
    ): List<Pair<String, Float>> {
        val mainStrokes = cluster.strokes
        val single = mainStrokes.singleOrNull()

        // Tiny punctuation dots / commas / dashes fast-path
        if (single != null && mainStrokes.size == 1) {
            val diagRatio = single.diag / lineMedianH.coerceAtLeast(1e-4f)
            if (diagRatio < 0.28f && !cluster.hasTopDot && !cluster.hasDoubleTop) {
                return if (single.height > single.width * 1.4f) {
                    listOf("," to 0.1f, "." to 0.25f)
                } else if (single.width > single.height * 2.1f) {
                    listOf("-" to 0.1f, "." to 0.35f)
                } else {
                    listOf("." to 0.1f, "," to 0.28f)
                }
            }
            // Pure horizontal dash
            if (single.width > single.height * 3.2f && single.width >= lineMedianH * 0.35f) {
                return listOf("-" to 0.08f, "—" to 0.3f)
            }
            // Pure vertical single stroke -> i/ı/İ/l/1/I
            if (single.height > single.width * 3.2f && single.height >= lineMedianH * 0.45f) {
                return when {
                    cluster.hasTopDot -> listOf(
                        (if (cluster.height >= lineMedianH * 1.15f) "İ" else "i") to 0.08f,
                        (if (cluster.height >= lineMedianH * 1.15f) "i" else "İ") to 0.16f,
                        "l" to 0.35f,
                    )
                    cluster.height < lineMedianH * 0.8f -> listOf("ı" to 0.12f, "i" to 0.2f, "l" to 0.24f)
                    else -> listOf("l" to 0.1f, "1" to 0.18f, "I" to 0.2f, "ı" to 0.28f)
                }
            }
        }

        // Smiley emoji special detector: big outer circle enclosing >= 2 internal strokes
        if (cluster.strokes.size >= 3) {
            val largest = cluster.strokes.maxByOrNull { it.diag }
            if (largest != null) {
                val enclosed = cluster.strokes.count { s ->
                    s !== largest &&
                        s.minX >= largest.minX && s.maxX <= largest.maxX &&
                        s.minY >= largest.minY && s.maxY <= largest.maxY
                }
                if (enclosed >= 2 && largest.diag > lineMedianH * 0.8f) {
                    return listOf("😊" to 0.06f, "o" to 0.55f)
                }
            }
        }

        val queryFeature = buildFeature(mainStrokes.map { it.points })
        val scores = HashMap<String, Float>()

        for (tpl in templates) {
            // Skip unrelated diacritic templates or impossible stroke counts
            val strokeDiff = abs(tpl.strokeCount - mainStrokes.size)
            if (strokeDiff > 2) continue
            if (tpl.isSymbol && !isIsolatedSingleGlyph && tpl.label in setOf("❤️", "⭐", "△", "□")) {
                // Still allow inline icons/emojis but give slight bias to text unless shape matches tightly
            }

            var dist = featureDistance(queryFeature, tpl.feature)
            if (tpl.reversedFeature != null) {
                dist = min(dist, featureDistance(queryFeature, tpl.reversedFeature))
            }

            // Penalties for structural mismatch
            dist += strokeDiff * 0.11f
            val aspectDiff = abs(kotlin.math.ln(queryFeature.aspect / tpl.feature.aspect))
            dist += aspectDiff * 0.22f
            if (queryFeature.closed != tpl.feature.closed) {
                dist += 0.14f
            }
            if (tpl.isSymbol && !isIsolatedSingleGlyph && tpl.label in setOf("❤️", "⭐", "△", "□")) {
                dist += 0.05f
            }

            val finalLabel = applyTurkishDiacritic(tpl.label, cluster, lineMedianH)
            val prev = scores[finalLabel]
            if (prev == null || dist < prev) {
                scores[finalLabel] = dist
            }
        }

        // If diacritic clearly attached, prioritize Turkish character form
        if (cluster.hasTopDot && !scores.containsKey("i") && !scores.containsKey("İ")) {
            scores["i"] = 0.26f
        }

        return scores.entries
            .sortedBy { it.value }
            .map { it.key to it.value }
            .ifEmpty { listOf("?" to 1f) }
    }

    private fun applyTurkishDiacritic(
        baseLabel: String,
        cluster: GlyphCluster,
        lineMedianH: Float,
    ): String {
        val isTall = cluster.height >= lineMedianH * 1.15f
        return when {
            cluster.hasDoubleTop -> when (baseLabel.lowercase()) {
                "o" -> if (isTall || baseLabel == "O") "Ö" else "ö"
                "u" -> if (isTall || baseLabel == "U") "Ü" else "ü"
                "g" -> if (isTall || baseLabel == "G") "Ğ" else "ğ"
                else -> baseLabel
            }
            cluster.hasTopDot -> when (baseLabel.lowercase()) {
                "l", "1", "i", "ı" -> if (isTall) "İ" else "i"
                "g" -> if (isTall || baseLabel == "G") "Ğ" else "ğ"
                "o" -> if (isTall || baseLabel == "O") "Ö" else "ö"
                "u" -> if (isTall || baseLabel == "U") "Ü" else "ü"
                else -> baseLabel
            }
            cluster.hasBottomCedilla -> when (baseLabel.lowercase()) {
                "c" -> if (isTall || baseLabel == "C") "Ç" else "ç"
                "s" -> if (isTall || baseLabel == "S") "Ş" else "ş"
                else -> baseLabel
            }
            baseLabel == "o" || baseLabel == "0" -> {
                if (cluster.height >= lineMedianH * 1.15f) "O" else "o"
            }
            else -> baseLabel
        }
    }

    private fun featureDistance(a: ResampledGlyph, b: ResampledGlyph): Float {
        var posSum = 0f
        var dirSum = 0f
        val n = min(a.pts.size, b.pts.size)
        for (i in 0 until n) {
            val dx = a.pts[i].x - b.pts[i].x
            val dy = a.pts[i].y - b.pts[i].y
            posSum += hypot(dx, dy)

            val cosD = cos(a.angles[i]) - cos(b.angles[i])
            val sinD = sin(a.angles[i]) - sin(b.angles[i])
            dirSum += hypot(cosD, sinD)
        }
        val endpointDist = hypot(a.startRelX - b.startRelX, a.startRelY - b.startRelY) +
            hypot(a.endRelX - b.endRelX, a.endRelY - b.endRelY)
        return (posSum / n) * 0.62f + (dirSum / n) * 0.26f + endpointDist * 0.12f
    }

    private fun pathLength(pts: List<Pt>): Float {
        var len = 0f
        for (i in 1 until pts.size) {
            len += hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
        }
        return len
    }

    private fun resampleStroke(points: List<Pt>, n: Int): List<Pt> {
        if (points.size <= 1) {
            val p = points.firstOrNull() ?: Pt(0f, 0f)
            return List(n) { p }
        }
        val src = points.toMutableList()
        val totalLen = pathLength(src)
        if (totalLen <= 1e-6f) {
            return List(n) { src.first() }
        }
        val step = totalLen / (n - 1).coerceAtLeast(1)
        var d = 0f
        val out = ArrayList<Pt>(n)
        out.add(src.first())
        var i = 1
        while (i < src.size && out.size < n) {
            val prev = src[i - 1]
            val curr = src[i]
            val segLen = hypot(curr.x - prev.x, curr.y - prev.y)
            if (d + segLen >= step) {
                val t = (step - d) / segLen.coerceAtLeast(1e-6f)
                val q = Pt(prev.x + t * (curr.x - prev.x), prev.y + t * (curr.y - prev.y))
                out.add(q)
                src.add(i, q)
                d = 0f
                i++
            } else {
                d += segLen
                i++
            }
        }
        while (out.size < n) {
            out.add(src.last())
        }
        return out
    }
}
