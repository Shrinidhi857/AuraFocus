package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FlowGraphScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuraViewModel

enum class AuraTab(val label: String) {
    DASHBOARD("Dashboard"),
    FLOW("Flow"),
    SHIELD("Shield")
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var showSplash by remember { mutableStateOf(true) }

                if (showSplash) {
                    SplashScreen(onSplashFinished = { showSplash = false })
                } else {
                    val viewModel: AuraViewModel = viewModel()
                    val state by viewModel.uiState.collectAsState()
                    var selectedTab by remember { mutableStateOf(AuraTab.DASHBOARD) }

                    // Handle intent from Accessibility Service: route to Shield if blocked app was opened
                    LaunchedEffect(Unit) {
                        if (intent.getBooleanExtra(EXTRA_NAVIGATE_TO_SHIELD, false)) {
                            selectedTab = AuraTab.SHIELD
                        }
                    }

                    // Automatically route to Shield if any app becomes blocked
                    val hasBlockedApp = state.monitoredFlows.any { it.isBlocked && it.isActive }
                    LaunchedEffect(hasBlockedApp) {
                        if (hasBlockedApp) {
                            selectedTab = AuraTab.SHIELD
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        val glowColor = when {
                            hasBlockedApp -> MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                            state.isDeepFocusActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(glowColor, Color.Transparent)
                                    )
                                )
                        )

                        Scaffold(
                            topBar = {
                                if (selectedTab != AuraTab.SHIELD) {
                                    AuraTopBar()
                                }
                            },
                            bottomBar = {
                                AuraBottomBar(
                                    selectedTab = selectedTab,
                                    onTabSelected = { selectedTab = it },
                                    hasBlocked = hasBlockedApp
                                )
                            },
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            Crossfade(
                                targetState = selectedTab,
                                animationSpec = tween(400),
                                label = "ScreenSwitch"
                            ) { tab ->
                                val currentModifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = if (selectedTab == AuraTab.SHIELD) 0.dp else innerPadding.calculateTopPadding(),
                                        bottom = innerPadding.calculateBottomPadding()
                                    )

                                when (tab) {
                                    AuraTab.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        modifier = currentModifier
                                    )
                                    AuraTab.FLOW -> FlowGraphScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        modifier = currentModifier
                                    )
                                    AuraTab.SHIELD -> ShieldScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        modifier = currentModifier,
                                        onNavigateBack = { selectedTab = AuraTab.DASHBOARD }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Handle new intents from Accessibility Service (singleTop launch mode)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // The LaunchedEffect reading the intent will re-run on recomposition.
        // Trigger recomposition by updating the intent on the activity.
    }

    companion object {
        const val EXTRA_NAVIGATE_TO_SHIELD = "navigate_to_shield"
        const val EXTRA_BLOCKED_APP_NAME = "blocked_app_name"
        const val EXTRA_BLOCKED_PACKAGE = "blocked_package"
    }
}

@Composable
fun AuraTopBar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "AF",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = "AuraFocus",
                    style = MaterialTheme.typography.headlineLarge,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notification Alerts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                        .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("U", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun AuraBottomBar(
    selectedTab: AuraTab,
    onTabSelected: (AuraTab) -> Unit,
    hasBlocked: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.60f))
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.05f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 8.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuraBottomBarItem(
                isActive = selectedTab == AuraTab.DASHBOARD,
                label = "Dashboard",
                icon = {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = it)
                },
                onClick = { onTabSelected(AuraTab.DASHBOARD) }
            )

            AuraBottomBarItem(
                isActive = selectedTab == AuraTab.FLOW,
                label = "Flow",
                icon = {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = it)
                },
                onClick = { onTabSelected(AuraTab.FLOW) }
            )

            AuraBottomBarItem(
                isActive = selectedTab == AuraTab.SHIELD,
                label = "Shield",
                isAlert = hasBlocked,
                icon = {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = it)
                },
                onClick = { onTabSelected(AuraTab.SHIELD) }
            )
        }
    }
}

@Composable
fun AuraBottomBarItem(
    isActive: Boolean,
    label: String,
    onClick: () -> Unit,
    isAlert: Boolean = false,
    icon: @Composable (Modifier) -> Unit
) {
    val activeColor = when {
        isAlert -> MaterialTheme.colorScheme.tertiary
        isActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .width(80.dp)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = if (isActive) {
                Modifier
                    .background(activeColor.copy(alpha = 0.1f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            } else {
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            },
            contentAlignment = Alignment.Center
        ) {
            icon(Modifier.size(20.dp))
        }

        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            color = activeColor,
            letterSpacing = 0.5.sp
        )
    }
}
