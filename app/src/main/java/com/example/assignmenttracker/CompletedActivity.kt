package com.example.assignmenttracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignmenttracker.databinding.ActivityCompletedBinding

/**
 * Activity that displays a list of assignments marked as completed.
 * Shows the history of work done and the total count.
 */
class CompletedActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCompletedBinding
    private lateinit var assignmentViewModel: AssignmentViewModel
    private lateinit var adapter: CompletedAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCompletedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup back navigation
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Initialize RecyclerView for completed tasks
        binding.recyclerViewCompleted.layoutManager = LinearLayoutManager(this)
        adapter = CompletedAdapter()
        binding.recyclerViewCompleted.adapter = adapter

        // Observe only completed assignments
        assignmentViewModel = ViewModelProvider(this)[AssignmentViewModel::class.java]
        assignmentViewModel.allCompleted.observe(this) { assignments ->
            adapter.setAssignments(assignments)
            binding.tvTotalCompleted.text = "Total Completed: ${assignments.size} assignments"
        }
    }
}
