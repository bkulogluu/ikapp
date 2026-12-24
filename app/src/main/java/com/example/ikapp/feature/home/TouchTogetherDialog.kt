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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.Dp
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
 * Ana ekrana gömülü minimal 1:1 kare dokunma kartı.
 * İstenildiğinde "Büyüt" ile büyük tam ekran deneyimine geçer.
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
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(14.dp),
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
 * İstenildiğinde büyütülen geniş tam ekran kare dokunma alanı.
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

    LaunchedEffect(isActive) {
        if (!isActive && myHolding) {
            myHolding = false
        }
    }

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
                            networkError = "Bağlantı zayıf..."
                        }
                    }
                }
            }
            delay(if (holdingNow) 80L else 180L)
        }
    }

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

    if (!isFullscreen) {
        // ---- MİNİMAL ANA EKRAN KARTI ----
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TouchSquareBoard(
                partnerName = partnerName,
                isActive = isActive,
                isCompact = true,
                myHolding = myHolding,
                myX = myX,
                myY = myY,
                partnerHolding = effectivePartnerHolding,
                partnerX = smoothPartnerX,
                partnerY = smoothPartnerY,
                isMatched = isMatched,
                waveProgress = waveProgress,
                matchPulseScale = matchPulseScale,
                borderColor = padBorderColor,
                onMyTouchChange = { holding, x, y ->
                    myHolding = holding
                    myX = x
                    myY = y
                },
                modifier = Modifier.size(138.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Birlikte Dokun",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onToggleFullscreen,
                        shape = CircleShape,
                        color = PrimaryCoralSoft,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Expand,
                                contentDescription = "Büyüt",
                                tint = PrimaryCoral,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                val compactStatus = when {
                    isMatched -> "🔥 %02d:%02d".format(matchedSeconds / 60, matchedSeconds % 60)
                    effectivePartnerHolding -> "✨ $partnerName alanda"
                    myHolding -> "Bekleniyor..."
                    else -> "Hazır"
                }
                CategoryChipBadge(
                    label = compactStatus,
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

                Text(
                    text = when {
                        isMatched -> "Daireler birleşti! Titreşim aktif."
                        effectivePartnerHolding -> "Onun mavi dairesine dokun."
                        myHolding -> "$partnerName aynı yere dokununca titrer."
                        else -> "İki daire aynı yere gelince titrer."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MinimalColorDot(color = MyCursorPrimary, label = "Sen")
                    MinimalColorDot(color = PartnerCursorPrimary, label = partnerName.take(8))
                }

                if (!isRemoteMode) {
                    Surface(
                        onClick = { demoPartnerHolding = !demoPartnerHolding },
                        shape = RoundedCornerShape(12.dp),
                        color = if (demoPartnerHolding) AccentMint else Color.White.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = if (demoPartnerHolding) "Demo açık ✓" else "Demo imleci aç",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (demoPartnerHolding) SuccessGreen else PartnerCursorPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        return
    }

    // ---- TAM EKRAN BÜYÜK DENEYİM ----
    val fullBadgeLabel = when {
        isMatched -> "🔥 BULUŞTUNUZ • %02d:%02d".format(matchedSeconds / 60, matchedSeconds % 60)
        myHolding && effectivePartnerHolding -> "Yaklaş! Algı dairelerini birleştir"
        effectivePartnerHolding -> "✨ $partnerName alanda!"
        myHolding -> "$partnerName bekleniyor..."
        else -> "Kare Alan"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Üst başlık + Küçült butonu
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Birlikte Dokun",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "$myName ↔ $partnerName",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Surface(
                onClick = onToggleFullscreen,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IkappIcons.Minimize,
                        contentDescription = "Küçült",
                        tint = InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryChipBadge(
                label = fullBadgeLabel,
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

            TouchSquareBoard(
                partnerName = partnerName,
                isActive = isActive,
                isCompact = false,
                myHolding = myHolding,
                myX = myX,
                myY = myY,
                partnerHolding = effectivePartnerHolding,
                partnerX = smoothPartnerX,
                partnerY = smoothPartnerY,
                isMatched = isMatched,
                waveProgress = waveProgress,
                matchPulseScale = matchPulseScale,
                borderColor = padBorderColor,
                onMyTouchChange = { holding, x, y ->
                    myHolding = holding
                    myX = x
                    myY = y
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .aspectRatio(1f)
            )
        }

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

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CursorLegendChip(color = MyCursorPrimary, label = "Sen")
                CursorLegendChip(color = PartnerCursorPrimary, label = partnerName.take(12))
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
private fun TouchSquareBoard(
    partnerName: String,
    isActive: Boolean,
    isCompact: Boolean,
    myHolding: Boolean,
    myX: Float,
    myY: Float,
    partnerHolding: Boolean,
    partnerX: Float,
    partnerY: Float,
    isMatched: Boolean,
    waveProgress: Float,
    matchPulseScale: Float,
    borderColor: Color,
    onMyTouchChange: (holding: Boolean, x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var boardSizePx by remember { mutableIntStateOf(0) }
    val cornerRadius = if (isCompact) 20.dp else 30.dp
    val cursorBadgeDp = if (isCompact) 28.dp else 50.dp
    val cursorWrapWidthDp = if (isCompact) cursorBadgeDp else 104.dp
    val cursorWrapHalfPx = with(density) { (cursorWrapWidthDp / 2).toPx() }
    val cursorBadgeHalfPx = with(density) { (cursorBadgeDp / 2).toPx() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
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
                width = if (isMatched) 2.2.dp else 1.3.dp,
                color = borderColor,
                shape = RoundedCornerShape(cornerRadius)
            )
            .onSizeChanged { sz ->
                boardSizePx = minOf(sz.width, sz.height)
            }
            .pointerInput(isActive) {
                if (!isActive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val side = minOf(size.width, size.height).coerceAtLeast(1).toFloat()
                    var cx = (down.position.x / side).coerceIn(0f, 1f)
                    var cy = (down.position.y / side).coerceIn(0f, 1f)
                    down.consume()
                    onMyTouchChange(true, cx, cy)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull { it.pressed }
                            if (change == null || !change.pressed) {
                                break
                            }
                            cx = (change.position.x / side).coerceIn(0f, 1f)
                            cy = (change.position.y / side).coerceIn(0f, 1f)
                            onMyTouchChange(true, cx, cy)
                            change.consume()
                        }
                    } finally {
                        onMyTouchChange(false, cx, cy)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val sensorRadiusPx = side * TouchSyncPolicy.CURSOR_SENSOR_RADIUS

            val gridColor = Color(0x15B48BA3)
            val divisions = if (isCompact) 2 else 4
            for (i in 1 until divisions) {
                val pos = side * i / divisions
                drawLine(
                    color = gridColor,
                    start = Offset(pos, 0f),
                    end = Offset(pos, side),
                    strokeWidth = 1f
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, pos),
                    end = Offset(side, pos),
                    strokeWidth = 1f
                )
            }

            val myCenter = Offset(myX * side, myY * side)
            val partnerCenter = Offset(partnerX * side, partnerY * side)

            if (myHolding && partnerHolding && !isMatched) {
                drawLine(
                    color = Color(0x458E6BBF),
                    start = myCenter,
                    end = partnerCenter,
                    strokeWidth = if (isCompact) 2f else 3f,
                    pathEffect = dashEffect
                )
            }

            // Partnerin algı dairesi
            if (partnerHolding) {
                val ringColor = if (isMatched) MatchedCrimson else PartnerCursorPrimary
                val pulseR = sensorRadiusPx * (1f + waveProgress * 0.26f)
                drawCircle(
                    color = ringColor.copy(alpha = (1f - waveProgress) * 0.24f),
                    radius = pulseR,
                    center = partnerCenter,
                    style = Stroke(width = if (isCompact) 2f else 3f)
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
                        width = if (isCompact) 2.5f else if (isMatched) 4.5f else 3f,
                        pathEffect = if (isMatched) null else dashEffect
                    )
                )
            }

            // Kendi algı dairem
            if (myHolding) {
                val ringColor = if (isMatched) MatchedCrimson else MyCursorPrimary
                val pulseR = sensorRadiusPx * (1f + waveProgress * 0.25f)
                drawCircle(
                    color = ringColor.copy(alpha = (1f - waveProgress) * 0.24f),
                    radius = pulseR,
                    center = myCenter,
                    style = Stroke(width = if (isCompact) 2f else 3f)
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
                    style = Stroke(width = if (isCompact) 2.5f else if (isMatched) 4.5f else 3f)
                )
            }

            // Eşleşme şok dalgaları
            if (isMatched) {
                val mid = Offset(
                    (myCenter.x + partnerCenter.x) / 2f,
                    (myCenter.y + partnerCenter.y) / 2f
                )
                drawLine(
                    color = MatchedCrimson.copy(alpha = 0.75f),
                    start = myCenter,
                    end = partnerCenter,
                    strokeWidth = if (isCompact) 4f else 6f
                )
                val waves = if (isCompact) 2 else 3
                for (i in 0 until waves) {
                    val p = (waveProgress + i.toFloat() / waves) % 1f
                    val r = sensorRadiusPx * (0.75f + p * 1.9f)
                    drawCircle(
                        color = MatchedCrimson.copy(alpha = (1f - p) * 0.62f),
                        radius = r,
                        center = mid,
                        style = Stroke(width = (if (isCompact) 4f else 7f) * (1f - p * 0.5f))
                    )
                }
            }
        }

        // Boşta iken minimal / büyük önizleme
        if (!myHolding && !partnerHolding) {
            if (isCompact) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FingerprintPreviewDot(
                            bgBrush = Brush.linearGradient(listOf(MyCursorLight, MyCursorPrimary)),
                            rotationDeg = 8f,
                            dotSize = 28.dp
                        )
                        FingerprintPreviewDot(
                            bgBrush = Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)),
                            rotationDeg = -8f,
                            dotSize = 28.dp
                        )
                    }
                    Text(
                        text = "Basılı tut",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = InkSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    )
                }
            } else {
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
                            rotationDeg = 8f,
                            dotSize = 42.dp
                        )
                        Icon(
                            imageVector = IkappIcons.Heart,
                            contentDescription = null,
                            tint = PrimaryCoral.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                        FingerprintPreviewDot(
                            bgBrush = Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)),
                            rotationDeg = -8f,
                            dotSize = 42.dp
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
        }

        // Eşin parmak izi imleci
        if (partnerHolding && boardSizePx > 0) {
            val px = (partnerX * boardSizePx - cursorWrapHalfPx).roundToInt()
            val py = (partnerY * boardSizePx - cursorBadgeHalfPx).roundToInt()
            FingerprintCursorBadge(
                label = if (isCompact) null else partnerName.take(10),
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

        // Kendi parmak izi imlecin
        if (myHolding && boardSizePx > 0) {
            val mx = (myX * boardSizePx - cursorWrapHalfPx).roundToInt()
            val my = (myY * boardSizePx - cursorBadgeHalfPx).roundToInt()
            FingerprintCursorBadge(
                label = if (isCompact) null else "Sen",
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

        // Çakışma anında ortada atan kalp
        if (isMatched && boardSizePx > 0) {
            val heartBoxDp = if (isCompact) 20.dp else 28.dp
            val heartHalfPx = with(density) { (heartBoxDp / 2).toPx() }
            val midX = (((myX + partnerX) / 2f) * boardSizePx - heartHalfPx).roundToInt()
            val midY = (((myY + partnerY) / 2f) * boardSizePx - heartHalfPx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(midX, midY) }
                    .size(heartBoxDp)
                    .scale(matchPulseScale)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IkappIcons.Heart,
                    contentDescription = "Buluştunuz",
                    tint = MatchedCrimson,
                    modifier = Modifier.size(if (isCompact) 12.dp else 16.dp)
                )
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
                .border(if (label == null) 1.5.dp else 2.dp, Color.White, CircleShape),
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
    dotSize: Dp = 40.dp
) {
    Box(
        modifier = Modifier
            .size(dotSize)
            .clip(CircleShape)
            .background(bgBrush)
            .border(1.5.dp, Color.White, CircleShape),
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
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = InkSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1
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
