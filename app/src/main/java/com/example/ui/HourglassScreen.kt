package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HourglassScreen(
    viewModel: HourglassViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    // Determine the calculated active values
    val currentSandTop = if (!state.isFlipped) state.sandA else state.sandB
    val currentSandBottom = if (!state.isFlipped) state.sandB else state.sandA
    val secondsRemaining = viewModel.getRemainingSeconds()

    // Smooth physics scaling of the hourglass when running (matches provided design)
    val scale by animateFloatAsState(
        targetValue = if (state.isRunning) 1.85f else 1.0f,
        animationSpec = tween(800),
        label = "HourglassScaleAnimation"
    )

    // Smooth fading out of all surrounding interfaces when running
    val uiAlpha by animateFloatAsState(
        targetValue = if (state.isRunning) 0f else 1f,
        animationSpec = tween(500),
        label = "UiElementsAlphaAnimation"
    )

    // Background soft linen / cream gradient of the Frosted Glass theme
    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFFAF7F2), // Elegant warm cream/linen top
            Color(0xFFF3ECE0)  // Deeper organic warm sand bottom
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient)
            .clickable(
                enabled = state.isRunning,
                onClick = { viewModel.toggleTimer() }
            )
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ---------------- HEADER ----------------
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(top = 48.dp)
                    .graphicsLayer { alpha = uiAlpha }
            ) {
                Text(
                    text = "SANDGLASS",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color(0xFF4A3E37), // Sophisticated chocolate-brown
                        letterSpacing = 5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.testTag("app_subtitle")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Minimalist Gravity Timer",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFF64748B), // Slate-500
                        letterSpacing = 1.sp
                    ),
                    modifier = Modifier.testTag("app_title")
                )
            }

            // ---------------- HOURGLASS & TIMING DISPLAY ----------------
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.Center
            ) {
                // Interactive visual Hourglass wrapper with smooth scale animation
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .size(310.dp)
                        .shadow(16.dp, shape = CircleShape, clip = false, ambientColor = Color(0x1F2C3243), spotColor = Color(0x3D4A3E37))
                        .pointerInput(state.isRunning) {
                            detectTapGestures(
                                onDoubleTap = {
                                    viewModel.flipHourglass()
                                },
                                onTap = {
                                    viewModel.toggleTimer()
                                }
                            )
                        }
                        .testTag("hourglass_visual_zone"),
                    contentAlignment = Alignment.Center
                ) {
                    // Soft circular glass ambient backdrop inside the hour-glass container (Frosted glass blend)
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x99FFFFFF), Color(0x1AFFFFFF)), // high-opacity frosted glass glow
                                    radius = 400f
                                )
                            )
                    )

                    // Render custom glass-contour canvas
                    HourglassView(
                        sandTopRatio = currentSandTop,
                        sandBottomRatio = currentSandBottom,
                        isFlowActive = state.isRunning,
                        tiltAngle = if (state.useSensorPhysics) state.sensorTilt else state.manualTilt,
                        isFlipped = state.isFlipped
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Elegant digital formatted readout
                val minutes = secondsRemaining / 60
                val seconds = secondsRemaining % 60
                val timeString = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

                Text(
                    text = timeString,
                    fontSize = 52.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.ExtraLight,
                    color = Color(0xFF1E293B), // High-contrast Slate-800
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .testTag("time_counter")
                        .graphicsLayer { alpha = uiAlpha }
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Gravity angle or status info labels
                val currentAngleText = if (state.useSensorPhysics) {
                    "Sensor Gravity: ${state.sensorTilt.toInt()}°"
                } else {
                    "Manual Gravity angle: ${state.manualTilt.toInt()}°"
                }

                Text(
                    text = if (abs(if (state.useSensorPhysics) state.sensorTilt else state.manualTilt) > 70f) {
                        "⚠️ Flow Stalled: Hourglass Is Horizontal"
                    } else if (state.isRunning) {
                        currentAngleText
                    } else if (state.isCompleted) {
                        "Completed"
                    } else {
                        "Standby"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (abs(if (state.useSensorPhysics) state.sensorTilt else state.manualTilt) > 70f) {
                            Color(0xFFC78B50) // warm warning
                        } else {
                            Color(0xFF64748B) // clean slate-500
                        },
                        letterSpacing = 0.5.sp
                    ),
                    modifier = Modifier
                        .testTag("flow_status_label")
                        .graphicsLayer { alpha = uiAlpha }
                )
            }

            // ---------------- CONTROLS & GLASS BENCH ----------------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(bottom = 32.dp)
                    .graphicsLayer { alpha = uiAlpha },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glassmorphic Preset Deck (Frosted Glass version with white semi-transparency)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(24.dp))
                        .shadow(4.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x0D000000)),
                    colors = CardDefaults.cardColors(containerColor = Color(0x99FFFFFF)),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "PRESETS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color(0xFF64748B), // elegant slate-500
                                letterSpacing = 2.sp
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            viewModel.presets.forEach { preset ->
                                val isSelected = state.durationSeconds == preset.seconds
                                val itemBg = if (isSelected) Color(0xFF4A3E37) else Color(0x1CFFFFFF) // dark cocoa-brown or soft frost shine
                                val itemTextColor = if (isSelected) Color.White else Color(0xFF475569) // slate-600

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(itemBg)
                                        .clickable(enabled = uiAlpha > 0.5f) {
                                            viewModel.selectPreset(preset.seconds)
                                        }
                                        .padding(vertical = 8.dp)
                                        .testTag("preset_${preset.seconds}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = preset.label.replace("Min", "M").replace("Sec", "S").replace("s", "s"),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                color = itemTextColor,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Tactile Console Container styled with a complete floating frosted-glass bar (from the Design HTML)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .background(Color(0x66FFFFFF), RoundedCornerShape(40.dp))
                        .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(40.dp))
                        .shadow(12.dp, RoundedCornerShape(40.dp), ambientColor = Color(0x0A000000))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Reset Button (soft frosted circle with slate-500 icon)
                    IconButton(
                        onClick = { viewModel.resetTimer() },
                        enabled = uiAlpha > 0.5f,
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0xE6FFFFFF), CircleShape)
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                            .testTag("reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Sand",
                            tint = Color(0xFF64748B)
                        )
                    }

                    // Primary Play/Pause custom wide capsule pill (with luxury dark cocoa action button)
                    Button(
                        onClick = { viewModel.toggleTimer() },
                        enabled = uiAlpha > 0.5f,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A3E37)),
                        shape = RoundedCornerShape(32.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .padding(horizontal = 12.dp)
                            .shadow(6.dp, RoundedCornerShape(32.dp))
                            .testTag("play_pause_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.isRunning) "Pause Flow" else "Start Flow",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isRunning) "PAUSE" else "START",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            )
                        }
                    }

                    // Rotate / Flip Button (soft white circle with slate-500 icon)
                    IconButton(
                        onClick = { viewModel.flipHourglass() },
                        enabled = uiAlpha > 0.5f,
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0xE6FFFFFF), CircleShape)
                            .border(1.dp, Color(0x33FFFFFF), CircleShape)
                            .testTag("flip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = "Flip Hourglass",
                            tint = Color(0xFF64748B)
                        )
                    }
                }

                // Physics Laboratory Tray (Manual Tilting & Accelerometer Controls)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(24.dp))
                        .shadow(4.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x05000000)),
                    colors = CardDefaults.cardColors(containerColor = Color(0x80FFFFFF)), // beautifully frosted white/50
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GRAVITY SIMULATOR",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color(0xFF64748B),
                                    letterSpacing = 2.sp
                                )
                            )

                            // Sensor Toggle Switch Button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (state.useSensorPhysics) Color(0x194A3E37) else Color(0x1F000000))
                                    .clickable(enabled = uiAlpha > 0.5f) {
                                        viewModel.setUseSensorPhysics(!state.useSensorPhysics)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("sensor_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.useSensorPhysics) Icons.Default.Sensors else Icons.Default.SensorsOff,
                                    contentDescription = "Toggle Accelerometer",
                                    tint = if (state.useSensorPhysics) Color(0xFF4A3E37) else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.useSensorPhysics) "Sensor Active" else "Use Sensor",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.useSensorPhysics) Color(0xFF4A3E37) else Color(0xFF64748B)
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Render manual slider if accelerometer is inactive, to support visual testability in streaming browser!
                        if (!state.useSensorPhysics) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Tilt glass slider (Simulates phone rotation)",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B))
                                    )
                                    Text(
                                        text = "${state.manualTilt.toInt()}°",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color(0xFF4A3E37),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Slider(
                                    value = state.manualTilt,
                                    onValueChange = { viewModel.setManualTilt(it) },
                                    enabled = uiAlpha > 0.5f,
                                    valueRange = -90f..90f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color(0xFF4A3E37),
                                        activeTrackColor = Color(0x804A3E37),
                                        inactiveTrackColor = Color(0x1F000000)
                                    ),
                                    modifier = Modifier.testTag("tilt_slider")
                                )
                            }
                        } else {
                            Text(
                                text = "Tilt your physical device to see the sand flow stream adapt and slide realistically along the curved glass walls in real-time!",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFF64748B),
                                    lineHeight = 16.sp
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // Help gesture tip
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "💡 Cool Tip: Double-tap the glass body itself to physically flip it!",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF64748B),
                        fontSize = 12.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        // ----------------- SUCCESS COMPLETION MODAL OVERLAY -----------------
        AnimatedVisibility(
            visible = state.isCompleted,
            enter = fadeIn(animationSpec = tween(400)),
            exit = fadeOut(animationSpec = tween(400))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x991E293B)) // elegant slate-800 translucent backplane
                    .clickable { /* Dismiss on tap */ viewModel.resetTimer() }
                    .testTag("completion_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .padding(24.dp)
                        .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(24.dp))
                        .shadow(16.dp, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF7F2)), // elegant cream
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success tick",
                            tint = Color(0xFF4A3E37), // rich cocoa accent
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Time is Up",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = Color(0xFF1E293B),
                                fontWeight = FontWeight.Light,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "The sands have fully drained. Tap to restore the hour-glass glass and start over, or flip it back to reverse time.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { viewModel.resetTimer() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A3E37)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Restore", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.flipHourglass() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            border = stroke(1.dp, Color(0x4D4A3E37)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Flip & Restart", color = Color(0xFF4A3E37), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

// Simple stroke drawing helper
@Composable
private fun stroke(width: androidx.compose.ui.unit.Dp, color: Color) =
    androidx.compose.foundation.BorderStroke(width, color)
