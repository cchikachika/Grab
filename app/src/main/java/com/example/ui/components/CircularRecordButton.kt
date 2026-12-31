package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Pure circular SVG record button with zero text and a strictly circular outer silhouette.
 * Idle: circular outer ring + solid red center circle.
 * Recording: circular red outer ring + rounded red stop square.
 */
@Composable
fun CircularRecordButton(
    isRecording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 68.dp
) {
    val safeDiameter = if (diameter < 48.dp) 48.dp else diameter
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 2.dp,
        modifier = modifier.size(safeDiameter)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isRecording) {
                    ResonaIcons.RecordStopShutter
                } else {
                    ResonaIcons.RecordShutter
                },
                contentDescription = stringResource(R.string.cd_toggle_record),
                tint = Color.Unspecified,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
