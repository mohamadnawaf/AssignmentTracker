package com.example.assignmenttracker

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.assignmenttracker.databinding.ItemCompletedBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter for displaying completed assignments in a RecyclerView.
 * This adapter uses a simplified layout compared to [AssignmentAdapter].
 */
class CompletedAdapter : RecyclerView.Adapter<CompletedAdapter.CompletedHolder>() {
    private var assignments = listOf<Assignment>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CompletedHolder {
        val binding = ItemCompletedBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CompletedHolder(binding)
    }

    override fun onBindViewHolder(holder: CompletedHolder, position: Int) {
        holder.bind(assignments[position])
    }

    override fun getItemCount(): Int = assignments.size

    /**
     * Updates the data set and refreshes the RecyclerView.
     * 
     * @param newAssignments The updated list of completed assignments.
     */
    fun setAssignments(newAssignments: List<Assignment>) {
        assignments = newAssignments
        notifyDataSetChanged()
    }

    /**
     * ViewHolder for completed assignment items.
     */
    inner class CompletedHolder(private val binding: ItemCompletedBinding) : RecyclerView.ViewHolder(binding.root) {
        /**
         * Binds assignment data to the UI.
         * 
         * @param assignment The completed assignment data.
         */
        fun bind(assignment: Assignment) {
            binding.tvSubjectCompleted.text = assignment.subject
            binding.tvAssignmentNameCompleted.text = assignment.assignmentName
            binding.tvLecturerCompleted.text = assignment.lecturer

            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.tvWasDueCompleted.text = "Was due: ${sdf.format(Date(assignment.deadlineMillis))}"
        }
    }
}
