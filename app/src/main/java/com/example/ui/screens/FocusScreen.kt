package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.TimerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val timerState by viewModel.timerState.collectAsState()
    val timeLeftSeconds by viewModel.timeLeftSeconds.collectAsState()
    val focusDurationMinutes by viewModel.focusDurationMinutes.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val appBlockingActive by viewModel.appBlockingActive.collectAsState()

    val categories = listOf("Work", "Study", "Mindfulness", "Reading", "Exercise")

    // Pulsing breathing animation during deep focus
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (timerState == TimerState.RUNNING) 1.08f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val progress = if (focusDurationMinutes > 0) {
        val totalSecs = focusDurationMinutes * 60
        (timeLeftSeconds.toFloat() / totalSecs.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Focus Timer",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Category Filter Row
            Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Choose Focus Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { category ->
                        val isSelected = category == selectedCategory
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setCategory(category) },
                            label = { Text(category) },
                            leadingIcon = {
                                if (isSelected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            enabled = timerState == TimerState.IDLE,
                            modifier = Modifier.testTag("category_chip_$category")
                        )
                    }
                }
            }

            // Quick presets selection (Only active if IDLE)
            if (timerState == TimerState.IDLE) {
                Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Quick Duration Presets",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 25, 45, 60).forEach { mins ->
                            val isSelectedPreset = mins == focusDurationMinutes
                            ElevatedCard(
                                onClick = { viewModel.setFocusDuration(mins) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preset_$mins"),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = if (isSelectedPreset) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${mins}m",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelectedPreset) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Blocking Toggle switch
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (appBlockingActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (appBlockingActive) Icons.Default.Lock else Icons.Default.Info,
                            contentDescription = "Shield",
                            tint = if (appBlockingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "App Shield Blocking",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "Silences distracted apps during session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = appBlockingActive,
                        onCheckedChange = { viewModel.toggleAppBlocking(it) },
                        modifier = Modifier.testTag("blocking_switch")
                    )
                }
            }

            // Big Countdown Ring & Visual Breathing Circle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val circleSize = 240.dp * pulseScale

                // Background subtle ring glow
                Box(
                    modifier = Modifier
                        .size(circleSize)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                val ringColor = MaterialTheme.colorScheme.primary
                val ringTrackColor = ringColor.copy(alpha = 0.2f)

                // Canvas drawing the ring progress
                Canvas(modifier = Modifier.size(220.dp * pulseScale)) {
                    val strokeWidth = 12.dp.toPx()
                    // Track
                    drawArc(
                        color = ringTrackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    // Active Timer Fill
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                // Inner digital countdown display
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val displayMins = timeLeftSeconds / 60
                    val displaySecs = timeLeftSeconds % 60
                    Text(
                        text = String.format("%02d:%02d", displayMins, displaySecs),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (timerState) {
                            TimerState.IDLE -> "READY"
                            TimerState.RUNNING -> "FOCUSING"
                            TimerState.PAUSED -> "PAUSED"
                            TimerState.FINISHED -> "SUCCESS!"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 2.sp
                    )
                }
            }

            // Controls actions button row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (timerState) {
                    TimerState.IDLE, TimerState.FINISHED -> {
                        Button(
                            onClick = { viewModel.startTimer() },
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(56.dp)
                                .testTag("start_timer_button"),
                            shape = RoundedCornerShape(28.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start Focus Session", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    TimerState.RUNNING -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.stopTimer() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("quit_timer_button"),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Text("Quit", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.pauseTimer() },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(56.dp)
                                    .testTag("pause_timer_button"),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Pause")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pause", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    TimerState.PAUSED -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.resetTimer() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("reset_timer_button"),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Text("Reset", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { viewModel.resumeTimer() },
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(56.dp)
                                    .testTag("resume_timer_button"),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Resume")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Resume", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
