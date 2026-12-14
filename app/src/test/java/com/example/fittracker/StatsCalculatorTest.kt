package com.example.fittracker

import com.example.fittracker.data.local.LoggedSetEntity
import com.example.fittracker.domain.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun `poprawnie liczy objetosc tylko z ukonczonych serii`() {
        val sets = listOf(
            LoggedSetEntity(sessionId = 1, exerciseName = "Przysiad", setNumber = 1, reps = 10, weightKg = 80.0, isCompleted = true),
            LoggedSetEntity(sessionId = 1, exerciseName = "Przysiad", setNumber = 2, reps = 8, weightKg = 80.0, isCompleted = false)
        )
        assertEquals(800.0, StatsCalculator.calculateSessionVolume(sets), 0.01)
    }

    @Test
    fun `poprawnie oblicza szacowane 1RM wzorem Epleya`() {
        assertEquals(100.0, StatsCalculator.calculateEstimated1RM(100.0, 1), 0.01)
        assertEquals(133.3, StatsCalculator.calculateEstimated1RM(100.0, 10), 0.1)
    }
}