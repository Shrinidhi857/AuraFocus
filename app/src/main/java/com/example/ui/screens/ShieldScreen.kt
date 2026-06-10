package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FlowEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel
import com.example.ui.viewmodel.BreathingPhase
import com.example.utils.formatMinutes
import kotlinx.coroutines.delay

@Composable
fun ShieldScreen(
    state: AuraUiState,
    viewModel: AuraViewModel,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {}
) {
    val blockedApps = state.monitoredFlows.filter { it.isBlocked && it.isActive }

    // Dismiss delay: prevent impulsive override — "Extend" button unlocks after 5 seconds
    var extendUnlocked by remember { mutableStateOf(false) }
    LaunchedEffect(blockedApps) {
        extendUnlocked = false
        delay(5000L)
        extendUnlocked = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // Pulsing radial glow background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.error.copy(alpha = 0.18f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Header ──
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(top = 56.dp)
            ) {
                // Status badge
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f))
                        .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "SHIELD INTERVENTION ACTIVE",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = "Time to Breathe",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "You've reached your cognitive limit for ${
                        blockedApps.take(2).joinToString(" & ") { it.appName }
                    }. Take a moment to reset.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // ── Breathing Engine ──
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                BreathingEngineCanvas(
                    phase = state.currentBreathingPhase,
                    progress = state.breathingPhaseProgress
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = when (state.currentBreathingPhase) {
                            BreathingPhase.INHALE -> "Breathe In"
                            BreathingPhase.HOLD -> "Hold"
                            BreathingPhase.EXHALE -> "Breathe Out"
                        },
                        color = ProductivityCategoryColor(state.currentBreathingPhase),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.currentBreathingPhase.label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    // Breathing timer indicator
                    Spacer(modifier = Modifier.height(12.dp))
                    val phaseSeconds = when (state.currentBreathingPhase) {
                        BreathingPhase.INHALE -> 4
                        BreathingPhase.HOLD -> 7
                        BreathingPhase.EXHALE -> 8
                    }
                    val elapsed = (state.breathingPhaseProgress * phaseSeconds).toInt()
                    Text(
                        text = "${phaseSeconds - elapsed}s",
                        color = ProductivityCategoryColor(state.currentBreathingPhase).copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // ── Bottom CTA ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Blocked apps row with real icons
                if (blockedApps.isNotEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "DAILY LIMIT REACHED",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            letterSpacing = 1.sp
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            items(blockedApps) { app ->
                                ShieldBlockedAppChip(
                                    app = app,
                                    extendUnlocked = extendUnlocked,
                                    onExtend = { viewModel.extendMonitoredAppLimit(app) }
                                )
                            }
                        }

                        // Show countdown if extend is still locked
                        AnimatedVisibility(visible = !extendUnlocked) {
                            Text(
                                "Extend option unlocks in 5s — take a breath first",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Primary return button
                Button(
                    onClick = onNavigateBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = CircleShape
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Return to Productivity Flow", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    }
}

// ─── Blocked App Chip with real icon ─────────────────────────────────────────
@Composable
fun ShieldBlockedAppChip(
    app: FlowEntity,
    extendUnlocked: Boolean,
    onExtend: () -> Unit
) {
    val appIcon = rememberAppIcon(app.packageName)

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .then(
                if (extendUnlocked) Modifier.clickable(onClick = onExtend) else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // App icon or initials
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (appIcon != null) {
                    androidx.compose.foundation.Image(
                        bitmap = appIcon,
                        contentDescription = app.appName,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        app.appName.take(1),
                        color = MaterialTheme.colorScheme.tertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column {
                Text(
                    "${app.appName}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${formatMinutes(app.usedMinutesToday)} / ${formatMinutes(app.limitMinutes)}",
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (extendUnlocked) {
                Text(
                    "+5m",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

// ─── Breathing Engine Canvas ──────────────────────────────────────────────────
@Composable
fun BreathingEngineCanvas(phase: BreathingPhase, progress: Float) {
    val transition = rememberInfiniteTransition(label = "breath_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val baseScale = when (phase) {
        BreathingPhase.INHALE -> 0.65f + (0.35f * progress)
        BreathingPhase.HOLD -> 1.0f
        BreathingPhase.EXHALE -> 1.0f - (0.35f * progress)
    }

    val glowColor = ProductivityCategoryColor(phase)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val maxRadius = (size.minDimension / 2f) - 10.dp.toPx()

        // Ambient atmosphere glow
        drawCircle(
            color = glowColor.copy(alpha = 0.04f * baseScale),
            radius = maxRadius * 1.4f,
            center = Offset(centerX, centerY)
        )

        // Concentric breathing rings
        for (i in 1..4) {
            val ringRadius = maxRadius * baseScale * (1f - (i - 1) * 0.1f)
            if (ringRadius > 0f) {
                drawCircle(
                    color = glowColor.copy(alpha = (0.25f / i) * baseScale),
                    radius = ringRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = (2.5.dp.toPx() / i))
                )
            }
        }

        // Outer pulsing ring
        drawCircle(
            color = glowColor.copy(alpha = pulseAlpha),
            radius = maxRadius * baseScale,
            center = Offset(centerX, centerY),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Inner solid core
        drawCircle(
            color = glowColor.copy(alpha = 0.06f * baseScale),
            radius = maxRadius * baseScale * 0.5f,
            center = Offset(centerX, centerY)
        )
    }
}

fun ProductivityCategoryColor(phase: BreathingPhase): Color {
    return when (phase) {
        BreathingPhase.INHALE -> ProductivityEmerald
        BreathingPhase.HOLD -> DynamicAmber
        BreathingPhase.EXHALE -> Color(0xFF6FFBCE)
    }
}
