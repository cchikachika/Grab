package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AcousticDspEngine
import com.example.ui.FormantPoint
import com.example.ui.theme.LocalAcousticColors
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

private fun hzToLogY(
    hz: Float,
    heightPx: Float,
    minDisplayHz: Float,
    maxDisplayHz: Float
): Float {
    val safeHz = hz.coerceAtLeast(10f)
    val logMin = ln(minDisplayHz.toDouble())
    val logMax = ln(maxDisplayHz.toDouble())
    val norm = ((ln(safeHz.toDouble()) - logMin) / (logMax - logMin)).toFloat()
    // Unclamped: values > maxDisplayHz go above 0f (off top), values < minDisplayHz go > heightPx (off bottom)
    return heightPx * (1f - norm)
}

/**
 * Full-viewport acoustic line graph covering 70 Hz to 1000 Hz on a perceptual logarithmic
 * (octave-even) scale. Draws crisp horizontal Hz gridlines, vertical time divisions, Y-axis
 * labels, target band, resonance curve, and right-aligned scrolling live pitch trace directly
 * over background HUD elements without boxing or clipping inside a narrow card.
 */
@Composable
fun FullscreenPitchGraphOverlay(
    pitchPoints: List<Float?>,
    resonanceHzPoints: List<Float?>,
    targetMinHz: Float,
    targetMaxHz: Float,
    showTargetBand: Boolean,
    showResonanceOverlay: Boolean,
    showNoteNames: Boolean = true,
    droneHz: Float? = null,
    minDisplayHz: Float = 70f,
    maxDisplayHz: Float = 1000f,
    maxSlots: Int = AcousticDspEngine.LIVE_HISTORY_FRAMES,
    topSafePaddingDp: Float = 64f,
    bottomSafePaddingDp: Float = 76f,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 12.5.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold
    )
    val axisLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f)
    val noteLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val droneLabelTemplate = stringResource(R.string.chart_drone_label)
    // Exact musical-note-aligned logarithmic ticks across 70-1000 Hz (C-E-G major triad spacing)
    val gridTicks = listOf(
        73.4f to "D2",
        98.0f to "G2",
        130.8f to "C3",
        164.8f to "E3",
        196.0f to "G3",
        261.6f to "C4",
        329.6f to "E4",
        392.0f to "G4",
        523.3f to "C5",
        659.3f to "E5",
        784.0f to "G5",
        987.8f to "B5"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("fullscreen_pitch_chart")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Reserve right-side gutter for the vertical Hz & Note axis so the real-time dot lands directly adjacent to the scale
        val rightInset = 62.dp.toPx()
        val topPad = topSafePaddingDp.dp.toPx().coerceAtMost(h * 0.25f)
        val bottomPad = bottomSafePaddingDp.dp.toPx().coerceAtMost(h * 0.22f)
        val plotTop = topPad
        val plotHeight = (h - topPad - bottomPad).coerceAtLeast(1f)
        val plotWidth = (w - rightInset).coerceAtLeast(1f)

        fun yForHz(hz: Float): Float {
            return plotTop + hzToLogY(hz, plotHeight, minDisplayHz, maxDisplayHz)
        }

        // 1-second vertical time-grid divisions across the 10-second horizontal plot window (0..plotWidth)
        val timeDivisions = AcousticDspEngine.LIVE_HISTORY_SECONDS
        for (col in 1..timeDivisions) {
            val gx = plotWidth * (col.toFloat() / timeDivisions.toFloat())
            val isMajorTick = col == timeDivisions / 2 || col == timeDivisions
            drawLine(
                color = acoustic.chartGrid.copy(alpha = if (isMajorTick) 0.62f else 0.38f),
                start = Offset(gx, 0f),
                end = Offset(gx, h),
                strokeWidth = if (isMajorTick) 1.1.dp.toPx() else 0.9.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 10f))
            )
        }

        // Target pitch zone band spanning 100% of the horizontal screen width
        if (showTargetBand) {
            val topY = yForHz(targetMaxHz)
            val bottomY = yForHz(targetMinHz)
            drawRect(
                color = acoustic.targetBand,
                topLeft = Offset(0f, topY),
                size = Size(w, (bottomY - topY).coerceAtLeast(2f))
            )
            val bandEdge = acoustic.inTarget.copy(alpha = 0.65f)
            drawLine(
                color = bandEdge,
                start = Offset(0f, topY),
                end = Offset(w, topY),
                strokeWidth = 1.4.dp.toPx()
            )
            drawLine(
                color = bandEdge,
                start = Offset(0f, bottomY),
                end = Offset(w, bottomY),
                strokeWidth = 1.4.dp.toPx()
            )
            val targetLabel = "${targetMinHz.roundToInt()}-${targetMaxHz.roundToInt()} Hz"
            val targetLayout = textMeasurer.measure(targetLabel, style = axisStyle)
            drawText(
                textLayoutResult = targetLayout,
                color = acoustic.inTarget,
                topLeft = Offset(
                    x = 12.dp.toPx(),
                    y = (topY + 4.dp.toPx()).coerceIn(plotTop, h - targetLayout.size.height - 4f)
                )
            )
        }

        // Logarithmic horizontal Hz gridlines spanning 100% width (0f..w)
        for ((hz, note) in gridTicks) {
            val y = yForHz(hz)
            val isMajor = note.startsWith("C") || note == "D2" || note == "B5"
            drawLine(
                color = acoustic.chartGrid.copy(alpha = if (isMajor) 0.90f else 0.58f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (isMajor) 1.2.dp.toPx() else 0.9.dp.toPx(),
                pathEffect = if (isMajor) null else PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
            )
        }

        // Active reference drone horizontal guide spanning 100% width
        if (droneHz != null) {
            val dy = yForHz(droneHz)
            drawLine(
                color = acoustic.droneAccent.copy(alpha = 0.92f),
                start = Offset(0f, dy),
                end = Offset(w, dy),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
            )
            val droneText = String.format(droneLabelTemplate, droneHz.roundToInt())
            val droneLayout = textMeasurer.measure(droneText, style = axisStyle)
            drawText(
                textLayoutResult = droneLayout,
                color = acoustic.droneAccent,
                topLeft = Offset(
                    x = 12.dp.toPx(),
                    y = (dy - droneLayout.size.height - 4.dp.toPx()).coerceAtLeast(4.dp.toPx())
                )
            )
        }

        val count = pitchPoints.size
        if (count >= 1) {
            val totalSlots = maxOf(maxSlots, count).coerceAtLeast(2)
            val stepX = plotWidth / (totalSlots - 1)
            val startSlot = totalSlots - count

            // Resonance frequency trace (R1 = Delta-F / 2 in Hz) + live resonance point plotted on the exact same logarithmic Hz axis as F0
            if (showResonanceOverlay && resonanceHzPoints.size == count && count >= 1) {
                val resPath = Path()
                val isolatedResPoints = mutableListOf<Offset>()
                var inResSegment = false
                var resSegLen = 0
                var resSegStart = Offset.Zero
                var lastResPt: Offset? = null
                for (i in 0 until count) {
                    val rHz = resonanceHzPoints[i]
                    if (rHz != null && rHz > 0f) {
                        val x = (startSlot + i) * stepX
                        val y = yForHz(rHz)
                        val pt = Offset(x, y)
                        if (!inResSegment) {
                            resPath.moveTo(x, y)
                            inResSegment = true
                            resSegLen = 1
                            resSegStart = pt
                        } else {
                            resPath.lineTo(x, y)
                            resSegLen++
                        }
                        lastResPt = pt
                    } else {
                        if (inResSegment && resSegLen == 1) {
                            isolatedResPoints.add(resSegStart)
                        }
                        inResSegment = false
                        resSegLen = 0
                    }
                }
                if (inResSegment && resSegLen == 1) {
                    isolatedResPoints.add(resSegStart)
                }
                drawPath(
                    path = resPath,
                    color = acoustic.resonanceTrace.copy(alpha = 0.82f),
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                for (pt in isolatedResPoints) {
                    drawCircle(
                        color = acoustic.resonanceTrace,
                        radius = 2.4.dp.toPx(),
                        center = pt
                    )
                }
                val latestRes = resonanceHzPoints.lastOrNull()
                if (latestRes != null && latestRes > 0f && lastResPt != null) {
                    drawCircle(
                        color = acoustic.resonanceTrace.copy(alpha = 0.28f),
                        radius = 9.dp.toPx(),
                        center = lastResPt
                    )
                    drawCircle(
                        color = acoustic.resonanceTrace,
                        radius = 4.2.dp.toPx(),
                        center = lastResPt
                    )
                }
            }

            // Primary fundamental pitch trace spanning 0f..w (unclamped — freely travels off-chart)
            val pitchPath = Path()
            val isolatedPoints = mutableListOf<Offset>()
            var inSegment = false
            var segmentLen = 0
            var segmentStart = Offset.Zero
            var lastX = (totalSlots - 1) * stepX
            var lastY = plotTop + plotHeight / 2f
            var lastVoicedHz: Float? = null

            for (i in 0 until count) {
                val hz = pitchPoints[i]
                if (hz != null && hz > 0f) {
                    val x = (startSlot + i) * stepX
                    val y = yForHz(hz)
                    if (!inSegment) {
                        pitchPath.moveTo(x, y)
                        inSegment = true
                        segmentLen = 1
                        segmentStart = Offset(x, y)
                    } else {
                        pitchPath.lineTo(x, y)
                        segmentLen++
                    }
                    lastX = x
                    lastY = y
                    lastVoicedHz = hz
                } else {
                    if (inSegment && segmentLen == 1) {
                        isolatedPoints.add(segmentStart)
                    }
                    inSegment = false
                    segmentLen = 0
                }
            }
            if (inSegment && segmentLen == 1) {
                isolatedPoints.add(segmentStart)
            }

            // Outer glow + crisp primary pitch curve tuned for 10-second horizontal compression
            drawPath(
                path = pitchPath,
                color = acoustic.pitchTrace.copy(alpha = 0.25f),
                style = Stroke(
                    width = 7.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                path = pitchPath,
                color = acoustic.pitchTrace,
                style = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Draw single-frame isolated voiced dots so brief sounds stay visible
            for (pt in isolatedPoints) {
                drawCircle(
                    color = acoustic.pitchTrace,
                    radius = 2.5.dp.toPx(),
                    center = pt
                )
            }

            // Live glowing trace head (unclamped — sits directly adjacent to the right-side Hz axis, no trailing text badge)
            val latestHz = pitchPoints.lastOrNull()
            if (latestHz != null && latestHz > 0f && lastVoicedHz != null) {
                drawCircle(
                    color = acoustic.pitchTrace.copy(alpha = 0.30f),
                    radius = 13.dp.toPx(),
                    center = Offset(lastX, lastY)
                )
                drawCircle(
                    color = acoustic.pitchTrace,
                    radius = 5.5.dp.toPx(),
                    center = Offset(lastX, lastY)
                )
            }
        }

        // Right-edge vertical Hz (+ optional musical note) axis labels right beside the real-time trace head
        val axisRightEdge = (w - 6.dp.toPx()).coerceAtLeast(8.dp.toPx())
        for ((hz, note) in gridTicks) {
            val y = yForHz(hz)
            val hzLayout = textMeasurer.measure("${hz.roundToInt()}", style = axisStyle)
            if (showNoteNames) {
                val noteLayout = textMeasurer.measure(note, style = axisStyle)
                val lineH = maxOf(hzLayout.size.height, noteLayout.size.height)
                val labelY = y - lineH / 2f
                val noteX = (axisRightEdge - noteLayout.size.width).coerceAtLeast(2.dp.toPx())
                val hzX = (noteX - hzLayout.size.width - 4.dp.toPx()).coerceAtLeast(2.dp.toPx())

                drawRoundRect(
                    color = acoustic.chartWell.copy(alpha = 0.78f),
                    topLeft = Offset(hzX - 3.dp.toPx(), labelY - 1.dp.toPx()),
                    size = Size(
                        width = (axisRightEdge - hzX) + 6.dp.toPx(),
                        height = lineH + 2.dp.toPx()
                    ),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                drawText(
                    textLayoutResult = hzLayout,
                    color = axisLabelColor,
                    topLeft = Offset(hzX, labelY)
                )
                drawText(
                    textLayoutResult = noteLayout,
                    color = noteLabelColor,
                    topLeft = Offset(noteX, labelY)
                )
            } else {
                val lineH = hzLayout.size.height
                val labelY = y - lineH / 2f
                val hzX = (axisRightEdge - hzLayout.size.width).coerceAtLeast(2.dp.toPx())

                drawRoundRect(
                    color = acoustic.chartWell.copy(alpha = 0.78f),
                    topLeft = Offset(hzX - 3.dp.toPx(), labelY - 1.dp.toPx()),
                    size = Size(
                        width = (axisRightEdge - hzX) + 6.dp.toPx(),
                        height = lineH + 2.dp.toPx()
                    ),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                drawText(
                    textLayoutResult = hzLayout,
                    color = axisLabelColor,
                    topLeft = Offset(hzX, labelY)
                )
            }
        }
    }
}

/**
 * Card-contained Pitch & Resonance contour visualizer for Voice Spec Replay.
 * Uses the same perceptual logarithmic 70 Hz to 1000 Hz scale without clamping.
 */
@Composable
fun PitchContourCanvas(
    pitchPoints: List<Float?>,
    brightnessPoints: List<Float?>,
    targetMinHz: Float,
    targetMaxHz: Float,
    showTargetBand: Boolean,
    showResonanceOverlay: Boolean,
    showNoteNames: Boolean = true,
    droneHz: Float? = null,
    playbackProgress: Float? = null,
    isLiveHead: Boolean = true,
    minDisplayHz: Float = 70f,
    maxDisplayHz: Float = 1000f,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val axisLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)

    val gridTicks = listOf(
        73.4f to "D2",
        98.0f to "G2",
        130.8f to "C3",
        164.8f to "E3",
        196.0f to "G3",
        261.6f to "C4",
        329.6f to "E4",
        392.0f to "G4",
        523.3f to "C5",
        659.3f to "E5",
        784.0f to "G5",
        987.8f to "B5"
    )
    val gridHz = gridTicks.map { it.first }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = acoustic.chartWell,
        border = BorderStroke(1.dp, outlineColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(62.dp)
                    .padding(vertical = 12.dp, horizontal = 6.dp)
            ) {
                val trackHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                gridTicks.forEach { (hz, note) ->
                    val yPx = hzToLogY(hz, trackHeightPx, minDisplayHz, maxDisplayHz).roundToInt()
                    Text(
                        text = if (showNoteNames) "${hz.roundToInt()} $note" else "${hz.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 11.sp
                        ),
                        color = axisLabelColor,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset {
                                IntOffset(x = 0, y = (yPx - 14).coerceIn(0, (trackHeightPx.toInt() - 22).coerceAtLeast(0)))
                            }
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp)
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                if (showTargetBand) {
                    val topY = hzToLogY(targetMaxHz, h, minDisplayHz, maxDisplayHz)
                    val bottomY = hzToLogY(targetMinHz, h, minDisplayHz, maxDisplayHz)
                    drawRect(
                        color = acoustic.targetBand,
                        topLeft = Offset(0f, topY),
                        size = Size(w, (bottomY - topY).coerceAtLeast(2f))
                    )
                    val bandEdge = acoustic.inTarget.copy(alpha = 0.55f)
                    drawLine(
                        color = bandEdge,
                        start = Offset(0f, topY),
                        end = Offset(w, topY),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawLine(
                        color = bandEdge,
                        start = Offset(0f, bottomY),
                        end = Offset(w, bottomY),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }

                for (hz in gridHz) {
                    val y = hzToLogY(hz, h, minDisplayHz, maxDisplayHz)
                    drawLine(
                        color = acoustic.chartGrid,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                if (droneHz != null) {
                    val dy = hzToLogY(droneHz, h, minDisplayHz, maxDisplayHz)
                    drawLine(
                        color = acoustic.droneAccent.copy(alpha = 0.90f),
                        start = Offset(0f, dy),
                        end = Offset(w, dy),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                }

                val count = pitchPoints.size
                val traceWidth = (w - 64.dp.toPx()).coerceAtLeast(1f)
                if (count >= 2) {
                    val stepX = traceWidth / (count - 1).coerceAtLeast(1)

                    if (showResonanceOverlay && brightnessPoints.size == count) {
                        val resPath = Path()
                        var inSegment = false
                        for (i in 0 until count) {
                            val b = brightnessPoints[i]
                            if (b != null && b >= 0f) {
                                val x = i * stepX
                                // Map stored brightness (0..1) back to physical R1 = Delta-F / 2 (460..640 Hz) on the Hz axis
                                val estR1Hz = (460f + b * 180f).let { r1 ->
                                    val p = pitchPoints.getOrNull(i)
                                    if (p != null && p > 0f) maxOf(r1, p) else r1
                                }
                                val y = hzToLogY(estR1Hz, h, minDisplayHz, maxDisplayHz)
                                if (!inSegment) {
                                    resPath.moveTo(x, y)
                                    inSegment = true
                                } else {
                                    resPath.lineTo(x, y)
                                }
                            } else {
                                inSegment = false
                            }
                        }
                        drawPath(
                            path = resPath,
                            color = acoustic.resonanceTrace.copy(alpha = 0.72f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    val pitchPath = Path()
                    var inSegment = false
                    var lastX = 0f
                    var lastY = 0f
                    var hasLiveHead = false

                    for (i in 0 until count) {
                        val hz = pitchPoints[i]
                        if (hz != null && hz > 0f) {
                            val x = i * stepX
                            val y = hzToLogY(hz, h, minDisplayHz, maxDisplayHz)
                            if (!inSegment) {
                                pitchPath.moveTo(x, y)
                                inSegment = true
                            } else {
                                pitchPath.lineTo(x, y)
                            }
                            lastX = x
                            lastY = y
                            hasLiveHead = true
                        } else {
                            inSegment = false
                        }
                    }

                    drawPath(
                        path = pitchPath,
                        color = acoustic.pitchTrace,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    if (isLiveHead && hasLiveHead && pitchPoints.lastOrNull()?.let { it > 0f } == true) {
                        drawCircle(
                            color = acoustic.pitchTrace.copy(alpha = 0.28f),
                            radius = 9.dp.toPx(),
                            center = Offset(lastX, lastY)
                        )
                        drawCircle(
                            color = acoustic.pitchTrace,
                            radius = 4.5.dp.toPx(),
                            center = Offset(lastX, lastY)
                        )
                    }
                }

                if (playbackProgress != null) {
                    val px = traceWidth * playbackProgress.coerceIn(0f, 1f)
                    drawLine(
                        color = acoustic.droneAccent,
                        start = Offset(px, 0f),
                        end = Offset(px, h),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawCircle(
                        color = acoustic.droneAccent,
                        radius = 4.5.dp.toPx(),
                        center = Offset(px, 4.dp.toPx())
                    )
                }
            }
        }
    }
}

data class VowelAnchor(
    val symbol: String,
    val cueWord: String,
    val f1Hz: Float,
    val f2Hz: Float
)

// Hillenbrand et al. (1995) American English female-typical (~14.4 cm VTL) vowel anchors
val BRIGHT_VOWEL_SPACE = listOf(
    VowelAnchor("/i/", "heed", 437f, 2761f),
    VowelAnchor("/e/", "head", 610f, 2050f),
    VowelAnchor("/ae/", "had", 669f, 2349f),
    VowelAnchor("/a/", "father", 936f, 1551f),
    VowelAnchor("/u/", "who'd", 459f, 1105f)
)

// Hillenbrand et al. (1995) American English male-typical (~17.3 cm VTL) vowel anchors
val DARK_VOWEL_SPACE = listOf(
    VowelAnchor("/i/", "heed", 342f, 2322f),
    VowelAnchor("/e/", "head", 510f, 1770f),
    VowelAnchor("/ae/", "had", 588f, 1952f),
    VowelAnchor("/a/", "father", 768f, 1333f),
    VowelAnchor("/u/", "who'd", 378f, 997f)
)

// Neutral midpoint reference markers for clean interactive anchor dots
val CARDINAL_VOWELS = listOf(
    VowelAnchor("/i/", "heed", 385f, 2500f),
    VowelAnchor("/e/", "head", 560f, 1910f),
    VowelAnchor("/ae/", "had", 635f, 2120f),
    VowelAnchor("/a/", "father", 845f, 1420f),
    VowelAnchor("/u/", "who'd", 415f, 1050f)
)

/**
 * Interactive 2D F1/F2 Vowel Resonance Map grounded in Hillenbrand et al. (1995).
 * Displays both Brighter/Shorter VTL (female-typical) and Darker/Larger VTL (male-typical)
 * vowel polygons. Live formant points are unclamped and freely travel off-chart if outside bounds.
 */
@Composable
fun VowelResonanceMapCanvas(
    trail: List<FormantPoint>,
    highlightedVowels: Set<String> = emptySet(),
    showTargetBand: Boolean = true,
    targetBrightnessMid: Float? = null,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    val minF2 = 850f
    val maxF2 = 2850f
    val minF1 = 260f
    val maxF1 = 1000f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = acoustic.chartWell,
        border = BorderStroke(1.dp, outlineColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val fullW = size.width
                val fullH = size.height
                if (fullW <= 0f || fullH <= 0f) return@Canvas
                val padH = 20.dp.toPx()
                val padV = 28.dp.toPx()
                val w = (fullW - padH * 2f).coerceAtLeast(1f)
                val h = (fullH - padV * 2f).coerceAtLeast(1f)

                // Unclamped mapping so extreme formants draw freely outside the axis box (negative/overflow)
                fun f2ToX(f2: Float): Float {
                    val norm = (maxF2 - f2) / (maxF2 - minF2)
                    return padH + w * norm
                }

                fun f1ToY(f1: Float): Float {
                    val norm = (f1 - minF1) / (maxF1 - minF1)
                    return padV + h * norm
                }

                // Subtle acoustic atmosphere gradient across full card
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            secondaryColor.copy(alpha = 0.14f),
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.10f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(fullW, fullH)
                    ),
                    cornerRadius = CornerRadius(12.dp.toPx())
                )

                // Gridlines spanning full card
                listOf(1000f, 1500f, 2000f, 2500f).forEach { f2 ->
                    val x = f2ToX(f2)
                    drawLine(
                        color = acoustic.chartGrid,
                        start = Offset(x, 0f),
                        end = Offset(x, fullH),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }
                listOf(400f, 600f, 800f).forEach { f1 ->
                    val y = f1ToY(f1)
                    drawLine(
                        color = acoustic.chartGrid,
                        start = Offset(0f, y),
                        end = Offset(fullW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                val emphasizeBright = showTargetBand && targetBrightnessMid != null && targetBrightnessMid >= 0.56f
                val emphasizeDark = showTargetBand && targetBrightnessMid != null && targetBrightnessMid <= 0.46f

                // Hillenbrand (1995) Brighter / Shorter VTL vowel polygon (warm amber outline)
                val brightPoly = Path()
                BRIGHT_VOWEL_SPACE.forEachIndexed { idx, v ->
                    val pt = Offset(f2ToX(v.f2Hz), f1ToY(v.f1Hz))
                    if (idx == 0) brightPoly.moveTo(pt.x, pt.y) else brightPoly.lineTo(pt.x, pt.y)
                }
                brightPoly.close()
                if (emphasizeBright) {
                    drawPath(
                        path = brightPoly,
                        color = secondaryColor.copy(alpha = 0.08f)
                    )
                }
                drawPath(
                    path = brightPoly,
                    color = secondaryColor.copy(
                        alpha = when {
                            !showTargetBand -> 0.22f
                            emphasizeBright -> 0.82f
                            emphasizeDark -> 0.34f
                            else -> 0.58f
                        }
                    ),
                    style = Stroke(
                        width = when {
                            !showTargetBand -> 1.1.dp.toPx()
                            emphasizeBright -> 2.2.dp.toPx()
                            else -> 1.6.dp.toPx()
                        }
                    )
                )

                // Hillenbrand (1995) Darker / Larger VTL vowel polygon (dashed teal-slate outline)
                val darkPoly = Path()
                DARK_VOWEL_SPACE.forEachIndexed { idx, v ->
                    val pt = Offset(f2ToX(v.f2Hz), f1ToY(v.f1Hz))
                    if (idx == 0) darkPoly.moveTo(pt.x, pt.y) else darkPoly.lineTo(pt.x, pt.y)
                }
                darkPoly.close()
                if (emphasizeDark) {
                    drawPath(
                        path = darkPoly,
                        color = primaryColor.copy(alpha = 0.08f)
                    )
                }
                drawPath(
                    path = darkPoly,
                    color = primaryColor.copy(
                        alpha = when {
                            !showTargetBand -> 0.20f
                            emphasizeDark -> 0.80f
                            emphasizeBright -> 0.34f
                            else -> 0.55f
                        }
                    ),
                    style = Stroke(
                        width = when {
                            !showTargetBand -> 1.1.dp.toPx()
                            emphasizeDark -> 2.2.dp.toPx()
                            else -> 1.6.dp.toPx()
                        },
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                )

                // Cardinal vowel anchor markers
                CARDINAL_VOWELS.forEach { vowel ->
                    val center = Offset(f2ToX(vowel.f2Hz), f1ToY(vowel.f1Hz))
                    val isHighlighted = vowel.symbol in highlightedVowels
                    if (isHighlighted) {
                        drawCircle(
                            color = secondaryColor.copy(alpha = 0.25f),
                            radius = 18.dp.toPx(),
                            center = center
                        )
                    }
                    drawCircle(
                        color = surfaceColor,
                        radius = 8.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = if (isHighlighted) secondaryColor else outlineColor,
                        radius = 8.dp.toPx(),
                        center = center,
                        style = Stroke(width = if (isHighlighted) 2.2.dp.toPx() else 1.5.dp.toPx())
                    )
                }

                // Fading formant motion trail (unclamped — freely travels off-chart)
                if (trail.size >= 2) {
                    for (i in 1 until trail.size) {
                        val fraction = i.toFloat() / trail.size.toFloat()
                        val prev = trail[i - 1]
                        val curr = trail[i]
                        drawLine(
                            color = acoustic.resonanceTrace.copy(alpha = 0.20f + 0.75f * fraction),
                            start = Offset(f2ToX(prev.f2Hz), f1ToY(prev.f1Hz)),
                            end = Offset(f2ToX(curr.f2Hz), f1ToY(curr.f1Hz)),
                            strokeWidth = (1.6f + 2.2f * fraction).dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Current live formant dot (unclamped — disappears cleanly when off-chart)
                trail.lastOrNull()?.let { head ->
                    val headPos = Offset(f2ToX(head.f2Hz), f1ToY(head.f1Hz))
                    drawCircle(
                        color = acoustic.pitchTrace.copy(alpha = 0.28f),
                        radius = 15.dp.toPx(),
                        center = headPos
                    )
                    drawCircle(
                        color = acoustic.pitchTrace,
                        radius = 6.5.dp.toPx(),
                        center = headPos
                    )
                }
            }

            // Crisp high-contrast edge axis labels
            Text(
                text = stringResource(R.string.res_axis_bright),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Text(
                text = stringResource(R.string.res_axis_dark),
                style = MaterialTheme.typography.labelSmall,
                color = primaryColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Text(
                text = stringResource(R.string.res_axis_closed),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
            )
            Text(
                text = stringResource(R.string.res_axis_open),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )

            // Vowel labels aligned to chart regions
            Text(
                text = stringResource(R.string.vowel_label_i),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 34.dp)
            )
            Text(
                text = stringResource(R.string.vowel_label_u),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 24.dp, top = 38.dp)
            )
            Text(
                text = stringResource(R.string.vowel_label_e),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 66.dp, bottom = 14.dp)
            )
            Text(
                text = stringResource(R.string.vowel_label_ae),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 46.dp, bottom = 52.dp)
            )
            Text(
                text = stringResource(R.string.vowel_label_a),
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 56.dp, bottom = 32.dp)
            )
        }
    }
}

@Composable
fun HorizontalSpectrumBar(
    title: String,
    valueLabel: String,
    value: Float,
    isActive: Boolean,
    leftLabel: String,
    rightLabel: String,
    accentColor: Color,
    targetRange: ClosedFloatingPointRange<Float>? = null,
    modifier: Modifier = Modifier
) {
    val animatedValue by animateFloatAsState(
        targetValue = if (isActive) value.coerceIn(0f, 1f) else 0.5f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "spectrum_bar"
    )
    val trackBg = MaterialTheme.colorScheme.surfaceVariant
    val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (isActive) valueLabel else "--",
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) accentColor else labelTextColor,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val h = size.height
            val w = size.width
            val trackH = 8.dp.toPx()
            val trackTop = (h - trackH) / 2f

            drawRoundRect(
                color = trackBg,
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )

            if (targetRange != null) {
                val startX = w * targetRange.start.coerceIn(0f, 1f)
                val endX = w * targetRange.endInclusive.coerceIn(0f, 1f)
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.28f),
                    topLeft = Offset(startX, trackTop),
                    size = Size((endX - startX).coerceAtLeast(4f), trackH),
                    cornerRadius = CornerRadius(trackH / 2f)
                )
            }

            if (isActive) {
                val markerX = w * animatedValue
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f),
                    radius = 7.dp.toPx(),
                    center = Offset(markerX, h / 2f)
                )
                drawCircle(
                    color = accentColor,
                    radius = 5.dp.toPx(),
                    center = Offset(markerX, h / 2f)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = leftLabel, style = MaterialTheme.typography.bodySmall, color = labelTextColor)
            Text(text = rightLabel, style = MaterialTheme.typography.bodySmall, color = labelTextColor)
        }
    }
}

@Composable
fun PitchMatchMeter(
    centsDiff: Float?,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val clampedCents = (centsDiff ?: 0f).coerceIn(-60f, 60f)
    val normPos by animateFloatAsState(
        targetValue = (clampedCents + 60f) / 120f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pitch_match"
    )
    val isLocked = centsDiff != null && abs(centsDiff) <= 15f
    val indicatorColor = when {
        centsDiff == null -> MaterialTheme.colorScheme.outline
        isLocked -> acoustic.inTarget
        else -> acoustic.resonanceTrace
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val w = size.width
            val h = size.height
            val barH = 8.dp.toPx()
            val top = (h - barH) / 2f

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(w, barH),
                cornerRadius = CornerRadius(barH / 2f)
            )

            val centerStart = w * (45f / 120f)
            val centerWidth = w * (30f / 120f)
            drawRoundRect(
                color = acoustic.inTarget.copy(alpha = 0.28f),
                topLeft = Offset(centerStart, top),
                size = Size(centerWidth, barH),
                cornerRadius = CornerRadius(barH / 2f)
            )

            drawLine(
                color = acoustic.inTarget,
                start = Offset(w / 2f, 2.dp.toPx()),
                end = Offset(w / 2f, h - 2.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )

            if (centsDiff != null) {
                val x = w * normPos
                drawCircle(
                    color = indicatorColor.copy(alpha = 0.30f),
                    radius = 10.dp.toPx(),
                    center = Offset(x, h / 2f)
                )
                drawCircle(
                    color = indicatorColor,
                    radius = 6.dp.toPx(),
                    center = Offset(x, h / 2f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.drone_meter_flat),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.drone_meter_in_tune),
                style = MaterialTheme.typography.labelSmall,
                color = acoustic.inTarget
            )
            Text(
                stringResource(R.string.drone_meter_sharp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MicPermissionCard(
    wasDenied: Boolean,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ResonaIcons.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(ResonaIcons.HeroSize)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.mic_permission_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (wasDenied) {
                    stringResource(R.string.mic_permission_denied)
                } else {
                    stringResource(R.string.mic_permission_body)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = ResonaIcons.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(ResonaIcons.StandardSize)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.privacy_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("grant_mic_permission_button")
            ) {
                Text(text = stringResource(R.string.mic_permission_grant))
            }
        }
    }
}
