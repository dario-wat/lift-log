package com.example.workout.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

/** Thin SQLite layer: two tables, everything else lives in memory (see [Repository]). */
class WorkoutDb(context: Context) : SQLiteOpenHelper(context, "liftlog.db", null, 1) {

  override fun onConfigure(db: SQLiteDatabase) {
    db.setForeignKeyConstraintsEnabled(true)
  }

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """CREATE TABLE exercise(
        id TEXT PRIMARY KEY NOT NULL,
        name TEXT NOT NULL,
        category TEXT NOT NULL DEFAULT '', -- unused since muscle groups were removed
        archived INTEGER NOT NULL DEFAULT 0,
        created_at INTEGER NOT NULL)"""
    )
    db.execSQL(
      """CREATE TABLE set_entry(
        id TEXT PRIMARY KEY NOT NULL,
        exercise_id TEXT NOT NULL REFERENCES exercise(id),
        date TEXT NOT NULL,
        logged_at INTEGER NOT NULL,
        reps INTEGER NOT NULL,
        weight_lb REAL NOT NULL)"""
    )
    db.execSQL("CREATE INDEX idx_set_ex_date ON set_entry(exercise_id, date)")
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

  fun loadAll(): AppData {
    val db = readableDatabase
    val exercises = buildList {
      db.rawQuery("SELECT id, name, archived, created_at FROM exercise", null).use { c ->
        while (c.moveToNext()) {
          add(Exercise(c.getString(0), c.getString(1), c.getInt(2) != 0, c.getLong(3)))
        }
      }
    }
    val sets = buildList {
      db.rawQuery("SELECT id, exercise_id, date, logged_at, reps, weight_lb FROM set_entry", null).use { c ->
        while (c.moveToNext()) {
          add(SetEntry(c.getString(0), c.getString(1), LocalDate.parse(c.getString(2)), c.getLong(3), c.getInt(4), c.getDouble(5)))
        }
      }
    }
    return AppData(exercises, sets)
  }

  fun upsertExercise(e: Exercise, db: SQLiteDatabase = writableDatabase) {
    db.insertWithOnConflict("exercise", null, e.toValues(), SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun upsertSet(s: SetEntry, db: SQLiteDatabase = writableDatabase) {
    db.insertWithOnConflict("set_entry", null, s.toValues(), SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deleteSet(id: String) {
    writableDatabase.delete("set_entry", "id = ?", arrayOf(id))
  }

  fun deleteExercise(id: String) {
    writableDatabase.delete("exercise", "id = ?", arrayOf(id))
  }

  /** Runs [block] in a single transaction: all or nothing. */
  fun transaction(block: (SQLiteDatabase) -> Unit) {
    val db = writableDatabase
    db.beginTransaction()
    try {
      block(db)
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  private fun Exercise.toValues() =
    ContentValues().apply {
      put("id", id)
      put("name", name)
      put("category", "") // legacy NOT NULL column (v1 databases)
      put("archived", if (archived) 1 else 0)
      put("created_at", createdAt)
    }

  private fun SetEntry.toValues() =
    ContentValues().apply {
      put("id", id)
      put("exercise_id", exerciseId)
      put("date", date.toString())
      put("logged_at", loggedAt)
      put("reps", reps)
      put("weight_lb", weightLb)
    }
}
