package com.example.workout.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.workout.data.AppData
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatDay
import com.example.workout.domain.formatDayLong
import com.example.workout.domain.relativeDay
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.ScreenTitle
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.SessionSets
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Composable
fun HomeScreen(
  data: AppData,
  unit: WeightUnit,
  today: LocalDate,
  onOpenDay: (LocalDate) -> Unit,
  onSettings: () -> Unit,
  contentPadding: PaddingValues = PaddingValues(),
) {
  val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
  val last = data.sessionsByDate.firstOrNull()
  // Day shown in the session card; null = follow the most recent workout.
  var picked by rememberSaveable { mutableStateOf<LocalDate?>(null) }
  val shownDate = picked ?: last?.first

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

    // ---- Hero: last workout + this week's days --------------------------------------------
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
          Text(relativeDay(lastDate, today), style = MaterialTheme.typography.headlineLarge, color = Palette.TextPrimary)
          Text(formatDayLong(lastDate), style = MaterialTheme.typography.bodyLarge, color = Palette.TextSecondary)
          Spacer(Modifier.height(18.dp))
          WeekStrip(weekStart, today, data.workoutDates, shownDate) { picked = it }
        }
      }
    }

    // ---- Session for the picked day (defaults to the last workout) --------------------------
    item {
      val date = shownDate ?: return@item
      val sessions = data.sessionsOn(date)
      Column(Modifier.padding(16.dp)) {
        SectionLabel("${relativeDay(date, today)} · ${formatDay(date, today)}", Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp))
        AppCard(Modifier.fillMaxWidth(), onClick = { onOpenDay(date) }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
          if (sessions.isEmpty()) {
            Text("Nothing logged", style = MaterialTheme.typography.bodyMedium, color = Palette.TextTertiary)
          }
          sessions.forEachIndexed { i, s ->
            val ex = data.exerciseById[s.exerciseId] ?: return@forEachIndexed
            if (i > 0) Spacer(Modifier.height(12.dp))
            Text(ex.name, style = MaterialTheme.typography.titleSmall, color = Palette.TextSecondary)
            SessionSets(s.sets, unit, Modifier.padding(top = 1.dp))
          }
        }
      }
    }
  }
}

/** Monday–Sunday of the current week; trained days are filled, the picked day is ringed. */
@Composable
private fun WeekStrip(weekStart: LocalDate, today: LocalDate, trained: Set<LocalDate>, picked: LocalDate?, onPick: (LocalDate) -> Unit) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    (0..6).forEach { i ->
      val d = weekStart.plusDays(i.toLong())
      val did = d in trained
      val isToday = d == today
      val enabled = d <= today
      Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled) { onPick(d) }.padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text("MTWTFSS"[i].toString(), style = MaterialTheme.typography.labelSmall, color = if (isToday) Palette.TextPrimary else Palette.TextTertiary)
        Spacer(Modifier.height(6.dp))
        Box(
          Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (did) Palette.Accent else Palette.SurfaceHigh)
            .then(
              when {
                d == picked -> Modifier.border(2.dp, Palette.TextPrimary, CircleShape)
                isToday && !did -> Modifier.border(1.5.dp, Palette.Accent, CircleShape)
                else -> Modifier
              }
            ),
          contentAlignment = Alignment.Center,
        ) {
          Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (did) Palette.OnAccent else if (d > today) Palette.TextTertiary else Palette.TextSecondary)
        }
      }
    }
  }
}

@Preview(widthDp = 400, heightDp = 900, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun HomePreview() {
  WorkoutTheme { HomeScreen(SampleData.data, WeightUnit.LB, SampleData.today, {}, {}) }
}

@Preview(widthDp = 400, heightDp = 600, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun HomeEmptyPreview() {
  WorkoutTheme { HomeScreen(AppData.EMPTY, WeightUnit.LB, SampleData.today, {}, {}) }
}
