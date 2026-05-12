package com.example.dailydrop

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.dailydrop.databinding.ItemTaskBinding

class TaskAdapter(
    private val tasks: List<TaskModel>,
    private val onTaskChanged: (List<TaskModel>) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    class TaskViewHolder(val binding: ItemTaskBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        
        // Entry Animation
        holder.itemView.alpha = 0f
        holder.itemView.translationY = 50f
        holder.itemView.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(400)
            .setStartDelay(position * 100L)
            .start()

        holder.binding.apply {
            tvTaskTitle.text = task.title
            tvCategoryLabel.text = task.category.displayName.uppercase()
            tvDifficultyBadge.text = task.difficulty.name
            
            cbTask.setOnCheckedChangeListener(null)
            cbTask.isChecked = task.completed
            updateTaskStyle(holder, task.completed)

            cbTask.setOnCheckedChangeListener { _, isChecked ->
                task.completed = isChecked
                
                // Animation
                taskCard.animate()
                    .scaleX(if (isChecked) 0.96f else 1.0f)
                    .scaleY(if (isChecked) 0.96f else 1.0f)
                    .setDuration(250)
                    .start()

                updateTaskStyle(holder, isChecked)
                
                // Notify parent to save state
                onTaskChanged(tasks)
            }

            // Category Styling
            val (bgColor, textColor) = when(task.category) {
                TaskCategory.HEALTH -> "#DCFCE7" to "#166534"
                TaskCategory.PRODUCTIVITY -> "#E0E7FF" to "#3730A3"
                TaskCategory.FITNESS -> "#FFEDD5" to "#9A3412"
                TaskCategory.MINDFULNESS -> "#F3E8FF" to "#6B21A8"
                TaskCategory.LEARNING -> "#CFFAFE" to "#075985"
            }
            tvCategoryLabel.backgroundTintList = ColorStateList.valueOf(Color.parseColor(bgColor))
            tvCategoryLabel.setTextColor(Color.parseColor(textColor))

            // Difficulty Styling
            val (diffBg, diffText) = when(task.difficulty) {
                TaskDifficulty.EASY -> "#F0FDF4" to "#15803D"
                TaskDifficulty.MEDIUM -> "#FEFCE8" to "#A16207"
                TaskDifficulty.HARD -> "#FEF2F2" to "#B91C1C"
            }
            tvDifficultyBadge.backgroundTintList = ColorStateList.valueOf(Color.parseColor(diffBg))
            tvDifficultyBadge.setTextColor(Color.parseColor(diffText))
        }
    }

    private fun updateTaskStyle(holder: TaskViewHolder, isCompleted: Boolean) {
        holder.binding.apply {
            if (isCompleted) {
                tvTaskTitle.paintFlags = tvTaskTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tvTaskTitle.alpha = 0.5f
                taskCard.alpha = 0.7f
            } else {
                tvTaskTitle.paintFlags = tvTaskTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                tvTaskTitle.alpha = 1.0f
                taskCard.alpha = 1.0f
            }
        }
    }

    override fun getItemCount() = tasks.size
}
