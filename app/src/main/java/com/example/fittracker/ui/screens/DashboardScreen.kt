package com.example.fittracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.data.local.PlanWithExercises
import com.example.fittracker.data.preferences.UserPreferencesRepository
import com.example.fittracker.data.repository.WorkoutRepository
import com.example.fittracker.domain.StatsCalculator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val weeklySessionsCount: Int = 0,
    val weeklyVolumeKg: Double = 0.0,
    val weeklyDistanceKm: Float = 0f,
    val usePounds: Boolean = false,
    val plans: List<PlanWithExercises> = emptyList()
)

class DashboardViewModel(
    repository: WorkoutRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.getAllSessions(),
        repository.getAllPlans(),
        preferences.preferencesFlow
    ) { sessions, plans, prefs ->
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val recent = sessions.filter { it.session.startedAt >= weekAgo }
        DashboardUiState(
            weeklySessionsCount = recent.size,
            weeklyVolumeKg = recent.sumOf { StatsCalculator.calculateSessionVolume(it.sets) },
            weeklyDistanceKm = recent.sumOf { it.session.distanceMeters.toDouble() }.toFloat() / 1000f,
            usePounds = prefs.usePounds,
            plans = plans.take(5)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onStartWorkout: (Long) -> Unit,
    onGoToPlans: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = "Podsumowanie ostatnich 7 dni", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile("Treningi", "${state.weeklySessionsCount}", Modifier.weight(1f))
                MetricTile(
                    "Objętość",
                    StatsCalculator.formatWeight(state.weeklyVolumeKg, state.usePounds),
                    Modifier.weight(1f)
                )
                MetricTile("Dystans", String.format("%.2f km", state.weeklyDistanceKm), Modifier.weight(1f))
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onStartWorkout(-1L) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text("Szybki trening dowolny / GPS", modifier = Modifier.padding(start = 8.dp))
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Twoje plany treningowe", style = MaterialTheme.typography.titleMedium)
        }

        if (state.plans.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Nie masz jeszcze planów treningowych.")
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onGoToPlans) {
                            Text("Utwórz pierwszy plan")
                        }
                    }
                }
            }
        } else {
            items(state.plans, key = { it.plan.id }) { item ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.plan.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.exercises.size} ćwiczeń",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { onStartWorkout(item.plan.id) }) {
                            Text("Start")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}