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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.data.local.PlanExerciseEntity
import com.example.fittracker.data.local.PlanWithExercises
import com.example.fittracker.data.local.WorkoutPlanEntity
import com.example.fittracker.data.repository.WorkoutRepository
import com.example.fittracker.domain.WorkoutValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// --- LISTA PLANÓW ---

data class PlansUiState(
    val plans: List<PlanWithExercises> = emptyList(),
    val errorMessage: String? = null
)

class PlansViewModel(private val repository: WorkoutRepository) : ViewModel() {
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlansUiState> = combine(
        repository.getAllPlans(),
        _error
    ) { plans, err ->
        PlansUiState(plans = plans, errorMessage = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlansUiState())

    fun deletePlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch {
            repository.deletePlan(plan).onFailure {
                _error.value = "Nie udało się usunąć planu: ${it.localizedMessage}"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}

@Composable
fun PlansScreen(
    viewModel: PlansViewModel,
    onAddPlan: () -> Unit,
    onEditPlan: (Long) -> Unit,
    onStartWorkout: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var planToDelete by remember { mutableStateOf<WorkoutPlanEntity?>(null) }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            onShowMessage(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddPlan) {
                Icon(Icons.Default.Add, contentDescription = "Dodaj nowy plan treningowy")
            }
        }
    ) { padding ->
        if (state.plans.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Brak planów treningowych", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Kliknij przycisk + w prawym dolnym rogu, aby dodać pierwszy plan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.plans, key = { it.plan.id }) { item ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.plan.name, style = MaterialTheme.typography.titleMedium)
                                Row {
                                    IconButton(onClick = { onEditPlan(item.plan.id) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edytuj plan")
                                    }
                                    IconButton(onClick = { planToDelete = item.plan }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Usuń plan")
                                    }
                                }
                            }
                            if (item.plan.description.isNotBlank()) {
                                Text(
                                    item.plan.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            item.exercises.forEach { ex ->
                                Text(
                                    "• ${ex.name} (${ex.targetSets}×${ex.targetReps})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onStartWorkout(item.plan.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text("Rozpocznij trening", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    planToDelete?.let { plan ->
        AlertDialog(
            onDismissRequest = { planToDelete = null },
            title = { Text("Usunąć plan?") },
            text = { Text("Plan \"${plan.name}\" i wszystkie jego ćwiczenia zostaną trwale usunięte.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePlan(plan)
                    planToDelete = null
                }) { Text("Usuń") }
            },
            dismissButton = {
                TextButton(onClick = { planToDelete = null }) { Text("Anuluj") }
            }
        )
    }
}

// --- EDYTOR PLANU ---

data class DraftExercise(
    val name: String,
    val muscleGroup: String,
    val targetSets: Int,
    val targetReps: Int
)

data class PlanEditorUiState(
    val planId: Long = 0L,
    val name: String = "",
    val description: String = "",
    val nameError: String? = null,
    val exercises: List<DraftExercise> = emptyList(),
    val newExerciseName: String = "",
    val newMuscleGroup: String = "Ogólne",
    val newSets: String = "3",
    val newReps: String = "10",
    val exerciseError: String? = null,
    val isSaved: Boolean = false,
    val saveError: String? = null
)

class PlanEditorViewModel(private val repository: WorkoutRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(PlanEditorUiState())
    val uiState: StateFlow<PlanEditorUiState> = _uiState.asStateFlow()

    fun loadPlan(planId: Long) {
        if (planId <= 0L) {
            _uiState.value = PlanEditorUiState()
            return
        }
        viewModelScope.launch {
            val loaded = repository.getPlanById(planId) ?: return@launch
            _uiState.value = PlanEditorUiState(
                planId = loaded.plan.id,
                name = loaded.plan.name,
                description = loaded.plan.description,
                exercises = loaded.exercises.sortedBy { it.orderIndex }.map {
                    DraftExercise(it.name, it.muscleGroup, it.targetSets, it.targetReps)
                }
            )
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onNewExerciseNameChange(value: String) = _uiState.update { it.copy(newExerciseName = value, exerciseError = null) }
    fun onNewMuscleGroupChange(value: String) = _uiState.update { it.copy(newMuscleGroup = value) }
    fun onNewSetsChange(value: String) = _uiState.update { it.copy(newSets = value, exerciseError = null) }
    fun onNewRepsChange(value: String) = _uiState.update { it.copy(newReps = value, exerciseError = null) }

    fun addExercise() {
        val current = _uiState.value
        val result = WorkoutValidator.validateExerciseInput(
            current.newExerciseName, current.newSets, current.newReps
        )
        if (!result.isValid) {
            _uiState.update { it.copy(exerciseError = result.errorMessage) }
            return
        }
        val item = DraftExercise(
            name = current.newExerciseName.trim(),
            muscleGroup = current.newMuscleGroup.trim().ifEmpty { "Ogólne" },
            targetSets = current.newSets.toInt(),
            targetReps = current.newReps.toInt()
        )
        _uiState.update {
            it.copy(
                exercises = it.exercises + item,
                newExerciseName = "",
                exerciseError = null
            )
        }
    }

    fun removeExercise(index: Int) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.filterIndexed { i, _ -> i != index })
        }
    }

    fun savePlan() {
        val current = _uiState.value
        val nameCheck = WorkoutValidator.validatePlanName(current.name)
        if (!nameCheck.isValid) {
            _uiState.update { it.copy(nameError = nameCheck.errorMessage) }
            return
        }
        if (current.exercises.isEmpty()) {
            _uiState.update { it.copy(exerciseError = "Dodaj co najmniej jedno ćwiczenie do planu") }
            return
        }

        viewModelScope.launch {
            val planEntity = WorkoutPlanEntity(
                id = current.planId,
                name = current.name.trim(),
                description = current.description.trim()
            )
            val exEntities = current.exercises.mapIndexed { idx, ex ->
                PlanExerciseEntity(
                    planId = current.planId,
                    name = ex.name,
                    muscleGroup = ex.muscleGroup,
                    targetSets = ex.targetSets,
                    targetReps = ex.targetReps,
                    orderIndex = idx
                )
            }
            repository.savePlan(planEntity, exEntities)
                .onSuccess { _uiState.update { it.copy(isSaved = true) } }
                .onFailure { err -> _uiState.update { it.copy(saveError = err.localizedMessage) } }
        }
    }
}

@Composable
fun PlanEditorScreen(
    planId: Long,
    viewModel: PlanEditorViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(planId) { viewModel.loadPlan(planId) }
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }
    LaunchedEffect(state.saveError) { state.saveError?.let(onShowMessage) }

    PlanEditorContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onNewExerciseNameChange = viewModel::onNewExerciseNameChange,
        onNewMuscleGroupChange = viewModel::onNewMuscleGroupChange,
        onNewSetsChange = viewModel::onNewSetsChange,
        onNewRepsChange = viewModel::onNewRepsChange,
        onAddExercise = viewModel::addExercise,
        onRemoveExercise = viewModel::removeExercise,
        onSave = viewModel::savePlan,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanEditorContent(
    state: PlanEditorUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onNewExerciseNameChange: (String) -> Unit,
    onNewMuscleGroupChange: (String) -> Unit,
    onNewSetsChange: (String) -> Unit,
    onNewRepsChange: (String) -> Unit,
    onAddExercise: () -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.planId == 0L) "Nowy plan" else "Edycja planu") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text("Nazwa planu *") },
                isError = state.nameError != null,
                supportingText = state.nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_name_input")
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = { Text("Opis (opcjonalnie)") },
                modifier = Modifier.fillMaxWidth()
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Dodaj ćwiczenie", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = state.newExerciseName,
                        onValueChange = onNewExerciseNameChange,
                        label = { Text("Nazwa ćwiczenia (np. Przysiad)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_name_input")
                    )
                    OutlinedTextField(
                        value = state.newMuscleGroup,
                        onValueChange = onNewMuscleGroupChange,
                        label = { Text("Partia mięśniowa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.newSets,
                            onValueChange = onNewSetsChange,
                            label = { Text("Serie") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.newReps,
                            onValueChange = onNewRepsChange,
                            label = { Text("Powtórzenia") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    state.exerciseError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = onAddExercise,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_exercise_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Dodaj do listy", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            state.exercises.forEachIndexed { index, ex ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${ex.muscleGroup} • ${ex.targetSets} serii × ${ex.targetReps} powt.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { onRemoveExercise(index) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Usuń ćwiczenie")
                        }
                    }
                }
            }

            Button(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_plan_btn")
            ) {
                Text("Zapisz plan")
            }
        }
    }
}