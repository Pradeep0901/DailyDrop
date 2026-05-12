package com.example.dailydrop

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.dailydrop.databinding.ActivitySettingsBinding
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        updateAuthUI()

        binding.btnAuthAction.setOnClickListener {
            if (auth.currentUser == null) {
                // For simplicity in this demo, we'll do an anonymous sign-in
                // or you could launch a full Firebase Auth UI
                signInAnonymously()
            } else {
                auth.signOut()
                updateAuthUI()
                Snackbar.make(binding.root, "Signed out", Snackbar.LENGTH_SHORT).show()
            }
        }

        val prefs = getSharedPreferences("daily_drop_prefs", Context.MODE_PRIVATE)

        // Setup Dark Mode Switch
        val isDarkMode = prefs.getBoolean("dark_mode", false)
        binding.switchDarkMode.isChecked = isDarkMode
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("dark_mode", isChecked).apply()
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        // Setup Notifications Switch
        val notificationsEnabled = prefs.getBoolean("notifications_enabled", true)
        binding.switchNotifications.isChecked = notificationsEnabled
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notifications_enabled", isChecked).apply()
            val status = if (isChecked) "enabled" else "disabled"
            Snackbar.make(binding.root, "Daily reminders $status", Snackbar.LENGTH_SHORT).show()
        }

        // Setup Reset Progress
        binding.btnReset.setOnClickListener {
            showResetConfirmationDialog()
        }

        // Back Button
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun updateAuthUI() {
        val user = auth.currentUser
        if (user != null) {
            binding.tvAccountStatus.text = "Cloud Sync Active"
            binding.tvAccountEmail.text = user.email ?: "Anonymous User"
            binding.btnAuthAction.text = "Sign Out"
            binding.ivUserAvatar.setImageResource(android.R.drawable.presence_online)
        } else {
            binding.tvAccountStatus.text = "Sync via Cloud"
            binding.tvAccountEmail.text = "Not signed in"
            binding.btnAuthAction.text = "Sign In"
            binding.ivUserAvatar.setImageResource(android.R.drawable.ic_menu_myplaces)
        }
    }

    private fun signInAnonymously() {
        auth.signInAnonymously().addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                updateAuthUI()
                Snackbar.make(binding.root, "Sync enabled successfully!", Snackbar.LENGTH_SHORT).show()
            } else {
                Snackbar.make(binding.root, "Authentication failed.", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun showResetConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Reset Progress")
            .setMessage("Are you sure you want to clear all your streaks and task history? This action cannot be undone.")
            .setPositiveButton("Reset") { _, _ ->
                resetAllData()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun resetAllData() {
        val prefs = getSharedPreferences("daily_drop_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            remove("current_streak")
            remove("best_streak")
            remove("last_completed_date")
            remove("total_completed_tasks")
            remove("task_history")
            remove("daily_tasks")
            remove("last_generation_date")
            apply()
        }
        
        Snackbar.make(binding.root, "All progress has been reset", Snackbar.LENGTH_LONG).show()
        
        // Optionally restart app or navigate home
        binding.root.postDelayed({
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }, 1500)
    }
}
