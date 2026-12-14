package com.example.fittracker

import com.example.fittracker.data.local.PlanWithExercises
import com.example.fittracker.data.local.WorkoutPlanEntity
import com.example.fittracker.data.repository.WorkoutRepository
import com.example.fittracker.ui.screens.PlansViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlansViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `pobiera plany i raportuje blad przy nieudanym usuwaniu`() = runTest(dispatcher) {
        val plan = WorkoutPlanEntity(id = 1, name = "Push")
        val repo = mockk<WorkoutRepository>()
        every { repo.getAllPlans() } returns flowOf(listOf(PlanWithExercises(plan, emptyList())))
        coEvery { repo.deletePlan(plan) } returns Result.failure(RuntimeException("DB error"))

        val vm = PlansViewModel(repo)
        val collectJob = launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.plans.size)

        vm.deletePlan(plan)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.errorMessage)
        collectJob.cancel()
    }
}