package com.example.ikapp.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.data.TouchSyncPolicy
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.model.TouchSyncState
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MyCursorPrimary = Color(0xFFEF476F)
private val MyCursorLight = Color(0xFFFF758F)
private val PartnerCursorPrimary = Color(0xFF5B7CFA)
private val PartnerCursorLight = Color(0xFF8A70FF)
private val MatchedCrimson = Color(0xFFFF2E63)

/**
 * Ana ekran ve tam ekran arasında canlı parmak izi konumlarını koruyan ortak durum.
 */
@Stable
class TouchPadSharedState(initialPartnerHolding: Boolean) {
    var myHasPosition by mutableStateOf(false)
    var myX by mutableFloatStateOf(0.35f)
    var myY by mutableFloatStateOf(0.50f)
    var partnerHasPosition by mutableStateOf(initialPartnerHolding)
    var partnerHolding by mutableStateOf(initialPartnerHolding)
    var partnerX by mutableFloatStateOf(0.65f)
    var partnerY by mutableFloatStateOf(0.50f)
    var demoPartnerHolding by mutableStateOf(false)
    var demoPresetIndex by mutableIntStateOf(0)
}

@Composable
fun rememberTouchPadSharedState(initialPartnerHolding: Boolean): TouchPadSharedState {
    val state = remember { TouchPadSharedState(initialPartnerHolding) }
    LaunchedEffect(initialPartnerHolding) {
        if (initialPartnerHolding) {
            state.partnerHasPosition = true
            if (!state.partnerHolding) {
                state.partnerHolding = true
            }
        }
    }
    return state
}

/**
 * Ana ekranda tatlış, gizli bir easter-egg tılsımı gibi duran ultra minimal "Gizli Dokunuş" bileşeni.
 * Dokunulduğu noktadan tüm ekrana dairesel yayılma animasyonuyla açılır.
 */
@Composable
fun TouchTogetherHomeCard(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    initialPartnerHolding: Boolean,
    isActive: Boolean,
    onSyncTouch: suspend (isHolding: Boolean, x: Float, y: Float) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onExpand: (revealOrigin: Offset) -> Unit,
    sharedState: TouchPadSharedState = rememberTouchPadSharedState(initialPartnerHolding),
    bentoTile: Boolean = false,
    modifier: Modifier = Modifier
) {
    var charmCenterInWindow by remember { mutableStateOf(Offset.Unspecified) }

    // Ana ekranda beklerken hafif aralıklarla eşin içeride olup olmadığını kontrol et
    LaunchedEffect(isActive, isRemoteMode) {
        if (!isActive || !isRemoteMode) return@LaunchedEffect
        while (true) {
            when (val res = onPollTouch()) {
                is RepoResult.Success -> {
                    sharedState.partnerHolding = res.data.partnerHolding
                    if (res.data.partnerHasPosition || res.data.partnerHolding) {
                        sharedState.partnerHasPosition = true
                        sharedState.partnerX = res.data.partnerX
                        sharedState.partnerY = res.data.partnerY
                    }
                    if (!sharedState.myHasPosition && res.data.myHasPosition) {
                        sharedState.myHasPosition = true
                        sharedState.myX = res.data.myX
                        sharedState.myY = res.data.myY
                    }
                }
                is RepoResult.Error -> Unit
            }
            delay(2_200L)
        }
    }

    val partnerWaiting = if (isRemoteMode) sharedState.partnerHolding else sharedState.demoPartnerHolding

    val breathTransition = rememberInfiniteTransition(label = "easterEggBreath")
    val breathScale by breathTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (partnerWaiting) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (partnerWaiting) 750 else 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val glowAlpha by breathTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = if (partnerWaiting) 0.72f else 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (partnerWaiting) 750 else 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val pillShape = RoundedCornerShape(if (bentoTile) 24.dp else 30.dp)
    val borderBrush = Brush.linearGradient(
        colors = if (partnerWaiting) {
            listOf(MyCursorPrimary.copy(alpha = 0.75f), PartnerCursorPrimary.copy(alpha = 0.85f))
        } else {
            listOf(Color(0x55EF7479), Color(0x558A70FF))
        }
    )

    if (bentoTile) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .height(116.dp)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInWindow()
                    charmCenterInWindow = Offset(
                        x = pos.x + coords.size.width * 0.5f,
                        y = pos.y + coords.size.height * 0.5f
                    )
                }
                .clip(pillShape)
                .background(
                    Brush.linearGradient(
                        colors = if (partnerWaiting) {
                            listOf(Color(0xF5FFF0F5), Color(0xF5F1EDFF))
                        } else {
                            listOf(Color(0xE8FFFFFF), Color(0xEBFCF2F8), Color(0xEBF4F1FF))
                        }
                    )
                )
                .border(width = if (partnerWaiting) 1.6.dp else 1.dp, brush = borderBrush, shape = pillShape)
                .clickable { onExpand(charmCenterInWindow) }
                .padding(13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = (if (partnerWaiting) PartnerCursorPrimary else MyCursorPrimary).copy(alpha = glowAlpha * 0.35f),
                            radius = size.minDimension * 0.62f * breathScale
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(24.dp)
                            .scale(if (partnerWaiting) 1f else breathScale)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(MyCursorLight, MyCursorPrimary)))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IkappIcons.Fingerprint,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = 10f }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(24.dp)
                            .scale(if (partnerWaiting) breathScale else 1f)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IkappIcons.Fingerprint,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = -10f }
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (partnerWaiting) Color(0xFFEAE7FF) else PrimaryCoralSoft
                ) {
                    Text(
                        text = if (partnerWaiting) "Canlı" else "✦",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (partnerWaiting) PartnerCursorPrimary else PrimaryCoral,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "Gizli Dokunuş",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = if (partnerWaiting) "$partnerName bekliyor!" else "Dokun & buluş",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (partnerWaiting) PartnerCursorPrimary else InkSecondary,
                    fontWeight = if (partnerWaiting) FontWeight.SemiBold else FontWeight.Normal
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                charmCenterInWindow = Offset(
                    x = pos.x + coords.size.width * 0.5f,
                    y = pos.y + coords.size.height * 0.5f
                )
            }
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    colors = if (partnerWaiting) {
                        listOf(Color(0xF5FFF0F5), Color(0xF5F1EDFF))
                    } else {
                        listOf(Color(0xE8FFFFFF), Color(0xEBFCF2F8), Color(0xEBF4F1FF))
                    }
                )
            )
            .border(width = if (partnerWaiting) 1.6.dp else 1.dp, brush = borderBrush, shape = pillShape)
            .clickable { onExpand(charmCenterInWindow) }
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tatlı iç içe geçmiş iki mini parmak izi tılsımı
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                // Arkadaki yumuşak nefes alan hale
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = (if (partnerWaiting) PartnerCursorPrimary else MyCursorPrimary).copy(alpha = glowAlpha * 0.35f),
                        radius = size.minDimension * 0.62f * breathScale
                    )
                }
                // Mercan parmak izi (Sen)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(30.dp)
                        .scale(if (partnerWaiting) 1f else breathScale)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(MyCursorLight, MyCursorPrimary)))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.Fingerprint,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = 10f }
                    )
                }
                // Lavanta parmak izi (Eşin)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(30.dp)
                        .scale(if (partnerWaiting) breathScale else 1f)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.Fingerprint,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = -10f }
                    )
                }
                // Ortada minicik kalp ışıltısı
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.Heart,
                        contentDescription = null,
                        tint = if (partnerWaiting) MatchedCrimson else MyCursorPrimary,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }

            // Minimal, sevimli gizli metin
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Gizli Dokunuş",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = if (partnerWaiting) "✦ şimdi aktif" else "✦",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (partnerWaiting) PartnerCursorPrimary else PrimaryCoral,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
                Text(
                    text = if (partnerWaiting) {
                        "$partnerName içeride seni bekliyor — dokun ve buluş"
                    } else {
                        "$partnerName ile aynı noktada buluşmak için dokun"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = InkSecondary,
                        fontSize = 11.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Gizli portal açma noktası
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (partnerWaiting) {
                            Brush.linearGradient(listOf(MyCursorPrimary, PartnerCursorPrimary))
                        } else {
                            Brush.linearGradient(listOf(PrimaryCoralSoft, Color(0xFFEBE7FF)))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IkappIcons.Expand,
                    contentDescription = "Tam ekran aç",
                    tint = if (partnerWaiting) Color.White else PrimaryCoral,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Dairesel yayılma animasyonuyla (circular reveal) açılan, ekranın HER YERİNDE parmak
 * kaydırılabilen tam ekran parmak izi dokunma alanı.
 */
@Composable
fun TouchTogetherDialog(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    initialPartnerHolding: Boolean,
    onSyncTouch: suspend (isHolding: Boolean, x: Float, y: Float) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onDismiss: () -> Unit,
    revealOrigin: Offset? = null,
    sharedState: TouchPadSharedState = rememberTouchPadSharedState(initialPartnerHolding)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val foldable = LocalFoldableMetrics.current
    val outerInset = if (foldable.isCompactHeight) 6.dp else 10.dp
    val overlayInset = if (foldable.isCompactHeight) 10.dp else 14.dp

    // Dairesel yayılma & kapanma animasyonu (0f -> 1f açılış, 1f -> 0f kapanış)
    val revealAnim = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        revealAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
        )
    }

    fun closeWithSpreadBack() {
        if (isClosing) return
        isClosing = true
        HapticAndNotificationHelper.stopContinuousVibration(context)
        scope.launch {
            if (isRemoteMode && sharedState.myHasPosition) {
                launch { runCatching { onSyncTouch(false, sharedState.myX, sharedState.myY) } }
            }
            revealAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
            )
            onDismiss()
        }
    }

    var myHolding by remember { mutableStateOf(false) }
    var isLongEnoughHold by remember { mutableStateOf(false) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var matchedSeconds by remember { mutableIntStateOf(0) }
    var networkError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(myHolding) {
        if (myHolding) {
            delay(TouchSyncPolicy.HOLD_VIBRATION_DELAY_MS)
            isLongEnoughHold = true
        } else {
            isLongEnoughHold = false
        }
    }

    val demoTargets = remember {
        listOf(
            0.50f to 0.50f,
            0.26f to 0.28f,
            0.74f to 0.30f,
            0.72f to 0.72f,
            0.28f to 0.74f
        )
    }

    val myCursorVisible = sharedState.myHasPosition || myHolding
    val effectivePartnerHolding = if (isRemoteMode) sharedState.partnerHolding else sharedState.demoPartnerHolding
    val effectivePartnerVisible = if (isRemoteMode) {
        sharedState.partnerHasPosition || sharedState.partnerHolding
    } else {
        sharedState.demoPartnerHolding
    }
    val targetPartnerX = if (isRemoteMode) sharedState.partnerX else demoTargets[sharedState.demoPresetIndex].first
    val targetPartnerY = if (isRemoteMode) sharedState.partnerY else demoTargets[sharedState.demoPresetIndex].second

    val smoothPartnerX by animateFloatAsState(
        targetValue = targetPartnerX,
        animationSpec = tween(durationMillis = 165),
        label = "fullPartnerX"
    )
    val smoothPartnerY by animateFloatAsState(
        targetValue = targetPartnerY,
        animationSpec = tween(durationMillis = 165),
        label = "fullPartnerY"
    )

    // Sensör çakışması: tıklayıp bırakılsa bile son konumlarda görsel olarak aktif kalır
    val isSensorOverlapping = !isClosing && TouchSyncPolicy.areCursorsTouchingInViewport(
        myHolding = myCursorVisible,
        myX = sharedState.myX,
        myY = sharedState.myY,
        partnerHolding = effectivePartnerVisible,
        partnerX = smoothPartnerX,
        partnerY = smoothPartnerY,
        viewportWidth = viewportWidthPx.toFloat(),
        viewportHeight = viewportHeightPx.toFloat()
    )
    // Titreşim SADECE parmak basılı tutulurken ve sensörler çakışıyorken gerçekleşir
    val isVibrating = !isClosing && TouchSyncPolicy.shouldVibrateOnTouch(
        isHoldingLongEnough = isLongEnoughHold,
        isSensorOverlapping = isSensorOverlapping
    )

    val latestMyHolding by rememberUpdatedState(myHolding)
    val latestMyHasPosition by rememberUpdatedState(sharedState.myHasPosition)
    val latestMyX by rememberUpdatedState(sharedState.myX)
    val latestMyY by rememberUpdatedState(sharedState.myY)

    LaunchedEffect(myHolding) {
        if (myHolding) {
            if (isRemoteMode) {
                when (val res = onSyncTouch(true, latestMyX, latestMyY)) {
                    is RepoResult.Success -> {
                        sharedState.partnerHolding = res.data.partnerHolding
                        if (res.data.partnerHasPosition || res.data.partnerHolding) {
                            sharedState.partnerHasPosition = true
                            sharedState.partnerX = res.data.partnerX
                            sharedState.partnerY = res.data.partnerY
                        }
                        networkError = null
                    }
                    is RepoResult.Error -> networkError = res.message
                }
            }
        } else {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode && latestMyHasPosition) {
                onSyncTouch(false, latestMyX, latestMyY)
            }
        }
    }

    LaunchedEffect(isRemoteMode) {
        if (!isRemoteMode) return@LaunchedEffect
        var failCount = 0
        var lastSentX = -1f
        var lastSentY = -1f
        var lastSendAt = 0L

        while (true) {
            val holdingNow = latestMyHolding
            val now = System.currentTimeMillis()
            val curX = latestMyX
            val curY = latestMyY
            val movedEnough = TouchSyncPolicy.cursorDistance(curX, curY, lastSentX, lastSentY) >= 0.035f

            val shouldCall = if (holdingNow) {
                (now - lastSendAt) >= TouchSyncPolicy.ACTIVE_HOLD_HEARTBEAT_MS ||
                    (movedEnough && (now - lastSendAt) >= 120L)
            } else {
                (now - lastSendAt) >= TouchSyncPolicy.IDLE_POLL_MS
            }

            if (shouldCall) {
                lastSendAt = now
                val res = if (holdingNow) {
                    lastSentX = curX
                    lastSentY = curY
                    onSyncTouch(true, curX, curY)
                } else {
                    onPollTouch()
                }
                when (res) {
                    is RepoResult.Success -> {
                        failCount = 0
                        sharedState.partnerHolding = res.data.partnerHolding
                        if (res.data.partnerHasPosition || res.data.partnerHolding) {
                            sharedState.partnerHasPosition = true
                            sharedState.partnerX = res.data.partnerX
                            sharedState.partnerY = res.data.partnerY
                        }
                        if (!sharedState.myHasPosition && res.data.myHasPosition) {
                            sharedState.myHasPosition = true
                            sharedState.myX = res.data.myX
                            sharedState.myY = res.data.myY
                        }
                        networkError = null
                    }
                    is RepoResult.Error -> {
                        failCount++
                        if (failCount >= 3) {
                            sharedState.partnerHolding = false
                            networkError = "Bağlantı zayıf..."
                        }
                    }
                }
            }
            delay(if (holdingNow) 75L else 170L)
        }
    }

    // Kesintisiz güçlü titreşim SADECE basılı tutulurken ve algı daireleri çakışınca!
    LaunchedEffect(isVibrating) {
        if (isVibrating) {
            matchedSeconds = 0
            HapticAndNotificationHelper.startSyncedStrongVibration(context)
            while (true) {
                delay(1000L)
                matchedSeconds++
            }
        } else {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            matchedSeconds = 0
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode && latestMyHasPosition) {
                val rx = latestMyX
                val ry = latestMyY
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { onSyncTouch(false, rx, ry) }
                }
            }
        }
    }

    val waveTransition = rememberInfiniteTransition(label = "fullScreenTouchWave")
    val waveProgress by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isVibrating) 720 else 1900,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "fullWave"
    )
    val matchPulseScale by animateFloatAsState(
        targetValue = if (isVibrating) 1.15f else if (isSensorOverlapping) 1.07f else 1f,
        animationSpec = tween(150),
        label = "fullPulse"
    )
    val bgTint by animateColorAsState(
        targetValue = when {
            isVibrating -> Color(0x30FF2E63)
            isSensorOverlapping -> Color(0x16FF2E63)
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "matchBgTint"
    )
    val frameBorderColor by animateColorAsState(
        targetValue = when {
            isVibrating -> MatchedCrimson
            isSensorOverlapping -> MatchedCrimson.copy(alpha = 0.72f)
            effectivePartnerVisible -> PartnerCursorPrimary.copy(alpha = if (effectivePartnerHolding) 0.85f else 0.58f)
            myCursorVisible -> MyCursorPrimary.copy(alpha = if (myHolding) 0.82f else 0.58f)
            else -> Color(0xFFA77898)
        },
        animationSpec = tween(220),
        label = "frameBorder"
    )

    val revealProgress = revealAnim.value
    val contentScale = 0.88f + 0.12f * revealProgress

    Dialog(
        onDismissRequest = { closeWithSpreadBack() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(dialogWindow) {
            dialogWindow?.setDimAmount(0f)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Dairesel yayılma (circular reveal) + yayılan ışık halkası
                .drawWithContent {
                    val center = if (revealOrigin != null && revealOrigin != Offset.Unspecified) {
                        Offset(
                            x = revealOrigin.x.coerceIn(0f, size.width),
                            y = revealOrigin.y.coerceIn(0f, size.height)
                        )
                    } else {
                        Offset(size.width / 2f, size.height / 2f)
                    }
                    val maxDistX = max(center.x, size.width - center.x)
                    val maxDistY = max(center.y, size.height - center.y)
                    val maxRadius = hypot(maxDistX, maxDistY) + 24f
                    val currentRadius = (maxRadius * revealProgress).coerceAtLeast(1f)

                    val revealPath = Path().apply {
                        addOval(
                            Rect(
                                left = center.x - currentRadius,
                                top = center.y - currentRadius,
                                right = center.x + currentRadius,
                                bottom = center.y + currentRadius
                            )
                        )
                    }
                    clipPath(revealPath) {
                        this@drawWithContent.drawContent()
                    }
                    if (revealProgress in 0.02f..0.98f) {
                        val edgeAlpha = (1f - revealProgress) * 0.72f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MyCursorPrimary.copy(alpha = edgeAlpha),
                                    PartnerCursorPrimary.copy(alpha = edgeAlpha * 0.7f)
                                ),
                                center = center,
                                radius = currentRadius
                            ),
                            radius = currentRadius,
                            center = center,
                            style = Stroke(width = 14f)
                        )
                    }
                }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFECD6E5),
                            Color(0xFFE7CCE0),
                            Color(0xFFDDD1EC)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(outerInset)
        ) {
            val touchSurfaceShape = RoundedCornerShape(if (foldable.isCompactHeight) 22.dp else 28.dp)
            // TÜM EKRAN BOYUNCA SERBEST KAYDIRMA YÜZEYİ
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                        alpha = (revealProgress * 1.4f).coerceIn(0f, 1f)
                    }
                    .clip(touchSurfaceShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFF4F8),
                                Color(0xFFFDEAF4),
                                Color(0xFFF1ECFE)
                            )
                        )
                    )
                    .background(bgTint)
                    .border(
                        width = if (isVibrating) 3.dp else if (isSensorOverlapping) 2.6.dp else 2.2.dp,
                        color = frameBorderColor,
                        shape = touchSurfaceShape
                    )
                    .onSizeChanged { sz ->
                        viewportWidthPx = sz.width
                        viewportHeightPx = sz.height
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            sharedState.myHasPosition = true
                            sharedState.myX = (down.position.x / w).coerceIn(0f, 1f)
                            sharedState.myY = (down.position.y / h).coerceIn(0f, 1f)
                            down.consume()
                            myHolding = true
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull { it.pressed }
                                    if (change == null || !change.pressed) {
                                        break
                                    }
                                    sharedState.myX = (change.position.x / w).coerceIn(0f, 1f)
                                    sharedState.myY = (change.position.y / h).coerceIn(0f, 1f)
                                    change.consume()
                                }
                            } finally {
                                myHolding = false
                            }
                        }
                    }
            ) {
                val minDimPx = minOf(viewportWidthPx, viewportHeightPx).coerceAtLeast(1)
                val minDimDp = with(density) { minDimPx.toDp() }
                val cursorBadgeDp = (minDimDp * TouchSyncPolicy.CURSOR_BADGE_RATIO).coerceIn(32.dp, 64.dp)
                val cursorWrapWidthDp = maxOf(cursorBadgeDp, 108.dp)
                val cursorWrapHalfPx = with(density) { (cursorWrapWidthDp / 2).toPx() }
                val cursorBadgeHalfPx = with(density) { (cursorBadgeDp / 2).toPx() }

                // Tam ekran Canvas: yumuşak yıldız noktaları + algı daireleri + şok dalgaları
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val minDim = size.minDimension
                    val sensorRadiusPx = minDim * TouchSyncPolicy.CURSOR_SENSOR_RADIUS
                    val ringStroke = (minDim * 0.0085f).coerceIn(2.5f, 5.5f)
                    val matchedStroke = (minDim * 0.013f).coerceIn(4f, 7.5f)
                    val dashEffect = PathEffect.dashPathEffect(
                        floatArrayOf(minDim * 0.028f, minDim * 0.018f),
                        0f
                    )

                    // Yumuşak nokta dokusu (tüm ekranda hafif derinlik hissi)
                    val cols = 6
                    val rows = 10
                    for (cx in 1 until cols) {
                        for (cy in 1 until rows) {
                            drawCircle(
                                color = Color(0x16B48BA3),
                                radius = 2.6f,
                                center = Offset(w * cx / cols, h * cy / rows)
                            )
                        }
                    }

                    val myCenter = Offset(sharedState.myX * w, sharedState.myY * h)
                    val partnerCenter = Offset(smoothPartnerX * w, smoothPartnerY * h)

                    // Parmakların etrafında yumuşak atmosferik aura (basılı değilken daha hafif)
                    if (effectivePartnerVisible) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isSensorOverlapping) MatchedCrimson else PartnerCursorPrimary).copy(
                                        alpha = if (effectivePartnerHolding) 0.22f else 0.12f
                                    ),
                                    Color.Transparent
                                ),
                                center = partnerCenter,
                                radius = sensorRadiusPx * 2.4f
                            ),
                            radius = sensorRadiusPx * 2.4f,
                            center = partnerCenter
                        )
                    }
                    if (myCursorVisible) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isSensorOverlapping) MatchedCrimson else MyCursorPrimary).copy(
                                        alpha = if (myHolding) 0.22f else 0.12f
                                    ),
                                    Color.Transparent
                                ),
                                center = myCenter,
                                radius = sensorRadiusPx * 2.4f
                            ),
                            radius = sensorRadiusPx * 2.4f,
                            center = myCenter
                        )
                    }

                    // İki imleç görünür ama henüz algı daireleri temas etmediyse yumuşak kesikli rehber bağ
                    if (myCursorVisible && effectivePartnerVisible && !isSensorOverlapping) {
                        drawLine(
                            color = Color(0x4A8A6BC1),
                            start = myCenter,
                            end = partnerCenter,
                            strokeWidth = ringStroke * 0.85f,
                            pathEffect = dashEffect
                        )
                    }

                    // Eşin algı dairesi (mavi-lavanta) — son konumda aktif kalır
                    if (effectivePartnerVisible) {
                        val ringColor = if (isSensorOverlapping) MatchedCrimson else PartnerCursorPrimary
                        if (effectivePartnerHolding) {
                            val pulseR = sensorRadiusPx * (1f + waveProgress * 0.30f)
                            drawCircle(
                                color = ringColor.copy(alpha = (1f - waveProgress) * 0.26f),
                                radius = pulseR,
                                center = partnerCenter,
                                style = Stroke(width = ringStroke * 0.8f)
                            )
                        }
                        drawCircle(
                            color = ringColor.copy(
                                alpha = when {
                                    isVibrating -> 0.26f
                                    isSensorOverlapping -> 0.20f
                                    effectivePartnerHolding -> 0.15f
                                    else -> 0.10f
                                }
                            ),
                            radius = sensorRadiusPx,
                            center = partnerCenter
                        )
                        drawCircle(
                            color = ringColor.copy(
                                alpha = when {
                                    isSensorOverlapping -> 0.94f
                                    effectivePartnerHolding -> 0.78f
                                    else -> 0.48f
                                }
                            ),
                            radius = sensorRadiusPx,
                            center = partnerCenter,
                            style = Stroke(
                                width = if (isSensorOverlapping) matchedStroke else ringStroke,
                                pathEffect = if (isSensorOverlapping) null else dashEffect
                            )
                        )
                    }

                    // Kendi algı dairem (mercan-pembe) — son konumda aktif kalır
                    if (myCursorVisible) {
                        val ringColor = if (isSensorOverlapping) MatchedCrimson else MyCursorPrimary
                        if (myHolding) {
                            val pulseR = sensorRadiusPx * (1f + waveProgress * 0.28f)
                            drawCircle(
                                color = ringColor.copy(alpha = (1f - waveProgress) * 0.26f),
                                radius = pulseR,
                                center = myCenter,
                                style = Stroke(width = ringStroke * 0.8f)
                            )
                        }
                        drawCircle(
                            color = ringColor.copy(
                                alpha = when {
                                    isVibrating -> 0.26f
                                    isSensorOverlapping -> 0.20f
                                    myHolding -> 0.15f
                                    else -> 0.10f
                                }
                            ),
                            radius = sensorRadiusPx,
                            center = myCenter
                        )
                        drawCircle(
                            color = ringColor.copy(
                                alpha = when {
                                    isSensorOverlapping -> 0.96f
                                    myHolding -> 0.82f
                                    else -> 0.50f
                                }
                            ),
                            radius = sensorRadiusPx,
                            center = myCenter,
                            style = Stroke(width = if (isSensorOverlapping) matchedStroke else ringStroke)
                        )
                    }

                    // Sensör algılandığında bağlantı çizgisi; titreşim şok dalgaları yalnızca basılı tutulurken!
                    if (isSensorOverlapping) {
                        val mid = Offset(
                            (myCenter.x + partnerCenter.x) / 2f,
                            (myCenter.y + partnerCenter.y) / 2f
                        )
                        drawLine(
                            color = MatchedCrimson.copy(alpha = if (isVibrating) 0.82f else 0.55f),
                            start = myCenter,
                            end = partnerCenter,
                            strokeWidth = matchedStroke
                        )
                        if (isVibrating) {
                            val waveStroke = (minDim * 0.017f).coerceIn(4f, 9f)
                            for (i in 0 until 3) {
                                val p = (waveProgress + i / 3f) % 1f
                                val r = sensorRadiusPx * (0.8f + p * 2.3f)
                                drawCircle(
                                    color = MatchedCrimson.copy(alpha = (1f - p) * 0.65f),
                                    radius = r,
                                    center = mid,
                                    style = Stroke(width = waveStroke * (1f - p * 0.5f))
                                )
                            }
                        }
                    }
                }

                // Boşta iken ortada sevimli ipucu (henüz hiç iz bırakılmamışsa görünür)
                if (!myCursorVisible && !effectivePartnerVisible) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FingerprintPreviewDot(
                                bgBrush = Brush.linearGradient(listOf(MyCursorLight, MyCursorPrimary)),
                                rotationDeg = 8f,
                                dotSize = 46.dp
                            )
                            Icon(
                                imageVector = IkappIcons.Heart,
                                contentDescription = null,
                                tint = PrimaryCoral.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                            FingerprintPreviewDot(
                                bgBrush = Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)),
                                rotationDeg = -8f,
                                dotSize = 46.dp
                            )
                        }
                        Text(
                            text = "Dokunarak iz bırak, basılı tutup titret",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center
                        )
                        if (!foldable.isCompactHeight) {
                            Text(
                                text = "İmleçler son bastığınız yerde kalır ve sensörü aktif durur. Titreşim yalnızca basılı tutarken gerçekleşir.",
                                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Eşin Parmak İzi İmleci (Mavi-Lavanta, -8°) — son dokunduğu yerde görünür kalır
                if (effectivePartnerVisible && viewportWidthPx > 0 && viewportHeightPx > 0) {
                    val px = (smoothPartnerX * viewportWidthPx - cursorWrapHalfPx).roundToInt()
                    val py = (smoothPartnerY * viewportHeightPx - cursorBadgeHalfPx).roundToInt()
                    FingerprintCursorBadge(
                        label = partnerName.take(10),
                        gradient = if (isSensorOverlapping) {
                            listOf(Color(0xFFFF5E7E), MatchedCrimson)
                        } else {
                            listOf(PartnerCursorLight, PartnerCursorPrimary)
                        },
                        labelBg = if (isSensorOverlapping) MatchedCrimson else PartnerCursorPrimary,
                        rotationDeg = -8f,
                        scale = if (isSensorOverlapping) matchPulseScale else if (effectivePartnerHolding) 1.03f else 0.96f,
                        badgeDp = cursorBadgeDp,
                        modifier = Modifier
                            .offset { IntOffset(px, py) }
                            .width(cursorWrapWidthDp)
                            .graphicsLayer {
                                alpha = if (effectivePartnerHolding || isSensorOverlapping) 1f else 0.78f
                            }
                    )
                }

                // Kendi Parmak İzi İmlecin (Mercan-Pembe, +8°) — son dokunduğun yerde görünür kalır
                if (myCursorVisible && viewportWidthPx > 0 && viewportHeightPx > 0) {
                    val mx = (sharedState.myX * viewportWidthPx - cursorWrapHalfPx).roundToInt()
                    val my = (sharedState.myY * viewportHeightPx - cursorBadgeHalfPx).roundToInt()
                    FingerprintCursorBadge(
                        label = "Sen",
                        gradient = if (isSensorOverlapping) {
                            listOf(Color(0xFFFF4D6D), MatchedCrimson)
                        } else {
                            listOf(MyCursorLight, MyCursorPrimary)
                        },
                        labelBg = if (isSensorOverlapping) MatchedCrimson else MyCursorPrimary,
                        rotationDeg = 8f,
                        scale = if (isSensorOverlapping) matchPulseScale else if (myHolding) 1.04f else 0.96f,
                        badgeDp = cursorBadgeDp,
                        modifier = Modifier
                            .offset { IntOffset(mx, my) }
                            .width(cursorWrapWidthDp)
                            .graphicsLayer {
                                alpha = if (myHolding || isSensorOverlapping) 1f else 0.80f
                            }
                    )
                }

                // Çakışma anında tam ortada atan kalp
                if (isSensorOverlapping && viewportWidthPx > 0 && viewportHeightPx > 0) {
                    val heartBoxDp = (minDimDp * 0.082f).coerceIn(24.dp, 36.dp)
                    val heartHalfPx = with(density) { (heartBoxDp / 2).toPx() }
                    val midX = (((sharedState.myX + smoothPartnerX) / 2f) * viewportWidthPx - heartHalfPx).roundToInt()
                    val midY = (((sharedState.myY + smoothPartnerY) / 2f) * viewportHeightPx - heartHalfPx).roundToInt()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(midX, midY) }
                            .size(heartBoxDp)
                            .scale(matchPulseScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.95f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IkappIcons.Heart,
                            contentDescription = "Sensör algılandı",
                            tint = MatchedCrimson,
                            modifier = Modifier.size(heartBoxDp * 0.58f)
                        )
                    }
                }

                // Üstte hafif süzülen durum hapı + Küçült butonu (dokunmayı kısıtlamaz)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = overlayInset, vertical = overlayInset),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val topStatus = when {
                        isVibrating -> "🔥 Titreşim Aktif • %02d:%02d".format(matchedSeconds / 60, matchedSeconds % 60)
                        isSensorOverlapping -> "✨ Sensör Algılandı — titremek için basılı tut"
                        myCursorVisible && effectivePartnerVisible -> "✨ Daireleri üst üste getir & basılı tut"
                        effectivePartnerVisible -> "✨ $partnerName iz bıraktı — dokun & basılı tut"
                        myCursorVisible -> "$partnerName bekleniyor..."
                        else -> "$myName ✦ $partnerName"
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = when {
                            isVibrating -> MatchedCrimson
                            isSensorOverlapping -> Color(0xF2FFE0EA)
                            effectivePartnerVisible -> Color(0xE8EEF2FF)
                            else -> Color(0xCCFFFFFF)
                        }
                    ) {
                        Text(
                            text = topStatus,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = when {
                                    isVibrating -> Color.White
                                    isSensorOverlapping -> MatchedCrimson
                                    effectivePartnerVisible -> PartnerCursorPrimary
                                    else -> InkPrimary
                                },
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    Surface(
                        onClick = { closeWithSpreadBack() },
                        shape = CircleShape,
                        color = Color(0xDCFFFFFF),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Minimize,
                                contentDescription = "Küçült",
                                tint = InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Altta minimal süzülen bilgi & demo şeridi
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = overlayInset, vertical = overlayInset),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (networkError != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCCFFFFFF)
                        ) {
                            Text(
                                text = networkError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (!isRemoteMode) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { sharedState.demoPartnerHolding = !sharedState.demoPartnerHolding },
                                shape = RoundedCornerShape(18.dp),
                                color = if (sharedState.demoPartnerHolding) AccentMint else Color(0xE0FFFFFF)
                            ) {
                                Text(
                                    text = if (sharedState.demoPartnerHolding) {
                                        "Demo: $partnerName açık ✓"
                                    } else {
                                        "Demo: $partnerName imlecini aç"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (sharedState.demoPartnerHolding) SuccessGreen else PartnerCursorPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                            if (sharedState.demoPartnerHolding) {
                                Surface(
                                    onClick = { sharedState.demoPresetIndex = (sharedState.demoPresetIndex + 1) % demoTargets.size },
                                    shape = RoundedCornerShape(18.dp),
                                    color = PrimaryCoralSoft
                                ) {
                                    Text(
                                        text = "Konum Değiştir",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = PrimaryCoral,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xBAFFFFFF)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinimalColorDot(color = MyCursorPrimary, label = "Sen")
                            MinimalColorDot(color = PartnerCursorPrimary, label = partnerName.take(12))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FingerprintCursorBadge(
    label: String?,
    gradient: List<Color>,
    labelBg: Color,
    rotationDeg: Float,
    scale: Float,
    badgeDp: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(badgeDp)
                .scale(scale)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradient))
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = IkappIcons.Fingerprint,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier
                    .size(badgeDp * 0.62f)
                    .graphicsLayer { rotationZ = rotationDeg }
            )
        }
        if (label != null) {
            Spacer(Modifier.height(3.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = labelBg.copy(alpha = 0.92f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun FingerprintPreviewDot(
    bgBrush: Brush,
    rotationDeg: Float,
    dotSize: Dp = 42.dp
) {
    Box(
        modifier = Modifier
            .size(dotSize)
            .clip(CircleShape)
            .background(bgBrush)
            .border(1.8.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IkappIcons.Fingerprint,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(dotSize * 0.6f)
                .graphicsLayer { rotationZ = rotationDeg }
        )
    }
}

@Composable
private fun MinimalColorDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = InkPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1
        )
    }
}
