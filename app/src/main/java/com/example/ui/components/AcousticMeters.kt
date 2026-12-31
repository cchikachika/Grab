package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAcousticColors
import kotlin.math.pow

/**
 * Concentric target ring + dynamically sized inner circle indicator with physical half-life decay.
 * - Low value (dark / light) = small circle inside the ring
 * - High value (bright / heavy) = large circle expanding up to and past the ring
 * - Optimum level = circle radius matches the ring radius exactly
 * - When value is within/near the target optimum range, the ring turns green.
 * - Continuous exponential half-life smoothing prevents popping in/out between syllables or pauses.
 */
@Composable
fun AcousticTargetRing(
    value: Float,
    hasValue: Boolean,
    targetRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    contentDesc: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 36.dp,
    showTargetZone: Boolean = true,
    animateDecay: Boolean = true,
    attackHalfLifeSec: Double = 0.12,
    decayHalfLifeSec: Double = 0.65
) {
    val acoustic = LocalAcousticColors.current
    val optimum = ((targetRange.start + targetRange.endInclusive) / 2f).coerceIn(0.15f, 0.85f)
    val clampedValue = value.coerceIn(0f, 1f)
    val nearOptimum = showTargetZone && hasValue && clampedValue in targetRange

    // Compute target circle radius relative to ringRadius (1.0f == exact ring size):
    // 0 -> 0.18x ring, optimum -> 1.00x ring, 1.0 -> 1.42x ring (visibly larger than ring)
    val targetRadiusRatio = if (!hasValue) {
        0f
    } else if (clampedValue <= optimum) {
        val t = (clampedValue / optimum).coerceIn(0f, 1f)
        0.18f + 0.82f * t
    } else {
        val denom = (1f - optimum).coerceAtLeast(0.05f)
        val t = ((clampedValue - optimum) / denom).coerceIn(0f, 1f)
        1.0f + 0.42f * t
    }

    var displayedRatio by remember {
        mutableFloatStateOf(if (animateDecay) 0f else targetRadiusRatio)
    }
    val latestTargetRatio by rememberUpdatedState(targetRadiusRatio)
    val latestHasValue by rememberUpdatedState(hasValue)

    LaunchedEffect(animateDecay, hasValue) {
        if (!animateDecay) {
            displayedRatio = latestTargetRatio
            return@LaunchedEffect
        }
        if (!hasValue && displayedRatio <= 0.008f) {
            displayedRatio = 0f
            return@LaunchedEffect
        }

        var lastNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastNanos == 0L) {
                lastNanos = frameNanos
                continue
            }
            val dtSec = ((frameNanos - lastNanos) / 1_000_000_000.0).coerceIn(0.0, 0.05)
            lastNanos = frameNanos

            val active = latestHasValue
            val target = if (active) latestTargetRatio else 0f
            val halfLife = if (active) attackHalfLifeSec else decayHalfLifeSec
            val alpha = (1.0 - 2.0.pow(-dtSec / halfLife)).toFloat()
            displayedRatio += (target - displayedRatio) * alpha

            if (!active && displayedRatio <= 0.008f) {
                displayedRatio = 0f
                break
            }
        }
    }

    val idleRingColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.36f)
    val activeRingColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    val ringColor by animateColorAsState(
        targetValue = when {
            nearOptimum -> acoustic.inTarget
            hasValue -> activeRingColor
            else -> idleRingColor
        },
        animationSpec = tween(durationMillis = 220),
        label = "target_ring_stroke_color"
    )
    val fillColor by animateColorAsState(
        targetValue = if (nearOptimum) acoustic.inTarget else accentColor,
        animationSpec = tween(durationMillis = 220),
        label = "target_ring_fill_color"
    )

    Canvas(
        modifier = modifier
            .size(diameter)
            .semantics { contentDescription = contentDesc }
    ) {
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas

        val center = Offset(size.width / 2f, size.height / 2f)
        val strokePx = 2.4.dp.toPx()
        val maxCircleRadius = (minDim / 2f) - strokePx * 0.6f
        // Ring sits at ~70% of max radius so circles can grow cleanly past it when above optimum
        val ringRadius = maxCircleRadius / 1.42f

        // Dynamic filled circle with smooth exponential half-life decay & gentle fade near zero
        val currentRadius = (ringRadius * displayedRatio).coerceIn(0f, maxCircleRadius)
        if (currentRadius > 0.5f) {
            val baseAlpha = if (nearOptimum) 0.48f else 0.75f
            val fadeFactor = (displayedRatio / 0.22f).coerceIn(0f, 1f)
            drawCircle(
                color = fillColor.copy(alpha = baseAlpha * fadeFactor),
                radius = currentRadius,
                center = center
            )
        }

        // Subtle green halo behind ring when locked near optimum
        if (nearOptimum) {
            drawCircle(
                color = acoustic.inTarget.copy(alpha = 0.28f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = strokePx * 2.4f)
            )
        }

        // Fixed optimum reference ring (hidden when global target zone display is turned off)
        if (showTargetZone) {
            drawCircle(
                color = ringColor,
                radius = ringRadius,
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Compact static target-range bar for preset list rows (no qualitative words).
 */
@Composable
fun TargetRangeBar(
    range: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    val trackBaseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics { contentDescription = contentDesc }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val r = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(
            color = trackBaseColor,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = r
        )
        val x1 = w * range.start.coerceIn(0f, 1f)
        val x2 = w * range.endInclusive.coerceIn(0f, 1f)
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(x1, 0f),
            size = Size((x2 - x1).coerceAtLeast(4f), h),
            cornerRadius = r
        )
    }
}
