package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.min
import kotlin.math.max
import kotlin.random.Random

// High-performance particle structure
private class SandParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float = 1.0f, // 1.0 down to 0.0 (for splash particles)
    val isSplash: Boolean = false
)

@Composable
fun HourglassView(
    sandTopRatio: Float,
    sandBottomRatio: Float,
    isFlowActive: Boolean,
    tiltAngle: Float,
    isFlipped: Boolean,
    modifier: Modifier = Modifier
) {
    // Elegant warm sand colors (variations for depth matching Frosted Glass)
    val sandColorMain = Color(0xFFD6B28F) // Golden Warm Native Sand
    val sandColorDark = Color(0xFFB58E6B) // Shadowed sand
    val sandColorLight = Color(0xFFECDAC3) // Creamy highlighted sand
    val glassBorderColor = Color(0xCCFFFFFF) // High-transparency bright white reflection
    val glassHighlightColor = Color(0x4DFFFFFF) // Soft interior highlight glow
    val darkCapColor = Color(0xFF4A3E37) // Classy cocoa-brown cap plates

    val density = LocalDensity.current

    // Set flip rotation angle (0 to 180, etc.)
    val rotationTarget = if (isFlipped) 180f else 0f
    val animatedRotation by animateFloatAsState(
        targetValue = rotationTarget,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = 150f
        ),
        label = "HourglassFlip"
    )

    // Dedicated particle state
    val particles = remember { mutableStateListOf<SandParticle>() }
    var slumpRatio by remember { mutableStateOf(0f) }

    // Tick the sand simulation framework at 60fps+
    LaunchedEffect(isFlowActive, tiltAngle) {
        val maxParticles = 120
        var lastTime = withFrameMillis { it }
        var timeToNextAvalanche = Random.nextFloat() * 1.5f + 1.2f
        var localIsAvalanching = false
        var localAvalancheProgress = 0f

        while (true) {
            val currentTime = withFrameMillis { it }
            val dt = (currentTime - lastTime) / 1000f
            lastTime = currentTime

            // Limit dt to avoid frames jumping wildly
            val stepDt = dt.coerceAtMost(0.033f)

            // Dynamic avalanche / repose angle checking
            if (isFlowActive && sandBottomRatio > 0.02f && sandBottomRatio < 0.95f) {
                timeToNextAvalanche -= stepDt
                if (timeToNextAvalanche <= 0f && !localIsAvalanching) {
                    localIsAvalanching = true
                    localAvalancheProgress = 0f
                }
            }

            if (localIsAvalanching) {
                localAvalancheProgress += stepDt * 2.5f // collapse takes ~0.4s
                if (localAvalancheProgress >= 1f) {
                    localIsAvalanching = false
                    timeToNextAvalanche = Random.nextFloat() * 2.0f + 1.8f
                    slumpRatio = 0f
                } else {
                    // Quick collapse, then slow settle
                    val pRatio = localAvalancheProgress
                    slumpRatio = if (pRatio < 0.25f) {
                        (pRatio / 0.25f) * 0.38f // slump to 38% maximum collapse ratio
                    } else {
                        0.38f * (1f - (pRatio - 0.25f) / 0.75f) // slowly recovery/re-buildup
                    }
                }
            } else {
                slumpRatio = (slumpRatio - stepDt * 0.6f).coerceAtLeast(0f)
            }

            // Spawn flow trickle particles
            if (isFlowActive && abs(tiltAngle) <= 70f) {
                // Spawn stream particles at the waist / neck
                val spawnsCount = if (particles.size < maxParticles) Random.nextInt(1, 3) else 0
                for (i in 0 until spawnsCount) {
                    val angleOffset = Math.toRadians((tiltAngle + Random.nextFloat() * 4f - 2f).toDouble())
                    // Spawn near center
                    particles.add(
                        SandParticle(
                            x = 0f, // Relative to center-X
                            y = 0f, // Relative to centerY (waist starts at 0f)
                            vx = -sin(angleOffset).toFloat() * Random.nextFloat() * 100f,
                            vy = cos(angleOffset).toFloat() * (250f + Random.nextFloat() * 150f),
                            size = Random.nextFloat() * 2f + 1.2f,
                            color = if (Random.nextBoolean()) sandColorLight else sandColorMain,
                            isSplash = false
                        )
                    )
                }

                // Localized Impact Splatter Emitter:
                // Generates tiny, super-short-lived dust particles right at the active impact point
                val bottomLimitY = 220f
                val currentPileTriggerY = bottomLimitY - (sandBottomRatio * 180f)
                val netTiltRad = Math.toRadians(tiltAngle.toDouble()).toFloat()
                
                // Estimate the X offset of where the falling sand curves and strikes
                val impactPtX = -sin(netTiltRad) * currentPileTriggerY * 0.65f
                val impactPtY = currentPileTriggerY
                
                if (sandBottomRatio > 0.01f && particles.size < maxParticles + 60) {
                    val splatterCount = Random.nextInt(1, 4) // Spawns 1 to 3 tiny grains per frame
                    for (k in 0 until splatterCount) {
                        particles.add(
                            SandParticle(
                                x = impactPtX + (Random.nextFloat() * 8f - 4f),
                                y = impactPtY - 2f,
                                // Velocity shoots outwards and upwards reflecting kinetic bounce
                                vx = -sin(netTiltRad) * 60f + (Random.nextFloat() * 2.2f - 1.1f) * 140f,
                                vy = -abs(cos(netTiltRad)) * (Random.nextFloat() * 120f + 50f),
                                size = Random.nextFloat() * 1.4f + 0.6f, // Tiny micro-grains
                                color = if (Random.nextBoolean()) sandColorLight else sandColorMain,
                                life = 1.0f, // starts full
                                isSplash = true // will fade super quickly
                            )
                        )
                    }
                }
            }

            // Update particle physics
            val iterator = particles.iterator()
            val newSplashParticles = mutableListOf<SandParticle>()

            while (iterator.hasNext()) {
                val p = iterator.next()

                if (p.isSplash) {
                    // Splash particles fade and decay faster to form fine scattering mist
                    p.life -= stepDt * 4.8f
                    if (p.life <= 0f) {
                        iterator.remove()
                        continue
                    }
                    // Apply slightly faster bouncy micro-gravity
                    p.x += p.vx * stepDt
                    p.y += p.vy * stepDt
                    p.vy += 450f * stepDt
                } else {
                    // Stream particles accelerate downwards
                    // Tilt applies lateral gravity drift
                    val lateralAcc = -sin(Math.toRadians(tiltAngle.toDouble())).toFloat() * 1400f
                    val downwardAcc = cos(Math.toRadians(tiltAngle.toDouble())).toFloat() * 1400f

                    p.vx += lateralAcc * stepDt
                    p.vy += downwardAcc * stepDt

                    p.x += p.vx * stepDt
                    p.y += p.vy * stepDt

                    // Collision detection with bottom pile
                    // Relativized: we assume waist is y=0. Height of lower bulb is around h*0.45.
                    val bottomLimitY = 220f // Approximate bottom glass boundary in pixels
                    val currentPileTriggerY = bottomLimitY - (sandBottomRatio * 180f)

                    if (p.y >= currentPileTriggerY) {
                        iterator.remove()
                        // Spawn splash splatters
                        if (Random.nextFloat() < 0.7f && particles.size < maxParticles + 40) {
                            for (j in 0..2) {
                                newSplashParticles.add(
                                    SandParticle(
                                        x = p.x,
                                        y = p.y,
                                        vx = (Random.nextFloat() * 2f - 1f) * 120f,
                                        vy = -p.vy * 0.15f - Random.nextFloat() * 40f,
                                        size = p.size * 0.8f,
                                        color = p.color,
                                        life = 1.0f,
                                        isSplash = true
                                    )
                                )
                            }
                        }
                    }
                }
            }

            particles.addAll(newSplashParticles)

            // Trim if overloaded
            if (particles.size > maxParticles + 50) {
                particles.removeRange(0, particles.size - (maxParticles + 50))
            }
        }
    }

    // Canvas drawing
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // Apply the beautiful visual flip to the entire glass asset
                rotationZ = animatedRotation
            }
    ) {
        val w = size.width
        val h = size.height

        // Establish scale metrics centered on drawing canvas
        val densityPx = density.density
        val hourglassHeight = (min(h * 0.7f, w * 1.1f)).coerceIn(280.dp.value * densityPx, 420.dp.value * densityPx)
        val hourglassWidth = hourglassHeight * 0.58f

        val cx = w / 2f
        val cy = h / 2f

        val capHeight = 14f * densityPx
        val capWidth = hourglassWidth
        val glassWidthMax = hourglassWidth * 0.88f
        val neckWidth = hourglassWidth * 0.14f

        val glassHeight = hourglassHeight - capHeight * 2f
        val halfGlassHeight = glassHeight / 2f

        // Let's create the closed outer outline of the glass
        val glassPath = Path().apply {
            // Top rim
            moveTo(cx - glassWidthMax / 2f, cy - halfGlassHeight)
            // Left bulb slope inwards to waist
            cubicTo(
                cx - glassWidthMax / 2f, cy - halfGlassHeight * 0.45f,
                cx - neckWidth / 2f - 4f, cy - halfGlassHeight * 0.15f,
                cx - neckWidth / 2f, cy
            )
            // Left bulb slope outwards to bottom
            cubicTo(
                cx - neckWidth / 2f - 4f, cy + halfGlassHeight * 0.15f,
                cx - glassWidthMax / 2f, cy + halfGlassHeight * 0.45f,
                cx - glassWidthMax / 2f, cy + halfGlassHeight
            )
            // Bottom rim
            lineTo(cx + glassWidthMax / 2f, cy + halfGlassHeight)
            // Right bulb slope inwards to waist
            cubicTo(
                cx + glassWidthMax / 2f, cy + halfGlassHeight * 0.45f,
                cx + neckWidth / 2f + 4f, cy + halfGlassHeight * 0.15f,
                cx + neckWidth / 2f, cy
            )
            // Right bulb slope outwards to top
            cubicTo(
                cx + neckWidth / 2f + 4f, cy - halfGlassHeight * 0.15f,
                cx + glassWidthMax / 2f, cy - halfGlassHeight * 0.45f,
                cx + glassWidthMax / 2f, cy - halfGlassHeight
            )
            close()
        }

        // Inner Path for sand boundary (representing glass thickness)
        val borderThickness = 4f * densityPx
        val innerWidthMax = glassWidthMax - borderThickness * 2f
        val innerNeckWidth = neckWidth - 2f * densityPx

        val innerGlassPath = Path().apply {
            moveTo(cx - innerWidthMax / 2f, cy - halfGlassHeight + borderThickness)
            cubicTo(
                cx - innerWidthMax / 2f, cy - halfGlassHeight * 0.45f,
                cx - innerNeckWidth / 2f, cy - halfGlassHeight * 0.15f,
                cx - innerNeckWidth / 2f, cy
            )
            cubicTo(
                cx - innerNeckWidth / 2f, cy + halfGlassHeight * 0.15f,
                cx - innerWidthMax / 2f, cy + halfGlassHeight * 0.45f,
                cx - innerWidthMax / 2f, cy + halfGlassHeight - borderThickness
            )
            lineTo(cx + innerWidthMax / 2f, cy + halfGlassHeight - borderThickness)
            cubicTo(
                cx + innerWidthMax / 2f, cy + halfGlassHeight * 0.45f,
                cx + innerNeckWidth / 2f, cy + halfGlassHeight * 0.15f,
                cx + innerNeckWidth / 2f, cy
            )
            cubicTo(
                cx + innerNeckWidth / 2f, cy - halfGlassHeight * 0.15f,
                cx + innerWidthMax / 2f, cy - halfGlassHeight * 0.45f,
                cx + innerWidthMax / 2f, cy - halfGlassHeight + borderThickness
            )
            close()
        }

        // Split Upper and Lower Chambers utilizing simple bounding line divisions
        val upperChamberPath = Path().apply {
            addPath(innerGlassPath)
        }
        val lowerChamberPath = Path().apply {
            addPath(innerGlassPath)
        }

        // ----------------- DRAW BACKPLANE SHADOWS -----------------
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33000000), Color.Transparent),
                center = Offset(cx, cy + halfGlassHeight + capHeight),
                radius = glassWidthMax * 0.6f
            ),
            radius = glassWidthMax * 0.65f,
            center = Offset(cx, cy + halfGlassHeight + capHeight)
        )

        // ----------------- CHIPPER CLIPPING & DRAW SAND A & B -----------------

        // 1. UPPER CHAMBER SAND
        clipPath(upperChamberPath) {
            // Clip to only the top half of the inner glass
            val topChamberClipping = Path().apply {
                addRect(
                    androidx.compose.ui.geometry.Rect(
                        cx - glassWidthMax,
                        cy - halfGlassHeight - 20f,
                        cx + glassWidthMax,
                        cy
                    )
                )
            }
            clipPath(topChamberClipping) {
                // If there's sand in the upper bulb, let's draw it dynamically aligned to tilted gravity!
                if (sandTopRatio > 0.001f) {
                    val maxSandHeightInPixels = halfGlassHeight * 0.9f
                    val filledSandHeight = maxSandHeightInPixels * sandTopRatio

                    // The base bounding box of the upper sand pile
                    val sandCenterY = cy - filledSandHeight / 2f

                    // Rotate the sand box around the center of active bulk to obey gravity
                    withTransform({
                        rotate(degrees = -tiltAngle, pivot = Offset(cx, cy - halfGlassHeight * 0.45f))
                    }) {
                        // Funnel Effect: as upper chamber empties, render a neat scoop-out at the center
                        val scoopFactor = (1.0f - sandTopRatio).coerceIn(0f, 1f)
                        val dipHeight = filledSandHeight * 0.35f * scoopFactor

                        val surfacePath = Path().apply {
                            moveTo(cx - glassWidthMax, cy) // far left
                            lineTo(cx - glassWidthMax, cy - filledSandHeight) // top left
                            // Funnel dip
                            cubicTo(
                                cx - glassWidthMax * 0.3f, cy - filledSandHeight,
                                cx - innerNeckWidth * 1.5f, cy - filledSandHeight + dipHeight,
                                cx, cy - filledSandHeight + dipHeight // centered bottom dip
                            )
                            cubicTo(
                                cx + innerNeckWidth * 1.5f, cy - filledSandHeight + dipHeight,
                                cx + glassWidthMax * 0.3f, cy - filledSandHeight,
                                cx + glassWidthMax, cy - filledSandHeight // top right
                            )
                            lineTo(cx + glassWidthMax, cy) // bottom right
                            close()
                        }

                        drawPath(
                            path = surfacePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(sandColorLight, sandColorMain, sandColorDark),
                                startY = cy - filledSandHeight,
                                endY = cy
                            )
                        )

                        // Subtle grain accent textures
                        drawCircle(
                            color = Color(0x15FFFFFF),
                            radius = filledSandHeight * 0.4f,
                            center = Offset(cx, cy - filledSandHeight * 0.4f)
                        )
                    }
                }
            }
        }

        // 2. LOWER CHAMBER SAND
        clipPath(lowerChamberPath) {
            // Clip to only the bottom half of the inner glass
            val bottomChamberClipping = Path().apply {
                addRect(
                    androidx.compose.ui.geometry.Rect(
                        cx - glassWidthMax,
                        cy,
                        cx + glassWidthMax,
                        cy + halfGlassHeight + 20f
                    )
                )
            }
            clipPath(bottomChamberClipping) {
                if (sandBottomRatio > 0.001f) {
                    val targetPileHeight = halfGlassHeight * 0.92f * sandBottomRatio
                    val pileBaseY = cy + halfGlassHeight - borderThickness

                    val adjustedPileHeight = targetPileHeight * (1.0f - slumpRatio * 0.22f)
                    val peakY = pileBaseY - adjustedPileHeight

                    // Render growing cone pile
                    withTransform({
                        rotate(degrees = -tiltAngle, pivot = Offset(cx, cy + halfGlassHeight * 0.45f))
                    }) {
                        val bottomSandPath = Path().apply {
                            // Bottom left
                            moveTo(cx - glassWidthMax, pileBaseY)
                            // Slope up to centered peak
                            val peakX = cx + (sin(Math.toRadians(tiltAngle.toDouble())).toFloat() * adjustedPileHeight * 0.2f)

                            if (sandBottomRatio < 0.4f) {
                                // Early stage: distinctive conical mound
                                // When slumping (avalanche), control points lift up to show sliding towards boundaries
                                cubicTo(
                                    cx - glassWidthMax * (0.3f - slumpRatio * 0.1f), pileBaseY - (adjustedPileHeight * 0.4f * slumpRatio),
                                    peakX - glassWidthMax * (0.25f + slumpRatio * 0.1f), peakY + (adjustedPileHeight * 0.18f * slumpRatio),
                                    peakX, peakY
                                )
                                cubicTo(
                                    peakX + glassWidthMax * (0.25f + slumpRatio * 0.1f), peakY + (adjustedPileHeight * 0.18f * slumpRatio),
                                    cx + glassWidthMax * (0.3f - slumpRatio * 0.1f), pileBaseY - (adjustedPileHeight * 0.4f * slumpRatio),
                                    cx + glassWidthMax, pileBaseY
                                )
                            } else {
                                // Later stage: starts wrapping along walls and flattening
                                cubicTo(
                                    cx - glassWidthMax * 0.4f, pileBaseY - adjustedPileHeight * (0.6f - slumpRatio * 0.2f),
                                    peakX - glassWidthMax * (0.2f + slumpRatio * 0.13f), peakY + (adjustedPileHeight * 0.15f * slumpRatio),
                                    peakX, peakY
                                )
                                cubicTo(
                                    peakX + glassWidthMax * (0.2f + slumpRatio * 0.13f), peakY + (adjustedPileHeight * 0.15f * slumpRatio),
                                    cx + glassWidthMax * 0.4f, pileBaseY - adjustedPileHeight * (0.6f - slumpRatio * 0.2f),
                                    cx + glassWidthMax, pileBaseY
                                )
                            }
                            lineTo(cx + glassWidthMax, pileBaseY + 20f)
                            lineTo(cx - glassWidthMax, pileBaseY + 20f)
                            close()
                        }

                        drawPath(
                            path = bottomSandPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(sandColorLight, sandColorMain, sandColorDark),
                                startY = pileBaseY - adjustedPileHeight,
                                endY = pileBaseY
                            )
                        )
                    }
                }
            }
        }

        // 3. CENTRAL SAND TRICKLE (FLOW STREAM)
        // Draw the main streaming flow of sand if active with fluid pinching dynamics
        if (isFlowActive && sandTopRatio > 0.002f && abs(tiltAngle) <= 70f) {
            val netTiltRad = Math.toRadians(tiltAngle.toDouble()).toFloat()

            val startPt = Offset(cx, cy)
            val bottomLimitY = cy + halfGlassHeight - borderThickness
            val currentPilePeakY = bottomLimitY - (sandBottomRatio * halfGlassHeight * 0.95f)

            // Curve matching lateral gravity shift
            val endPt = Offset(
                x = cx + sin(netTiltRad) * (currentPilePeakY - cy) * 0.65f,
                y = currentPilePeakY
            )

            val cp1 = Offset(cx, cy + (currentPilePeakY - cy) * 0.25f)
            val cp2 = Offset(cx + sin(netTiltRad) * (currentPilePeakY - cy) * 0.3f, cy + (currentPilePeakY - cy) * 0.5f)

            // Draw segmented lines with variable/tapering width representing continuous stream acceleration
            val numSegments = 16
            var prevPt = startPt
            
            for (i in 1..numSegments) {
                val t = i.toFloat() / numSegments
                
                // Evaluate cubic bezier point
                val mt = 1f - t
                val mt2 = mt * mt
                val mt3 = mt2 * mt
                val t2 = t * t
                val t3 = t2 * t
                val currPt = Offset(
                    x = mt3 * startPt.x + 3f * mt2 * t * cp1.x + 3f * mt * t2 * cp2.x + t3 * endPt.x,
                    y = mt3 * startPt.y + 3f * mt2 * t * cp1.y + 3f * mt * t2 * cp2.y + t3 * endPt.y
                )

                // Pinch/Taper formula matching gravity acceleration: wider at top, narrower at bottom
                val maxW = 5.2f * densityPx
                val minW = 1.4f * densityPx
                val currentWidth = maxW - (maxW - minW) * sqrt(t)
                val currentInnerWidth = currentWidth * 0.45f

                // Outer stream
                drawLine(
                    color = sandColorMain.copy(alpha = 0.85f),
                    start = prevPt,
                    end = currPt,
                    strokeWidth = currentWidth,
                    cap = StrokeCap.Round
                )

                // Inner highlighted core
                drawLine(
                    color = sandColorLight.copy(alpha = 0.95f),
                    start = prevPt,
                    end = currPt,
                    strokeWidth = currentInnerWidth,
                    cap = StrokeCap.Round
                )

                prevPt = currPt
            }
        }

        // 4. ACTIVE DUST & TRICKLE PARTICLES OVERLAY
        if (particles.isNotEmpty()) {
            for (p in particles) {
                // Map local particle coordinate relative to waist cy
                val px = cx + p.x
                val py = cy + p.y

                // Only draw inside the glass body bounds to avoid visual leakage
                drawCircle(
                    color = p.color.copy(alpha = p.life),
                    radius = p.size,
                    center = Offset(px, py)
                )
            }
        }

        // ----------------- DRAW GLASS WALL SURFACE EFFECTS & GLARS -----------------

        // Glass Ambient Glow Infill
        drawPath(
            path = glassPath,
            color = glassHighlightColor
        )

        // Glass Outline reflections
        drawPath(
            path = glassPath,
            color = glassBorderColor,
            style = Stroke(width = 2.5f * densityPx)
        )

        // Glass Inner outline shadows
        drawPath(
            path = innerGlassPath,
            color = Color(0x24FFFFFF),
            style = Stroke(width = 1f * densityPx)
        )

        // White sheen glass glares (linear vertical diagonal reflections)
        // Left reflection
        drawSheenReflections(
            cx = cx,
            cy = cy,
            halfHeight = halfGlassHeight,
            glassWidth = glassWidthMax,
            densityPx = densityPx
        )

        // ----------------- TIMBER / METALLIC STRUCTURAL CAP PLATES -----------------
        val capRadius = capHeight * 0.45f

        // Top Rounded Cap Block
        drawRoundRect(
            color = darkCapColor,
            topLeft = Offset(cx - capWidth / 2f, cy - halfGlassHeight - capHeight),
            size = Size(capWidth, capHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(capRadius, capRadius)
        )

        // Bottom Rounded Cap Block
        drawRoundRect(
            color = darkCapColor,
            topLeft = Offset(cx - capWidth / 2f, cy + halfGlassHeight),
            size = Size(capWidth, capHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(capRadius, capRadius)
        )

        // Decorative steel metal nuts sealing the plates (minimalist rivets)
        val rivetR = 2.5f * densityPx
        val rivetOffset = capWidth * 0.42f
        val topCapY = cy - halfGlassHeight - capHeight / 2f
        val bottomCapY = cy + halfGlassHeight + capHeight / 2f

        // rivets top left and right
        drawCircle(color = Color(0xFF8E8E93), radius = rivetR, center = Offset(cx - rivetOffset, topCapY))
        drawCircle(color = Color(0xFF8E8E93), radius = rivetR, center = Offset(cx + rivetOffset, topCapY))
        // rivets bottom left and right
        drawCircle(color = Color(0xFF8E8E93), radius = rivetR, center = Offset(cx - rivetOffset, bottomCapY))
        drawCircle(color = Color(0xFF8E8E93), radius = rivetR, center = Offset(cx + rivetOffset, bottomCapY))
    }
}

// Draw realistic glass reflection gloss lines
private fun DrawScope.drawSheenReflections(
    cx: Float,
    cy: Float,
    halfHeight: Float,
    glassWidth: Float,
    densityPx: Float
) {
    val flareBrush = Brush.linearGradient(
        colors = listOf(Color(0xB3FFFFFF), Color(0x00FFFFFF)),
        start = Offset(0f, 0f),
        end = Offset(40f * densityPx, 80f * densityPx)
    )

    // Left curved sheen line in top bulb
    val leftUpperSheen = Path().apply {
        moveTo(cx - glassWidth * 0.35f, cy - halfHeight * 0.85f)
        cubicTo(
            cx - glassWidth * 0.38f, cy - halfHeight * 0.65f,
            cx - glassWidth * 0.28f, cy - halfHeight * 0.4f,
            cx - glassWidth * 0.15f, cy - halfHeight * 0.15f
        )
    }
    drawPath(
        path = leftUpperSheen,
        brush = flareBrush,
        style = Stroke(width = 4f * densityPx, cap = StrokeCap.Round)
    )

    // Right curved sheen line in bottom bulb
    val rightLowerSheen = Path().apply {
        moveTo(cx + glassWidth * 0.15f, cy + halfHeight * 0.15f)
        cubicTo(
            cx + glassWidth * 0.28f, cy + halfHeight * 0.4f,
            cx + glassWidth * 0.38f, cy + halfHeight * 0.65f,
            cx + glassWidth * 0.35f, cy + halfHeight * 0.85f
        )
    }
    drawPath(
        path = rightLowerSheen,
        brush = flareBrush,
        style = Stroke(width = 4f * densityPx, cap = StrokeCap.Round)
    )

    // Highlight dot glares for glassy spherical appearance
    drawCircle(
        color = Color(0x66FFFFFF),
        radius = 8f * densityPx,
        center = Offset(cx - glassWidth * 0.28f, cy - halfHeight * 0.72f)
    )
    drawCircle(
        color = Color(0x40FFFFFF),
        radius = 5f * densityPx,
        center = Offset(cx - glassWidth * 0.24f, cy - halfHeight * 0.67f)
    )
}
