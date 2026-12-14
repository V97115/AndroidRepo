package com.example.fittracker.ui.screens

import android.Manifest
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.data.local.LoggedSetEntity
import com.example.fittracker.data.local.WorkoutSessionEntity
import com.example.fittracker.data.repository.WorkoutRepository
import com.example.fittracker.data.sensors.LocationTracker
import com.example.fittracker.domain.StatsCalculator
import com.example.fittracker.domain.WorkoutValidator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WorkoutMode { STRENGTH, CARDIO }

data class EditableSet(
    val exerciseName: String,
    val setNumber: Int,
    val repsText: String = "10",
    val weightText: String = "20",
    val isCompleted: Boolean = false
)

data class ActiveWorkoutUiState(
    val planId: Long? = null,
    val title: String = "Trening Cardio / GPS",
    val mode: WorkoutMode = WorkoutMode.STRENGTH,
    val elapsedSeconds: Long = 0L,
    val restSecondsRemaining: Int = 0,
    val distanceMeters: Float = 0f,
    val isGpsActive: Boolean = false,
    val sets: List<EditableSet> = emptyList(),
    val notes: String = "",
    val errorMessage: String? = null,
    val isFinished: Boolean = false
)

class ActiveWorkoutViewModel(
    private val repository: WorkoutRepository,
    private val locationTracker: LocationTracker
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    private var sessionTimerJob: Job? = null
    private var restTimerJob: Job? = null
    private var gpsJob: Job? = null
    private var initialized = false

    fun startSession(planId: Long) {
        if (initialized) return
        initialized = true

        viewModelScope.launch {
            if (planId > 0L) {
                val loaded = repository.getPlanById(planId)
                if (loaded != null) {
                    val generatedSets = loaded.exercises.sortedBy { it.orderIndex }.flatMap { ex ->
                        (1..ex.targetSets).map { num ->
                            EditableSet(
                                exerciseName = ex.name,
                                setNumber = num,
                                repsText = ex.targetReps.toString(),
                                weightText = "20"
                            )
                        }
                    }
                    _uiState.update {
                        it.copy(
                            planId = loaded.plan.id,
                            title = loaded.plan.name,
                            mode = WorkoutMode.STRENGTH,
                            sets = generatedSets
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        planId = null,
                        title = "Trening Cardio / GPS",
                        mode = WorkoutMode.CARDIO
                    )
                }
            }
        }

        sessionTimerJob?.cancel()
        sessionTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    fun setMode(mode: WorkoutMode) {
        if (mode == WorkoutMode.STRENGTH && _uiState.value.isGpsActive) {
            gpsJob?.cancel()
            _uiState.update { it.copy(mode = mode, isGpsActive = false) }
        } else {
            _uiState.update { it.copy(mode = mode) }
        }
    }

    fun startRestTimer(seconds: Int = 60) {
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            for (sec in seconds downTo 0) {
                _uiState.update { it.copy(restSecondsRemaining = sec) }
                if (sec > 0) delay(1000L)
            }
        }
    }

    fun toggleGpsTracking() {
        if (_uiState.value.isGpsActive) {
            gpsJob?.cancel()
            _uiState.update { it.copy(isGpsActive = false) }
            return
        }
        if (!locationTracker.hasLocationPermission()) {
            _uiState.update { it.copy(errorMessage = "Brak zgody na lokalizację GPS") }
            return
        }
        _uiState.update { it.copy(isGpsActive = true) }
        gpsJob = viewModelScope.launch {
            locationTracker.trackDistanceMeters()
                .catch { err ->
                    _uiState.update {
                        it.copy(isGpsActive = false, errorMessage = "Błąd GPS: ${err.localizedMessage}")
                    }
                }
                .collect { meters ->
                    _uiState.update { it.copy(distanceMeters = meters) }
                }
        }
    }

    fun hasLocationPermission() = locationTracker.hasLocationPermission()

    fun addCustomExerciseSet(exerciseName: String) {
        val trimmed = exerciseName.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val nextNum = state.sets.count { it.exerciseName == trimmed } + 1
            state.copy(sets = state.sets + EditableSet(exerciseName = trimmed, setNumber = nextNum))
        }
    }

    fun updateSet(index: Int, reps: String? = null, weight: String? = null, completed: Boolean? = null) {
        _uiState.update { state ->
            val updated = state.sets.mapIndexed { i, item ->
                if (i == index) item.copy(
                    repsText = reps ?: item.repsText,
                    weightText = weight ?: item.weightText,
                    isCompleted = completed ?: item.isCompleted
                ) else item
            }
            state.copy(sets = updated)
        }
    }

    fun onNotesChange(notes: String) = _uiState.update { it.copy(notes = notes) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    fun finishAndSave() {
        val state = _uiState.value

        if (state.mode == WorkoutMode.CARDIO) {
            if (state.distanceMeters < 1f && state.elapsedSeconds < 5L) {
                _uiState.update {
                    it.copy(errorMessage = "Włącz GPS i zarejestruj aktywność przed zapisem.")
                }
                return
            }

            gpsJob?.cancel()
            sessionTimerJob?.cancel()
            restTimerJob?.cancel()

            viewModelScope.launch {
                val session = WorkoutSessionEntity(
                    planId = state.planId,
                    title = state.title,
                    durationSec = state.elapsedSeconds,
                    distanceMeters = state.distanceMeters,
                    notes = state.notes.trim()
                )
                repository.saveSession(session, emptyList())
                    .onSuccess { _uiState.update { it.copy(isFinished = true) } }
                    .onFailure { err -> _uiState.update { it.copy(errorMessage = "Błąd zapisu: ${err.localizedMessage}") } }
            }
            return
        }

        val completedSets = state.sets.filter { it.isCompleted }
        for (s in completedSets) {
            val check = WorkoutValidator.validateSet(s.repsText, s.weightText)
            if (!check.isValid) {
                _uiState.update { it.copy(errorMessage = "${s.exerciseName} (seria ${s.setNumber}): ${check.errorMessage}") }
                return
            }
        }

        if (completedSets.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Zaznacz co najmniej jedną ukończoną serię.")
            }
            return
        }

        gpsJob?.cancel()
        sessionTimerJob?.cancel()
        restTimerJob?.cancel()

        viewModelScope.launch {
            val session = WorkoutSessionEntity(
                planId = state.planId,
                title = state.title,
                durationSec = state.elapsedSeconds,
                distanceMeters = 0f,
                notes = state.notes.trim()
            )
            val entities = completedSets.map {
                LoggedSetEntity(
                    sessionId = 0L,
                    exerciseName = it.exerciseName,
                    setNumber = it.setNumber,
                    reps = it.repsText.toInt(),
                    weightKg = it.weightText.replace(',', '.').toDouble(),
                    isCompleted = true
                )
            }
            repository.saveSession(session, entities)
                .onSuccess { _uiState.update { it.copy(isFinished = true) } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = "Błąd zapisu: ${err.localizedMessage}") } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    planId: Long,
    viewModel: ActiveWorkoutViewModel,
    onFinished: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var customExerciseName by remember { mutableStateOf("") }

    LaunchedEffect(planId) { viewModel.startSession(planId) }
    LaunchedEffect(state.isFinished) { if (state.isFinished) onFinished() }
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            onShowMessage(it)
            viewModel.clearError()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) viewModel.toggleGpsTracking()
        else onShowMessage("Bez zgody na lokalizację śledzenie dystansu GPS jest niedostępne.")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.title) },
                navigationIcon = {
                    IconButton(onClick = onFinished) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Przerwij i wróć")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.mode == WorkoutMode.STRENGTH,
                        onClick = { viewModel.setMode(WorkoutMode.STRENGTH) },
                        label = { Text("Siłowy (kg / serie)") },
                        leadingIcon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = state.mode == WorkoutMode.CARDIO,
                        onClick = { viewModel.setMode(WorkoutMode.CARDIO) },
                        label = { Text("Cardio (GPS)") },
                        leadingIcon = { Icon(Icons.Default.DirectionsRun, contentDescription = null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (state.mode == WorkoutMode.CARDIO) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = String.format("%.2f km", state.distanceMeters / 1000f),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (state.isGpsActive) "Śledzenie GPS aktywne" else "GPS wstrzymany",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Czas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(StatsCalculator.formatDuration(state.elapsedSeconds), style = MaterialTheme.typography.titleLarge)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Średnie tempo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatPace(state.elapsedSeconds, state.distanceMeters), style = MaterialTheme.typography.titleLarge)
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    if (state.isGpsActive || viewModel.hasLocationPermission()) {
                                        viewModel.toggleGpsTracking()
                                    } else {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                colors = if (state.isGpsActive) {
                                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                } else {
                                    ButtonDefaults.buttonColors()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (state.isGpsActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null
                                )
                                Text(
                                    text = if (state.isGpsActive) "Zatrzymaj GPS" else "Rozpocznij śledzenie GPS",
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Czas treningu", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(StatsCalculator.formatDuration(state.elapsedSeconds), style = MaterialTheme.typography.titleLarge)
                                }
                                OutlinedButton(onClick = { viewModel.startRestTimer(60) }) {
                                    Icon(Icons.Default.Timer, contentDescription = null)
                                    Text("Przerwa 60s", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            if (state.restSecondsRemaining > 0) {
                                Text(
                                    "Przerwa między seriami: ${state.restSecondsRemaining} s",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customExerciseName,
                            onValueChange = { customExerciseName = it },
                            label = { Text("Dodaj serię dla ćwiczenia") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            viewModel.addCustomExerciseSet(customExerciseName)
                            customExerciseName = ""
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Dodaj serię")
                        }
                    }
                }

                itemsIndexed(state.sets) { index, setItem ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(setItem.exerciseName, style = MaterialTheme.typography.labelLarge)
                                Text("Seria ${setItem.setNumber}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedTextField(
                                value = setItem.weightText,
                                onValueChange = { viewModel.updateSet(index, weight = it) },
                                label = { Text("kg") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = setItem.repsText,
                                onValueChange = { viewModel.updateSet(index, reps = it) },
                                label = { Text("Powt.") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = setItem.isCompleted,
                                onCheckedChange = { checked ->
                                    viewModel.updateSet(index, completed = checked)
                                    if (checked) viewModel.startRestTimer(60)
                                }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::onNotesChange,
                    label = { Text("Notatka po treningu") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = viewModel::finishAndSave,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Zakończ i zapisz trening")
                }
            }
        }
    }
}

private fun formatPace(elapsedSeconds: Long, distanceMeters: Float): String {
    if (distanceMeters < 10f || elapsedSeconds <= 0L) return "--:-- /km"
    val secondsPerKm = (elapsedSeconds / (distanceMeters / 1000f)).toLong()
    val min = secondsPerKm / 60
    val sec = secondsPerKm % 60
    return if (min > 99) "--:-- /km" else String.format("%d:%02d /km", min, sec)
}