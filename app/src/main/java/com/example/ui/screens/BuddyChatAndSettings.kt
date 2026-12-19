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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuddyMode
import com.example.model.BuddySettings
import com.example.model.ChatMessage
import com.example.ui.components.BuddyFaceCanvas
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@Composable
fun BuddyChatScreen(
    activeMode: BuddyMode,
    messages: List<ChatMessage>,
    isStreaming: Boolean,
    chatError: String?,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val starterPrompts = remember {
        listOf(
            "Should I take a break right now?",
            "Plan my next 45m coding sprint",
            "Give me a 60-second desk stretch",
            "What's the best vibe for my afternoon?"
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Compact animated companion header
            Surface(
                color = ObsidianSurface,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, activeMode.accentColor.copy(alpha = 0.3f), MaterialTheme.shapes.large)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(64.dp)) {
                        BuddyFaceCanvas(
                            mode = activeMode,
                            isSpeaking = isStreaming,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat with Android Buddy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isStreaming) {
                                "Typing a desk reply..."
                            } else {
                                "Aware of your calendar, focus timer, and phone activity"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = activeMode.accentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isFromUser) {
                                activeMode.accentColor
                            } else {
                                ObsidianSurfaceHigh
                            },
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (msg.isFromUser) 18.dp else 4.dp,
                                bottomEnd = if (msg.isFromUser) 4.dp else 18.dp
                            ),
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isFromUser) ObsidianBase else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = chatError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = chatError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                items(starterPrompts) { prompt ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                            .clickable(enabled = !isStreaming) { onSendMessage(prompt) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask Buddy anything...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                IconButton(
                    onClick = {
                        val toSend = draft.trim()
                        if (toSend.isNotEmpty()) {
                            onSendMessage(toSend)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank() && !isStreaming,
                    modifier = Modifier
                        .background(
                            if (draft.isNotBlank() && !isStreaming) activeMode.accentColor else ObsidianSurfaceHigh,
                            RoundedCornerShape(14.dp)
                        )
                        .testTag("chat_send_button")
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (draft.isNotBlank()) ObsidianBase else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeskSettingsDialog(
    isPreviewMode: Boolean,
    settings: BuddySettings,
    userEmail: String?,
    onDismiss: () -> Unit,
    onSave: (
        buddyName: String,
        autoDetectMedia: Boolean,
        keepScreenAwake: Boolean,
        breakIntervalMinutes: Long,
        focusDurationMinutes: Long,
        webhookPort: Long,
        webhookSecret: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var buddyName by remember(settings) { mutableStateOf(settings.buddyName) }
    var autoDetectMedia by remember(settings) { mutableStateOf(settings.autoDetectMedia) }
    var keepScreenAwake by remember(settings) { mutableStateOf(settings.keepScreenAwake) }
    var breakInterval by remember(settings) { mutableStateOf(settings.breakIntervalMinutes.toString()) }
    var focusDuration by remember(settings) { mutableStateOf(settings.focusDurationMinutes.toString()) }
    var webhookPort by remember(settings) { mutableStateOf(settings.webhookPort.toString()) }
    var webhookSecret by remember(settings) { mutableStateOf(settings.webhookSecret) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Desk Companion Settings") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = buddyName,
                    onValueChange = { buddyName = it.take(30) },
                    label = { Text("Buddy Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Detect Music & Video", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Switch face automatically when media plays",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoDetectMedia,
                        onCheckedChange = { autoDetectMedia = it }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keep Desk Screen Awake", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Stay lit while resting on your desk stand",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = keepScreenAwake,
                        onCheckedChange = { keepScreenAwake = it }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = focusDuration,
                        onValueChange = { focusDuration = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Focus (min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = breakInterval,
                        onValueChange = { breakInterval = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Break (min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = webhookPort,
                    onValueChange = { webhookPort = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("LAN Webhook Port (1024-65535)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = webhookSecret,
                    onValueChange = { webhookSecret = it.take(64) },
                    label = { Text("Optional X-Buddy-Secret header") },
                    placeholder = { Text("Leave blank for open LAN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                if (isPreviewMode) {
                    Text(
                        text = "Preview Simulator Mode — changes stay local until you sign in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = "Signed in as $userEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isPreviewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPreviewMode) {
                            stringResource(R.string.action_exit_preview_sign_in)
                        } else {
                            stringResource(R.string.action_sign_out)
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        buddyName.ifBlank { "Android Buddy" },
                        autoDetectMedia,
                        keepScreenAwake,
                        (breakInterval.toLongOrNull() ?: 45L).coerceIn(10L, 180L),
                        (focusDuration.toLongOrNull() ?: 25L).coerceIn(5L, 120L),
                        (webhookPort.toLongOrNull() ?: 8765L).coerceIn(1024L, 65535L),
                        webhookSecret
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_settings_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
