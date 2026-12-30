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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.model.IncomingRejoinRequest
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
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
import com.example.ikapp.feature.calendar.CalendarScreen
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
    COUNTDOWN("Sayaç", IkappIcons.Clock),
    CALENDAR("Takvim", IkappIcons.Calendar)
}

class MainActivity : ComponentActivity() {

    private lateinit var securityManager: SecurityManager
    private lateinit var repository: LocalIkappRepository
    private val pendingSection = mutableStateOf<String?>(null)
    private val resumeTick = mutableIntStateOf(0)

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
                    resumeTick = resumeTick.intValue,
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
        resumeTick.intValue += 1
    }
}

@Composable
private fun IkappRoot(
    repository: LocalIkappRepository,
    securityManager: SecurityManager,
    pendingSection: String?,
    resumeTick: Int,
    onConsumePendingSection: () -> Unit,
    onApplyScreenshotProtection: (Boolean) -> Unit
) {
    val state by repository.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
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
        showSettings = false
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
            HapticAndNotificationHelper.SECTION_CALENDAR -> {
                activeTab = MainTab.CALENDAR
            }
            HapticAndNotificationHelper.SECTION_REJOIN -> {
                activeTab = MainTab.HOME
                repository.syncNow()
            }
            HapticAndNotificationHelper.SECTION_HOME -> {
                activeTab = MainTab.HOME
            }
        }
        onConsumePendingSection()
    }

    // Uygulama bildirimden veya arka plandan öne geldiğinde anlık eşitleme yap
    LaunchedEffect(resumeTick, state.couple != null, state.isRemoteMode) {
        if (resumeTick > 0 && state.couple != null && state.isRemoteMode) {
            repository.syncNow()
        }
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
                pendingRejoinRequest = state.pendingRejoinRequest,
                onGenerateCode = repository::generatePairingCode,
                onRefreshCode = repository::refreshPairingCode,
                onJoinWithCode = repository::joinWithCode,
                onPollRejoinStatus = repository::pollRejoinStatus,
                onCancelRejoin = repository::cancelPendingRejoin,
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

            BackHandler(enabled = showSettings || activeTab != MainTab.HOME) {
                if (showSettings) {
                    showSettings = false
                } else {
                    activeTab = MainTab.HOME
                }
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
                                targetState = if (showSettings) "SETTINGS" else activeTab.name,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "mainRoute",
                                modifier = Modifier.fillMaxSize()
                            ) { route ->
                        if (route == "SETTINGS") {
                            SettingsScreen(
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
                                onUpdateProfilePhoto = repository::updateProfilePhoto,
                                onUpdatePartnerCity = repository::updatePartnerCityForPreview,
                                onOpenPinSetup = { showPinSetup = true },
                                onDisableLock = repository::disableLock,
                                onToggleBiometric = repository::setBiometricEnabled,
                                onToggleScreenshotBlock = { blocked ->
                                    repository.setScreenshotBlocked(blocked)
                                    onApplyScreenshotProtection(blocked)
                                },
                                onUnpair = {
                                    showSettings = false
                                    scope.launch { repository.unpair() }
                                },
                                onSignOut = {
                                    showSettings = false
                                    repository.resetSession()
                                },
                                onNavigateBack = { showSettings = false }
                            )
                        } else {
                            when (MainTab.entries.firstOrNull { it.name == route } ?: MainTab.HOME) {
                            MainTab.HOME -> HomeScreen(
                                user = user,
                                couple = couple,
                                isRemoteMode = state.isRemoteMode,
                                primaryEvent = primaryEvent,
                                todayQuestion = state.todayQuestion,
                                latestDoodle = state.latestDoodle,
                                doodles = state.doodles,
                                dailyPhotos = state.dailyPhotos,
                                latestNudge = state.latestNudge,
                                todayNudgeCount = state.todayNudgeCount,
                                lastSentNudgeAtMillis = state.lastSentNudgeAtMillis,
                                nudgeCooldownSeconds = state.nudgeCooldownSeconds,
                                incomingNudgeEvent = state.incomingNudgeEvent,
                                partnerTouchHolding = state.partnerTouchHolding,
                                todayCare = state.todayCare,
                                onToggleMeal = repository::toggleMealLogged,
                                onAddSnack = repository::addSnackIntake,
                                onRemoveLastSnack = repository::removeLastSnackIntake,
                                onAddWater = repository::addWaterIntake,
                                onRemoveLastWater = repository::removeLastWaterIntake,
                                onSimulatePartnerCare = repository::simulatePartnerCare,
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
                                calendarEvents = state.calendarEvents,
                                countdownEvents = state.countdownEvents,
                                calendarCustomization = state.calendarCustomization,
                                onOpenCalendar = { activeTab = MainTab.CALENDAR },
                                onOpenSettings = { showSettings = true }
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
                                onSimulatePartnerVoiceNote = repository::simulatePartnerVoiceNote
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
                                onSimulatePartnerCustomAnswer = repository::simulatePartnerCustomAnswer
                            )

                            MainTab.COUNTDOWN -> CountdownScreen(
                                events = state.countdownEvents,
                                onAddEvent = { title, type, targetMillis, endMillis, isPrimary, note ->
                                    scope.launch {
                                        repository.addCountdownEvent(title, type, targetMillis, endMillis, isPrimary, note)
                                    }
                                },
                                onSetPrimary = { eventId ->
                                    scope.launch { repository.setPrimaryCountdown(eventId) }
                                },
                                onDeleteEvent = { eventId ->
                                    scope.launch { repository.deleteCountdownEvent(eventId) }
                                }
                            )

                            MainTab.CALENDAR -> CalendarScreen(
                                myName = user.displayName,
                                partnerName = couple.partnerName,
                                calendarEvents = state.calendarEvents,
                                countdownEvents = state.countdownEvents,
                                customization = state.calendarCustomization,
                                isRemoteMode = state.isRemoteMode,
                                onUpdateCustomization = repository::updateCalendarCustomization,
                                onResetCustomization = repository::resetCalendarCustomization,
                                onAddEvent = { item ->
                                    scope.launch { repository.addCalendarEvent(item) }
                                },
                                onUpdateEvent = { item ->
                                    scope.launch { repository.updateCalendarEvent(item) }
                                },
                                onToggleCompleted = { eventId ->
                                    scope.launch { repository.toggleCalendarEventCompleted(eventId) }
                                },
                                onDeleteEvent = { eventId ->
                                    scope.launch { repository.deleteCalendarEvent(eventId) }
                                },
                                onAddCountdownEvent = { title, type, targetMillis, endMillis, isPrimary, note ->
                                    scope.launch {
                                        repository.addCountdownEvent(title, type, targetMillis, endMillis, isPrimary, note)
                                    }
                                }
                            )
                            }
                        }
                    }

                            if (!showSettings) {
                                FloatingBottomNavBar(
                                    activeTab = activeTab,
                                    onSelectTab = {
                                        showSettings = false
                                        activeTab = it
                                    },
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

                        val incomingRejoin = state.incomingRejoinRequest
                        if (incomingRejoin != null && !state.isLocked) {
                            RejoinApprovalDialog(
                                request = incomingRejoin,
                                roomCode = couple.roomCode,
                                onApprove = { repository.approveRejoinRequest(incomingRejoin.id) },
                                onReject = { repository.rejectRejoinRequest(incomingRejoin.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RejoinApprovalDialog(
    request: IncomingRejoinRequest,
    roomCode: String,
    onApprove: suspend () -> RepoResult<Unit>,
    onReject: suspend () -> RepoResult<Unit>
) {
    var busy by remember(request.id) { mutableStateOf(false) }
    var errorMsg by remember(request.id) { mutableStateOf<String?>(null) }
    var nowMillis by remember(request.id) { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(request.id) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMs = (request.expiresAtMillis - nowMillis).coerceAtLeast(0L)
    val cityInfo = if (request.cityName.isNotBlank()) " (${request.cityName})" else ""

    AlertDialog(
        onDismissRequest = {},
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(PrimaryCoralSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IkappIcons.Key,
                    contentDescription = null,
                    tint = PrimaryCoral,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = "Oturuma Giriş İsteği",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${request.displayName}$cityInfo, $roomCode kodlu ortak oturumunuza tekrar katılmak istiyor.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Kalan süre: ${IkappFormatters.formatMmSs(remainingMs)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PrimaryCoral,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                if (errorMsg != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(color = ErrorRose),
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            CoralPillButton(
                text = if (busy) "İşleniyor..." else "Onayla",
                height = 42.dp,
                enabled = !busy,
                onClick = {
                    busy = true
                    errorMsg = null
                    scope.launch {
                        when (val res = onApprove()) {
                            is RepoResult.Error -> {
                                errorMsg = res.message
                                busy = false
                            }
                            is RepoResult.Success -> {
                                busy = false
                            }
                        }
                    }
                }
            )
        },
        dismissButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    errorMsg = null
                    scope.launch {
                        when (val res = onReject()) {
                            is RepoResult.Error -> {
                                errorMsg = res.message
                                busy = false
                            }
                            is RepoResult.Success -> {
                                busy = false
                            }
                        }
                    }
                }
            ) {
                Text("Reddet", color = ErrorRose)
            }
        }
    )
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
