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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
 * Minimal kart <-> Tam ekran geçişlerinde imleç konumlarını kayıpsız koruyan ortak durum.
 */
@Stable
class TouchPadSharedState(initialPartnerHolding: Boolean) {
    var myX by mutableFloatStateOf(0.32f)
    var myY by mutableFloatStateOf(0.50f)
    var partnerHolding by mutableStateOf(initialPartnerHolding)
    var partnerX by mutableFloatStateOf(0.68f)
    var partnerY by mutableFloatStateOf(0.50f)
    var demoPartnerHolding by mutableStateOf(false)
    var demoPresetIndex by mutableIntStateOf(0)
}

@Composable
fun rememberTouchPadSharedState(initialPartnerHolding: Boolean): TouchPadSharedState {
    val state = remember { TouchPadSharedState(initialPartnerHolding) }
    LaunchedEffect(initialPartnerHolding) {
        if (initialPartnerHolding && !state.partnerHolding) {
            state.partnerHolding = true
        }
    }
    return state
}

/**
 * Ana ekrana gömülü minimal 1:1 kare dokunma kartı.
 * İstenildiğinde "Büyüt" ile ekrana otomatik ölçeklenen büyük tam ekran deneyimine geçer.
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
    sharedState: TouchPadSharedState = rememberTouchPadSharedState(initialPartnerHolding),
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
            sharedState = sharedState,
            isActive = isActive,
            isFullscreen = false,
            onSyncTouch = onSyncTouch,
            onPollTouch = onPollTouch,
            onToggleFullscreen = onExpand
        )
    }
}

/**
 * Büyütüldüğünde ekranın mevcut genişlik ve yüksekliğine göre en büyük 1:1 kareye
 * otomatik ölçeklenen (auto-scale) tam ekran dokunma alanı.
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
    sharedState: TouchPadSharedState = rememberTouchPadSharedState(initialPartnerHolding)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode) {
                scope.launch { runCatching { onSyncTouch(false, sharedState.myX, sharedState.myY) } }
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
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                TouchTogetherPanel(
                    myName = myName,
                    partnerName = partnerName,
                    isRemoteMode = isRemoteMode,
                    sharedState = sharedState,
                    isActive = true,
                    isFullscreen = true,
                    onSyncTouch = onSyncTouch,
                    onPollTouch = onPollTouch,
                    onToggleFullscreen = {
                        HapticAndNotificationHelper.stopContinuousVibration(context)
                        if (isRemoteMode) {
                            scope.launch { runCatching { onSyncTouch(false, sharedState.myX, sharedState.myY) } }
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
    sharedState: TouchPadSharedState,
    isActive: Boolean,
    isFullscreen: Boolean,
    onSyncTouch: suspend (isHolding: Boolean, x: Float, y: Float) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var myHolding by remember { mutableStateOf(false) }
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

    val effectivePartnerHolding = if (isRemoteMode) sharedState.partnerHolding else sharedState.demoPartnerHolding
    val targetPartnerX = if (isRemoteMode) sharedState.partnerX else demoTargets[sharedState.demoPresetIndex].first
    val targetPartnerY = if (isRemoteMode) sharedState.partnerY else demoTargets[sharedState.demoPresetIndex].second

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
        myX = sharedState.myX,
        myY = sharedState.myY,
        partnerHolding = effectivePartnerHolding,
        partnerX = smoothPartnerX,
        partnerY = smoothPartnerY
    )

    val latestMyHolding by rememberUpdatedState(myHolding)
    val latestMyX by rememberUpdatedState(sharedState.myX)
    val latestMyY by rememberUpdatedState(sharedState.myY)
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
                        sharedState.partnerHolding = res.data.partnerHolding
                        if (res.data.partnerHolding) {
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
                        sharedState.partnerHolding = res.data.partnerHolding
                        if (res.data.partnerHolding) {
                            sharedState.partnerX = res.data.partnerX
                            sharedState.partnerY = res.data.partnerY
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
                myX = sharedState.myX,
                myY = sharedState.myY,
                partnerHolding = effectivePartnerHolding,
                partnerX = smoothPartnerX,
                partnerY = smoothPartnerY,
                isMatched = isMatched,
                waveProgress = waveProgress,
                matchPulseScale = matchPulseScale,
                borderColor = padBorderColor,
                onMyTouchChange = { holding, x, y ->
                    myHolding = holding
                    sharedState.myX = x
                    sharedState.myY = y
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
                        onClick = { sharedState.demoPartnerHolding = !sharedState.demoPartnerHolding },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sharedState.demoPartnerHolding) AccentMint else Color.White.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = if (sharedState.demoPartnerHolding) "Demo açık ✓" else "Demo imleci aç",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (sharedState.demoPartnerHolding) SuccessGreen else PartnerCursorPrimary,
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

    // ---- TAM EKRAN OTO-ÖLÇEKLENEN BÜYÜK DENEYİM ----
    var enteredFullscreen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { enteredFullscreen = true }
    val entryScale by animateFloatAsState(
        targetValue = if (enteredFullscreen) 1f else 0.90f,
        animationSpec = tween(durationMillis = 220),
        label = "fullscreenEntryScale"
    )

    val fullBadgeLabel = when {
        isMatched -> "🔥 BULUŞTUNUZ • %02d:%02d".format(matchedSeconds / 60, matchedSeconds % 60)
        myHolding && effectivePartnerHolding -> "Yaklaş! Algı dairelerini birleştir"
        effectivePartnerHolding -> "✨ $partnerName alanda!"
        myHolding -> "$partnerName bekleniyor..."
        else -> "Kare Alan"
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Üst başlık + Küçült butonu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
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

        Spacer(Modifier.height(8.dp))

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

        // Mevcut ekrana (genişlik & yükseklik) sığan EN BÜYÜK 1:1 kareye otomatik ölçeklenir
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val autoSquareSideDp = TouchSyncPolicy
                .computeAutoSquareSide(maxWidth.value, maxHeight.value)
                .dp

            TouchSquareBoard(
                partnerName = partnerName,
                isActive = isActive,
                isCompact = false,
                myHolding = myHolding,
                myX = sharedState.myX,
                myY = sharedState.myY,
                partnerHolding = effectivePartnerHolding,
                partnerX = smoothPartnerX,
                partnerY = smoothPartnerY,
                isMatched = isMatched,
                waveProgress = waveProgress,
                matchPulseScale = matchPulseScale,
                borderColor = padBorderColor,
                onMyTouchChange = { holding, x, y ->
                    myHolding = holding
                    sharedState.myX = x
                    sharedState.myY = y
                },
                modifier = Modifier
                    .size(autoSquareSideDp)
                    .scale(entryScale)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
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
                        onClick = { sharedState.demoPartnerHolding = !sharedState.demoPartnerHolding },
                        shape = RoundedCornerShape(18.dp),
                        color = if (sharedState.demoPartnerHolding) AccentMint else Color.White.copy(alpha = 0.9f)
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
    val boardSideDp = if (boardSizePx > 0) {
        with(density) { boardSizePx.toDp() }
    } else {
        if (isCompact) 138.dp else 360.dp
    }

    // Tüm iç öğeler (imleç, kalp, köşe yarıçapı, çizgiler) kare boyutuna göre otomatik ölçeklenir
    val cornerRadius = (boardSideDp * 0.092f).coerceIn(18.dp, 34.dp)
    val cursorBadgeDp = (boardSideDp * TouchSyncPolicy.CURSOR_BADGE_RATIO).coerceIn(22.dp, 64.dp)
    val showCursorLabels = !isCompact && boardSideDp >= 220.dp
    val cursorWrapWidthDp = if (showCursorLabels) maxOf(cursorBadgeDp, 104.dp) else cursorBadgeDp
    val cursorWrapHalfPx = with(density) { (cursorWrapWidthDp / 2).toPx() }
    val cursorBadgeHalfPx = with(density) { (cursorBadgeDp / 2).toPx() }
    val previewDotDp = (boardSideDp * 0.145f).coerceIn(24.dp, 46.dp)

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
            val ringStroke = (side * 0.0085f).coerceIn(2f, 5.5f)
            val matchedStroke = (side * 0.012f).coerceIn(3f, 7f)
            val dashEffect = PathEffect.dashPathEffect(
                floatArrayOf((side * 0.028f).coerceAtLeast(6f), (side * 0.018f).coerceAtLeast(4f)),
                0f
            )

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
                    strokeWidth = ringStroke * 0.85f,
                    pathEffect = dashEffect
                )
            }

            // Partnerin algı dairesi (kare boyutuna orantılı)
            if (partnerHolding) {
                val ringColor = if (isMatched) MatchedCrimson else PartnerCursorPrimary
                val pulseR = sensorRadiusPx * (1f + waveProgress * 0.26f)
                drawCircle(
                    color = ringColor.copy(alpha = (1f - waveProgress) * 0.24f),
                    radius = pulseR,
                    center = partnerCenter,
                    style = Stroke(width = ringStroke * 0.75f)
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
                        width = if (isMatched) matchedStroke else ringStroke,
                        pathEffect = if (isMatched) null else dashEffect
                    )
                )
            }

            // Kendi algı dairem (kare boyutuna orantılı)
            if (myHolding) {
                val ringColor = if (isMatched) MatchedCrimson else MyCursorPrimary
                val pulseR = sensorRadiusPx * (1f + waveProgress * 0.25f)
                drawCircle(
                    color = ringColor.copy(alpha = (1f - waveProgress) * 0.24f),
                    radius = pulseR,
                    center = myCenter,
                    style = Stroke(width = ringStroke * 0.75f)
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
                    style = Stroke(width = if (isMatched) matchedStroke else ringStroke)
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
                    strokeWidth = matchedStroke
                )
                val waves = if (isCompact) 2 else 3
                val waveStroke = (side * 0.016f).coerceIn(3.5f, 8.5f)
                for (i in 0 until waves) {
                    val p = (waveProgress + i.toFloat() / waves) % 1f
                    val r = sensorRadiusPx * (0.75f + p * 1.9f)
                    drawCircle(
                        color = MatchedCrimson.copy(alpha = (1f - p) * 0.62f),
                        radius = r,
                        center = mid,
                        style = Stroke(width = waveStroke * (1f - p * 0.5f))
                    )
                }
            }
        }

        // Boşta iken minimal / büyük önizleme
        if (!myHolding && !partnerHolding) {
            if (isCompact || boardSideDp < 220.dp) {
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
                            dotSize = previewDotDp
                        )
                        FingerprintPreviewDot(
                            bgBrush = Brush.linearGradient(listOf(PartnerCursorLight, PartnerCursorPrimary)),
                            rotationDeg = -8f,
                            dotSize = previewDotDp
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
                            dotSize = previewDotDp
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
                            dotSize = previewDotDp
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
                label = if (showCursorLabels) partnerName.take(10) else null,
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
                label = if (showCursorLabels) "Sen" else null,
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

        // Çakışma anında ortada atan kalp (kare boyutuna orantılı)
        if (isMatched && boardSizePx > 0) {
            val heartBoxDp = (boardSideDp * 0.082f).coerceIn(16.dp, 36.dp)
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
                    modifier = Modifier.size(heartBoxDp * 0.58f)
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
