package com.example.fittracker.domain

import com.example.fittracker.data.local.LoggedSetEntity
import kotlin.math.roundToInt

object StatsCalculator {
    private const val KG_TO_LB = 2.20462

    fun calculateSessionVolume(sets: List<LoggedSetEntity>): Double {
        return sets.filter { it.isCompleted }.sumOf { it.reps * it.weightKg }
    }

    fun calculateEstimated1RM(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return ((weightKg * (1.0 + reps / 30.0)) * 10.0).roundToInt() / 10.0
    }

    fun formatWeight(weightKg: Double, usePounds: Boolean): String {
        val value = if (usePounds) weightKg * KG_TO_LB else weightKg
        val unit = if (usePounds) "lb" else "kg"
        return String.format("%.1f %s", value, unit)
    }

    fun formatDuration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format("%02d:%02d:%02d", h, m, s)
        else String.format("%02d:%02d", m, s)
    }
}