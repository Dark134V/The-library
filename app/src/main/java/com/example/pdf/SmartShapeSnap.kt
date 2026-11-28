package com.example.pdf

import com.example.data.local.InkShapeType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

@Serializable
data class NormPoint(val x: Float, val y: Float)

data class SnapResult(
    val shapeType: InkShapeType,
    val points: List<NormPoint>
)

object SmartShapeSnap {

    private val json = Json { ignoreUnknownKeys = true }

    fun encodePoints(points: List<NormPoint>): String = json.encodeToString(points)

    fun decodePoints(raw: String): List<NormPoint> = try {
        json.decodeFromString(raw)
    } catch (_: Exception) {
        emptyList()
    }

    fun processStroke(
        rawPoints: List<NormPoint>,
        horizontalLockMode: Boolean
    ): SnapResult {
        if (rawPoints.size < 3) {
            return SnapResult(InkShapeType.FREEHAND, rawPoints)
        }

        if (horizontalLockMode) {
            val avgY = rawPoints.map { it.y }.average().toFloat()
            val startX = rawPoints.first().x
            val endX = rawPoints.last().x
            return SnapResult(
                shapeType = InkShapeType.HORIZONTAL_HIGHLIGHTER,
                points = listOf(NormPoint(startX, avgY), NormPoint(endX, avgY))
            )
        }

        val minX = rawPoints.minOf { it.x }
        val maxX = rawPoints.maxOf { it.x }
        val minY = rawPoints.minOf { it.y }
        val maxY = rawPoints.maxOf { it.y }
        val width = (maxX - minX).coerceAtLeast(0.001f)
        val height = (maxY - minY).coerceAtLeast(0.001f)
        val diag = hypot(width, height)
        if (diag < 0.04f) {
            return SnapResult(InkShapeType.FREEHAND, rawPoints)
        }

        val start = rawPoints.first()
        val end = rawPoints.last()
        val closeDist = hypot(end.x - start.x, end.y - start.y)
        val isClosed = closeDist < diag * 0.28f

        if (isClosed && rawPoints.size >= 10) {
            val cx = (minX + maxX) / 2f
            val cy = (minY + maxY) / 2f
            val rx = width / 2f
            val ry = height / 2f

            // Check ellipse/circle fit error
            val radialErrors = rawPoints.map { p ->
                val nx = (p.x - cx) / rx.coerceAtLeast(0.001f)
                val ny = (p.y - cy) / ry.coerceAtLeast(0.001f)
                abs(hypot(nx, ny) - 1f)
            }
            val meanRadialError = radialErrors.average()

            // Check rectangle fit error (distance to closest bounding box edge)
            val rectErrors = rawPoints.map { p ->
                val dx = minOf(abs(p.x - minX), abs(p.x - maxX)) / width
                val dy = minOf(abs(p.y - minY), abs(p.y - maxY)) / height
                minOf(dx, dy)
            }
            val meanRectError = rectErrors.average()

            if (meanRadialError < 0.22 && meanRadialError <= meanRectError * 1.1) {
                val radius = if (abs(rx - ry) < maxOf(rx, ry) * 0.22f) {
                    (rx + ry) / 2f
                } else {
                    -1f
                }
                val finalRx = if (radius > 0f) radius else rx
                val finalRy = if (radius > 0f) radius else ry
                val circlePts = (0..36).map { i ->
                    val angle = (i / 36.0) * 2.0 * PI
                    NormPoint(
                        x = (cx + finalRx * cos(angle)).toFloat(),
                        y = (cy + finalRy * sin(angle)).toFloat()
                    )
                }
                return SnapResult(InkShapeType.CIRCLE, circlePts)
            }

            if (meanRectError < 0.14) {
                val rectPts = listOf(
                    NormPoint(minX, minY),
                    NormPoint(maxX, minY),
                    NormPoint(maxX, maxY),
                    NormPoint(minX, maxY),
                    NormPoint(minX, minY)
                )
                return SnapResult(InkShapeType.RECTANGLE, rectPts)
            }
        }

        // Check straight line vs arrow
        val totalLen = rawPoints.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }.sum()
        val straightDist = hypot(end.x - start.x, end.y - start.y)

        if (!isClosed && straightDist > diag * 0.65f) {
            val lineErr = averagePointToSegmentDistance(rawPoints, start, end) / diag
            if (lineErr < 0.085f) {
                val hasBarbHook = totalLen > straightDist * 1.12f
                return if (hasBarbHook) {
                    SnapResult(InkShapeType.ARROW, buildArrowPoints(start, end))
                } else {
                    SnapResult(InkShapeType.LINE, listOf(start, end))
                }
            }
        }

        return SnapResult(InkShapeType.FREEHAND, rawPoints)
    }

    private fun buildArrowPoints(start: NormPoint, end: NormPoint): List<NormPoint> {
        val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
        val len = hypot(end.x - start.x, end.y - start.y)
        val headLen = (len * 0.18f).coerceIn(0.02f, 0.06f)
        val barbAngle = Math.toRadians(28.0)

        val barb1 = NormPoint(
            x = (end.x - headLen * cos(angle - barbAngle)).toFloat(),
            y = (end.y - headLen * sin(angle - barbAngle)).toFloat()
        )
        val barb2 = NormPoint(
            x = (end.x - headLen * cos(angle + barbAngle)).toFloat(),
            y = (end.y - headLen * sin(angle + barbAngle)).toFloat()
        )
        // Encoded as: [start, end, barb1, end, barb2]
        return listOf(start, end, barb1, end, barb2)
    }

    private fun averagePointToSegmentDistance(
        points: List<NormPoint>,
        a: NormPoint,
        b: NormPoint
    ): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return 0f
        var sum = 0f
        for (p in points) {
            val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
            val projX = a.x + t * dx
            val projY = a.y + t * dy
            sum += sqrt((p.x - projX) * (p.x - projX) + (p.y - projY) * (p.y - projY))
        }
        return sum / points.size
    }
}
