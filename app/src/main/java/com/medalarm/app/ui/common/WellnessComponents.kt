package com.medalarm.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.medalarm.app.R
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
 * Standard Soft Aura Wellness elevated surface card (`22.dp` radius + hairline border)
 * shared across forms, settings, backup, stock, and status screens for visual cohesion.
 */
@Composable
fun AuraCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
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

/**
 * Interactive daily goal bar with instant -1 / +1 quick-log controls for wellness routines
 * (e.g. "5 / 8 glasses" of water). Smoothly animates fill and highlights when reached.
 */
@Composable
fun RoutineGoalCounterRow(
    currentCount: Int,
    targetCount: Int,
    unit: String?,
    canDecrement: Boolean,
    accent: Color,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetCount.coerceAtLeast(1)
    val reached = currentCount >= safeTarget
    val barColor = if (reached) MaterialTheme.colorScheme.primary else accent
    val animatedRatio by animateFloatAsState(
        targetValue = (currentCount.toFloat() / safeTarget).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "routineGoalBar"
    )

    val countLabel = if (!unit.isNullOrBlank()) {
        stringResource(R.string.routine_goal_progress, currentCount, safeTarget, unit)
    } else {
        stringResource(R.string.routine_goal_progress_no_unit, currentCount, safeTarget)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (reached) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = if (reached) "$countLabel · ${stringResource(R.string.routine_goal_reached)}" else countLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (reached) barColor else MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (canDecrement) {
                    Surface(
                        onClick = onDecrement,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Remove,
                                contentDescription = stringResource(R.string.routine_goal_minus_one_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Surface(
                    onClick = onIncrement,
                    shape = RoundedCornerShape(50),
                    color = barColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.routine_goal_plus_one_desc),
                            tint = barColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "1",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = barColor
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(barColor.copy(alpha = 0.14f))
        ) {
            if (animatedRatio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(barColor)
                )
            }
        }
    }
}
