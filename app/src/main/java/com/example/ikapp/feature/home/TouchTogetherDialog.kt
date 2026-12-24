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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.data.TouchSyncPolicy
import com.example.ikapp.core.designsystem.CategoryChipBadge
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TouchTogetherDialog(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    initialPartnerHolding: Boolean,
    onSyncTouch: suspend (isHolding: Boolean) -> RepoResult<TouchSyncState>,
    onPollTouch: suspend () -> RepoResult<TouchSyncState>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var myHolding by remember { mutableStateOf(false) }
    var partnerHolding by remember { mutableStateOf(initialPartnerHolding) }
    var demoPartnerHolding by remember { mutableStateOf(false) }
    var syncedSeconds by remember { mutableIntStateOf(0) }
    var networkError by remember { mutableStateOf<String?>(null) }

    val effectivePartnerHolding = if (isRemoteMode) partnerHolding else demoPartnerHolding
    val bothHolding = myHolding && effectivePartnerHolding
    val latestMyHolding by rememberUpdatedState(myHolding)

    // Parmak basılır basılmaz veya kalkar kalkmaz sunucuya anında bildir
    LaunchedEffect(myHolding) {
        if (myHolding) {
            if (!effectivePartnerHolding) {
                HapticAndNotificationHelper.triggerSoftTouchFeedback(context)
            }
            if (isRemoteMode) {
                when (val res = onSyncTouch(true)) {
                    is RepoResult.Success -> {
                        partnerHolding = res.data.partnerHolding
                        networkError = null
                    }
                    is RepoResult.Error -> networkError = res.message
                }
            }
        } else {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode) {
                onSyncTouch(false)
            }
        }
    }

    // Sürekli düşük gecikmeli kalp atışı / yoklama döngüsü
    LaunchedEffect(isRemoteMode) {
        if (!isRemoteMode) return@LaunchedEffect
        var failCount = 0
        while (true) {
            val holdingNow = latestMyHolding
            val res = if (holdingNow) onSyncTouch(true) else onPollTouch()
            when (res) {
                is RepoResult.Success -> {
                    failCount = 0
                    partnerHolding = res.data.partnerHolding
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
            delay(
                if (holdingNow) TouchSyncPolicy.ACTIVE_HOLD_HEARTBEAT_MS
                else TouchSyncPolicy.IDLE_POLL_MS
            )
        }
    }

    // İki taraf da aynı anda basılı tutarken kesintisiz ŞİDDETLİ eş zamanlı titreşim!
    LaunchedEffect(bothHolding) {
        if (bothHolding) {
            syncedSeconds = 0
            HapticAndNotificationHelper.startSyncedStrongVibration(context)
            while (true) {
                delay(1000L)
                syncedSeconds++
            }
        } else {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            syncedSeconds = 0
        }
    }

    // Pencere kapanırken titreşimi kesin olarak durdur ve sunucuya bırakıldığını bildir
    DisposableEffect(Unit) {
        onDispose {
            HapticAndNotificationHelper.stopContinuousVibration(context)
            if (isRemoteMode) {
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { onSyncTouch(false) }
                }
            }
        }
    }

    val waveTransition = rememberInfiniteTransition(label = "touchWave")
    val waveProgress by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (bothHolding) 850 else 1900,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )
    val orbScale by animateFloatAsState(
        targetValue = when {
            bothHolding -> 1.13f
            myHolding -> 1.05f
            else -> 1f
        },
        animationSpec = tween(180),
        label = "orbScale"
    )
    val auraColor by animateColorAsState(
        targetValue = when {
            bothHolding -> Color(0x45EF476F)
            myHolding || effectivePartnerHolding -> Color(0x28EF7479)
            else -> Color.Transparent
        },
        animationSpec = tween(260),
        label = "aura"
    )

    Dialog(
        onDismissRequest = {
            myHolding = false
            HapticAndNotificationHelper.stopContinuousVibration(context)
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        PastelGradientBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(auraColor)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                // Üst bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                        onClick = {
                            myHolding = false
                            HapticAndNotificationHelper.stopContinuousVibration(context)
                            if (isRemoteMode) {
                                scope.launch { onSyncTouch(false) }
                            }
                            onDismiss()
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Minimize,
                                contentDescription = "Kapat",
                                tint = InkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Orta alan — Büyük basılı tutma küresi ve eş zamanlı dalgalar
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    val badgeLabel = when {
                        bothHolding -> "🔥 BAĞLANDINIZ • %02d:%02d".format(syncedSeconds / 60, syncedSeconds % 60)
                        myHolding -> "$partnerName bekleniyor..."
                        effectivePartnerHolding -> "✨ $partnerName şu an basılı tutuyor!"
                        else -> "Aynı anda basılı tutun"
                    }
                    CategoryChipBadge(
                        label = badgeLabel,
                        backgroundColor = when {
                            bothHolding -> PrimaryCoral
                            effectivePartnerHolding -> AccentMint
                            else -> PrimaryCoralSoft
                        },
                        contentColor = when {
                            bothHolding -> Color.White
                            effectivePartnerHolding -> SuccessGreen
                            else -> PrimaryCoral
                        }
                    )

                    Box(
                        modifier = Modifier.size(290.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Genişleyen titreşim halkaları
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxR = size.minDimension / 2f
                            val ringCount = if (bothHolding) 3 else if (myHolding || effectivePartnerHolding) 2 else 1
                            for (i in 0 until ringCount) {
                                val phase = (waveProgress + i.toFloat() / ringCount.toFloat()) % 1f
                                val r = maxR * (0.48f + phase * 0.52f)
                                val alpha = (1f - phase) * (if (bothHolding) 0.72f else 0.4f)
                                drawCircle(
                                    color = if (bothHolding) Color(0xFFEF476F).copy(alpha = alpha)
                                    else PrimaryCoral.copy(alpha = alpha),
                                    radius = r,
                                    style = Stroke(width = if (bothHolding) 10f else 5f)
                                )
                            }
                        }

                        // Basılı tutma küresi
                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .scale(orbScale)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        bothHolding -> Brush.radialGradient(
                                            listOf(Color(0xFFFF4D6D), Color(0xFFE63956))
                                        )
                                        myHolding -> Brush.radialGradient(
                                            listOf(Color(0xFFF397A5), Color(0xFFEF7479))
                                        )
                                        effectivePartnerHolding -> Brush.radialGradient(
                                            listOf(Color(0xFFF7B2BD), Color(0xFFEF7479))
                                        )
                                        else -> Brush.radialGradient(
                                            listOf(Color(0xFFFFFFFF), Color(0xFFFCE2EB))
                                        )
                                    }
                                )
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        myHolding = true
                                        try {
                                            waitForUpOrCancellation()
                                        } finally {
                                            myHolding = false
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (bothHolding || myHolding) IkappIcons.Heart else IkappIcons.Fingerprint,
                                    contentDescription = "Basılı tut",
                                    tint = if (bothHolding || myHolding || effectivePartnerHolding) Color.White else PrimaryCoral,
                                    modifier = Modifier.size(56.dp)
                                )
                                Text(
                                    text = when {
                                        bothHolding -> "HİSSEDİYORSUNUZ"
                                        myHolding -> "TUTULUYOR..."
                                        effectivePartnerHolding -> "HEMEN BASILI TUT!"
                                        else -> "BASILI TUT"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (bothHolding || myHolding || effectivePartnerHolding) Color.White else PrimaryCoral,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            bothHolding -> "İkiniz de aynı anda basılı tutuyorsunuz! Parmağını kaldırmadığın sürece güçlü eş zamanlı titreşim devam eder 💓"
                            myHolding -> "$partnerName'e anlık sinyal gitti. O da parmağını bastığı an ikinizin telefonu birden şiddetle titreyecek!"
                            effectivePartnerHolding -> "$partnerName seni bekliyor! Küreye basılı tut ve aynı anda hisset."
                            else -> "Küreye basılı tut. $partnerName de aynı anda basılı tuttuğunda ikinizin telefonu eş zamanlı ve güçlü şekilde titrer."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )

                    if (networkError != null) {
                        Text(
                            text = networkError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Alt bilgi / Offline Demo butonu
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isRemoteMode) {
                        Surface(
                            onClick = { demoPartnerHolding = !demoPartnerHolding },
                            shape = RoundedCornerShape(20.dp),
                            color = if (demoPartnerHolding) AccentMint else Color.White.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = if (demoPartnerHolding) {
                                    "Demo: $partnerName basılı tutuyor ✓ (Bırakmak için dokun)"
                                } else {
                                    "Demo: $partnerName de basılı tutsun"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (demoPartnerHolding) SuccessGreen else PrimaryCoral,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
