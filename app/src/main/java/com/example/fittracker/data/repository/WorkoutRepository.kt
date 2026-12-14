package com.example.fittracker.data.repository

import com.example.fittracker.data.local.ExerciseProgressRow
import com.example.fittracker.data.local.LoggedSetEntity
import com.example.fittracker.data.local.PlanExerciseEntity
import com.example.fittracker.data.local.PlanWithExercises
import com.example.fittracker.data.local.SessionVolumeRow
import com.example.fittracker.data.local.SessionWithSets
import com.example.fittracker.data.local.WorkoutPlanDao
import com.example.fittracker.data.local.WorkoutPlanEntity
import com.example.fittracker.data.local.WorkoutSessionDao
import com.example.fittracker.data.local.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun getAllPlans(): Flow<List<PlanWithExercises>>
    suspend fun getPlanById(id: Long): PlanWithExercises?
    suspend fun savePlan(plan: WorkoutPlanEntity, exercises: List<PlanExerciseEntity>): Result<Long>
    suspend fun deletePlan(plan: WorkoutPlanEntity): Result<Unit>

    fun getAllSessions(): Flow<List<SessionWithSets>>
    suspend fun saveSession(session: WorkoutSessionEntity, sets: List<LoggedSetEntity>): Result<Long>
    suspend fun updateSessionNotes(sessionId: Long, notes: String): Result<Unit>
    suspend fun deleteSession(session: WorkoutSessionEntity): Result<Unit>

    fun getSessionVolumes(): Flow<List<SessionVolumeRow>>
    fun getDistinctExerciseNames(): Flow<List<String>>
    fun getExerciseProgress(exerciseName: String): Flow<List<ExerciseProgressRow>>
}

class WorkoutRepositoryImpl(
    private val planDao: WorkoutPlanDao,
    private val sessionDao: WorkoutSessionDao
) : WorkoutRepository {

    override fun getAllPlans() = planDao.getAllPlansWithExercises()

    override suspend fun getPlanById(id: Long) = planDao.getPlanWithExercises(id)

    override suspend fun savePlan(
        plan: WorkoutPlanEntity,
        exercises: List<PlanExerciseEntity>
    ): Result<Long> = runCatching {
        planDao.savePlanWithExercises(plan, exercises)
    }

    override suspend fun deletePlan(plan: WorkoutPlanEntity): Result<Unit> = runCatching {
        planDao.deletePlan(plan)
    }

    override fun getAllSessions() = sessionDao.getAllSessionsWithSets()

    override suspend fun saveSession(
        session: WorkoutSessionEntity,
        sets: List<LoggedSetEntity>
    ): Result<Long> = runCatching {
        sessionDao.saveFullSession(session, sets)
    }

    override suspend fun updateSessionNotes(sessionId: Long, notes: String): Result<Unit> = runCatching {
        sessionDao.updateNotes(sessionId, notes)
    }

    override suspend fun deleteSession(session: WorkoutSessionEntity): Result<Unit> = runCatching {
        sessionDao.deleteSession(session)
    }

    override fun getSessionVolumes() = sessionDao.getSessionVolumes()

    override fun getDistinctExerciseNames() = sessionDao.getDistinctExerciseNames()

    override fun getExerciseProgress(exerciseName: String) = sessionDao.getExerciseProgress(exerciseName)
}