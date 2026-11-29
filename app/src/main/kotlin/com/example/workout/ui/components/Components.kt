package com.example.workout.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.data.SetEntry
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatWeight
import com.example.workout.domain.weightRows
import com.example.workout.ui.theme.Barlow
import com.example.workout.ui.theme.Inter
import com.example.workout.ui.theme.Palette

@Composable
fun AppCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  color: Color = Palette.Surface,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(20.dp)
  Column(
    modifier
      .clip(shape)
      .background(color)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(contentPadding),
    content = content,
  )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = Palette.TextSecondary) {
  Text(text.uppercase(), modifier = modifier, style = MaterialTheme.typography.labelMedium, color = color)
}

@Composable
fun Pill(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  color: Color = Palette.Accent,
  leading: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier
      .clip(CircleShape)
      .background(if (selected) color.copy(alpha = 0.18f) else Palette.Surface)
      .border(1.dp, if (selected) color.copy(alpha = 0.6f) else Palette.Outline, CircleShape)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (leading != null) {
      leading()
      Spacer(Modifier.width(6.dp))
    }
    Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) color else Palette.TextSecondary)
  }
}

/** Segmented control. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
  Row(
    modifier.clip(RoundedCornerShape(14.dp)).background(Palette.Background).padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    options.forEach { o ->
      val sel = o == selected
      Box(
        Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(if (sel) Palette.SurfaceHigher else Color.Transparent)
          .clickable { onSelect(o) }
          .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(label(o), style = MaterialTheme.typography.labelLarge, color = if (sel) Palette.TextPrimary else Palette.TextSecondary)
      }
    }
  }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, unit: String? = null, accent: Color = Palette.TextPrimary) {
  AppCard(modifier) {
    SectionLabel(label)
    Spacer(Modifier.height(6.dp))
    val style = MaterialTheme.typography.headlineLarge
    BasicText(
      buildAnnotatedString {
        withStyle(SpanStyle(color = accent)) { append(value) }
        if (unit != null) withStyle(SpanStyle(color = Palette.TextSecondary, fontSize = 13.sp, fontFamily = Inter, fontWeight = FontWeight.Normal)) { append(" $unit") }
      },
      style = style,
      maxLines = 1,
      softWrap = false,
      autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = style.fontSize),
    )
  }
}

/**
 * A session's sets as one row per weight, weights in an aligned column:
 *
 *   125 lb   3×8 · 2×7
 *   130 lb   1×7
 */
@Composable
fun SessionSets(sets: List<SetEntry>, unit: WeightUnit, modifier: Modifier = Modifier, size: TextUnit = 20.sp, weightColor: Color = Palette.AccentSoft) {
  val rows = remember(sets) { weightRows(sets) }
  Layout(
    modifier = modifier,
    content = {
      rows.forEach { r ->
        Text(
          buildAnnotatedString {
            withStyle(SpanStyle(color = weightColor, fontWeight = FontWeight.Bold)) { append(formatWeight(r.weightLb, unit)) }
            if (r.weightLb > 0) {
              withStyle(SpanStyle(color = Palette.TextSecondary, fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = size * 0.6f)) { append(" ${unit.label}") }
            }
          },
          fontFamily = Barlow, fontSize = size, maxLines = 1, softWrap = false,
        )
        Text(
          buildAnnotatedString {
            r.groups.forEachIndexed { i, g ->
              if (i > 0) withStyle(SpanStyle(color = Palette.TextTertiary)) { append("  ·  ") }
              withStyle(SpanStyle(color = Palette.TextPrimary, fontWeight = FontWeight.Bold)) { append(g.count.toString()) }
              withStyle(SpanStyle(color = Palette.TextSecondary, fontWeight = FontWeight.Medium)) { append("×") }
              withStyle(SpanStyle(color = Palette.TextPrimary, fontWeight = FontWeight.Bold)) { append(g.reps.toString()) }
            }
          },
          fontFamily = Barlow, fontSize = size, lineHeight = size * 1.15f,
        )
      }
    },
  ) { measurables, c ->
    val gap = 14.dp.roundToPx()
    val rowGap = 2.dp.roundToPx()
    val weights = measurables.filterIndexed { i, _ -> i % 2 == 0 }.map { it.measure(Constraints()) }
    val colW = (weights.maxOfOrNull { it.width } ?: 0) + gap
    val groupMax = if (c.hasBoundedWidth) (c.maxWidth - colW).coerceAtLeast(0) else Constraints.Infinity
    val groups = measurables.filterIndexed { i, _ -> i % 2 == 1 }.map { it.measure(Constraints(maxWidth = groupMax)) }
    val heights = weights.indices.map { maxOf(weights[it].height, groups[it].height) }
    val height = heights.sum() + rowGap * (heights.size - 1).coerceAtLeast(0)
    val width = colW + (groups.maxOfOrNull { it.width } ?: 0)
    layout(if (c.hasBoundedWidth) width.coerceIn(c.minWidth, c.maxWidth) else width, height) {
      var y = 0
      weights.indices.forEach { i ->
        weights[i].placeRelative(0, y)
        groups[i].placeRelative(colW, y)
        y += heights[i] + rowGap
      }
    }
  }
}

/**
 * Big number with − / + buttons. Tap the number to type a new value in place: the field
 * empties (old value shown as a hint) and every valid keystroke is passed to [onValueTyped],
 * so the caller always holds what's on screen. Leaving the field shows the accepted value.
 */
@Composable
fun Stepper(
  label: String,
  value: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
  onValueTyped: (String) -> Unit,
  modifier: Modifier = Modifier,
  decimal: Boolean = false,
  onMinusLong: (() -> Unit)? = null,
  onPlusLong: (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  var focused by remember { mutableStateOf(false) }
  var field by remember { mutableStateOf(TextFieldValue(value)) }
  var commits by remember { mutableIntStateOf(0) }
  LaunchedEffect(value, commits) { if (!focused) field = TextFieldValue(value) }
  // Empty the field once focused. Done after the focusing tap has been fully processed, because
  // that tap writes the old text back (with its cursor position) right after focus changes.
  LaunchedEffect(focused) {
    if (focused) {
      delay(60)
      field = TextFieldValue("")
    }
  }
  val allowed = if (decimal) Regex("""\d{0,4}([.,]\d{0,2})?""") else Regex("""\d{0,3}""")
  val style = MaterialTheme.typography.displayLarge.copy(textAlign = TextAlign.Center)
  // Fixed height so focusing/emptying the field never shifts the layout (scales with font size).
  val fieldHeight = with(LocalDensity.current) { style.lineHeight.toDp() } + 16.dp

  AppCard(modifier, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)) {
    SectionLabel(label, Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(4.dp))
    BasicTextField(
      value = field,
      onValueChange = {
        if (allowed.matches(it.text)) {
          field = it
          val t = it.text.replace(',', '.')
          if (t.isNotEmpty() && t != ".") onValueTyped(t)
        }
      },
      singleLine = true,
      textStyle = style.copy(color = Palette.TextPrimary),
      cursorBrush = SolidColor(Palette.Accent),
      keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
      modifier = Modifier
        .fillMaxWidth()
        .height(fieldHeight)
        .clip(RoundedCornerShape(12.dp))
        .background(if (focused) Palette.SurfaceHigh else Color.Transparent)
        .then(if (focused) Modifier.border(1.5.dp, Palette.Accent, RoundedCornerShape(12.dp)) else Modifier)
        .onFocusChanged { f ->
          if (f.isFocused && !focused) {
            focused = true
          } else if (!f.isFocused && focused) {
            focused = false
            commits++ // re-sync the field with the accepted value
          }
        },
      decorationBox = { inner ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          if (focused && field.text.isEmpty()) Text(value, style = style, color = Palette.TextTertiary, maxLines = 1)
          inner()
        }
      },
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      fun tap(action: () -> Unit): () -> Unit = {
        focusManager.clearFocus()
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
      }
      StepButton("−", Modifier.weight(1f), tap(onMinus), onMinusLong?.let { tap(it) })
      StepButton("+", Modifier.weight(1f), tap(onPlus), onPlusLong?.let { tap(it) })
    }
  }
}

@Composable
private fun StepButton(symbol: String, modifier: Modifier, onClick: () -> Unit, onLong: (() -> Unit)?) {
  Box(
    modifier
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(Palette.SurfaceHigher)
      .combinedClickable(onClick = onClick, onLongClick = onLong),
    contentAlignment = Alignment.Center,
  ) {
    Text(symbol, fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, color = Palette.TextPrimary)
  }
}

@Composable
fun EmptyState(title: String, subtitle: String, modifier: Modifier = Modifier) {
  Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      Modifier.size(72.dp).clip(CircleShape).background(Palette.Accent.copy(alpha = 0.12f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(Icons.Dumbbell, null, tint = Palette.Accent, modifier = Modifier.size(36.dp))
    }
    Spacer(Modifier.height(16.dp))
    Text(title, style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary)
    Spacer(Modifier.height(6.dp))
    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary)
  }
}

/** Large title used at the top of each tab. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
  Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(title, style = MaterialTheme.typography.headlineLarge, color = Palette.TextPrimary, modifier = Modifier.weight(1f))
    actions()
  }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(60.dp),
    shape = RoundedCornerShape(18.dp),
    color = if (enabled) Palette.Accent else Palette.SurfaceHigher,
    contentColor = if (enabled) Palette.OnAccent else Palette.TextTertiary,
  ) {
    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
      if (icon != null) {
        Icon(icon, null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
      }
      Text(text.uppercase(), fontFamily = Barlow, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 1.sp)
    }
  }
}

/** Back arrow + title + optional actions, under the status bar. */
@Composable
fun DetailTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
  Row(
    Modifier.fillMaxWidth().background(Palette.Background).statusBarsPadding().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Palette.TextPrimary) }
    Text(title, style = MaterialTheme.typography.headlineMedium, color = Palette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp))
    actions()
  }
}

object Icons {
  /** Simple dumbbell glyph (24dp grid). */
  val Dumbbell: ImageVector by lazy {
    ImageVector.Builder("Dumbbell", 24.dp, 24.dp, 24f, 24f)
      .path(fill = SolidColor(Color.Black)) {
        // left outer plate
        moveTo(2.5f, 9f); lineTo(4f, 9f); lineTo(4f, 15f); lineTo(2.5f, 15f); close()
        // left inner plate
        moveTo(4.8f, 6.5f); lineTo(7.6f, 6.5f); lineTo(7.6f, 17.5f); lineTo(4.8f, 17.5f); close()
        // bar
        moveTo(7.6f, 11f); lineTo(16.4f, 11f); lineTo(16.4f, 13f); lineTo(7.6f, 13f); close()
        // right inner plate
        moveTo(16.4f, 6.5f); lineTo(19.2f, 6.5f); lineTo(19.2f, 17.5f); lineTo(16.4f, 17.5f); close()
        // right outer plate
        moveTo(20f, 9f); lineTo(21.5f, 9f); lineTo(21.5f, 15f); lineTo(20f, 15f); close()
      }
      .build()
  }

  /** Line-chart glyph for the progress action. */
  val Chart: ImageVector by lazy {
    ImageVector.Builder("Chart", 24.dp, 24.dp, 24f, 24f)
      .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(3f, 17f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(21f, 7f)
      }
      .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(3f, 21f); lineTo(21f, 21f)
      }
      .build()
  }

  /** History / calendar grid glyph. */
  val Calendar: ImageVector by lazy {
    ImageVector.Builder("Calendar", 24.dp, 24.dp, 24f, 24f)
      .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineJoin = StrokeJoin.Round) {
        moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 20f); lineTo(4f, 20f); close()
      }
      .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(4f, 10f); lineTo(20f, 10f)
        moveTo(8f, 3.5f); lineTo(8f, 7f)
        moveTo(16f, 3.5f); lineTo(16f, 7f)
      }
      .path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 13f); lineTo(10f, 13f); lineTo(10f, 16f); lineTo(7f, 16f); close()
      }
      .build()
  }

  /** Import/export arrows. */
  val Swap: ImageVector by lazy {
    ImageVector.Builder("Swap", 24.dp, 24.dp, 24f, 24f)
      .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(8f, 20f); lineTo(8f, 4f); moveTo(4f, 8f); lineTo(8f, 4f); lineTo(12f, 8f)
        moveTo(16f, 4f); lineTo(16f, 20f); moveTo(12f, 16f); lineTo(16f, 20f); lineTo(20f, 16f)
      }
      .build()
  }
}
