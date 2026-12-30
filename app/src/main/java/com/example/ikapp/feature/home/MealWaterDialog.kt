package com.example.ikapp.feature.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.model.DailyCareState
import com.example.ikapp.core.model.MealSlot
import com.example.ikapp.core.model.MemberCareLog
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SurfacePill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.launch

private val MealPrimary = Color(0xFFEF7A6B)
private val MealLight = Color(0xFFFFB08F)
private val WaterPrimary = Color(0xFF3E9CFA)
private val WaterLight = Color(0xFF7AC6FF)
private val WaterSoft = Color(0xFFE5F2FF)
private val MealSoft = Color(0xFFFFEFE8)

private fun formatCareClock(millis: Long?): String {
    if (millis == null || millis <= 0L) return "—"
    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(millis))
}

/**
 * Ana ekranda "Gizli Dokunuş" ile birebir aynı görünümde duran minimal Yemek & Su tılsımı.
 * Dokunulduğu noktadan dairesel yayılma animasyonuyla (circular reveal) tam ekran açılır.
 */
@Composable
fun MealWaterHomeCard(
    myName: String,
    partnerName: String,
    todayCare: DailyCareState?,
    onExpand: (revealOrigin: Offset) -> Unit,
    bentoTile: Boolean = false,
    modifier: Modifier = Modifier
) {
    var charmCenterInWindow by remember { mutableStateOf(Offset.Unspecified) }
    val my = todayCare?.my ?: MemberCareLog()
    val partner = todayCare?.partner ?: MemberCareLog()
    val hasActivityToday = my.eatenMealCount > 0 || my.snackCount > 0 || my.waterCount > 0 ||
        partner.eatenMealCount > 0 || partner.snackCount > 0 || partner.waterCount > 0

    val breathTransition = rememberInfiniteTransition(label = "careBreath")
    val breathScale by breathTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "careBreathScale"
    )
    val glowAlpha by breathTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.44f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "careGlowAlpha"
    )

    val pillShape = RoundedCornerShape(if (bentoTile) 24.dp else 30.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(Color(0x55EF7A6B), Color(0x553E9CFA))
    )

    val mySummary = buildString {
        append("Sen: ${my.eatenMealCount} öğün")
        if (my.snackCount > 0) append(", ${my.snackCount} atıştır")
        append(", ${my.waterCount} su")
        my.lastWaterAtMillis?.let { append(" (${formatCareClock(it)})") }
    }
    val partnerSummary = buildString {
        append("$partnerName: ${partner.eatenMealCount} öğün")
        if (partner.snackCount > 0) append(", ${partner.snackCount} atıştır")
        append(", ${partner.waterCount} su")
    }
    val headerTag = when {
        !hasActivityToday -> "✦"
        my.snackCount > 0 -> "✦ ${my.waterCount} su • ${my.snackCount} atıştır"
        else -> "✦ ${my.waterCount} su"
    }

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
                        colors = listOf(Color(0xE8FFFFFF), Color(0xEBFFF5F1), Color(0xEBF0F7FF))
                    )
                )
                .border(width = 1.dp, brush = borderBrush, shape = pillShape)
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
                            color = MealPrimary.copy(alpha = glowAlpha * 0.30f),
                            radius = size.minDimension * 0.62f * breathScale
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(24.dp)
                            .scale(breathScale)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(MealLight, MealPrimary)))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🍽", fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(WaterLight, WaterPrimary)))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IkappIcons.WaterDrop,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasActivityToday) WaterSoft else PrimaryCoralSoft
                ) {
                    Text(
                        text = if (hasActivityToday) "💧${my.waterCount}" else "✦",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (hasActivityToday) WaterPrimary else MealPrimary,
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
                text = "Yemek & Su",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = if (my.snackCount > 0) {
                    "${my.eatenMealCount} öğün • ${my.snackCount} atıştır • ${my.waterCount} su"
                } else {
                    "${my.eatenMealCount} öğün • ${my.waterCount} su"
                },
                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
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
                    colors = listOf(Color(0xE8FFFFFF), Color(0xEBFFF5F1), Color(0xEBF0F7FF))
                )
            )
            .border(width = 1.dp, brush = borderBrush, shape = pillShape)
            .clickable { onExpand(charmCenterInWindow) }
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = MealPrimary.copy(alpha = glowAlpha * 0.30f),
                        radius = size.minDimension * 0.62f * breathScale
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(30.dp)
                        .scale(breathScale)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(MealLight, MealPrimary)))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🍽", fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(WaterLight, WaterPrimary)))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.WaterDrop,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.Check,
                        contentDescription = null,
                        tint = if (hasActivityToday) WaterPrimary else MealPrimary,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Yemek & Su",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = headerTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (hasActivityToday) WaterPrimary else MealPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (hasActivityToday) {
                        "$mySummary • $partnerSummary"
                    } else {
                        "$myName & $partnerName bugünkü öğün, atıştırma ve su saatleri"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = InkSecondary,
                        fontSize = 11.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(PrimaryCoralSoft, WaterSoft))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IkappIcons.Expand,
                    contentDescription = "Tam ekran aç",
                    tint = MealPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Gizli Dokunuş ile birebir aynı dairesel yayılma animasyonlu (circular reveal),
 * sade ve kullanışlı Yemek, Atıştırma & Su takip ekranı.
 */
@Composable
fun MealWaterDialog(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    todayCare: DailyCareState?,
    onToggleMeal: suspend (MealSlot) -> RepoResult<Unit>,
    onAddSnack: suspend () -> RepoResult<Unit>,
    onRemoveLastSnack: suspend () -> RepoResult<Unit>,
    onAddWater: suspend () -> RepoResult<Unit>,
    onRemoveLastWater: suspend () -> RepoResult<Unit>,
    onSimulatePartnerCare: () -> Unit,
    onDismiss: () -> Unit,
    revealOrigin: Offset? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val foldable = LocalFoldableMetrics.current
    val outerInset = if (foldable.isCompactHeight) 6.dp else 10.dp
    val overlayInset = if (foldable.isCompactHeight) 10.dp else 14.dp

    val revealAnim = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        revealAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
        )
    }

    fun closeWithSpreadBack() {
        if (isClosing) return
        isClosing = true
        scope.launch {
            revealAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
            )
            onDismiss()
        }
    }

    val my = todayCare?.my ?: MemberCareLog()
    val partner = todayCare?.partner ?: MemberCareLog()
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
                                    MealPrimary.copy(alpha = edgeAlpha),
                                    WaterPrimary.copy(alpha = edgeAlpha * 0.7f)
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
            val surfaceShape = RoundedCornerShape(if (foldable.isCompactHeight) 22.dp else 28.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                        alpha = (revealProgress * 1.4f).coerceIn(0f, 1f)
                    }
                    .clip(surfaceShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFF4F8),
                                Color(0xFFFDF0F5),
                                Color(0xFFF0F4FF)
                            )
                        )
                    )
                    .border(
                        width = 2.2.dp,
                        color = Color(0xFFA77898),
                        shape = surfaceShape
                    )
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Üst durum hapı + Küçült butonu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = overlayInset, vertical = overlayInset),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xCCFFFFFF)
                        ) {
                            Text(
                                text = "🍽️ Yemek & Su • Bugün",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = InkPrimary,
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

                    // Sade, kaydırılabilir içerik
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = overlayInset)
                            .padding(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (errorMsg != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ErrorRose.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(color = ErrorRose),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // 1) Öğünlerim (3 ana öğün tek satırda)
                        GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Öğünlerim ($myName)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                CategoryChipBadge(
                                    label = "${my.eatenMealCount} / ${MealSlot.entries.size}",
                                    backgroundColor = MealSoft,
                                    contentColor = MealPrimary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MealSlot.entries.forEach { slot ->
                                    MealCheckTile(
                                        slot = slot,
                                        loggedAtMillis = my.mealTime(slot),
                                        onClick = {
                                            HapticAndNotificationHelper.triggerSoftTouchFeedback(context)
                                            errorMsg = null
                                            scope.launch {
                                                val res = onToggleMeal(slot)
                                                if (res is RepoResult.Error) errorMsg = res.message
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // 2) Atıştırma (+1 sayaç ve saatler)
                        CareCounterCard(
                            title = "Atıştırma",
                            emoji = "🍎",
                            count = my.snackCount,
                            lastAtMillis = my.lastSnackAtMillis,
                            emptyText = "Bugün henüz atıştırma eklenmedi",
                            addButtonLabel = "+1 Atıştırdım",
                            accentColor = MealPrimary,
                            softColor = MealSoft,
                            timestamps = my.snackTimesMillis,
                            onAdd = {
                                HapticAndNotificationHelper.triggerSoftTouchFeedback(context)
                                errorMsg = null
                                scope.launch {
                                    val res = onAddSnack()
                                    if (res is RepoResult.Error) errorMsg = res.message
                                }
                            },
                            onUndo = {
                                errorMsg = null
                                scope.launch {
                                    val res = onRemoveLastSnack()
                                    if (res is RepoResult.Error) errorMsg = res.message
                                }
                            }
                        )

                        // 3) Su (+1 sayaç ve saatler — bardak hedefi yok)
                        CareCounterCard(
                            title = "Su",
                            emoji = "💧",
                            count = my.waterCount,
                            lastAtMillis = my.lastWaterAtMillis,
                            emptyText = "Bugün henüz su işaretlenmedi",
                            addButtonLabel = "+1 Su İçtim",
                            accentColor = WaterPrimary,
                            softColor = WaterSoft,
                            timestamps = my.waterTimesMillis,
                            leadingWaterIcon = true,
                            onAdd = {
                                HapticAndNotificationHelper.triggerSoftTouchFeedback(context)
                                errorMsg = null
                                scope.launch {
                                    val res = onAddWater()
                                    if (res is RepoResult.Error) errorMsg = res.message
                                }
                            },
                            onUndo = {
                                errorMsg = null
                                scope.launch {
                                    val res = onRemoveLastWater()
                                    if (res is RepoResult.Error) errorMsg = res.message
                                }
                            }
                        )

                        // 4) Eşin Bugün (kompakt canlı özet)
                        GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$partnerName Bugün",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CategoryChipBadge(
                                        label = "🍎 ${partner.snackCount}",
                                        backgroundColor = MealSoft,
                                        contentColor = MealPrimary
                                    )
                                    CategoryChipBadge(
                                        label = "💧 ${partner.waterCount}",
                                        backgroundColor = WaterSoft,
                                        contentColor = WaterPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MealSlot.entries.forEach { slot ->
                                    val t = partner.mealTime(slot)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (t != null) MealSoft else SurfacePill)
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(text = slot.emoji, fontSize = 15.sp)
                                        Text(
                                            text = if (t != null) formatCareClock(t) else "—",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (t != null) MealPrimary else InkSecondary,
                                                fontWeight = if (t != null) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            if (partner.snackTimesMillis.isNotEmpty() || partner.waterTimesMillis.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    partner.snackTimesMillis.sortedDescending().forEach { ts ->
                                        TimeStampChip(
                                            label = "🍎 ${formatCareClock(ts)}",
                                            bg = MealSoft,
                                            fg = MealPrimary
                                        )
                                    }
                                    partner.waterTimesMillis.sortedDescending().forEach { ts ->
                                        TimeStampChip(
                                            label = "💧 ${formatCareClock(ts)}",
                                            bg = WaterSoft,
                                            fg = WaterPrimary
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "$partnerName henüz atıştırma veya su saati eklemedi.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                            }
                            if (!isRemoteMode) {
                                TextButton(
                                    onClick = onSimulatePartnerCare,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(
                                        text = "Demo: $partnerName'in gününü doldur",
                                        style = MaterialTheme.typography.labelSmall.copy(color = PrimaryCoral)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareCounterCard(
    title: String,
    emoji: String,
    count: Int,
    lastAtMillis: Long?,
    emptyText: String,
    addButtonLabel: String,
    accentColor: Color,
    softColor: Color,
    timestamps: List<Long>,
    leadingWaterIcon: Boolean = false,
    onAdd: () -> Unit,
    onUndo: () -> Unit
) {
    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingWaterIcon) {
                    Icon(
                        imageVector = IkappIcons.WaterDrop,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(text = emoji, fontSize = 17.sp)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            CategoryChipBadge(
                label = "$count",
                backgroundColor = softColor,
                contentColor = accentColor
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = lastAtMillis?.let { "Son: ${formatCareClock(it)}" } ?: emptyText,
            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onAdd,
                shape = RoundedCornerShape(22.dp),
                color = accentColor,
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (leadingWaterIcon) {
                        Icon(
                            imageVector = IkappIcons.WaterDrop,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Text(text = emoji, fontSize = 15.sp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = addButtonLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Surface(
                onClick = onUndo,
                enabled = count > 0,
                shape = RoundedCornerShape(22.dp),
                color = if (count > 0) SurfacePill else SurfacePill.copy(alpha = 0.5f),
                modifier = Modifier.height(44.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Geri Al",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (count > 0) InkPrimary else InkSecondary.copy(alpha = 0.45f),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (timestamps.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                timestamps.sortedDescending().forEach { ts ->
                    TimeStampChip(
                        label = "$emoji ${formatCareClock(ts)}",
                        bg = softColor,
                        fg = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun MealCheckTile(
    slot: MealSlot,
    loggedAtMillis: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val checked = loggedAtMillis != null
    val bg by animateColorAsState(
        targetValue = if (checked) MealSoft else Color.White.copy(alpha = 0.84f),
        animationSpec = tween(180),
        label = "mealBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) MealPrimary else Color(0xFFEBD9E2),
        animationSpec = tween(180),
        label = "mealBorder"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(width = if (checked) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = slot.emoji, fontSize = 19.sp)
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) MealPrimary else Color.Transparent)
                    .border(
                        width = 1.6.dp,
                        color = if (checked) MealPrimary else InkSecondary.copy(alpha = 0.35f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = IkappIcons.Check,
                        contentDescription = "Tamamlandı",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Text(
            text = slot.label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (checked) formatCareClock(loggedAtMillis) else "İşaretle",
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (checked) MealPrimary else InkSecondary,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TimeStampChip(
    label: String,
    bg: Color,
    fg: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = fg,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}
