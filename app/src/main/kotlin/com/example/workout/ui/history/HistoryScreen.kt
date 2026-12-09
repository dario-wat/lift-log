package com.example.workout.ui.history

import com.example.workout.ui.components.SessionSets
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
import com.example.workout.data.Session
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatDayLong
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.ScreenTitle
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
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
  val rows = remember(data) { historyRows(data.sessionsByDate) }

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
        ) { m -> MonthGrid(m, today, data.workoutDates, onOpenDay) }
      }
    }
    if (rows.isEmpty()) {
      item { EmptyState("No workouts yet", "Your logged workouts will appear here.") }
    } else {
      items(
        rows,
        key = { r -> when (r) { is HistoryRow.Month -> "m-${r.month}"; is HistoryRow.Day -> "d-${r.date}" } },
        contentType = { r -> r::class },
      ) { r ->
        when (r) {
          is HistoryRow.Month -> SectionLabel(
            r.month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
            Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp),
          )
          is HistoryRow.Day -> DayCard(r.date, r.sessions, data, unit, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { onOpenDay(r.date) }
        }
      }
    }
  }
}

/** One row of the History list: a month heading or a day's workout. */
sealed interface HistoryRow {
  data class Month(val month: YearMonth) : HistoryRow
  data class Day(val date: LocalDate, val sessions: List<Session>) : HistoryRow
}

/** Flattens days (newest first) into a list with a [HistoryRow.Month] heading before each month's days. */
fun historyRows(days: List<Pair<LocalDate, List<Session>>>): List<HistoryRow> {
  val out = ArrayList<HistoryRow>(days.size + days.size / 8 + 1)
  var current: YearMonth? = null
  for ((d, sessions) in days) {
    val m = YearMonth.from(d)
    if (m != current) { out += HistoryRow.Month(m); current = m }
    out += HistoryRow.Day(d, sessions)
  }
  return out
}

@Composable
private fun MonthGrid(month: YearMonth, today: LocalDate, trained: Set<LocalDate>, onOpenDay: (LocalDate) -> Unit) {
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
              val did = d in trained
              val isToday = d == today
              Box(
                Modifier
                  .fillMaxSize()
                  .clip(CircleShape)
                  .background(if (did) Palette.Accent else Palette.Surface)
                  .then(if (isToday && !did) Modifier.border(2.dp, Palette.Accent, CircleShape) else Modifier)
                  .then(if (d <= today) Modifier.clickable { onOpenDay(d) } else Modifier),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  d.dayOfMonth.toString(),
                  style = MaterialTheme.typography.labelLarge,
                  color = when {
                    did -> Palette.OnAccent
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
  AppCard(modifier.fillMaxWidth(), onClick = onClick, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
    Text(formatDayLong(date), style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
    Spacer(Modifier.height(2.dp))
    sessions.forEach { s ->
      val ex = data.exerciseById[s.exerciseId] ?: return@forEach
      Text(ex.name, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
      SessionSets(s.sets, unit, Modifier.padding(top = 1.dp), size = 18.sp)
    }
  }
}

@Preview(widthDp = 400, heightDp = 1100, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun HistoryPreview() {
  WorkoutTheme { HistoryScreen(SampleData.data, WeightUnit.LB, SampleData.today, {}) }
}
