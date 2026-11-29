package com.example.workout

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons as MaterialIcons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.workout.data.AppData
import com.example.workout.data.ImportException
import com.example.workout.data.MergePlan
import com.example.workout.data.Repository
import com.example.workout.data.WeightUnit
import com.example.workout.ui.components.Icons
import com.example.workout.ui.dialogs.ConfirmDialog
import com.example.workout.ui.exercises.ExerciseDetailScreen
import com.example.workout.ui.exercises.ExercisePickerScreen
import com.example.workout.ui.exercises.ExercisesScreen
import com.example.workout.ui.history.DayScreen
import com.example.workout.ui.history.HistoryScreen
import com.example.workout.ui.home.HomeScreen
import com.example.workout.ui.log.LogScreen
import com.example.workout.ui.settings.SettingsScreen
import com.example.workout.ui.settings.UpdateRow
import com.example.workout.update.Updater
import com.example.workout.ui.theme.Palette
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun MainNavigation(repo: Repository) {
  val data by repo.data.collectAsState()
  val unit by repo.unit.collectAsState()
  var today by remember { mutableStateOf(LocalDate.now()) }
  LifecycleResumeEffect(Unit) {
    today = LocalDate.now()
    onPauseOrDispose {}
  }
  val backStack = rememberNavBackStack(Tabs)
  val d = data ?: run {
    Box(Modifier.fillMaxSize().background(Palette.Background))
    return
  }

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider = entryProvider {
      entry<Tabs> { TabsScreen(d, unit, today, repo, backStack) }
      entry<PickExerciseKey> { key ->
        val date = LocalDate.parse(key.date)
        ExercisePickerScreen(
          d, unit, today,
          title = if (date == today) "Log exercise" else "Add to ${date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))}",
          onBack = { backStack.removeLastOrNull() },
          onPick = { id -> backStack.replaceTop(LogKey(id, key.date)) },
          onCreate = { n -> backStack.replaceTop(LogKey(repo.addExercise(n).id, key.date)) },
          validateName = { repo.validateName(it) },
        )
      }
      entry<LogKey> { key ->
        LogScreen(
          d, unit, key.exerciseId, LocalDate.parse(key.date), today,
          onBack = { backStack.removeLastOrNull() },
          onOpenExercise = { backStack.add(ExerciseKey(key.exerciseId)) },
          onAddSet = { date, reps, w -> repo.addSet(key.exerciseId, date, reps, w) },
          onUpdateSet = repo::updateSet,
          onDeleteSet = repo::deleteSet,
        )
      }
      entry<ExerciseKey> { key ->
        ExerciseDetailScreen(
          d, unit, key.exerciseId, today,
          onBack = { backStack.removeLastOrNull() },
          onLog = { backStack.add(LogKey(key.exerciseId, today.toString())) },
          onOpenSession = { date -> backStack.add(LogKey(key.exerciseId, date.toString())) },
          onUpdate = repo::updateExercise,
          onDelete = {
            backStack.removeLastOrNull()
            repo.deleteExercise(key.exerciseId)
          },
          validateName = { n, id -> repo.validateName(n, id) },
        )
      }
      entry<DayKey> { key ->
        DayScreen(
          d, unit, LocalDate.parse(key.date), today,
          onBack = { backStack.removeLastOrNull() },
          onOpenSession = { id -> backStack.add(LogKey(id, key.date)) },
          onAddExercise = { backStack.add(PickExerciseKey(key.date)) },
        )
      }
      entry<SettingsKey> { SettingsRoute(d, unit, repo) { backStack.removeLastOrNull() } }
    },
  )
}

private fun NavBackStack<NavKey>.replaceTop(key: NavKey) {
  removeLastOrNull()
  add(key)
}

private enum class Tab(val label: String) { HOME("Home"), HISTORY("History"), EXERCISES("Exercises") }

@Composable
private fun TabsScreen(data: AppData, unit: WeightUnit, today: LocalDate, repo: Repository, backStack: NavBackStack<NavKey>) {
  var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
  var newExercise by rememberSaveable { mutableStateOf(false) }
  Scaffold(
    containerColor = Palette.Background,
    bottomBar = {
      NavigationBar(containerColor = Palette.Surface, tonalElevation = 0.dp) {
        Tab.entries.forEach { t ->
          NavigationBarItem(
            selected = tab == t,
            onClick = { tab = t },
            icon = {
              Icon(
                when (t) {
                  Tab.HOME -> MaterialIcons.Filled.Home
                  Tab.HISTORY -> Icons.Calendar
                  Tab.EXERCISES -> Icons.Dumbbell
                },
                contentDescription = null,
              )
            },
            label = { Text(t.label) },
            colors = NavigationBarItemDefaults.colors(
              selectedIconColor = Palette.Accent,
              selectedTextColor = Palette.Accent,
              indicatorColor = Palette.Accent.copy(alpha = 0.14f),
              unselectedIconColor = Palette.TextTertiary,
              unselectedTextColor = Palette.TextTertiary,
            ),
          )
        }
      }
    },
    floatingActionButton = {
      if (tab == Tab.EXERCISES) {
        FloatingActionButton(onClick = { newExercise = true }, containerColor = Palette.Accent, contentColor = Palette.OnAccent) {
          Icon(MaterialIcons.Filled.Add, "New exercise")
        }
      } else {
        ExtendedFloatingActionButton(
          onClick = { backStack.add(PickExerciseKey(today.toString())) },
          containerColor = Palette.Accent,
          contentColor = Palette.OnAccent,
          icon = { Icon(MaterialIcons.Filled.Add, null) },
          text = { Text("Log", style = androidx.compose.material3.MaterialTheme.typography.titleMedium) },
        )
      }
    },
  ) { padding ->
    val dir = LocalLayoutDirection.current
    val content = PaddingValues(start = padding.calculateStartPadding(dir), end = padding.calculateEndPadding(dir), bottom = padding.calculateBottomPadding() + 88.dp)
    Box(Modifier.statusBarsPadding()) {
      when (tab) {
        Tab.HOME -> HomeScreen(
          data, unit, today,
          onOpenDay = { backStack.add(DayKey(it.toString())) },
          onSettings = { backStack.add(SettingsKey) },
          contentPadding = content,
        )
        Tab.HISTORY -> HistoryScreen(data, unit, today, onOpenDay = { backStack.add(DayKey(it.toString())) }, contentPadding = content)
        Tab.EXERCISES -> ExercisesScreen(
          data, unit, today,
          onOpen = { backStack.add(ExerciseKey(it)) },
          onCreate = { n -> repo.addExercise(n) },
          validateName = { repo.validateName(it) },
          contentPadding = content,
          showNewDialog = newExercise,
          onDismissNewDialog = { newExercise = false },
        )
      }
    }
  }
}

@Composable
private fun SettingsRoute(data: AppData, unit: WeightUnit, repo: Repository, onBack: () -> Unit) {
  val scope = rememberCoroutineScope()
  var busy by remember { mutableStateOf(false) }
  var message by remember { mutableStateOf<String?>(null) }
  var plan by remember { mutableStateOf<MergePlan?>(null) }

  val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      busy = true
      message = runCatching { repo.exportTo(uri) }.fold({ "Exported ${data.sets.size} sets and ${data.exercises.size} exercises." }, { "Export failed: ${it.message}" })
      busy = false
    }
  }
  val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      busy = true
      message = null
      try {
        val p = repo.prepareImport(uri)
        if (p.isEmpty) message = "Nothing new to import — everything in that file is already here." else plan = p
      } catch (e: ImportException) {
        message = e.message
      } catch (e: Exception) {
        message = "Import failed: ${e.message}"
      }
      busy = false
    }
  }

  val updater = (LocalContext.current.applicationContext as WorkoutApp).updater
  val updateState by updater.state.collectAsState()
  val update = updateRow(updater, updateState)

  val first = data.sets.minOfOrNull { it.date }
  val stats = "${data.sets.size} sets · ${data.exercises.size} exercises" +
    (first?.let { " · since " + it.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)) } ?: "")

  SettingsScreen(
    unit, stats, busy, message, onBack,
    onUnit = repo::setUnit,
    onExport = { exportLauncher.launch("liftlog-${LocalDate.now()}.json") },
    onImport = { importLauncher.launch(arrayOf("*/*")) },
    update = update,
    onUpdate = updater::onAction,
  )

  plan?.let { p ->
    val days = p.newSets.map { it.date }.distinct().size
    val range = p.newSets.takeIf { it.isNotEmpty() }?.let { s ->
      val f = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
      "\nFrom ${s.minOf { it.date }.format(f)} to ${s.maxOf { it.date }.format(f)}."
    } ?: ""
    ConfirmDialog(
      "Import data?",
      "Adds ${p.newSets.size} sets over $days workouts and ${p.newExercises.size} new exercises.$range" +
        (if (p.skippedSets > 0) "\n${p.skippedSets} sets already exist and will be skipped." else "") +
        "\n\nNothing you already have will be changed.",
      "Import",
      onDismiss = { plan = null },
      onConfirm = {
        plan = null
        scope.launch {
          busy = true
          message = runCatching { repo.applyImport(p) }.fold({ "Imported ${p.newSets.size} sets." }, { "Import failed: ${it.message}" })
          busy = false
        }
      },
    )
  }
}

private fun updateRow(updater: Updater, state: Updater.State): UpdateRow {
  val v = updater.currentVersion
  if (!updater.canUpdate) return UpdateRow("Check for updates", "Development build: install updates from the computer.", enabled = false)
  return when (state) {
    Updater.State.Idle -> UpdateRow("Check for updates", "Version $v")
    Updater.State.Checking -> UpdateRow("Checking for updates…", "Version $v", busy = true)
    Updater.State.UpToDate -> UpdateRow("Check for updates", "You're on the latest version ($v).")
    is Updater.State.Available ->
      UpdateRow("Update to ${state.version}", "Tap to download (%.1f MB) and install. Your data stays.".format(Locale.US, state.bytes / 1_048_576.0))
    is Updater.State.Downloading -> UpdateRow("Downloading ${state.version}…", "${state.percent}%", busy = true)
    Updater.State.Installing -> UpdateRow("Installing…", "Confirm the update when Android asks.", busy = true)
    is Updater.State.Failed -> UpdateRow("Check for updates", state.message)
  }
}
