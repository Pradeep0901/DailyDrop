package com.example.dailydrop

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class FirebaseHelper() {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val userRef get() = db.collection("users").document(auth.currentUser?.uid ?: "user_default")

    /**
     * Saves the current daily state including tasks and streaks.
     */
    fun saveDailyState(streak: Int, bestStreak: Int, date: String, tasks: List<TaskModel>) {
        val taskMaps = tasks.map { 
            mapOf(
                "title" to it.title,
                "category" to it.category.name,
                "difficulty" to it.difficulty.name,
                "completed" to it.completed
            )
        }

        val data = hashMapOf(
            "currentStreak" to streak,
            "bestStreak" to bestStreak,
            "lastGenerationDate" to date,
            "dailyTasks" to taskMaps
        )

        userRef.set(data, SetOptions.merge())
            .addOnSuccessListener { Log.d("Firebase", "State saved successfully") }
            .addOnFailureListener { e -> Log.e("Firebase", "Save failed", e) }
    }

    /**
     * Updates only the completion status of tasks.
     */
    fun updateTaskCompletion(tasks: List<TaskModel>) {
        val taskMaps = tasks.map { 
            mapOf(
                "title" to it.title,
                "category" to it.category.name,
                "difficulty" to it.difficulty.name,
                "completed" to it.completed
            )
        }
        userRef.update("dailyTasks", taskMaps)
            .addOnFailureListener { e -> Log.e("Firebase", "Update failed", e) }
    }

    /**
     * Records a snapshot of progress in the history sub-collection.
     */
    fun recordHistory(date: String, completed: Int, total: Int) {
        val historyData = mapOf(
            "completedCount" to completed,
            "totalCount" to total,
            "timestamp" to com.google.firebase.Timestamp.now()
        )
        userRef.collection("history").document(date).set(historyData)
    }

    /**
     * Fetches user data for sync.
     */
    fun fetchUserData(onResult: (Map<String, Any>?) -> Unit) {
        userRef.get()
            .addOnSuccessListener { document -> onResult(document.data) }
            .addOnFailureListener { onResult(null) }
    }
}
