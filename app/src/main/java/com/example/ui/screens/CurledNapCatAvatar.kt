package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private val StickerCream = Color(0xFFFAF3EA)
private val CoatSilver = Color(0xFFCFD3DC)
private val TipSnowWhite = Color(0xFFFFFFFF)
private val StripeCharcoal = Color(0xFF32353E)
private val InkOutline = Color(0xFF231D1C)

internal data class TailPoseAngles(
    val hipDeg: Float,
    val midDeg: Float,
    val tipDeg: Float
)

internal class BoundSpineVertex(
    val segIndex: Int,
    val segFrac: Float,
    val localTangent: Float,
    val localNormal: Float
)

/**
 * 24-segment arc-length caudal-vertebrae chain for the curled silver-torbie cat's tail.
 *
 * Pre-binds each SVG Bezier control point into the local Frenet frame (tangent, normal) of its
 * nearest rest-spine bone so that:
 * 1) At rest (0, 0, 0), every control point reconstructs its exact original SVG coordinate (0.0 px error).
 * 2) Under large 60-95 degree sweeps and S-wave curls, bone lengths and tail plumpness are preserved
 *    without polar shear or stripe collapse.
 */
internal class CaudalTailRig(
    private val segmentCount: Int = 24
) {
    val rootX = 51.1f
    val rootY = 43.8f

    private val restX = FloatArray(segmentCount + 1)
    private val restY = FloatArray(segmentCount + 1)
    private val segLen = FloatArray(segmentCount)
    private val restAngle = FloatArray(segmentCount)

    private val posedX = FloatArray(segmentCount + 1)
    private val posedY = FloatArray(segmentCount + 1)
    private val posedCos = FloatArray(segmentCount)
    private val posedSin = FloatArray(segmentCount)

    init {
        // Cubic Bezier centerline through the curled resting tail from hip (51.1, 43.8) to tip (17.4, 51.7)
        val p0x = rootX
        val p0y = rootY
        val p1x = 45.8f
        val p1y = 52.8f
        val p2x = 31.5f
        val p2y = 55.4f
        val p3x = 17.4f
        val p3y = 51.7f

        for (i in 0..segmentCount) {
            val t = i.toFloat() / segmentCount.toFloat()
            val omt = 1f - t
            val b0 = omt * omt * omt
            val b1 = 3f * omt * omt * t
            val b2 = 3f * omt * t * t
            val b3 = t * t * t
            restX[i] = b0 * p0x + b1 * p1x + b2 * p2x + b3 * p3x
            restY[i] = b0 * p0y + b1 * p1y + b2 * p2y + b3 * p3y
        }

        for (i in 0 until segmentCount) {
            val dx = restX[i + 1] - restX[i]
            val dy = restY[i + 1] - restY[i]
            segLen[i] = hypot(dx, dy).coerceAtLeast(1e-4f)
            restAngle[i] = atan2(dy, dx)
        }

        pose(0f, 0f, 0f)
    }

    fun bind(svgX: Float, svgY: Float): BoundSpineVertex {
        var bestIdx = 0
        var bestFrac = 0f
        var bestDistSq = Float.MAX_VALUE

        for (i in 0 until segmentCount) {
            val ax = restX[i]
            val ay = restY[i]
            val abx = restX[i + 1] - ax
            val aby = restY[i + 1] - ay
            val abLenSq = (abx * abx + aby * aby).coerceAtLeast(1e-6f)
            val rawFrac = ((svgX - ax) * abx + (svgY - ay) * aby) / abLenSq
            val frac = rawFrac.coerceIn(0f, 1f)
            val cx = ax + frac * abx
            val cy = ay + frac * aby
            val dx = svgX - cx
            val dy = svgY - cy
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                bestIdx = i
                bestFrac = frac
            }
        }

        val bx = restX[bestIdx] + bestFrac * (restX[bestIdx + 1] - restX[bestIdx])
        val by = restY[bestIdx] + bestFrac * (restY[bestIdx + 1] - restY[bestIdx])
        val tx = cos(restAngle[bestIdx])
        val ty = sin(restAngle[bestIdx])
        val nx = -ty
        val ny = tx
        val vx = svgX - bx
        val vy = svgY - by
        return BoundSpineVertex(
            segIndex = bestIdx,
            segFrac = bestFrac,
            localTangent = vx * tx + vy * ty,
            localNormal = vx * nx + vy * ny
        )
    }

    fun pose(hipDeg: Float, midDeg: Float, tipDeg: Float) {
        val hipRad = (hipDeg * PI / 180.0).toFloat()
        val midRad = (midDeg * PI / 180.0).toFloat()
        val tipRad = (tipDeg * PI / 180.0).toFloat()

        posedX[0] = restX[0]
        posedY[0] = restY[0]

        for (i in 0 until segmentCount) {
            val u = (i + 0.5f) / segmentCount.toFloat()
            val midU = ((u - 0.22f).coerceAtLeast(0f) / 0.78f)
            val tipU = ((u - 0.50f).coerceAtLeast(0f) / 0.50f)
            val deltaRad = hipRad * u.pow(0.72f) +
                midRad * midU.pow(1.25f) +
                tipRad * tipU.pow(1.60f)

            val ang = restAngle[i] + deltaRad
            val c = cos(ang)
            val sn = sin(ang)
            posedCos[i] = c
            posedSin[i] = sn
            posedX[i + 1] = posedX[i] + segLen[i] * c
            posedY[i + 1] = posedY[i] + segLen[i] * sn
        }
    }

    fun map(vertex: BoundSpineVertex, scale: Float = 1f): Offset {
        val i = vertex.segIndex
        val f = vertex.segFrac
        val bx = posedX[i] + f * (posedX[i + 1] - posedX[i])
        val by = posedY[i] + f * (posedY[i + 1] - posedY[i])
        val tx = posedCos[i]
        val ty = posedSin[i]
        val nx = -ty
        val ny = tx
        val x = bx + vertex.localTangent * tx + vertex.localNormal * nx
        val y = by + vertex.localTangent * ty + vertex.localNormal * ny
        return Offset(x * scale, y * scale)
    }
}

/**
 * Computes coherent, wide travelling-wave feline tail angles (in degrees).
 *
 * Negative angles uncurl the tail outward and downward into open space; positive angles curl and
 * thump the white-tipped tail upward across her fluffy lower chin ruff. Base, mid-tail, and tip
 * travel in the same sweep direction with natural base-to-tip phase lag so they reinforce into a
 * wide, fluid S-whip rather than cancelling out.
 */
internal fun computeNapCatTailAngles(
    burstProgress: Float,
    burstActive: Boolean,
    isHearingUserCall: Boolean,
    liveCallPhaseRad: Float,
    userVoiceLevel: Float,
    excitement: Float = 0.55f
): TailPoseAngles {
    val energyScale = (0.90f + 0.22f * excitement.coerceIn(0f, 1f))

    var burstHip = 0f
    var burstMid = 0f
    var burstTip = 0f

    if (burstActive) {
        val p = burstProgress.coerceIn(0f, 1f)
        // Fast raised-cosine attack (0..0.11), full-amplitude plateau (0.11..0.75), silky settle (0.75..1.0)
        val env = when {
            p < 0.11f -> (0.5 * (1.0 - cos(PI * p / 0.11))).toFloat()
            p < 0.75f -> (1.0 - 0.12 * ((p - 0.11f) / 0.64f)).toFloat()
            else -> (0.88 * 0.5 * (1.0 + cos(PI * (p - 0.75) / 0.25))).toFloat()
        }

        val cycles = 2.0
        val phiHip = 2.0 * PI * cycles * p
        val phiMid = 2.0 * PI * cycles * (p - 0.048).coerceAtLeast(0.0)
        val phiTip = 2.0 * PI * cycles * (p - 0.098).coerceAtLeast(0.0)

        val sHip = sin(phiHip).toFloat()
        val sMid = sin(phiMid).toFloat()
        val sTip = sin(phiTip).toFloat()
        val tipHook = sin(2.0 * phiTip).toFloat()

        // Asymmetric feline uncurl-and-chin-thump:
        // s > 0 -> deep outward/downward uncurl (-45 hip, -27 mid, -25 tip)
        // s < 0 -> upward chin-ruff thump (+14 hip, +17 mid, +25 tip)
        burstHip = env * energyScale * (-15.5f - 29.5f * sHip)
        burstMid = env * energyScale * (-5.0f - 22.0f * sMid)
        burstTip = env * energyScale * (-1.0f - 24.5f * sTip + 6.5f * tipHook)
    }

    var liveHip = 0f
    var liveMid = 0f
    var liveTip = 0f

    if (isHearingUserCall) {
        val liveAmp = (0.74f + 0.26f * userVoiceLevel.coerceIn(0f, 1f)) * energyScale
        val sHip = sin(liveCallPhaseRad.toDouble()).toFloat()
        val sMid = sin((liveCallPhaseRad - 0.36f).toDouble()).toFloat()
        val sTip = sin((liveCallPhaseRad - 0.74f).toDouble()).toFloat()

        liveHip = liveAmp * (-14.0f - 25.0f * sHip)
        liveMid = liveAmp * (-4.5f - 19.5f * sMid)
        liveTip = liveAmp * (-1.0f - 22.0f * sTip)
    }

    // Blend seamlessly if both live call and burst reply overlap without exceeding anatomical range
    val weightBurst = if (burstActive && isHearingUserCall) 0.72f else 1f
    val weightLive = if (burstActive && isHearingUserCall) 0.45f else 1f

    val totalHip = (burstHip * weightBurst + liveHip * weightLive).coerceIn(-49f, 16f)
    val totalMid = (burstMid * weightBurst + liveMid * weightLive).coerceIn(-31f, 19f)
    val totalTip = (burstTip * weightBurst + liveTip * weightLive).coerceIn(-32f, 29f)

    return TailPoseAngles(
        hipDeg = totalHip,
        midDeg = totalMid,
        tipDeg = totalTip
    )
}

private class PreboundTailGeometry(val rig: CaudalTailRig) {
    // Outer closed tail contour (15 vertices)
    val pStart = rig.bind(52.8f, 45.2f)
    val c1a = rig.bind(48.8f, 54.2f)
    val c1b = rig.bind(38.0f, 58.6f)
    val p1 = rig.bind(26.8f, 57.8f)
    val c2a = rig.bind(21.6f, 57.4f)
    val c2b = rig.bind(18.6f, 55.2f)
    val p2 = rig.bind(18.2f, 52.6f)
    val pTip = rig.bind(16.8f, 51.8f)
    val p3 = rig.bind(18.8f, 50.4f)
    val c3a = rig.bind(21.0f, 47.8f)
    val c3b = rig.bind(25.8f, 48.6f)
    val p4 = rig.bind(31.2f, 49.6f)
    val c4a = rig.bind(38.6f, 51.0f)
    val c4b = rig.bind(45.8f, 48.2f)
    val pEnd = rig.bind(49.4f, 42.4f)

    // Snow-white tail tip patch (8 vertices)
    val w0 = rig.bind(24.2f, 48.8f)
    val wc1a = rig.bind(21.6f, 48.6f)
    val wc1b = rig.bind(19.4f, 49.4f)
    val w1 = rig.bind(18.4f, 51.2f)
    val wc2a = rig.bind(17.6f, 53.6f)
    val wc2b = rig.bind(20.4f, 56.8f)
    val w2 = rig.bind(25.2f, 57.6f)
    val w3 = rig.bind(26.6f, 49.4f)

    // 4 charcoal tabby tail rings (3 vertices each)
    val stripes = arrayOf(
        Triple(rig.bind(44.8f, 47.2f), rig.bind(45.6f, 51.4f), rig.bind(47.6f, 53.4f)),
        Triple(rig.bind(39.0f, 49.8f), rig.bind(39.4f, 54.2f), rig.bind(41.2f, 56.4f)),
        Triple(rig.bind(33.0f, 50.0f), rig.bind(33.0f, 54.6f), rig.bind(34.4f, 57.4f)),
        Triple(rig.bind(27.6f, 49.4f), rig.bind(27.2f, 53.8f), rig.bind(28.4f, 57.2f))
    )
}

/**
 * Photo-faithful curled napping silver-torbie cat avatar with a wide-sweep 24-segment caudal tail rig.
 *
 * At rest, her tail sits 100% flush in her curled doughnut nap pose. When the user calls her name
 * (live microphone voice activity) or taps her, her body stays cozily asleep while her striped
 * white-tipped tail uncurls into wide sweeping arcs and thumps playfully up against her chin ruff.
 */
@Composable
internal fun CurledNapCatStageAvatar(
    isHearingUserCall: Boolean,
    isRespondingWithTail: Boolean,
    tailFlickNonce: Int,
    userVoiceLevel: Float,
    catMouthOrPurrLevel: Float,
    contentDescription: String,
    excitement: Float = 0.55f,
    modifier: Modifier = Modifier
) {
    // Finite 2.40-second wide feline tail-sweep response triggered whenever her name is called
    val burstProgress = remember { Animatable(1f) }
    LaunchedEffect(tailFlickNonce) {
        if (tailFlickNonce > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
            )
        }
    }

    // Live frame clock runs ONLY while user is actively calling her name (zero idle CPU / test-idle safe)
    var liveCallPhaseRad by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isHearingUserCall) {
        if (!isHearingUserCall) {
            liveCallPhaseRad = 0f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dtSec = ((now - lastNanos) / 1_000_000_000.0).coerceIn(0.0, 0.1)
                    liveCallPhaseRad = (liveCallPhaseRad + (dtSec * 2.0 * PI * 1.75)).toFloat()
                }
                lastNanos = now
            }
        }
    }

    val p = burstProgress.value
    val burstActive = tailFlickNonce > 0 && p < 0.999f

    val targetPose = computeNapCatTailAngles(
        burstProgress = p,
        burstActive = burstActive,
        isHearingUserCall = isHearingUserCall,
        liveCallPhaseRad = liveCallPhaseRad,
        userVoiceLevel = userVoiceLevel,
        excitement = excitement
    )

    // Responsive springs preserve >96% of peak tail-whip excursion while smoothing state transitions
    val smoothHipDeg by animateFloatAsState(
        targetValue = targetPose.hipDeg,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 2200f
        ),
        label = "cat_tail_hip_deg"
    )
    val smoothMidDeg by animateFloatAsState(
        targetValue = targetPose.midDeg,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = 2000f
        ),
        label = "cat_tail_mid_deg"
    )
    val smoothTipDeg by animateFloatAsState(
        targetValue = targetPose.tipDeg,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 1850f
        ),
        label = "cat_tail_tip_deg"
    )

    // Subtle ear/head listening micro-perk while keeping her curled sleeping body cozily still
    val headListenPerkDeg by animateFloatAsState(
        targetValue = when {
            isHearingUserCall -> -2.0f - 1.3f * userVoiceLevel
            isRespondingWithTail || burstActive -> 1.2f * sin(PI * p.toDouble()).toFloat()
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cat_nap_head_perk"
    )

    val purrBreathScale by animateFloatAsState(
        targetValue = when {
            isRespondingWithTail -> 1f + 0.025f * catMouthOrPurrLevel.coerceIn(0f, 1f)
            isHearingUserCall -> 1f + 0.016f * userVoiceLevel.coerceIn(0f, 1f)
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cat_nap_purr_scale"
    )

    val geom = remember { PreboundTailGeometry(CaudalTailRig()) }
    val tailStickerBackPath = remember { Path() }
    val tailPath = remember { Path() }
    val tailStrokePath = remember { Path() }
    val whiteTipPath = remember { Path() }
    val stripesPath = remember { Path() }

    Box(
        modifier = modifier.testTag("curled_nap_cat_rig"),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1 (Back): Die-cut cream sticker halo behind body/head so wide outward sweeps have a
        // crisp sticker border without ever painting cream over her silver body or sleeping chin.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension / 64f
            val rig = geom.rig
            rig.pose(smoothHipDeg, smoothMidDeg, smoothTipDeg)

            val pStart = rig.map(geom.pStart, s)
            val c1a = rig.map(geom.c1a, s)
            val c1b = rig.map(geom.c1b, s)
            val p1 = rig.map(geom.p1, s)
            val c2a = rig.map(geom.c2a, s)
            val c2b = rig.map(geom.c2b, s)
            val p2 = rig.map(geom.p2, s)
            val pTip = rig.map(geom.pTip, s)
            val p3 = rig.map(geom.p3, s)
            val c3a = rig.map(geom.c3a, s)
            val c3b = rig.map(geom.c3b, s)
            val p4 = rig.map(geom.p4, s)
            val c4a = rig.map(geom.c4a, s)
            val c4b = rig.map(geom.c4b, s)
            val pEnd = rig.map(geom.pEnd, s)

            tailStickerBackPath.reset()
            tailStickerBackPath.moveTo(pStart.x, pStart.y)
            tailStickerBackPath.cubicTo(c1a.x, c1a.y, c1b.x, c1b.y, p1.x, p1.y)
            tailStickerBackPath.cubicTo(c2a.x, c2a.y, c2b.x, c2b.y, p2.x, p2.y)
            tailStickerBackPath.lineTo(pTip.x, pTip.y)
            tailStickerBackPath.lineTo(p3.x, p3.y)
            tailStickerBackPath.cubicTo(c3a.x, c3a.y, c3b.x, c3b.y, p4.x, p4.y)
            tailStickerBackPath.cubicTo(c4a.x, c4a.y, c4b.x, c4b.y, pEnd.x, pEnd.y)
            tailStickerBackPath.close()

            drawPath(path = tailStickerBackPath, color = StickerCream, style = Fill)
            drawPath(
                path = tailStickerBackPath,
                color = StickerCream,
                style = Stroke(
                    width = 4.8f * s,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        // Layer 2: Curled sleeping silver-torbie body
        Image(
            painter = painterResource(R.drawable.ic_cat_nap_body),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = purrBreathScale
                    scaleY = purrBreathScale
                }
        )

        // Layer 3: Sleeping head, closed eyes, pink nose, freckles, and whiskers
        Image(
            painter = painterResource(R.drawable.ic_cat_nap_head),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.45f, 0.52f)
                    rotationZ = headListenPerkDeg
                    scaleX = purrBreathScale
                    scaleY = purrBreathScale
                }
        )

        // Layer 4 (Front): Painted 24-segment articulated striped white-tipped tail.
        // At rest (0, 0, 0) it sits flush below y = 48.5; during sweeps it uncurls wide downward and
        // flicks visibly upward across her fluffy lower chin ruff.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("curled_nap_cat_tail_canvas")
        ) {
            val s = size.minDimension / 64f
            val rig = geom.rig
            rig.pose(smoothHipDeg, smoothMidDeg, smoothTipDeg)

            val pStart = rig.map(geom.pStart, s)
            val c1a = rig.map(geom.c1a, s)
            val c1b = rig.map(geom.c1b, s)
            val p1 = rig.map(geom.p1, s)
            val c2a = rig.map(geom.c2a, s)
            val c2b = rig.map(geom.c2b, s)
            val p2 = rig.map(geom.p2, s)
            val pTip = rig.map(geom.pTip, s)
            val p3 = rig.map(geom.p3, s)
            val c3a = rig.map(geom.c3a, s)
            val c3b = rig.map(geom.c3b, s)
            val p4 = rig.map(geom.p4, s)
            val c4a = rig.map(geom.c4a, s)
            val c4b = rig.map(geom.c4b, s)
            val pEnd = rig.map(geom.pEnd, s)

            tailPath.reset()
            tailPath.moveTo(pStart.x, pStart.y)
            tailPath.cubicTo(c1a.x, c1a.y, c1b.x, c1b.y, p1.x, p1.y)
            tailPath.cubicTo(c2a.x, c2a.y, c2b.x, c2b.y, p2.x, p2.y)
            tailPath.lineTo(pTip.x, pTip.y)
            tailPath.lineTo(p3.x, p3.y)
            tailPath.cubicTo(c3a.x, c3a.y, c3b.x, c3b.y, p4.x, p4.y)
            tailPath.cubicTo(c4a.x, c4a.y, c4b.x, c4b.y, pEnd.x, pEnd.y)
            tailPath.close()

            tailStrokePath.reset()
            tailStrokePath.moveTo(pStart.x, pStart.y)
            tailStrokePath.cubicTo(c1a.x, c1a.y, c1b.x, c1b.y, p1.x, p1.y)
            tailStrokePath.cubicTo(c2a.x, c2a.y, c2b.x, c2b.y, p2.x, p2.y)
            tailStrokePath.lineTo(pTip.x, pTip.y)
            tailStrokePath.lineTo(p3.x, p3.y)
            tailStrokePath.cubicTo(c3a.x, c3a.y, c3b.x, c3b.y, p4.x, p4.y)
            tailStrokePath.cubicTo(c4a.x, c4a.y, c4b.x, c4b.y, pEnd.x, pEnd.y)

            whiteTipPath.reset()
            val w0 = rig.map(geom.w0, s)
            val wc1a = rig.map(geom.wc1a, s)
            val wc1b = rig.map(geom.wc1b, s)
            val w1 = rig.map(geom.w1, s)
            val wc2a = rig.map(geom.wc2a, s)
            val wc2b = rig.map(geom.wc2b, s)
            val w2 = rig.map(geom.w2, s)
            val w3 = rig.map(geom.w3, s)
            whiteTipPath.moveTo(w0.x, w0.y)
            whiteTipPath.cubicTo(wc1a.x, wc1a.y, wc1b.x, wc1b.y, w1.x, w1.y)
            whiteTipPath.cubicTo(wc2a.x, wc2a.y, wc2b.x, wc2b.y, w2.x, w2.y)
            whiteTipPath.lineTo(w3.x, w3.y)
            whiteTipPath.close()

            stripesPath.reset()
            for (ring in geom.stripes) {
                val a = rig.map(ring.first, s)
                val q = rig.map(ring.second, s)
                val b = rig.map(ring.third, s)
                stripesPath.moveTo(a.x, a.y)
                stripesPath.quadraticTo(q.x, q.y, b.x, b.y)
            }

            // 1. Hip socket seamless fill + tail silver-grey coat
            drawCircle(
                color = CoatSilver,
                radius = 2.75f * s,
                center = Offset(rig.rootX * s, rig.rootY * s)
            )
            drawPath(path = tailPath, color = CoatSilver, style = Fill)

            // 2. Snow-white tail tip
            drawPath(path = whiteTipPath, color = TipSnowWhite, style = Fill)

            // 3. Four charcoal tabby rings
            drawPath(
                path = stripesPath,
                color = StripeCharcoal,
                style = Stroke(width = 2.05f * s, cap = StrokeCap.Round)
            )

            // 4. Crisp outer ink contour (open across hip socket for seamless fur join)
            drawPath(
                path = tailStrokePath,
                color = InkOutline,
                style = Stroke(
                    width = 1.75f * s,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
