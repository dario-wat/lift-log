package com.example.workout.domain

import com.example.workout.data.KG_PER_LB
import com.example.workout.data.SetEntry
import com.example.workout.data.WeightUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

// ---------------------------------------------------------------------------------------------
// Units & number formatting
// ---------------------------------------------------------------------------------------------

/** Pounds → display unit, rounded to 0.1. */
fun toDisplay(lb: Double, unit: WeightUnit): Double =
  when (unit) {
    WeightUnit.LB -> lb
    WeightUnit.KG -> (lb * KG_PER_LB * 10).roundToLong() / 10.0
  }

/** Display unit → pounds (unrounded so kg values round-trip exactly). */
fun fromDisplay(value: Double, unit: WeightUnit): Double =
  when (unit) {
    WeightUnit.LB -> value
    WeightUnit.KG -> value / KG_PER_LB
  }

/** 135.0 → "135", 17.5 → "17.5", 61.23 → "61.2". */
fun formatNumber(v: Double): String {
  val r = (v * 10).roundToLong() / 10.0
  return if (abs(r - r.roundToLong()) < 1e-9) r.roundToLong().toString() else String.format(Locale.US, "%.1f", r)
}

/** Formats a weight in the display unit, without the unit suffix. 0 → "BW". */
fun formatWeight(lb: Double, unit: WeightUnit): String = if (lb == 0.0) "BW" else formatNumber(toDisplay(lb, unit))

/** Large numbers for stat tiles: 5520 → "5,520", 125400 → "125.4k". */
fun formatCompact(v: Double): String =
  when {
    v >= 1_000_000 -> formatNumber(v / 1_000_000) + "M"
    v >= 100_000 -> formatNumber(v / 1000) + "k"
    else -> String.format(Locale.US, "%,d", v.roundToLong())
  }

// ---------------------------------------------------------------------------------------------
// Set summaries (design doc §4.3 / D5): consecutive identical sets are grouped as N×R @ W.
// ---------------------------------------------------------------------------------------------

data class SetGroup(val count: Int, val reps: Int, val weightLb: Double)

fun groupSets(sets: List<SetEntry>): List<SetGroup> {
  val out = mutableListOf<SetGroup>()
  for (s in sets) {
    val last = out.lastOrNull()
    if (last != null && last.reps == s.reps && last.weightLb == s.weightLb) {
      out[out.lastIndex] = last.copy(count = last.count + 1)
    } else {
      out += SetGroup(1, s.reps, s.weightLb)
    }
  }
  return out
}

/** All sets done at one weight: "125 lb  3×8 · 2×7". */
data class WeightRow(val weightLb: Double, val groups: List<SetGroup>)

/** One row per distinct weight (in the order first used); reps grouped consecutively within it. */
fun weightRows(sets: List<SetEntry>): List<WeightRow> =
  sets.groupBy { it.weightLb }.map { (w, s) -> WeightRow(w, groupSets(s)) }

fun SetGroup.label(): String = "$count×$reps"

/**
 * One-line form for tight spots: "3×8, 2×7 @ 125 · 1×7 @ 130 lb".
 * Grouped by weight so two weights never blur together; the unit is printed once, at the end.
 */
fun summarize(sets: List<SetEntry>, unit: WeightUnit): String {
  if (sets.isEmpty()) return ""
  val rows = weightRows(sets)
  val text = rows.joinToString(" · ") { r -> r.groups.joinToString(", ") { it.label() } + " @ " + formatWeight(r.weightLb, unit) }
  return if (rows.all { it.weightLb == 0.0 }) text else "$text ${unit.label}"
}

// ---------------------------------------------------------------------------------------------
// Metrics (design doc §4.2)
// ---------------------------------------------------------------------------------------------

enum class Metric(val label: String, val short: String) {
  E1RM("Est. 1RM", "1RM"),
  MAX_WEIGHT("Max weight", "Max"),
  VOLUME("Volume", "Volume"),
}

fun volumeLb(sets: List<SetEntry>): Double = sets.sumOf { it.reps * it.weightLb }

fun maxWeightLb(sets: List<SetEntry>): Double = sets.maxOfOrNull { it.weightLb } ?: 0.0

/** Epley estimate; only sets of 1–12 reps with real weight count. Null if none qualify. */
fun e1rmLb(sets: List<SetEntry>): Double? =
  sets
    .filter { it.weightLb > 0 && it.reps in 1..12 }
    .maxOfOrNull { if (it.reps == 1) it.weightLb else it.weightLb * (1 + it.reps / 30.0) }

fun metricLb(metric: Metric, sets: List<SetEntry>): Double? =
  when (metric) {
    Metric.E1RM -> e1rmLb(sets)
    Metric.MAX_WEIGHT -> maxWeightLb(sets).takeIf { it > 0 }
    Metric.VOLUME -> volumeLb(sets).takeIf { it > 0 }
  }

// ---------------------------------------------------------------------------------------------
// Dates
// ---------------------------------------------------------------------------------------------

private val dayFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
private val dayYearFmt = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)
private val longFmt = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)

fun formatDay(d: LocalDate, today: LocalDate = LocalDate.now()): String =
  if (d.year == today.year) d.format(dayFmt) else d.format(dayYearFmt)

fun formatDayLong(d: LocalDate): String = d.format(longFmt)

fun relativeDay(d: LocalDate, today: LocalDate = LocalDate.now()): String {
  val days = ChronoUnit.DAYS.between(d, today)
  return when {
    days < 0 -> "Upcoming"
    days == 0L -> "Today"
    days == 1L -> "Yesterday"
    days < 14 -> "$days days ago"
    days < 60 -> "${days / 7} weeks ago"
    days < 365 -> "${days / 30} months ago"
    else -> "${days / 365} yr ago"
  }
}
