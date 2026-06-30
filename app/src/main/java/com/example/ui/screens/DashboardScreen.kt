package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.database.AppLimit
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasPermission by viewModel.hasPermission.collectAsState()
    val demoMode by viewModel.demoMode.collectAsState()
    val appUsageList by viewModel.appUsageList.collectAsState()
    val dailyGoalToday by viewModel.dailyGoalToday.collectAsState()

    var showLimitDialogForApp by remember { mutableStateOf<AppLimit?>(null) }
    var selectedLimitMinutes by remember { mutableStateOf("") }

    val totalUsedMinutes = dailyGoalToday?.screenTimeUsedMinutes ?: 0
    val limitMinutes = dailyGoalToday?.screenTimeLimitMinutes ?: 180
    val points = dailyGoalToday?.pointsEarned ?: 0
    val streak = dailyGoalToday?.streakCount ?: 0

    val screenTimeProgress = if (limitMinutes > 0) {
        (totalUsedMinutes.toFloat() / limitMinutes.toFloat()).coerceIn(0f, 1.2f)
    } else {
        0f
    }

    LaunchedEffect(Unit) {
        viewModel.checkPermission(context)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Dashboard",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshAppUsage(context) },
                        modifier = Modifier.testTag("refresh_dashboard_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Stats")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode Banner Toggle (Demo Mode vs Real Mode)
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (demoMode) "Demo Simulation Active" else "Connected to Real Device",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                if (demoMode) "Showing high-fidelity simulated app habits." else "Showing real system screentime habits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !demoMode,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (!hasPermission) {
                                        viewModel.openSettingsIntent(context)
                                    } else {
                                        viewModel.setDemoMode(false)
                                    }
                                } else {
                                    viewModel.setDemoMode(true)
                                }
                            },
                            modifier = Modifier.testTag("demo_toggle")
                        )
                    }
                }
            }

            // Quick Permission Guide
            if (!hasPermission && !demoMode) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Warning",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "System Permission Required",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "BePresent needs Usage Access to display real-time app habits and screen time statistics.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.openSettingsIntent(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onErrorContainer,
                                    contentColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                modifier = Modifier.testTag("grant_permission_button")
                            ) {
                                Text("Grant Permission")
                            }
                        }
                    }
                }
            }

            // Screen Time Goal Gauge Card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Today's Screen Time",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Custom Arc Gauge
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(180.dp)
                        ) {
                            val animatedProgress by animateFloatAsState(
                                targetValue = screenTimeProgress,
                                animationSpec = tween(durationMillis = 1000),
                                label = "progress"
                            )

                            val primaryColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            val accentColor = MaterialTheme.colorScheme.tertiary

                            Canvas(modifier = Modifier.size(160.dp)) {
                                val strokeWidth = 14.dp.toPx()
                                // Background Track
                                drawArc(
                                    color = trackColor,
                                    startAngle = -220f,
                                    sweepAngle = 260f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                    size = Size(size.width, size.height)
                                )
                                // Active Progress Fill
                                val sweepAngle = animatedProgress * 260f
                                drawArc(
                                    color = if (animatedProgress > 1f) accentColor else primaryColor,
                                    startAngle = -220f,
                                    sweepAngle = sweepAngle.coerceAtMost(260f),
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                    size = Size(size.width, size.height)
                                )
                            }

                            // Inner Label info
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val hours = totalUsedMinutes / 60
                                val mins = totalUsedMinutes % 60
                                Text(
                                    text = String.format("%dh %02dm", hours, mins),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val goalHours = limitMinutes / 60
                                val goalMins = limitMinutes % 60
                                Text(
                                    text = String.format("Goal: %dh %02dm", goalHours, goalMins),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Limit Warning Badge
                        if (totalUsedMinutes > limitMinutes) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = "Over Limit",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Daily limit exceeded",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Safe",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "On track to win points",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // Streak, Focus, and Points Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Points Card
                    ElevatedCard(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Points",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("BePresent Points", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$points pts",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Streak Card
                    ElevatedCard(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Notifications, // represents flame-like alertness
                                contentDescription = "Streak",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Daily Streak", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$streak Days",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            // List Title & Configuration options
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Application Limits & Habits",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = {
                            // Quick change today's total screentime goal limit
                            showLimitDialogForApp = AppLimit("total_goal_system", "Global Goal Limit", limitMinutes, totalUsedMinutes)
                            selectedLimitMinutes = limitMinutes.toString()
                        },
                        modifier = Modifier.testTag("set_global_goal_button")
                    ) {
                        Text("Set Global Goal")
                    }
                }
            }

            // Interactive list of apps
            if (appUsageList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No app usage tracked today.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(appUsageList, key = { it.packageName }) { appLimit ->
                    AppLimitItemCard(
                        appLimit = appLimit,
                        onConfigClick = {
                            showLimitDialogForApp = appLimit
                            selectedLimitMinutes = if (appLimit.limitMinutes > 0) appLimit.limitMinutes.toString() else ""
                        }
                    )
                }
            }

            // Extra padding at the bottom of the list
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Limit configuration Dialog
        showLimitDialogForApp?.let { app ->
            Dialog(onDismissRequest = { showLimitDialogForApp = null }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Lock Limit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (app.packageName == "total_goal_system") "Set Global Screentime Goal" else "Limit Screen Time for:",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = selectedLimitMinutes,
                            onValueChange = { selectedLimitMinutes = it },
                            label = { Text("Daily Limit (Minutes)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("limit_input_field")
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    if (app.packageName != "total_goal_system") {
                                        viewModel.removeAppLimit(app.packageName)
                                    }
                                    showLimitDialogForApp = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("remove_limit_button"),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text(if (app.packageName == "total_goal_system") "Cancel" else "Remove Limit")
                            }

                            Button(
                                onClick = {
                                    val mins = selectedLimitMinutes.toIntOrNull() ?: 0
                                    if (app.packageName == "total_goal_system") {
                                        viewModel.changeDailyGoalLimit(if (mins > 0) mins else 180)
                                    } else {
                                        viewModel.setAppLimitMinutes(app.packageName, app.appName, mins)
                                    }
                                    showLimitDialogForApp = null
                                },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .testTag("save_limit_button")
                            ) {
                                Text("Save Goal")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppLimitItemCard(
    appLimit: AppLimit,
    onConfigClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (appLimit.limitMinutes > 0) {
        (appLimit.usedMinutesToday.toFloat() / appLimit.limitMinutes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val isLimitExceeded = appLimit.limitMinutes > 0 && appLimit.usedMinutesToday >= appLimit.limitMinutes

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onConfigClick() }
            .testTag("app_item_${appLimit.packageName}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isLimitExceeded) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Placeholder
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isLimitExceeded) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLimitExceeded) Icons.Default.Lock else Icons.Default.Settings,
                    contentDescription = appLimit.appName,
                    tint = if (isLimitExceeded) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = appLimit.appName,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${appLimit.usedMinutesToday}m used",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLimitExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (appLimit.limitMinutes > 0) "Limit: ${appLimit.limitMinutes}m" else "No Limit Set",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isLimitExceeded) {
                        Text(
                            text = "BLOCKED",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (appLimit.limitMinutes > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (isLimitExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}
