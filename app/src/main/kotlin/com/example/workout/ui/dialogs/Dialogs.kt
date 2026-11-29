package com.example.workout.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.workout.data.Category
import com.example.workout.data.SetEntry
import com.example.workout.data.WeightUnit
import com.example.workout.domain.formatNumber
import com.example.workout.domain.fromDisplay
import com.example.workout.domain.toDisplay
import com.example.workout.ui.components.CategoryDot
import com.example.workout.ui.components.Pill
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.color
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
private fun fieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Palette.Accent,
    unfocusedBorderColor = Palette.Outline,
    cursorColor = Palette.Accent,
    focusedLabelColor = Palette.Accent,
    focusedContainerColor = Palette.Background,
    unfocusedContainerColor = Palette.Background,
  )

/** Single numeric field, auto-focused with the value selected so typing replaces it. */
@Composable
fun NumberDialog(title: String, initial: String, decimal: Boolean, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
  var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
  val focus = remember { FocusRequester() }
  LaunchedEffect(Unit) { focus.requestFocus() }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Palette.SurfaceHigh,
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = {
      OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.text.all { it.isDigit() || (decimal && it == '.') }) value = v },
        singleLine = true,
        textStyle = MaterialTheme.typography.displaySmall,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onConfirm(value.text) }),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
      )
    },
    confirmButton = { TextButton(onClick = { onConfirm(value.text) }) { Text("OK", color = Palette.Accent) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextSecondary) } },
  )
}

@Composable
fun EditSetDialog(set: SetEntry, unit: WeightUnit, onDismiss: () -> Unit, onSave: (SetEntry) -> Unit, onDelete: () -> Unit) {
  var reps by rememberSaveable { mutableStateOf(set.reps.toString()) }
  var weight by rememberSaveable { mutableStateOf(formatNumber(toDisplay(set.weightLb, unit))) }
  val r = reps.toIntOrNull()?.takeIf { it > 0 }
  val w = weight.toDoubleOrNull()?.takeIf { it >= 0 }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Palette.SurfaceHigh,
    title = { Text("Edit set", style = MaterialTheme.typography.headlineSmall) },
    text = {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          reps, { v -> if (v.all(Char::isDigit)) reps = v }, label = { Text("Reps") }, singleLine = true,
          textStyle = MaterialTheme.typography.headlineMedium, colors = fieldColors(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          weight, { v -> if (v.all { it.isDigit() || it == '.' }) weight = v }, label = { Text("Weight (${unit.label})") }, singleLine = true,
          textStyle = MaterialTheme.typography.headlineMedium, colors = fieldColors(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
        )
      }
    },
    confirmButton = {
      TextButton(enabled = r != null && w != null, onClick = {
        // Keep the exact stored value if the displayed weight wasn't changed (avoids kg rounding drift).
        val newLb = if (weight == formatNumber(toDisplay(set.weightLb, unit))) set.weightLb else fromDisplay(w!!, unit)
        onSave(set.copy(reps = r!!, weightLb = newLb))
      }) { Text("Save", color = Palette.Accent) }
    },
    dismissButton = {
      Row {
        TextButton(onClick = onDelete) { Text("Delete", color = Palette.Danger) }
        TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextSecondary) }
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(initial: LocalDate, today: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
  val todayMillis = today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
  val state = rememberDatePickerState(
    initialSelectedDateMillis = initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
    selectableDates = object : SelectableDates {
      override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
      override fun isSelectableYear(year: Int) = year <= today.year
    },
  )
  val colors = DatePickerDefaults.colors(
    containerColor = Palette.SurfaceHigh,
    selectedDayContainerColor = Palette.Accent,
    selectedDayContentColor = Palette.OnAccent,
    todayDateBorderColor = Palette.Accent,
    todayContentColor = Palette.Accent,
    selectedYearContainerColor = Palette.Accent,
    selectedYearContentColor = Palette.OnAccent,
  )
  DatePickerDialog(
    onDismissRequest = onDismiss,
    colors = colors,
    confirmButton = {
      TextButton(onClick = {
        state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
      }) { Text("OK", color = Palette.Accent) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextSecondary) } },
  ) {
    DatePicker(state, colors = colors, showModeToggle = false)
  }
}

/** Name + category. Used both for creating and editing an exercise. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDialog(
  title: String,
  initialName: String,
  initialCategory: Category,
  validate: (String) -> String?,
  onDismiss: () -> Unit,
  onSave: (String, Category) -> Unit,
) {
  var name by rememberSaveable { mutableStateOf(initialName) }
  var category by rememberSaveable { mutableStateOf(initialCategory) }
  var touched by rememberSaveable { mutableStateOf(false) }
  val error = validate(name)
  val focus = remember { FocusRequester() }
  LaunchedEffect(Unit) { if (initialName.isEmpty()) focus.requestFocus() }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Palette.SurfaceHigh,
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = {
      Column {
        OutlinedTextField(
          name,
          { name = it; touched = true },
          label = { Text("Name") },
          singleLine = true,
          isError = touched && error != null,
          supportingText = { if (touched && error != null) Text(error) },
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          colors = fieldColors(),
          modifier = Modifier.fillMaxWidth().focusRequester(focus),
        )
        Spacer(Modifier.height(8.dp))
        Text("MUSCLE GROUP", style = MaterialTheme.typography.labelMedium, color = Palette.TextSecondary)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Category.entries.forEach { c ->
            Pill(c.label, c == category, { category = c }, color = c.color, leading = { CategoryDot(c, 8.dp) })
          }
        }
      }
    },
    confirmButton = {
      TextButton(enabled = error == null, onClick = { onSave(name.trim(), category) }) { Text("Save", color = if (error == null) Palette.Accent else Palette.TextTertiary) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextSecondary) } },
  )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit, destructive: Boolean = false) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Palette.SurfaceHigh,
    title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
    text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary, lineHeight = 20.sp) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = if (destructive) Palette.Danger else Palette.Accent) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextSecondary) } },
  )
}

