package com.example.viewmodel

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BuddyAiService
import com.example.data.BuddyDataSource
import com.example.model.AiNudgeState
import com.example.model.BuddyMode
import com.example.model.BuddyReminder
import com.example.model.BuddySettings
import com.example.model.CalendarEventItem
import com.example.model.ChatMessage
import com.example.model.PhoneActivityState
import com.example.model.ReminderCategory
import com.example.model.WebhookEvent
import com.example.sensors.CalendarReader
import com.example.sensors.PhoneActivityMonitor
import com.example.webhook.IncomingWebhookPayload
import com.example.webhook.LocalWebhookServer
import com.example.webhook.WebhookServerState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "BuddyViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class FocusTimerState(
    val isRunning: Boolean = false,
    val isBreakSession: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val completedFocusMinutes: Int = 0
)

data class BuddyBubbleState(
    val title: String = "Hey! I'm awake on your desk",
    val body: String = "Tap my face anytime, connect your calendar, or beam a webhook from your laptop.",
    val badge: String = "LIVE",
    val actionLabel: String? = null,
    val actionMode: BuddyMode? = null
)

class BuddyViewModel(
    appContext: Context,
    private val repository: BuddyDataSource,
    private val aiService: BuddyAiService = BuddyAiService()
) : ViewModel() {

    val isPreviewMode: Boolean = repository.isPreviewMode

    private val context = appContext.applicationContext
    private val activityMonitor = PhoneActivityMonitor(context)
    private val calendarReader = CalendarReader(context)

    val remindersState: StateFlow<DataUiState<List<BuddyReminder>>> = repository.observeReminders()
        .map<List<BuddyReminder>, DataUiState<List<BuddyReminder>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Unable to sync reminders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val webhooksState: StateFlow<DataUiState<List<WebhookEvent>>> = repository.observeWebhooks()
        .map<List<WebhookEvent>, DataUiState<List<WebhookEvent>>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataUiState.Error(rootError.message ?: "Unable to sync webhooks"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val settingsState: StateFlow<BuddySettings> = repository.observeSettings()
        .map { it ?: BuddySettings() }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(BuddySettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BuddySettings()
        )

    val phoneActivity: StateFlow<PhoneActivityState> = activityMonitor.activityState

    private val _selectedMode = MutableStateFlow(BuddyMode.CHILL)
    val selectedMode: StateFlow<BuddyMode> = _selectedMode.asStateFlow()

    private val _manualModePinned = MutableStateFlow(false)
    val manualModePinned: StateFlow<Boolean> = _manualModePinned.asStateFlow()

    private val _calendarPermissionGranted = MutableStateFlow(calendarReader.hasCalendarPermission())
    val calendarPermissionGranted: StateFlow<Boolean> = _calendarPermissionGranted.asStateFlow()

    private val _calendarEvents = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val calendarEvents: StateFlow<List<CalendarEventItem>> = _calendarEvents.asStateFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val _bubbleState = MutableStateFlow(BuddyBubbleState())
    val bubbleState: StateFlow<BuddyBubbleState> = _bubbleState.asStateFlow()

    private val _aiNudgeState = MutableStateFlow(AiNudgeState())
    val aiNudgeState: StateFlow<AiNudgeState> = _aiNudgeState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isFromUser = false,
                text = "Hi! I'm your Android Buddy. Ask me when to take a break, plan a deep coding sprint, or check what's coming up on your desk!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var timerJob: Job? = null

    private val webhookServer = LocalWebhookServer(
        onWebhookReceived = { payload -> handleIncomingWebhook(payload) },
        currentModeProvider = { _selectedMode.value },
        secretProvider = { settingsState.value.webhookSecret }
    )
    val webhookServerState: StateFlow<WebhookServerState> = webhookServer.serverState

    init {
        activityMonitor.start()
        webhookServer.start(8765)

        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }

        // Sync saved mode + webhook port from cloud settings
        viewModelScope.launch {
            settingsState.collect { settings ->
                if (!_manualModePinned.value && phoneActivity.value.detectedMode == null) {
                    _selectedMode.value = settings.parsedMode()
                }
                val port = settings.webhookPort.toInt().coerceIn(1024, 65535)
                if (webhookServer.serverState.value.port != port && webhookServer.serverState.value.isRunning) {
                    webhookServer.start(port)
                }
                if (!_focusTimer.value.isRunning && !_focusTimer.value.isBreakSession) {
                    val configuredSec = settings.focusDurationMinutes.toInt().coerceIn(5, 120) * 60
                    if (_focusTimer.value.totalSeconds != configuredSec) {
                        _focusTimer.value = _focusTimer.value.copy(
                            remainingSeconds = configuredSec,
                            totalSeconds = configuredSec
                        )
                    }
                }
            }
        }

        // React automatically to live phone audio/video/call telemetry
        viewModelScope.launch {
            phoneActivity.collect { activity ->
                val settings = settingsState.value
                if (settings.autoDetectMedia && !_manualModePinned.value && !_focusTimer.value.isRunning) {
                    val detected = activity.detectedMode
                    if (detected != null) {
                        _selectedMode.value = detected
                        _bubbleState.value = BuddyBubbleState(
                            title = detected.displayName,
                            body = when (detected) {
                                BuddyMode.MUSIC -> "Ooh, good track! I've got my headphones on with you."
                                BuddyMode.VIDEO -> "Watch party mode! I'll keep things cozy while you watch."
                                BuddyMode.MEETING -> "Call detected — staying quiet and holding your desk."
                                else -> detected.statusLine
                            },
                            badge = "AUTO-SENSE"
                        )
                    } else {
                        val ongoingMeeting = _calendarEvents.value.any { it.isOngoing }
                        if (ongoingMeeting) {
                            _selectedMode.value = BuddyMode.MEETING
                        } else {
                            _selectedMode.value = settings.parsedMode()
                        }
                    }
                }
            }
        }

        if (_calendarPermissionGranted.value) {
            refreshCalendar()
        } else if (isPreviewMode) {
            seedSimulatedCalendar()
        }
    }

    private fun seedSimulatedCalendar() {
        val now = System.currentTimeMillis()
        _calendarEvents.value = listOf(
            CalendarEventItem(
                id = 9001L,
                title = "Design & Architecture Sync (Simulated)",
                startTimeMillis = now + 25 * 60_000L,
                endTimeMillis = now + 55 * 60_000L,
                location = "Desk Meet Room",
                isAllDay = false,
                isOngoing = false
            ),
            CalendarEventItem(
                id = 9002L,
                title = "Deep Work Block (Simulated)",
                startTimeMillis = now + 90 * 60_000L,
                endTimeMillis = now + 180 * 60_000L,
                location = "Headphones On",
                isAllDay = false,
                isOngoing = false
            )
        )
    }

    fun simulateScenario(scenario: String) {
        triggerGentleHaptic()
        when (scenario) {
            "music" -> {
                _manualModePinned.value = true
                _selectedMode.value = BuddyMode.MUSIC
                _bubbleState.value = BuddyBubbleState(
                    title = "Simulating • Music Playback",
                    body = "Jamming out to lo-fi synthwave! Watch me bob along with my headphones.",
                    badge = "SIMULATOR"
                )
            }
            "video" -> {
                _manualModePinned.value = true
                _selectedMode.value = BuddyMode.VIDEO
                _bubbleState.value = BuddyBubbleState(
                    title = "Simulating • Video Watch Party",
                    body = "Popcorn bucket ready! Munching along while you watch.",
                    badge = "SIMULATOR"
                )
            }
            "coding" -> {
                startCodingSprint()
                _bubbleState.value = BuddyBubbleState(
                    title = "Simulating • Deep Coding Focus",
                    body = "Typing away on my mini keyboard! 25m focus sprint active.",
                    badge = "SIMULATOR"
                )
            }
            "break" -> {
                startBreakTimer(5)
                _bubbleState.value = BuddyBubbleState(
                    title = "Simulating • Break Nudge",
                    body = "You've been coding for 45m! Stretch your arms and grab some warm tea.",
                    badge = "SIMULATOR"
                )
            }
            "meeting" -> {
                val now = System.currentTimeMillis()
                _calendarEvents.update { existing ->
                    listOf(
                        CalendarEventItem(
                            id = 9999L,
                            title = "Live Product Standup (Simulated)",
                            startTimeMillis = now - 5 * 60_000L,
                            endTimeMillis = now + 25 * 60_000L,
                            location = "Video Call",
                            isAllDay = false,
                            isOngoing = true
                        )
                    ) + existing.filterNot { it.id == 9999L }
                }
                selectMode(BuddyMode.MEETING, pinManual = true)
                _bubbleState.value = BuddyBubbleState(
                    title = "Simulating • Ongoing Meeting",
                    body = "Standup is live! Taking notes quietly on my clipboard.",
                    badge = "SIMULATOR"
                )
            }
            "webhook" -> {
                sendManualWebhook(
                    source = "GitHub CI (Simulated)",
                    message = "Deploy #108 succeeded! Time for a high-five and a 5m break.",
                    mode = BuddyMode.ALERT
                )
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun selectMode(mode: BuddyMode, pinManual: Boolean = true) {
        _manualModePinned.value = pinManual
        _selectedMode.value = mode
        _bubbleState.value = BuddyBubbleState(
            title = mode.displayName,
            body = mode.statusLine,
            badge = if (pinManual) "MANUAL" else "SYNCED"
        )
        viewModelScope.launch {
            val result = repository.updateActiveMode(mode)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to sync mode"
            }
        }
    }

    fun resumeAutoSense() {
        _manualModePinned.value = false
        activityMonitor.refreshNow()
        val detected = phoneActivity.value.detectedMode
        val ongoingMeeting = _calendarEvents.value.any { it.isOngoing }
        val nextMode = detected ?: if (ongoingMeeting) BuddyMode.MEETING else BuddyMode.CHILL
        _selectedMode.value = nextMode
        _bubbleState.value = BuddyBubbleState(
            title = "Auto-Sense Active",
            body = "I'll automatically react to your music, videos, calls, and calendar.",
            badge = "AUTO"
        )
    }

    fun onPokeBuddy() {
        triggerGentleHaptic()
        val mode = _selectedMode.value
        val nextMeeting = _calendarEvents.value.firstOrNull()
        val reply = when (mode) {
            BuddyMode.CODING -> listOf(
                "Clean code energy! Remember to unclench your jaw and blink.",
                "You're in the zone — want a quick 5-minute stretch after this sprint?",
                "Shipping great things! I'm guarding your focus."
            ).random()
            BuddyMode.MUSIC -> listOf(
                "Hehe! Head-bobbing along to your playlist!",
                "10/10 vibe check. Keep the tunes rolling!"
            ).random()
            BuddyMode.VIDEO -> listOf(
                "Ooh, what are we watching? Don't forget to hydrate!",
                "Cozy watch-party vibes right here on your desk."
            ).random()
            BuddyMode.BREAK -> listOf(
                "Yay break time! Roll your shoulders and look 20 feet away for 20 seconds.",
                "Grab some water — your brain will thank you in 5 minutes!"
            ).random()
            BuddyMode.MEETING -> "Shhh, I'm on quiet desk duty during your meeting."
            BuddyMode.ALERT -> "Got your ping! Tap Webhooks to inspect or acknowledge it."
            BuddyMode.CHILL -> {
                if (nextMeeting != null) {
                    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                    "Hehe! By the way, '${nextMeeting.title}' starts at ${fmt.format(Date(nextMeeting.startTimeMillis))}."
                } else {
                    listOf(
                        "Boop! Ready for a deep coding sprint or just chilling?",
                        "Hey desk buddy! Tap Smart Nudge if you want a Gemini recommendation.",
                        "All systems minty fresh! Send me a webhook anytime."
                    ).random()
                }
            }
        }
        _bubbleState.value = BuddyBubbleState(
            title = settingsState.value.buddyName,
            body = reply,
            badge = "INTERACT"
        )
    }

    fun onCalendarPermissionResult(granted: Boolean) {
        _calendarPermissionGranted.value = granted
        if (granted) {
            refreshCalendar()
        } else {
            _statusBanner.value = "Calendar access wasn't granted. You can enable it anytime."
        }
    }

    fun refreshCalendar() {
        val granted = calendarReader.hasCalendarPermission()
        _calendarPermissionGranted.value = granted
        if (!granted) return
        viewModelScope.launch {
            val events = calendarReader.loadUpcomingEvents(24L)
            _calendarEvents.value = events
            val ongoing = events.firstOrNull { it.isOngoing }
            if (ongoing != null && !_manualModePinned.value) {
                _selectedMode.value = BuddyMode.MEETING
                _bubbleState.value = BuddyBubbleState(
                    title = "In Calendar Event",
                    body = "${ongoing.title} is happening now. I'll stay calm on your desk.",
                    badge = "CALENDAR"
                )
            }
        }
    }

    fun toggleFocusTimer() {
        val current = _focusTimer.value
        if (current.isRunning) {
            timerJob?.cancel()
            _focusTimer.value = current.copy(isRunning = false)
        } else {
            startTimerCountdown(isBreak = current.isBreakSession, seconds = current.remainingSeconds)
        }
    }

    fun startCodingSprint() {
        val mins = settingsState.value.focusDurationMinutes.toInt().coerceIn(5, 120)
        selectMode(BuddyMode.CODING, pinManual = true)
        startTimerCountdown(isBreak = false, seconds = mins * 60)
    }

    fun startBreakTimer(minutes: Int = 5) {
        selectMode(BuddyMode.BREAK, pinManual = true)
        startTimerCountdown(isBreak = true, seconds = minutes * 60)
        _bubbleState.value = BuddyBubbleState(
            title = "Break Time!",
            body = "Step back, stretch your wrists, sip water, and rest your eyes for $minutes minutes.",
            badge = "WELLNESS"
        )
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        val mins = settingsState.value.focusDurationMinutes.toInt().coerceIn(5, 120)
        _focusTimer.value = FocusTimerState(
            isRunning = false,
            isBreakSession = false,
            remainingSeconds = mins * 60,
            totalSeconds = mins * 60,
            completedFocusMinutes = _focusTimer.value.completedFocusMinutes
        )
    }

    private fun startTimerCountdown(isBreak: Boolean, seconds: Int) {
        timerJob?.cancel()
        val safeSec = seconds.coerceAtLeast(60)
        _focusTimer.value = _focusTimer.value.copy(
            isRunning = true,
            isBreakSession = isBreak,
            remainingSeconds = safeSec,
            totalSeconds = if (_focusTimer.value.totalSeconds < safeSec) safeSec else _focusTimer.value.totalSeconds
        )
        timerJob = viewModelScope.launch {
            var tickCounter = 0
            while (_focusTimer.value.remainingSeconds > 0 && _focusTimer.value.isRunning) {
                delay(1000L)
                tickCounter++
                _focusTimer.update { st ->
                    val nextRem = (st.remainingSeconds - 1).coerceAtLeast(0)
                    val addMin = if (!st.isBreakSession && tickCounter % 60 == 0) 1 else 0
                    st.copy(
                        remainingSeconds = nextRem,
                        completedFocusMinutes = st.completedFocusMinutes + addMin
                    )
                }
            }
            if (_focusTimer.value.remainingSeconds == 0) {
                triggerGentleHaptic()
                if (isBreak) {
                    _focusTimer.update {
                        val defaultFocus = settingsState.value.focusDurationMinutes.toInt().coerceIn(5, 120) * 60
                        it.copy(
                            isRunning = false,
                            isBreakSession = false,
                            remainingSeconds = defaultFocus,
                            totalSeconds = defaultFocus
                        )
                    }
                    selectMode(BuddyMode.CHILL, pinManual = false)
                    _bubbleState.value = BuddyBubbleState(
                        title = "Refreshed & Ready!",
                        body = "Break finished! Ready to hop back into Deep Coding?",
                        badge = "TIMER",
                        actionLabel = "Start Coding",
                        actionMode = BuddyMode.CODING
                    )
                } else {
                    _focusTimer.update {
                        it.copy(isRunning = false, isBreakSession = true, remainingSeconds = 5 * 60, totalSeconds = 5 * 60)
                    }
                    selectMode(BuddyMode.BREAK, pinManual = true)
                    _bubbleState.value = BuddyBubbleState(
                        title = "Awesome Coding Sprint!",
                        body = "You crushed that block! Take a cute 5-minute stretch & hydration break.",
                        badge = "BREAK NUDGE",
                        actionLabel = "Start 5m Break",
                        actionMode = BuddyMode.BREAK
                    )
                }
            }
        }
    }

    fun requestSmartAiNudge() {
        viewModelScope.launch {
            _aiNudgeState.value = AiNudgeState(isLoading = true)
            try {
                val pendingReminders = (remindersState.value as? DataUiState.Success)
                    ?.data
                    ?.filter { !it.completed }
                    .orEmpty()
                val latestWebhook = (webhooksState.value as? DataUiState.Success)
                    ?.data
                    ?.firstOrNull { !it.acknowledged }

                val rec = aiService.generateContextNudge(
                    buddyName = settingsState.value.buddyName,
                    currentMode = _selectedMode.value,
                    activity = phoneActivity.value,
                    upcomingEvents = _calendarEvents.value,
                    pendingReminders = pendingReminders,
                    latestWebhook = latestWebhook,
                    focusMinutesElapsed = _focusTimer.value.completedFocusMinutes
                )
                _aiNudgeState.value = AiNudgeState(
                    isLoading = false,
                    message = rec.message,
                    recommendedMode = rec.recommendedMode,
                    error = null
                )
                _bubbleState.value = BuddyBubbleState(
                    title = "Gemini Desk Nudge",
                    body = rec.message,
                    badge = "AI",
                    actionLabel = rec.suggestedActionLabel,
                    actionMode = rec.recommendedMode
                )
                triggerGentleHaptic()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI nudge timed out", e)
                _aiNudgeState.value = AiNudgeState(
                    isLoading = false,
                    error = "Buddy AI timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI nudge failed", e)
                _aiNudgeState.value = AiNudgeState(
                    isLoading = false,
                    error = e.localizedMessage ?: "Couldn't reach Buddy AI right now."
                )
            }
        }
    }

    fun sendChatMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _isChatStreaming.value) return

        val historySnapshot = _chatMessages.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isFromUser = true,
            text = clean
        )
        val assistantMsgId = UUID.randomUUID().toString()
        _chatMessages.value = historySnapshot + userMsg
        _chatError.value = null
        _isChatStreaming.value = true

        viewModelScope.launch {
            try {
                val pendingCount = (remindersState.value as? DataUiState.Success)
                    ?.data?.count { !it.completed } ?: 0
                val nextEvent = _calendarEvents.value.firstOrNull()?.title ?: "None"
                val contextStr = "mode=${_selectedMode.value.displayName}, " +
                    "activity=${phoneActivity.value.activityLabel}, " +
                    "focusMinutesToday=${_focusTimer.value.completedFocusMinutes}, " +
                    "nextCalendarEvent=$nextEvent, pendingReminders=$pendingCount"

                var insertedPlaceholder = false
                val finalReply = aiService.streamChatReply(
                    historyMessages = historySnapshot,
                    userPrompt = clean,
                    contextSnapshot = contextStr,
                    onPartialUpdate = { partial ->
                        if (!insertedPlaceholder) {
                            insertedPlaceholder = true
                            _chatMessages.update { list ->
                                list + ChatMessage(
                                    id = assistantMsgId,
                                    isFromUser = false,
                                    text = partial
                                )
                            }
                        } else {
                            _chatMessages.update { list ->
                                list.map { msg ->
                                    if (msg.id == assistantMsgId) msg.copy(text = partial) else msg
                                }
                            }
                        }
                    }
                )
                if (finalReply.isBlank()) {
                    _chatError.value = "Android Buddy returned an empty reply."
                } else if (!insertedPlaceholder) {
                    _chatMessages.update { list ->
                        list + ChatMessage(
                            id = assistantMsgId,
                            isFromUser = false,
                            text = finalReply
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatError.value = "Reply timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to chat with Android Buddy."
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun toggleWebhookServer() {
        val current = webhookServer.serverState.value
        if (current.isRunning) {
            webhookServer.stop()
        } else {
            webhookServer.start(settingsState.value.webhookPort.toInt())
        }
    }

    fun sendManualWebhook(source: String, message: String, mode: BuddyMode) {
        val payload = IncomingWebhookPayload(
            source = source.trim().ifBlank { "Desk Trigger" }.take(60),
            message = message.trim().take(400),
            mode = mode
        )
        if (payload.message.isEmpty()) {
            _statusBanner.value = "Enter a webhook message first."
            return
        }
        handleIncomingWebhook(payload)
    }

    private fun handleIncomingWebhook(payload: IncomingWebhookPayload) {
        viewModelScope.launch {
            triggerGentleHaptic()
            _manualModePinned.value = true
            _selectedMode.value = payload.mode
            _bubbleState.value = BuddyBubbleState(
                title = "Webhook • ${payload.source}",
                body = payload.message,
                badge = payload.mode.shortLabel.uppercase()
            )
            val result = repository.addWebhookEvent(
                source = payload.source,
                message = payload.message,
                mode = payload.mode
            )
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Could not save webhook"
            }
        }
    }

    fun acknowledgeWebhook(webhookId: String) {
        viewModelScope.launch {
            val result = repository.acknowledgeWebhook(webhookId)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to acknowledge webhook"
            }
        }
    }

    fun deleteWebhook(webhookId: String) {
        viewModelScope.launch {
            val result = repository.deleteWebhook(webhookId)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to delete webhook"
            }
        }
    }

    fun addReminder(
        title: String,
        category: ReminderCategory,
        scheduledTimeText: String,
        intervalMinutes: Long
    ) {
        viewModelScope.launch {
            val result = repository.addReminder(
                title = title,
                category = category,
                scheduledTimeText = scheduledTimeText,
                intervalMinutes = intervalMinutes
            )
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to add reminder"
            }
        }
    }

    fun toggleReminder(reminder: BuddyReminder) {
        viewModelScope.launch {
            val result = repository.toggleReminderCompleted(reminder.id, !reminder.completed)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update reminder"
            }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            val result = repository.deleteReminder(reminderId)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to delete reminder"
            }
        }
    }

    fun saveSettings(
        buddyName: String,
        autoDetectMedia: Boolean,
        keepScreenAwake: Boolean,
        breakIntervalMinutes: Long,
        focusDurationMinutes: Long,
        webhookPort: Long,
        webhookSecret: String
    ) {
        viewModelScope.launch {
            val result = repository.saveSettings(
                buddyName = buddyName,
                activeMode = _selectedMode.value,
                autoDetectMedia = autoDetectMedia,
                keepScreenAwake = keepScreenAwake,
                breakIntervalMinutes = breakIntervalMinutes,
                focusDurationMinutes = focusDurationMinutes,
                webhookPort = webhookPort,
                webhookSecret = webhookSecret
            )
            if (result.isSuccess) {
                val safePort = webhookPort.toInt().coerceIn(1024, 65535)
                if (webhookServer.serverState.value.isRunning && webhookServer.serverState.value.port != safePort) {
                    webhookServer.start(safePort)
                }
                _statusBanner.value = "Desk settings synced!"
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save settings"
            }
        }
    }

    private fun triggerGentleHaptic() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(28L)
                }
            }
        } catch (_: Exception) {
            // Ignore haptic issues on devices without vibrator
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        activityMonitor.stop()
        webhookServer.stop()
    }
}
