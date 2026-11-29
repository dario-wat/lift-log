package com.example.workout.ui.preview

import com.example.workout.data.AppData
import com.example.workout.data.Category
import com.example.workout.data.Exercise
import com.example.workout.data.SetEntry
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/** Deterministic fake history for @Previews: ~5 months of a 3-day split. */
object SampleData {
  val today: LocalDate = LocalDate.of(2026, 11, 28)

  private val exercises = listOf(
    Exercise("bench", "Bench Press", Category.CHEST),
    Exercise("ohp", "Seated DB Overhead Press", Category.SHOULDERS),
    Exercise("row", "Barbell Row", Category.BACK),
    Exercise("pull", "Pull-ups", Category.BACK),
    Exercise("squat", "Back Squat", Category.LEGS),
    Exercise("rdl", "RDL", Category.LEGS),
    Exercise("legpress", "Leg Press", Category.LEGS),
    Exercise("curl", "Bicep Curl", Category.ARMS),
    Exercise("push", "Tricep Cable Pushdown", Category.ARMS),
    Exercise("hlr", "Hanging Leg Raises", Category.CORE),
    Exercise("fly", "Chest Fly", Category.CHEST),
  )

  val data: AppData by lazy {
    val rnd = Random(7)
    val sets = mutableListOf<SetEntry>()
    val days = listOf(
      listOf("bench" to 115.0, "ohp" to 25.0, "push" to 40.0),
      listOf("squat" to 135.0, "rdl" to 115.0, "legpress" to 180.0, "hlr" to 0.0),
      listOf("row" to 95.0, "pull" to 0.0, "curl" to 20.0),
    )
    var d = today.minusDays(150)
    var n = 0
    while (d < today.minusDays(1)) {
      val plan = days[n % 3]
      val progress = n / 3
      var t = d.atTime(17, 30).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
      plan.forEach { (ex, base) ->
        val w = if (base == 0.0) 0.0 else base + 5.0 * (progress / 2) - if (rnd.nextInt(6) == 0) 10.0 else 0.0
        val count = 3 + rnd.nextInt(3)
        repeat(count) { i ->
          val reps = if (base == 0.0) 8 + rnd.nextInt(5) else (8 - i / 2 + rnd.nextInt(2))
          sets += SetEntry("$ex-$n-$i", ex, d, t, reps, w)
          t += 120_000
        }
      }
      n++
      d = d.plusDays(if (n % 3 == 0) 3 else 2)
    }
    AppData(exercises, sets)
  }
}
