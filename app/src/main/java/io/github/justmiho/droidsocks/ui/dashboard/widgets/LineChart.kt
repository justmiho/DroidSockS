package io.github.justmiho.droidsocks.ui.dashboard.widgets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow

@Composable
fun LineChart(
    points: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 4f,
    fillAlphaTop: Float = 0.38f,
    fillAlphaBottom: Float = 0.10f,
    chartHeightRatio: Float = 0.7f,
) {
    MultiLineChart(
        series = listOf(points to color),
        modifier = modifier,
        strokeWidth = strokeWidth,
        fillAlphaTop = fillAlphaTop,
        fillAlphaBottom = fillAlphaBottom,
        chartHeightRatio = chartHeightRatio,
    )
}

@Composable
fun MultiLineChart(
    series: List<Pair<List<Float>, Color>>,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 4f,
    fillAlphaTop: Float = 0.38f,
    fillAlphaBottom: Float = 0.10f,
    chartHeightRatio: Float = 0.7f,
) {
    Canvas(modifier = modifier) {
        if (series.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val chartH = h * chartHeightRatio.coerceIn(0.1f, 1f)
        val all = series.flatMap { it.first }
        val maxV = all.maxOrNull() ?: 0f
        val minV = all.minOrNull() ?: 0f
        val range = (maxV - minV).coerceAtLeast(0.0001f)
        val mapY = { v: Float ->
            val norm = (v - minV) / range
            (1f - norm) * chartH
        }
        series.forEach { (points, color) ->
            if (points.isEmpty()) return@forEach
            val stepX = if (points.size > 1) w / (points.size - 1).toFloat() else w
            val linePath = Path().apply {
                val first = Offset(0f, mapY(points[0]))
                moveTo(first.x, first.y)
                for (i in 1 until points.size - 1) {
                    val curX = i * stepX
                    val curY = mapY(points[i])
                    val nextX = (i + 1) * stepX
                    val nextY = mapY(points[i + 1])
                    val midX = (curX + nextX) / 2f
                    val midY = (curY + nextY) / 2f
                    quadraticTo(curX, curY, midX, midY)
                }
                if (points.size >= 2) {
                    val lastX = (points.size - 1) * stepX
                    val lastY = mapY(points.last())
                    lineTo(lastX, lastY)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(w, h + strokeWidth * 2f)
                lineTo(0f, h + strokeWidth * 2f)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = fillAlphaTop),
                        color.copy(alpha = fillAlphaBottom),
                    ),
                    startY = 0f,
                    endY = h + strokeWidth * 2f,
                ),
            )
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(width = strokeWidth),
            )
        }
    }
}

private const val LOG_MIN = 0.1
private fun logT(v: Double): Double =
    if (v < LOG_MIN) 0.0 else log10(v) + 1.0
private fun expT(v: Double): Double =
    if (v <= 0.0) 0.0 else 10.0.pow(v - 1.0)

@Composable
fun DonutChart(
    values: List<Float>,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 10.dp,
) {
    val biased = values.map { it.toDouble() + 1.0 }
    var oldValues by remember { mutableStateOf(biased) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(biased) {
        if (biased != oldValues) {
            val from = oldValues
            oldValues = from
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 300))
            oldValues = biased
        }
    }

    val newValues = biased
    val displayed = if (oldValues.size != newValues.size) {
        newValues
    } else {
        newValues.indices.map { i ->
            val lo = logT(oldValues[i])
            val ln = logT(newValues[i])
            expT(lo + (ln - lo) * progress.value)
        }
    }

    Canvas(modifier = modifier) {
        val total = displayed.sum().coerceAtLeast(0.0001)
        val sw = strokeWidth.toPx()
        val radius = min(size.width, size.height) / 2f - sw / 2f
        if (radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = GeometrySize(radius * 2f, radius * 2f)

        val gapAngleRad = 2.0 * asin((sw / (2.0 * radius)).coerceIn(-1.0, 1.0)) * 1.2
        val availableAngle = 2.0 * PI - displayed.size * gapAngleRad
        val totalInv = 1.0 / total
        var startAngleRad = -PI / 2.0 + gapAngleRad / 2.0

        displayed.forEachIndexed { i, v ->
            val sweepRad = availableAngle * (v * totalInv)
            if (sweepRad <= 0.0) return@forEachIndexed
            drawArc(
                color = colors[i % colors.size],
                startAngle = Math.toDegrees(startAngleRad).toFloat(),
                sweepAngle = Math.toDegrees(sweepRad).toFloat(),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            startAngleRad += sweepRad + gapAngleRad
        }
    }
}

