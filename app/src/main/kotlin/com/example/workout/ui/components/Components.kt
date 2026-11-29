package com.example.workout.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import com.example.workout.data.Category
import com.example.workout.ui.theme.Barlow
import com.example.workout.ui.theme.Inter
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.color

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
fun CategoryDot(category: Category, size: Dp = 10.dp) {
  Box(Modifier.size(size).clip(CircleShape).background(category.color))
}

/** Rounded square with the category color: used as the leading "icon" of an exercise row. */
@Composable
fun CategoryMark(category: Category, size: Dp = 40.dp) {
  Box(
    Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(category.color.copy(alpha = 0.16f)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(Icons.Dumbbell, contentDescription = null, tint = category.color, modifier = Modifier.size(size * 0.55f))
  }
}

@Composable
fun CategoryBadge(category: Category, modifier: Modifier = Modifier) {
  Row(
    modifier
      .clip(CircleShape)
      .background(category.color.copy(alpha = 0.14f))
      .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CategoryDot(category, 7.dp)
    Spacer(Modifier.width(6.dp))
    Text(category.label, style = MaterialTheme.typography.labelMedium, color = category.color)
  }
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
 * Renders a summary like "3×10 @ 135 lb" with the numbers emphasized
 * (condensed bold) and the connective characters dimmed.
 */
@Composable
fun SummaryText(text: String, modifier: Modifier = Modifier, size: TextUnit = 20.sp, color: Color = Palette.TextPrimary, maxLines: Int = 2) {
  val dim = Palette.TextSecondary
  val annotated = buildAnnotatedString {
    val tokens = Regex("""(\d+(?:\.\d+)?|BW)|([^\dB]+|B)""").findAll(text)
    for (t in tokens) {
      val s = t.value
      if (t.groups[1] != null) withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(s) }
      else withStyle(SpanStyle(color = dim, fontWeight = FontWeight.Medium)) { append(s) }
    }
  }
  Text(annotated, modifier = modifier, fontFamily = Barlow, fontSize = size, maxLines = maxLines, overflow = TextOverflow.Ellipsis, lineHeight = size * 1.15f)
}

/** Big number with − / + buttons. Tap the number to type a value. */
@Composable
fun Stepper(
  label: String,
  value: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
  onValueClick: () -> Unit,
  modifier: Modifier = Modifier,
  onMinusLong: (() -> Unit)? = null,
  onPlusLong: (() -> Unit)? = null,
) {
  val haptic = LocalHapticFeedback.current
  AppCard(modifier, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)) {
    SectionLabel(label, Modifier.align(Alignment.CenterHorizontally))
    Spacer(Modifier.height(4.dp))
    AnimatedContent(
      targetState = value,
      transitionSpec = {
        val up = (targetState.toDoubleOrNull() ?: 0.0) > (initialState.toDoubleOrNull() ?: 0.0)
        (slideInVertically(tween(160)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(160))) togetherWith
          (slideOutVertically(tween(160)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(120)))
      },
      modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onValueClick),
      contentAlignment = Alignment.Center,
      label = "stepper",
    ) { v ->
      Text(v, style = MaterialTheme.typography.displayLarge, color = Palette.TextPrimary, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      StepButton("−", Modifier.weight(1f), { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onMinus() }, onMinusLong)
      StepButton("+", Modifier.weight(1f), { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPlus() }, onPlusLong)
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
