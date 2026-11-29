package com.example.workout.ui.exercises

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import com.example.workout.data.AppData
import com.example.workout.data.Category
import com.example.workout.data.Exercise
import com.example.workout.data.WeightUnit
import com.example.workout.data.guessCategory
import com.example.workout.domain.e1rmLb
import com.example.workout.domain.maxWeightLb
import com.example.workout.domain.relativeDay
import com.example.workout.domain.summarize
import com.example.workout.ui.components.CategoryDot
import com.example.workout.ui.components.CategoryMark
import com.example.workout.ui.components.DetailTopBar
import com.example.workout.ui.components.EmptyState
import com.example.workout.ui.components.Pill
import com.example.workout.ui.components.ScreenTitle
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.Sparkline
import com.example.workout.ui.dialogs.ExerciseDialog
import com.example.workout.ui.preview.SampleData
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme
import com.example.workout.ui.theme.color
import java.time.LocalDate

/** Exercises tab: browse, filter, create. */
@Composable
fun ExercisesScreen(
  data: AppData,
  unit: WeightUnit,
  today: LocalDate,
  onOpen: (String) -> Unit,
  onCreate: (String, Category) -> Unit,
  validateName: (String) -> String?,
  contentPadding: PaddingValues = PaddingValues(),
  showNewDialog: Boolean = false,
  onDismissNewDialog: () -> Unit = {},
) {
  var query by rememberSaveable { mutableStateOf("") }
  var filter by rememberSaveable { mutableStateOf<Category?>(null) }
  var showArchived by rememberSaveable { mutableStateOf(false) }

  LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
    item { ScreenTitle("Exercises") }
    item { SearchField(query, { query = it }, Modifier.padding(horizontal = 16.dp)) }
    item {
      LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Pill("All", filter == null, { filter = null }) }
        items(Category.entries.filter { c -> data.exercises.any { it.category == c && !it.archived } }) { c ->
          Pill(c.label, filter == c, { filter = if (filter == c) null else c }, color = c.color, leading = { CategoryDot(c, 8.dp) })
        }
      }
    }
    val visible = data.exercises.filter { (filter == null || it.category == filter) && it.name.contains(query.trim(), ignoreCase = true) }
    exerciseSections(visible.filterNot { it.archived }, data, unit, today, onOpen)
    val archived = visible.filter { it.archived }
    if (archived.isNotEmpty()) {
      item {
        Text(
          if (showArchived) "Hide archived" else "Show archived (${archived.size})",
          style = MaterialTheme.typography.labelLarge,
          color = Palette.TextSecondary,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).clickable { showArchived = !showArchived },
        )
      }
      if (showArchived) items(archived, key = { "a" + it.id }) { ExerciseRow(it, data, unit, today) { onOpen(it.id) } }
    }
    if (visible.isEmpty()) item { EmptyState("No matches", "Try another name, or add it with +") }
  }

  if (showNewDialog) {
    ExerciseDialog("New exercise", query.trim(), guessCategory(query), validateName, onDismissNewDialog) { n, c ->
      onCreate(n, c)
      query = ""
      onDismissNewDialog()
    }
  }
}

/** Recently trained first (by last session), then never-logged ones alphabetically. */
private fun LazyListScope.exerciseSections(list: List<Exercise>, data: AppData, unit: WeightUnit, today: LocalDate, onClick: (String) -> Unit) {
  val (logged, fresh) = list.partition { data.lastSession(it.id) != null }
  val sortedLogged = logged.sortedByDescending { data.lastSession(it.id)!!.sets.last().loggedAt }
  if (sortedLogged.isNotEmpty()) {
    item { SectionLabel("Recent", Modifier.padding(start = 20.dp, top = 4.dp, bottom = 8.dp)) }
    items(sortedLogged, key = { it.id }) { ExerciseRow(it, data, unit, today) { onClick(it.id) } }
  }
  if (fresh.isNotEmpty()) {
    item { SectionLabel("Not logged yet", Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)) }
    items(fresh.sortedBy { it.name.lowercase() }, key = { it.id }) { ExerciseRow(it, data, unit, today) { onClick(it.id) } }
  }
}

@Composable
fun ExerciseRow(ex: Exercise, data: AppData, unit: WeightUnit, today: LocalDate, onClick: () -> Unit) {
  val sessions = data.sessionsByExercise[ex.id].orEmpty()
  val last = sessions.firstOrNull()
  val trend = remember(sessions) { sessions.take(10).reversed().map { e1rmLb(it.sets) ?: maxWeightLb(it.sets) } }
  Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CategoryMark(ex.category, 44.dp)
    Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f)) {
      Text(ex.name, style = MaterialTheme.typography.titleMedium, color = if (ex.archived) Palette.TextTertiary else Palette.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(
        if (last == null) ex.category.label else "${relativeDay(last.date, today)} · ${summarize(last.sets, unit)}",
        style = MaterialTheme.typography.bodySmall,
        color = Palette.TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (trend.size >= 2 && trend.any { it > 0 }) {
      Spacer(Modifier.width(12.dp))
      Sparkline(trend, ex.category.color)
    }
  }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search exercises") {
  TextField(
    value = value,
    onValueChange = onChange,
    placeholder = { Text(placeholder, color = Palette.TextTertiary) },
    leadingIcon = { Icon(Icons.Filled.Search, null, tint = Palette.TextSecondary) },
    trailingIcon = { if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Clear, "Clear", tint = Palette.TextSecondary) } },
    singleLine = true,
    shape = RoundedCornerShape(16.dp),
    colors = TextFieldDefaults.colors(
      focusedContainerColor = Palette.Surface,
      unfocusedContainerColor = Palette.Surface,
      focusedIndicatorColor = Palette.Background.copy(alpha = 0f),
      unfocusedIndicatorColor = Palette.Background.copy(alpha = 0f),
      cursorColor = Palette.Accent,
    ),
    modifier = modifier.fillMaxWidth(),
  )
}

/** Full-screen picker used by "Log": search, recent first, create inline. */
@Composable
fun ExercisePickerScreen(
  data: AppData,
  unit: WeightUnit,
  today: LocalDate,
  title: String,
  onBack: () -> Unit,
  onPick: (String) -> Unit,
  onCreate: (String, Category) -> Unit,
  validateName: (String) -> String?,
) {
  var query by rememberSaveable { mutableStateOf("") }
  var creating by rememberSaveable { mutableStateOf(false) }
  val q = query.trim()
  val list = data.exercises.filter { !it.archived && it.name.contains(q, ignoreCase = true) }
  val exact = data.exercises.any { it.name.equals(q, ignoreCase = true) }

  Scaffold(containerColor = Palette.Background, topBar = { DetailTopBar(title, onBack) }) { padding ->
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 24.dp)) {
      item { SearchField(query, { query = it }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
      if (q.isNotEmpty() && !exact) {
        item {
          Row(
            Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
              .background(Palette.Accent.copy(alpha = 0.12f)).clickable { creating = true }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Add, null, tint = Palette.Accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text("Create “$q”", style = MaterialTheme.typography.titleMedium, color = Palette.Accent)
          }
        }
      }
      exerciseSections(list, data, unit, today, onPick)
      if (q.isEmpty()) {
        item {
          Row(
            Modifier.fillMaxWidth().clickable { creating = true }.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Add, null, tint = Palette.Accent)
            Spacer(Modifier.width(12.dp))
            Text("New exercise", style = MaterialTheme.typography.titleMedium, color = Palette.Accent)
          }
        }
      }
      item { Spacer(Modifier.height(24.dp)) }
    }
  }
  if (creating) {
    ExerciseDialog("New exercise", q, guessCategory(q), validateName, { creating = false }) { n, c ->
      creating = false
      onCreate(n, c)
    }
  }
}

@Preview(widthDp = 400, heightDp = 900, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun ExercisesPreview() {
  WorkoutTheme { ExercisesScreen(SampleData.data, WeightUnit.LB, SampleData.today, {}, { _, _ -> }, { null }) }
}
