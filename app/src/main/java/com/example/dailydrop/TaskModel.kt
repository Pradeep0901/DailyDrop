package com.example.dailydrop

import java.util.Date

/**
 * Data model representing a single task in the DailyDrop app.
 */
data class TaskModel(
    val title: String,
    val category: TaskCategory,
    val difficulty: TaskDifficulty,
    var completed: Boolean = false,
    val date: Date = Date()
)

/**
 * predefined categories for tasks.
 */
enum class TaskCategory(val displayName: String) {
    HEALTH("Health"),
    PRODUCTIVITY("Productivity"),
    FITNESS("Fitness"),
    MINDFULNESS("Mindfulness"),
    LEARNING("Learning")
}

/**
 * Difficulty levels for tasks.
 */
enum class TaskDifficulty {
    EASY, MEDIUM, HARD
}
