package com.example.workout.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.workout.data.AppData
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatCompact
import com.example.workout.domain.formatDayLong
import com.example.workout.domain.relativeDay
import com.example.workout.domain.summarize
import com.example.workout.domain.toDisplay
import com.example.workout.domain.volumeLb
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.CategoryDot
import com.example.workout.ui.components.CategoryMark
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.ScreenTitle
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.StatTile
import com.example.workout.ui.components.SummaryText
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import com.example.workout.ui.theme.color
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun HomeScreen(
  data: AppData,
  unit: WeightUnit,
  today: LocalDate,
  onOpenDay: (LocalDate) -> Unit,
  onLogExercise: (String) -> Unit,
  onSettings: () -> Unit,
  contentPadding: PaddingValues = PaddingValues(),
) {
  val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
  val week = remember(data, today) { data.sets.filter { it.date >= weekStart && it.date <= today } }
  val last = data.sessionsByDate.firstOrNull()
  val recent = remember(data) {
    data.sessionsByDate.asSequence().flatMap { it.second.asSequence() }.map { it.exerciseId }.distinct()
      .mapNotNull { data.exerciseById[it] }.filterNot { it.archived }.take(8).toList()
  }

  LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
    item {
      ScreenTitle("Lift Log") {
        IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings", tint = Palette.TextSecondary) }
      }
    }
    if (last == null) {
      item { EmptyState("Let's lift", "Tap Log to record your first set,\nor import a backup in Settings.", Modifier.padding(top = 48.dp)) }
      return@LazyColumn
    }

    // ---- Hero: last workout ---------------------------------------------------------------
    item {
      val lastDate = last.first
      Box(
        Modifier
          .padding(horizontal = 16.dp)
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.large)
          .background(Brush.linearGradient(listOf(Palette.Accent.copy(alpha = 0.22f), Palette.Surface, Palette.Surface)))
          .padding(20.dp)
      ) {
        Column {
          SectionLabel("Last workout", color = Palette.AccentSoft)
          Spacer(Modifier.height(4.dp))
          Text(relativeDay(lastDate, today), style = MaterialTheme.typography.displayMedium, color = Palette.TextPrimary)
          Text(formatDayLong(lastDate), style = MaterialTheme.typography.bodyLarge, color = Palette.TextSecondary)
          Spacer(Modifier.height(18.dp))
          WeekStrip(weekStart, today, data.workoutDates)
        }
      }
    }

    // ---- This week stats ------------------------------------------------------------------
    item {
      Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        SectionLabel("This week", Modifier.padding(start = 4.dp, top = 12.dp, bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatTile("Workouts", week.map { it.date }.distinct().size.toString(), Modifier.weight(1f))
          StatTile("Sets", week.size.toString(), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatTile("Reps", week.sumOf { it.reps }.toString(), Modifier.weight(1f))
          StatTile("Volume", formatCompact(toDisplay(volumeLb(week), unit)), Modifier.weight(1f), unit = unit.label, accent = Palette.AccentSoft)
        }
      }
    }

    // ---- Quick log ------------------------------------------------------------------------
    if (recent.isNotEmpty()) {
      item { SectionLabel("Quick log", Modifier.padding(start = 20.dp, top = 16.dp, bottom = 10.dp)) }
      item {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(recent, key = { it.id }) { ex ->
            AppCard(Modifier.width(132.dp), onClick = { onLogExercise(ex.id) }, contentPadding = PaddingValues(14.dp)) {
              CategoryMark(ex.category, 34.dp)
              Spacer(Modifier.height(10.dp))
              Text(ex.name, style = MaterialTheme.typography.titleSmall, color = Palette.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
            }
          }
        }
      }
    }

    // ---- Last workout detail --------------------------------------------------------------
    item {
      val (lastDate, sessions) = last
      Column(Modifier.padding(16.dp)) {
        SectionLabel("Last session", Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp))
        AppCard(Modifier.fillMaxWidth(), onClick = { onOpenDay(lastDate) }) {
          sessions.forEachIndexed { i, s ->
            val ex = data.exerciseById[s.exerciseId] ?: return@forEachIndexed
            if (i > 0) Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              CategoryDot(ex.category)
              Spacer(Modifier.width(10.dp))
              Text(ex.name, style = MaterialTheme.typography.titleSmall, color = Palette.TextSecondary)
            }
            SummaryText(summarize(s.sets, unit), Modifier.padding(start = 20.dp, top = 2.dp))
          }
        }
      }
    }
  }
}

/** Monday–Sunday of the current week; trained days are filled. */
@Composable
private fun WeekStrip(weekStart: LocalDate, today: LocalDate, trained: Set<LocalDate>) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    (0..6).forEach { i ->
      val d = weekStart.plusDays(i.toLong())
      val did = d in trained
      val isToday = d == today
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("MTWTFSS"[i].toString(), style = MaterialTheme.typography.labelSmall, color = if (isToday) Palette.TextPrimary else Palette.TextTertiary)
        Spacer(Modifier.height(6.dp))
        Box(
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (did) Palette.Accent else Palette.SurfaceHigh)
            .then(if (isToday && !did) Modifier.border(1.5.dp, Palette.Accent, CircleShape) else Modifier),
          contentAlignment = Alignment.Center,
        ) {
          Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (did) Palette.OnAccent else if (d > today) Palette.TextTertiary else Palette.TextSecondary)
        }
      }
    }
  }
}

@Preview(widthDp = 400, heightDp = 1100, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun HomePreview() {
  WorkoutTheme { HomeScreen(SampleData.data, WeightUnit.LB, SampleData.today, {}, {}, {}) }
}

@Preview(widthDp = 400, heightDp = 600, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun HomeEmptyPreview() {
  WorkoutTheme { HomeScreen(AppData.EMPTY, WeightUnit.LB, SampleData.today, {}, {}, {}) }
}
