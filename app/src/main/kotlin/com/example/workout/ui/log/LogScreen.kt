package com.example.workout.ui.log

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons as MaterialIcons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.data.AppData
import com.example.workout.data.SetEntry
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatDay
import com.example.workout.domain.formatNumber
import com.example.workout.domain.formatWeight
import com.example.workout.domain.fromDisplay
import com.example.workout.domain.summarize
import com.example.workout.domain.toDisplay
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.CategoryBadge
import com.example.workout.ui.components.DetailTopBar
import com.example.workout.ui.components.Icons
import com.example.workout.ui.components.PrimaryButton
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.Stepper
import com.example.workout.ui.components.SummaryText
import com.example.workout.ui.dialogs.DatePickDialog
import com.example.workout.ui.dialogs.EditSetDialog
import com.example.workout.ui.dialogs.NumberDialog
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Barlow
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import com.example.workout.ui.theme.color
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

@Composable
fun LogScreen(
  data: AppData,
  unit: WeightUnit,
  exerciseId: String,
  initialDate: LocalDate,
  today: LocalDate,
  onBack: () -> Unit,
  onOpenExercise: () -> Unit,
  onAddSet: (date: LocalDate, reps: Int, weightLb: Double) -> Unit,
  onUpdateSet: (SetEntry) -> Unit,
  onDeleteSet: (String) -> Unit,
) {
  val exercise = data.exerciseById[exerciseId] ?: return
  var date by rememberSaveable { mutableStateOf(initialDate) }
  val current = data.session(exerciseId, date)?.sets.orEmpty()
  val previous = data.previousSession(exerciseId, date)

  // Steppers start from the last set entered today, else last session's first set.
  val seed = current.lastOrNull() ?: previous?.sets?.firstOrNull()
  var reps by rememberSaveable(exerciseId, unit) { mutableStateOf(seed?.reps ?: 10) }
  var weight by rememberSaveable(exerciseId, unit) { mutableStateOf(seed?.let { toDisplay(it.weightLb, unit) } ?: if (unit == WeightUnit.LB) 45.0 else 20.0) }
  val step = if (unit == WeightUnit.LB) 5.0 else 2.5

  var editReps by rememberSaveable { mutableStateOf(false) }
  var editWeight by rememberSaveable { mutableStateOf(false) }
  var pickDate by rememberSaveable { mutableStateOf(false) }
  var editing by rememberSaveable { mutableStateOf<String?>(null) }
  val haptic = LocalHapticFeedback.current
  val listState = rememberLazyListState()
  // Keep a newly added set in view.
  var lastCount by remember { mutableIntStateOf(current.size) }
  LaunchedEffect(current.size) {
    if (current.size > lastCount) listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
    lastCount = current.size
  }

  Scaffold(
    containerColor = Palette.Background,
    topBar = {
      DetailTopBar(exercise.name, onBack) {
        IconButton(onClick = onOpenExercise) { Icon(Icons.Chart, "History and progress", tint = exercise.category.color) }
      }
    },
  ) { padding ->
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp)) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
          CategoryBadge(exercise.category)
          Spacer(Modifier.width(8.dp))
          Row(
            Modifier.clip(CircleShape).background(Palette.Surface).clickable { pickDate = true }.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Calendar, null, tint = Palette.TextSecondary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              (if (date == today) "Today · " else "") + formatDay(date, today),
              style = MaterialTheme.typography.labelLarge,
              color = if (date == today) Palette.TextPrimary else Palette.AccentSoft,
            )
          }
        }
      }

      // ---- Last time -------------------------------------------------------------------
      if (previous != null) {
        item {
          AppCard(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                SectionLabel("Last time · ${formatDay(previous.date, today)}")
                Spacer(Modifier.height(4.dp))
                SummaryText(summarize(previous.sets, unit), size = 22.sp)
              }
              TextButton(onClick = {
                val s = previous.sets.first()
                reps = s.reps
                weight = toDisplay(s.weightLb, unit)
              }) { Text("USE", color = Palette.Accent, style = MaterialTheme.typography.labelLarge) }
            }
          }
        }
      }

      // ---- Steppers --------------------------------------------------------------------
      item {
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Stepper("Reps", reps.toString(), { reps = max(1, reps - 1) }, { reps += 1 }, { editReps = true }, Modifier.weight(1f))
          Stepper(
            "Weight (${unit.label})",
            formatNumber(weight),
            { weight = max(0.0, weight - step) },
            { weight += step },
            { editWeight = true },
            Modifier.weight(1f),
            onMinusLong = { weight = max(0.0, weight - step / 2) },
            onPlusLong = { weight += step / 2 },
          )
        }
      }
      item {
        PrimaryButton(
          "Add set",
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onAddSet(date, reps, fromDisplay(weight, unit))
          },
          modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
          icon = MaterialIcons.Filled.Add,
        )
      }

      // ---- Sets for this date ----------------------------------------------------------
      item {
        Column(Modifier.padding(top = 24.dp, bottom = 8.dp, start = 4.dp)) {
          SectionLabel(if (date == today) "Today" else formatDay(date, today))
          if (current.isNotEmpty()) SummaryText(summarize(current, unit), Modifier.padding(top = 2.dp), size = 24.sp, color = exercise.category.color)
          else Text("No sets yet", style = MaterialTheme.typography.bodyMedium, color = Palette.TextTertiary, modifier = Modifier.padding(top = 4.dp))
        }
      }
      itemsIndexed(current, key = { _, s -> s.id }) { i, s ->
        SetRow(i + 1, s, unit, onClick = { editing = s.id }, modifier = Modifier.animateItem().padding(vertical = 4.dp))
      }
    }
  }

  if (editReps) {
    NumberDialog("Reps", reps.toString(), decimal = false, onDismiss = { editReps = false }) { v ->
      v.toDoubleOrNull()?.toInt()?.takeIf { it > 0 }?.let { reps = it }
      editReps = false
    }
  }
  if (editWeight) {
    NumberDialog("Weight (${unit.label})", formatNumber(weight), decimal = true, onDismiss = { editWeight = false }) { v ->
      v.toDoubleOrNull()?.takeIf { it >= 0 }?.let { weight = it }
      editWeight = false
    }
  }
  if (pickDate) {
    DatePickDialog(date, today, onDismiss = { pickDate = false }) {
      date = it
      pickDate = false
    }
  }
  editing?.let { id ->
    val s = current.firstOrNull { it.id == id }
    if (s == null) editing = null
    else EditSetDialog(s, unit, onDismiss = { editing = null }, onSave = { onUpdateSet(it); editing = null }, onDelete = { onDeleteSet(id); editing = null })
  }
}

private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

@Composable
fun SetRow(index: Int, s: SetEntry, unit: WeightUnit, onClick: () -> Unit, modifier: Modifier = Modifier, showTime: Boolean = true, background: androidx.compose.ui.graphics.Color = Palette.Surface) {
  Row(
    modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(background).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(30.dp).clip(CircleShape).background(Palette.SurfaceHigher), contentAlignment = Alignment.Center) {
      Text(index.toString(), style = MaterialTheme.typography.labelLarge, color = Palette.TextSecondary)
    }
    Spacer(Modifier.width(16.dp))
    Text(s.reps.toString(), fontFamily = Barlow, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Palette.TextPrimary)
    Text(" reps", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, modifier = Modifier.padding(top = 6.dp))
    Text("  ×  ", fontFamily = Barlow, fontSize = 22.sp, color = Palette.TextTertiary)
    Text(formatWeight(s.weightLb, unit), fontFamily = Barlow, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = Palette.TextPrimary)
    if (s.weightLb > 0) Text(" ${unit.label}", style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary, modifier = Modifier.padding(top = 6.dp))
    Spacer(Modifier.weight(1f))
    if (showTime) {
      Text(Instant.ofEpochMilli(s.loggedAt).atZone(ZoneId.systemDefault()).format(timeFmt), style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
    }
  }
}

@Preview(widthDp = 400, heightDp = 860, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun LogPreview() {
  WorkoutTheme {
    LogScreen(SampleData.data, WeightUnit.LB, "bench", SampleData.data.sessionsByExercise["bench"]!!.first().date, SampleData.today, {}, {}, { _, _, _ -> }, {}, {})
  }
}

@Preview(widthDp = 400, heightDp = 860, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun LogTodayPreview() {
  WorkoutTheme { LogScreen(SampleData.data, WeightUnit.KG, "row", SampleData.today, SampleData.today, {}, {}, { _, _, _ -> }, {}, {}) }
}
