package com.example.dailydrop

import java.util.Date

/**
 * Utility object to provide sample data for the DailyDrop app.
 */
object SampleTasks {
    val list = listOf(
        TaskModel(
            title = "Morning Yoga Flow",
            category = TaskCategory.FITNESS,
            difficulty = TaskDifficulty.MEDIUM,
            completed = true
        ),
        TaskModel(
            title = "Drink 2L of Water",
            category = TaskCategory.HEALTH,
            difficulty = TaskDifficulty.EASY,
            completed = false
        ),
        TaskModel(
            title = "10 Minutes Meditation",
            category = TaskCategory.MINDFULNESS,
            difficulty = TaskDifficulty.EASY,
            completed = true
        ),
        TaskModel(
            title = "Write Daily Code",
            category = TaskCategory.LEARNING,
            difficulty = TaskDifficulty.HARD,
            completed = false
        ),
        TaskModel(
            title = "Review Weekly Goals",
            category = TaskCategory.PRODUCTIVITY,
            difficulty = TaskDifficulty.MEDIUM,
            completed = false
        ),
        TaskModel(
            title = "Eat a Green Salad",
            category = TaskCategory.HEALTH,
            difficulty = TaskDifficulty.EASY,
            completed = true
        ),
        TaskModel(
            title = "Read 15 Pages",
            category = TaskCategory.LEARNING,
            difficulty = TaskDifficulty.MEDIUM,
            completed = false
        )
    )
}
