package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuddyMode
import com.example.model.WebhookEvent
import com.example.ui.theme.BuddyMint
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.viewmodel.DataUiState
import com.example.webhook.WebhookServerState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WebhooksScreen(
    serverState: WebhookServerState,
    webhookSecret: String,
    webhooksState: DataUiState<List<WebhookEvent>>,
    onToggleServer: () -> Unit,
    onSendManualWebhook: (source: String, message: String, mode: BuddyMode) -> Unit,
    onAcknowledge: (String) -> Unit,
    onDelete: (String) -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var sourceInput by remember { mutableStateOf("VS Code") }
    var messageInput by remember { mutableStateOf("") }
    var targetMode by remember { mutableStateOf(BuddyMode.CODING) }

    val curlCommand = remember(serverState.webhookUrl, webhookSecret) {
        val secretHeader = if (webhookSecret.isNotBlank()) {
            " -H \"X-Buddy-Secret: $webhookSecret\""
        } else {
            ""
        }
        "curl -X POST ${serverState.webhookUrl} -H \"Content-Type: application/json\"$secretHeader " +
            "-d '{\"source\":\"MacBook\",\"mode\":\"break\",\"message\":\"PR merged! Time to stretch.\"}'"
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
            item {
                Text(
                    text = "Cross-Platform Webhooks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Beam messages & mode triggers from your Mac, Linux, Windows, or CI pipelines right to Android Buddy.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Live LAN Webhook Endpoint Card
            item {
                Surface(
                    color = ObsidianSurface,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (serverState.isRunning) BuddyMint.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                            MaterialTheme.shapes.large
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (serverState.isRunning) BuddyMint else MaterialTheme.colorScheme.error
                                        )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (serverState.isRunning) "LAN RECEIVER LISTENING" else "RECEIVER PAUSED",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (serverState.isRunning) BuddyMint else MaterialTheme.colorScheme.error
                                )
                            }

                            IconButton(
                                onClick = onToggleServer,
                                modifier = Modifier.testTag("toggle_webhook_server_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = if (serverState.isRunning) "Stop webhook listener" else "Start webhook listener",
                                    tint = if (serverState.isRunning) BuddyMint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            color = ObsidianSurfaceHigh,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "POST ${serverState.webhookUrl}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(serverState.webhookUrl))
                                        onCopiedMessage("Webhook URL copied")
                                    },
                                    modifier = Modifier.testTag("copy_webhook_url_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_webhook_url),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        serverState.errorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FilledTonalButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(curlCommand))
                                onCopiedMessage("cURL snippet copied to clipboard")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("copy_curl_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Copy Cross-Platform cURL Command")
                        }
                    }
                }
            }

            // Interactive Webhook Composer / Quick Triggers
            item {
                Surface(
                    color = ObsidianSurface,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Send Desk Webhook",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Quick cross-platform presets
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val presets = listOf(
                                Triple("GitHub CI", "Build passed! Ready for a stretch?", BuddyMode.BREAK),
                                Triple("VS Code", "Entering deep coding sprint", BuddyMode.CODING),
                                Triple("Calendar Bot", "Standup starts in 5 minutes", BuddyMode.MEETING),
                                Triple("Spotify CLI", "Lo-fi coding beats spinning", BuddyMode.MUSIC)
                            )
                            items(presets) { (src, msg, mode) ->
                                Surface(
                                    color = mode.containerColor,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            onSendManualWebhook(src, msg, mode)
                                        }
                                        .testTag("webhook_preset_${mode.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$src → ${mode.shortLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mode.accentColor
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = sourceInput,
                            onValueChange = { sourceInput = it.take(60) },
                            label = { Text("Source app or device") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("webhook_source_input")
                        )

                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it.take(400) },
                            label = { Text("Message for Android Buddy") },
                            placeholder = { Text("e.g., Deploy finished! Grab some water.") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("webhook_message_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BuddyMode.entries) { mode ->
                                val selected = mode == targetMode
                                Surface(
                                    color = if (selected) mode.containerColor else ObsidianSurfaceHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) mode.accentColor else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { targetMode = mode }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) mode.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (messageInput.isNotBlank()) {
                                    onSendManualWebhook(sourceInput, messageInput, targetMode)
                                    messageInput = ""
                                }
                            },
                            enabled = messageInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("send_webhook_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_send_webhook))
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Synced Webhook Inbox",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            when (webhooksState) {
                is DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is DataUiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = webhooksState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                is DataUiState.Success -> {
                    if (webhooksState.data.isEmpty()) {
                        item {
                            Surface(
                                color = ObsidianSurface,
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Webhook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No webhook pings yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap a quick trigger above or POST JSON to your LAN endpoint.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(webhooksState.data, key = { it.id }) { event ->
                            WebhookEventCard(
                                event = event,
                                onAcknowledge = { onAcknowledge(event.id) },
                                onDelete = { onDelete(event.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebhookEventCard(
    event: WebhookEvent,
    onAcknowledge: () -> Unit,
    onDelete: () -> Unit
) {
    val mode = event.parsedMode()
    val timeLabel = remember(event.createdAt) {
        event.createdAt?.toDate()?.let {
            SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()).format(it)
        } ?: "Just now"
    }

    Surface(
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (event.acknowledged) MaterialTheme.colorScheme.outlineVariant else mode.accentColor.copy(alpha = 0.45f),
                MaterialTheme.shapes.medium
            )
            .testTag("webhook_item_${event.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(mode.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForMode(mode),
                    contentDescription = null,
                    tint = mode.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = event.source,
                        style = MaterialTheme.typography.titleSmall,
                        color = mode.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = event.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!event.acknowledged) {
                IconButton(
                    onClick = onAcknowledge,
                    modifier = Modifier.testTag("ack_webhook_${event.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.cd_acknowledge_webhook),
                        tint = BuddyMint
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_webhook_${event.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
