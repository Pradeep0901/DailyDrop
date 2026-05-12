package com.example.dailydrop

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.dailydrop.databinding.ActivityStatsBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.*

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private lateinit var taskProvider: TaskProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        taskProvider = TaskProvider(this)

        setupBarChart()
        setupStreakChart()
        setupStats()
        applyEntranceAnimations()

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun applyEntranceAnimations() {
        binding.chartCard.alpha = 0f
        binding.chartCard.translationY = 100f
        binding.streakChartCard.alpha = 0f
        binding.streakChartCard.translationY = 100f
        
        binding.chartCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600)
            .setStartDelay(200)
            .start()

        binding.streakChartCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(600)
            .setStartDelay(400)
            .start()
    }

    private fun setupStats() {
        binding.tvBestStreak.text = taskProvider.getBestStreak().toString()
        binding.tvTotalCompleted.text = taskProvider.getTotalCompletedTasks().toString()
    }

    private fun setupBarChart() {
        val (completed, total) = taskProvider.getWeeklyHistory()
        val entriesCompleted = ArrayList<BarEntry>()
        val entriesMissed = ArrayList<BarEntry>()
        
        completed.forEachIndexed { index, count ->
            entriesCompleted.add(BarEntry(index.toFloat(), count.toFloat()))
            val missed = maxOf(0, total[index] - count)
            entriesMissed.add(BarEntry(index.toFloat(), missed.toFloat()))
        }

        val setCompleted = BarDataSet(entriesCompleted, "Completed")
        setCompleted.color = Color.parseColor("#4F46E5") // Indigo
        setCompleted.setDrawValues(false)

        val setMissed = BarDataSet(entriesMissed, "Missed")
        setMissed.color = Color.parseColor("#E2E8F0") // Gray
        setMissed.setDrawValues(false)

        val barData = BarData(setCompleted, setMissed)
        barData.barWidth = 0.35f
        
        binding.barChart.apply {
            data = barData
            description.isEnabled = false
            groupBars(-0.5f, 0.3f, 0.05f) // Group the bars
            animateY(1000)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                centerAxisLabels = true
                valueFormatter = IndexAxisValueFormatter(getDaysLabels())
            }
            
            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.parseColor("#F1F5F9")
                axisMinimum = 0f
            }
            axisRight.isEnabled = false
            legend.isEnabled = true
        }
    }

    private fun setupStreakChart() {
        val streakData = taskProvider.getStreakHistory()
        val entries = ArrayList<Entry>()
        
        streakData.forEachIndexed { index, streak ->
            entries.add(Entry(index.toFloat(), streak.toFloat()))
        }

        val lineDataSet = LineDataSet(entries, "Streak")
        lineDataSet.apply {
            color = Color.parseColor("#F59E0B") // Gold
            setCircleColor(Color.parseColor("#F59E0B"))
            lineWidth = 3f
            circleRadius = 5f
            setDrawCircleHole(true)
            valueTextSize = 10f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = Color.parseColor("#F59E0B")
            fillAlpha = 50
        }

        binding.streakLineChart.apply {
            data = LineData(lineDataSet)
            description.isEnabled = false
            animateX(1000)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                valueFormatter = IndexAxisValueFormatter(getDaysLabels())
            }
            
            axisLeft.apply {
                setDrawGridLines(false)
                axisMinimum = 0f
            }
            axisRight.isEnabled = false
            legend.isEnabled = false
        }
    }

    private fun getDaysLabels(): List<String> {
        val labels = ArrayList<String>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -6)
        for (i in 0..6) {
            labels.add(SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time))
            cal.add(Calendar.DATE, 1)
        }
        return labels
    }
}
