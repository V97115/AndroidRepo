package com.example.fittracker

import android.app.Application
import android.content.Context
import com.example.fittracker.data.local.AppDatabase
import com.example.fittracker.data.preferences.UserPreferencesRepository
import com.example.fittracker.data.repository.WorkoutRepository
import com.example.fittracker.data.repository.WorkoutRepositoryImpl
import com.example.fittracker.data.sensors.LocationTracker

class AppContainer(context: Context) {
    private val database: AppDatabase = AppDatabase.getInstance(context)

    val workoutRepository: WorkoutRepository by lazy {
        WorkoutRepositoryImpl(
            planDao = database.workoutPlanDao(),
            sessionDao = database.workoutSessionDao()
        )
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context)
    }

    val locationTracker: LocationTracker by lazy {
        LocationTracker(context)
    }
}

class FitTrackerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}