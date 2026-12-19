package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiNudgeState
import com.example.model.BuddyMode
import com.example.model.CalendarEventItem
import com.example.model.PhoneActivityState
import com.example.ui.components.BuddyFaceCanvas
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.viewmodel.BuddyBubbleState
import com.example.viewmodel.FocusTimerState
import com.example.webhook.WebhookServerState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DeskBuddyScreen(
    isPreviewMode: Boolean,
    buddyName: String,
    activeMode: BuddyMode,
    manualModePinned: Boolean,
    phoneActivity: PhoneActivityState,
    bubbleState: BuddyBubbleState,
    aiNudgeState: AiNudgeState,
    focusTimer: FocusTimerState,
    calendarPermissionGranted: Boolean,
    upcomingEvents: List<CalendarEventItem>,
    webhookServerState: WebhookServerState,
    unreadWebhookCount: Int,
    onPokeBuddy: () -> Unit,
    onSelectMode: (BuddyMode) -> Unit,
    onResumeAutoSense: () -> Unit,
    onSimulateScenario: (String) -> Unit,
    onExitPreviewToSignIn: () -> Unit,
    onRequestAiNudge: () -> Unit,
    onToggleFocusTimer: () -> Unit,
    onStartCodingSprint: () -> Unit,
    onStartBreakTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onOpenDeskStand: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf(formatNowClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatNowClock()
            delay(15_000L)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Desk Telemetry Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = buddyName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.labelMedium,
                                color = activeMode.accentColor
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (phoneActivity.isCharging) {
                                    Icons.Rounded.BatteryChargingFull
                                } else {
                                    Icons.Rounded.BatteryStd
                                },
                                contentDescription = "Battery ${phoneActivity.batteryPercent} percent",
                                tint = activeMode.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${phoneActivity.batteryPercent}% • ${phoneActivity.activityLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenDeskStand,
                            modifier = Modifier.testTag("desk_stand_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = stringResource(R.string.cd_desk_stand_mode),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_buddy_settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Hero Animated OLED Buddy Stage + Speech Bubble
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = ObsidianSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    activeMode.accentColor.copy(alpha = 0.45f),
                                    MaterialTheme.colorScheme.outlineVariant
                                )
                            ),
                            shape = MaterialTheme.shapes.extraLarge
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        activeMode.accentColor.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = activeMode.containerColor,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(activeMode.accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = activeMode.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeMode.accentColor
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (webhookServerState.isRunning) {
                                    Surface(
                                        color = ObsidianSurfaceHigh,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (unreadWebhookCount > 0) {
                                                "WH • $unreadWebhookCount NEW"
                                            } else {
                                                "PORT ${webhookServerState.port}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unreadWebhookCount > 0) {
                                                BuddyMode.ALERT.accentColor
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BuddyFaceCanvas(
                                mode = activeMode,
                                isSpeaking = aiNudgeState.isLoading,
                                onPokeBuddy = onPokeBuddy,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Speech Bubble
                        Surface(
                            color = ObsidianSurfaceHigh,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = activeMode.accentColor.copy(alpha = 0.25f),
                                    shape = MaterialTheme.shapes.medium
                                )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bubbleState.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = activeMode.accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = bubbleState.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = bubbleState.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                AnimatedVisibility(visible = aiNudgeState.error != null) {
                                    Text(
                                        text = aiNudgeState.error.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }

                                if (bubbleState.actionLabel != null && bubbleState.actionMode != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            when (bubbleState.actionMode) {
                                                BuddyMode.CODING -> onStartCodingSprint()
                                                BuddyMode.BREAK -> onStartBreakTimer()
                                                else -> onSelectMode(bubbleState.actionMode)
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("bubble_action_button")
                                    ) {
                                        Text(bubbleState.actionLabel)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRequestAiNudge,
                                enabled = !aiNudgeState.isLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_nudge_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = activeMode.accentColor,
                                    contentColor = ObsidianBase
                                )
                            ) {
                                if (aiNudgeState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = ObsidianBase
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Thinking...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_ask_nudge))
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenChat,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("open_chat_quick_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Talk to Buddy")
                            }
                        }
                    }
                }
            }

            // Preview Simulator Controls Deck (visible in no-login Preview Mode)
            if (isPreviewMode) {
                item {
                    PreviewSimulatorCard(
                        accent = activeMode.accentColor,
                        onSimulate = onSimulateScenario,
                        onSignIn = onExitPreviewToSignIn
                    )
                }
            }

            // Mode Switcher Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Companion Modes",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (manualModePinned) {
                            Surface(
                                color = ObsidianSurfaceHigh,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onResumeAutoSense() }
                                    .testTag("resume_auto_sense_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Sensors,
                                        contentDescription = null,
                                        tint = activeMode.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Resume Auto-Sense",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeMode.accentColor
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Auto-Sense ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeMode.accentColor
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(BuddyMode.entries) { mode ->
                            val selected = mode == activeMode
                            Surface(
                                color = if (selected) mode.containerColor else ObsidianSurfaceHigh,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) mode.accentColor else MaterialTheme.colorScheme.outlineVariant,
                                        shape = MaterialTheme.shapes.medium
                                    )
                                    .clickable { onSelectMode(mode) }
                                    .testTag("mode_chip_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = iconForMode(mode),
                                        contentDescription = null,
                                        tint = if (selected) mode.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = mode.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) mode.accentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Deep Coding Focus & Break Timer Card
            item {
                FocusTimerCard(
                    timer = focusTimer,
                    accent = activeMode.accentColor,
                    onToggle = onToggleFocusTimer,
                    onStartCoding = onStartCodingSprint,
                    onStartBreak = onStartBreakTimer,
                    onReset = onResetFocusTimer
                )
            }

            // Next Up on Calendar Card
            item {
                NextCalendarCard(
                    hasPermission = calendarPermissionGranted,
                    events = upcomingEvents,
                    accent = activeMode.accentColor,
                    onRequestPermission = onRequestCalendarPermission
                )
            }
        }
    }
}

@Composable
private fun FocusTimerCard(
    timer: FocusTimerState,
    accent: Color,
    onToggle: () -> Unit,
    onStartCoding: () -> Unit,
    onStartBreak: () -> Unit,
    onReset: () -> Unit
) {
    val progress = if (timer.totalSeconds > 0) {
        1f - (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (timer.isBreakSession) "Break & Stretch Timer" else "Deep Coding Focus",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${timer.completedFocusMinutes}m focused today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = formatCountdown(timer.remainingSeconds),
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = ObsidianSurfaceHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = if (timer.isRunning) onToggle else onStartCoding,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("focus_timer_toggle_button")
                ) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (timer.isRunning) "Pause" else "Focus")
                }

                OutlinedButton(
                    onClick = onStartBreak,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("quick_break_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FreeBreakfast,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("5m Break")
                }

                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("reset_timer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset focus timer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NextCalendarCard(
    hasPermission: Boolean,
    events: List<CalendarEventItem>,
    accent: Color,
    onRequestPermission: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = BuddyMode.MEETING.accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Calendar Awareness",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (events.isNotEmpty()) {
                val next = events.first()
                val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
                Surface(
                    color = ObsidianSurfaceHigh,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (next.isOngoing) "HAPPENING NOW" else "NEXT UP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (next.isOngoing) BuddyMode.MEETING.accentColor else accent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = next.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (next.isAllDay) {
                                    "All day"
                                } else {
                                    "${fmt.format(Date(next.startTimeMillis))} – ${fmt.format(Date(next.endTimeMillis))}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (!hasPermission) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("connect_calendar_button")
                    ) {
                        Text(stringResource(R.string.action_connect_calendar))
                    }
                }
            } else if (!hasPermission) {
                Text(
                    text = "Connect your device calendar so Android Buddy knows when you're in a meeting and when to recommend breaks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("connect_calendar_button")
                ) {
                    Text(stringResource(R.string.action_connect_calendar))
                }
            } else {
                Text(
                    text = "Clear skies! No calendar events in the next 24 hours — great window for deep work.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PreviewSimulatorCard(
    accent: Color,
    onSimulate: (String) -> Unit,
    onSignIn: () -> Unit
) {
    val scenarios = remember {
        listOf(
            Triple("coding", "Type & Code", Icons.Rounded.Code),
            Triple("music", "Music Dance", Icons.Rounded.Headphones),
            Triple("video", "Popcorn Watch", Icons.Rounded.SmartDisplay),
            Triple("break", "Tea & Stretch", Icons.Rounded.FreeBreakfast),
            Triple("meeting", "Live Meeting", Icons.Rounded.VideoCall),
            Triple("webhook", "CI Webhook", Icons.Rounded.Webhook)
        )
    }

    Surface(
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.4f), MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PREVIEW SIMULATOR",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }

                Surface(
                    color = ObsidianSurfaceHigh,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSignIn() }
                        .testTag("preview_sign_in_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Login,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_exit_preview_sign_in),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Tap any scenario below to watch Buddy perform live full-body actions without logging in:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(scenarios) { (id, label, icon) ->
                    Surface(
                        color = ObsidianSurfaceHigh,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                            .clickable { onSimulate(id) }
                            .testTag("sim_trigger_$id")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

fun iconForMode(mode: BuddyMode): ImageVector = when (mode) {
    BuddyMode.CHILL -> Icons.Rounded.SelfImprovement
    BuddyMode.CODING -> Icons.Rounded.Code
    BuddyMode.MUSIC -> Icons.Rounded.Headphones
    BuddyMode.VIDEO -> Icons.Rounded.SmartDisplay
    BuddyMode.BREAK -> Icons.Rounded.FreeBreakfast
    BuddyMode.MEETING -> Icons.Rounded.VideoCall
    BuddyMode.ALERT -> Icons.Rounded.NotificationsActive
}

fun formatCountdown(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}

private fun formatNowClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
