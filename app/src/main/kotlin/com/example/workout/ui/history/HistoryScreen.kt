package com.example.workout.ui.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.data.AppData
import com.example.workout.data.Category
import com.example.workout.data.Session
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatCompact
import com.example.workout.domain.formatDayLong
import com.example.workout.domain.summarize
import com.example.workout.domain.toDisplay
import com.example.workout.domain.volumeLb
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.CategoryDot
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.ScreenTitle
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.StatTile
import com.example.workout.ui.components.SummaryText
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import com.example.workout.ui.theme.color
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
  data: AppData,
  unit: WeightUnit,
  today: LocalDate,
  onOpenDay: (LocalDate) -> Unit,
  contentPadding: PaddingValues = PaddingValues(),
) {
  var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
  val days = remember(data, month) { data.sessionsByDate.filter { YearMonth.from(it.first) == month } }
  val dominant = remember(data) {
    data.sessionsByDate.associate { (d, sessions) -> d to dominantCategory(data, sessions) }
  }

  LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
    item { ScreenTitle("History") }
    item {
      AppCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)), style = MaterialTheme.typography.headlineSmall, color = Palette.TextPrimary, modifier = Modifier.weight(1f).padding(start = 4.dp))
          IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month", tint = Palette.TextSecondary) }
          IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.from(today)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month", tint = if (month < YearMonth.from(today)) Palette.TextSecondary else Palette.TextTertiary)
          }
        }
        Spacer(Modifier.height(8.dp))
        AnimatedContent(
          targetState = month,
          transitionSpec = {
            val fwd = targetState > initialState
            (slideInHorizontally { if (fwd) it / 3 else -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { if (fwd) -it / 3 else it / 3 } + fadeOut())
          },
          label = "month",
        ) { m -> MonthGrid(m, today, dominant, onOpenDay) }
      }
    }
    item {
      val sets = days.flatMap { it.second }.flatMap { it.sets }
      Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("Workouts", days.size.toString(), Modifier.weight(1f))
        StatTile("Sets", sets.size.toString(), Modifier.weight(1f))
        StatTile("Volume", formatCompact(toDisplay(volumeLb(sets), unit)), Modifier.weight(1f), unit = unit.label)
      }
    }
    if (days.isEmpty()) {
      item { EmptyState("Rest month", "No workouts logged in ${month.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))}.") }
    } else {
      item { SectionLabel("Workouts", Modifier.padding(start = 20.dp, top = 8.dp, bottom = 10.dp)) }
      items(days, key = { it.first.toString() }) { (d, sessions) ->
        DayCard(d, sessions, data, unit, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { onOpenDay(d) }
      }
    }
  }
}

fun dominantCategory(data: AppData, sessions: List<Session>): Category =
  sessions.groupingBy { data.exerciseById[it.exerciseId]?.category ?: Category.OTHER }.eachCount().maxByOrNull { it.value }?.key ?: Category.OTHER

@Composable
private fun MonthGrid(month: YearMonth, today: LocalDate, trained: Map<LocalDate, Category>, onOpenDay: (LocalDate) -> Unit) {
  val first = month.atDay(1)
  val offset = first.dayOfWeek.value - 1 // Monday-first
  val cells = offset + month.lengthOfMonth()
  Column {
    Row {
      listOf("M", "T", "W", "T", "F", "S", "S").forEach {
        Text(it, style = MaterialTheme.typography.labelSmall, color = Palette.TextTertiary, modifier = Modifier.weight(1f).padding(bottom = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
      }
    }
    (0 until (cells + 6) / 7).forEach { week ->
      Row {
        (0..6).forEach { dow ->
          val idx = week * 7 + dow - offset
          Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
            if (idx in 0 until month.lengthOfMonth()) {
              val d = first.plusDays(idx.toLong())
              val cat = trained[d]
              val isToday = d == today
              Box(
                Modifier
                  .fillMaxSize()
                  .clip(CircleShape)
                  .background(cat?.color?.copy(alpha = 0.85f) ?: Palette.Surface)
                  .then(if (isToday) Modifier.border(2.dp, Palette.Accent, CircleShape) else Modifier)
                  .then(if (cat != null) Modifier.clickable { onOpenDay(d) } else Modifier),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  d.dayOfMonth.toString(),
                  style = MaterialTheme.typography.labelLarge,
                  color = when {
                    cat != null -> Palette.Background
                    d > today -> Palette.TextTertiary.copy(alpha = 0.5f)
                    else -> Palette.TextSecondary
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun DayCard(date: LocalDate, sessions: List<Session>, data: AppData, unit: WeightUnit, modifier: Modifier = Modifier, onClick: () -> Unit) {
  AppCard(modifier.fillMaxWidth(), onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(formatDayLong(date), style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary, modifier = Modifier.weight(1f))
      val all = sessions.flatMap { it.sets }
      Text("${all.size} sets · ${formatCompact(toDisplay(volumeLb(all), unit))} ${unit.label}", style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
    }
    Spacer(Modifier.height(10.dp))
    sessions.forEach { s ->
      val ex = data.exerciseById[s.exerciseId] ?: return@forEach
      Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CategoryDot(ex.category, 8.dp)
        Spacer(Modifier.width(10.dp))
        Text(ex.name, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      SummaryText(summarize(s.sets, unit), Modifier.padding(start = 18.dp), size = 18.sp)
    }
  }
}

@Preview(widthDp = 400, heightDp = 1100, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun HistoryPreview() {
  WorkoutTheme { HistoryScreen(SampleData.data, WeightUnit.LB, SampleData.today, {}) }
}
