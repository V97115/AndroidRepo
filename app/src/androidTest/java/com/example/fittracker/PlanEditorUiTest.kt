package com.example.fittracker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.fittracker.domain.WorkoutValidator
import com.example.fittracker.ui.screens.PlanEditorContent
import com.example.fittracker.ui.screens.PlanEditorUiState
import com.example.fittracker.ui.theme.FitTrackerTheme
import org.junit.Rule
import org.junit.Test

class PlanEditorUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pustyFormularzWyswietlaKomunikatBleduWalidacji() {
        composeRule.setContent {
            var state by remember { mutableStateOf(PlanEditorUiState()) }
            FitTrackerTheme {
                PlanEditorContent(
                    state = state,
                    onNameChange = { state = state.copy(name = it, nameError = null) },
                    onDescriptionChange = {},
                    onNewExerciseNameChange = {},
                    onNewMuscleGroupChange = {},
                    onNewSetsChange = {},
                    onNewRepsChange = {},
                    onAddExercise = {},
                    onRemoveExercise = {},
                    onSave = {
                        val check = WorkoutValidator.validatePlanName(state.name)
                        if (!check.isValid) state = state.copy(nameError = check.errorMessage)
                    },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("save_plan_btn").performClick()
        composeRule.onNodeWithText("Nazwa planu nie może być pusta").assertIsDisplayed()
    }
}