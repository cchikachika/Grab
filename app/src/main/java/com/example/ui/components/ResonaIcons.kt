package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unified, consistent Material Rounded Filled vector icon set.
 * Every UI icon shares the exact same StandardSize (30.dp), optical 3..21 viewport bounds,
 * and bold rounded visual weight.
 */
object ResonaIcons {
    val StandardSize: Dp = 30.dp
    val HeroSize: Dp = 56.dp

    private val Fill = SolidColor(Color.Black)

    private inline fun filledIcon(
        name: String,
        autoMirror: Boolean = false,
        fillType: PathFillType = PathFillType.NonZero,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = StandardSize,
        defaultHeight = StandardSize,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply {
        path(fill = Fill, pathFillType = fillType, pathBuilder = block)
    }.build()

    private inline fun boldStrokedIcon(
        name: String,
        strokeWidth: Float = 2.6f,
        autoMirror: Boolean = false,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = StandardSize,
        defaultHeight = StandardSize,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply {
        path(
            stroke = Fill,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }.build()

    val Mic: ImageVector by lazy {
        filledIcon("Mic") {
            // Capsule
            moveTo(12f, 14.5f)
            curveTo(13.93f, 14.5f, 15.5f, 12.93f, 15.5f, 11f)
            verticalLineTo(5.5f)
            curveTo(15.5f, 3.57f, 13.93f, 2f, 12f, 2f)
            curveTo(10.07f, 2f, 8.5f, 3.57f, 8.5f, 5.5f)
            verticalLineTo(11f)
            curveTo(8.5f, 12.93f, 10.07f, 14.5f, 12f, 14.5f)
            close()
            // Stand arc
            moveTo(18.2f, 10.8f)
            curveTo(17.6f, 10.8f, 17.1f, 11.3f, 17.1f, 11.9f)
            curveTo(17.1f, 14.6f, 14.8f, 16.8f, 12f, 16.8f)
            curveTo(9.2f, 16.8f, 6.9f, 14.6f, 6.9f, 11.9f)
            curveTo(6.9f, 11.3f, 6.4f, 10.8f, 5.8f, 10.8f)
            curveTo(5.15f, 10.8f, 4.65f, 11.35f, 4.7f, 12f)
            curveTo(5.1f, 15.5f, 7.8f, 18.2f, 10.9f, 18.7f)
            verticalLineTo(20.9f)
            curveTo(10.9f, 21.5f, 11.4f, 22f, 12f, 22f)
            curveTo(12.6f, 22f, 13.1f, 21.5f, 13.1f, 20.9f)
            verticalLineTo(18.7f)
            curveTo(16.2f, 18.2f, 18.9f, 15.5f, 19.3f, 12f)
            curveTo(19.35f, 11.35f, 18.85f, 10.8f, 18.2f, 10.8f)
            close()
        }
    }

    val Lock: ImageVector by lazy {
        filledIcon("Lock", fillType = PathFillType.EvenOdd) {
            // Outer padlock body + shackle
            moveTo(18f, 8.5f)
            horizontalLineTo(17f)
            verticalLineTo(6.5f)
            curveTo(17f, 3.74f, 14.76f, 1.5f, 12f, 1.5f)
            curveTo(9.24f, 1.5f, 7f, 3.74f, 7f, 6.5f)
            verticalLineTo(8.5f)
            horizontalLineTo(6f)
            curveTo(4.62f, 8.5f, 3.5f, 9.62f, 3.5f, 11f)
            verticalLineTo(19.5f)
            curveTo(3.5f, 20.88f, 4.62f, 22f, 6f, 22f)
            horizontalLineTo(18f)
            curveTo(19.38f, 22f, 20.5f, 20.88f, 20.5f, 19.5f)
            verticalLineTo(11f)
            curveTo(20.5f, 9.62f, 19.38f, 8.5f, 18f, 8.5f)
            close()
            // Shackle cutout
            moveTo(9.3f, 6.5f)
            curveTo(9.3f, 5.01f, 10.51f, 3.8f, 12f, 3.8f)
            curveTo(13.49f, 3.8f, 14.7f, 5.01f, 14.7f, 6.5f)
            verticalLineTo(8.5f)
            horizontalLineTo(9.3f)
            verticalLineTo(6.5f)
            close()
            // Keyhole cutout
            moveTo(12f, 17.3f)
            curveTo(10.78f, 17.3f, 9.8f, 16.32f, 9.8f, 15.1f)
            curveTo(9.8f, 13.88f, 10.78f, 12.9f, 12f, 12.9f)
            curveTo(13.22f, 12.9f, 14.2f, 13.88f, 14.2f, 15.1f)
            curveTo(14.2f, 16.32f, 13.22f, 17.3f, 12f, 17.3f)
            close()
        }
    }

    val Tune: ImageVector by lazy {
        filledIcon("Tune") {
            // Top slider row
            moveTo(3f, 5.2f)
            horizontalLineTo(12.5f)
            verticalLineTo(7.6f)
            horizontalLineTo(3f)
            close()
            moveTo(14.5f, 3.2f)
            horizontalLineTo(17.1f)
            verticalLineTo(5.2f)
            horizontalLineTo(21f)
            verticalLineTo(7.6f)
            horizontalLineTo(17.1f)
            verticalLineTo(9.6f)
            horizontalLineTo(14.5f)
            close()
            // Middle slider row
            moveTo(3f, 10.8f)
            horizontalLineTo(6.9f)
            verticalLineTo(8.8f)
            horizontalLineTo(9.5f)
            verticalLineTo(15.2f)
            horizontalLineTo(6.9f)
            verticalLineTo(13.2f)
            horizontalLineTo(3f)
            close()
            moveTo(11.5f, 10.8f)
            horizontalLineTo(21f)
            verticalLineTo(13.2f)
            horizontalLineTo(11.5f)
            close()
            // Bottom slider row
            moveTo(3f, 16.4f)
            horizontalLineTo(11.5f)
            verticalLineTo(18.8f)
            horizontalLineTo(3f)
            close()
            moveTo(13.5f, 14.4f)
            horizontalLineTo(16.1f)
            verticalLineTo(16.4f)
            horizontalLineTo(21f)
            verticalLineTo(18.8f)
            horizontalLineTo(16.1f)
            verticalLineTo(20.8f)
            horizontalLineTo(13.5f)
            close()
        }
    }

    val GraphicEq: ImageVector by lazy {
        filledIcon("GraphicEq") {
            moveTo(3f, 9.5f)
            horizontalLineTo(5.4f)
            verticalLineTo(14.5f)
            horizontalLineTo(3f)
            close()
            moveTo(6.9f, 6f)
            horizontalLineTo(9.3f)
            verticalLineTo(18f)
            horizontalLineTo(6.9f)
            close()
            moveTo(10.8f, 2.8f)
            horizontalLineTo(13.2f)
            verticalLineTo(21.2f)
            horizontalLineTo(10.8f)
            close()
            moveTo(14.7f, 6f)
            horizontalLineTo(17.1f)
            verticalLineTo(18f)
            horizontalLineTo(14.7f)
            close()
            moveTo(18.6f, 9.5f)
            horizontalLineTo(21f)
            verticalLineTo(14.5f)
            horizontalLineTo(18.6f)
            close()
        }
    }

    val MusicNote: ImageVector by lazy {
        filledIcon("MusicNote") {
            moveTo(12f, 3f)
            verticalLineTo(13.3f)
            curveTo(11.3f, 12.9f, 10.5f, 12.65f, 9.6f, 12.65f)
            curveTo(7.17f, 12.65f, 5.2f, 14.62f, 5.2f, 17.05f)
            curveTo(5.2f, 19.48f, 7.17f, 21.45f, 9.6f, 21.45f)
            curveTo(12.03f, 21.45f, 14.2f, 19.48f, 14.2f, 17.05f)
            verticalLineTo(7.4f)
            horizontalLineTo(18.8f)
            verticalLineTo(3f)
            horizontalLineTo(12f)
            close()
        }
    }

    val RecordDot: ImageVector by lazy {
        filledIcon("RecordDot") {
            moveTo(12f, 4f)
            curveTo(7.58f, 4f, 4f, 7.58f, 4f, 12f)
            curveTo(4f, 16.42f, 7.58f, 20f, 12f, 20f)
            curveTo(16.42f, 20f, 20f, 16.42f, 20f, 12f)
            curveTo(20f, 7.58f, 16.42f, 4f, 12f, 4f)
            close()
        }
    }

    /**
     * Pure circular SVG record shutter icon (idle / ready to record):
     * Crisp circular outer ring + clean white annular gap + bold solid red center circle.
     */
    val RecordShutter: ImageVector by lazy {
        ImageVector.Builder(
            name = "RecordShutter",
            defaultWidth = HeroSize,
            defaultHeight = HeroSize,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Opaque white circular interior so background chart lines never bleed through the gap
            path(fill = SolidColor(Color(0xFFFFFFFF))) {
                moveTo(12f, 1.2f)
                curveTo(6.04f, 1.2f, 1.2f, 6.04f, 1.2f, 12f)
                curveTo(1.2f, 17.96f, 6.04f, 22.8f, 12f, 22.8f)
                curveTo(17.96f, 22.8f, 22.8f, 17.96f, 22.8f, 12f)
                curveTo(22.8f, 6.04f, 17.96f, 1.2f, 12f, 1.2f)
                close()
            }
            // Crisp circular outer ring
            path(
                stroke = SolidColor(Color(0xFF181B20)),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 1.2f)
                curveTo(6.04f, 1.2f, 1.2f, 6.04f, 1.2f, 12f)
                curveTo(1.2f, 17.96f, 6.04f, 22.8f, 12f, 22.8f)
                curveTo(17.96f, 22.8f, 22.8f, 17.96f, 22.8f, 12f)
                curveTo(22.8f, 6.04f, 17.96f, 1.2f, 12f, 1.2f)
                close()
            }
            // Bold solid red center record circle
            path(fill = SolidColor(Color(0xFFD32F2F))) {
                moveTo(12f, 4.5f)
                curveTo(7.86f, 4.5f, 4.5f, 7.86f, 4.5f, 12f)
                curveTo(4.5f, 16.14f, 7.86f, 19.5f, 12f, 19.5f)
                curveTo(16.14f, 19.5f, 19.5f, 16.14f, 19.5f, 12f)
                curveTo(19.5f, 7.86f, 16.14f, 4.5f, 12f, 4.5f)
                close()
            }
        }.build()
    }

    /**
     * Pure circular SVG record shutter icon (actively recording -> tap to stop):
     * Crisp circular red outer ring + clean white interior + bold red rounded stop square.
     */
    val RecordStopShutter: ImageVector by lazy {
        ImageVector.Builder(
            name = "RecordStopShutter",
            defaultWidth = HeroSize,
            defaultHeight = HeroSize,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Opaque white circular interior
            path(fill = SolidColor(Color(0xFFFFFFFF))) {
                moveTo(12f, 1.2f)
                curveTo(6.04f, 1.2f, 1.2f, 6.04f, 1.2f, 12f)
                curveTo(1.2f, 17.96f, 6.04f, 22.8f, 12f, 22.8f)
                curveTo(17.96f, 22.8f, 22.8f, 17.96f, 22.8f, 12f)
                curveTo(22.8f, 6.04f, 17.96f, 1.2f, 12f, 1.2f)
                close()
            }
            // Crisp circular red outer ring
            path(
                stroke = SolidColor(Color(0xFFD32F2F)),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 1.2f)
                curveTo(6.04f, 1.2f, 1.2f, 6.04f, 1.2f, 12f)
                curveTo(1.2f, 17.96f, 6.04f, 22.8f, 12f, 22.8f)
                curveTo(17.96f, 22.8f, 22.8f, 17.96f, 22.8f, 12f)
                curveTo(22.8f, 6.04f, 17.96f, 1.2f, 12f, 1.2f)
                close()
            }
            // Inner rounded-corner stop square
            path(fill = SolidColor(Color(0xFFD32F2F))) {
                moveTo(9.1f, 7.5f)
                horizontalLineTo(14.9f)
                curveTo(15.78f, 7.5f, 16.5f, 8.22f, 16.5f, 9.1f)
                verticalLineTo(14.9f)
                curveTo(16.5f, 15.78f, 15.78f, 16.5f, 14.9f, 16.5f)
                horizontalLineTo(9.1f)
                curveTo(8.22f, 16.5f, 7.5f, 15.78f, 7.5f, 14.9f)
                verticalLineTo(9.1f)
                curveTo(7.5f, 8.22f, 8.22f, 7.5f, 9.1f, 7.5f)
                close()
            }
        }.build()
    }

    val Stop: ImageVector by lazy {
        filledIcon("Stop") {
            // Rounded-corner solid square matching unified rounded geometry
            moveTo(6.8f, 4.5f)
            horizontalLineTo(17.2f)
            curveTo(18.47f, 4.5f, 19.5f, 5.53f, 19.5f, 6.8f)
            verticalLineTo(17.2f)
            curveTo(19.5f, 18.47f, 18.47f, 19.5f, 17.2f, 19.5f)
            horizontalLineTo(6.8f)
            curveTo(5.53f, 19.5f, 4.5f, 18.47f, 4.5f, 17.2f)
            verticalLineTo(6.8f)
            curveTo(4.5f, 5.53f, 5.53f, 4.5f, 6.8f, 4.5f)
            close()
        }
    }

    val PlayArrow: ImageVector by lazy {
        filledIcon("PlayArrow") {
            moveTo(6.5f, 4.2f)
            verticalLineTo(19.8f)
            lineTo(19.5f, 12f)
            close()
        }
    }

    val Pause: ImageVector by lazy {
        filledIcon("Pause") {
            // Two bold rounded vertical bars
            moveTo(6.2f, 4f)
            horizontalLineTo(8.8f)
            curveTo(9.57f, 4f, 10.2f, 4.63f, 10.2f, 5.4f)
            verticalLineTo(18.6f)
            curveTo(10.2f, 19.37f, 9.57f, 20f, 8.8f, 20f)
            horizontalLineTo(6.2f)
            curveTo(5.43f, 20f, 4.8f, 19.37f, 4.8f, 18.6f)
            verticalLineTo(5.4f)
            curveTo(4.8f, 4.63f, 5.43f, 4f, 6.2f, 4f)
            close()
            moveTo(15.2f, 4f)
            horizontalLineTo(17.8f)
            curveTo(18.57f, 4f, 19.2f, 4.63f, 19.2f, 5.4f)
            verticalLineTo(18.6f)
            curveTo(19.2f, 19.37f, 18.57f, 20f, 17.8f, 20f)
            horizontalLineTo(15.2f)
            curveTo(14.43f, 20f, 13.8f, 19.37f, 13.8f, 18.6f)
            verticalLineTo(5.4f)
            curveTo(13.8f, 4.63f, 14.43f, 4f, 15.2f, 4f)
            close()
        }
    }

    val ClearTrail: ImageVector by lazy {
        boldStrokedIcon("ClearTrail", strokeWidth = 2.6f) {
            moveTo(3.5f, 6.5f)
            horizontalLineTo(16f)
            moveTo(3.5f, 12f)
            horizontalLineTo(12.5f)
            moveTo(3.5f, 17.5f)
            horizontalLineTo(10f)
            moveTo(14.5f, 14.5f)
            lineTo(20.5f, 20.5f)
            moveTo(20.5f, 14.5f)
            lineTo(14.5f, 20.5f)
        }
    }

    val TargetFocus: ImageVector by lazy {
        filledIcon("TargetFocus", fillType = PathFillType.EvenOdd) {
            // Outer ring
            moveTo(12f, 3.2f)
            curveTo(7.14f, 3.2f, 3.2f, 7.14f, 3.2f, 12f)
            curveTo(3.2f, 16.86f, 7.14f, 20.8f, 12f, 20.8f)
            curveTo(16.86f, 20.8f, 20.8f, 16.86f, 20.8f, 12f)
            curveTo(20.8f, 7.14f, 16.86f, 3.2f, 12f, 3.2f)
            close()
            moveTo(12f, 6f)
            curveTo(15.31f, 6f, 18f, 8.69f, 18f, 12f)
            curveTo(18f, 15.31f, 15.31f, 18f, 12f, 18f)
            curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
            curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f)
            close()
            // Solid center bullseye
            moveTo(12f, 8.8f)
            curveTo(10.23f, 8.8f, 8.8f, 10.23f, 8.8f, 12f)
            curveTo(8.8f, 13.77f, 10.23f, 15.2f, 12f, 15.2f)
            curveTo(13.77f, 15.2f, 15.2f, 13.77f, 15.2f, 12f)
            curveTo(15.2f, 10.23f, 13.77f, 8.8f, 12f, 8.8f)
            close()
        }
    }

    val VolumeUp: ImageVector by lazy {
        ImageVector.Builder(
            name = "VolumeUp",
            defaultWidth = StandardSize,
            defaultHeight = StandardSize,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = Fill) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7.2f)
                lineTo(13f, 20f)
                verticalLineTo(4f)
                lineTo(7.2f, 9f)
                horizontalLineTo(3f)
                close()
            }
            path(
                stroke = Fill,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(16.2f, 8.6f)
                curveTo(17.7f, 10.1f, 17.7f, 13.9f, 16.2f, 15.4f)
                moveTo(18.9f, 5.8f)
                curveTo(21.6f, 8.5f, 21.6f, 15.5f, 18.9f, 18.2f)
            }
        }.build()
    }

    val ArrowBack: ImageVector by lazy {
        boldStrokedIcon("ArrowBack", strokeWidth = 2.6f, autoMirror = true) {
            moveTo(19.5f, 12f)
            horizontalLineTo(4.5f)
            moveTo(11.5f, 19f)
            lineTo(4.5f, 12f)
            lineTo(11.5f, 5f)
        }
    }

    val Edit: ImageVector by lazy {
        filledIcon("Edit") {
            moveTo(3.5f, 16.8f)
            verticalLineTo(20.5f)
            horizontalLineTo(7.2f)
            lineTo(18.1f, 9.6f)
            lineTo(14.4f, 5.9f)
            lineTo(3.5f, 16.8f)
            close()
            moveTo(20.2f, 7.5f)
            curveTo(20.6f, 7.1f, 20.6f, 6.45f, 20.2f, 6.05f)
            lineTo(17.95f, 3.8f)
            curveTo(17.55f, 3.4f, 16.9f, 3.4f, 16.5f, 3.8f)
            lineTo(14.9f, 5.4f)
            lineTo(18.6f, 9.1f)
            lineTo(20.2f, 7.5f)
            close()
        }
    }

    val DeleteOutline: ImageVector by lazy {
        filledIcon("DeleteOutline") {
            moveTo(5.8f, 19f)
            curveTo(5.8f, 20.2f, 6.8f, 21.2f, 8f, 21.2f)
            horizontalLineTo(16f)
            curveTo(17.2f, 21.2f, 18.2f, 20.2f, 18.2f, 19f)
            verticalLineTo(7.4f)
            horizontalLineTo(5.8f)
            verticalLineTo(19f)
            close()
            moveTo(19.2f, 4.4f)
            horizontalLineTo(15.6f)
            lineTo(14.5f, 3.2f)
            horizontalLineTo(9.5f)
            lineTo(8.4f, 4.4f)
            horizontalLineTo(4.8f)
            verticalLineTo(6.6f)
            horizontalLineTo(19.2f)
            verticalLineTo(4.4f)
            close()
        }
    }

    val Rewind5: ImageVector by lazy {
        boldStrokedIcon("Rewind5", strokeWidth = 2.6f) {
            moveTo(12f, 5f)
            curveTo(16.14f, 5f, 19.5f, 8.36f, 19.5f, 12.5f)
            curveTo(19.5f, 16.64f, 16.14f, 20f, 12f, 20f)
            curveTo(7.86f, 20f, 4.5f, 16.64f, 4.5f, 12.5f)
            moveTo(12f, 5f)
            lineTo(8.8f, 2.4f)
            moveTo(12f, 5f)
            lineTo(8.8f, 7.6f)
        }
    }

    val Add: ImageVector by lazy {
        boldStrokedIcon("Add", strokeWidth = 2.8f) {
            moveTo(12f, 4.5f)
            verticalLineTo(19.5f)
            moveTo(4.5f, 12f)
            horizontalLineTo(19.5f)
        }
    }

    val CheckCircle: ImageVector by lazy {
        filledIcon("CheckCircle", fillType = PathFillType.EvenOdd) {
            moveTo(12f, 2.5f)
            curveTo(6.75f, 2.5f, 2.5f, 6.75f, 2.5f, 12f)
            curveTo(2.5f, 17.25f, 6.75f, 21.5f, 12f, 21.5f)
            curveTo(17.25f, 21.5f, 21.5f, 17.25f, 21.5f, 12f)
            curveTo(21.5f, 6.75f, 17.25f, 2.5f, 12f, 2.5f)
            close()
            moveTo(10.2f, 16.8f)
            lineTo(5.6f, 12.2f)
            lineTo(7.1f, 10.7f)
            lineTo(10.2f, 13.8f)
            lineTo(16.9f, 7.1f)
            lineTo(18.4f, 8.6f)
            lineTo(10.2f, 16.8f)
            close()
        }
    }

    val RadioUnchecked: ImageVector by lazy {
        filledIcon("RadioUnchecked", fillType = PathFillType.EvenOdd) {
            moveTo(12f, 2.8f)
            curveTo(6.92f, 2.8f, 2.8f, 6.92f, 2.8f, 12f)
            curveTo(2.8f, 17.08f, 6.92f, 21.2f, 12f, 21.2f)
            curveTo(17.08f, 21.2f, 21.2f, 17.08f, 21.2f, 12f)
            curveTo(21.2f, 6.92f, 17.08f, 2.8f, 12f, 2.8f)
            close()
            moveTo(12f, 5.4f)
            curveTo(15.65f, 5.4f, 18.6f, 8.35f, 18.6f, 12f)
            curveTo(18.6f, 15.65f, 15.65f, 18.6f, 12f, 18.6f)
            curveTo(8.35f, 18.6f, 5.4f, 15.65f, 5.4f, 12f)
            curveTo(5.4f, 8.35f, 8.35f, 5.4f, 12f, 5.4f)
            close()
        }
    }

    val Radar: ImageVector by lazy {
        filledIcon("Radar", fillType = PathFillType.EvenOdd) {
            // Bold concentric resonance target rings + solid center dot (matches GraphicEq/MusicNote weight)
            moveTo(12f, 2.6f)
            curveTo(6.81f, 2.6f, 2.6f, 6.81f, 2.6f, 12f)
            curveTo(2.6f, 17.19f, 6.81f, 21.4f, 12f, 21.4f)
            curveTo(17.19f, 21.4f, 21.4f, 17.19f, 21.4f, 12f)
            curveTo(21.4f, 6.81f, 17.19f, 2.6f, 12f, 2.6f)
            close()
            moveTo(12f, 5.4f)
            curveTo(15.65f, 5.4f, 18.6f, 8.35f, 18.6f, 12f)
            curveTo(18.6f, 15.65f, 15.65f, 18.6f, 12f, 18.6f)
            curveTo(8.35f, 18.6f, 5.4f, 15.65f, 5.4f, 12f)
            curveTo(5.4f, 8.35f, 8.35f, 5.4f, 12f, 5.4f)
            close()
            moveTo(12f, 8.4f)
            curveTo(10.01f, 8.4f, 8.4f, 10.01f, 8.4f, 12f)
            curveTo(8.4f, 13.99f, 10.01f, 15.6f, 12f, 15.6f)
            curveTo(13.99f, 15.6f, 15.6f, 13.99f, 15.6f, 12f)
            curveTo(15.6f, 10.01f, 13.99f, 8.4f, 12f, 8.4f)
            close()
        }
    }

    val ClipsLibrary: ImageVector by lazy {
        filledIcon("ClipsLibrary", fillType = PathFillType.EvenOdd) {
            // Solid rounded media frame with punched play triangle (matches GraphicEq/Radar/MusicNote filled style)
            moveTo(5.4f, 4.5f)
            horizontalLineTo(18.6f)
            curveTo(20.15f, 4.5f, 21.4f, 5.75f, 21.4f, 7.3f)
            verticalLineTo(16.7f)
            curveTo(21.4f, 18.25f, 20.15f, 19.5f, 18.6f, 19.5f)
            horizontalLineTo(5.4f)
            curveTo(3.85f, 19.5f, 2.6f, 18.25f, 2.6f, 16.7f)
            verticalLineTo(7.3f)
            curveTo(2.6f, 5.75f, 3.85f, 4.5f, 5.4f, 4.5f)
            close()
            // Punched play triangle cutout
            moveTo(9.6f, 8.4f)
            verticalLineTo(15.6f)
            lineTo(16f, 12f)
            close()
        }
    }

    val Settings: ImageVector by lazy {
        filledIcon("Settings", fillType = PathFillType.EvenOdd) {
            // Standard Material cogwheel gear with center hole
            moveTo(19.14f, 12.94f)
            curveToRelative(0.04f, -0.3f, 0.06f, -0.61f, 0.06f, -0.94f)
            curveToRelative(0f, -0.32f, -0.02f, -0.64f, -0.07f, -0.94f)
            lineToRelative(2.03f, -1.58f)
            curveToRelative(0.18f, -0.14f, 0.23f, -0.41f, 0.12f, -0.61f)
            lineToRelative(-1.92f, -3.32f)
            curveToRelative(-0.12f, -0.22f, -0.37f, -0.29f, -0.59f, -0.22f)
            lineToRelative(-2.39f, 0.96f)
            curveToRelative(-0.5f, -0.38f, -1.03f, -0.7f, -1.62f, -0.94f)
            lineTo(14.4f, 2.81f)
            curveToRelative(-0.04f, -0.24f, -0.24f, -0.41f, -0.48f, -0.41f)
            horizontalLineToRelative(-3.84f)
            curveToRelative(-0.24f, 0f, -0.43f, 0.17f, -0.47f, 0.41f)
            lineTo(9.25f, 5.35f)
            curveToRelative(-0.59f, 0.24f, -1.13f, 0.57f, -1.62f, 0.94f)
            lineTo(5.24f, 5.33f)
            curveToRelative(-0.22f, -0.08f, -0.47f, 0f, -0.59f, 0.22f)
            lineTo(2.74f, 8.87f)
            curveToRelative(-0.12f, 0.21f, -0.08f, 0.47f, 0.12f, 0.61f)
            lineToRelative(2.03f, 1.58f)
            curveToRelative(-0.05f, 0.3f, -0.09f, 0.63f, -0.09f, 0.94f)
            reflectiveCurveToRelative(0.02f, 0.64f, 0.07f, 0.94f)
            lineToRelative(-2.03f, 1.58f)
            curveToRelative(-0.18f, 0.14f, -0.23f, 0.41f, -0.12f, 0.61f)
            lineToRelative(1.92f, 3.32f)
            curveToRelative(0.12f, 0.22f, 0.37f, 0.29f, 0.59f, 0.22f)
            lineToRelative(2.39f, -0.96f)
            curveToRelative(0.5f, 0.38f, 1.03f, 0.7f, 1.62f, 0.94f)
            lineToRelative(0.36f, 2.54f)
            curveToRelative(0.05f, 0.24f, 0.24f, 0.41f, 0.48f, 0.41f)
            horizontalLineToRelative(3.84f)
            curveToRelative(0.24f, 0f, 0.44f, -0.17f, 0.47f, -0.41f)
            lineToRelative(0.36f, -2.54f)
            curveToRelative(0.59f, -0.24f, 1.13f, -0.56f, 1.62f, -0.94f)
            lineToRelative(2.39f, 0.96f)
            curveToRelative(0.22f, 0.08f, 0.47f, 0f, 0.59f, -0.22f)
            lineToRelative(1.92f, -3.32f)
            curveToRelative(0.12f, -0.22f, 0.07f, -0.47f, -0.12f, -0.61f)
            lineTo(19.14f, 12.94f)
            close()
            // Center hole
            moveTo(12f, 15.6f)
            curveToRelative(-1.98f, 0f, -3.6f, -1.62f, -3.6f, -3.6f)
            reflectiveCurveToRelative(1.62f, -3.6f, 3.6f, -3.6f)
            reflectiveCurveToRelative(3.6f, 1.62f, 3.6f, 3.6f)
            reflectiveCurveTo(13.98f, 15.6f, 12f, 15.6f)
            close()
        }
    }
}
