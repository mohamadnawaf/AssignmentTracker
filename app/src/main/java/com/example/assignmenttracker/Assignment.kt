package com.example.assignmenttracker

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Data class representing an Assignment entity.
 * This class is compatible with Firebase Firestore for real-time data synchronization.
 * 
 * @property id Unique identifier for the assignment (excluded from Firestore document body).
 * @property subject The academic subject or category of the assignment.
 * @property assignmentName The title or description of the assignment.
 * @property lecturer The name of the person who assigned the work.
 * @property deadlineMillis The deadline represented as milliseconds since epoch.
 * @property priority The priority level (e.g., "LOW", "MEDIUM", "HIGH").
 * @property isCompleted Status flag: 0 for active, 1 for completed.
 */
@IgnoreExtraProperties
data class Assignment(
    @get:Exclude var id: String = "",
    var subject: String = "",
    var assignmentName: String = "",
    var lecturer: String = "",
    var deadlineMillis: Long = 0L,
    var priority: String = "LOW",
    var isCompleted: Int = 0
)
