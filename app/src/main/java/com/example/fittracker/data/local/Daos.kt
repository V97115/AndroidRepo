package com.example.fittracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutPlanDao {
    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY createdAt DESC")
    fun getAllPlansWithExercises(): Flow<List<PlanWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_plans WHERE id = :planId")
    suspend fun getPlanWithExercises(planId: Long): PlanWithExercises?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: WorkoutPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: WorkoutPlanEntity)

    @Delete
    suspend fun deletePlan(plan: WorkoutPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<PlanExerciseEntity>)

    @Query("DELETE FROM plan_exercises WHERE planId = :planId")
    suspend fun deleteExercisesForPlan(planId: Long)

    @Transaction
    suspend fun savePlanWithExercises(
        plan: WorkoutPlanEntity,
        exercises: List<PlanExerciseEntity>
    ): Long {
        val planId = if (plan.id == 0L) {
            insertPlan(plan)
        } else {
            updatePlan(plan)
            deleteExercisesForPlan(plan.id)
            plan.id
        }
        val indexed = exercises.mapIndexed { idx, ex ->
            ex.copy(id = 0, planId = planId, orderIndex = idx)
        }
        insertExercises(indexed)
        return planId
    }
}

@Dao
interface WorkoutSessionDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC")
    fun getAllSessionsWithSets(): Flow<List<SessionWithSets>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<LoggedSetEntity>)

    @Query("UPDATE workout_sessions SET notes = :notes WHERE id = :sessionId")
    suspend fun updateNotes(sessionId: Long, notes: String)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Transaction
    suspend fun saveFullSession(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Long {
        val sessionId = insertSession(session)
        insertSets(sets.map { it.copy(id = 0, sessionId = sessionId) })
        return sessionId
    }

    @Query(
        """
        SELECT s.startedAt AS dateMillis, COALESCE(SUM(l.reps * l.weightKg), 0.0) AS totalVolume
        FROM workout_sessions s
        LEFT JOIN logged_sets l ON s.id = l.sessionId AND l.isCompleted = 1
        GROUP BY s.id
        ORDER BY s.startedAt ASC
        """
    )
    fun getSessionVolumes(): Flow<List<SessionVolumeRow>>

    @Query("SELECT DISTINCT exerciseName FROM logged_sets WHERE isCompleted = 1 ORDER BY exerciseName ASC")
    fun getDistinctExerciseNames(): Flow<List<String>>

    @Query(
        """
        SELECT s.startedAt AS dateMillis, MAX(l.weightKg) AS maxWeight, MAX(l.reps) AS maxReps
        FROM logged_sets l
        INNER JOIN workout_sessions s ON s.id = l.sessionId
        WHERE l.exerciseName = :exerciseName AND l.isCompleted = 1
        GROUP BY s.id
        ORDER BY s.startedAt ASC
        """
    )
    fun getExerciseProgress(exerciseName: String): Flow<List<ExerciseProgressRow>>
}