package com.example.fittracker.domain

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object WorkoutValidator {

    fun validatePlanName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Nazwa planu nie może być pusta")
            trimmed.length > 50 -> ValidationResult(false, "Maksymalna długość to 50 znaków")
            else -> ValidationResult(true)
        }
    }

    fun validateExerciseInput(name: String, setsText: String, repsText: String): ValidationResult {
        if (name.trim().isEmpty()) {
            return ValidationResult(false, "Podaj nazwę ćwiczenia")
        }
        val sets = setsText.toIntOrNull()
        if (sets == null || sets !in 1..30) {
            return ValidationResult(false, "Liczba serii musi wynosić od 1 do 30")
        }
        val reps = repsText.toIntOrNull()
        if (reps == null || reps !in 1..200) {
            return ValidationResult(false, "Liczba powtórzeń musi wynosić od 1 do 200")
        }
        return ValidationResult(true)
    }

    fun validateSet(repsText: String, weightText: String): ValidationResult {
        val reps = repsText.toIntOrNull()
        if (reps == null || reps <= 0 || reps > 500) {
            return ValidationResult(false, "Powtórzenia muszą być większe od 0")
        }
        val weight = weightText.replace(',', '.').toDoubleOrNull()
        if (weight == null || weight < 0.0 || weight > 1000.0) {
            return ValidationResult(false, "Ciężar musi mieścić się w zakresie 0–1000 kg")
        }
        return ValidationResult(true)
    }
}