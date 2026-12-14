package com.example.fittracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fittracker.data.local.AppDatabase
import com.example.fittracker.data.local.PlanExerciseEntity
import com.example.fittracker.data.local.WorkoutPlanEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutDatabaseTest {
    private lateinit var db: AppDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun zapisujeIUsuwaPlanKaskadowo() = runBlocking {
        val dao = db.workoutPlanDao()
        val planId = dao.savePlanWithExercises(
            WorkoutPlanEntity(name = "Pull"),
            listOf(PlanExerciseEntity(planId = 0, name = "Podciąganie", muscleGroup = "Plecy", targetSets = 4, targetReps = 8))
        )

        val loaded = dao.getPlanWithExercises(planId)
        assertEquals("Pull", loaded?.plan?.name)
        assertEquals(1, loaded?.exercises?.size)

        dao.deletePlan(loaded!!.plan)
        assertNull(dao.getPlanWithExercises(planId))
        assertEquals(0, dao.getAllPlansWithExercises().first().size)
    }
}