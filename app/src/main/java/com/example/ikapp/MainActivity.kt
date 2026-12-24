package com.example.ikapp

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ikapp.core.data.LocalIkappRepository
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.designsystem.computeFoldableMetrics
import com.example.ikapp.core.security.SecurityManager
import com.example.ikapp.core.sync.PartnerLiveSyncService
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.feature.applock.AppLockScreen
import com.example.ikapp.feature.applock.PinScreenMode
import com.example.ikapp.feature.countdown.CountdownScreen
import com.example.ikapp.feature.dailyquestion.DailyQuestionScreen
import com.example.ikapp.feature.home.HomeScreen
import com.example.ikapp.feature.moments.MomentsHubScreen
import com.example.ikapp.feature.moments.MomentsSubTab
import com.example.ikapp.feature.onboarding.OnboardingScreen
import com.example.ikapp.feature.pairing.PairingScreen
import com.example.ikapp.feature.settings.SettingsScreen
import com.example.ikapp.ui.theme.IkappTheme
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Biz", IkappIcons.Home),
    MOMENTS("Anlık", IkappIcons.Sparkles),
    QUESTION("Soru", IkappIcons.MessageHeart),
    COUNTDOWN("Sayaç", IkappIcons.Calendar),
    SETTINGS("Ayarlar", IkappIcons.Settings)
}

class MainActivity : ComponentActivity() {

    private lateinit var securityManager: SecurityManager
    private lateinit var repository: LocalIkappRepository
    private val pendingSection = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        HapticAndNotificationHelper.ensureNotificationChannel(applicationContext)
        securityManager = SecurityManager(applicationContext)
        repository = LocalIkappRepository(applicationContext, securityManager)
        securityManager.applyScreenshotProtection(
            this,
            securityManager.loadSettings().isScreenshotBlocked
        )
        pendingSection.value = intent?.getStringExtra(HapticAndNotificationHelper.EXTRA_OPEN_SECTION)

        setContent {
            IkappTheme {
                IkappRoot(
                    repository = repository,
                    securityManager = securityManager,
                    pendingSection = pendingSection.value,
                    onConsumePendingSection = { pendingSection.value = null },
                    onApplyScreenshotProtection = { blocked ->
                        securityManager.applyScreenshotProtection(this, blocked)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingSection.value = intent.getStringExtra(HapticAndNotificationHelper.EXTRA_OPEN_SECTION)
    }

    override fun onStop() {
        super.onStop()
        securityManager.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        PartnerLiveSyncService.startIfEligible(applicationContext)
        if (securityManager.shouldRelock()) {
            repository.lockApp()
        }
    }
}

@Composable
private fun IkappRoot(
    repository: LocalIkappRepository,
    securityManager: SecurityManager,
    pendingSection: String?,
    onConsumePendingSection: () -> Unit,
    onApplyScreenshotProtection: (Boolean) -> Unit
) {
    val state by repository.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var momentsSubTab by remember { mutableStateOf(MomentsSubTab.DOODLE) }
    var openTouchPadRequest by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    // Android 13+ üzerinde eşleşme tamamlanınca bildirim iznini bir kez otomatik iste
    LaunchedEffect(state.couple != null) {
        if (state.couple != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val prefs = context.getSharedPreferences(
                HapticAndNotificationHelper.PREFS_STATE,
                Context.MODE_PRIVATE
            )
            val alreadyPrompted = prefs.getBoolean("p2_notif_perm_prompted", false)
            if (!alreadyPrompted && !HapticAndNotificationHelper.hasNotificationPermission(context)) {
                prefs.edit().putBoolean("p2_notif_perm_prompted", true).apply()
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Widget veya bildirimden doğrudan ilgili bölüme geçiş
    LaunchedEffect(pendingSection, state.couple != null) {
        if (pendingSection == null || state.couple == null) return@LaunchedEffect
        when (pendingSection) {
            HapticAndNotificationHelper.SECTION_DOODLE -> {
                momentsSubTab = MomentsSubTab.DOODLE
                activeTab = MainTab.MOMENTS
            }
            HapticAndNotificationHelper.SECTION_PHOTO -> {
                momentsSubTab = MomentsSubTab.PHOTO
                activeTab = MainTab.MOMENTS
            }
            HapticAndNotificationHelper.SECTION_VOICE -> {
                momentsSubTab = MomentsSubTab.VOICE
                activeTab = MainTab.MOMENTS
            }
            HapticAndNotificationHelper.SECTION_QUESTION -> {
                activeTab = MainTab.QUESTION
            }
            HapticAndNotificationHelper.SECTION_TOUCH -> {
                activeTab = MainTab.HOME
                openTouchPadRequest = true
            }
            HapticAndNotificationHelper.SECTION_HOME -> {
                activeTab = MainTab.HOME
            }
        }
        onConsumePendingSection()
    }

    // Cloudflare D1 canlı moddayken otomatik arka plan eşitlemesi:
    // - Eşleşme beklenirken her 4 saniyede bir
    // - Eşleşmişken her 8 saniyede bir (dürtme/çizim tepkiselliği için)
    LaunchedEffect(
        state.apiBaseUrl,
        state.currentUser?.deviceToken,
        state.couple != null
    ) {
        val token = state.currentUser?.deviceToken.orEmpty()
        if (state.apiBaseUrl.isBlank() || token.isBlank()) return@LaunchedEffect
        val intervalMs = if (state.couple == null) 4_000L else 8_000L
        while (true) {
            repository.syncNow()
            delay(intervalMs)
        }
    }

    when {
        !state.hasSeenOnboarding -> {
            OnboardingScreen(onFinished = repository::completeOnboarding)
        }

        state.isLocked -> {
            AppLockScreen(
                mode = PinScreenMode.VERIFY,
                securityManager = securityManager,
                biometricEnabled = state.securitySettings.isBiometricEnabled,
                onVerifyPin = repository::verifyPin,
                onPinCreated = {},
                onUnlocked = repository::unlockApp
            )
        }

        showPinSetup -> {
            BackHandler { showPinSetup = false }
            AppLockScreen(
                mode = PinScreenMode.SETUP,
                securityManager = securityManager,
                biometricEnabled = false,
                onVerifyPin = { false },
                onPinCreated = { pin ->
                    repository.setupPin(pin)
                    showPinSetup = false
                },
                onUnlocked = {},
                onCancelSetup = { showPinSetup = false }
            )
        }

        state.couple == null -> {
            PairingScreen(
                initialName = state.currentUser?.displayName.orEmpty(),
                apiBaseUrl = state.apiBaseUrl,
                isSyncing = state.isSyncing,
                activeCode = state.activePairingCode,
                onGenerateCode = repository::generatePairingCode,
                onRefreshCode = repository::refreshPairingCode,
                onJoinWithCode = repository::joinWithCode,
                onConfigureBackend = repository::configureBackendUrl,
                onClearBackend = repository::clearBackendUrl,
                onDemoPair = { name -> repository.simulatePartnerPair(name, "Deniz") }
            )
        }

        else -> {
            val user = state.currentUser!!
            val couple = state.couple!!
            val primaryEvent = state.countdownEvents.firstOrNull { it.isPrimary }
                ?: state.countdownEvents.minByOrNull { it.targetAtMillis }

            BackHandler(enabled = activeTab != MainTab.HOME) {
                activeTab = MainTab.HOME
            }

            PastelGradientBackground {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    val foldableMetrics = remember(maxWidth, maxHeight) {
                        computeFoldableMetrics(
                            widthDp = maxWidth.value.toInt(),
                            heightDp = maxHeight.value.toInt()
                        )
                    }
                    CompositionLocalProvider(LocalFoldableMetrics provides foldableMetrics) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "mainTab",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                        when (tab) {
                            MainTab.HOME -> HomeScreen(
                                user = user,
                                couple = couple,
                                isRemoteMode = state.isRemoteMode,
                                primaryEvent = primaryEvent,
                                todayQuestion = state.todayQuestion,
                                latestDoodle = state.latestDoodle,
                                dailyPhotos = state.dailyPhotos,
                                latestNudge = state.latestNudge,
                                todayNudgeCount = state.todayNudgeCount,
                                lastSentNudgeAtMillis = state.lastSentNudgeAtMillis,
                                nudgeCooldownSeconds = state.nudgeCooldownSeconds,
                                incomingNudgeEvent = state.incomingNudgeEvent,
                                partnerTouchHolding = state.partnerTouchHolding,
                                homeCustomization = state.homeCustomization,
                                onUpdateHomeCustomization = repository::updateHomeCustomization,
                                onResetHomeCustomization = repository::resetHomeCustomization,
                                onToggleDoodleFavorite = repository::toggleDoodleFavorite,
                                onTogglePhotoFavorite = repository::togglePhotoFavorite,
                                openTouchPadInitially = openTouchPadRequest,
                                onConsumeOpenTouchPad = { openTouchPadRequest = false },
                                onSyncTouch = repository::syncTouchPresence,
                                onPollTouch = repository::pollTouchPresence,
                                onSendNudge = repository::sendNudge,
                                onSimulatePartnerNudge = repository::simulatePartnerNudge,
                                onDismissIncomingNudge = repository::dismissIncomingNudge,
                                onOpenCountdown = { activeTab = MainTab.COUNTDOWN },
                                onOpenDailyQuestion = { activeTab = MainTab.QUESTION },
                                onOpenMoments = { sub ->
                                    momentsSubTab = sub
                                    activeTab = MainTab.MOMENTS
                                },
                                onOpenSettings = { activeTab = MainTab.SETTINGS }
                            )

                            MainTab.MOMENTS -> MomentsHubScreen(
                                selectedTab = momentsSubTab,
                                onSelectTab = { momentsSubTab = it },
                                myName = user.displayName,
                                partnerName = couple.partnerName,
                                isRemoteMode = state.isRemoteMode,
                                latestDoodle = state.latestDoodle,
                                doodles = state.doodles,
                                dailyPhotos = state.dailyPhotos,
                                voiceNotes = state.voiceNotes,
                                onSendDoodle = repository::sendDoodle,
                                onToggleDoodleFavorite = repository::toggleDoodleFavorite,
                                onSimulatePartnerDoodle = repository::simulatePartnerDoodle,
                                onUploadDailyPhoto = repository::uploadDailyPhoto,
                                onTogglePhotoFavorite = repository::togglePhotoFavorite,
                                onSimulatePartnerPhoto = repository::simulatePartnerPhoto,
                                onUploadVoiceNote = repository::uploadVoiceNote,
                                onLoadVoiceNoteAudio = repository::loadVoiceNoteAudio,
                                onDeleteVoiceNote = repository::deleteVoiceNote,
                                onToggleVoiceNoteFavorite = repository::toggleVoiceNoteFavorite,
                                onSimulatePartnerVoiceNote = repository::simulatePartnerVoiceNote,
                                onOpenSettings = { activeTab = MainTab.SETTINGS }
                            )

                            MainTab.QUESTION -> DailyQuestionScreen(
                                myName = user.displayName,
                                partnerName = couple.partnerName,
                                isRemoteMode = state.isRemoteMode,
                                todayQuestion = state.todayQuestion,
                                history = state.questionHistory,
                                customQuestions = state.customQuestions,
                                onSubmitAnswer = repository::submitDailyAnswer,
                                onSimulatePartnerReply = repository::simulatePartnerDailyAnswer,
                                onCreateCustomQuestion = repository::createCustomQuestion,
                                onAnswerCustomQuestion = repository::submitCustomQuestionAnswer,
                                onDeleteCustomQuestion = repository::deleteCustomQuestion,
                                onSimulatePartnerCustomAnswer = repository::simulatePartnerCustomAnswer,
                                onOpenSettings = { activeTab = MainTab.SETTINGS }
                            )

                            MainTab.COUNTDOWN -> CountdownScreen(
                                events = state.countdownEvents,
                                onAddEvent = { title, type, targetMillis, isPrimary, note ->
                                    scope.launch {
                                        repository.addCountdownEvent(title, type, targetMillis, isPrimary, note)
                                    }
                                },
                                onSetPrimary = { eventId ->
                                    scope.launch { repository.setPrimaryCountdown(eventId) }
                                },
                                onDeleteEvent = { eventId ->
                                    scope.launch { repository.deleteCountdownEvent(eventId) }
                                },
                                onOpenSettings = { activeTab = MainTab.SETTINGS }
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                user = user,
                                couple = couple,
                                apiBaseUrl = state.apiBaseUrl,
                                isSyncing = state.isSyncing,
                                syncError = state.syncError,
                                securitySettings = state.securitySettings,
                                canUseBiometrics = securityManager.canUseBiometrics(),
                                hapticStrength = state.hapticStrength,
                                nudgeCooldownSeconds = state.nudgeCooldownSeconds,
                                liveSyncEnabled = state.liveSyncEnabled,
                                onSetHapticStrength = repository::setHapticStrength,
                                onSetNudgeCooldownSeconds = repository::setNudgeCooldownSeconds,
                                onToggleLiveSync = repository::setLiveSyncEnabled,
                                onTestHaptic = {
                                    HapticAndNotificationHelper.triggerHeartbeatHaptic(
                                        context,
                                        state.hapticStrength
                                    )
                                },
                                onConfigureBackend = repository::configureBackendUrl,
                                onClearBackend = repository::clearBackendUrl,
                                onSyncNow = repository::syncNow,
                                onUpdateProfile = { name, city, mood ->
                                    scope.launch { repository.updateProfile(name, city, mood) }
                                },
                                onUpdatePartnerCity = repository::updatePartnerCityForPreview,
                                onOpenPinSetup = { showPinSetup = true },
                                onDisableLock = repository::disableLock,
                                onToggleBiometric = repository::setBiometricEnabled,
                                onToggleScreenshotBlock = { blocked ->
                                    repository.setScreenshotBlocked(blocked)
                                    onApplyScreenshotProtection(blocked)
                                },
                                onUnpair = { scope.launch { repository.unpair() } },
                                onSignOut = repository::resetSession
                            )
                        }
                    }

                            FloatingBottomNavBar(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(
                                        horizontal = if (foldableMetrics.isCompactHeight) 10.dp else 16.dp,
                                        vertical = if (foldableMetrics.isCompactHeight) 6.dp else 14.dp
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomNavBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val foldable = LocalFoldableMetrics.current
    val compactNav = foldable.isCoverScreen || foldable.isCompactHeight
    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(32.dp), ambientColor = Color(0x28C88EA6)),
        shape = RoundedCornerShape(32.dp),
        color = Color(0xEEFFFFFF),
        border = BorderStroke(1.dp, Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (compactNav) 5.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (selected) PrimaryCoralSoft else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = if (compactNav) 6.dp else 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) PrimaryCoral else InkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    if (!compactNav) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) PrimaryCoral else InkSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
