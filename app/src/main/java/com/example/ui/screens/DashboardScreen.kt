package com.example.ui.screens

import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.drawable.toBitmap
import com.example.data.local.FlowEntity
import com.example.system.RealAppUsage
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel
import com.example.utils.formatMinutes

// ─── Helper: Load real app icon as ImageBitmap ───────────────────────────────
@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) {
        try {
            val pm = context.packageManager
            val drawable: Drawable = pm.getApplicationIcon(packageName)
            drawable.toBitmap().asImageBitmap()
        } catch (e: PackageManager.NameNotFoundException) {
            null
        } catch (e: Exception) {
            null
        }
    }
}

// ─── Dashboard Screen ─────────────────────────────────────────────────────────
@Composable
fun DashboardScreen(
    state: AuraUiState,
    viewModel: AuraViewModel,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFlowForDetail by remember { mutableStateOf<FlowEntity?>(null) }
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        // Permission Banner: Usage Stats
        if (!state.hasUsagePermission) {
            item {
                PermissionBanner(
                    icon = Icons.Default.Warning,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    title = "Usage Access Required",
                    description = "Grant Usage Stats permission so AuraFocus can track your real screen time data.",
                    buttonText = "Grant Access",
                    buttonColor = MaterialTheme.colorScheme.secondary,
                    onClick = { viewModel.getPermissionIntent(context) }
                )
            }
        }

        // Permission Banner: Accessibility Service
        if (!state.hasAccessibilityPermission) {
            item {
                PermissionBanner(
                    icon = Icons.Default.Lock,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    title = "Accessibility Service Off",
                    description = "Enable the AuraFocus Accessibility Service to allow automatic app blocking when limits are hit.",
                    buttonText = "Enable Shield",
                    buttonColor = MaterialTheme.colorScheme.tertiary,
                    onClick = { viewModel.getAccessibilitySettingsIntent(context) }
                )
            }
        }

        // Pulse of the Day tile
        item {
            PulseOfTheDayTile(
                hours = state.totalUsageHours,
                minutes = state.totalUsageMinutes,
                realAppUsage = state.realAppUsage,
                hasPermission = state.hasUsagePermission
            )
        }

        // Risk Index + Deep Focus row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Risk Index donut
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            0.5.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            RoundedCornerShape(16.dp)
                        )
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        val riskDonutColor = MaterialTheme.colorScheme.tertiary
                        val riskDonutBgColor = MaterialTheme.colorScheme.onSurface

                        Text(
                            text = "RISK INDEX",
                            style = MaterialTheme.typography.labelLarge,
                            color = riskDonutColor,
                            modifier = Modifier.align(Alignment.Start)
                        )

                        Box(
                            modifier = Modifier.size(85.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = riskDonutBgColor.copy(alpha = 0.05f),
                                    radius = size.minDimension / 2 - 4.dp.toPx(),
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                )
                                val sweepAngle = (state.riskIndex.toFloat() / 100f) * 360f
                                drawArc(
                                    color = riskDonutColor,
                                    startAngle = -90f,
                                    sweepAngle = sweepAngle,
                                    useCenter = false,
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${state.riskIndex}%",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = riskDonutColor
                            )
                        }

                        Text(
                            text = if (state.riskIndex > 65) "Elevated friction" else "Optimal status",
                            style = MaterialTheme.typography.bodySmall,
                            color = riskDonutColor.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Deep Focus Toggle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            0.5.dp,
                            if (state.isDeepFocusActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            RoundedCornerShape(16.dp)
                        )
                        .background(
                            if (state.isDeepFocusActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.03f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
                        )
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Focus",
                                tint = if (state.isDeepFocusActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Switch(
                                checked = state.isDeepFocusActive,
                                onCheckedChange = { viewModel.toggleDeepFocus() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.background,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }

                        Column {
                            Text(
                                text = "Deep Focus",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (state.isDeepFocusActive) {
                                    if (state.deepFocusRemainingMinutes > 0)
                                        "Active • ${formatMinutes(state.deepFocusRemainingMinutes)} left"
                                    else "Active"
                                } else "Tap to activate",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.isDeepFocusActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Active Flows bento tile
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACTIVE FLOWS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${state.monitoredFlows.count { it.isBlocked }} blocked",
                            fontSize = 10.sp,
                            color = if (state.monitoredFlows.any { it.isBlocked })
                                MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(state.monitoredFlows) { flow ->
                            FlowAppItem(
                                flow = flow,
                                onClick = { selectedFlowForDetail = flow }
                            )
                        }

                        item {
                            AddFlowButton(onClick = { showAddDialog = true })
                        }
                    }
                }
            }
        }

        // Today's top apps from system usage
        if (state.realAppUsage.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "TODAY'S TOP APPS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        state.realAppUsage.take(5).forEach { usage ->
                            val maxMinutes = state.realAppUsage.firstOrNull()?.usageMinutes?.coerceAtLeast(1) ?: 1
                            val progress = (usage.usageMinutes.toFloat() / maxMinutes).coerceIn(0f, 1f)
                            TopAppUsageRow(usage = usage, progress = progress)
                        }
                    }
                }
            }
        }
    }

    // Add Flow Dialog
    if (showAddDialog) {
        AddFlowDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { pkg, name, lim ->
                viewModel.addNewFlow(pkg, name, lim)
                showAddDialog = false
            }
        )
    }

    // Flow Detail Dialog
    selectedFlowForDetail?.let { flow ->
        FlowDetailDialog(
            flow = flow,
            onDismiss = { selectedFlowForDetail = null },
            onDelete = {
                viewModel.removeFlow(flow)
                selectedFlowForDetail = null
            },
            onExtend = {
                viewModel.extendMonitoredAppLimit(flow)
                selectedFlowForDetail = null
            }
        )
    }
}

// ─── Permission Banner ────────────────────────────────────────────────────────
@Composable
fun PermissionBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    buttonText: String,
    buttonColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(iconTint.copy(alpha = 0.06f))
            .border(1.dp, iconTint.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = iconTint, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = CircleShape
            ) {
                Text(buttonText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── Pulse of the Day ─────────────────────────────────────────────────────────
@Composable
fun PulseOfTheDayTile(
    hours: Int,
    minutes: Int,
    realAppUsage: List<RealAppUsage>,
    hasPermission: Boolean
) {
    // Build hourly bar heights from usage data bucketed into 6 time slots
    // If no data, use gentle static placeholder values
    val barHeights = if (realAppUsage.isNotEmpty()) {
        val total = realAppUsage.sumOf { it.usageMinutes }.coerceAtLeast(1)
        val topApps = realAppUsage.take(6)
        val max = topApps.maxOf { it.usageMinutes }.coerceAtLeast(1)
        topApps.map { (it.usageMinutes.toFloat() / max).coerceIn(0.08f, 1.0f) }
            .let { list -> if (list.size < 6) list + List(6 - list.size) { 0.08f } else list }
    } else {
        listOf(0.3f, 0.5f, 0.9f, 0.4f, 0.2f, 0.6f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), MaterialTheme.colorScheme.surface.copy(alpha = 0.2f))
                )
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PULSE OF THE DAY",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "$hours",
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.ExtraLight,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "h ",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp, end = 8.dp)
                        )
                        Text(
                            text = String.format("%02d", minutes),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.ExtraLight,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "m",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }

                if (hasPermission) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Live",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Bar chart visualization
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val labels = if (realAppUsage.isNotEmpty()) {
                    realAppUsage.take(6).map { it.appName.take(4) }
                } else {
                    listOf("9A", "11A", "1P", "3P", "5P", "Now")
                }

                barHeights.forEachIndexed { i, height ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(height)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (height > 0.7f) {
                                            listOf(DynamicAmber, MaterialTheme.colorScheme.primary)
                                        } else {
                                            listOf(MaterialTheme.colorScheme.primary, ProductivityEmeraldDark)
                                        }
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            labels.getOrElse(i) { "" },
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ─── Top App Usage Row ────────────────────────────────────────────────────────
@Composable
fun TopAppUsageRow(usage: RealAppUsage, progress: Float) {
    val appIcon = rememberAppIcon(usage.packageName)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App icon or fallback initials
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = usage.appName,
                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp))
                )
            } else {
                Text(
                    usage.appName.take(2).uppercase(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(usage.appName, color = MaterialTheme.colorScheme.onBackground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(formatMinutes(usage.usageMinutes), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, DynamicAmber))
                        )
                )
            }
        }
    }
}

// ─── Flow App Item (with real icon) ──────────────────────────────────────────
@Composable
fun FlowAppItem(flow: FlowEntity, onClick: () -> Unit) {
    val limitPct = (flow.usedMinutesToday.toFloat() / flow.limitMinutes.coerceAtLeast(1)).coerceAtMost(1.0f)
    val appIcon = rememberAppIcon(flow.packageName)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .width(72.dp)
    ) {
        val ringColor = if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        val ringBaseColor = ringColor.copy(alpha = 0.15f)

        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    2.dp,
                    if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            // Progress ring behind icon
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = ringBaseColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = limitPct * 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx())
                )
            }

            // Real app icon or initials fallback
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = flow.appName,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Text(
                    text = flow.appName.take(2).uppercase(),
                    color = if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp
                )
            }

            // Blocked indicator overlay
            if (flow.isBlocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                )
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Blocked",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = flow.appName,
            fontSize = 11.sp,
            color = if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${formatMinutes(flow.usedMinutesToday)} / ${formatMinutes(flow.limitMinutes)}",
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AddFlowButton(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Flow", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Add Flow", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ─── Add Flow Dialog ──────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFlowDialog(
    onDismiss: () -> Unit,
    onAdd: (packageName: String, appName: String, limitMinutes: Int) -> Unit
) {
    var appName by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var limitStr by remember { mutableStateOf("20") }
    var selectedPreset by remember { mutableStateOf<String?>(null) }

    val presets = listOf(
        Triple("Instagram", "com.instagram.android", "15"),
        Triple("TikTok", "com.zhiliaoapp.musically", "10"),
        Triple("YouTube", "com.google.android.youtube", "30"),
        Triple("Twitter/X", "com.twitter.android", "20"),
        Triple("LinkedIn", "com.linkedin.android", "20"),
        Triple("Reddit", "com.reddit.frontpage", "15"),
        Triple("Snapchat", "com.snapchat.android", "20")
    )

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Monitor New App",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    "QUICK PRESETS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        val presetIcon = rememberAppIcon(preset.second)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selectedPreset == preset.first) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    selectedPreset = preset.first
                                    appName = preset.first
                                    packageName = preset.second
                                    limitStr = preset.third
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (presetIcon != null) {
                                    Image(
                                        bitmap = presetIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                }
                                Text(
                                    preset.first,
                                    color = if (selectedPreset == preset.first) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("App Name", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Package Name (e.g. com.instagram.android)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitStr,
                    onValueChange = { limitStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Daily Limit (minutes)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (appName.isNotBlank() && packageName.isNotBlank()) {
                                onAdd(packageName, appName, limitStr.toIntOrNull() ?: 20)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Monitor App", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ─── Flow Detail Dialog ────────────────────────────────────────────────────────
@Composable
fun FlowDetailDialog(
    flow: FlowEntity,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onExtend: () -> Unit
) {
    val appIcon = rememberAppIcon(flow.packageName)
    val limitPct = (flow.usedMinutesToday.toFloat() / flow.limitMinutes.coerceAtLeast(1)).coerceAtMost(1.0f)

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // App icon header
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            2.dp,
                            if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIcon != null) {
                        Image(
                            bitmap = appIcon,
                            contentDescription = flow.appName,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Text(
                            flow.appName.take(2).uppercase(),
                            color = if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                    }
                }

                Text(
                    flow.appName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Progress bar
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Used today", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        Text(
                            "${formatMinutes(flow.usedMinutesToday)} / ${formatMinutes(flow.limitMinutes)}",
                            color = if (flow.isBlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(limitPct)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (flow.isBlocked)
                                            listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.error)
                                        else
                                            listOf(MaterialTheme.colorScheme.primary, DynamicAmber)
                                    )
                                )
                        )
                    }
                }

                if (flow.isBlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                            .border(1.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            "Daily limit reached. AuraFocus Shield will intercept this app until midnight.",
                            color = MaterialTheme.colorScheme.tertiary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Stop Monitor", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onExtend,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("+5 min Limit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
