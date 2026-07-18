package com.example.assignmenttracker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.google.firebase.firestore.FirebaseFirestore

/**
 * BroadcastReceiver responsible for rescheduling alarms when the device reboots.
 * This ensures that assignment reminders are not lost after a system restart.
 */
class BootReceiver : BroadcastReceiver() {
    /**
     * Called when the [Intent.ACTION_BOOT_COMPLETED] broadcast is received.
     * Fetches all active assignments from Firestore and sets up their alarms.
     */
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_BOOT_COMPLETED == intent.action) {
            val db = FirebaseFirestore.getInstance()
            
            db.collection("assignments")
                .whereEqualTo("isCompleted", 0)
                .get()
                .addOnSuccessListener { snapshot ->
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@addOnSuccessListener
                    val currentTime = System.currentTimeMillis()

                    for (doc in snapshot) {
                        val assignment = doc.toObject(Assignment::class.java)
                        assignment.id = doc.id
                        
                        if (assignment.deadlineMillis > currentTime) {
                            val reminderIntent = Intent(context, ReminderReceiver::class.java).apply {
                                putExtra("title", assignment.assignmentName)
                                putExtra("id", assignment.id.hashCode())
                            }
                            
                            val pendingIntent = PendingIntent.getBroadcast(
                                context, 
                                assignment.id.hashCode(), 
                                reminderIntent, 
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                if (alarmManager.canScheduleExactAlarms()) {
                                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, assignment.deadlineMillis, pendingIntent)
                                } else {
                                    alarmManager.set(AlarmManager.RTC_WAKEUP, assignment.deadlineMillis, pendingIntent)
                                }
                            } else {
                                alarmManager.setExact(AlarmManager.RTC_WAKEUP, assignment.deadlineMillis, pendingIntent)
                            }
                        }
                    }
                }
        }
    }
}
