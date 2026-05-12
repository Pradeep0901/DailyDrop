package com.example.dailydrop

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*

class TaskProvider(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("daily_drop_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val KEY_LAST_DATE = "last_generation_date"
    private val KEY_DAILY_TASKS = "daily_tasks"
    private val KEY_CURRENT_STREAK = "current_streak"
    private val KEY_BEST_STREAK = "best_streak"
    private val KEY_LAST_COMPLETED_DATE = "last_completed_date"
    private val KEY_TOTAL_COMPLETED_TASKS = "total_completed_tasks"
    private val KEY_HISTORY = "task_history"

    /**
     * Pool of all possible tasks categorized by difficulty for adaptive logic.
     */
    private val taskPool = listOf(
        // EASY
        TaskModel("Drink 2L of Water", TaskCategory.HEALTH, TaskDifficulty.EASY),
        TaskModel("10 Minutes Meditation", TaskCategory.MINDFULNESS, TaskDifficulty.EASY),
        TaskModel("Take a 20min Walk", TaskCategory.FITNESS, TaskDifficulty.EASY),
        TaskModel("Eat a Fruit", TaskCategory.HEALTH, TaskDifficulty.EASY),
        TaskModel("Stretch for 5 Mins", TaskCategory.FITNESS, TaskDifficulty.EASY),
        TaskModel("Write 1 Gratitude Note", TaskCategory.MINDFULNESS, TaskDifficulty.EASY),
        TaskModel("Organize Desk (5m)", TaskCategory.PRODUCTIVITY, TaskDifficulty.EASY),

        // MEDIUM
        TaskModel("Morning Yoga Flow", TaskCategory.FITNESS, TaskDifficulty.MEDIUM),
        TaskModel("Review Weekly Goals", TaskCategory.PRODUCTIVITY, TaskDifficulty.MEDIUM),
        TaskModel("Read 15 Pages", TaskCategory.LEARNING, TaskDifficulty.MEDIUM),
        TaskModel("No Social Media (1hr)", TaskCategory.MINDFULNESS, TaskDifficulty.MEDIUM),
        TaskModel("Plan Your Next Day", TaskCategory.PRODUCTIVITY, TaskDifficulty.MEDIUM),
        TaskModel("Cook a Healthy Meal", TaskCategory.HEALTH, TaskDifficulty.MEDIUM),
        TaskModel("DuoLingo Lesson", TaskCategory.LEARNING, TaskDifficulty.MEDIUM),

        // HARD
        TaskModel("Write Daily Code", TaskCategory.LEARNING, TaskDifficulty.HARD),
        TaskModel("45 Minute Workout", TaskCategory.FITNESS, TaskDifficulty.HARD),
        TaskModel("Read 40 Pages", TaskCategory.LEARNING, TaskDifficulty.HARD),
        TaskModel("Finish Major Project Task", TaskCategory.PRODUCTIVITY, TaskDifficulty.HARD),
        TaskModel("Wake up at 6 AM", TaskCategory.HEALTH, TaskDifficulty.HARD),
        TaskModel("Run 5 Kilometers", TaskCategory.FITNESS, TaskDifficulty.HARD),
        TaskModel("Deep Work (2 hours)", TaskCategory.PRODUCTIVITY, TaskDifficulty.HARD)
    )

    fun getDailyTasks(): List<TaskModel> {
        val today = getTodayDate()
        val lastDate = prefs.getString(KEY_LAST_DATE, "")

        if (today != lastDate) {
            checkAndResetStreak(today)
            val newTasks = generateAdaptiveTasks()
            saveTasks(newTasks, today)
            return newTasks
        }
        return loadTasks()
    }

    private fun checkAndResetStreak(today: String) {
        val lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, "")
        val yesterday = getYesterdayDate()

        if (lastCompleted != yesterday && lastCompleted != today) {
            // User missed a day, reset streak
            prefs.edit().putInt(KEY_CURRENT_STREAK, 0).apply()
        }
    }

    fun handleStreak(tasks: List<TaskModel>): Int {
        val allCompleted = tasks.all { it.completed }
        val today = getTodayDate()
        val lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, "")
        var currentStreak = prefs.getInt(KEY_CURRENT_STREAK, 0)

        if (allCompleted && lastCompleted != today) {
            // Completed everything for the first time today
            currentStreak++
            val bestStreak = prefs.getInt(KEY_BEST_STREAK, 0)
            
            prefs.edit().apply {
                putInt(KEY_CURRENT_STREAK, currentStreak)
                putString(KEY_LAST_COMPLETED_DATE, today)
                if (currentStreak > bestStreak) putInt(KEY_BEST_STREAK, currentStreak)
                apply()
            }
        } else if (!allCompleted && lastCompleted == today) {
            // User unchecked a task, decrement streak back
            currentStreak--
            prefs.edit().apply {
                putInt(KEY_CURRENT_STREAK, currentStreak)
                putString(KEY_LAST_COMPLETED_DATE, "") // Reset completion for today
                apply()
            }
        }
        
        // Update total completed tasks count
        updateTotalCompletedCount(tasks)
        
        return currentStreak
    }

    private fun updateTotalCompletedCount(tasks: List<TaskModel>) {
        val completedToday = tasks.count { it.completed }
        // Note: This logic is simple and doesn't handle re-calculation perfectly if user unchecks, 
        // but for a beginner project it works. A better way would be tracking history.
        val total = prefs.getInt(KEY_TOTAL_COMPLETED_TASKS, 0)
        // We actually want to store history to calculate this accurately.
        saveHistory(getTodayDate(), completedToday, tasks.size)
    }

    private fun saveHistory(date: String, completed: Int, total: Int) {
        val historyJson = prefs.getString(KEY_HISTORY, "{}")
        val type = object : TypeToken<MutableMap<String, String>>() {}.type
        val history: MutableMap<String, String> = gson.fromJson(historyJson, type)
        
        history[date] = "$completed/$total"
        prefs.edit().putString(KEY_HISTORY, gson.toJson(history)).apply()
    }

    fun getTotalCompletedTasks(): Int {
        val historyJson = prefs.getString(KEY_HISTORY, "{}")
        val type = object : TypeToken<Map<String, String>>() {}.type
        val history: Map<String, String> = gson.fromJson(historyJson, type)
        
        var total = 0
        history.values.forEach {
            total += it.split("/")[0].toInt()
        }
        return total
    }

    fun getWeeklyHistory(): Pair<List<Int>, List<Int>> {
        val historyJson = prefs.getString(KEY_HISTORY, "{}")
        val type = object : TypeToken<Map<String, String>>() {}.type
        val history: Map<String, String> = gson.fromJson(historyJson, type)
        
        val completedData = mutableListOf<Int>()
        val totalData = mutableListOf<Int>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -6)
        
        for (i in 0..6) {
            val dateKey = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(cal.time)
            val value = history[dateKey] ?: "0/0"
            val parts = value.split("/")
            completedData.add(parts[0].toInt())
            totalData.add(parts[1].toInt())
            cal.add(Calendar.DATE, 1)
        }
        return Pair(completedData, totalData)
    }

    fun getStreakHistory(): List<Int> {
        // Mocking streak history as we don't store it daily yet.
        // In a real app, you'd save the streak value at the end of each day.
        val current = getStreak()
        return listOf(
            maxOf(0, current - 3),
            maxOf(0, current - 2),
            maxOf(0, current - 2),
            maxOf(0, current - 1),
            maxOf(0, current - 1),
            current,
            current
        )
    }

    fun getStreak() = prefs.getInt(KEY_CURRENT_STREAK, 0)
    
    fun getBestStreak() = prefs.getInt(KEY_BEST_STREAK, 0)

    private fun getTodayDate() = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())

    private fun getYesterdayDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -1)
        return SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(cal.time)
    }

    private fun generateAdaptiveTasks(): List<TaskModel> {
        val streak = getStreak()
        val weeklyHistory = getWeeklyHistory()
        
        // Calculate recent performance (last 3 entries)
        val completedLast3 = weeklyHistory.first.takeLast(3).sum()
        val totalLast3 = weeklyHistory.second.takeLast(3).sum()
        val recentPerformance = if (totalLast3 > 0) completedLast3.toFloat() / totalLast3 else 1.0f

        // Determine target difficulty level
        val targetDifficulty = when {
            recentPerformance < 0.4f -> TaskDifficulty.EASY
            streak >= 7 -> TaskDifficulty.HARD
            streak >= 3 -> TaskDifficulty.MEDIUM
            else -> TaskDifficulty.MEDIUM
        }

        val hardTasks = taskPool.filter { it.difficulty == TaskDifficulty.HARD }.shuffled()
        val mediumTasks = taskPool.filter { it.difficulty == TaskDifficulty.MEDIUM }.shuffled()
        val easyTasks = taskPool.filter { it.difficulty == TaskDifficulty.EASY }.shuffled()

        val selectedTasks = mutableListOf<TaskModel>()

        when (targetDifficulty) {
            TaskDifficulty.EASY -> {
                // Focus on rebuilding momentum: 3 Easy, 1 Medium
                selectedTasks.addAll(easyTasks.take(3))
                selectedTasks.add(mediumTasks.first())
            }
            TaskDifficulty.HARD -> {
                // Challenge the user: 2 Hard, 2 Medium, 1 Easy
                selectedTasks.addAll(hardTasks.take(2))
                selectedTasks.addAll(mediumTasks.take(2))
                selectedTasks.add(easyTasks.first())
            }
            TaskDifficulty.MEDIUM -> {
                // Balanced day: 1 Hard, 2 Medium, 1 Easy
                selectedTasks.add(hardTasks.first())
                selectedTasks.addAll(mediumTasks.take(2))
                selectedTasks.add(easyTasks.first())
            }
        }

        return selectedTasks.shuffled().map { it.copy(completed = false) }
    }

    private fun saveTasks(tasks: List<TaskModel>, date: String) {
        val json = gson.toJson(tasks)
        prefs.edit().apply {
            putString(KEY_DAILY_TASKS, json)
            putString(KEY_LAST_DATE, date)
            apply()
        }
    }

    private fun loadTasks(): List<TaskModel> {
        val json = prefs.getString(KEY_DAILY_TASKS, null) ?: return emptyList()
        val type = object : TypeToken<List<TaskModel>>() {}.type
        return gson.fromJson(json, type)
    }

    fun persistTaskState(tasks: List<TaskModel>) {
        val json = gson.toJson(tasks)
        prefs.edit().putString(KEY_DAILY_TASKS, json).apply()
    }

    fun syncStreaks(streak: Int, best: Int) {
        val currentBest = prefs.getInt(KEY_BEST_STREAK, 0)
        prefs.edit().apply {
            putInt(KEY_CURRENT_STREAK, streak)
            if (best > currentBest) putInt(KEY_BEST_STREAK, best)
            apply()
        }
    }
}
