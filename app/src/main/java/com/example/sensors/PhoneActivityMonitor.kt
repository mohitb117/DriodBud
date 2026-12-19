package com.example.sensors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.model.BuddyMode
import com.example.model.PhoneActivityState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PhoneActivityMonitor(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _activityState = MutableStateFlow(PhoneActivityState())
    val activityState: StateFlow<PhoneActivityState> = _activityState.asStateFlow()

    private var isStarted = false
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            updateBatteryFromIntent(intent)
        }
    }

    fun start() {
        if (isStarted) return
        isStarted = true

        // Read initial battery/dock state
        val batteryIntent = context.registerReceiver(
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        if (batteryIntent != null) {
            updateBatteryFromIntent(batteryIntent)
        }

        // Register real AudioPlaybackCallback on API 26+ (zero special permissions required)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val callback = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                    evaluateAudioConfigs(configs)
                }
            }
            playbackCallback = callback
            audioManager.registerAudioPlaybackCallback(callback, Handler(Looper.getMainLooper()))
            evaluateAudioConfigs(audioManager.activePlaybackConfigurations)
        } else {
            refreshNow()
        }
    }

    fun refreshNow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            evaluateAudioConfigs(audioManager.activePlaybackConfigurations)
        } else {
            val inCall = audioManager.mode == AudioManager.MODE_IN_CALL ||
                audioManager.mode == AudioManager.MODE_IN_COMMUNICATION
            val musicActive = audioManager.isMusicActive
            _activityState.update { current ->
                when {
                    inCall -> current.copy(
                        detectedMode = BuddyMode.MEETING,
                        activityLabel = "Active call detected",
                        isInCall = true,
                        isAudioPlaying = false,
                        isVideoPlaying = false
                    )
                    musicActive -> current.copy(
                        detectedMode = BuddyMode.MUSIC,
                        activityLabel = "Listening to audio",
                        isAudioPlaying = true,
                        isVideoPlaying = false,
                        isInCall = false
                    )
                    else -> current.copy(
                        detectedMode = null,
                        activityLabel = if (current.isCharging) "Docked & charging on desk" else "Quiet on desk",
                        isAudioPlaying = false,
                        isVideoPlaying = false,
                        isInCall = false
                    )
                }
            }
        }
    }

    private fun evaluateAudioConfigs(configs: List<AudioPlaybackConfiguration>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val inCall = audioManager.mode == AudioManager.MODE_IN_CALL ||
            audioManager.mode == AudioManager.MODE_IN_COMMUNICATION ||
            configs.any {
                it.audioAttributes.usage == AudioAttributes.USAGE_VOICE_COMMUNICATION ||
                    it.audioAttributes.usage == AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING
            }

        val isVideo = configs.any {
            it.audioAttributes.contentType == AudioAttributes.CONTENT_TYPE_MOVIE ||
                it.audioAttributes.usage == AudioAttributes.USAGE_GAME
        }

        val isMusic = !isVideo && (
            configs.any {
                it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA ||
                    it.audioAttributes.contentType == AudioAttributes.CONTENT_TYPE_MUSIC ||
                    it.audioAttributes.contentType == AudioAttributes.CONTENT_TYPE_SPEECH
            } || audioManager.isMusicActive
            )

        _activityState.update { current ->
            when {
                inCall -> current.copy(
                    detectedMode = BuddyMode.MEETING,
                    activityLabel = "Voice call or meeting active",
                    isInCall = true,
                    isAudioPlaying = false,
                    isVideoPlaying = false
                )
                isVideo -> current.copy(
                    detectedMode = BuddyMode.VIDEO,
                    activityLabel = "Watching video together",
                    isVideoPlaying = true,
                    isAudioPlaying = true,
                    isInCall = false
                )
                isMusic -> current.copy(
                    detectedMode = BuddyMode.MUSIC,
                    activityLabel = "Listening to music together",
                    isAudioPlaying = true,
                    isVideoPlaying = false,
                    isInCall = false
                )
                else -> current.copy(
                    detectedMode = null,
                    activityLabel = if (current.isCharging) "Docked & charging on desk" else "Quiet on desk",
                    isAudioPlaying = false,
                    isVideoPlaying = false,
                    isInCall = false
                )
            }
        }
    }

    private fun updateBatteryFromIntent(intent: Intent) {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else 100

        _activityState.update { current ->
            val label = if (current.detectedMode == null) {
                if (isCharging) "Docked & charging on desk" else "Quiet on desk"
            } else {
                current.activityLabel
            }
            current.copy(
                isCharging = isCharging,
                batteryPercent = percent,
                activityLabel = label
            )
        }
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        try {
            context.unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver already unregistered
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            playbackCallback?.let { audioManager.unregisterAudioPlaybackCallback(it) }
            playbackCallback = null
        }
    }
}
