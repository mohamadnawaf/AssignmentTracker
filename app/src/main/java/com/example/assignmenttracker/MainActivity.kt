package com.example.assignmenttracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignmenttracker.databinding.ActivityMainBinding

/**
 * The primary activity displaying the list of active assignments.
 * Provides navigation to add assignments, panic mode, and completed assignments.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var assignmentViewModel: AssignmentViewModel
    private lateinit var adapter: AssignmentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Request Notification Permission for Android 13+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        // Setup toolbar
        setSupportActionBar(binding.toolbar)

        // Initialize RecyclerView
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.setHasFixedSize(true)

        adapter = AssignmentAdapter()
        binding.recyclerView.adapter = adapter

        // Observe ViewModel data
        assignmentViewModel = ViewModelProvider(this)[AssignmentViewModel::class.java]
        assignmentViewModel.allActive.observe(this) { assignments ->
            adapter.setAssignments(assignments)
        }

        // Handle item clicks (Mark as completed)
        adapter.setOnItemClickListener { assignment ->
            assignment.isCompleted = 1
            assignmentViewModel.update(assignment)
            cancelAlarm(assignment)
            Toast.makeText(this, "Assignment completed!", Toast.LENGTH_SHORT).show()
        }

        // Handle card click (Edit)
        adapter.setOnEditClickListener { assignment ->
            val intent = Intent(this, AddAssignmentActivity::class.java).apply {
                putExtra("EXTRA_ID", assignment.id)
                putExtra("EXTRA_SUBJECT", assignment.subject)
                putExtra("EXTRA_NAME", assignment.assignmentName)
                putExtra("EXTRA_LECTURER", assignment.lecturer)
                putExtra("EXTRA_DEADLINE", assignment.deadlineMillis)
                putExtra("EXTRA_PRIORITY", assignment.priority)
            }
            startActivity(intent)
        }

        // Handle long click (Delete)
        adapter.setOnItemLongClickListener { assignment ->
            AlertDialog.Builder(this)
                .setTitle("Delete Assignment")
                .setMessage("Are you sure you want to delete this assignment?")
                .setPositiveButton("Delete") { _, _ ->
                    assignmentViewModel.delete(assignment)
                    cancelAlarm(assignment)
                    Toast.makeText(this, "Assignment deleted", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Navigation to Add Assignment
        binding.fabAdd.setOnClickListener {
            val intent = Intent(this, AddAssignmentActivity::class.java)
            startActivity(intent)
        }

        // Navigation to Panic Mode
        binding.btnPanicMode.setOnClickListener {
            val intent = Intent(this, PanicModeActivity::class.java)
            startActivity(intent)
        }
    }

    /**
     * Inflates the options menu (Completed Assignments shortcut).
     */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "Completed Assignments")
        return true
    }

    /**
     * Handles menu item selections.
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == 1) {
            val intent = Intent(this, CompletedActivity::class.java)
            startActivity(intent)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    /**
     * Cancels a scheduled alarm for a specific assignment.
     * Called when an assignment is marked as completed or deleted.
     * 
     * @param assignment The assignment whose alarm should be cancelled.
     */
    private fun cancelAlarm(assignment: Assignment) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val intent = Intent(this, ReminderReceiver::class.java)
        // Using hashcode of id as request code
        val requestCode = assignment.id.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            this, requestCode, intent, PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.cancel(pendingIntent)
    }
}
