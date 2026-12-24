package com.example.ikapp.feature.home

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.data.TouchSyncPolicy
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.model.TouchSyncState
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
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
 * Ana ekrana gömülü 1:1 kare dokunma alanı + tam ekran büyütme butonu.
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
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 28.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        TouchTogetherPanel(
            myName = myName,
            partnerName = partnerName,
            isRemoteMode = isRemoteMode,
            initialPartnerHolding = initialPartnerHolding,
            isActive = isActive,
            isFullscreen = false,
            onSyncTouch = onSyncTouch,
            onPollTouch = onPollTouch,
            onToggleFullscreen = onExpand
        )
    }
}

/**
 * İstenildiğinde büyütülen tam ekran kare dokunma alanı.
 */
@Composable
fun TouchTogetherDialog(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    initialPartnerHolding: Boolean,
    onSyncTouch: suspend (isHolding: Boolean, x: Float, y: Float) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode) {
                scope.launch { runCatching { onSyncTouch(false, 0.5f, 0.5f) } }
            }
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        PastelGradientBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                TouchTogetherPanel(
                    myName = myName,
                    partnerName = partnerName,
                    isRemoteMode = isRemoteMode,
                    initialPartnerHolding = initialPartnerHolding,
                    isActive = true,
                    isFullscreen = true,
                    onSyncTouch = onSyncTouch,
                    onPollTouch = onPollTouch,
                    onToggleFullscreen = {
                        HapticAndNotificationHelper.stopContinuousVibration(context)
                        if (isRemoteMode) {
                            scope.launch { runCatching { onSyncTouch(false, 0.5f, 0.5f) } }
                        }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun TouchTogetherPanel(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    initialPartnerHolding: Boolean,
    isActive: Boolean,
    isFullscreen: Boolean,
    onSyncTouch: suspend (isHolding: Boolean, x: Float, y: Float) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var myHolding by remember { mutableStateOf(false) }
    var myX by remember { mutableFloatStateOf(0.32f) }
    var myY by remember { mutableFloatStateOf(0.5f) }

    var partnerHolding by remember { mutableStateOf(initialPartnerHolding) }
    var partnerX by remember { mutableFloatStateOf(0.68f) }
    var partnerY by remember { mutableFloatStateOf(0.5f) }

    var demoPartnerHolding by remember { mutableStateOf(false) }
    var demoPresetIndex by remember { mutableIntStateOf(0) }
    val demoTargets = remember {
        listOf(
            0.50f to 0.50f,
            0.28f to 0.30f,
            0.72f to 0.32f,
            0.70f to 0.72f,
            0.30f to 0.70f
        )
    }

    var matchedSeconds by remember { mutableIntStateOf(0) }
    var networkError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialPartnerHolding) {
        if (initialPartnerHolding && !partnerHolding) {
            partnerHolding = true
        }
    }

    val effectivePartnerHolding = if (isRemoteMode) partnerHolding else demoPartnerHolding
    val targetPartnerX = if (isRemoteMode) partnerX else demoTargets[demoPresetIndex].first
    val targetPartnerY = if (isRemoteMode) partnerY else demoTargets[demoPresetIndex].second

    val smoothPartnerX by animateFloatAsState(
        targetValue = targetPartnerX,
        animationSpec = tween(durationMillis = 170),
        label = "partnerX"
    )
    val smoothPartnerY by animateFloatAsState(
        targetValue = targetPartnerY,
        animationSpec = tween(durationMillis = 170),
        label = "partnerY"
    )

    // İki algı dairesinin çakışması: yerel koordinat + eşin güncel koordinatı ile 0ms tepki
    val isMatched = isActive && TouchSyncPolicy.areCursorsTouching(
        myHolding = myHolding,
        myX = myX,
        myY = myY,
        partnerHolding = effectivePartnerHolding,
        partnerX = smoothPartnerX,
        partnerY = smoothPartnerY
    )

    val latestMyHolding by rememberUpdatedState(myHolding)
    val latestMyX by rememberUpdatedState(myX)
    val latestMyY by rememberUpdatedState(myY)
    val latestIsMatched by rememberUpdatedState(isMatched)

    // Tam ekran açıldığında alttaki gömülü kartın parmak durumunu temizle
    LaunchedEffect(isActive) {
        if (!isActive && myHolding) {
            myHolding = false
        }
    }

    // Parmak dokunur dokunmaz veya kalkar kalkmaz sunucuya anında gönder
    LaunchedEffect(isActive, myHolding) {
        if (!isActive) return@LaunchedEffect
        if (myHolding) {
            if (!latestIsMatched) {
                HapticAndNotificationHelper.triggerSoftTouchFeedback(context)
            }
            if (isRemoteMode) {
                when (val res = onSyncTouch(true, latestMyX, latestMyY)) {
                    is RepoResult.Success -> {
                        partnerHolding = res.data.partnerHolding
                        if (res.data.partnerHolding) {
                            partnerX = res.data.partnerX
                            partnerY = res.data.partnerY
                        }
                        networkError = null
                    }
                    is RepoResult.Error -> networkError = res.message
                }
            }
        } else {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode) {
                onSyncTouch(false, latestMyX, latestMyY)
            }
        }
    }

    // Sürekli canlı koordinat akışı + eş yoklaması
    LaunchedEffect(isActive, isRemoteMode) {
        if (!isActive || !isRemoteMode) return@LaunchedEffect
        var failCount = 0
        var lastSentX = -1f
        var lastSentY = -1f
        var lastSendAt = 0L

        while (true) {
            val holdingNow = latestMyHolding
            val now = System.currentTimeMillis()
            val curX = latestMyX
            val curY = latestMyY
            val movedEnough = TouchSyncPolicy.cursorDistance(curX, curY, lastSentX, lastSentY) >= 0.04f

            val shouldCall = if (holdingNow) {
                (now - lastSendAt) >= TouchSyncPolicy.ACTIVE_HOLD_HEARTBEAT_MS ||
                    (movedEnough && (now - lastSendAt) >= 130L)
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
                        partnerHolding = res.data.partnerHolding
                        if (res.data.partnerHolding) {
                            partnerX = res.data.partnerX
                            partnerY = res.data.partnerY
                        }
                        networkError = null
                    }
                    is RepoResult.Error -> {
                        failCount++
                        if (failCount >= 3) {
                            partnerHolding = false
                            networkError = "Bağlantı zayıf, yeniden deneniyor..."
                        }
                    }
                }
            }
            delay(if (holdingNow) 80L else 180L)
        }
    }

    // İmleçlerin algı daireleri temas ettiği an şiddetli titreşimi başlat, ayrılınca ANINDA durdur!
    LaunchedEffect(isActive, isMatched) {
        if (!isActive) return@LaunchedEffect
        if (isMatched) {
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

    // Kapanırken veya devre dışı kalırken titreşimi kesinlikle durdur ve bırakıldığını bildir
    DisposableEffect(isActive) {
        onDispose {
            if (isActive) {
                HapticAndNotificationHelper.stopContinuousVibration(context)
                if (isRemoteMode && latestMyHolding) {
                    val rx = latestMyX
                    val ry = latestMyY
                    CoroutineScope(Dispatchers.IO).launch {
                        runCatching { onSyncTouch(false, rx, ry) }
                    }
                }
            }
        }
    }

    val waveTransition = rememberInfiniteTransition(label = "squareTouchWave")
    val waveProgress by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isMatched) 760 else 1850,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveProgress"
    )
    val matchPulseScale by animateFloatAsState(
        targetValue = if (isMatched) 1.14f else 1f,
        animationSpec = tween(160),
        label = "matchPulse"
    )
    val padBorderColor by animateColorAsState(
        targetValue = when {
            isMatched -> MatchedCrimson
            effectivePartnerHolding -> PartnerCursorPrimary.copy(alpha = 0.72f)
            myHolding -> MyCursorPrimary.copy(alpha = 0.65f)
            else -> Color(0xFFEBD6E1)
        },
        animationSpec = tween(200),
        label = "padBorder"
    )

    val badgeLabel = when {
        isMatched -> "🔥 BULUŞTUNUZ • %02d:%02d".format(matchedSeconds / 60, matchedSeconds % 60)
        myHolding && effectivePartnerHolding -> "Yaklaş! Algı dairelerini birleştir"
        effectivePartnerHolding -> "✨ $partnerName alanda!"
        myHolding -> "$partnerName bekleniyor..."
        else -> "Kare Alan"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = if (isFullscreen) Arrangement.SpaceBetween else Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Başlık + Büyüt / Küçült butonu
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Birlikte Dokun",
                        style = if (isFullscreen) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge
                    )
                    if (!isFullscreen) {
                        CategoryChipBadge(
                            label = badgeLabel,
                            backgroundColor = when {
                                isMatched -> MatchedCrimson
                                effectivePartnerHolding -> Color(0xFFE7ECFF)
                                else -> PrimaryCoralSoft
                            },
                            contentColor = when {
                                isMatched -> Color.White
                                effectivePartnerHolding -> PartnerCursorPrimary
                                else -> PrimaryCoral
                            }
                        )
                    }
                }
                if (isFullscreen) {
                    Text(
                        text = "$myName ↔ $partnerName",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Surface(
                onClick = onToggleFullscreen,
                shape = CircleShape,
                color = if (isFullscreen) Color.White.copy(alpha = 0.92f) else PrimaryCoralSoft,
                modifier = Modifier.size(if (isFullscreen) 42.dp else 36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFullscreen) IkappIcons.Minimize else IkappIcons.Expand,
                        contentDescription = if (isFullscreen) "Küçült" else "Tam ekran büyüt",
                        tint = if (isFullscreen) InkPrimary else PrimaryCoral,
                        modifier = Modifier.size(if (isFullscreen) 20.dp else 18.dp)
                    )
                }
            }
        }

        if (isFullscreen) {
            Spacer(Modifier.height(6.dp))
            CategoryChipBadge(
                label = badgeLabel,
                backgroundColor = when {
                    isMatched -> MatchedCrimson
                    effectivePartnerHolding -> Color(0xFFE7ECFF)
                    else -> PrimaryCoralSoft
                },
                contentColor = when {
                    isMatched -> Color.White
                    effectivePartnerHolding -> PartnerCursorPrimary
                    else -> PrimaryCoral
                }
            )
            Spacer(Modifier.height(10.dp))
        }

        // 1:1 KARE İNTERAKTİF PARMAK İZİ ALANI
        var boardSizePx by remember { mutableIntStateOf(0) }
        val cursorBadgeDp = if (isFullscreen) 50.dp else 42.dp
        val cursorWrapWidthDp = 104.dp
        val cursorWrapHalfPx = with(density) { (cursorWrapWidthDp / 2).toPx() }
        val cursorBadgeHalfPx = with(density) { (cursorBadgeDp / 2).toPx() }
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isFullscreen) 520.dp else 400.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(if (isFullscreen) 30.dp else 22.dp))
                .background(
                    if (isMatched) {
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFFE0EA), Color(0xFFFFF4F7), Color(0xFFF7E9F7))
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFFFAFC), Color(0xFFFDF0F6), Color(0xFFF3EEFD))
                        )
                    }
                )
                .border(
                    width = if (isMatched) 2.5.dp else 1.5.dp,
                    color = padBorderColor,
                    shape = RoundedCornerShape(if (isFullscreen) 30.dp else 22.dp)
                )
                .onSizeChanged { sz ->
                    boardSizePx = minOf(sz.width, sz.height)
                }
                .pointerInput(isActive) {
                    if (!isActive) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val side = minOf(size.width, size.height).coerceAtLeast(1).toFloat()
                        myX = (down.position.x / side).coerceIn(0f, 1f)
                        myY = (down.position.y / side).coerceIn(0f, 1f)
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
                                myX = (change.position.x / side).coerceIn(0f, 1f)
                                myY = (change.position.y / side).coerceIn(0f, 1f)
                                change.consume()
                            }
                        } finally {
                            myHolding = false
                        }
                    }
                }
        ) {
            // Izgara + Algı Daireleri + Eşleşme Dalgaları Canvas katmanı
            Canvas(modifier = Modifier.fillMaxSize()) {
                val side = size.minDimension
                val sensorRadiusPx = side * TouchSyncPolicy.CURSOR_SENSOR_RADIUS

                // İnce kare kılavuz çizgileri (koordinat hissiyatı için)
                val gridColor = Color(0x16B48BA3)
                val divisions = 4
                for (i in 1 until divisions) {
                    val pos = side * i / divisions
                    drawLine(
                        color = gridColor,
                        start = Offset(pos, 0f),
                        end = Offset(pos, side),
                        strokeWidth = 1.2f
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, pos),
                        end = Offset(side, pos),
                        strokeWidth = 1.2f
                    )
                }

                // Merkez hedef noktası
                drawCircle(
                    color = Color(0x1EE09FB8),
                    radius = 5f,
                    center = Offset(side / 2f, side / 2f)
                )

                val myCenter = Offset(myX * side, myY * side)
                val partnerCenter = Offset(smoothPartnerX * side, smoothPartnerY * side)

                // İkisi de basılı ama henüz algı dairesi çakışmadıysa rehber kesikli çizgi
                if (myHolding && effectivePartnerHolding && !isMatched) {
                    drawLine(
                        color = Color(0x458E6BBF),
                        start = myCenter,
                        end = partnerCenter,
                        strokeWidth = 3f,
                        pathEffect = dashEffect
                    )
                }

                // Partnerin algı dairesi (mavi-lavanta)
                if (effectivePartnerHolding) {
                    val ringColor = if (isMatched) MatchedCrimson else PartnerCursorPrimary
                    val pulseR = sensorRadiusPx * (1f + waveProgress * 0.28f)
                    drawCircle(
                        color = ringColor.copy(alpha = (1f - waveProgress) * 0.25f),
                        radius = pulseR,
                        center = partnerCenter,
                        style = Stroke(width = 3f)
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = if (isMatched) 0.24f else 0.16f),
                        radius = sensorRadiusPx,
                        center = partnerCenter
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = if (isMatched) 0.92f else 0.72f),
                        radius = sensorRadiusPx,
                        center = partnerCenter,
                        style = Stroke(
                            width = if (isMatched) 4.5f else 3f,
                            pathEffect = if (isMatched) null else dashEffect
                        )
                    )
                }

                // Kendi algı dairem (mercan-pembe)
                if (myHolding) {
                    val ringColor = if (isMatched) MatchedCrimson else MyCursorPrimary
                    val pulseR = sensorRadiusPx * (1f + waveProgress * 0.26f)
                    drawCircle(
                        color = ringColor.copy(alpha = (1f - waveProgress) * 0.25f),
                        radius = pulseR,
                        center = myCenter,
                        style = Stroke(width = 3f)
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = if (isMatched) 0.24f else 0.16f),
                        radius = sensorRadiusPx,
                        center = myCenter
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = if (isMatched) 0.95f else 0.78f),
                        radius = sensorRadiusPx,
                        center = myCenter,
                        style = Stroke(width = if (isMatched) 4.5f else 3f)
                    )
                }

                // İki algı dairesi çakıştığında orta noktadan yayılan şiddetli eşleşme şok dalgaları!
                if (isMatched) {
                    val mid = Offset(
                        (myCenter.x + partnerCenter.x) / 2f,
                        (myCenter.y + partnerCenter.y) / 2f
                    )
                    drawLine(
                        color = MatchedCrimson.copy(alpha = 0.75f),
                        start = myCenter,
                        end = partnerCenter,
                        strokeWidth = 6f
                    )
                    for (i in 0 until 3) {
                        val p = (waveProgress + i / 3f) % 1f
                        val r = sensorRadiusPx * (0.75f + p * 1.95f)
                        drawCircle(
                            color = MatchedCrimson.copy(alpha = (1f - p) * 0.65f),
                            radius = r,
                            center = mid,
                            style = Stroke(width = 7f * (1f - p * 0.5f))
                        )
                    }
                }
            }

            // İki taraf da basılı değilken ortada yol gösterici önizleme
            if (!myHolding && !effectivePartnerHolding) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FingerprintPreviewDot(
                            bgBrush = Brush.linearGradient(listOf(MyCursorLight, MyCursorPrimary)),
                            rotationDeg = 8f
                        )
                        Icon(
                            imageVector = IkappIcons.Heart,
                            contentDescription = null,
                            tint = PrimaryCoral.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                        FingerprintPreviewDot(
                            bgBrush = Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)),
                            rotationDeg = -8f
                        )
                    }
                    Text(
                        text = "Parmağını kare alanda basılı tut ve kaydır",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "$partnerName ile parmak izi algı daireleriniz aynı yere gelince telefonlarınız birlikte titrer.",
                        style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Eşin Parmak İzi İmleci (Mavi-Lavanta, -8° eğimli)
            if (effectivePartnerHolding && boardSizePx > 0) {
                val px = (smoothPartnerX * boardSizePx - cursorWrapHalfPx).roundToInt()
                val py = (smoothPartnerY * boardSizePx - cursorBadgeHalfPx).roundToInt()
                FingerprintCursorBadge(
                    label = partnerName.take(10),
                    gradient = if (isMatched) {
                        listOf(Color(0xFFFF5E7E), MatchedCrimson)
                    } else {
                        listOf(PartnerCursorLight, PartnerCursorPrimary)
                    },
                    labelBg = if (isMatched) MatchedCrimson else PartnerCursorPrimary,
                    rotationDeg = -8f,
                    scale = if (isMatched) matchPulseScale else 1f,
                    badgeDp = cursorBadgeDp,
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .width(cursorWrapWidthDp)
                )
            }

            // Kendi Parmak İzi İmlecin (Mercan-Pembe, +8° eğimli)
            if (myHolding && boardSizePx > 0) {
                val mx = (myX * boardSizePx - cursorWrapHalfPx).roundToInt()
                val my = (myY * boardSizePx - cursorBadgeHalfPx).roundToInt()
                FingerprintCursorBadge(
                    label = "Sen",
                    gradient = if (isMatched) {
                        listOf(Color(0xFFFF4D6D), MatchedCrimson)
                    } else {
                        listOf(MyCursorLight, MyCursorPrimary)
                    },
                    labelBg = if (isMatched) MatchedCrimson else MyCursorPrimary,
                    rotationDeg = 8f,
                    scale = if (isMatched) matchPulseScale else 1.04f,
                    badgeDp = cursorBadgeDp,
                    modifier = Modifier
                        .offset { IntOffset(mx, my) }
                        .width(cursorWrapWidthDp)
                )
            }

            // İki algı dairesi birleştiğinde tam ortada atan kalp
            if (isMatched && boardSizePx > 0) {
                val heartHalfPx = with(density) { 14.dp.toPx() }
                val midX = (((myX + smoothPartnerX) / 2f) * boardSizePx - heartHalfPx).roundToInt()
                val midY = (((myY + smoothPartnerY) / 2f) * boardSizePx - heartHalfPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(midX, midY) }
                        .size(28.dp)
                        .scale(matchPulseScale)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.Heart,
                        contentDescription = "Buluştunuz",
                        tint = MatchedCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Alt durum açıklaması + 2 farklı parmak izi göstergesi + Demo kontrolleri
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    isMatched -> "Algı daireleriniz birleşti! Birbirinizi hissediyorsunuz — ayrılınca titreşim anında durur 💓"
                    myHolding && effectivePartnerHolding -> "$partnerName ekranda! Parmağını onun mavi parmak izi dairesine yaklaştır."
                    effectivePartnerHolding -> "$partnerName kare alanda seni bekliyor! Parmağını onun dairesine dokundur."
                    myHolding -> "$partnerName'e sinyal gitti. O da aynı noktaya dokunduğunda titreşim başlayacak."
                    else -> "İki parmak izi dairesi çakışınca şiddetli titreşim başlar, ayrılınca hemen durur."
                },
                style = MaterialTheme.typography.bodySmall.copy(color = InkPrimary),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // İki farklı parmak izi renk açıklaması
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CursorLegendChip(
                    color = MyCursorPrimary,
                    label = "Sen"
                )
                CursorLegendChip(
                    color = PartnerCursorPrimary,
                    label = partnerName.take(12)
                )
            }

            if (networkError != null) {
                Text(
                    text = networkError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                    textAlign = TextAlign.Center
                )
            }

            if (!isRemoteMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { demoPartnerHolding = !demoPartnerHolding },
                        shape = RoundedCornerShape(18.dp),
                        color = if (demoPartnerHolding) AccentMint else Color.White.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = if (demoPartnerHolding) {
                                "Demo: $partnerName açık ✓"
                            } else {
                                "Demo: $partnerName imlecini aç"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (demoPartnerHolding) SuccessGreen else PartnerCursorPrimary,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    if (demoPartnerHolding) {
                        Surface(
                            onClick = { demoPresetIndex = (demoPresetIndex + 1) % demoTargets.size },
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
        }
    }
}

@Composable
private fun FingerprintCursorBadge(
    label: String,
    gradient: List<Color>,
    labelBg: Color,
    rotationDeg: Float,
    scale: Float,
    badgeDp: androidx.compose.ui.unit.Dp,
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

@Composable
private fun FingerprintPreviewDot(
    bgBrush: Brush,
    rotationDeg: Float
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgBrush)
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IkappIcons.Fingerprint,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer { rotationZ = rotationDeg }
        )
    }
}

@Composable
private fun CursorLegendChip(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = IkappIcons.Fingerprint,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
