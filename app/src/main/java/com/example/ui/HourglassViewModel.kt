package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

class HourglassViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    // UI State Structure
    data class HourglassState(
        val sandA: Float = 1.0f, // Sand in Chamber A (0.0f to 1.0f)
        val sandB: Float = 0.0f, // Sand in Chamber B (0.0f to 1.0f)
        val isFlipped: Boolean = false, // false -> A is top, true -> B is top
        val isRunning: Boolean = false,
        val durationSeconds: Long = 180L, // Current preset duration (default 3 mins / 180s)
        val manualTilt: Float = 0.0f, // Manual tilt in degrees (-90 to 90)
        val sensorTilt: Float = 0.0f, // Gyro/Sensor tilt in degrees
        val useSensorPhysics: Boolean = false, // Toggle to utilize accelerometer
        val isCompleted: Boolean = false // True if timer has finished in current direction
    )

    private val _uiState = MutableStateFlow(HourglassState())
    val uiState: StateFlow<HourglassState> = _uiState.asStateFlow()

    private var simulationJob: Job? = null

    // Presets definitions
    val presets = listOf(
        Preset(15L, "Test 15s", "Quick Demo"),
        Preset(60L, "1 Min", "Focus"),
        Preset(180L, "3 Min", "Tea"),
        Preset(300L, "5 Min", "Meditation"),
        Preset(600L, "10 Min", "Reflection")
    )

    data class Preset(val seconds: Long, val label: String, val category: String)

    init {
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            var lastTimeNanos = System.nanoTime()
            while (true) {
                val currentTimeNanos = System.nanoTime()
                val dtSeconds = (currentTimeNanos - lastTimeNanos) / 1_000_000_000.0f
                lastTimeNanos = currentTimeNanos

                // Keep tick speed stabilized or capped
                val dt = min(dtSeconds, 0.1f)

                _uiState.update { state ->
                    if (!state.isRunning) {
                        return@update state
                    }

                    // Physics based on combined tilt
                    val netTilt = if (state.useSensorPhysics) {
                        state.sensorTilt
                    } else {
                        state.manualTilt
                    }

                    val netTiltRad = Math.toRadians(netTilt.toDouble()).toFloat()
                    val cosWeight = cos(netTiltRad)

                    // Physics boundaries: if the tilt is too steep (beyond ~70 degrees), sand flow is blocked!
                    val isFlowBlocked = abs(netTilt) > 70.0f

                    if (isFlowBlocked) {
                        return@update state // Flow stalled by physical orientation!
                    }

                    // Normal flow speed based on duration and gravitational orientation
                    val flowSpeed = (1.0f / state.durationSeconds) * max(0.1f, cosWeight)
                    val deltaSand = flowSpeed * dt

                    var newSandA = state.sandA
                    var newSandB = state.sandB
                    var completed = false

                    if (!state.isFlipped) {
                        // Bulb A is top, draining into Bulb B
                        if (newSandA > 0f) {
                            newSandA -= deltaSand
                            newSandB += deltaSand
                            if (newSandA <= 0f) {
                                newSandA = 0f
                                newSandB = 1.0f
                                completed = true
                            }
                        } else {
                            completed = true
                        }
                    } else {
                        // Bulb B is top, draining into Bulb A
                        if (newSandB > 0f) {
                            newSandB -= deltaSand
                            newSandA += deltaSand
                            if (newSandB <= 0f) {
                                newSandB = 0f
                                newSandA = 1.0f
                                completed = true
                            }
                        } else {
                            completed = true
                        }
                    }

                    state.copy(
                        sandA = newSandA.coerceIn(0f, 1f),
                        sandB = newSandB.coerceIn(0f, 1f),
                        isRunning = if (completed) false else state.isRunning,
                        isCompleted = completed
                    )
                }

                delay(16) // ~60fps updates for smooth physics accumulation
            }
        }
    }

    // Toggle Play / Pause
    fun toggleTimer() {
        _uiState.update { state ->
            val isCurrentlyCompleted = if (state.isFlipped) state.sandB <= 0f else state.sandA <= 0f
            if (isCurrentlyCompleted) {
                // If already drained, toggle automatically flips or refills
                state
            } else {
                state.copy(isRunning = !state.isRunning)
            }
        }
    }

    // Reset the active state (re-fill the current top chamber)
    fun resetTimer() {
        _uiState.update { state ->
            if (!state.isFlipped) {
                // A is top, refill A
                state.copy(
                    sandA = 1.0f,
                    sandB = 0.0f,
                    isRunning = false,
                    isCompleted = false
                )
            } else {
                // B is top, refill B
                state.copy(
                    sandA = 0.0f,
                    sandB = 1.0f,
                    isRunning = false,
                    isCompleted = false
                )
            }
        }
    }

    // Flip the physical hourglass orientation ( Bulb A <-> Bulb B )
    fun flipHourglass() {
        _uiState.update { state ->
            val nextFlipped = !state.isFlipped
            // Start running when flipped if there's sand to flow
            val remainingSand = if (nextFlipped) state.sandB else state.sandA
            state.copy(
                isFlipped = nextFlipped,
                isRunning = remainingSand > 0.001f, // Auto-flow if sand exists
                isCompleted = false
            )
        }
    }

    // Change Timing Preset
    fun selectPreset(seconds: Long) {
        _uiState.update { state ->
            // Reset to default on the current active top bulb
            if (!state.isFlipped) {
                state.copy(
                    durationSeconds = seconds,
                    sandA = 1.0f,
                    sandB = 0.0f,
                    isRunning = false,
                    isCompleted = false
                )
            } else {
                state.copy(
                    durationSeconds = seconds,
                    sandA = 0.0f,
                    sandB = 1.0f,
                    isRunning = false,
                    isCompleted = false
                )
            }
        }
    }

    // Manual slider tilt update
    fun setManualTilt(degrees: Float) {
        _uiState.update { it.copy(manualTilt = degrees) }
    }

    // Toggle active gyroscopic sensors
    fun setUseSensorPhysics(enabled: Boolean) {
        _uiState.update { it.copy(useSensorPhysics = enabled) }
        if (enabled) {
            accelerometer?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        } else {
            sensorManager?.unregisterListener(this)
            _uiState.update { it.copy(sensorTilt = 0.0f) }
        }
    }

    // Numeric read-out helpers
    fun getRemainingSeconds(): Long {
        val state = _uiState.value
        val ratio = if (!state.isFlipped) state.sandA else state.sandB
        return (ratio * state.durationSeconds).toLong().coerceIn(0L, state.durationSeconds)
    }

    // SensorEventListener Implementations
    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_uiState.value.useSensorPhysics) return
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val ax = event.values[0] // Lateral tilt acceleration
            val ay = event.values[1] // Vertical tilt acceleration

            // Calculate tilt angle in degrees relative to vertical upright position
            // Upright: ax = 0, ay = 9.8
            // Tilted left: ax > 0, Tilted right: ax < 0
            val angleRad = kotlin.math.atan2(-ax.toDouble(), ay.toDouble())
            val angleDeg = Math.toDegrees(angleRad).toFloat()

            // Keep mapped within standard horizontal range [-90 to 90]
            val clampedAngle = angleDeg.coerceIn(-90f, 90f)
            _uiState.update { it.copy(sensorTilt = clampedAngle) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Unused
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager?.unregisterListener(this)
        simulationJob?.cancel()
    }
}
