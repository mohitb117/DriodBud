package com.example.data

import com.example.model.BuddyMode
import com.example.model.BuddyReminder
import com.example.model.BuddySettings
import com.example.model.ReminderCategory
import com.example.model.WebhookEvent
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

interface BuddyDataSource {
    val isPreviewMode: Boolean

    fun observeReminders(): Flow<List<BuddyReminder>>
    fun observeWebhooks(): Flow<List<WebhookEvent>>
    fun observeSettings(): Flow<BuddySettings?>

    suspend fun ensureDefaultSettings(): Result<Unit>
    suspend fun updateActiveMode(mode: BuddyMode): Result<Unit>
    suspend fun saveSettings(
        buddyName: String,
        activeMode: BuddyMode,
        autoDetectMedia: Boolean,
        keepScreenAwake: Boolean,
        breakIntervalMinutes: Long,
        focusDurationMinutes: Long,
        webhookPort: Long,
        webhookSecret: String
    ): Result<Unit>

    suspend fun addReminder(
        title: String,
        category: ReminderCategory,
        scheduledTimeText: String,
        intervalMinutes: Long
    ): Result<Unit>

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit>
    suspend fun deleteReminder(reminderId: String): Result<Unit>

    suspend fun addWebhookEvent(
        source: String,
        message: String,
        mode: BuddyMode
    ): Result<Unit>

    suspend fun acknowledgeWebhook(webhookId: String): Result<Unit>
    suspend fun deleteWebhook(webhookId: String): Result<Unit>
}

/**
 * Purely in-memory local simulator data source used in Preview Simulator Mode without requiring
 * Firebase sign-in. Makes zero Firestore network calls.
 */
class PreviewBuddyDataSource : BuddyDataSource {
    override val isPreviewMode: Boolean = true

    private val previewUid = "preview_simulator"

    private val _settings = MutableStateFlow(
        BuddySettings(
            id = "desk_config",
            userId = previewUid,
            buddyName = "Android Buddy",
            activeMode = BuddyMode.CHILL.name,
            autoDetectMedia = true,
            keepScreenAwake = true,
            breakIntervalMinutes = 45L,
            focusDurationMinutes = 25L,
            webhookPort = 8765L,
            webhookSecret = "",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
    )

    private val _reminders = MutableStateFlow(
        listOf(
            BuddyReminder(
                id = "sim_rem_1",
                userId = previewUid,
                title = "Stand up, roll shoulders & grab water",
                category = ReminderCategory.BREAK.name,
                scheduledTimeText = "Every 45m",
                completed = false,
                intervalMinutes = 45L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            BuddyReminder(
                id = "sim_rem_2",
                userId = previewUid,
                title = "20-20-20 screen eye rest",
                category = ReminderCategory.POSTURE.name,
                scheduledTimeText = "Every 20m",
                completed = false,
                intervalMinutes = 20L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            BuddyReminder(
                id = "sim_rem_3",
                userId = previewUid,
                title = "Review PRs before afternoon standup",
                category = ReminderCategory.FOCUS.name,
                scheduledTimeText = "14:00",
                completed = false,
                intervalMinutes = 0L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    )

    private val _webhooks = MutableStateFlow(
        listOf(
            WebhookEvent(
                id = "sim_wh_1",
                userId = previewUid,
                source = "VS Code (Simulated)",
                message = "Deep coding workspace opened — shielding your focus!",
                mode = BuddyMode.CODING.name,
                acknowledged = false,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
    )

    override fun observeReminders(): Flow<List<BuddyReminder>> = _reminders.asStateFlow()
    override fun observeWebhooks(): Flow<List<WebhookEvent>> = _webhooks.asStateFlow()
    override fun observeSettings(): Flow<BuddySettings?> = _settings.asStateFlow()

    override suspend fun ensureDefaultSettings(): Result<Unit> = Result.success(Unit)

    override suspend fun updateActiveMode(mode: BuddyMode): Result<Unit> {
        _settings.update { it.copy(activeMode = mode.name, updatedAt = Timestamp.now()) }
        return Result.success(Unit)
    }

    override suspend fun saveSettings(
        buddyName: String,
        activeMode: BuddyMode,
        autoDetectMedia: Boolean,
        keepScreenAwake: Boolean,
        breakIntervalMinutes: Long,
        focusDurationMinutes: Long,
        webhookPort: Long,
        webhookSecret: String
    ): Result<Unit> {
        _settings.update {
            it.copy(
                buddyName = buddyName.trim().ifBlank { "Android Buddy" }.take(30),
                activeMode = activeMode.name,
                autoDetectMedia = autoDetectMedia,
                keepScreenAwake = keepScreenAwake,
                breakIntervalMinutes = breakIntervalMinutes.coerceIn(10L, 180L),
                focusDurationMinutes = focusDurationMinutes.coerceIn(5L, 120L),
                webhookPort = webhookPort.coerceIn(1024L, 65535L),
                webhookSecret = webhookSecret.trim().take(64),
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    override suspend fun addReminder(
        title: String,
        category: ReminderCategory,
        scheduledTimeText: String,
        intervalMinutes: Long
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Reminder title cannot be empty"))
        val item = BuddyReminder(
            id = "sim_${UUID.randomUUID().toString().take(8)}",
            userId = previewUid,
            title = cleanTitle,
            category = category.name,
            scheduledTimeText = scheduledTimeText.trim().ifBlank { "Today" }.take(40),
            completed = false,
            intervalMinutes = intervalMinutes.coerceIn(0L, 1440L),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _reminders.update { listOf(item) + it }
        return Result.success(Unit)
    }

    override suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        _reminders.update { list ->
            list.map { if (it.id == reminderId) it.copy(completed = completed, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteReminder(reminderId: String): Result<Unit> {
        _reminders.update { list -> list.filterNot { it.id == reminderId } }
        return Result.success(Unit)
    }

    override suspend fun addWebhookEvent(
        source: String,
        message: String,
        mode: BuddyMode
    ): Result<Unit> {
        val cleanMsg = message.trim().take(400)
        if (cleanMsg.isEmpty()) return Result.failure(IllegalArgumentException("Webhook message cannot be empty"))
        val item = WebhookEvent(
            id = "sim_${UUID.randomUUID().toString().take(8)}",
            userId = previewUid,
            source = source.trim().ifBlank { "Simulator" }.take(60),
            message = cleanMsg,
            mode = mode.name,
            acknowledged = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _webhooks.update { (listOf(item) + it).take(50) }
        return Result.success(Unit)
    }

    override suspend fun acknowledgeWebhook(webhookId: String): Result<Unit> {
        _webhooks.update { list ->
            list.map { if (it.id == webhookId) it.copy(acknowledged = true, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteWebhook(webhookId: String): Result<Unit> {
        _webhooks.update { list -> list.filterNot { it.id == webhookId } }
        return Result.success(Unit)
    }
}
