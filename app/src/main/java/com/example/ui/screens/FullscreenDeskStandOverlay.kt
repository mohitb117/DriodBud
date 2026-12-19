package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuddyMode
import com.example.ui.components.BuddyFaceCanvas
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.viewmodel.BuddyBubbleState
import com.example.viewmodel.FocusTimerState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FullscreenDeskStandOverlay(
    mode: BuddyMode,
    bubbleState: BuddyBubbleState,
    focusTimer: FocusTimerState,
    isSpeaking: Boolean,
    onPokeBuddy: () -> Unit,
    onSelectMode: (BuddyMode) -> Unit,
    onRequestAiNudge: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val clockFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = clockFmt.format(now)
            dateText = dateFmt.format(now)
            delay(10_000L)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        mode.accentColor.copy(alpha = 0.16f),
                        ObsidianBase
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    BuddyFaceCanvas(
                        mode = mode,
                        isSpeaking = isSpeaking,
                        onPokeBuddy = onPokeBuddy,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelMedium,
                                color = mode.accentColor
                            )
                        }

                        Row {
                            IconButton(
                                onClick = onRequestAiNudge,
                                modifier = Modifier.testTag("stand_ai_nudge_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.action_ask_nudge),
                                    tint = mode.accentColor
                                )
                            }
                            IconButton(
                                onClick = onExit,
                                modifier = Modifier.testTag("exit_desk_stand_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FullscreenExit,
                                    contentDescription = stringResource(R.string.cd_exit_desk_stand),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    DeskStandSpeechPanel(
                        mode = mode,
                        bubbleState = bubbleState,
                        focusTimer = focusTimer
                    )

                    DeskStandModeRow(
                        activeMode = mode,
                        onSelectMode = onSelectMode
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$dateText • ${mode.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = mode.accentColor
                        )
                    }

                    Row {
                        IconButton(
                            onClick = onRequestAiNudge,
                            modifier = Modifier.testTag("stand_ai_nudge_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = stringResource(R.string.action_ask_nudge),
                                tint = mode.accentColor
                            )
                        }
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier.testTag("exit_desk_stand_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = stringResource(R.string.cd_exit_desk_stand),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    BuddyFaceCanvas(
                        mode = mode,
                        isSpeaking = isSpeaking,
                        onPokeBuddy = onPokeBuddy,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                DeskStandSpeechPanel(
                    mode = mode,
                    bubbleState = bubbleState,
                    focusTimer = focusTimer
                )

                Spacer(modifier = Modifier.height(14.dp))

                DeskStandModeRow(
                    activeMode = mode,
                    onSelectMode = onSelectMode
                )
            }
        }
    }
}

@Composable
private fun DeskStandSpeechPanel(
    mode: BuddyMode,
    bubbleState: BuddyBubbleState,
    focusTimer: FocusTimerState
) {
    Surface(
        color = ObsidianSurfaceHigh.copy(alpha = 0.85f),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, mode.accentColor.copy(alpha = 0.35f), MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (focusTimer.isRunning) {
                Text(
                    text = "${if (focusTimer.isBreakSession) "BREAK" else "FOCUS"} • ${formatCountdown(focusTimer.remainingSeconds)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = mode.accentColor
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = bubbleState.body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeskStandModeRow(
    activeMode: BuddyMode,
    onSelectMode: (BuddyMode) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(BuddyMode.entries) { mode ->
            val selected = mode == activeMode
            Surface(
                color = if (selected) mode.containerColor else ObsidianSurfaceHigh.copy(alpha = 0.7f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(
                        width = 1.dp,
                        color = if (selected) mode.accentColor else Color.Transparent,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable { onSelectMode(mode) }
                    .testTag("stand_mode_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = iconForMode(mode),
                        contentDescription = null,
                        tint = if (selected) mode.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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
