package com.example.ikapp.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ikapp.core.util.MediaHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CoupleInfo
import com.example.ikapp.core.model.HapticStrength
import com.example.ikapp.core.model.MoodType
import com.example.ikapp.core.model.SecuritySettings
import com.example.ikapp.core.model.UserProfile
import com.example.ikapp.core.sync.PartnerLiveSyncService
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.feature.pairing.BackendUrlDialog
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    user: UserProfile,
    couple: CoupleInfo,
    apiBaseUrl: String,
    isSyncing: Boolean,
    syncError: String?,
    securitySettings: SecuritySettings,
    canUseBiometrics: Boolean,
    hapticStrength: HapticStrength,
    nudgeCooldownSeconds: Int,
    liveSyncEnabled: Boolean,
    onSetHapticStrength: (HapticStrength) -> Unit,
    onSetNudgeCooldownSeconds: (Int) -> Unit,
    onToggleLiveSync: (Boolean) -> Unit,
    onTestHaptic: () -> Unit,
    onConfigureBackend: suspend (String) -> RepoResult<Unit>,
    onClearBackend: () -> Unit,
    onSyncNow: suspend () -> RepoResult<Unit>,
    onUpdateProfile: (name: String, city: CityPreset, mood: MoodType) -> Unit,
    onUpdateProfilePhoto: suspend (avatarBase64: String?) -> RepoResult<Unit>,
    onUpdatePartnerCity: (city: CityPreset) -> Unit,
    onOpenPinSetup: () -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleScreenshotBlock: (Boolean) -> Unit,
    onUnpair: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRemote = apiBaseUrl.isNotBlank()
    var currentPage by remember { mutableStateOf(SettingsPage.HOME) }
    var pickMyCity by remember { mutableStateOf(false) }
    var pickPartnerCity by remember { mutableStateOf(false) }
    var showUnpairConfirm by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var widgetMessage by remember { mutableStateOf<String?>(null) }
    var syncMessage by remember { mutableStateOf<String?>(null) }
    var notifTestMessage by remember { mutableStateOf<String?>(null) }
    var notifTestIsError by remember { mutableStateOf(false) }
    var isUpdatingPhoto by remember { mutableStateOf(false) }
    var photoStatusMessage by remember { mutableStateOf<String?>(null) }
    var photoStatusIsError by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val serviceRunning by PartnerLiveSyncService.isRunning.collectAsState()
    var notifGranted by remember {
        mutableStateOf(HapticAndNotificationHelper.hasNotificationPermission(context))
    }
    var batteryUnrestricted by remember {
        mutableStateOf(HapticAndNotificationHelper.isIgnoringBatteryOptimizations(context))
    }
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifGranted = HapticAndNotificationHelper.hasNotificationPermission(context)
                batteryUnrestricted = HapticAndNotificationHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    fun handlePickedAvatarUri(uri: Uri) {
        scope.launch {
            isUpdatingPhoto = true
            photoStatusMessage = null
            val base64 = withContext(Dispatchers.IO) {
                MediaHelper.uriToAvatarBase64(context, uri)
            }
            if (base64 == null) {
                photoStatusIsError = true
                photoStatusMessage = "Fotoğraf işlenemedi, lütfen başka bir görsel dene."
            } else {
                when (val res = onUpdateProfilePhoto(base64)) {
                    is RepoResult.Error -> {
                        photoStatusIsError = true
                        photoStatusMessage = res.message
                    }
                    is RepoResult.Success -> {
                        photoStatusIsError = false
                        photoStatusMessage = "Profil fotoğrafı güncellendi ✓"
                    }
                }
            }
            isUpdatingPhoto = false
        }
    }

    val avatarGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) handlePickedAvatarUri(uri)
    }

    val avatarCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            handlePickedAvatarUri(uri)
        }
    }

    fun openAvatarCameraInternal() {
        runCatching {
            val file = MediaHelper.createTempCaptureFile(context)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            pendingCameraUri = uri
            avatarCameraLauncher.launch(uri)
        }.onFailure {
            photoStatusIsError = true
            photoStatusMessage = "Kamera açılamadı. Galeriden seçmeyi deneyebilirsin."
        }
    }

    val avatarCameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openAvatarCameraInternal()
        } else {
            photoStatusIsError = true
            photoStatusMessage = "Kamera izni verilmedi. Galeriden fotoğraf seçebilirsin."
        }
    }

    fun handleRemoveAvatar() {
        scope.launch {
            isUpdatingPhoto = true
            photoStatusMessage = null
            when (val res = onUpdateProfilePhoto(null)) {
                is RepoResult.Error -> {
                    photoStatusIsError = true
                    photoStatusMessage = res.message
                }
                is RepoResult.Success -> {
                    photoStatusIsError = false
                    photoStatusMessage = "Profil fotoğrafı kaldırıldı"
                }
            }
            isUpdatingPhoto = false
        }
    }

    BackHandler(enabled = currentPage != SettingsPage.HOME) {
        currentPage = SettingsPage.HOME
    }

    val foldable = LocalFoldableMetrics.current
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = foldable.maxContentWidth)
        ) {
            // Sabit üst başlık (sayfa bazlı başlık + geri butonu)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = foldable.horizontalPadding,
                        end = foldable.horizontalPadding,
                        top = if (foldable.isCoverScreen) 8.dp else 12.dp,
                        bottom = 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        if (currentPage == SettingsPage.HOME) {
                            onNavigateBack()
                        } else {
                            currentPage = SettingsPage.HOME
                        }
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.9f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IkappIcons.ArrowBack,
                            contentDescription = "Geri",
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentPage.title,
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = currentPage.subtitle,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Yönlü kaydırma animasyonlu sayfa geçişi
            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    if (targetState != SettingsPage.HOME && initialState == SettingsPage.HOME) {
                        (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 4 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 4 } + fadeOut())
                    }
                },
                label = "settingsPages",
                modifier = Modifier.weight(1f)
            ) { page ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = foldable.horizontalPadding,
                        end = foldable.horizontalPadding,
                        top = 6.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = page.name) {
                        when (page) {
                            SettingsPage.HOME -> SettingsHomePage(
                                user = user,
                                couple = couple,
                                isRemote = isRemote,
                                serviceRunning = serviceRunning,
                                hapticStrength = hapticStrength,
                                securitySettings = securitySettings,
                                onOpenPage = { currentPage = it }
                            )

                            SettingsPage.PROFILE -> SettingsProfilePage(
                                user = user,
                                couple = couple,
                                isRemote = isRemote,
                                isUpdatingPhoto = isUpdatingPhoto,
                                photoStatusMessage = photoStatusMessage,
                                photoStatusIsError = photoStatusIsError,
                                onPickFromGallery = { avatarGalleryLauncher.launch("image/*") },
                                onTakePhoto = {
                                    val hasCam = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCam) {
                                        openAvatarCameraInternal()
                                    } else {
                                        avatarCameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                onRemovePhoto = { handleRemoveAvatar() },
                                onUpdateProfile = onUpdateProfile,
                                onOpenMyCityPicker = { pickMyCity = true },
                                onOpenPartnerCityPicker = { pickPartnerCity = true }
                            )

                            SettingsPage.NOTIFICATIONS -> SettingsNotificationsPage(
                                serviceRunning = serviceRunning,
                                liveSyncEnabled = liveSyncEnabled,
                                notifGranted = notifGranted,
                                batteryUnrestricted = batteryUnrestricted,
                                hapticStrength = hapticStrength,
                                nudgeCooldownSeconds = nudgeCooldownSeconds,
                                notifTestMessage = notifTestMessage,
                                notifTestIsError = notifTestIsError,
                                onToggleLiveSync = onToggleLiveSync,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onTestNotification = {
                                    if (!HapticAndNotificationHelper.hasNotificationPermission(context)) {
                                        notifTestIsError = true
                                        notifTestMessage = "Önce bildirim iznini açmalısın."
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        return@SettingsNotificationsPage
                                    }
                                    HapticAndNotificationHelper.triggerHeartbeatHaptic(context, hapticStrength)
                                    HapticAndNotificationHelper.showPartnerNotification(
                                        context = context,
                                        id = 49999,
                                        title = "ikapp Test Bildirimi 💓",
                                        body = "Anlık bildirimler ve titreşim sorunsuz çalışıyor!",
                                        openSection = HapticAndNotificationHelper.SECTION_HOME
                                    )
                                    notifTestIsError = false
                                    notifTestMessage = "Test bildirimi gönderildi!"
                                },
                                onSetHapticStrength = onSetHapticStrength,
                                onSetNudgeCooldownSeconds = onSetNudgeCooldownSeconds,
                                onTestHaptic = onTestHaptic
                            )

                            SettingsPage.WIDGETS_SYNC -> SettingsWidgetsSyncPage(
                                apiBaseUrl = apiBaseUrl,
                                isRemote = isRemote,
                                isSyncing = isSyncing,
                                syncError = syncError,
                                syncMessage = syncMessage,
                                notifGranted = notifGranted,
                                widgetMessage = widgetMessage,
                                onWidgetMessage = { widgetMessage = it },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenServerDialog = { showServerDialog = true },
                                onSyncNowClick = {
                                    scope.launch {
                                        when (onSyncNow()) {
                                            is RepoResult.Error -> syncMessage = null
                                            is RepoResult.Success -> syncMessage = "D1 ile eşitlendi!"
                                        }
                                    }
                                }
                            )

                            SettingsPage.SECURITY -> SettingsSecurityPage(
                                securitySettings = securitySettings,
                                canUseBiometrics = canUseBiometrics,
                                onOpenPinSetup = onOpenPinSetup,
                                onDisableLock = onDisableLock,
                                onToggleBiometric = onToggleBiometric,
                                onToggleScreenshotBlock = onToggleScreenshotBlock
                            )

                            SettingsPage.SESSION -> SettingsSessionPage(
                                couple = couple,
                                onRequestLeave = { showUnpairConfirm = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickMyCity) {
        CityPickerDialog(
            title = "Şehrini Seç",
            selectedCity = user.city,
            onDismiss = { pickMyCity = false },
            onSelect = {
                onUpdateProfile(user.displayName, it, user.mood)
                pickMyCity = false
            }
        )
    }

    if (pickPartnerCity) {
        CityPickerDialog(
            title = "${couple.partnerName}'in Şehrini Seç",
            selectedCity = couple.partnerCity,
            onDismiss = { pickPartnerCity = false },
            onSelect = {
                onUpdatePartnerCity(it)
                pickPartnerCity = false
            }
        )
    }

    if (showServerDialog) {
        BackendUrlDialog(
            currentUrl = apiBaseUrl,
            onDismiss = { showServerDialog = false },
            onSaveAndTest = onConfigureBackend,
            onUseOffline = {
                onClearBackend()
                showServerDialog = false
            }
        )
    }

    if (showUnpairConfirm) {
        AlertDialog(
            onDismissRequest = { showUnpairConfirm = false },
            containerColor = Color(0xFFFDF7FA),
            shape = RoundedCornerShape(26.dp),
            title = { Text("Oturumdan ayrılmak istediğine emin misin?") },
            text = {
                Text(
                    "Ortak anılarınız ve verileriniz eşinde korunur. İstediğin zaman aynı ${couple.roomCode} kodu ile eşinin onayını alarak bu oturuma tekrar katılabilirsin. Eşleştirme bitirilip 60 gün boyunca kullanılmayan hesapların verileri otomatik olarak silinir.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                CoralPillButton(
                    text = "Ayrıl",
                    height = 42.dp,
                    onClick = {
                        showUnpairConfirm = false
                        onUnpair()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showUnpairConfirm = false }) {
                    Text("Vazgeç", color = InkSecondary)
                }
            }
        )
    }
}
