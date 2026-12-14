package com.example.fittracker.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fittracker.FitTrackerApp
import com.example.fittracker.ui.screens.ActiveWorkoutViewModel
import com.example.fittracker.ui.screens.DashboardViewModel
import com.example.fittracker.ui.screens.HistoryStatsViewModel
import com.example.fittracker.ui.screens.PlanEditorViewModel
import com.example.fittracker.ui.screens.PlansViewModel
import com.example.fittracker.ui.screens.SettingsViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            DashboardViewModel(
                repository = fitTrackerApp().container.workoutRepository,
                preferences = fitTrackerApp().container.preferencesRepository
            )
        }
        initializer {
            PlansViewModel(repository = fitTrackerApp().container.workoutRepository)
        }
        initializer {
            PlanEditorViewModel(repository = fitTrackerApp().container.workoutRepository)
        }
        initializer {
            ActiveWorkoutViewModel(
                repository = fitTrackerApp().container.workoutRepository,
                locationTracker = fitTrackerApp().container.locationTracker
            )
        }
        initializer {
            HistoryStatsViewModel(
                repository = fitTrackerApp().container.workoutRepository,
                preferences = fitTrackerApp().container.preferencesRepository
            )
        }
        initializer {
            SettingsViewModel(
                appContext = fitTrackerApp().applicationContext,
                preferences = fitTrackerApp().container.preferencesRepository
            )
        }
    }
}

private fun CreationExtras.fitTrackerApp(): FitTrackerApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FitTrackerApp