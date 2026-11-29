package com.example.workout

import android.app.Application
import com.example.workout.data.Repository
import com.example.workout.update.Updater

class WorkoutApp : Application() {
  lateinit var repository: Repository
    private set

  lateinit var updater: Updater
    private set

  override fun onCreate() {
    super.onCreate()
    repository = Repository(this)
    updater = Updater(this)
  }
}
