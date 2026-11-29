package com.example.workout.data

import java.time.LocalDate

enum class Category(val label: String) {
  CHEST("Chest"),
  BACK("Back"),
  LEGS("Legs"),
  SHOULDERS("Shoulders"),
  ARMS("Arms"),
  CORE("Core"),
  OTHER("Other");

  companion object {
    fun parse(s: String?): Category = entries.firstOrNull { it.name == s } ?: OTHER
  }
}

enum class WeightUnit(val label: String) {
  LB("lb"),
  KG("kg"),
}

data class Exercise(
  val id: String,
  val name: String,
  val category: Category,
  val archived: Boolean = false,
  val createdAt: Long = 0L,
)

/** One logged set. Weight is always stored in pounds; 0 means body weight. */
data class SetEntry(
  val id: String,
  val exerciseId: String,
  val date: LocalDate,
  val loggedAt: Long,
  val reps: Int,
  val weightLb: Double,
)

/** All sets of one exercise on one day, in the order they were logged. */
data class Session(val exerciseId: String, val date: LocalDate, val sets: List<SetEntry>)

/** Immutable snapshot of everything in the database, with lookup indices. */
class AppData(val exercises: List<Exercise>, val sets: List<SetEntry>) {
  val exerciseById: Map<String, Exercise> = exercises.associateBy { it.id }

  /** Sessions per exercise, newest first. */
  val sessionsByExercise: Map<String, List<Session>> by lazy {
    sets
      .groupBy { it.exerciseId }
      .mapValues { (exId, list) ->
        list
          .groupBy { it.date }
          .map { (d, s) -> Session(exId, d, s.sortedBy { it.loggedAt }) }
          .sortedByDescending { it.date }
      }
  }

  /** Sessions per day (ordered by first set time), days newest first. */
  val sessionsByDate: List<Pair<LocalDate, List<Session>>> by lazy {
    sets
      .groupBy { it.date }
      .map { (d, daySets) ->
        d to
          daySets
            .groupBy { it.exerciseId }
            .map { (exId, s) -> Session(exId, d, s.sortedBy { it.loggedAt }) }
            .sortedBy { it.sets.first().loggedAt }
      }
      .sortedByDescending { it.first }
  }

  val workoutDates: Set<LocalDate> by lazy { sets.mapTo(HashSet()) { it.date } }

  fun sessionsOn(date: LocalDate): List<Session> =
    sessionsByDate.firstOrNull { it.first == date }?.second.orEmpty()

  fun session(exerciseId: String, date: LocalDate): Session? =
    sessionsByExercise[exerciseId]?.firstOrNull { it.date == date }

  /** Most recent session for [exerciseId] strictly before [date]. */
  fun previousSession(exerciseId: String, date: LocalDate): Session? =
    sessionsByExercise[exerciseId]?.firstOrNull { it.date < date }

  fun lastSession(exerciseId: String): Session? = sessionsByExercise[exerciseId]?.firstOrNull()

  companion object {
    val EMPTY = AppData(emptyList(), emptyList())
  }
}
