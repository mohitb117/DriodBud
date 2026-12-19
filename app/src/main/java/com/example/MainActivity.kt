package com.example

import android.Manifest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Webhook
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BuddyDataSource
import com.example.data.BuddyRepository
import com.example.data.PreviewBuddyDataSource
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuddyChatScreen
import com.example.ui.screens.DeskBuddyScreen
import com.example.ui.screens.DeskSettingsDialog
import com.example.ui.screens.FullscreenDeskStandOverlay
import com.example.ui.screens.ScheduleAndRemindersScreen
import com.example.ui.screens.WebhooksScreen
import com.example.ui.theme.AndroidBuddyTheme
import com.example.viewmodel.BuddyViewModel
import com.example.viewmodel.DataUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class BuddyTab(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DESK("desk", R.string.nav_desk, Icons.Rounded.SentimentSatisfiedAlt, Icons.Outlined.SentimentSatisfied),
    DAY("day", R.string.nav_day, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    WEBHOOKS("webhooks", R.string.nav_webhooks, Icons.Rounded.Webhook, Icons.Outlined.Webhook),
    CHAT("chat", R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE UI, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            AndroidBuddyRoot(
                onKeepScreenOnChanged = { keepOn ->
                    if (keepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
            )
        }
    }
}

@Composable
private fun AndroidBuddyRoot(
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isPreviewMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isPreviewMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null && !isPreviewMode) {
        AndroidBuddyTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                AuthScreen(
                    onAuthSuccess = {
                        isPreviewMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onEnterPreviewSimulator = {
                        isPreviewMode = true
                    }
                )
            }
        }
    } else if (currentUser == null && isPreviewMode) {
        key("preview_simulator") {
            AuthenticatedBuddyApp(
                sessionKey = "preview_simulator",
                isPreviewMode = true,
                userEmail = null,
                onExitPreview = { isPreviewMode = false },
                onKeepScreenOnChanged = onKeepScreenOnChanged
            )
        }
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email
        key(uid) {
            AuthenticatedBuddyApp(
                sessionKey = uid,
                isPreviewMode = false,
                userEmail = email,
                onExitPreview = {},
                onKeepScreenOnChanged = onKeepScreenOnChanged
            )
        }
    }
}

@Composable
private fun AuthenticatedBuddyApp(
    sessionKey: String,
    isPreviewMode: Boolean,
    userEmail: String?,
    onExitPreview: () -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BuddyViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val dataSource: BuddyDataSource = if (isPreviewMode) {
                    PreviewBuddyDataSource()
                } else {
                    BuddyRepository(context.applicationContext)
                }
                BuddyViewModel(
                    appContext = context.applicationContext,
                    repository = dataSource
                )
            }
        }
    )

    val activeMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val manualModePinned by viewModel.manualModePinned.collectAsStateWithLifecycle()
    val phoneActivity by viewModel.phoneActivity.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val webhooksState by viewModel.webhooksState.collectAsStateWithLifecycle()
    val calendarGranted by viewModel.calendarPermissionGranted.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val bubbleState by viewModel.bubbleState.collectAsStateWithLifecycle()
    val aiNudgeState by viewModel.aiNudgeState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val webhookServerState by viewModel.webhookServerState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(BuddyTab.DESK) }
    var isDeskStandMode by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onCalendarPermissionResult(granted)
    }

    LaunchedEffect(settings.keepScreenAwake, isDeskStandMode) {
        onKeepScreenOnChanged(settings.keepScreenAwake || isDeskStandMode)
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // Back press on secondary tabs returns to Desk home tab
    BackHandler(enabled = currentTab != BuddyTab.DESK && !isDeskStandMode) {
        currentTab = BuddyTab.DESK
    }

    val unreadWebhookCount = (webhooksState as? DataUiState.Success)
        ?.data?.count { !it.acknowledged } ?: 0

    AndroidBuddyTheme(
        accentColor = activeMode.accentColor,
        accentContainer = activeMode.containerColor
    ) {
        if (isDeskStandMode) {
            FullscreenDeskStandOverlay(
                mode = activeMode,
                bubbleState = bubbleState,
                focusTimer = focusTimer,
                isSpeaking = aiNudgeState.isLoading,
                onPokeBuddy = viewModel::onPokeBuddy,
                onSelectMode = { viewModel.selectMode(it) },
                onRequestAiNudge = viewModel::requestSmartAiNudge,
                onExit = { isDeskStandMode = false }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                BuddyTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag("nav_${tab.routeId}"),
                                        icon = {
                                            NavIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                unreadWebhookCount = unreadWebhookCount
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                BuddyTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        modifier = Modifier.testTag("nav_${tab.routeId}"),
                                        icon = {
                                            NavIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                unreadWebhookCount = unreadWebhookCount
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (currentTab) {
                                BuddyTab.DESK -> DeskBuddyScreen(
                                    isPreviewMode = isPreviewMode,
                                    buddyName = settings.buddyName,
                                    activeMode = activeMode,
                                    manualModePinned = manualModePinned,
                                    phoneActivity = phoneActivity,
                                    bubbleState = bubbleState,
                                    aiNudgeState = aiNudgeState,
                                    focusTimer = focusTimer,
                                    calendarPermissionGranted = calendarGranted,
                                    upcomingEvents = calendarEvents,
                                    webhookServerState = webhookServerState,
                                    unreadWebhookCount = unreadWebhookCount,
                                    onPokeBuddy = viewModel::onPokeBuddy,
                                    onSelectMode = { viewModel.selectMode(it) },
                                    onResumeAutoSense = viewModel::resumeAutoSense,
                                    onSimulateScenario = viewModel::simulateScenario,
                                    onExitPreviewToSignIn = onExitPreview,
                                    onRequestAiNudge = viewModel::requestSmartAiNudge,
                                    onToggleFocusTimer = viewModel::toggleFocusTimer,
                                    onStartCodingSprint = viewModel::startCodingSprint,
                                    onStartBreakTimer = { viewModel.startBreakTimer(5) },
                                    onResetFocusTimer = viewModel::resetFocusTimer,
                                    onRequestCalendarPermission = {
                                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                    },
                                    onOpenDeskStand = { isDeskStandMode = true },
                                    onOpenChat = { currentTab = BuddyTab.CHAT },
                                    onOpenSettings = { showSettingsDialog = true }
                                )

                                BuddyTab.DAY -> ScheduleAndRemindersScreen(
                                    hasCalendarPermission = calendarGranted,
                                    calendarEvents = calendarEvents,
                                    remindersState = remindersState,
                                    onRequestCalendarPermission = {
                                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                    },
                                    onRefreshCalendar = viewModel::refreshCalendar,
                                    onAddReminder = viewModel::addReminder,
                                    onToggleReminder = viewModel::toggleReminder,
                                    onDeleteReminder = viewModel::deleteReminder
                                )

                                BuddyTab.WEBHOOKS -> WebhooksScreen(
                                    serverState = webhookServerState,
                                    webhookSecret = settings.webhookSecret,
                                    webhooksState = webhooksState,
                                    onToggleServer = viewModel::toggleWebhookServer,
                                    onSendManualWebhook = viewModel::sendManualWebhook,
                                    onAcknowledge = viewModel::acknowledgeWebhook,
                                    onDelete = viewModel::deleteWebhook,
                                    onCopiedMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )

                                BuddyTab.CHAT -> BuddyChatScreen(
                                    activeMode = activeMode,
                                    messages = chatMessages,
                                    isStreaming = isChatStreaming,
                                    chatError = chatError,
                                    onSendMessage = viewModel::sendChatMessage
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSettingsDialog) {
            DeskSettingsDialog(
                isPreviewMode = isPreviewMode,
                settings = settings,
                userEmail = userEmail,
                onDismiss = { showSettingsDialog = false },
                onSave = viewModel::saveSettings,
                onSignOut = {
                    showSettingsDialog = false
                    if (isPreviewMode) {
                        onExitPreview()
                    } else {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun NavIconWithBadge(
    tab: BuddyTab,
    selected: Boolean,
    unreadWebhookCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val label = stringResource(tab.labelRes)
    if (tab == BuddyTab.WEBHOOKS && unreadWebhookCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (unreadWebhookCount > 9) "9+" else unreadWebhookCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
