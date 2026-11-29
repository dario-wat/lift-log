package com.example.workout

import com.example.workout.data.AppData
import com.example.workout.data.BackupCodec
import com.example.workout.data.Category
import com.example.workout.data.Exercise
import com.example.workout.data.ImportException
import com.example.workout.data.Incoming
import com.example.workout.data.LegacyRep
import com.example.workout.data.LegacyWorkout
import com.example.workout.data.SetEntry
import com.example.workout.data.WeightUnit
import com.example.workout.data.convertLegacy
import com.example.workout.data.guessCategory
import com.example.workout.data.planMerge
import com.example.workout.domain.e1rmLb
import com.example.workout.domain.formatNumber
import com.example.workout.domain.formatWeight
import com.example.workout.domain.fromDisplay
import com.example.workout.domain.summarize
import com.example.workout.domain.toDisplay
import com.example.workout.domain.volumeLb
import com.example.workout.ui.components.niceTicks
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
  private val d = LocalDate.of(2026, 11, 26)
  private var n = 0L
  private fun set(reps: Int, w: Double, ex: String = "bench") = SetEntry("s${n}", ex, d, n++, reps, w)

  @Test fun summary_allIdentical() {
    assertEquals("5×8 @ 115 lb", summarize(List(5) { set(8, 115.0) }, WeightUnit.LB))
  }

  @Test fun summary_varyingReps_groupsConsecutive() {
    val sets = listOf(set(7, 135.0), set(7, 135.0), set(6, 135.0), set(6, 135.0), set(6, 135.0))
    assertEquals("2×7 @ 135, 3×6 @ 135 lb", summarize(sets, WeightUnit.LB))
  }

  @Test fun summary_varyingWeight() {
    val sets = listOf(set(8, 135.0), set(7, 135.0), set(6, 135.0), set(11, 105.0), set(10, 105.0))
    assertEquals("1×8 @ 135, 1×7 @ 135, 1×6 @ 135, 1×11 @ 105, 1×10 @ 105 lb", summarize(sets, WeightUnit.LB))
  }

  @Test fun summary_bodyweight() {
    assertEquals("3×10 @ BW", summarize(List(3) { set(10, 0.0) }, WeightUnit.LB))
  }

  @Test fun summary_kg() {
    assertEquals("3×10 @ 61.2 kg", summarize(List(3) { set(10, 135.0) }, WeightUnit.KG))
  }

  @Test fun units_roundTripKg() {
    val lb = fromDisplay(60.0, WeightUnit.KG)
    assertEquals(60.0, toDisplay(lb, WeightUnit.KG), 1e-9)
    assertEquals("17.5", formatNumber(17.5))
    assertEquals("135", formatNumber(135.0))
    assertEquals("BW", formatWeight(0.0, WeightUnit.KG))
  }

  @Test fun metrics() {
    val sets = listOf(set(5, 200.0), set(15, 150.0), set(1, 210.0))
    assertEquals(200 * (1 + 5 / 30.0), e1rmLb(sets)!!, 1e-9) // 15-rep set ignored; 1RM 210 < 233
    assertEquals(200 * 5 + 150 * 15 + 210.0, volumeLb(sets), 1e-9)
    assertNull(e1rmLb(listOf(set(10, 0.0))))
  }

  @Test fun niceTicks_cover() {
    val t = niceTicks(115.0, 145.0, 4)
    assertTrue(t.first() <= 115.0 && t.last() >= 145.0)
    assertEquals(listOf(110.0, 120.0, 130.0, 140.0, 150.0), t)
  }

  @Test fun categoryGuess() {
    assertEquals(Category.ARMS, guessCategory("Overhead DB Tricep Extension"))
    assertEquals(Category.SHOULDERS, guessCategory("Seated DB Overhead Press"))
    assertEquals(Category.LEGS, guessCategory("Single Leg Deadlift"))
    assertEquals(Category.BACK, guessCategory("Deadlift"))
    assertEquals(Category.CORE, guessCategory("Hanging Leg Raises"))
    assertEquals(Category.CHEST, guessCategory("Dumbell Press"))
    assertEquals(Category.SHOULDERS, guessCategory("Lateral Raise"))
    assertEquals(Category.BACK, guessCategory("Lat Pulldown"))
  }

  // ---- import / export ----------------------------------------------------------------------

  private val bench = Exercise("e1", "Bench Press", Category.CHEST)

  @Test fun json_roundTrip() {
    val data = AppData(listOf(bench), listOf(set(8, 135.0, "e1"), set(6, 17.5, "e1")))
    val back = BackupCodec.decode(BackupCodec.encode(data, "now"))
    assertEquals(data.exercises, back.exercises)
    assertEquals(data.sets, back.sets)
  }

  @Test(expected = ImportException::class) fun json_rejectsGarbage() {
    BackupCodec.decode("{\"hello\": 1}")
  }

  @Test(expected = ImportException::class) fun json_rejectsOrphanSet() {
    BackupCodec.decode("""{"app":"liftlog","exercises":[],"sets":[{"id":"x","exerciseId":"nope","date":"2026-01-01","loggedAt":0,"reps":5,"weight":100}]}""")
  }

  @Test fun merge_isIdempotentAndMapsByName() {
    val current = AppData(listOf(bench), listOf(set(8, 135.0, "e1")))
    val incoming = Incoming(
      listOf(Exercise("other-id", "bench press", Category.OTHER), Exercise("e9", "Deadlift", Category.BACK)),
      listOf(current.sets[0], SetEntry("new1", "other-id", d, 99, 5, 140.0), SetEntry("new2", "e9", d, 100, 5, 225.0)),
    )
    val plan = planMerge(current, incoming)
    assertEquals(listOf("Deadlift"), plan.newExercises.map { it.name })
    assertEquals(1, plan.skippedSets)
    assertEquals("e1", plan.newSets.first { it.id == "new1" }.exerciseId) // mapped onto existing Bench Press
    val after = AppData(current.exercises + plan.newExercises, current.sets + plan.newSets)
    assertTrue(planMerge(after, incoming).isEmpty)
  }

  @Test fun legacy_conversionKeepsOrderAndIsStable() {
    val workouts = listOf(
      LegacyWorkout(1, "2025-06-30", "10:04", "Deadlift", "strength"),
      LegacyWorkout(2, "2025-06-30", "10:18", "Row Machine", "cardio"),
    )
    val reps = listOf(LegacyRep(2, 1, 175.0, 7), LegacyRep(1, 1, 155.0, 6), LegacyRep(3, 2, 0.0, 1))
    val a = convertLegacy(workouts, reps, ZoneOffset.UTC)
    val b = convertLegacy(workouts, reps, ZoneOffset.UTC)
    assertEquals(listOf("Deadlift"), a.exercises.map { it.name })
    assertEquals(listOf(155.0, 175.0), a.sets.sortedBy { it.loggedAt }.map { it.weightLb })
    assertEquals(a, b) // deterministic ids → re-import dedupes
  }
}
