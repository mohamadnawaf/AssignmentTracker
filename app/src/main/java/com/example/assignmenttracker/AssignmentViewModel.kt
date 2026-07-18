package com.example.assignmenttracker

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

/**
 * ViewModel for managing assignment data between the UI and Firebase Firestore.
 * Handles real-time updates for both active and completed assignments.
 * 
 * @param application The application context.
 */
class AssignmentViewModel(application: Application) : AndroidViewModel(application) {
    /** Firestore database instance. */
    private val db = FirebaseFirestore.getInstance()
    /** Reference to the 'assignments' collection. */
    private val assignmentsCollection = db.collection("assignments")

    /** LiveData containing the list of active (incomplete) assignments. */
    private val _allActive = MutableLiveData<List<Assignment>>()
    val allActive: LiveData<List<Assignment>> get() = _allActive

    /** LiveData containing the list of completed assignments. */
    private val _allCompleted = MutableLiveData<List<Assignment>>()
    val allCompleted: LiveData<List<Assignment>> get() = _allCompleted

    init {
        listenForActiveAssignments()
        listenForCompletedAssignments()
    }

    /**
     * Sets up a real-time listener for assignments that are not yet completed.
     * Updates [_allActive] whenever data changes in Firestore.
     */
    private fun listenForActiveAssignments() {
        assignmentsCollection
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("AssignmentViewModel", "Listen failed.", e)
                    return@addSnapshotListener
                }

                val allDocs = snapshot?.mapNotNull { doc ->
                    doc.toObject(Assignment::class.java).apply { id = doc.id }
                } ?: emptyList()
                
                Log.d("AssignmentViewModel", "Total docs fetched: ${allDocs.size}")

                val active = allDocs.filter { it.isCompleted == 0 }
                    .sortedBy { it.deadlineMillis }

                _allActive.value = active
            }
    }

    /**
     * Sets up a real-time listener for assignments marked as completed.
     * Updates [_allCompleted] whenever data changes in Firestore.
     */
    private fun listenForCompletedAssignments() {
        assignmentsCollection
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("AssignmentViewModel", "Listen failed.", e)
                    return@addSnapshotListener
                }

                val allDocs = snapshot?.mapNotNull { doc ->
                    doc.toObject(Assignment::class.java).apply { id = doc.id }
                } ?: emptyList()

                val completed = allDocs.filter { it.isCompleted == 1 }
                    .sortedByDescending { it.deadlineMillis }

                _allCompleted.value = completed
            }
    }

    /**
     * Inserts a new assignment into the Firestore collection.
     * 
     * @param assignment The assignment object to add.
     * @param onSuccess Optional callback returning the generated document ID.
     */
    fun insert(assignment: Assignment, onSuccess: ((String) -> Unit)? = null) {
        assignmentsCollection.add(assignment)
            .addOnSuccessListener { documentReference ->
                onSuccess?.invoke(documentReference.id)
            }
            .addOnFailureListener { e ->
                Log.w("AssignmentViewModel", "Error adding document", e)
            }
    }

    /**
     * Updates an existing assignment's data in Firestore.
     * 
     * @param assignment The assignment object with updated values.
     */
    fun update(assignment: Assignment) {
        if (assignment.id.isNotEmpty()) {
            assignmentsCollection.document(assignment.id).set(assignment)
                .addOnFailureListener { e ->
                    Log.w("AssignmentViewModel", "Error updating document", e)
                }
        }
    }

    /**
     * Deletes an assignment from Firestore.
     * 
     * @param assignment The assignment to remove.
     */
    fun delete(assignment: Assignment) {
        if (assignment.id.isNotEmpty()) {
            assignmentsCollection.document(assignment.id).delete()
                .addOnFailureListener { e ->
                    Log.w("AssignmentViewModel", "Error deleting document", e)
                }
        }
    }
}
