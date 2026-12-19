package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BuddyAmber
import com.example.ui.theme.BuddyAmberContainer
import com.example.ui.theme.BuddyCoral
import com.example.ui.theme.BuddyCoralContainer
import com.example.ui.theme.BuddyCyan
import com.example.ui.theme.BuddyCyanContainer
import com.example.ui.theme.BuddyMint
import com.example.ui.theme.BuddyMintContainer
import com.example.ui.theme.BuddySage
import com.example.ui.theme.BuddySky
import com.example.ui.theme.BuddySkyContainer
import com.example.ui.theme.BuddyViolet
import com.example.ui.theme.BuddyVioletContainer
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BuddyMode(
    val displayName: String,
    val shortLabel: String,
    val statusLine: String,
    val accentColor: Color,
    val containerColor: Color
) {
    CHILL(
        displayName = "Desk Chill",
        shortLabel = "Chill",
        statusLine = "Hanging out on your desk, ready when you are",
        accentColor = BuddyMint,
        containerColor = BuddyMintContainer
    ),
    CODING(
        displayName = "Deep Coding",
        shortLabel = "Coding",
        statusLine = "Locked in — shielding your flow state",
        accentColor = BuddyCyan,
        containerColor = BuddyCyanContainer
    ),
    MUSIC(
        displayName = "Music Groove",
        shortLabel = "Music",
        statusLine = "Vibing along to your soundtrack",
        accentColor = BuddyCoral,
        containerColor = BuddyCoralContainer
    ),
    VIDEO(
        displayName = "Watch Party",
        shortLabel = "Video",
        statusLine = "Grabbing virtual popcorn with you",
        accentColor = BuddyAmber,
        containerColor = BuddyAmberContainer
    ),
    BREAK(
        displayName = "Take a Break",
        shortLabel = "Break",
        statusLine = "Stretch, sip water, and rest your eyes",
        accentColor = BuddySage,
        containerColor = BuddyMintContainer
    ),
    MEETING(
        displayName = "Meeting Focus",
        shortLabel = "Meeting",
        statusLine = "Quietly keeping track of your calendar",
        accentColor = BuddyViolet,
        containerColor = BuddyVioletContainer
    ),
    ALERT(
        displayName = "Webhook Ping",
        shortLabel = "Alert",
        statusLine = "New message beamed in from your desk",
        accentColor = BuddySky,
        containerColor = BuddySkyContainer
    );

    companion object {
        fun fromRaw(raw: String?): BuddyMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CHILL
    }
}

enum class ReminderCategory(val displayName: String) {
    BREAK("Break"),
    HYDRATE("Hydrate"),
    POSTURE("Posture"),
    FOCUS("Focus"),
    LIFE("Life"),
    MEETING("Meeting");

    companion object {
        fun fromRaw(raw: String?): ReminderCategory =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BREAK
    }
}

@Keep
@IgnoreExtraProperties
data class BuddyReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ReminderCategory.BREAK.name,
    val scheduledTimeText: String = "",
    val completed: Boolean = false,
    val intervalMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedCategory(): ReminderCategory = ReminderCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class WebhookEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val source: String = "",
    val message: String = "",
    val mode: String = BuddyMode.ALERT.name,
    val acknowledged: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMode(): BuddyMode = BuddyMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class BuddySettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val buddyName: String = "Android Buddy",
    val activeMode: String = BuddyMode.CHILL.name,
    val autoDetectMedia: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val breakIntervalMinutes: Long = 45L,
    val focusDurationMinutes: Long = 25L,
    val webhookPort: Long = 8765L,
    val webhookSecret: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedMode(): BuddyMode = BuddyMode.fromRaw(activeMode)
}

data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val location: String,
    val isAllDay: Boolean,
    val isOngoing: Boolean
)

data class PhoneActivityState(
    val detectedMode: BuddyMode? = null,
    val activityLabel: String = "Quiet on desk",
    val isAudioPlaying: Boolean = false,
    val isVideoPlaying: Boolean = false,
    val isInCall: Boolean = false,
    val isCharging: Boolean = false,
    val batteryPercent: Int = 100
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val suggestedMode: BuddyMode? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiNudgeState(
    val isLoading: Boolean = false,
    val message: String = "",
    val recommendedMode: BuddyMode? = null,
    val error: String? = null
)
