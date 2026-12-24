package com.example.ikapp.feature.together

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.model.BucketCategory
import com.example.ikapp.core.model.BucketListItem
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

private val WheelSliceColors = listOf(
    Color(0xFFF6A5AE),
    Color(0xFFFBD3C1),
    Color(0xFFCDE6F7),
    Color(0xFFD5EEDA),
    Color(0xFFE7D3F5),
    Color(0xFFFEE5B4)
)

private val DefaultWheelOptions = listOf(
    "Romantik film",
    "Beraber yemek yap",
    "Eski fotolara bak",
    "Şarkı listesi kur",
    "Kahve & görüntülü",
    "Tatil planı yap"
)

@Composable
fun BucketAndWheelTabContent(
    items: List<BucketListItem>,
    onAddItem: suspend (String, BucketCategory) -> RepoResult<Unit>,
    onToggleItem: suspend (String) -> RepoResult<Unit>,
    onDeleteItem: suspend (String) -> RepoResult<Unit>,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var filterCategory by remember { mutableStateOf<BucketCategory?>(null) }
    var draftTitle by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf(BucketCategory.MEETING) }
    var adding by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val filteredItems = remember(items, filterCategory) {
        if (filterCategory == null) items else items.filter { it.category == filterCategory }
    }
    val wheelCandidates = remember(filteredItems) {
        val pending = filteredItems.filter { !it.isCompleted }.map { it.title }.take(8)
        if (pending.size >= 2) pending else DefaultWheelOptions
    }
    val usingDefaultOptions = remember(filteredItems) {
        filteredItems.count { !it.isCompleted } < 2
    }

    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var winnerText by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Karar Çarkı Kartı
        item {
            GlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Karar Çarkı", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (usingDefaultOptions) {
                                "Listene 2+ madde ekleyince çark senin listenle döner."
                            } else {
                                "Listendeki ${wheelCandidates.size} bekleyen fikirden seçiyor!"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    CategoryChipBadge(
                        label = filterCategory?.label ?: "Tümü",
                        backgroundColor = PrimaryCoralSoft,
                        contentColor = PrimaryCoral
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(top = 12.dp)
                    ) {
                        val diameter = size.minDimension
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val arcSize = Size(diameter, diameter)
                        val count = wheelCandidates.size.coerceAtLeast(1)
                        val sweep = 360f / count
                        val radius = diameter / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        rotate(degrees = rotation.value, pivot = center) {
                            wheelCandidates.forEachIndexed { idx, label ->
                                val startAngle = -90f + idx * sweep
                                drawArc(
                                    color = WheelSliceColors[idx % WheelSliceColors.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = arcSize
                                )
                                val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                                val textR = radius * 0.62f
                                val tx = (center.x + textR * cos(midRad)).toFloat()
                                val ty = (center.y + textR * sin(midRad)).toFloat()
                                val shortLabel = if (label.length > 13) label.take(12) + "…" else label

                                drawContext.canvas.nativeCanvas.apply {
                                    save()
                                    rotate(startAngle + sweep / 2f + 90f, tx, ty)
                                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = 0xFF3E3347.toInt()
                                        textSize = (radius * 0.115f).coerceIn(22f, 34f)
                                        textAlign = Paint.Align.CENTER
                                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                    }
                                    drawText(shortLabel, tx, ty + 8f, paint)
                                    restore()
                                }
                            }
                            drawCircle(color = Color.White, radius = radius * 0.14f, center = center)
                            drawCircle(color = PrimaryCoral, radius = radius * 0.08f, center = center)
                        }
                    }

                    // Üstteki işaretçi ok
                    Canvas(modifier = Modifier.size(28.dp)) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width / 2f, size.height)
                            close()
                        }
                        drawPath(path, color = PrimaryCoral)
                    }
                }

                if (winnerText != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PrimaryCoralSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🎉 Seçilen: ${winnerText.orEmpty()}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = PrimaryCoral,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                CoralPillButton(
                    text = if (spinning) "Dönüyor..." else "Çarkı Çevir!",
                    enabled = !spinning,
                    onClick = {
                        if (spinning) return@CoralPillButton
                        spinning = true
                        winnerText = null
                        val count = wheelCandidates.size
                        val winnerIdx = Random.nextInt(count)
                        val sweep = 360f / count
                        val targetOffset = 360f - (winnerIdx * sweep + sweep / 2f)
                        val currentMod = ((rotation.value % 360f) + 360f) % 360f
                        val delta = ((targetOffset - currentMod) + 360f) % 360f
                        val spins = (4 + Random.nextInt(3)) * 360f
                        val finalRotation = rotation.value + spins + delta

                        scope.launch {
                            rotation.animateTo(
                                targetValue = finalRotation,
                                animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing)
                            )
                            winnerText = wheelCandidates[winnerIdx]
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            spinning = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Kategori Filtresi
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    label = "Tümü (${items.size})",
                    selected = filterCategory == null,
                    onClick = { filterCategory = null }
                )
                BucketCategory.entries.forEach { cat ->
                    FilterChipPill(
                        label = "${cat.emoji} ${cat.label}",
                        selected = filterCategory == cat,
                        onClick = { filterCategory = cat }
                    )
                }
            }
        }

        // Hızlı Ekleme Kartı
        item {
            GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Ortak Listeye Ekle", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillTextField(
                        value = draftTitle,
                        onValueChange = {
                            if (it.length <= 120) draftTitle = it
                            errMsg = null
                        },
                        placeholder = "Örn. Gün batımında piknik...",
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            val clean = draftTitle.trim()
                            if (clean.length < 2 || adding) return@Surface
                            adding = true
                            scope.launch {
                                when (val res = onAddItem(clean, draftCategory)) {
                                    is RepoResult.Error -> errMsg = res.message
                                    is RepoResult.Success -> {
                                        draftTitle = ""
                                        errMsg = null
                                    }
                                }
                                adding = false
                            }
                        },
                        shape = CircleShape,
                        enabled = draftTitle.trim().length >= 2 && !adding,
                        color = if (draftTitle.trim().length >= 2) PrimaryCoral else Color(0xFFE7D3DC),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Plus,
                                contentDescription = "Ekle",
                                tint = if (draftTitle.trim().length >= 2) Color.White else InkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BucketCategory.entries.forEach { cat ->
                        FilterChipPill(
                            label = "${cat.emoji} ${cat.label}",
                            selected = draftCategory == cat,
                            onClick = { draftCategory = cat }
                        )
                    }
                }
                if (errMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errMsg.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(color = ErrorRose)
                    )
                }
            }
        }

        // Liste Maddeleri
        if (filteredItems.isEmpty()) {
            item {
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Henüz madde yok",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Buluşunca yapılacakları, film önerilerini veya hayallerinizi ekleyip çarkla seçebilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (item.isCompleted) AccentMint else SurfacePill)
                                .clickable { scope.launch { onToggleItem(item.id) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isCompleted) {
                                Icon(
                                    imageVector = IkappIcons.Check,
                                    contentDescription = "Tamamlandı",
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { scope.launch { onToggleItem(item.id) } }
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (item.isCompleted) InkSecondary else InkPrimary,
                                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (item.isCompleted) {
                                    "${item.category.emoji} ${item.category.label} • ${item.completedByName ?: "Tamamlandı"} ✓"
                                } else {
                                    "${item.category.emoji} ${item.category.label} • ${item.createdByName}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                            )
                        }
                        Surface(
                            onClick = { scope.launch { onDeleteItem(item.id) } },
                            shape = CircleShape,
                            color = SurfacePill,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IkappIcons.Trash,
                                    contentDescription = "Sil",
                                    tint = ErrorRose,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) PrimaryCoralSoft else Color.White.copy(alpha = 0.85f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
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
