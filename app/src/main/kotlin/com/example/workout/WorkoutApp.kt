package com.example.workout

import android.app.Application
import com.example.workout.data.Repository

class WorkoutApp : Application() {
  lateinit var repository: Repository
    private set

  override fun onCreate() {
    super.onCreate()
    repository = Repository(this)
  }
}
