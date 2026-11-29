package com.example.workout

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Dates travel as ISO strings (yyyy-MM-dd). */
@Serializable data object Tabs : NavKey

@Serializable data class LogKey(val exerciseId: String, val date: String) : NavKey

@Serializable data class PickExerciseKey(val date: String) : NavKey

@Serializable data class ExerciseKey(val exerciseId: String) : NavKey

@Serializable data class DayKey(val date: String) : NavKey

@Serializable data object SettingsKey : NavKey
