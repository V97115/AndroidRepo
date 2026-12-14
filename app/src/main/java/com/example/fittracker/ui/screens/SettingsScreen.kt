package com.example.fittracker.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.data.preferences.ThemeMode
import com.example.fittracker.data.preferences.UserPreferences
import com.example.fittracker.data.preferences.UserPreferencesRepository
import com.example.fittracker.worker.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appContext: Context,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<UserPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun setUsePounds(usePounds: Boolean) {
        viewModelScope.launch { preferences.setUsePounds(usePounds) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.setReminder(enabled, hour, minute)
            if (enabled) ReminderScheduler.scheduleDaily(appContext, hour, minute)
            else ReminderScheduler.cancel(appContext)
        }
    }

    fun sendTestReminder() {
        ReminderScheduler.triggerTestNotificationNow(appContext)
    }
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onShowMessage: (String) -> Unit
) {
    val prefs by viewModel.uiState.collectAsState()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateReminder(true, prefs.reminderHour, prefs.reminderMinute)
            onShowMessage("Przypomnienia zostały włączone")
        } else {
            onShowMessage("Brak zgody na powiadomienia — przypomnienia wyłączone")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Ustawienia", style = MaterialTheme.typography.titleLarge)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Motyw aplikacji", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "Systemowy",
                        ThemeMode.LIGHT to "Jasny",
                        ThemeMode.DARK to "Ciemny"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Jednostki w funtach (lb)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (prefs.usePounds) "Aktywne: lb" else "Aktywne: kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = prefs.usePounds,
                    onCheckedChange = viewModel::setUsePounds
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Codzienne przypomnienia", style = MaterialTheme.typography.titleMedium)
                        Text(
                            String.format("Godzina: %02d:%02d", prefs.reminderHour, prefs.reminderMinute),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = prefs.reminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.updateReminder(enable, prefs.reminderHour, prefs.reminderMinute)
                            }
                        }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(8 to "08:00", 17 to "17:00", 19 to "19:00").forEach { (hour, label) ->
                        FilterChip(
                            selected = prefs.reminderHour == hour,
                            onClick = { viewModel.updateReminder(prefs.reminderEnabled, hour, 0) },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        viewModel.sendTestReminder()
                        onShowMessage("Wysłano testowe powiadomienie przez WorkManager")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Wyślij testowe powiadomienie teraz")
                }
            }
        }
    }
}