package com.haushaltsapp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.haushaltsapp.data.HouseholdStore
import com.haushaltsapp.domain.HouseholdPlanner
import com.haushaltsapp.domain.TaskKind
import com.haushaltsapp.domain.TaskView
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {
    private lateinit var store: HouseholdStore
    private var feedbackDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = HouseholdStore(this)
        findViewById<Button>(R.id.settings_button).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        renderTasks()
    }

    override fun onDestroy() {
        feedbackDialog?.dismiss()
        super.onDestroy()
    }

    private fun renderTasks() {
        val container = findViewById<LinearLayout>(R.id.tasks_container)
        container.removeAllViews()
        val today = LocalDate.now()
        findViewById<TextView>(R.id.date_text).text = today.format(DateTimeFormatter.ofPattern("EEEE, dd.MM.yyyy"))
        val planner = HouseholdPlanner(store.loadState(), today)
        planner.tasks().forEach { task ->
            container.addView(createTaskCard(task, planner))
        }
    }

    private fun createTaskCard(task: TaskView, planner: HouseholdPlanner): LinearLayout {
        val cardColor = Color.parseColor(task.colorHex)
        val cardTextColor = contrastingTextColor(task.colorHex)
        val successColor = if (cardTextColor == Color.BLACK) GREEN else Color.parseColor("#81C784")
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, dp(12)) }
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(16).toFloat()
                setStroke(if (task.highlight) dp(2) else dp(1), cardTextColor)
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val personChip = TextView(this).apply {
            text = task.personName
            textSize = 14f
            setTextColor(cardColor)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                setColor(cardTextColor)
                cornerRadius = dp(12).toFloat()
            }
        }
        val title = TextView(this).apply {
            text = task.title
            textSize = 20f
            setTextColor(cardTextColor)
            setTypeface(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(dp(12), 0, 0, 0)
            }
        }
        header.addView(personChip)
        header.addView(title)
        card.addView(header)

        card.addView(textView(task.statusText, 16f, if (task.completed) successColor else cardTextColor, task.highlight))
        card.addView(textView(task.dateText, 14f, cardTextColor))
        if (task.completed) {
            card.addView(textView("✓ Erledigt", 18f, successColor, true))
        }
        task.lastCompletedPersonName?.let { name ->
            card.addView(textView("✓ Zuletzt erledigt von $name", 16f, successColor, true))
        }

        val action = Button(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(12), 0, 0) }
            when {
                task.canComplete -> {
                    text = if (task.kind == TaskKind.DISHWASTER) "Spülgang erledigt" else "Erledigen"
                    setOnClickListener { completeTask(task, planner, task.personId) }
                }
                task.completed -> {
                    text = "✓ Erledigt"
                    isEnabled = false
                }
                else -> {
                    text = "Noch nicht fällig"
                    isEnabled = false
                }
            }
        }
        card.addView(action)
        task.coveragePersonId?.let { coveragePersonId ->
            val coverageButton = Button(this).apply {
                text = "${task.coveragePersonName} übernimmt & erledigt"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(8), 0, 0) }
                setOnClickListener { completeTask(task, planner, coveragePersonId) }
            }
            card.addView(coverageButton)
        }
        return card
    }

    private fun completeTask(task: TaskView, planner: HouseholdPlanner, completedByPersonId: Int) {
        store.saveState(planner.complete(task, completedByPersonId))
        showFeedback(task)
        renderTasks()
    }

    private fun showFeedback(task: TaskView) {
        feedbackDialog?.dismiss()
        val feedbackView = TextView(this).apply {
            text = task.feedbackText
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(20), dp(24), dp(20))
            background = GradientDrawable().apply {
                setColor(GREEN)
                cornerRadius = dp(16).toFloat()
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setView(feedbackView)
            .setCancelable(true)
            .create()
        feedbackDialog = dialog
        dialog.setOnDismissListener { feedbackDialog = null }
        dialog.show()
        Handler(Looper.getMainLooper()).postDelayed({ dialog.dismiss() }, 2500)
    }

    private fun textView(text: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(6), 0, 0) }
        }

    private fun contrastingTextColor(colorHex: String): Int {
        val color = Color.parseColor(colorHex)
        val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255
        return if (luminance > 0.6) Color.BLACK else Color.WHITE
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val GREEN: Int = Color.parseColor("#2E7D32")
    }
}
