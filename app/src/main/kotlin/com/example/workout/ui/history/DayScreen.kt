package com.example.workout.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.data.AppData
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatCompact
import com.example.workout.domain.formatDayLong
import com.example.workout.domain.relativeDay
import com.example.workout.domain.summarize
import com.example.workout.domain.toDisplay
import com.example.workout.domain.volumeLb
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.CategoryMark
import com.example.workout.ui.components.DetailTopBar
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.PrimaryButton
import com.example.workout.ui.components.StatTile
import com.example.workout.ui.components.SummaryText
import com.example.workout.ui.log.SetRow
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import com.example.workout.ui.theme.color
import java.time.LocalDate

/** Everything done on one day. Tapping an exercise opens it in the Log screen for that date. */
@Composable
fun DayScreen(
  data: AppData,
  unit: WeightUnit,
  date: LocalDate,
  today: LocalDate,
  onBack: () -> Unit,
  onOpenSession: (exerciseId: String) -> Unit,
  onAddExercise: () -> Unit,
) {
  val sessions = data.sessionsOn(date)
  val all = sessions.flatMap { it.sets }
  Scaffold(
    containerColor = Palette.Background,
    topBar = { DetailTopBar(formatDayLong(date), onBack) },
    bottomBar = {
      PrimaryButton("Add exercise", onAddExercise, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), icon = Icons.Filled.Add)
    },
  ) { padding ->
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp)) {
      item {
        Text("${relativeDay(date, today)} · ${date.year}", style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
      }
      if (sessions.isEmpty()) {
        item { EmptyState("Nothing logged", "Add an exercise to this day.") }
        return@LazyColumn
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
          StatTile("Exercises", sessions.size.toString(), Modifier.weight(1f))
          StatTile("Sets", all.size.toString(), Modifier.weight(1f))
          StatTile("Reps", all.sumOf { it.reps }.toString(), Modifier.weight(1f))
        }
      }
      item {
        StatTile("Total lifted", formatCompact(toDisplay(volumeLb(all), unit)), Modifier.fillMaxWidth().padding(bottom = 12.dp), unit = unit.label, accent = Palette.AccentSoft)
      }
      items(sessions, key = { it.exerciseId }) { s ->
        val ex = data.exerciseById[s.exerciseId] ?: return@items
        AppCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { onOpenSession(ex.id) }) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryMark(ex.category, 36.dp)
            Spacer(Modifier.width(12.dp))
            Text(ex.name, style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
          }
          SummaryText(summarize(s.sets, unit), Modifier.padding(top = 8.dp, bottom = 6.dp), size = 22.sp, color = ex.category.color)
          s.sets.forEachIndexed { i, set ->
            SetRow(i + 1, set, unit, onClick = { onOpenSession(ex.id) }, modifier = Modifier.padding(top = 6.dp), showTime = false, background = Palette.SurfaceHigh)
          }
          Spacer(Modifier.height(2.dp))
        }
      }
    }
  }
}

@Preview(widthDp = 400, heightDp = 1000, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun DayPreview() {
  val d = SampleData.data.sessionsByDate.first().first
  WorkoutTheme { DayScreen(SampleData.data, WeightUnit.LB, d, SampleData.today, {}, {}, {}) }
}
