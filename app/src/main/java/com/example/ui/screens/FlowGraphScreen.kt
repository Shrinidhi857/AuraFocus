package com.example.ui.screens

import android.content.pm.PackageManager
import android.text.format.DateUtils
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import com.example.data.local.FlowEntity
import com.example.data.local.LoopEntity
import com.example.system.RealAppUsage
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel
import com.example.utils.formatMinutes
import kotlin.math.cos
import kotlin.math.sin

// ─── Data class for graph node ────────────────────────────────────────────────
data class GraphNode(
    val id: String,
    val label: String,
    val usageMinutes: Int,
    val isBlocked: Boolean,
    val isCenter: Boolean = false,
    val packageName: String? = null
)

// ─── Flow Graph Screen ────────────────────────────────────────────────────────
@Composable
fun FlowGraphScreen(
    state: AuraUiState,
    viewModel: AuraViewModel,
    modifier: Modifier = Modifier
) {
    var sourceApp by remember { mutableStateOf<String?>(null) }
    var targetApp by remember { mutableStateOf<String?>(null) }
    var loopToBreak by remember { mutableStateOf<LoopEntity?>(null) }

    // Build simulator app list from monitored flows + real usage
    val simulatorApps = remember(state.monitoredFlows, state.realAppUsage) {
        val fromFlows = state.monitoredFlows.map { it.appName }
        val fromUsage = state.realAppUsage.take(5).map { it.appName }
        (fromFlows + fromUsage).distinct().take(8)
    }

    // Build graph nodes ensuring all apps in loops are included
    val graphNodes = remember(state.monitoredFlows, state.realAppUsage, state.habitualLoops) {
        // Center "Flow State" node
        val centerNode = GraphNode(
            id = "flow_state",
            label = "Flow State",
            usageMinutes = 0,
            isBlocked = false,
            isCenter = true
        )

        // Maps to find packages and metadata easily
        val monitoredMap = state.monitoredFlows.associateBy { it.appName }
        val realUsageMap = state.realAppUsage.associateBy { it.appName }

        // Set of all apps to show as nodes
        val allAppNames = mutableSetOf<String>()
        state.monitoredFlows.forEach { allAppNames.add(it.appName) }
        state.realAppUsage.take(4).forEach { allAppNames.add(it.appName) }
        state.habitualLoops.forEach {
            allAppNames.add(it.sourceApp)
            allAppNames.add(it.targetApp)
        }

        val nodes = allAppNames.map { name ->
            val monitored = monitoredMap[name]
            val usage = realUsageMap[name]
            GraphNode(
                id = monitored?.packageName ?: usage?.packageName ?: name,
                label = name,
                usageMinutes = monitored?.usedMinutesToday ?: usage?.usageMinutes ?: 0,
                isBlocked = monitored?.isBlocked ?: false,
                packageName = monitored?.packageName ?: usage?.packageName
            )
        }

        listOf(centerNode) + nodes
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stats header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.appSwitchesToday}",
                            style = MaterialTheme.typography.displayLarge,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "HABITUAL LOOP TRANSITIONS TODAY",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        val blockedCount = state.monitoredFlows.count { it.isBlocked && it.isActive }
                        Text(
                            text = "$blockedCount",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (blockedCount > 0)
                                MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SHIELDED",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }

        // Live Knowledge Graph canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "COGNITIVE APP LOOP MAP",
                        modifier = Modifier.padding(top = 12.dp),
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp
                    )
                    Box(modifier = Modifier.fillMaxSize()) {
                        LiveKnowledgeGraphCanvas(
                            nodes = graphNodes,
                            loops = state.habitualLoops
                        )
                    }
                }
            }
        }

        // App Switch Simulator
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "SIMULATE COGNITIVE CONTEXT SWITCH",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Record an app switch to detect habitual loops and visualize your context-switching patterns.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("FROM", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(simulatorApps) { app ->
                                val isSelected = sourceApp == app
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.background
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { sourceApp = app }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        app,
                                        fontSize = 11.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Text("TO", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(simulatorApps) { app ->
                                val isSelected = targetApp == app
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                                            else MaterialTheme.colorScheme.background
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { targetApp = app }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        app,
                                        fontSize = 11.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val src = sourceApp
                            val tgt = targetApp
                            if (src != null && tgt != null && src != tgt) {
                                viewModel.simulateAppSwitch(src, tgt)
                                sourceApp = null
                                targetApp = null
                            }
                        },
                        enabled = sourceApp != null && targetApp != null && sourceApp != targetApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (sourceApp != null && targetApp != null && sourceApp == targetApp)
                                "Select different apps"
                            else "Record Switch Event",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Loop breakdown list
        item {
            Text(
                text = "INDIVIDUAL LOOP BREAKDOWN",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
        }

        if (state.habitualLoops.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🔄", fontSize = 32.sp)
                        Text(
                            "No loops recorded yet",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Simulate a context switch above to begin tracking your cognitive loops.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(state.habitualLoops) { loop ->
                LoopMetricRow(
                    loop = loop,
                    onBreak = { loopToBreak = loop }
                )
            }
        }
    }

    // Confirmation Dialog for breaking a loop
    if (loopToBreak != null) {
        AlertDialog(
            onDismissRequest = { loopToBreak = null },
            title = { Text("Break Habitual Loop?") },
            text = {
                Text("Breaking the loop between ${loopToBreak?.sourceApp} and ${loopToBreak?.targetApp} will reset its frequency record and trigger a 10-minute Deep Focus session to help your brain reset.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        loopToBreak?.let { viewModel.breakLoop(it) }
                        loopToBreak = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("Break & Focus")
                }
            },
            dismissButton = {
                TextButton(onClick = { loopToBreak = null }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

// ─── Live Knowledge Graph Canvas ──────────────────────────────────────────────
@Composable
fun LiveKnowledgeGraphCanvas(
    nodes: List<GraphNode>,
    loops: List<LoopEntity>
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Load app icons as bitmaps for all nodes
    val appIcons: Map<String, ImageBitmap?> = remember(nodes) {
        nodes.associate { node ->
            node.id to (node.packageName?.let { pkg ->
                try {
                    val drawable = context.packageManager.getApplicationIcon(pkg)
                    drawable.toBitmap().asImageBitmap()
                } catch (e: Exception) {
                    null
                }
            })
        }
    }

    val transition = rememberInfiniteTransition(label = "graph_pulse")
    val flowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )

    val maxUsage = nodes.maxOf { it.usageMinutes }.coerceAtLeast(1)
    
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    // Calculate node positions in a circle, center node in middle
    Canvas(modifier = Modifier.fillMaxSize()) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val outerRadius = minOf(size.width, size.height) * 0.36f

        val peripheralNodes = nodes.filter { !it.isCenter }
        val angleStep = if (peripheralNodes.isNotEmpty()) 360f / peripheralNodes.size else 0f

        // Build position map
        val positionMap = mutableMapOf<String, Offset>()
        positionMap["flow_state"] = Offset(centerX, centerY)
        peripheralNodes.forEachIndexed { index, node ->
            val angleDeg = (angleStep * index) - 90f
            val angleRad = Math.toRadians(angleDeg.toDouble())
            positionMap[node.id] = Offset(
                centerX + outerRadius * cos(angleRad).toFloat(),
                centerY + outerRadius * sin(angleRad).toFloat()
            )
        }

        // ── Draw loop edges (highlighted in burgundy) ──
        val loopEdges = loops.mapNotNull { loop ->
            val srcNode = nodes.find { it.label == loop.sourceApp }
            val tgtNode = nodes.find { it.label == loop.targetApp }
            if (srcNode != null && tgtNode != null) loop to (srcNode to tgtNode) else null
        }
        val loopedNodeIds = mutableSetOf<String>()

        loopEdges.forEach { (loop, pair) ->
            val (srcNode, tgtNode) = pair
            val p1 = positionMap[srcNode.id] ?: return@forEach
            val p2 = positionMap[tgtNode.id] ?: return@forEach

            loopedNodeIds.add(srcNode.id)
            loopedNodeIds.add(tgtNode.id)

            val strokeWidth = (2f + (loop.triggerCount * 0.5f)).coerceAtMost(6f).dp.toPx()
            drawLine(
                color = tertiaryColor.copy(alpha = 0.6f),
                start = p1,
                end = p2,
                strokeWidth = strokeWidth,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), flowPhase * -35f)
            )

            // Animated pulse dot along edge
            val pulseX = p1.x + (p2.x - p1.x) * flowPhase
            val pulseY = p1.y + (p2.y - p1.y) * flowPhase
            drawCircle(
                color = tertiaryColor,
                radius = 4.dp.toPx(),
                center = Offset(pulseX, pulseY)
            )
        }

        // ── Draw neutral edges from center to all peripherals ──
        peripheralNodes.forEach { node ->
            val p1 = positionMap["flow_state"] ?: return@forEach
            val p2 = positionMap[node.id] ?: return@forEach
            if (node.id in loopedNodeIds) return@forEach // skip if already has loop edge

            drawLine(
                color = onSurfaceVariant.copy(alpha = 0.15f),
                start = p1,
                end = p2,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )

            // Flow pulse along neutral line
            val pulseX = p1.x + (p2.x - p1.x) * flowPhase
            val pulseY = p1.y + (p2.y - p1.y) * flowPhase
            drawCircle(
                color = primaryColor.copy(alpha = 0.5f),
                radius = 3.dp.toPx(),
                center = Offset(pulseX, pulseY)
            )
        }

        // ── Draw nodes ──
        nodes.forEach { node ->
            val pos = positionMap[node.id] ?: return@forEach

            // Node size scales with usage (min 14dp center gets extra boost)
            val usageRatio = if (node.isCenter) 1f else (node.usageMinutes.toFloat() / maxUsage)
            val baseRadius = if (node.isCenter) 28.dp.toPx()
            else (14.dp.toPx() + usageRatio * 14.dp.toPx())

            val nodeColor = when {
                node.isCenter -> primaryColor
                node.isBlocked -> tertiaryColor
                node.usageMinutes > 60 -> Color(0xFFFFB95F) // amber for high usage
                else -> primaryColor
            }

            // Ambient glow
            drawCircle(
                color = nodeColor.copy(alpha = 0.06f),
                radius = baseRadius * 1.8f,
                center = pos
            )

            // Node background fill
            drawCircle(
                color = nodeColor.copy(alpha = if (node.isCenter) 0.15f else 0.1f),
                radius = baseRadius,
                center = pos
            )

            // Node border
            drawCircle(
                color = nodeColor.copy(alpha = if (node.isCenter) 0.9f else 0.6f),
                radius = baseRadius,
                center = pos,
                style = Stroke(width = if (node.isCenter) 2.dp.toPx() else 1.5.dp.toPx())
            )

            // Draw app icon inside node (if available and not center)
            val icon = appIcons[node.id]
            if (icon != null && !node.isCenter) {
                val iconSize = (baseRadius * 1.2f).toInt()
                val left = (pos.x - iconSize / 2).toInt()
                val top = (pos.y - iconSize / 2).toInt()
                drawImage(
                    image = icon,
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(iconSize, iconSize)
                )
            }
        }
    }

    // ── Compose overlay for text labels ──
    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            val centerX = w / 2
            val centerY = h / 2
            val outerRadius = minOf(w, h) * 0.36f

            val peripheralNodes = nodes.filter { !it.isCenter }
            val angleStep = if (peripheralNodes.isNotEmpty()) 360f / peripheralNodes.size else 0f

            // Center node label
            Text(
                "Flow\nState",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset(
                        x = centerX - 20.dp,
                        y = centerY + 30.dp
                    )
                    .width(40.dp)
            )

            peripheralNodes.forEachIndexed { index, node ->
                val angleDeg = (angleStep * index) - 90f
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val px = centerX + outerRadius * cos(angleRad).toFloat()
                val py = centerY + outerRadius * sin(angleRad).toFloat()

                // Offset label slightly outward from node
                val labelOffsetX = (cos(angleRad) * 38.0).toFloat().dp
                val labelOffsetY = (sin(angleRad) * 36.0).toFloat().dp

                val nodeColor = when {
                    node.isBlocked -> MaterialTheme.colorScheme.tertiary
                    node.usageMinutes > 60 -> Color(0xFFFFB95F)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset(x = px + labelOffsetX - 28.dp, y = py + labelOffsetY - 10.dp)
                        .width(56.dp)
                ) {
                    Text(
                        node.label,
                        color = nodeColor,
                        fontSize = 9.sp,
                        fontWeight = if (node.isBlocked) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    if (node.usageMinutes > 0) {
                        Text(
                            formatMinutes(node.usageMinutes),
                            color = nodeColor.copy(alpha = 0.7f),
                            fontSize = 8.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// ─── Loop Metric Row ──────────────────────────────────────────────────────────
@Composable
fun LoopMetricRow(
    loop: LoopEntity,
    onBreak: () -> Unit
) {
    val intensity = when {
        loop.triggerCount >= 10 -> MaterialTheme.colorScheme.tertiary
        loop.triggerCount >= 5 -> Color(0xFFFFB95F)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val relativeTime = remember(loop.lastTriggered) {
        DateUtils.getRelativeTimeSpanString(
            loop.lastTriggered,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, intensity.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(intensity.copy(alpha = 0.12f), CircleShape)
                        .border(1.dp, intensity.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "⟳",
                        color = intensity,
                        fontSize = 16.sp
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${loop.sourceApp} ➔ ${loop.targetApp}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Last seen: $relativeTime",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${loop.triggerCount}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = intensity
                    )
                    Text("times", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                IconButton(
                    onClick = onBreak,
                    modifier = Modifier
                        .size(32.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Break Loop",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
