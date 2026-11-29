package com.example.workout.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons as MaterialIcons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.workout.data.WeightUnit
import com.example.workout.ui.components.AppCard
import com.example.workout.ui.components.DetailTopBar
import com.example.workout.ui.components.Icons
import com.example.workout.ui.components.SectionLabel
import com.example.workout.ui.components.Segmented
import com.example.workout.ui.theme.Palette
import com.example.workout.ui.theme.WorkoutTheme

/** What the "Check for updates" row shows; built from the updater's state in Navigation. */
data class UpdateRow(val title: String, val subtitle: String, val busy: Boolean = false, val enabled: Boolean = true)

@Composable
fun SettingsScreen(
  unit: WeightUnit,
  stats: String,
  busy: Boolean,
  message: String?,
  onBack: () -> Unit,
  onUnit: (WeightUnit) -> Unit,
  onExport: () -> Unit,
  onImport: () -> Unit,
  update: UpdateRow,
  onUpdate: () -> Unit,
) {
  Scaffold(containerColor = Palette.Background, topBar = { DetailTopBar("Settings", onBack) }) { padding ->
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = 32.dp)) {
      item { SectionLabel("Units", Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp)) }
      item {
        AppCard(Modifier.fillMaxWidth()) {
          Segmented(WeightUnit.entries, unit, { if (it == WeightUnit.LB) "Pounds (lb)" else "Kilograms (kg)" }, onUnit, Modifier.fillMaxWidth())
          Text(
            "Weights are stored precisely and converted for display, so you can switch any time.",
            style = MaterialTheme.typography.bodySmall,
            color = Palette.TextSecondary,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp),
          )
        }
      }

      item { SectionLabel("Your data", Modifier.padding(start = 4.dp, top = 28.dp, bottom = 10.dp)) }
      item {
        AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
          ActionRow(MaterialIcons.Filled.Share, "Export backup", "Save everything as a JSON file — pick Google Drive, Downloads, or anywhere", Palette.Accent, onExport)
          ActionRow(Icons.Swap, "Import", "Lift Log JSON backup or a Simple Workout Log .bak file. Merges, never deletes.", Color(0xFF4DABF7), onImport)
        }
      }
      item {
        Row(Modifier.padding(start = 8.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
          if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), color = Palette.Accent, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
          }
          Text(message ?: stats, style = MaterialTheme.typography.bodySmall, color = if (message != null) Palette.AccentSoft else Palette.TextTertiary)
        }
      }
      item { SectionLabel("App", Modifier.padding(start = 4.dp, top = 28.dp, bottom = 10.dp)) }
      item {
        AppCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
          ActionRow(MaterialIcons.Filled.Refresh, update.title, update.subtitle, Palette.Accent, if (update.enabled && !update.busy) onUpdate else null, update.busy)
        }
      }
      item {
        Text(
          "Lift Log keeps everything on this phone. Android's automatic backup also saves the app's data to your Google account. " +
            "The app only goes online when you check for updates.",
          style = MaterialTheme.typography.bodySmall,
          color = Palette.TextTertiary,
          modifier = Modifier.padding(start = 8.dp, top = 28.dp, end = 8.dp),
        )
      }
    }
  }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, tint: Color, onClick: (() -> Unit)?, busy: Boolean = false) {
  Row(
    Modifier.fillMaxWidth().clickable(enabled = onClick != null) { onClick?.invoke() }.padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
      if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = tint, strokeWidth = 2.dp)
      else Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
    Spacer(Modifier.width(14.dp))
    Column(Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = Palette.TextPrimary)
      Spacer(Modifier.height(2.dp))
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Palette.TextSecondary)
    }
  }
}

@Preview(widthDp = 400, heightDp = 700, showBackground = true, backgroundColor = 0xFF0D0F14)
@Composable
private fun SettingsPreview() {
  WorkoutTheme { SettingsScreen(WeightUnit.LB, "2,093 sets · 25 exercises · since Jun 2025", false, null, {}, {}, {}, {}, UpdateRow("Check for updates", "Version 1.1"), {}) }
}
