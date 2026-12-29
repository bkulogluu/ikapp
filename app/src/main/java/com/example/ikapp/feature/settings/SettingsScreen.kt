package com.example.ikapp.feature.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.feature.pairing.BackendUrlDialog
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CityPresets
import com.example.ikapp.core.model.CoupleInfo
import com.example.ikapp.core.model.HapticStrength
import com.example.ikapp.core.model.MoodType
import com.example.ikapp.core.model.SecuritySettings
import com.example.ikapp.core.model.UserProfile
import com.example.ikapp.core.sync.PartnerLiveSyncService
import com.example.ikapp.ui.theme.DividerSoft
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.widget.IkappDistanceWidgetProvider
import com.example.ikapp.widget.IkappDoodleWidgetProvider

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
    var pickMyCity by remember { mutableStateOf(false) }
    var pickPartnerCity by remember { mutableStateOf(false) }
    var showUnpairConfirm by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var widgetMessage by remember { mutableStateOf<String?>(null) }
    var syncMessage by remember { mutableStateOf<String?>(null) }
    var notifTestMessage by remember { mutableStateOf<String?>(null) }
    var notifTestIsError by remember { mutableStateOf(false) }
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

    val foldable = LocalFoldableMetrics.current
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = foldable.maxContentWidth),
        contentPadding = PaddingValues(
            start = foldable.horizontalPadding,
            end = foldable.horizontalPadding,
            top = if (foldable.isCoverScreen) 8.dp else 12.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (foldable.isCoverScreen) 10.dp else 14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onNavigateBack,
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
                    Text(text = "Ayarlar & Gizlilik", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "Profil, konum, widget ve güvenlik tercihlerin",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Profil & Ruh Hali
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(PrimaryCoralSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium.copy(color = PrimaryCoral)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = user.displayName, style = MaterialTheme.typography.titleLarge)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Bağlantı kodu: ${couple.roomCode}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Surface(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("ikapp_code", couple.roomCode))
                                    android.widget.Toast.makeText(
                                        context,
                                        "Bağlantı kodu kopyalandı: ${couple.roomCode}",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = CircleShape,
                                color = PrimaryCoralSoft
                            ) {
                                Box(
                                    modifier = Modifier.padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = IkappIcons.Copy,
                                        contentDescription = "Kodu kopyala",
                                        tint = PrimaryCoral,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        if (!couple.partnerConnected) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ErrorRose.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    text = "${couple.partnerName} şu an oturumdan ayrıldı • Aynı kodla tekrar katılabilir",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = ErrorRose,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Şu anki ruh halin",
                        style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryCoralSoft
                        ) {
                            Text(
                                text = "${user.mood.emoji} ${user.mood.label}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PrimaryCoral,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Kaydır →",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = InkSecondary.copy(alpha = 0.75f)
                            )
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(MoodType.entries, key = { it.name }) { mood ->
                        val selected = user.mood == mood
                        Surface(
                            onClick = { onUpdateProfile(user.displayName, user.city, mood) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) PrimaryCoralSoft else SurfacePill,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryCoral else Color.White
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = mood.emoji,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = mood.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) PrimaryCoral else InkPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Konum & Mesafe (Manuel şehir seçimi — pil ve gizlilik dostu)
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Konum & Saat Farkı", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                SettingsRowItem(
                    title = "Senin şehrin",
                    subtitle = "${user.city.name}, ${user.city.country}",
                    icon = IkappIcons.Location,
                    onClick = { pickMyCity = true }
                )
                if (!isRemote) {
                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        title = "${couple.partnerName}'in şehri (önizleme)",
                        subtitle = "${couple.partnerCity.name}, ${couple.partnerCity.country}",
                        icon = IkappIcons.HeartOutline,
                        onClick = { pickPartnerCity = true }
                    )
                }
            }
        }

        // Cloudflare D1 Bulut Senkron
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Cloudflare D1 Senkron", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (isRemote) apiBaseUrl else "Şu an yerel demo modunda çalışıyor.",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    }
                    CategoryChipBadge(
                        label = if (isRemote) "Canlı" else "Yerel",
                        backgroundColor = if (isRemote) AccentMint else SurfacePill,
                        contentColor = if (isRemote) SuccessGreen else InkSecondary
                    )
                }
                if (syncError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = syncError,
                        style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose)
                    )
                } else if (syncMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = syncMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(color = SuccessGreen)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryPillButton(
                        text = if (isRemote) "URL Değiştir" else "D1 Bağla",
                        height = 44.dp,
                        onClick = { showServerDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    if (isRemote) {
                        CoralPillButton(
                            text = if (isSyncing) "Eşitleniyor..." else "Şimdi Eşitle",
                            height = 44.dp,
                            enabled = !isSyncing,
                            onClick = {
                                scope.launch {
                                    when (val res = onSyncNow()) {
                                        is RepoResult.Error -> syncMessage = null
                                        is RepoResult.Success -> syncMessage = "D1 ile eşitlendi!"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Ana Ekran Widget'ları & Bildirimler
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Ana Ekran Widget'ları", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Mesafe sayacı ve canlı çizim notlarını ana ekranına ekle.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    CategoryChipBadge(label = "Faz 1 & 2")
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoralPillButton(
                        text = "Mesafe Widget'ı",
                        leadingIcon = IkappIcons.Widget,
                        height = 46.dp,
                        onClick = {
                            IkappDistanceWidgetProvider.notifyAllWidgets(context)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val mgr = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, IkappDistanceWidgetProvider::class.java)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(provider, null, null)
                                    widgetMessage = "Mesafe widget ekleme isteği gönderildi!"
                                } else {
                                    widgetMessage = "Ana ekrana basılı tutup Widget'lar menüsünden ikapp'ı ekleyebilirsin."
                                }
                            } else {
                                widgetMessage = "Ana ekrana basılı tutup Widget'lar menüsünden ikapp'ı ekleyebilirsin."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryPillButton(
                        text = "Çizim Widget'ı",
                        leadingIcon = IkappIcons.Brush,
                        height = 46.dp,
                        onClick = {
                            IkappDoodleWidgetProvider.notifyAllWidgets(context)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val mgr = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, IkappDoodleWidgetProvider::class.java)
                                if (mgr.isRequestPinAppWidgetSupported) {
                                    mgr.requestPinAppWidget(provider, null, null)
                                    widgetMessage = "Çizim widget ekleme isteği gönderildi!"
                                } else {
                                    widgetMessage = "Ana ekrana basılı tutup Widget'lar menüsünden 'ikapp Çizim & Not'u ekleyebilirsin."
                                }
                            } else {
                                widgetMessage = "Ana ekrana basılı tutup Widget'lar menüsünden 'ikapp Çizim & Not'u ekleyebilirsin."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 10.dp))
                    SettingsRowItem(
                        title = "Anlık Bildirimler",
                        subtitle = if (notifGranted) "Aktif — dürtme, çizim ve fotoğraflar bildirilir" else "Açmak için dokun (Android 13+)",
                        icon = IkappIcons.Bell,
                        onClick = {
                            if (!notifGranted) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }
                if (widgetMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = widgetMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(color = SuccessGreen)
                    )
                }
            }
        }

        // Arka Plan & Anlık Bildirimler
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = IkappIcons.Bell,
                            contentDescription = null,
                            tint = PrimaryCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(text = "Arka Plan & Anlık Bildirimler", style = MaterialTheme.typography.titleMedium)
                    }
                    CategoryChipBadge(
                        label = if (serviceRunning) "Canlı ✓" else "Kapalı",
                        backgroundColor = if (serviceRunning) AccentMint else SurfacePill,
                        contentColor = if (serviceRunning) SuccessGreen else InkSecondary
                    )
                }

                Spacer(Modifier.height(10.dp))
                ToggleSettingRow(
                    title = "Canlı Arka Plan Bağlantısı",
                    subtitle = "Uygulama kapalıyken bile bildirim ve widget'ları anında yakalar",
                    checked = liveSyncEnabled,
                    onCheckedChange = onToggleLiveSync
                )

                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                SettingsRowItem(
                    title = "Bildirim İzni",
                    subtitle = if (notifGranted) "Aktif ✓" else "Kapalı — Açmak için dokun",
                    icon = IkappIcons.Bell,
                    onClick = {
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                SettingsRowItem(
                    title = "Pil Optimizasyonu",
                    subtitle = if (batteryUnrestricted) {
                        "Sınırsız ✓ (Arka planda kapanmaz)"
                    } else {
                        "Kısıtlı — Dokun ve Sınırsız Yap"
                    },
                    icon = IkappIcons.Shield,
                    onClick = {
                        HapticAndNotificationHelper.openBatteryOptimizationSettings(context)
                    }
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (notifTestMessage != null) {
                        Text(
                            text = notifTestMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (notifTestIsError) ErrorRose else SuccessGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    TextButton(
                        onClick = {
                            if (!HapticAndNotificationHelper.hasNotificationPermission(context)) {
                                notifTestIsError = true
                                notifTestMessage = "Önce bildirim iznini açmalısın."
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                return@TextButton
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
                        }
                    ) {
                        Text(
                            text = "Test Bildirimi",
                            style = MaterialTheme.typography.labelLarge.copy(color = PrimaryCoral)
                        )
                    }
                }
            }
        }

        // Kalp Atışı & Titreşim Ayarları
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = IkappIcons.Heart,
                            contentDescription = null,
                            tint = PrimaryCoral,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(text = "Kalp Atışı & Titreşim", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(onClick = onTestHaptic) {
                        Text(
                            text = "Test Et",
                            style = MaterialTheme.typography.labelLarge.copy(color = PrimaryCoral)
                        )
                    }
                }

                Text(
                    text = "Titreşim şiddeti",
                    style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HapticStrength.entries.forEach { strength ->
                        val selected = hapticStrength == strength
                        Surface(
                            onClick = { onSetHapticStrength(strength) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) PrimaryCoralSoft else SurfacePill,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = strength.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) PrimaryCoral else InkSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Gönderim aralığı (bekleme süresi)",
                    style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 5, 10, 15).forEach { seconds ->
                        val selected = nudgeCooldownSeconds == seconds
                        Surface(
                            onClick = { onSetNudgeCooldownSeconds(seconds) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) PrimaryCoralSoft else SurfacePill,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "$seconds sn",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) PrimaryCoral else InkSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Güvenlik & Uygulama İçi Kilit
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Shield,
                        contentDescription = null,
                        tint = PrimaryCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(text = "Güvenlik ve Gizlilik", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))

                ToggleSettingRow(
                    title = "PIN Kilidi",
                    subtitle = if (securitySettings.isLockEnabled) "Aktif — 30 sn sonra kilitlenir" else "Kapalı",
                    checked = securitySettings.isLockEnabled,
                    onCheckedChange = { enable ->
                        if (enable) onOpenPinSetup() else onDisableLock()
                    }
                )

                if (securitySettings.isLockEnabled) {
                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                    ToggleSettingRow(
                        title = "Biyometrik Kilit",
                        subtitle = if (canUseBiometrics) "Parmak izi / Yüz tanıma ile aç" else "Bu cihazda desteklenmiyor",
                        checked = securitySettings.isBiometricEnabled && canUseBiometrics,
                        enabled = canUseBiometrics,
                        onCheckedChange = onToggleBiometric
                    )
                    HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        title = "PIN Kodunu Değiştir",
                        subtitle = "4 haneli yeni kod belirle",
                        icon = IkappIcons.Key,
                        onClick = onOpenPinSetup
                    )
                }

                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                ToggleSettingRow(
                    title = "Ekran Görüntüsünü Engelle",
                    subtitle = "FLAG_SECURE ile özel anıları koru",
                    checked = securitySettings.isScreenshotBlocked,
                    onCheckedChange = onToggleScreenshotBlock
                )
            }
        }

        // Eşleşme ve Oturum
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryPillButton(
                    text = "Oturumdan Ayrıl",
                    onClick = { showUnpairConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(28.dp),
                    color = ErrorRose.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = IkappIcons.LogOut,
                            contentDescription = null,
                            tint = ErrorRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Kod Giriş Ekranına Dön",
                            style = MaterialTheme.typography.labelLarge.copy(color = ErrorRose)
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
                    "Ortak anılarınız ve verileriniz eşinde korunur. İstediğin zaman aynı ${couple.roomCode} kodu ile eşinin onayını alarak bu oturuma tekrar katılabilirsin.",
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

@Composable
private fun SettingsRowItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfacePill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryCoral,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(
            imageVector = IkappIcons.ChevronRight,
            contentDescription = null,
            tint = InkSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryCoral
            )
        )
    }
}

@Composable
private fun CityPickerDialog(
    title: String,
    selectedCity: CityPreset,
    onDismiss: () -> Unit,
    onSelect: (CityPreset) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = { Text(text = title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CityPresets.all, key = { it.name }) { city ->
                    val selected = city.name == selectedCity.name
                    Surface(
                        onClick = { onSelect(city) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = if (selected) PrimaryCoral else InkPrimary
                                    )
                                )
                                Text(
                                    text = "${city.country} • ${city.timezoneId}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = IkappIcons.Check,
                                    contentDescription = null,
                                    tint = PrimaryCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = InkSecondary)
            }
        }
    )
}
