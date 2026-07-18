package com.example.assignmenttracker

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.assignmenttracker.databinding.ItemAssignmentBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter for displaying active assignments in a RecyclerView.
 * Handles priority-based styling and time-remaining calculations.
 */
class AssignmentAdapter : RecyclerView.Adapter<AssignmentAdapter.AssignmentHolder>() {
    private var assignments = listOf<Assignment>()
    private var listener: ((Assignment) -> Unit)? = null
    private var longClickListener: ((Assignment) -> Unit)? = null
    private var editListener: ((Assignment) -> Unit)? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AssignmentHolder {
        val binding = ItemAssignmentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AssignmentHolder(binding)
    }

    override fun onBindViewHolder(holder: AssignmentHolder, position: Int) {
        holder.bind(assignments[position])
    }

    override fun getItemCount(): Int = assignments.size

    /**
     * Updates the data set and refreshes the RecyclerView.
     * 
     * @param newAssignments The updated list of assignments.
     */
    fun setAssignments(newAssignments: List<Assignment>) {
        assignments = newAssignments
        notifyDataSetChanged()
    }

    /**
     * Sets a callback for item click events (specifically for marking as done).
     * 
     * @param listener Callback function receiving the clicked assignment.
     */
    fun setOnItemClickListener(listener: (Assignment) -> Unit) {
        this.listener = listener
    }

    /**
     * Sets a callback for item long click events (for deletion).
     */
    fun setOnItemLongClickListener(listener: (Assignment) -> Unit) {
        this.longClickListener = listener
    }

    /**
     * Sets a callback for card click events (for editing).
     */
    fun setOnEditClickListener(listener: (Assignment) -> Unit) {
        this.editListener = listener
    }

    /**
     * ViewHolder class that handles data binding and UI logic for individual assignment items.
     */
    inner class AssignmentHolder(private val binding: ItemAssignmentBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            // Click listener for the 'Done' button
            binding.btnMarkDone.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    listener?.invoke(assignments[position])
                }
            }

            // Click listener for the card itself (Edit)
            binding.root.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    editListener?.invoke(assignments[position])
                }
            }

            // Long click listener for the card (Delete)
            binding.root.setOnLongClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    longClickListener?.invoke(assignments[position])
                }
                true
            }
        }

        /**
         * Binds assignment data to the UI elements.
         * 
         * @param assignment The assignment data to display.
         */
        fun bind(assignment: Assignment) {
            binding.tvSubject.text = assignment.subject
            binding.tvAssignmentName.text = assignment.assignmentName
            binding.tvLecturer.text = assignment.lecturer

            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.tvDueDate.text = sdf.format(Date(assignment.deadlineMillis))

            val currentTime = System.currentTimeMillis()
            val diff = assignment.deadlineMillis - currentTime
            val context = itemView.context

            if (diff < 0) {
                binding.tvTimeRemaining.text = "OVERDUE"
                binding.tvTimeRemaining.setTextColor(ContextCompat.getColor(context, R.color.priority_high))
            } else {
                val days = diff / (1000 * 60 * 60 * 24)
                val hours = (diff / (1000 * 60 * 60)) % 24
                when {
                    days > 7 -> binding.tvTimeRemaining.text = "${days / 7} Week(s) left"
                    days > 0 -> binding.tvTimeRemaining.text = "$days Day(s) left"
                    else -> binding.tvTimeRemaining.text = "$hours hour(s) left"
                }
                binding.tvTimeRemaining.setTextColor(ContextCompat.getColor(context, R.color.black))
            }

            val colorRes = when (assignment.priority) {
                "HIGH" -> R.color.priority_high
                "MEDIUM" -> R.color.priority_medium
                else -> R.color.priority_low
            }
            binding.priorityBar.setBackgroundColor(ContextCompat.getColor(context, colorRes))
        }
    }
}
