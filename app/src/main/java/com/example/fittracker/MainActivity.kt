package com.example.fittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.fittracker.data.preferences.UserPreferences
import com.example.fittracker.ui.navigation.MainScreen
import com.example.fittracker.ui.theme.FitTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefsRepo = (application as FitTrackerApp).container.preferencesRepository

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsState(initial = UserPreferences())
            FitTrackerTheme(themeMode = prefs.themeMode) {
                MainScreen()
            }
        }
    }
}