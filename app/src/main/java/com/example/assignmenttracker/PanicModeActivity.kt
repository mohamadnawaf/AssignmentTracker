package com.example.assignmenttracker

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignmenttracker.databinding.ActivityPanicModeBinding
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Activity that highlights assignments due within the next 24 hours.
 * Uses haptic feedback (vibration) and visual animations to signal urgency.
 */
class PanicModeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPanicModeBinding
    private lateinit var assignmentViewModel: AssignmentViewModel
    private lateinit var adapter: AssignmentAdapter
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPanicModeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize ViewModel and Adapter
        assignmentViewModel = ViewModelProvider(this)[AssignmentViewModel::class.java]
        binding.recyclerViewPanic.layoutManager = LinearLayoutManager(this)
        adapter = AssignmentAdapter()
        binding.recyclerViewPanic.adapter = adapter

        // Setup Vibrator based on Android version
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Handle item completion click
        adapter.setOnItemClickListener { assignment ->
            assignment.isCompleted = 1
            assignmentViewModel.update(assignment)
            loadPanicAssignments()
        }

        loadPanicAssignments()
    }

    /**
     * Fetches assignments from Firestore that are due within 24 hours.
     * Toggles panic mode UI and vibration based on the results.
     */
    private fun loadPanicAssignments() {
        val db = FirebaseFirestore.getInstance()
        val currentTime = System.currentTimeMillis()
        val maxTime = currentTime + 86400000 // 24 hours

        db.collection("assignments")
            .get()
            .addOnSuccessListener { snapshot ->
                val urgent = mutableListOf<Assignment>()
                for (doc in snapshot) {
                    val assignment = doc.toObject(Assignment::class.java)
                    assignment.id = doc.id
                    if (assignment.isCompleted == 0 && assignment.deadlineMillis <= maxTime) {
                        urgent.add(assignment)
                    }
                }

                if (urgent.isNotEmpty()) {
                    binding.safeLayout.visibility = View.GONE
                    binding.tvPanicSubtitle.text = "${urgent.size} assignment(s) due within 24 hours!"
                    adapter.setAssignments(urgent)
                    startPanicMode()
                } else {
                    binding.safeLayout.visibility = View.VISIBLE
                    stopPanicMode()
                }
            }
            .addOnFailureListener {
                binding.safeLayout.visibility = View.VISIBLE
                stopPanicMode()
            }
    }

    /**
     * Starts the visual pulsing animation and continuous vibration.
     */
    private fun startPanicMode() {
        val scaleAnimation = ScaleAnimation(
            0.8f, 1.2f, 0.8f, 1.2f,
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 500
            repeatCount = Animation.INFINITE
            repeatMode = Animation.REVERSE
        }
        binding.pulsingCircle.startAnimation(scaleAnimation)

        vibrator?.let {
            if (it.hasVibrator()) {
                val pattern = longArrayOf(0, 500, 1000)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(pattern, 0)
                }
            }
        }
    }

    /**
     * Stops all animations and cancels vibration.
     */
    private fun stopPanicMode() {
        binding.pulsingCircle.clearAnimation()
        vibrator?.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPanicMode()
    }
}
