package com.example.workout.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.ui.theme.Inter
import com.example.workout.ui.theme.Palette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class ChartPoint(val date: LocalDate, val value: Double)

/**
 * Time-scaled line chart with gradient fill, "nice" y-axis ticks, highlighted personal-record
 * points and tap/drag selection. Drawn with Canvas: no chart library.
 */
@Composable
fun LineChart(
  points: List<ChartPoint>,
  color: Color,
  selected: Int?,
  onSelect: (Int?) -> Unit,
  formatY: (Double) -> String,
  modifier: Modifier = Modifier,
  /** Indices to mark as personal records. */
  prs: Set<Int> = emptySet(),
) {
  val measurer = rememberTextMeasurer()
  val labelStyle = TextStyle(fontFamily = Inter, fontSize = 11.sp, color = Palette.TextTertiary)
  val reveal = remember(points) { Animatable(0f) }
  LaunchedEffect(points) { reveal.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }

  Canvas(
    modifier
      .fillMaxWidth()
      .height(220.dp)
      .pointerInput(points) {
        detectTapGestures { pos -> onSelect(nearest(points, pos.x, size.width.toFloat(), leftPad = 44.dp.toPx())) }
      }
      .pointerInput(points) {
        detectDragGestures(onDragEnd = {}) { change, _ ->
          onSelect(nearest(points, change.position.x, size.width.toFloat(), leftPad = 44.dp.toPx()))
        }
      },
  ) {
    if (points.isEmpty()) return@Canvas
    val left = 44.dp.toPx()
    val right = 8.dp.toPx()
    val top = 12.dp.toPx()
    val bottom = 24.dp.toPx()
    val w = size.width - left - right
    val h = size.height - top - bottom

    val minV = points.minOf { it.value }
    val maxV = points.maxOf { it.value }
    val ticks = niceTicks(minV, maxV, 4)
    val yMin = ticks.first()
    val yMax = ticks.last()
    val d0 = points.first().date
    val span = ChronoUnit.DAYS.between(d0, points.last().date).coerceAtLeast(1)

    fun x(p: ChartPoint) = if (points.size == 1) left + w / 2 else left + w * ChronoUnit.DAYS.between(d0, p.date) / span.toFloat()
    fun y(v: Double) = top + h * (1 - ((v - yMin) / (yMax - yMin)).toFloat())

    // Grid + y labels
    ticks.forEach { t ->
      val yy = y(t)
      drawLine(Palette.Outline, Offset(left, yy), Offset(left + w, yy), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
      val lbl = measurer.measure(formatY(t), labelStyle)
      drawText(lbl, topLeft = Offset(left - lbl.size.width - 8.dp.toPx(), yy - lbl.size.height / 2))
    }
    // X labels: first, middle, last
    val fmt = if (span > 300) DateTimeFormatter.ofPattern("MMM yy", Locale.US) else DateTimeFormatter.ofPattern("MMM d", Locale.US)
    val xLabels = if (points.size == 1) listOf(points.first()) else listOf(points.first(), points[points.size / 2], points.last()).distinct()
    xLabels.forEachIndexed { i, p ->
      val lbl = measurer.measure(p.date.format(fmt), labelStyle)
      val cx = x(p)
      val lx = when {
        i == 0 && points.size > 1 -> cx
        i == xLabels.lastIndex && points.size > 1 -> cx - lbl.size.width
        else -> cx - lbl.size.width / 2
      }.coerceIn(left - 4.dp.toPx(), size.width - lbl.size.width.toFloat())
      drawText(lbl, topLeft = Offset(lx, top + h + 8.dp.toPx()))
    }

    val offsets = points.map { Offset(x(it), y(it.value)) }
    val line = smoothPath(offsets)
    val revealX = left + w * reveal.value + 2.dp.toPx()

    clipRect(right = revealX) {
      // Gradient area
      val area = Path().apply {
        addPath(line)
        lineTo(offsets.last().x, top + h)
        lineTo(offsets.first().x, top + h)
        close()
      }
      drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.32f), color.copy(alpha = 0f)), startY = top, endY = top + h))
      drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
      // Points
      offsets.forEachIndexed { i, o ->
        if (i in prs) {
          drawCircle(Palette.Accent.copy(alpha = 0.25f), 7.dp.toPx(), o)
          drawCircle(Palette.Accent, 4.dp.toPx(), o)
        } else if (points.size <= 40) {
          drawCircle(Palette.Surface, 3.5.dp.toPx(), o)
          drawCircle(color, 3.5.dp.toPx(), o, style = Stroke(2.dp.toPx()))
        }
      }
    }

    // Selection marker
    selected?.takeIf { it in offsets.indices }?.let { i ->
      val o = offsets[i]
      drawLine(Palette.TextSecondary.copy(alpha = 0.5f), Offset(o.x, top), Offset(o.x, top + h), 1.dp.toPx())
      drawCircle(Palette.TextPrimary, 6.dp.toPx(), o)
      drawCircle(color, 4.dp.toPx(), o)
    }
  }
}

private fun nearest(points: List<ChartPoint>, px: Float, width: Float, leftPad: Float): Int? {
  if (points.isEmpty()) return null
  if (points.size == 1) return 0
  val d0 = points.first().date
  val span = ChronoUnit.DAYS.between(d0, points.last().date).coerceAtLeast(1)
  val w = width - leftPad - 8f
  return points.indices.minBy { i ->
    val x = leftPad + w * ChronoUnit.DAYS.between(d0, points[i].date) / span.toFloat()
    kotlin.math.abs(x - px)
  }
}

/** Monotone-ish smoothing: cubic segments with horizontal control points (never overshoots in y). */
private fun smoothPath(pts: List<Offset>): Path =
  Path().apply {
    if (pts.isEmpty()) return@apply
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) {
      val a = pts[i - 1]
      val b = pts[i]
      val mx = (a.x + b.x) / 2
      cubicTo(mx, a.y, mx, b.y, b.x, b.y)
    }
  }

/** Rounded tick values covering [min, max], e.g. 115..145 → 110, 120, 130, 140, 150. */
fun niceTicks(min: Double, max: Double, count: Int): List<Double> {
  var lo = min
  var hi = max
  if (hi - lo < 1e-9) {
    lo -= if (lo == 0.0) 1.0 else lo * 0.1
    hi += if (hi == 0.0) 1.0 else hi * 0.1
  }
  val rawStep = (hi - lo) / count
  val mag = 10.0.pow(floor(log10(rawStep)))
  val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * mag }.first { it >= rawStep }
  val start = floor(lo / step) * step
  val end = ceil(hi / step) * step
  return generateSequence(start) { it + step }.takeWhile { it <= end + step / 2 }.toList()
}

/** Tiny trend line for list rows. */
@Composable
fun Sparkline(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
  Canvas(modifier.size(64.dp, 28.dp)) {
    if (values.size < 2) {
      if (values.size == 1) drawCircle(color, 2.5.dp.toPx(), center)
      return@Canvas
    }
    val min = values.min()
    val max = values.max()
    val range = (max - min).takeIf { it > 1e-9 } ?: 1.0
    val pad = 3.dp.toPx()
    val pts = values.mapIndexed { i, v ->
      Offset(pad + (size.width - 2 * pad) * i / (values.size - 1), pad + (size.height - 2 * pad) * (1 - ((v - min) / range).toFloat()))
    }
    val p = smoothPath(pts)
    drawPath(p, color.copy(alpha = 0.9f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color, 2.5.dp.toPx(), pts.last())
  }
}
