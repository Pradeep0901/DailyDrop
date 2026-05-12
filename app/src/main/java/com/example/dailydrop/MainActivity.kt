package com.example.dailydrop

import android.animation.AnimatorInflater
import android.animation.AnimatorSet
import android.content.Intent
import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dailydrop.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var taskProvider: TaskProvider
    private lateinit var firebaseHelper: FirebaseHelper
    private lateinit var dailyTasks: List<TaskModel>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Load and apply theme before inflation
        val prefs = getSharedPreferences("daily_drop_prefs", Context.MODE_PRIVATE)
        val isDarkMode = prefs.getBoolean("dark_mode", false)
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set switch state
        binding.switchTheme.isChecked = isDarkMode
        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        taskProvider = TaskProvider(this)
        firebaseHelper = FirebaseHelper() // Default user
        dailyTasks = taskProvider.getDailyTasks()

        // Sync fresh day to Firebase
        if (dailyTasks.isNotEmpty()) {
            firebaseHelper.saveDailyState(
                taskProvider.getStreak(),
                taskProvider.getBestStreak(),
                SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date()),
                dailyTasks
            )
        }

        setupHeader()
        setupRecyclerView()
        updateUIState()
        setupBottomNavigation()
        apply3DAnimation()
        displayMotivationalQuote()
        syncFromFirebase()
    }

    private fun syncFromFirebase() {
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            firebaseHelper.fetchUserData { data ->
                if (data != null) {
                    val remoteDate = data["lastGenerationDate"] as? String
                    val today = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                    
                    // If remote data is from today and local tasks are different, we might want to sync
                    // For now, let's just ensure the streak and best streak are synced
                    val remoteStreak = (data["currentStreak"] as? Long)?.toInt() ?: 0
                    val remoteBest = (data["bestStreak"] as? Long)?.toInt() ?: 0
                    
                    val localStreak = taskProvider.getStreak()
                    val localBest = taskProvider.getBestStreak()
                    
                    if (remoteStreak > localStreak || remoteBest > localBest) {
                        taskProvider.syncStreaks(remoteStreak, remoteBest)
                        updateUIState()
                        Snackbar.make(binding.root, "Streaks synced from cloud!", Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }


    private fun setupHeader() {
        val sdf = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
        binding.tvDate.text = sdf.format(Date())
        
        // Dynamic greeting based on time of day
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 0..11 -> "Good Morning,"
            in 12..16 -> "Good Afternoon,"
            else -> "Good Evening,"
        }
        binding.tvGreeting.text = "$greeting Pradeep!"
    }

    private fun displayMotivationalQuote() {
        val quotes = listOf(
            "Small drops make an ocean.",
            "Consistency is the companion of success.",
            "Progress over perfection.",
            "Discipline is choosing between what you want now and what you want most.",
            "Don't stop until you're proud.",
            "Your only limit is you."
        )
        binding.tvQuote.text = "\"${quotes.random()}\""
    }

    private fun updateUIState() {
        if (dailyTasks.isEmpty()) {
            binding.rvTasks.visibility = android.view.View.GONE
            binding.emptyState.visibility = android.view.View.VISIBLE
            binding.progressBar.setProgress(0, true)
            binding.tvProgressPercent.text = "0%"
            return
        } else {
            binding.rvTasks.visibility = android.view.View.VISIBLE
            binding.emptyState.visibility = android.view.View.GONE
        }

        val completedCount = dailyTasks.count { it.completed }
        val totalCount = dailyTasks.size
        val progress = if (totalCount > 0) (completedCount * 100) / totalCount else 0

        // Update Progress Bar
        binding.progressBar.setProgress(progress, true)
        binding.tvProgressPercent.text = "$progress%"

        // Update Streak
        val streak = taskProvider.getStreak()
        binding.tvStreakCount.text = "🔥 $streak Days"

        if (progress == 100 && completedCount > 0) {
            triggerCelebration()
            // Record completion history to Firebase
            val today = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            firebaseHelper.recordHistory(today, completedCount, totalCount)
        }
    }

    private fun triggerCelebration() {
        // Confetti effect
        val party = Party(
            speed = 0f,
            maxSpeed = 30f,
            damping = 0.9f,
            spread = 360,
            colors = listOf(0xfce18a, 0xff726d, 0xf4306d, 0xb48def),
            emitter = Emitter(duration = 100, TimeUnit.MILLISECONDS).max(100),
            position = Position.Relative(0.5, 0.3)
        )
        binding.konfettiView.start(party)

        // Show Success Dialog
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Day Complete! 🎉")
            .setMessage("You've finished all your tasks for today. Your streak is now ${taskProvider.getStreak()} days!")
            .setPositiveButton("Awesome") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun setupRecyclerView() {
        binding.rvTasks.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = TaskAdapter(dailyTasks) { updatedTasks ->
                taskProvider.persistTaskState(updatedTasks)
                val newStreak = taskProvider.handleStreak(updatedTasks)
                
                // Update Firebase on every check/uncheck
                firebaseHelper.updateTaskCompletion(updatedTasks)
                firebaseHelper.saveDailyState(
                    newStreak,
                    taskProvider.getBestStreak(),
                    SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date()),
                    updatedTasks
                )

                updateUIState()
            }
            isNestedScrollingEnabled = false
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    true
                }
                R.id.nav_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java))
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun apply3DAnimation() {
        val set = AnimatorInflater.loadAnimator(this, R.animator.card_3d_flip) as AnimatorSet
        set.setTarget(binding.streakCard)
        
        binding.streakCard.setOnClickListener {
            if (set.isRunning) {
                set.pause()
                binding.streakCard.rotationY = 0f
            } else {
                set.start()
            }
        }
        binding.progressCard.cameraDistance = 8000 * resources.displayMetrics.density
    }
}
