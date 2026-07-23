package com.example.assignmenttracker

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.assignmenttracker.databinding.ActivityAddAssignmentBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Activity for creating and saving new assignments.
 * Allows users to input assignment details, select a deadline, and set priority.
 */
class AddAssignmentActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddAssignmentBinding
    private lateinit var assignmentViewModel: AssignmentViewModel
    private var selectedDeadlineMillis: Long = 0
    private var selectedPriority = "AUTO"
    private var editingId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddAssignmentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize ViewModel
        assignmentViewModel = ViewModelProvider(this)[AssignmentViewModel::class.java]

        // Check if we are editing
        checkIfEditing()

        // Setup back navigation
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Setup deadline picker
        binding.btnPickDeadline.setOnClickListener { showDatePicker() }

        // Setup priority selection buttons
        binding.btnHigh.setOnClickListener { updatePriorityUI("HIGH") }
        binding.btnMed.setOnClickListener { updatePriorityUI("MEDIUM") }
        binding.btnLow.setOnClickListener { updatePriorityUI("LOW") }
        binding.btnAuto.setOnClickListener { updatePriorityUI("AUTO") }

        // Save button logic
        binding.btnSave.setOnClickListener { saveAssignment() }
    }

    /**
     * Updates the priority selection and gives visual feedback.
     */
    private fun updatePriorityUI(priority: String) {
        selectedPriority = priority
        
        // Reset all buttons to default alpha (semi-transparent)
        binding.btnHigh.alpha = 0.5f
        binding.btnMed.alpha = 0.5f
        binding.btnLow.alpha = 0.5f
        binding.btnAuto.alpha = 0.5f

        // Highlight the selected one
        when (priority) {
            "HIGH" -> binding.btnHigh.alpha = 1.0f
            "MEDIUM" -> binding.btnMed.alpha = 1.0f
            "LOW" -> binding.btnLow.alpha = 1.0f
            "AUTO" -> binding.btnAuto.alpha = 1.0f
        }
        
        Toast.makeText(this, "Priority set to $priority", Toast.LENGTH_SHORT).show()
    }

    /**
     * Displays a DatePickerDialog to select the assignment deadline.
     * Updates [selectedDeadlineMillis] and UI text upon selection.
     */
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val dateDialog = DatePickerDialog(this, { _, year, month, dayOfMonth ->
            // After date is picked, show time picker
            val timeDialog = android.app.TimePickerDialog(this, { _, hourOfDay, minute ->
                val selected = Calendar.getInstance()
                selected.set(year, month, dayOfMonth, hourOfDay, minute, 0)
                selectedDeadlineMillis = selected.timeInMillis
                
                // Update UI text to show Date and Time
                val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                binding.tvSelectedDate.text = sdf.format(selected.time)
                
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false)
            
            timeDialog.show()
            
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        dateDialog.show()
    }

    /**
     * Checks if intent contains assignment data for editing.
     * If data is found, populates fields and changes UI to "Edit Mode".
     */
    private fun checkIfEditing() {
        if (intent.hasExtra("EXTRA_ID")) {
            editingId = intent.getStringExtra("EXTRA_ID")
            binding.etSubject.setText(intent.getStringExtra("EXTRA_SUBJECT"))
            binding.etAssignmentName.setText(intent.getStringExtra("EXTRA_NAME"))
            binding.etLecturer.setText(intent.getStringExtra("EXTRA_LECTURER"))
            selectedDeadlineMillis = intent.getLongExtra("EXTRA_DEADLINE", 0L)
            selectedPriority = intent.getStringExtra("EXTRA_PRIORITY") ?: "AUTO"
            
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.tvSelectedDate.text = sdf.format(selectedDeadlineMillis)
            updatePriorityUI(selectedPriority)
            
            binding.btnSave.text = "Update Assignment"
            binding.toolbar.title = "Edit Assignment"
        }
    }

    /**
     * Validates input, calculates priority (if AUTO), and saves the assignment to Firestore.
     * Also schedules a system alarm for the deadline reminder.
     */
    private fun saveAssignment() {
        val subject = binding.etSubject.text.toString().trim()
        val name = binding.etAssignmentName.text.toString().trim()
        val lecturer = binding.etLecturer.text.toString().trim()

        if (subject.isEmpty() || name.isEmpty() || lecturer.isEmpty() || selectedDeadlineMillis == 0L) {
            Toast.makeText(this, "Please fill all fields and select a date", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedPriority == "AUTO") {
            val diff = selectedDeadlineMillis - System.currentTimeMillis()
            val days = diff / (1000 * 60 * 60 * 24)
            selectedPriority = when {
                days <= 1 -> "HIGH"
                days <= 3 -> "MEDIUM"
                else -> "LOW"
            }
        }

        val assignment = Assignment(
            id = editingId ?: "",
            subject = subject,
            assignmentName = name,
            lecturer = lecturer,
            deadlineMillis = selectedDeadlineMillis,
            priority = selectedPriority,
            isCompleted = 0
        )

        if (editingId == null) {
            assignmentViewModel.insert(assignment) { documentId ->
                scheduleAlarm(documentId.hashCode(), name, selectedDeadlineMillis)
            }
            Toast.makeText(this, "Assignment saved", Toast.LENGTH_SHORT).show()
        } else {
            assignmentViewModel.update(assignment)
            // Reschedule alarm in case name or time changed
            scheduleAlarm(editingId.hashCode(), name, selectedDeadlineMillis)
            Toast.makeText(this, "Assignment updated", Toast.LENGTH_SHORT).show()
        }

        finish()
    }

    /**
     * Schedules a system alarm using [AlarmManager].
     * 
     * @param id Unique request code for the [PendingIntent].
     * @param name The name of the assignment to display in the notification.
     * @param time The time in milliseconds when the alarm should trigger.
     */
    private fun scheduleAlarm(id: Int, name: String, time: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            putExtra("title", name)
            putExtra("id", id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, time, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, time, pendingIntent)
            }
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, time, pendingIntent)
        }
    }
}
