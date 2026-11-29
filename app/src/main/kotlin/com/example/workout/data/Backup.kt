package com.example.workout.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ---------------------------------------------------------------------------------------------
// JSON backup format (schemaVersion 1). Weights are always pounds.
// ---------------------------------------------------------------------------------------------

@Serializable
data class BackupFile(
  val app: String = "liftlog",
  val schemaVersion: Int = 1,
  val exportedAt: String = "",
  val unit: String = "lb",
  val exercises: List<BackupExercise>,
  val sets: List<BackupSet>,
)

@Serializable
data class BackupExercise(
  val id: String,
  val name: String,
  val archived: Boolean = false,
  val createdAt: Long = 0,
)

@Serializable
data class BackupSet(
  val id: String,
  val exerciseId: String,
  val date: String,
  val loggedAt: Long,
  val reps: Int,
  val weight: Double,
)

object BackupCodec {
  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  fun encode(data: AppData, exportedAt: String): String =
    json.encodeToString(
      BackupFile.serializer(),
      BackupFile(
        exportedAt = exportedAt,
        exercises = data.exercises.sortedBy { it.createdAt }.map {
          BackupExercise(it.id, it.name, it.archived, it.createdAt)
        },
        sets = data.sets.sortedBy { it.loggedAt }.map {
          BackupSet(it.id, it.exerciseId, it.date.toString(), it.loggedAt, it.reps, it.weightLb)
        },
      ),
    )

  /** Parses and validates a backup. Throws [ImportException] with a readable message. */
  fun decode(text: String): Incoming {
    val file =
      try {
        json.decodeFromString(BackupFile.serializer(), text)
      } catch (e: Exception) {
        throw ImportException("This file isn't a Lift Log backup.")
      }
    if (file.app != "liftlog") throw ImportException("This file isn't a Lift Log backup.")
    if (file.schemaVersion > 1) throw ImportException("This backup is from a newer version of the app.")
    val factor = if (file.unit == "kg") 1 / KG_PER_LB else 1.0
    val exIds = file.exercises.mapTo(HashSet()) { it.id }
    val sets = file.sets.map { s ->
      if (s.exerciseId !in exIds) throw ImportException("Backup is damaged: a set refers to a missing exercise.")
      if (s.reps <= 0 || s.weight < 0) throw ImportException("Backup is damaged: invalid reps or weight.")
      val date = runCatching { LocalDate.parse(s.date) }.getOrElse { throw ImportException("Backup is damaged: bad date '${s.date}'.") }
      SetEntry(s.id, s.exerciseId, date, s.loggedAt, s.reps, s.weight * factor)
    }
    val exercises = file.exercises.map {
      if (it.name.isBlank()) throw ImportException("Backup is damaged: exercise without a name.")
      Exercise(it.id, it.name.trim(), it.archived, it.createdAt)
    }
    return Incoming(exercises, sets)
  }
}

const val KG_PER_LB = 0.45359237

class ImportException(message: String) : Exception(message)

/** Data read from any import source, before merging. */
data class Incoming(val exercises: List<Exercise>, val sets: List<SetEntry>)

data class MergePlan(
  val newExercises: List<Exercise>,
  val newSets: List<SetEntry>,
  val skippedSets: Int,
) {
  val isEmpty get() = newExercises.isEmpty() && newSets.isEmpty()
}

/**
 * Merge rule (design doc D6): nothing existing is ever changed or deleted.
 * - An exercise whose id already exists is kept as-is.
 * - An exercise whose name matches an existing one (case-insensitive) is mapped onto it.
 * - A set whose id already exists is skipped, so re-importing the same file is a no-op.
 */
fun planMerge(current: AppData, incoming: Incoming): MergePlan {
  val byName = current.exercises.associateBy { it.name.lowercase() }.toMutableMap()
  val idMap = HashMap<String, String>()
  val newExercises = mutableListOf<Exercise>()
  for (e in incoming.exercises) {
    val existing = current.exerciseById[e.id] ?: byName[e.name.lowercase()]
    if (existing != null) {
      idMap[e.id] = existing.id
    } else {
      newExercises += e
      byName[e.name.lowercase()] = e
      idMap[e.id] = e.id
    }
  }
  val existingSetIds = current.sets.mapTo(HashSet()) { it.id }
  val newSets = mutableListOf<SetEntry>()
  var skipped = 0
  for (s in incoming.sets) {
    if (s.id in existingSetIds) {
      skipped++
      continue
    }
    existingSetIds += s.id
    newSets += s.copy(exerciseId = idMap.getValue(s.exerciseId))
  }
  return MergePlan(newExercises, newSets, skipped)
}

// ---------------------------------------------------------------------------------------------
// Simple Workout Log (.bak SQLite) import. Reading the DB is done in Repository; this is the
// pure conversion so it can be unit tested.
// ---------------------------------------------------------------------------------------------

data class LegacyWorkout(val id: Long, val date: String, val time: String, val exerciseName: String, val type: String)

data class LegacyRep(val id: Long, val workoutId: Long, val weight: Double, val reps: Int)

fun convertLegacy(workouts: List<LegacyWorkout>, reps: List<LegacyRep>, zone: ZoneId): Incoming {
  val strength = workouts.filter { it.type == "strength" }
  val exercises = strength
    .map { it.exerciseName.trim() }
    .distinctBy { it.lowercase() }
    .map { name ->
      Exercise(
        id = stableId("swl-exercise", name.lowercase()),
        name = name,
        createdAt = 0,
      )
    }
  val exIdByName = exercises.associate { it.name.lowercase() to it.id }
  val repsByWorkout = reps.groupBy { it.workoutId }
  val sets = strength.flatMap { w ->
    val date = LocalDate.parse(w.date)
    val time = runCatching { java.time.LocalTime.parse(w.time) }.getOrDefault(java.time.LocalTime.NOON)
    val start = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    repsByWorkout[w.id].orEmpty().sortedBy { it.id }.mapIndexedNotNull { i, r ->
      if (r.reps <= 0 || r.weight < 0) return@mapIndexedNotNull null
      SetEntry(
        id = stableId("swl-set", r.id.toString()),
        exerciseId = exIdByName.getValue(w.exerciseName.trim().lowercase()),
        date = date,
        loggedAt = start + i * 1000L, // keep set order within the session
        reps = r.reps,
        weightLb = r.weight,
      )
    }
  }
  return Incoming(exercises, sets)
}

private fun stableId(ns: String, key: String) = UUID.nameUUIDFromBytes("$ns:$key".toByteArray()).toString()

/** Starter library (design doc D7). Names match the Simple Workout Log list where possible. */
val SEED_EXERCISES: List<String> = listOf(
  "Bench Press",
  "Incline Bench Press",
  "Incline DB Press",
  "Dumbbell Bench Press",
  "Chest Fly",
  "Dips",
  "Deadlift",
  "Barbell Row",
  "Dumbbell Row",
  "Pull-ups",
  "Lat Pulldown",
  "Cable Row",
  "Back Squat",
  "Front Squat",
  "Leg Press",
  "RDL",
  "Lunges",
  "Bulgarian Squat",
  "Leg Curl",
  "Leg Extension",
  "Calf Raise",
  "Standing Overhead Press",
  "Seated DB Overhead Press",
  "Lateral Raise",
  "Rear Delt Raise",
  "Bicep Curl",
  "Hammer Curl",
  "Tricep Cable Pushdown",
  "Skull Crusher",
  "Hanging Leg Raises",
  "Cable Crunch",
)
