package com.medalarm.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.medalarm.app.ui.theme.AuraGradientEndDark
import com.medalarm.app.ui.theme.AuraGradientEndLight
import com.medalarm.app.ui.theme.AuraGradientStartDark
import com.medalarm.app.ui.theme.AuraGradientStartLight

/**
 * Soft Aura teal-to-sky gradient brush used for the curved Home hero header.
 * Automatically adapts to light and dark surfaces.
 */
@Composable
fun auraHeroBrush(): Brush {
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colors = if (isDarkSurface) {
        listOf(AuraGradientStartDark, AuraGradientEndDark)
    } else {
        listOf(AuraGradientStartLight, AuraGradientEndLight)
    }
    return Brush.linearGradient(colors = colors)
}

/**
 * Smooth animated circular progress ring used in the Home Aura hero and History summary.
 */
@Composable
fun ProgressRing(
    progress: Float,
    size: Dp = 56.dp,
    strokeWidth: Dp = 5.dp,
    activeColor: Color = Color.White,
    trackColor: Color = Color.White.copy(alpha = 0.24f),
    modifier: Modifier = Modifier,
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 380),
        label = "progressRing"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            if (animated > 0f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animated * 360f,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        centerContent()
    }
}
