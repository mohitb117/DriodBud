package com.example.ai

import android.util.Log
import com.example.model.BuddyMode
import com.example.model.BuddyReminder
import com.example.model.CalendarEventItem
import com.example.model.ChatMessage
import com.example.model.PhoneActivityState
import com.example.model.WebhookEvent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "BuddyAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SmartBuddyRecommendation(
    val message: String,
    val recommendedMode: BuddyMode,
    val suggestedActionLabel: String
)

class BuddyAiService {

    private val buddySystemInstruction: Content = content {
        text(
            "You are Android Buddy, a warm, witty, supportive little OLED desk companion robot " +
                "living on the user's desk. Keep responses concise (1 to 3 short sentences), " +
                "expressive, and genuinely helpful for balancing deep coding focus, breaks, " +
                "hydration, posture, music/video chill time, calendar meetings, and life tasks."
        )
    }

    private val nudgeSchema = Schema.obj(
        properties = mapOf(
            "message" to Schema.string(
                description = "A friendly, cute, concise desk-buddy nudge (1-2 short sentences, max 160 chars)."
            ),
            "recommendedMode" to Schema.enumeration(
                values = BuddyMode.entries.map { it.name },
                description = "The best BuddyMode for what the user should do right now."
            ),
            "suggestedActionLabel" to Schema.string(
                description = "Short 2-4 word button label such as 'Start 25m Focus' or 'Take 5m Stretch'."
            )
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = buddySystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createNudgeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = buddySystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = nudgeSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryNudgeModel by lazy {
        createNudgeModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackNudgeModel by lazy {
        createNudgeModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateContextNudge(
        buddyName: String,
        currentMode: BuddyMode,
        activity: PhoneActivityState,
        upcomingEvents: List<CalendarEventItem>,
        pendingReminders: List<BuddyReminder>,
        latestWebhook: WebhookEvent?,
        focusMinutesElapsed: Int
    ): SmartBuddyRecommendation {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val nowFormatted = timeFormat.format(Date())

        val eventsSummary = if (upcomingEvents.isEmpty()) {
            "No upcoming calendar events detected."
        } else {
            upcomingEvents.take(4).joinToString("; ") { ev ->
                val status = if (ev.isOngoing) "ONGOING NOW" else "starts at ${timeFormat.format(Date(ev.startTimeMillis))}"
                "${ev.title} ($status)"
            }
        }

        val remindersSummary = if (pendingReminders.isEmpty()) {
            "No pending reminders."
        } else {
            pendingReminders.take(4).joinToString("; ") { "${it.title} (${it.scheduledTimeText})" }
        }

        val webhookSummary = latestWebhook?.let {
            "Latest webhook from ${it.source}: \"${it.message}\" (mode ${it.mode})"
        } ?: "No recent webhook messages."

        val prompt = """
            Current local time: $nowFormatted
            Companion name: $buddyName
            Current mode: ${currentMode.name}
            Phone activity sensor: ${activity.activityLabel} (charging=${activity.isCharging}, battery=${activity.batteryPercent}%)
            Continuous focus time elapsed: $focusMinutesElapsed minutes
            Calendar: $eventsSummary
            Pending reminders: $remindersSummary
            Webhook inbox: $webhookSummary

            Give one timely, caring, playful recommendation for right now (for example: suggest a short break if focus >= 40m, lock into coding before the next meeting, vibe with music/video, or react to the latest webhook/meeting).
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryNudgeModel,
            fallback = fallbackNudgeModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty recommendation.")
        }

        val json = JSONObject(jsonString)
        val message = json.getString("message").trim()
        val mode = BuddyMode.fromRaw(json.optString("recommendedMode", currentMode.name))
        val actionLabel = json.optString("suggestedActionLabel", "Switch to ${mode.shortLabel}").trim()
        return SmartBuddyRecommendation(
            message = message,
            recommendedMode = mode,
            suggestedActionLabel = actionLabel
        )
    }

    suspend fun streamChatReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        contextSnapshot: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        val sdkHistory = historyMessages.takeLast(12).map { msg ->
            content(if (msg.isFromUser) "user" else "model") {
                text(msg.text)
            }
        }
        val augmentedPrompt = """
            [Desk context: $contextSnapshot]
            User says: $userPrompt
        """.trimIndent()

        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(augmentedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }
}
