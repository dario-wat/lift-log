package com.example.workout.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons as MaterialIcons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.data.AppData
import com.example.workout.data.Category
import com.example.workout.data.Exercise
import com.example.workout.data.WeightUnit
import com.example.workout.domain.Metric
import com.example.workout.domain.e1rmLb
import com.example.workout.domain.formatCompact
import com.example.workout.domain.formatDay
import com.example.workout.domain.formatNumber
import com.example.workout.domain.maxWeightLb
import com.example.workout.domain.metricLb
import com.example.workout.domain.relativeDay
import com.example.workout.domain.summarize
import com.example.workout.domain.toDisplay
import com.example.workout.domain.volumeLb
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.CategoryBadge
import com.example.workout.ui.components.ChartPoint
import com.example.workout.ui.components.DetailTopBar
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.LineChart
import com.example.workout.ui.components.Pill
import com.example.workout.ui.components.PrimaryButton
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.Segmented
import com.example.workout.ui.components.StatTile
import com.example.workout.ui.components.SummaryText
import com.example.workout.ui.dialogs.ConfirmDialog
import com.example.workout.ui.dialogs.ExerciseDialog
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import com.example.workout.ui.theme.color
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Range(val label: String, val days: Long?) { M1("1M", 31), M3("3M", 92), M6("6M", 183), Y1("1Y", 366), ALL("All", null) }

@Composable
fun ExerciseDetailScreen(
  data: AppData,
  unit: WeightUnit,
  exerciseId: String,
  today: LocalDate,
  onBack: () -> Unit,
  onLog: () -> Unit,
  onOpenSession: (LocalDate) -> Unit,
  onUpdate: (Exercise) -> Unit,
  onDelete: () -> Unit,
  validateName: (String, String) -> String?,
) {
  val ex = data.exerciseById[exerciseId] ?: return
  val sessions = data.sessionsByExercise[exerciseId].orEmpty()
  var metric by rememberSaveable { mutableStateOf(Metric.E1RM) }
  var range by rememberSaveable { mutableStateOf(Range.M6) }
  var menu by remember { mutableStateOf(false) }
  var editing by rememberSaveable { mutableStateOf(false) }
  var confirmDelete by rememberSaveable { mutableStateOf(false) }

  val points = remember(sessions, metric, range, unit) {
    val from = range.days?.let { today.minusDays(it) }
    sessions.asReversed()
      .filter { from == null || it.date >= from }
      .mapNotNull { s -> metricLb(metric, s.sets)?.let { ChartPoint(s.date, toDisplay(it, unit)) } }
  }
  // A point is a PR if it beats every earlier session (all time, not just the visible range).
  val prs = remember(sessions, metric, points) {
    val firstShown = points.firstOrNull()?.date
    var best = sessions.asReversed().filter { firstShown != null && it.date < firstShown }.mapNotNull { metricLb(metric, it.sets) }.maxOrNull()?.let { toDisplay(it, unit) } ?: Double.NEGATIVE_INFINITY
    points.indices.filter { i -> (points[i].value > best + 1e-9).also { if (it) best = points[i].value } }.toSet()
  }
  var selected by remember(points) { mutableStateOf(points.lastIndex.takeIf { it >= 0 }) }

  Scaffold(
    containerColor = Palette.Background,
    topBar = {
      DetailTopBar(ex.name, onBack) {
        IconButton(onClick = { menu = true }) { Icon(MaterialIcons.Filled.MoreVert, "More", tint = Palette.TextSecondary) }
        DropdownMenu(menu, { menu = false }, containerColor = Palette.SurfaceHigh) {
          DropdownMenuItem({ Text("Edit name & group") }, { menu = false; editing = true })
          DropdownMenuItem({ Text(if (ex.archived) "Unarchive" else "Archive") }, { menu = false; onUpdate(ex.copy(archived = !ex.archived)) })
          if (sessions.isEmpty()) DropdownMenuItem({ Text("Delete", color = Palette.Danger) }, { menu = false; confirmDelete = true })
        }
      }
    },
    bottomBar = {
      PrimaryButton("Log ${ex.name}", onLog, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), icon = MaterialIcons.Filled.Add)
    },
  ) { padding ->
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp)) {
      item {
        Row(Modifier.padding(start = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
          CategoryBadge(ex.category)
          Spacer(Modifier.width(10.dp))
          val since = sessions.lastOrNull()?.date?.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.US))
          Text(
            if (since == null) "No sessions yet" else "${sessions.size} sessions · since $since" + if (ex.archived) " · archived" else "",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
          )
        }
      }
      if (sessions.isEmpty()) {
        item { EmptyState("No history yet", "Log your first set and your\nprogress chart will appear here.") }
        return@LazyColumn
      }

      // ---- Personal bests ---------------------------------------------------------------
      item {
        val bestE1rm = sessions.mapNotNull { e1rmLb(it.sets) }.maxOrNull()
        val bestWeight = sessions.maxOf { maxWeightLb(it.sets) }
        val bestVolume = sessions.maxOf { volumeLb(it.sets) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          StatTile("Best 1RM", bestE1rm?.let { Math.round(toDisplay(it, unit)).toString() } ?: "–", Modifier.weight(1f), unit = unit.label, accent = Palette.AccentSoft)
          StatTile("Top set", if (bestWeight > 0) formatNumber(toDisplay(bestWeight, unit)) else "BW", Modifier.weight(1f), unit = if (bestWeight > 0) unit.label else null)
          StatTile("Best vol", formatCompact(toDisplay(bestVolume, unit)), Modifier.weight(1f), unit = unit.label)
        }
      }

      // ---- Chart -------------------------------------------------------------------------
      item {
        AppCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
          Segmented(Metric.entries, metric, { it.label }, { metric = it }, Modifier.fillMaxWidth())
          Spacer(Modifier.height(14.dp))
          val sel = selected?.let { points.getOrNull(it) }
          Column(Modifier.padding(start = 4.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
              Text(sel?.let { formatValue(it.value, metric) } ?: "–", style = MaterialTheme.typography.displaySmall, color = Palette.TextPrimary)
              Spacer(Modifier.width(6.dp))
              Text(unit.label, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
              Spacer(Modifier.weight(1f))
              val delta = if (points.size >= 2) points.last().value - points.first().value else null
              if (delta != null) {
                Text(
                  (if (delta >= 0) "▲ " else "▼ ") + formatValue(kotlin.math.abs(delta), metric) + " in ${range.label}",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (delta >= 0) Category.LEGS.color else Palette.Danger,
                  modifier = Modifier.padding(bottom = 8.dp),
                )
              }
            }
            Text(
              sel?.let { p -> formatDay(p.date, today) + " · " + summarize(data.session(exerciseId, p.date)?.sets.orEmpty(), unit) } ?: "No data in this range",
              style = MaterialTheme.typography.bodySmall,
              color = Palette.TextSecondary,
              maxLines = 1,
            )
          }
          Spacer(Modifier.height(12.dp))
          if (points.isEmpty()) {
            Text("Nothing logged in this range", style = MaterialTheme.typography.bodyMedium, color = Palette.TextTertiary, modifier = Modifier.padding(vertical = 60.dp).align(Alignment.CenterHorizontally))
          } else {
            LineChart(points, ex.category.color, selected, { selected = it }, { formatValue(it, metric) }, prs = prs)
          }
          Spacer(Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Range.entries.forEach { r -> Pill(r.label, r == range, { range = r }, Modifier.weight(1f)) }
          }
        }
      }

      // ---- History ------------------------------------------------------------------------
      item { SectionLabel("History", Modifier.padding(start = 4.dp, top = 24.dp, bottom = 10.dp)) }
      items(sessions, key = { it.date.toString() }) { s ->
        AppCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { onOpenSession(s.date) }) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatDay(s.date, today), style = MaterialTheme.typography.titleSmall, color = Palette.TextPrimary, modifier = Modifier.weight(1f))
            Text(relativeDay(s.date, today), style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
          }
          SummaryText(summarize(s.sets, unit), Modifier.padding(top = 4.dp), size = 22.sp)
          val e = e1rmLb(s.sets)
          Text(
            "${s.sets.size} sets · ${s.sets.sumOf { it.reps }} reps · ${formatCompact(toDisplay(volumeLb(s.sets), unit))} ${unit.label}" +
              (e?.let { " · 1RM ≈ ${Math.round(toDisplay(it, unit))}" } ?: ""),
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
            modifier = Modifier.padding(top = 4.dp),
          )
        }
      }
    }
  }

  if (editing) {
    ExerciseDialog("Edit exercise", ex.name, ex.category, { validateName(it, ex.id) }, { editing = false }) { n, c ->
      onUpdate(ex.copy(name = n, category = c))
      editing = false
    }
  }
  if (confirmDelete) {
    ConfirmDialog("Delete ${ex.name}?", "This exercise has no history. It will be removed from your library.", "Delete", { confirmDelete = false }, {
      confirmDelete = false
      onDelete()
    }, destructive = true)
  }
}

private fun formatValue(v: Double, metric: Metric): String =
  when (metric) {
    Metric.VOLUME -> formatCompact(v)
    Metric.E1RM -> Math.round(v).toString()
    Metric.MAX_WEIGHT -> formatNumber(v)
  }

@Preview(widthDp = 400, heightDp = 1200, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun DetailPreview() {
  WorkoutTheme { ExerciseDetailScreen(SampleData.data, WeightUnit.LB, "bench", SampleData.today, {}, {}, {}, {}, {}, { _, _ -> null }) }
}
