package com.example.workout.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single source of truth. The whole dataset is small (years of training is ~10k sets), so it is
 * held in memory as an immutable [AppData] snapshot; every mutation updates the snapshot
 * immediately and is written to SQLite on a serial background dispatcher.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Repository(private val context: Context) {
  private val db = WorkoutDb(context)
  private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
  private val io = Dispatchers.IO.limitedParallelism(1)
  private val scope = CoroutineScope(SupervisorJob() + io)

  private val _data = MutableStateFlow<AppData?>(null)
  /** Null until the first load completes. */
  val data: StateFlow<AppData?> = _data.asStateFlow()

  private val _unit = MutableStateFlow(WeightUnit.valueOf(prefs.getString("unit", "LB")!!))
  val unit: StateFlow<WeightUnit> = _unit.asStateFlow()

  init {
    scope.launch {
      var loaded = db.loadAll()
      if (loaded.exercises.isEmpty() && !prefs.getBoolean("seeded", false)) {
        val now = System.currentTimeMillis()
        db.transaction { tx ->
          SEED_EXERCISES.forEachIndexed { i, (name, cat) ->
            db.upsertExercise(Exercise(UUID.randomUUID().toString(), name, cat, false, now + i), tx)
          }
        }
        prefs.edit().putBoolean("seeded", true).apply()
        loaded = db.loadAll()
      }
      _data.value = loaded
    }
  }

  private val current get() = _data.value ?: AppData.EMPTY

  private fun publish(exercises: List<Exercise> = current.exercises, sets: List<SetEntry> = current.sets) {
    _data.value = AppData(exercises, sets)
  }

  fun setUnit(u: WeightUnit) {
    _unit.value = u
    prefs.edit().putString("unit", u.name).apply()
  }

  // ---- sets --------------------------------------------------------------------------------

  fun addSet(exerciseId: String, date: LocalDate, reps: Int, weightLb: Double) {
    val now = System.currentTimeMillis()
    // Backfilled days keep their own order: place the set after the day's last set.
    val dayLast = current.sets.filter { it.date == date }.maxOfOrNull { it.loggedAt }
    val loggedAt = if (date == LocalDate.now()) now else maxOf(dayLast?.plus(1000) ?: 0, noonOf(date))
    val set = SetEntry(UUID.randomUUID().toString(), exerciseId, date, loggedAt, reps, weightLb)
    publish(sets = current.sets + set)
    scope.launch { db.upsertSet(set) }
  }

  fun updateSet(set: SetEntry) {
    publish(sets = current.sets.map { if (it.id == set.id) set else it })
    scope.launch { db.upsertSet(set) }
  }

  fun deleteSet(id: String) {
    publish(sets = current.sets.filterNot { it.id == id })
    scope.launch { db.deleteSet(id) }
  }

  // ---- exercises ---------------------------------------------------------------------------

  /** Returns an error message, or null on success. */
  fun validateName(name: String, exceptId: String? = null): String? {
    val n = name.trim()
    if (n.isEmpty()) return "Enter a name"
    if (current.exercises.any { it.id != exceptId && it.name.equals(n, ignoreCase = true) }) return "That exercise already exists"
    return null
  }

  fun addExercise(name: String, category: Category): Exercise {
    val e = Exercise(UUID.randomUUID().toString(), name.trim(), category, false, System.currentTimeMillis())
    publish(exercises = current.exercises + e)
    scope.launch { db.upsertExercise(e) }
    return e
  }

  fun updateExercise(e: Exercise) {
    publish(exercises = current.exercises.map { if (it.id == e.id) e else it })
    scope.launch { db.upsertExercise(e) }
  }

  /** Only exercises with no logged sets can be deleted; others are archived instead. */
  fun deleteExercise(id: String) {
    if (current.sets.any { it.exerciseId == id }) return
    publish(exercises = current.exercises.filterNot { it.id == id })
    scope.launch { db.deleteExercise(id) }
  }

  // ---- import / export ---------------------------------------------------------------------

  suspend fun exportTo(uri: Uri) =
    withContext(io) {
      val text = BackupCodec.encode(current, Instant.now().toString())
      context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
    }

  /** Reads a Lift Log JSON backup or a Simple Workout Log .bak file and works out what's new. */
  suspend fun prepareImport(uri: Uri): MergePlan =
    withContext(io) {
      val bytes =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
          ?: throw ImportException("Couldn't open that file.")
      val incoming =
        if (bytes.size > 16 && String(bytes, 0, 15, Charsets.US_ASCII) == "SQLite format 3") readLegacy(bytes)
        else BackupCodec.decode(String(bytes, Charsets.UTF_8))
      planMerge(current, incoming)
    }

  suspend fun applyImport(plan: MergePlan) =
    withContext(io) {
      db.transaction { tx ->
        plan.newExercises.forEach { db.upsertExercise(it, tx) }
        plan.newSets.forEach { db.upsertSet(it, tx) }
      }
      publish(current.exercises + plan.newExercises, current.sets + plan.newSets)
    }

  private fun readLegacy(bytes: ByteArray): Incoming {
    val f = File(context.cacheDir, "legacy-import.db")
    f.writeBytes(bytes)
    try {
      SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY).use { ldb ->
        val tables = ldb.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
          buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }
        if (!tables.containsAll(listOf("workouts", "reps"))) throw ImportException("Unrecognized database file.")
        val workouts = ldb.rawQuery("SELECT id, date, time, exercise, type FROM workouts", null).use { c ->
          buildList { while (c.moveToNext()) add(LegacyWorkout(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4))) }
        }
        val reps = ldb.rawQuery("SELECT id, date_id, weight, rep FROM reps", null).use { c ->
          buildList { while (c.moveToNext()) add(LegacyRep(c.getLong(0), c.getLong(1), c.getDouble(2), c.getInt(3))) }
        }
        return convertLegacy(workouts, reps, ZoneId.systemDefault())
      }
    } catch (e: ImportException) {
      throw e
    } catch (e: Exception) {
      throw ImportException("Couldn't read that backup: ${e.message}")
    } finally {
      f.delete()
    }
  }

  private fun noonOf(d: LocalDate) = d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
