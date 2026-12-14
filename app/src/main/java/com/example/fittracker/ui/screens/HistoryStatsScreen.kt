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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.data.local.SessionWithSets
import com.example.fittracker.data.local.WorkoutSessionEntity
import com.example.fittracker.data.preferences.UserPreferencesRepository
import com.example.fittracker.data.repository.WorkoutRepository
import com.example.fittracker.domain.StatsCalculator
import com.example.fittracker.ui.components.ChartPoint
import com.example.fittracker.ui.components.SimpleBarChartCard
import com.example.fittracker.ui.components.SimpleLineChartCard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryStatsUiState(
    val sessions: List<SessionWithSets> = emptyList(),
    val volumePoints: List<ChartPoint> = emptyList(),
    val exerciseNames: List<String> = emptyList(),
    val selectedExercise: String = "",
    val progressPoints: List<ChartPoint> = emptyList(),
    val usePounds: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryStatsViewModel(
    private val repository: WorkoutRepository,
    preferences: UserPreferencesRepository
) : ViewModel() {

    private val selectedExerciseFlow = MutableStateFlow("")
    private val shortDate = SimpleDateFormat("dd.MM", Locale.getDefault())

    private val progressFlow = selectedExerciseFlow.flatMapLatest { name ->
        if (name.isBlank()) flowOf(emptyList()) else repository.getExerciseProgress(name)
    }

    val uiState: StateFlow<HistoryStatsUiState> = combine(
        repository.getAllSessions(),
        repository.getSessionVolumes(),
        repository.getDistinctExerciseNames(),
        progressFlow,
        preferences.preferencesFlow
    ) { sessions, volumes, names, progress, prefs ->
        val activeExercise = selectedExerciseFlow.value.ifBlank { names.firstOrNull().orEmpty() }
        if (activeExercise.isNotBlank() && selectedExerciseFlow.value.isBlank()) {
            selectedExerciseFlow.value = activeExercise
        }

        val factor = if (prefs.usePounds) 2.20462f else 1f
        HistoryStatsUiState(
            sessions = sessions,
            volumePoints = volumes.takeLast(7).map {
                ChartPoint(shortDate.format(Date(it.dateMillis)), (it.totalVolume.toFloat() * factor))
            },
            exerciseNames = names,
            selectedExercise = activeExercise,
            progressPoints = progress.takeLast(7).map {
                ChartPoint(
                    shortDate.format(Date(it.dateMillis)),
                    StatsCalculator.calculateEstimated1RM(it.maxWeight, it.maxReps).toFloat() * factor
                )
            },
            usePounds = prefs.usePounds
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryStatsUiState())

    fun selectExercise(name: String) {
        selectedExerciseFlow.value = name
    }

    fun updateNotes(sessionId: Long, notes: String) {
        viewModelScope.launch { repository.updateSessionNotes(sessionId, notes) }
    }

    fun deleteSession(session: WorkoutSessionEntity) {
        viewModelScope.launch { repository.deleteSession(session) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryStatsScreen(viewModel: HistoryStatsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val unit = if (state.usePounds) "lb" else "kg"
    val fullDate = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<WorkoutSessionEntity?>(null) }
    var noteDraft by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Statystyki i wykresy", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            SimpleBarChartCard(
                title = "Objętość ostatnich treningów",
                unit = unit,
                points = state.volumePoints
            )
        }

        item {
            if (state.exerciseNames.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = state.selectedExercise,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Wybierz ćwiczenie do analizy 1RM") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        state.exerciseNames.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    viewModel.selectExercise(name)
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            SimpleLineChartCard(
                title = "Szacowane 1RM: ${state.selectedExercise.ifBlank { "—" }}",
                unit = unit,
                points = state.progressPoints
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Historia treningów", style = MaterialTheme.typography.titleLarge)
        }

        if (state.sessions.isEmpty()) {
            item {
                Text(
                    "Brak zapisanych sesji treningowych.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.sessions, key = { it.session.id }) { item ->
                val volume = StatsCalculator.calculateSessionVolume(item.sets)
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.session.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    fullDate.format(Date(item.session.startedAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingSession = item.session
                                    noteDraft = item.session.notes
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edytuj notatkę")
                                }
                                IconButton(onClick = { viewModel.deleteSession(item.session) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Usuń trening")
                                }
                            }
                        }

                        Text(
                            "Czas: ${StatsCalculator.formatDuration(item.session.durationSec)} • " +
                                    "Objętość: ${StatsCalculator.formatWeight(volume, state.usePounds)} • " +
                                    "GPS: ${String.format("%.2f km", item.session.distanceMeters / 1000f)}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (item.sets.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            item.sets.forEach { s ->
                                Text(
                                    "• ${s.exerciseName} #${s.setNumber}: ${s.reps} × ${StatsCalculator.formatWeight(s.weightKg, state.usePounds)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        if (item.session.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Notatka: ${item.session.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    editingSession?.let { session ->
        AlertDialog(
            onDismissRequest = { editingSession = null },
            title = { Text("Edytuj notatkę") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Notatka") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateNotes(session.id, noteDraft)
                    editingSession = null
                }) { Text("Zapisz") }
            },
            dismissButton = {
                TextButton(onClick = { editingSession = null }) { Text("Anuluj") }
            }
        )
    }
}