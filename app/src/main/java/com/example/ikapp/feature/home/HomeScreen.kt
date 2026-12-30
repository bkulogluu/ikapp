package com.example.ikapp.feature.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.ikapp.core.data.HomeBentoLayoutPolicy
import com.example.ikapp.core.data.HomeDoodleShowcasePolicy
import com.example.ikapp.core.data.HomeLayoutBlock
import com.example.ikapp.core.data.HomePhotoShowcasePolicy
import com.example.ikapp.core.data.NudgeCooldownPolicy
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoupleAvatarIllustration
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.ProfileAvatarCircle
import com.example.ikapp.core.designsystem.SettingsCircleButton
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CoupleInfo
import com.example.ikapp.core.model.DailyCareState
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.DailyQuestionState
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.model.HomeCustomization
import com.example.ikapp.core.model.HomeSectionType
import com.example.ikapp.core.model.MealSlot
import com.example.ikapp.core.model.NudgeItem
import com.example.ikapp.core.model.TouchSyncState
import com.example.ikapp.core.model.UserProfile
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.feature.moments.MomentsSubTab
import com.example.ikapp.ui.theme.AccentLavender
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    user: UserProfile,
    couple: CoupleInfo,
    isRemoteMode: Boolean,
    primaryEvent: CountdownEvent?,
    todayQuestion: DailyQuestionState?,
    latestDoodle: DoodleItem?,
    dailyPhotos: List<DailyPhotoItem>,
    latestNudge: NudgeItem?,
    todayNudgeCount: Int,
    lastSentNudgeAtMillis: Long,
    nudgeCooldownSeconds: Int,
    incomingNudgeEvent: NudgeItem?,
    partnerTouchHolding: Boolean,
    todayCare: DailyCareState?,
    onToggleMeal: suspend (MealSlot) -> RepoResult<Unit>,
    onAddSnack: suspend () -> RepoResult<Unit>,
    onRemoveLastSnack: suspend () -> RepoResult<Unit>,
    onAddWater: suspend () -> RepoResult<Unit>,
    onRemoveLastWater: suspend () -> RepoResult<Unit>,
    onSimulatePartnerCare: () -> Unit,
    homeCustomization: HomeCustomization,
    onUpdateHomeCustomization: (HomeCustomization) -> Unit,
    onResetHomeCustomization: () -> Unit,
    onToggleDoodleFavorite: suspend (doodleId: String) -> RepoResult<Boolean>,
    onTogglePhotoFavorite: suspend (photoId: String) -> RepoResult<Boolean>,
    openTouchPadInitially: Boolean,
    onConsumeOpenTouchPad: () -> Unit,
    onSyncTouch: suspend (isHolding: Boolean, x: Float, y: Float) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onSendNudge: suspend (message: String, emoji: String) -> RepoResult<Unit>,
    onSimulatePartnerNudge: () -> Unit,
    onDismissIncomingNudge: () -> Unit,
    onOpenCountdown: () -> Unit,
    onOpenDailyQuestion: () -> Unit,
    onOpenMoments: (MomentsSubTab) -> Unit,
    onOpenSettings: () -> Unit,
    calendarEvents: List<CalendarEventItem> = emptyList(),
    countdownEvents: List<CountdownEvent> = emptyList(),
    calendarCustomization: CalendarCustomization = CalendarCustomization(),
    onOpenCalendar: () -> Unit = {},
    doodles: List<DoodleItem> = listOfNotNull(latestDoodle),
    modifier: Modifier = Modifier
) {
    val effectiveDoodles = remember(doodles, latestDoodle) {
        if (doodles.isNotEmpty()) doodles else listOfNotNull(latestDoodle)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var customNudgeMessage by remember { mutableStateOf("") }
    var sendingCustomNudge by remember { mutableStateOf(false) }
    var nudgeStatus by remember { mutableStateOf<String?>(null) }
    var nudgeIsError by remember { mutableStateOf(false) }
    var showTouchPad by remember { mutableStateOf(false) }
    var showMealWater by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var touchRevealOrigin by remember { mutableStateOf<Offset?>(null) }
    var mealWaterRevealOrigin by remember { mutableStateOf<Offset?>(null) }
    val sharedTouchState = rememberTouchPadSharedState(partnerTouchHolding)
    var hideBgBanner by remember { mutableStateOf(false) }

    val foldable = LocalFoldableMetrics.current
    val layoutBlocks = remember(homeCustomization, foldable.isCoverScreen) {
        HomeBentoLayoutPolicy.buildBlocks(
            customization = homeCustomization,
            allowMultiColumn = !foldable.isCoverScreen
        )
    }
    val effectiveCompact = homeCustomization.compactMode || foldable.isCoverScreen || foldable.isCompactHeight
    val themeAccent = Color(homeCustomization.themePreset.accentHex)
    val themeSoft = Color(homeCustomization.themePreset.softHex)
    val themeGradStart = Color(homeCustomization.themePreset.gradientStartHex)
    val themeGradEnd = Color(homeCustomization.themePreset.gradientEndHex)
    val sectionSpacing = when {
        foldable.isCoverScreen -> 8.dp
        effectiveCompact -> 10.dp
        else -> 14.dp
    }
    val cardPadding = when {
        foldable.isCoverScreen -> PaddingValues(12.dp)
        effectiveCompact -> PaddingValues(14.dp)
        else -> PaddingValues(18.dp)
    }

    LaunchedEffect(openTouchPadInitially) {
        if (openTouchPadInitially) {
            showTouchPad = true
            onConsumeOpenTouchPad()
        }
    }
    var notifGranted by remember {
        mutableStateOf(HapticAndNotificationHelper.hasNotificationPermission(context))
    }
    var batteryUnrestricted by remember {
        mutableStateOf(HapticAndNotificationHelper.isIgnoringBatteryOptimizations(context))
    }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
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

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val cooldownSec = NudgeCooldownPolicy.remainingCooldownSeconds(
        lastSentMillis = lastSentNudgeAtMillis,
        nowMillis = nowMillis,
        cooldownMs = nudgeCooldownSeconds * 1000L
    )

    val pulseTransition = rememberInfiniteTransition(label = "heartBeat")
    val heartScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val distanceKm = remember(user.city, couple.partnerCity) {
        IkappFormatters.calculateDistanceKm(
            user.city.latitude,
            user.city.longitude,
            couple.partnerCity.latitude,
            couple.partnerCity.longitude
        )
    }
    val timeDiff = remember(user.city, couple.partnerCity, nowMillis / 60_000L) {
        IkappFormatters.calculateTimeDifferenceLabel(
            user.city.timezoneId,
            couple.partnerCity.timezoneId,
            nowMillis
        )
    }
    val partnerLocalTime = remember(couple.partnerCity, nowMillis / 60_000L) {
        IkappFormatters.formatLocalTime(couple.partnerCity.timezoneId, nowMillis)
    }
    val daysTogether = ((nowMillis - (couple.anniversaryMillis ?: couple.pairedAtMillis)) / 86_400_000L)
        .coerceAtLeast(1L)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = foldable.maxContentWidth)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = foldable.horizontalPadding)
                .padding(
                    top = if (foldable.isCoverScreen) 8.dp else 12.dp,
                    bottom = foldable.bottomNavClearance
                ),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
        // Üst başlık
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.displayName} & ${couple.partnerName}",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Birlikte $daysTogether gün • $timeDiff",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showCustomizeDialog = true },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IkappIcons.Tune,
                            contentDescription = "Biz ekranını özelleştir",
                            tint = themeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                SettingsCircleButton(
                    onClick = onOpenSettings,
                    accentColor = themeAccent
                )
            }
        }

        // Eş oturumdan ayrıldıysa oda kodunu görünür tut ve kopyalama kolaylığı sağla
        if (!couple.partnerConnected) {
            Surface(
                onClick = {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("ikapp_code", couple.roomCode))
                    Toast.makeText(
                        context,
                        "Oda kodu kopyalandı: ${couple.roomCode}",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.88f),
                border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRose.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Key,
                        contentDescription = null,
                        tint = ErrorRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${couple.partnerName} şu an oturumdan ayrıldı",
                            style = MaterialTheme.typography.labelLarge.copy(color = InkPrimary)
                        )
                        Text(
                            text = "Kod: ${couple.roomCode} • Kopyalamak için dokun, eşin onayınla tekrar katılabilir",
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                    }
                    Icon(
                        imageVector = IkappIcons.Copy,
                        contentDescription = "Kodu kopyala",
                        tint = themeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Özel ilişki mottosu (kullanıcı belirlediyse)
        if (homeCustomization.customMotto.isNotBlank()) {
            Surface(
                onClick = { showCustomizeDialog = true },
                shape = RoundedCornerShape(20.dp),
                color = themeSoft.copy(alpha = 0.88f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Heart,
                        contentDescription = null,
                        tint = themeAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = homeCustomization.customMotto,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Arka plan / bildirim izni yardımcı şeridi
        if (isRemoteMode && !hideBgBanner && (!notifGranted || !batteryUnrestricted)) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PrimaryCoralSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                HapticAndNotificationHelper.openBatteryOptimizationSettings(context)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Bell,
                        contentDescription = null,
                        tint = PrimaryCoral,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = if (!notifGranted) {
                            "Bildirim izni kapalı — anlık uyarılar için izin ver"
                        } else {
                            "Arka planda kapanmaması için pil kısıtlamasını kapat"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Kapat",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = PrimaryCoral,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.clickable { hideBgBanner = true }
                    )
                }
            }
        }

        // Gelen partner dürtme kutlama şeridi
        AnimatedVisibility(
            visible = incomingNudgeEvent != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            incomingNudgeEvent?.let { n ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PrimaryCoral,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${n.emoji} ${n.senderName} sana dokundu!",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = n.message,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            )
                        }
                        TextButton(onClick = onDismissIncomingNudge) {
                            Text(
                                text = "Tamam",
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                            )
                        }
                    }
                }
            }
        }

        // Kullanıcının özelleştirdiği sıraya, Bento moduna ve görünürlüğe göre "Biz" blokları
        layoutBlocks.forEach { block ->
            when (block) {
                is HomeLayoutBlock.TwoColumnRow -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(sectionSpacing)
                    ) {
                        listOf(block.left, block.right).forEach { tileSection ->
                            when (tileSection) {
                                HomeSectionType.SECRET_TOUCH -> {
                                    TouchTogetherHomeCard(
                                        myName = user.displayName,
                                        partnerName = couple.partnerName,
                                        isRemoteMode = isRemoteMode,
                                        initialPartnerHolding = partnerTouchHolding,
                                        isActive = !showTouchPad,
                                        onSyncTouch = onSyncTouch,
                                        onPollTouch = onPollTouch,
                                        onExpand = { origin ->
                                            touchRevealOrigin = origin
                                            showTouchPad = true
                                        },
                                        sharedState = sharedTouchState,
                                        bentoTile = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HomeSectionType.MEAL_WATER -> {
                                    MealWaterHomeCard(
                                        myName = user.displayName,
                                        partnerName = couple.partnerName,
                                        todayCare = todayCare,
                                        onExpand = { origin ->
                                            mealWaterRevealOrigin = origin
                                            showMealWater = true
                                        },
                                        bentoTile = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HomeSectionType.COUNTDOWN -> {
                                    BentoCountdownTile(
                                        primaryEvent = primaryEvent,
                                        nowMillis = nowMillis,
                                        themeGradStart = themeGradStart,
                                        themeGradEnd = themeGradEnd,
                                        onOpenCountdown = onOpenCountdown,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HomeSectionType.DAILY_QUESTION -> {
                                    BentoDailyQuestionTile(
                                        todayQuestion = todayQuestion,
                                        partnerName = couple.partnerName,
                                        accentColor = themeAccent,
                                        onOpenDailyQuestion = onOpenDailyQuestion,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                else -> Unit
                            }
                        }
                    }
                }

                is HomeLayoutBlock.MergedMomentsShowcase -> {
                    HomeMergedMomentsCard(
                        defaultTab = block.defaultTab,
                        doodles = effectiveDoodles,
                        dailyPhotos = dailyPhotos,
                        partnerName = couple.partnerName,
                        cardPadding = cardPadding,
                        accentColor = themeAccent,
                        softColor = themeSoft,
                        onOpenMoments = onOpenMoments,
                        onToggleDoodleFavorite = { doodleId ->
                            scope.launch { onToggleDoodleFavorite(doodleId) }
                        },
                        onTogglePhotoFavorite = { photoId ->
                            scope.launch { onTogglePhotoFavorite(photoId) }
                        }
                    )
                }

                is HomeLayoutBlock.Single -> when (block.section) {
                    HomeSectionType.DISTANCE_HERO -> {
                        // Mesafe & Çift Durumu Hero Kartı
                        GlassCard(
                            cornerRadius = 30.dp,
                            contentPadding = cardPadding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                val heroAvatarSize = when {
                                    foldable.isCoverScreen -> 56.dp
                                    effectiveCompact -> 68.dp
                                    else -> 80.dp
                                }
                                if (homeCustomization.showProfileAvatars &&
                                    (user.avatarBase64 != null || couple.partnerAvatarBase64 != null)
                                ) {
                                    val circleSize = heroAvatarSize * 0.64f
                                    val overlapOffset = heroAvatarSize * 0.36f
                                    Box(
                                        modifier = Modifier
                                            .width(circleSize + overlapOffset)
                                            .height(circleSize),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        ProfileAvatarCircle(
                                            displayName = user.displayName,
                                            avatarBase64 = user.avatarBase64,
                                            size = circleSize,
                                            accentColor = themeAccent,
                                            softColor = themeSoft,
                                            borderColor = Color.White,
                                            borderWidth = 2.5.dp
                                        )
                                        ProfileAvatarCircle(
                                            displayName = couple.partnerName,
                                            avatarBase64 = couple.partnerAvatarBase64,
                                            size = circleSize,
                                            accentColor = themeAccent,
                                            softColor = themeSoft,
                                            borderColor = Color.White,
                                            borderWidth = 2.5.dp,
                                            modifier = Modifier.offset(x = overlapOffset)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(heroAvatarSize)
                                            .clip(CircleShape)
                                            .border(3.dp, Color.White, CircleShape)
                                    ) {
                                        CoupleAvatarIllustration()
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = IkappIcons.Location,
                                            contentDescription = null,
                                            tint = themeAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${user.city.name} ↔ ${couple.partnerCity.name}",
                                            style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = IkappFormatters.formatDistanceKm(distanceKm),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = when {
                                                foldable.isCoverScreen -> 24.sp
                                                effectiveCompact -> 27.sp
                                                else -> 31.sp
                                            }
                                        )
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${couple.partnerName} için yerel saat: $partnerLocalTime",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            if (homeCustomization.showStatusPillsInHero) {
                                Spacer(Modifier.height(if (effectiveCompact) 10.dp else 14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatusMiniPill(
                                        emoji = couple.partnerMood.emoji,
                                        label = couple.partnerName,
                                        value = couple.partnerMood.label,
                                        bg = themeSoft,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusMiniPill(
                                        emoji = user.mood.emoji,
                                        label = "Şarj & Hal",
                                        value = "${couple.partnerName} %${couple.partnerBattery}",
                                        bg = AccentMint,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                HomeSectionType.NUDGE -> {
                    // Faz 2 — "Seni Özledim" / Düşünüyorum Butonu Kartı
                    GlassCard(
                        cornerRadius = 28.dp,
                        contentPadding = cardPadding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (homeCustomization.compactMode) 56.dp else 64.dp)
                                    .scale(if (cooldownSec == 0) heartScale else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        if (cooldownSec == 0) {
                                            Brush.linearGradient(listOf(themeGradStart, themeGradEnd))
                                        } else {
                                            Brush.linearGradient(listOf(Color(0xFFE7D3DC), Color(0xFFE7D3DC)))
                                        }
                                    )
                                    .clickable(enabled = cooldownSec == 0) {
                                        scope.launch {
                                            when (val res = onSendNudge("Seni özledim", "💓")) {
                                                is RepoResult.Error -> {
                                                    nudgeIsError = true
                                                    nudgeStatus = res.message
                                                }
                                                is RepoResult.Success -> {
                                                    nudgeIsError = false
                                                    nudgeStatus = "${couple.partnerName}'e kalp atışı gönderildi 💓"
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (cooldownSec > 0) {
                                    Text(
                                        text = "${cooldownSec}s",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = InkSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                } else {
                                    Icon(
                                        imageVector = IkappIcons.Heart,
                                        contentDescription = "Seni özledim gönder",
                                        tint = Color.White,
                                        modifier = Modifier.size(if (homeCustomization.compactMode) 26.dp else 30.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = "Seni Özledim", style = MaterialTheme.typography.titleLarge)
                                    CategoryChipBadge(
                                        label = "Bugün $todayNudgeCount",
                                        backgroundColor = themeSoft,
                                        contentColor = themeAccent
                                    )
                                }
                                Text(
                                    text = if (latestNudge != null) {
                                        "Son: ${latestNudge.emoji} ${if (latestNudge.isMine) "Sen" else latestNudge.senderName} — ${latestNudge.message}"
                                    } else {
                                        "Tek dokunuşla kalp atışı titreşimi gönder."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(if (homeCustomization.compactMode) 8.dp else 12.dp))

                        // Hızlı dürtme çipleri
                        val quickNudges = listOf(
                            "Düşünüyorum" to "💭",
                            "Sarılasım geldi" to "🫂",
                            "İyi ki varsın" to "✨"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickNudges.forEach { (msg, emoji) ->
                                Surface(
                                    onClick = {
                                        if (cooldownSec > 0) return@Surface
                                        scope.launch {
                                            when (val res = onSendNudge(msg, emoji)) {
                                                is RepoResult.Error -> {
                                                    nudgeIsError = true
                                                    nudgeStatus = res.message
                                                }
                                                is RepoResult.Success -> {
                                                    nudgeIsError = false
                                                    nudgeStatus = "$emoji '$msg' gönderildi!"
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfacePill,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "$emoji $msg",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = InkPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(if (homeCustomization.compactMode) 8.dp else 10.dp))

                        // Özel mesaj yazarak gönderme
                        val canSendCustom = cooldownSec == 0 && customNudgeMessage.isNotBlank() && !sendingCustomNudge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PillTextField(
                                value = customNudgeMessage,
                                onValueChange = { if (it.length <= 80) customNudgeMessage = it },
                                placeholder = "Özel mesaj yaz...",
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val trimmed = customNudgeMessage.trim()
                                    if (!canSendCustom || trimmed.isEmpty()) return@Surface
                                    sendingCustomNudge = true
                                    scope.launch {
                                        when (val res = onSendNudge(trimmed, "💌")) {
                                            is RepoResult.Error -> {
                                                nudgeIsError = true
                                                nudgeStatus = res.message
                                            }
                                            is RepoResult.Success -> {
                                                customNudgeMessage = ""
                                                nudgeIsError = false
                                                nudgeStatus = "💌 '$trimmed' gönderildi!"
                                            }
                                        }
                                        sendingCustomNudge = false
                                    }
                                },
                                enabled = canSendCustom,
                                shape = CircleShape,
                                color = if (canSendCustom) themeAccent else Color(0xFFE7D3DC),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = IkappIcons.Send,
                                        contentDescription = "Özel mesaj gönder",
                                        tint = if (canSendCustom) Color.White else InkSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        if (nudgeStatus != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = nudgeStatus.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (nudgeIsError) ErrorRose else SuccessGreen
                                )
                            )
                        }

                        if (!isRemoteMode) {
                            TextButton(
                                onClick = onSimulatePartnerNudge,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(
                                    text = "Demo: ${couple.partnerName}'den dürtme al",
                                    style = MaterialTheme.typography.labelSmall.copy(color = themeAccent)
                                )
                            }
                        }
                    }
                }

                HomeSectionType.SECRET_TOUCH -> {
                    // Gizli Dokunuş — Minimal Easter-Egg Tılsımı (Dokununca Tüm Ekrana Yayılır)
                    TouchTogetherHomeCard(
                        myName = user.displayName,
                        partnerName = couple.partnerName,
                        isRemoteMode = isRemoteMode,
                        initialPartnerHolding = partnerTouchHolding,
                        isActive = !showTouchPad,
                        onSyncTouch = onSyncTouch,
                        onPollTouch = onPollTouch,
                        onExpand = { origin ->
                            touchRevealOrigin = origin
                            showTouchPad = true
                        },
                        sharedState = sharedTouchState
                    )
                }

                HomeSectionType.MEAL_WATER -> {
                    // Yemek & Su — Gizli Dokunuş ile birebir aynı büyütülebilir tılsım
                    MealWaterHomeCard(
                        myName = user.displayName,
                        partnerName = couple.partnerName,
                        todayCare = todayCare,
                        onExpand = { origin ->
                            mealWaterRevealOrigin = origin
                            showMealWater = true
                        }
                    )
                }

                HomeSectionType.COUNTDOWN -> {
                    // Birincil Akıllı Geri Sayım Kartı
                    GlassCard(
                        cornerRadius = 28.dp,
                        backgroundColor = Color.Transparent,
                        contentPadding = PaddingValues(0.dp),
                        onClick = onOpenCountdown,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(themeGradStart, themeGradEnd)
                                )
                            )
                    ) {
                        Column(modifier = Modifier.padding(if (effectiveCompact) 14.dp else 20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = IkappIcons.Calendar,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = primaryEvent?.title ?: "Bir Sonraki Buluşma",
                                        style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
                                    )
                                }
                                Text(
                                    text = primaryEvent?.let { IkappFormatters.formatShortDate(it.targetAtMillis) } ?: "Tarih ekle",
                                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.9f))
                                )
                            }

                            Spacer(Modifier.height(if (effectiveCompact) 10.dp else 14.dp))

                            if (primaryEvent != null) {
                                val b = IkappFormatters.formatCountdownBreakdown(primaryEvent.targetAtMillis, nowMillis)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (effectiveCompact) 6.dp else 8.dp)
                                ) {
                                    CountdownTile(value = b.days.toString(), label = "Gün", compact = effectiveCompact, modifier = Modifier.weight(1f))
                                    CountdownTile(value = "%02d".format(b.hours), label = "Saat", compact = effectiveCompact, modifier = Modifier.weight(1f))
                                    CountdownTile(value = "%02d".format(b.minutes), label = "Dk", compact = effectiveCompact, modifier = Modifier.weight(1f))
                                    CountdownTile(value = "%02d".format(b.seconds), label = "Sn", compact = effectiveCompact, modifier = Modifier.weight(1f))
                                }
                            } else {
                                Text(
                                    text = "İlk buluşma veya yıl dönümü tarihini eklemek için dokun.",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.95f))
                                )
                            }
                        }
                    }
                }

                HomeSectionType.DAILY_QUESTION -> {
                    // Günün Sorusu Kartı
                    GlassCard(
                        cornerRadius = 28.dp,
                        contentPadding = cardPadding,
                        onClick = onOpenDailyQuestion,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryChipBadge(
                                label = todayQuestion?.category ?: "Günün Sorusu",
                                backgroundColor = AccentLavender.copy(alpha = 0.65f),
                                contentColor = InkPrimary
                            )
                            val statusLabel = when {
                                todayQuestion?.isUnlocked == true -> "Kilidi Açıldı"
                                todayQuestion?.myAnswer != null -> "Eşin bekleniyor"
                                todayQuestion?.partnerHasAnswered == true -> "${couple.partnerName} yazdı!"
                                else -> "Cevapla"
                            }
                            val statusColor = if (todayQuestion?.isUnlocked == true) SuccessGreen else themeAccent
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (todayQuestion?.isUnlocked == true) IkappIcons.Unlock else IkappIcons.Lock,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(color = statusColor)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = todayQuestion?.questionText ?: "Bugünün sorusunu görmek için dokun.",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = when {
                                todayQuestion?.isUnlocked == true -> "İkinizin de cevabı açıldı, okumak için dokun →"
                                todayQuestion?.myAnswer != null -> "Cevabın kilitli. ${couple.partnerName} de yazınca açılacak."
                                else -> "Eşinin cevabını görmek için önce kendi cevabını yaz."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                HomeSectionType.LATEST_DOODLE -> {
                    HomeDoodleShowcaseCard(
                        doodles = effectiveDoodles,
                        partnerName = couple.partnerName,
                        compactMode = effectiveCompact,
                        cardPadding = cardPadding,
                        accentColor = themeAccent,
                        softColor = themeSoft,
                        onOpenDoodle = { onOpenMoments(MomentsSubTab.DOODLE) },
                        onToggleFavorite = { doodleId ->
                            scope.launch { onToggleDoodleFavorite(doodleId) }
                        }
                    )
                }

                HomeSectionType.DAILY_PHOTO -> {
                    HomeDailyPhotoShowcaseCard(
                        photos = dailyPhotos,
                        partnerName = couple.partnerName,
                        compactMode = effectiveCompact,
                        cardPadding = cardPadding,
                        accentColor = themeAccent,
                        softColor = themeSoft,
                        onOpenPhotos = { onOpenMoments(MomentsSubTab.PHOTO) },
                        onToggleFavorite = { photoId ->
                            scope.launch { onTogglePhotoFavorite(photoId) }
                        }
                    )
                }

                HomeSectionType.MINI_CALENDAR -> {
                    HomeMiniCalendarCard(
                        myName = user.displayName,
                        partnerName = couple.partnerName,
                        calendarEvents = calendarEvents,
                        countdownEvents = countdownEvents,
                        calendarCustomization = calendarCustomization,
                        compactMode = effectiveCompact,
                        themeAccent = themeAccent,
                        themeSoft = themeSoft,
                        onOpenCalendar = onOpenCalendar
                    )
                }

                HomeSectionType.QUICK_ACTIONS -> {
                    // Faz 2 Hızlı Erişim Kartları
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = IkappIcons.Brush,
                            title = "Çizim",
                            subtitle = if (latestDoodle != null) "Yeni çizim var" else "Karalama gönder",
                            accentColor = themeAccent,
                            softColor = themeSoft,
                            onClick = { onOpenMoments(MomentsSubTab.DOODLE) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            icon = IkappIcons.Camera,
                            title = "Fotoğraf",
                            subtitle = "Günün karesi",
                            accentColor = themeAccent,
                            softColor = themeSoft,
                            onClick = { onOpenMoments(MomentsSubTab.PHOTO) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            icon = IkappIcons.Mic,
                            title = "Sesli Not",
                            subtitle = "Zaman ayarlı",
                            accentColor = themeAccent,
                            softColor = themeSoft,
                            onClick = { onOpenMoments(MomentsSubTab.VOICE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                }
            }
        }

        // Alt kısımda ince "Biz Ekranını Özelleştir" kısayolu
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                onClick = { showCustomizeDialog = true },
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.78f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Tune,
                        contentDescription = null,
                        tint = themeAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Biz Ekranını Özelleştir",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
        }
    }

    if (showCustomizeDialog) {
        CustomizeHomeDialog(
            customization = homeCustomization,
            onUpdate = onUpdateHomeCustomization,
            onReset = onResetHomeCustomization,
            onDismiss = { showCustomizeDialog = false }
        )
    }

    if (showTouchPad) {
        TouchTogetherDialog(
            myName = user.displayName,
            partnerName = couple.partnerName,
            isRemoteMode = isRemoteMode,
            initialPartnerHolding = partnerTouchHolding,
            onSyncTouch = onSyncTouch,
            onPollTouch = onPollTouch,
            onDismiss = { showTouchPad = false },
            revealOrigin = touchRevealOrigin,
            sharedState = sharedTouchState
        )
    }

    if (showMealWater) {
        MealWaterDialog(
            myName = user.displayName,
            partnerName = couple.partnerName,
            isRemoteMode = isRemoteMode,
            todayCare = todayCare,
            onToggleMeal = onToggleMeal,
            onAddSnack = onAddSnack,
            onRemoveLastSnack = onRemoveLastSnack,
            onAddWater = onAddWater,
            onRemoveLastWater = onRemoveLastWater,
            onSimulatePartnerCare = onSimulatePartnerCare,
            onDismiss = { showMealWater = false },
            revealOrigin = mealWaterRevealOrigin
        )
    }
}

@Composable
private fun CountdownTile(
    value: String,
    label: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.22f))
            .padding(vertical = if (compact) 7.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            maxLines = 1,
            style = MaterialTheme.typography.headlineMedium.copy(
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 20.sp else 24.sp
            )
        )
        Text(
            text = label,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.9f))
        )
    }
}

@Composable
private fun StatusMiniPill(
    emoji: String,
    label: String,
    value: String,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = emoji, fontSize = 18.sp)
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color = PrimaryCoral,
    softColor: Color = PrimaryCoralSoft,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(softColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private sealed interface HomeDoodleSlide {
    data class Doodle(val item: DoodleItem) : HomeDoodleSlide
    data class Missing(val isMine: Boolean, val partnerName: String) : HomeDoodleSlide
}

@Composable
private fun HomeDoodleShowcaseCard(
    doodles: List<DoodleItem>,
    partnerName: String,
    compactMode: Boolean,
    cardPadding: PaddingValues,
    accentColor: Color,
    softColor: Color,
    onOpenDoodle: () -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val showcaseDoodles = remember(doodles) {
        HomeDoodleShowcasePolicy.selectCoupleShowcaseDoodles(doodles)
    }
    val slides = remember(showcaseDoodles, partnerName) {
        when {
            showcaseDoodles.isEmpty() -> emptyList()
            showcaseDoodles.size >= 2 -> showcaseDoodles.map { HomeDoodleSlide.Doodle(it) }
            else -> {
                val only = showcaseDoodles.first()
                listOf(
                    HomeDoodleSlide.Doodle(only),
                    HomeDoodleSlide.Missing(isMine = !only.isMine, partnerName = partnerName)
                )
            }
        }
    }
    val timeFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("tr-TR")) }
    val frameRatio = if (compactMode) 16f / 10f else 4f / 3f

    GlassCard(
        cornerRadius = 28.dp,
        contentPadding = cardPadding,
        onClick = onOpenDoodle,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (slides.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryChipBadge(
                    label = "Son Çizim",
                    backgroundColor = softColor,
                    contentColor = accentColor
                )
                Text(
                    text = "Çiz →",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfacePill)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = IkappIcons.Brush,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$partnerName için ilk karalamanı bırakmak için dokun 🎨",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { slides.size })
            val pagerScope = rememberCoroutineScope()
            val activeSlide = slides.getOrNull(pagerState.currentPage)
            val activeDoodle = (activeSlide as? HomeDoodleSlide.Doodle)?.item

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryChipBadge(
                        label = when {
                            activeDoodle == null -> "Son Çizim"
                            activeDoodle.isMine -> "Senin Çizimin"
                            else -> "${activeDoodle.senderName} çizdi"
                        },
                        backgroundColor = softColor,
                        contentColor = accentColor
                    )
                    activeDoodle?.let { item ->
                        Text(
                            text = timeFormatter.format(Date(item.createdAtMillis)),
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                    }
                }
                Text(
                    text = "Çiz →",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 10.dp))

            HorizontalPager(
                state = pagerState,
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { pageIndex ->
                when (val slide = slides[pageIndex]) {
                    is HomeDoodleSlide.Doodle -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HomeDoodleFrame(
                                doodle = slide.item,
                                badgeText = if (slide.item.isMine) "Sen" else slide.item.senderName,
                                aspectRatio = frameRatio,
                                accentColor = accentColor,
                                onToggleFavorite = { onToggleFavorite(slide.item.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (slide.item.note.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "“${slide.item.note}”",
                                    style = MaterialTheme.typography.titleMedium.copy(color = InkPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    is HomeDoodleSlide.Missing -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(frameRatio)
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfacePill)
                                .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Brush,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = if (slide.isMine) {
                                        "Sen henüz çizim bırakmadın"
                                    } else {
                                        "${slide.partnerName} henüz çizim bırakmadı"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (slide.isMine) {
                                        "İlk karalamanı çizmek için dokun 🎨"
                                    } else {
                                        "Çizdiğinde burada görünecek ♡"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (slides.size > 1) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.forEachIndexed { idx, _ ->
                        val selected = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(7.dp)
                                .width(if (selected) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (selected) accentColor else softColor)
                                .clickable {
                                    pagerScope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }
            }
        }
    }
}

private sealed interface HomePhotoSlide {
    data class Photo(val item: DailyPhotoItem) : HomePhotoSlide
    data class Missing(val isMine: Boolean, val partnerName: String) : HomePhotoSlide
}

@Composable
private fun HomeDailyPhotoShowcaseCard(
    photos: List<DailyPhotoItem>,
    partnerName: String,
    compactMode: Boolean,
    cardPadding: PaddingValues,
    accentColor: Color,
    softColor: Color,
    onOpenPhotos: () -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val todayKey = remember { IkappFormatters.formatDateKey() }
    val showcasePhotos = remember(photos) {
        HomePhotoShowcasePolicy.selectCoupleShowcasePhotos(photos)
    }
    val slides = remember(showcasePhotos, partnerName) {
        when {
            showcasePhotos.isEmpty() -> emptyList()
            showcasePhotos.size >= 2 -> showcasePhotos.map { HomePhotoSlide.Photo(it) }
            else -> {
                val only = showcasePhotos.first()
                listOf(
                    HomePhotoSlide.Photo(only),
                    HomePhotoSlide.Missing(isMine = !only.isMine, partnerName = partnerName)
                )
            }
        }
    }
    val timeFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("tr-TR")) }
    val frameRatio = if (compactMode) 16f / 10f else 4f / 3f

    GlassCard(
        cornerRadius = 28.dp,
        contentPadding = cardPadding,
        onClick = onOpenPhotos,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (slides.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryChipBadge(
                    label = "Günün Karesi",
                    backgroundColor = softColor,
                    contentColor = accentColor
                )
                Text(
                    text = "Paylaş →",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfacePill)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = IkappIcons.Camera,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$partnerName ile günün ilk anlık karesini paylaşmak için dokun 📸",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { slides.size })
            val pagerScope = rememberCoroutineScope()
            val activeSlide = slides.getOrNull(pagerState.currentPage)
            val activePhoto = (activeSlide as? HomePhotoSlide.Photo)?.item

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryChipBadge(
                        label = if (activePhoto?.dateKey == todayKey) {
                            "Günün Karesi"
                        } else if (activePhoto != null) {
                            "Son Fotoğraf"
                        } else {
                            "Günün Karesi"
                        },
                        backgroundColor = softColor,
                        contentColor = accentColor
                    )
                    activePhoto?.let { latest ->
                        Text(
                            text = timeFormatter.format(Date(latest.createdAtMillis)),
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                    }
                }
                Text(
                    text = "Paylaş →",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(Modifier.height(if (compactMode) 8.dp else 10.dp))

            HorizontalPager(
                state = pagerState,
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { pageIndex ->
                when (val slide = slides[pageIndex]) {
                    is HomePhotoSlide.Photo -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HomePhotoFrame(
                                photo = slide.item,
                                aspectRatio = frameRatio,
                                accentColor = accentColor,
                                onToggleFavorite = { onToggleFavorite(slide.item.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (slide.item.caption.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = slide.item.caption,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    is HomePhotoSlide.Missing -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(frameRatio)
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfacePill)
                                .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Camera,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = if (slide.isMine) {
                                        "Sen henüz fotoğraf paylaşmadın"
                                    } else {
                                        "${slide.partnerName} henüz fotoğraf paylaşmadı"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (slide.isMine) {
                                        "İlk kareni çekmek için dokun 📸"
                                    } else {
                                        "Paylaştığında burada görünecek ♡"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            if (slides.size > 1) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    slides.forEachIndexed { idx, _ ->
                        val selected = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(7.dp)
                                .width(if (selected) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (selected) accentColor else softColor)
                                .clickable {
                                    pagerScope.launch { pagerState.animateScrollToPage(idx) }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomePhotoFrame(
    photo: DailyPhotoItem,
    aspectRatio: Float,
    accentColor: Color,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp = remember(photo.id, photo.createdAtMillis) {
        MediaHelper.decodeBase64ToBitmap(photo.imageBase64)
    }
    val context = LocalContext.current
    val saveScope = rememberCoroutineScope()
    val savePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            saveScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    MediaHelper.saveBase64ImageToGallery(context, photo.imageBase64, "ikapp_${photo.dateKey}")
                }
                Toast.makeText(
                    context,
                    if (ok) "Fotoğraf galeriye kaydedildi ✓" else "Fotoğraf kaydedilemedi.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(context, "Kaydetmek için depolama izni gerekiyor.", Toast.LENGTH_SHORT).show()
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(20.dp))
            .background(SurfacePill)
            .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp))
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = photo.caption.ifBlank { "Günün karesi" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xAA1F1926),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = if (photo.isMine) "Sen" else photo.senderName,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        Surface(
            onClick = onToggleFavorite,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (photo.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                    contentDescription = if (photo.isFavorite) "Favoriden çıkar" else "Favorile",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Surface(
            onClick = {
                val needsLegacyPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                if (needsLegacyPerm) {
                    savePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    saveScope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            MediaHelper.saveBase64ImageToGallery(context, photo.imageBase64, "ikapp_${photo.dateKey}")
                        }
                        Toast.makeText(
                            context,
                            if (ok) "Fotoğraf galeriye kaydedildi ✓" else "Fotoğraf kaydedilemedi.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = IkappIcons.Download,
                    contentDescription = "Galeriye kaydet",
                    tint = InkPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
internal fun HomeDoodleFrame(
    doodle: DoodleItem,
    badgeText: String,
    aspectRatio: Float,
    accentColor: Color,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp = remember(doodle.id, doodle.createdAtMillis) {
        MediaHelper.decodeBase64ToBitmap(doodle.imageBase64)
    }
    val context = LocalContext.current
    val saveScope = rememberCoroutineScope()
    val savePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            saveScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    MediaHelper.saveBase64ImageToGallery(context, doodle.imageBase64, "ikapp_doodle")
                }
                Toast.makeText(
                    context,
                    if (ok) "Çizim galeriye kaydedildi ✓" else "Çizim kaydedilemedi.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            Toast.makeText(context, "Kaydetmek için depolama izni gerekiyor.", Toast.LENGTH_SHORT).show()
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(MediaHelper.DOODLE_BG_COLOR))
            .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp))
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = doodle.note.ifBlank { "Son çizim" },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xAA1F1926),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        Surface(
            onClick = onToggleFavorite,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (doodle.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                    contentDescription = if (doodle.isFavorite) "Favoriden çıkar" else "Favorile",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Surface(
            onClick = {
                val needsLegacyPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) != PackageManager.PERMISSION_GRANTED
                if (needsLegacyPerm) {
                    savePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    saveScope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            MediaHelper.saveBase64ImageToGallery(context, doodle.imageBase64, "ikapp_doodle")
                        }
                        Toast.makeText(
                            context,
                            if (ok) "Çizim galeriye kaydedildi ✓" else "Çizim kaydedilemedi.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = IkappIcons.Download,
                    contentDescription = "Galeriye kaydet",
                    tint = InkPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
