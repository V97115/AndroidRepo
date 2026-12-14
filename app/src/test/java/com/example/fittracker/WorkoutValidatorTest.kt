package com.example.fittracker

import com.example.fittracker.domain.WorkoutValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutValidatorTest {

    @Test
    fun `pusta nazwa planu jest odrzucana`() {
        val result = WorkoutValidator.validatePlanName("   ")
        assertFalse(result.isValid)
    }

    @Test
    fun `poprawna nazwa planu przechodzi walidacje`() {
        val result = WorkoutValidator.validatePlanName("FBW Plan A")
        assertTrue(result.isValid)
    }

    @Test
    fun `ujemny ciezar lub zero powtorzen jest odrzucane`() {
        assertFalse(WorkoutValidator.validateSet("0", "50").isValid)
        assertFalse(WorkoutValidator.validateSet("10", "-5").isValid)
        assertFalse(WorkoutValidator.validateSet("10", "1500").isValid)
    }

    @Test
    fun `poprawna seria przechodzi walidacje`() {
        assertTrue(WorkoutValidator.validateSet("8", "82.5").isValid)
    }
}