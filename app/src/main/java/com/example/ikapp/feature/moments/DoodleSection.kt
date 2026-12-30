package com.example.ikapp.feature.moments

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.util.DoodleGeometry
import com.example.ikapp.core.util.DoodleStroke
import com.example.ikapp.core.util.DoodleStrokePoint
import com.example.ikapp.core.util.DoodleViewport
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import com.example.ikapp.widget.IkappDoodleWidgetProvider
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BrushPalette = listOf(
    Color(0xFFEF7479),
    Color(0xFF1F1926),
    Color(0xFF8C63C9),
    Color(0xFF4A90E2),
    Color(0xFF3E9E72),
    Color(0xFFF2994A),
    Color(0xFFF5B8C4)
)

// Normalize fırça kalınlıkları (min(width, height) oranında)
private val BrushWidths = listOf(
    "İnce" to 0.012f,
    "Orta" to 0.024f,
    "Kalın" to 0.045f
)

@Composable
fun DoodleTabContent(
    partnerName: String,
    isRemoteMode: Boolean,
    latestDoodle: DoodleItem?,
    doodles: List<DoodleItem>,
    showFavoritesOnly: Boolean,
    onSendDoodle: suspend (imageBase64: String, note: String) -> RepoResult<Unit>,
    onToggleFavorite: suspend (doodleId: String) -> RepoResult<Boolean>,
    onSimulatePartnerDoodle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val strokes = remember { mutableStateListOf<DoodleStroke>() }
    var activePoints by remember { mutableStateOf<List<DoodleStrokePoint>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(BrushPalette.first()) }
    var isEraser by remember { mutableStateOf(false) }
    var normalizedWidth by remember { mutableFloatStateOf(0.024f) }
    var isFullscreen by remember { mutableStateOf(false) }
    var previewDoodleId by remember { mutableStateOf<String?>(null) }
    var pendingSaveDoodle by remember { mutableStateOf<DoodleItem?>(null) }
    var fullscreenFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var note by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var widgetMsg by remember { mutableStateOf<String?>(null) }
    var strokeVersion by remember { mutableIntStateOf(0) }
    var viewportRevision by remember { mutableIntStateOf(0) }

    LaunchedEffect(fullscreenFeedback) {
        if (fullscreenFeedback != null) {
            kotlinx.coroutines.delay(2400L)
            fullscreenFeedback = null
        }
    }

    fun performGallerySave(item: DoodleItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                MediaHelper.saveBase64ImageToGallery(context, item.imageBase64, "ikapp_doodle")
            }
            val msg = if (saved) "Çizim galeriye kaydedildi ✓" else "Çizim galeriye kaydedilemedi."
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            isError = !saved
            statusMsg = msg
            if (previewDoodleId != null) {
                fullscreenFeedback = msg to !saved
            }
        }
    }

    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val item = pendingSaveDoodle
        pendingSaveDoodle = null
        if (granted && item != null) {
            performGallerySave(item)
        } else {
            val msg = "Kaydetmek için depolama izni gerekiyor."
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            isError = true
            statusMsg = msg
            if (previewDoodleId != null) {
                fullscreenFeedback = msg to true
            }
        }
    }

    val saveDoodleToGalleryAction: (DoodleItem) -> Unit = { item ->
        val needsLegacyPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPerm) {
            pendingSaveDoodle = item
            storagePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            performGallerySave(item)
        }
    }

    val allDoodles = remember(doodles, latestDoodle) {
        if (doodles.isNotEmpty()) doodles else listOfNotNull(latestDoodle)
    }
    val effectiveLatest = allDoodles.firstOrNull() ?: latestDoodle
    val favoriteDoodles = remember(allDoodles) { allDoodles.filter { it.isFavorite } }
    val previewDoodle = remember(previewDoodleId, allDoodles) {
        previewDoodleId?.let { id -> allDoodles.firstOrNull { it.id == id } }
    }

    LaunchedEffect(isFullscreen) {
        viewportRevision++
    }

    val latestBitmap = remember(effectiveLatest?.id, effectiveLatest?.createdAtMillis) {
        effectiveLatest?.let { MediaHelper.decodeBase64ToBitmap(it.imageBase64) }
    }
    val timeFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("tr-TR")) }

    val sendAction: () -> Unit = {
        sending = true
        scope.launch {
            val bitmap = MediaHelper.renderDoodleStrokesToBitmap(
                strokes = strokes.toList()
            )
            val base64 = MediaHelper.compressBitmapToBase64(
                bitmap = bitmap,
                maxDimension = 480,
                quality = 82,
                usePng = true
            )
            when (val res = onSendDoodle(base64, note)) {
                is RepoResult.Error -> {
                    isError = true
                    statusMsg = res.message
                }
                is RepoResult.Success -> {
                    isError = false
                    statusMsg = "Çizim gönderildi ve widget güncellendi ♡"
                    strokes.clear()
                    activePoints = emptyList()
                    note = ""
                    strokeVersion++
                    viewportRevision++
                    isFullscreen = false
                }
            }
            sending = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Favori filtresi aktifken yalnızca favori çizimler galerisi gösterilir
        if (showFavoritesOnly) {
            if (favoriteDoodles.isEmpty()) {
                GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = IkappIcons.HeartOutline,
                            contentDescription = null,
                            tint = PrimaryCoral,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Henüz favori çizim yok",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Beğendiğin çizimlerin köşesindeki kalbe dokun; favori çizimler hiç silinmeden burada saklanır ♡",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                favoriteDoodles.forEach { item ->
                    DoodleHistoryFullCard(
                        item = item,
                        timeLabel = timeFormatter.format(Date(item.createdAtMillis)),
                        onOpenPreview = { previewDoodleId = item.id },
                        onSaveToGallery = { saveDoodleToGalleryAction(item) },
                        onToggleFavorite = {
                            scope.launch { onToggleFavorite(item.id) }
                        }
                    )
                }
            }
        } else {
        // Son çizim kartı (Widget önizlemesi)
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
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
                        label = if (effectiveLatest == null) {
                            "Widget Önizleme"
                        } else if (effectiveLatest.isMine) {
                            "Son Gönderdiğin"
                        } else {
                            "${effectiveLatest.senderName} çizdi"
                        }
                    )
                    if (effectiveLatest != null) {
                        Text(
                            text = timeFormatter.format(Date(effectiveLatest.createdAtMillis)),
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                    }
                }
                TextButton(
                    onClick = {
                        IkappDoodleWidgetProvider.notifyAllWidgets(context)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val mgr = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, IkappDoodleWidgetProvider::class.java)
                            if (mgr.isRequestPinAppWidgetSupported) {
                                mgr.requestPinAppWidget(provider, null, null)
                                widgetMsg = "Çizim widget'ı ekleme isteği gönderildi!"
                            } else {
                                widgetMsg = "Ana ekrana basılı tutup Widget'lar menüsünden 'ikapp Çizim & Not'u seç."
                            }
                        } else {
                            widgetMsg = "Ana ekrana basılı tutup Widget'lar menüsünden 'ikapp Çizim & Not'u seç."
                        }
                    }
                ) {
                    Text(
                        text = "+ Widget Ekle",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryCoral,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            if (widgetMsg != null) {
                Text(
                    text = widgetMsg.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(color = SuccessGreen)
                )
                Spacer(Modifier.height(6.dp))
            }

            if (latestBitmap != null && effectiveLatest != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(MediaHelper.DOODLE_BG_COLOR))
                        .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp))
                        .clickable { previewDoodleId = effectiveLatest.id }
                ) {
                    Image(
                        bitmap = latestBitmap.asImageBitmap(),
                        contentDescription = "Son çizim",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        onClick = { scope.launch { onToggleFavorite(effectiveLatest.id) } },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (effectiveLatest.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                                contentDescription = if (effectiveLatest.isFavorite) "Favoriden çıkar" else "Favorile",
                                tint = PrimaryCoral,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { saveDoodleToGalleryAction(effectiveLatest) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Download,
                                contentDescription = "Galeriye kaydet",
                                tint = InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                if (effectiveLatest.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "“${effectiveLatest.note}”",
                        style = MaterialTheme.typography.titleMedium.copy(color = InkPrimary)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfacePill),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Henüz çizim yok. Aşağıda ilk karalamanı yap ve $partnerName'in ana ekranına gönder ♡",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        // Çizim tahtası (küçük / büyütülebilir mod)
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Brush,
                        contentDescription = null,
                        tint = PrimaryCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(text = "Yeni Çizim", style = MaterialTheme.typography.titleMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isFullscreen = true },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = IkappIcons.Expand,
                            contentDescription = "Tam ekran çiz",
                            tint = PrimaryCoral,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                strokes.removeAt(strokes.lastIndex)
                                strokeVersion++
                                if (strokes.isEmpty()) {
                                    viewportRevision++
                                }
                            }
                        },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = IkappIcons.Undo,
                            contentDescription = "Geri al",
                            tint = if (strokes.isNotEmpty()) InkPrimary else InkSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            strokes.clear()
                            activePoints = emptyList()
                            strokeVersion++
                            viewportRevision++
                        },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = IkappIcons.Trash,
                            contentDescription = "Temizle",
                            tint = if (strokes.isNotEmpty()) ErrorRose else InkSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            DoodleDrawingCanvas(
                strokes = strokes,
                activePoints = activePoints,
                strokeVersion = strokeVersion,
                viewportRevision = viewportRevision,
                selectedColor = selectedColor,
                isEraser = isEraser,
                normalizedWidth = normalizedWidth,
                onStartStroke = { pt ->
                    activePoints = listOf(pt)
                    statusMsg = null
                },
                onAppendStroke = { pt ->
                    activePoints = activePoints + pt
                },
                onEndStroke = { colorArgb ->
                    if (activePoints.isNotEmpty()) {
                        strokes.add(
                            DoodleStroke(
                                points = activePoints,
                                colorArgb = colorArgb,
                                strokeWidth = normalizedWidth
                            )
                        )
                        activePoints = emptyList()
                        strokeVersion++
                    }
                },
                onCancelStroke = { activePoints = emptyList() },
                onTapDot = { pt, colorArgb ->
                    strokes.add(
                        DoodleStroke(
                            points = listOf(pt),
                            colorArgb = colorArgb,
                            strokeWidth = normalizedWidth
                        )
                    )
                    strokeVersion++
                    statusMsg = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )

            Spacer(Modifier.height(12.dp))

            DoodleControlsBar(
                selectedColor = selectedColor,
                isEraser = isEraser,
                normalizedWidth = normalizedWidth,
                onSelectColor = {
                    isEraser = false
                    selectedColor = it
                },
                onToggleEraser = { isEraser = !isEraser },
                onSelectWidth = { normalizedWidth = it }
            )

            Spacer(Modifier.height(12.dp))

            PillTextField(
                value = note,
                onValueChange = { if (it.length <= 100) note = it },
                placeholder = "Kısa bir not ekle (isteğe bağlı)...",
                leadingIcon = IkappIcons.HeartOutline
            )

            if (statusMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isError) ErrorRose else SuccessGreen
                    )
                )
            }

            Spacer(Modifier.height(12.dp))

            CoralPillButton(
                text = if (sending) "Gönderiliyor..." else "$partnerName'e Gönder",
                leadingIcon = IkappIcons.Send,
                enabled = !sending && (strokes.isNotEmpty() || note.isNotBlank()),
                onClick = sendAction,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isRemoteMode) {
                Spacer(Modifier.height(6.dp))
                SecondaryPillButton(
                    text = "Demo: $partnerName'den çizim al",
                    height = 42.dp,
                    onClick = onSimulatePartnerDoodle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Çizim Arşivi (son çizimler ve favoriler — hepsi favorilenebilir & büyütülebilir)
        if (allDoodles.size > 1 || favoriteDoodles.isNotEmpty()) {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Çizim Arşivi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    CategoryChipBadge(
                        label = "${favoriteDoodles.size} favori • ${allDoodles.size} çizim"
                    )
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    allDoodles.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                DoodleArchiveTile(
                                    item = item,
                                    timeLabel = timeFormatter.format(Date(item.createdAtMillis)),
                                    onOpenPreview = { previewDoodleId = item.id },
                                    onSaveToGallery = { saveDoodleToGalleryAction(item) },
                                    onToggleFavorite = {
                                        scope.launch { onToggleFavorite(item.id) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        } // end if (!showFavoritesOnly)
    }

    // Tam Ekran Çizim Görüntüleyici (Yakınlaştırma + İndir + Favori Kalp Butonu)
    if (previewDoodle != null) {
        FullscreenDoodleViewerDialog(
            item = previewDoodle,
            timeLabel = timeFormatter.format(Date(previewDoodle.createdAtMillis)),
            feedback = fullscreenFeedback,
            onSaveToGallery = { saveDoodleToGalleryAction(previewDoodle) },
            onToggleFavorite = {
                scope.launch { onToggleFavorite(previewDoodle.id) }
            },
            onDismiss = {
                previewDoodleId = null
                fullscreenFeedback = null
            }
        )
    }

    // Tam Ekran Çizim Modu
    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Üst bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = { isFullscreen = false },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(40.dp)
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
                            Text(
                                text = "Tam Ekran Çizim",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    if (strokes.isNotEmpty()) {
                                        strokes.removeAt(strokes.lastIndex)
                                        strokeVersion++
                                        if (strokes.isEmpty()) {
                                            viewportRevision++
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = IkappIcons.Undo,
                                        contentDescription = "Geri al",
                                        tint = if (strokes.isNotEmpty()) InkPrimary else InkSecondary.copy(alpha = 0.35f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    strokes.clear()
                                    activePoints = emptyList()
                                    strokeVersion++
                                    viewportRevision++
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = IkappIcons.Trash,
                                        contentDescription = "Temizle",
                                        tint = if (strokes.isNotEmpty()) ErrorRose else InkSecondary.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Dev çizim alanı (tam kenarlı, küçültülünce otomatik ölçeklenir)
                    DoodleDrawingCanvas(
                        strokes = strokes,
                        activePoints = activePoints,
                        strokeVersion = strokeVersion,
                        viewportRevision = viewportRevision,
                        selectedColor = selectedColor,
                        isEraser = isEraser,
                        normalizedWidth = normalizedWidth,
                        onStartStroke = { pt ->
                            activePoints = listOf(pt)
                            statusMsg = null
                        },
                        onAppendStroke = { pt ->
                            activePoints = activePoints + pt
                        },
                        onEndStroke = { colorArgb ->
                            if (activePoints.isNotEmpty()) {
                                strokes.add(
                                    DoodleStroke(
                                        points = activePoints,
                                        colorArgb = colorArgb,
                                        strokeWidth = normalizedWidth
                                    )
                                )
                                activePoints = emptyList()
                                strokeVersion++
                            }
                        },
                        onCancelStroke = { activePoints = emptyList() },
                        onTapDot = { pt, colorArgb ->
                            strokes.add(
                                DoodleStroke(
                                    points = listOf(pt),
                                    colorArgb = colorArgb,
                                    strokeWidth = normalizedWidth
                                )
                            )
                            strokeVersion++
                            statusMsg = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    // Alt kontrol paneli
                    GlassCard(
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DoodleControlsBar(
                            selectedColor = selectedColor,
                            isEraser = isEraser,
                            normalizedWidth = normalizedWidth,
                            onSelectColor = {
                                isEraser = false
                                selectedColor = it
                            },
                            onToggleEraser = { isEraser = !isEraser },
                            onSelectWidth = { normalizedWidth = it }
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PillTextField(
                                value = note,
                                onValueChange = { if (it.length <= 100) note = it },
                                placeholder = "Kısa not...",
                                modifier = Modifier.weight(1f)
                            )
                            CoralPillButton(
                                text = if (sending) "..." else "Gönder",
                                leadingIcon = IkappIcons.Send,
                                height = 50.dp,
                                enabled = !sending && (strokes.isNotEmpty() || note.isNotBlank()),
                                onClick = sendAction
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoodleDrawingCanvas(
    strokes: List<DoodleStroke>,
    activePoints: List<DoodleStrokePoint>,
    strokeVersion: Int,
    viewportRevision: Int,
    selectedColor: Color,
    isEraser: Boolean,
    normalizedWidth: Float,
    onStartStroke: (DoodleStrokePoint) -> Unit,
    onAppendStroke: (DoodleStrokePoint) -> Unit,
    onEndStroke: (Int) -> Unit,
    onCancelStroke: () -> Unit,
    onTapDot: (DoodleStrokePoint, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val hasSize = containerSize.width > 0 && containerSize.height > 0
    val drawColor = if (isEraser) Color(MediaHelper.DOODLE_BG_COLOR) else selectedColor

    val viewport = remember(containerSize, viewportRevision) {
        DoodleGeometry.computeAutoFitViewport(
            containerWidth = containerSize.width.toFloat(),
            containerHeight = containerSize.height.toFloat(),
            strokes = strokes,
            eraserColorArgb = MediaHelper.DOODLE_BG_COLOR
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(MediaHelper.DOODLE_BG_COLOR))
            .border(1.5.dp, Color(0xFFEED9E4), RoundedCornerShape(22.dp))
            .onSizeChanged { newSize ->
                containerSize = newSize
            }
            .pointerInput(viewport, hasSize, drawColor, normalizedWidth) {
                detectTapGestures { offset ->
                    if (!hasSize) return@detectTapGestures
                    val pt = DoodleGeometry.screenToWorld(offset.x, offset.y, viewport)
                    onTapDot(pt, drawColor.toArgb())
                }
            }
            .pointerInput(viewport, hasSize, drawColor, normalizedWidth) {
                detectDragGestures(
                    onDragStart = { start ->
                        if (!hasSize) return@detectDragGestures
                        onStartStroke(DoodleGeometry.screenToWorld(start.x, start.y, viewport))
                    },
                    onDrag = { change, _ ->
                        if (!hasSize) return@detectDragGestures
                        change.consume()
                        onAppendStroke(
                            DoodleGeometry.screenToWorld(change.position.x, change.position.y, viewport)
                        )
                    },
                    onDragEnd = { onEndStroke(drawColor.toArgb()) },
                    onDragCancel = onCancelStroke
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val _v = strokeVersion
            if (!hasSize) return@Canvas
            strokes.forEach { stroke ->
                drawWorldStroke(stroke, viewport)
            }
            if (activePoints.isNotEmpty()) {
                drawWorldStroke(
                    DoodleStroke(
                        points = activePoints,
                        colorArgb = drawColor.toArgb(),
                        strokeWidth = normalizedWidth
                    ),
                    viewport
                )
            }
        }
        if (strokes.isEmpty() && activePoints.isEmpty()) {
            Text(
                text = "Parmağınla buraya çiz ✎",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = InkSecondary.copy(alpha = 0.5f)
                ),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun DoodleControlsBar(
    selectedColor: Color,
    isEraser: Boolean,
    normalizedWidth: Float,
    onSelectColor: (Color) -> Unit,
    onToggleEraser: () -> Unit,
    onSelectWidth: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrushPalette.forEach { c ->
                    val active = !isEraser && selectedColor == c
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (active) 3.dp else 1.dp,
                                color = if (active) Color.White else Color(0x33000000),
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(c) }
                    )
                }
            }
            Surface(
                onClick = onToggleEraser,
                shape = CircleShape,
                color = if (isEraser) PrimaryCoralSoft else SurfacePill,
                border = BorderStroke(1.dp, if (isEraser) PrimaryCoral else Color.Transparent),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IkappIcons.Eraser,
                        contentDescription = "Silgi",
                        tint = if (isEraser) PrimaryCoral else InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Kalınlık:",
                style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
            )
            BrushWidths.forEach { (label, w) ->
                val active = normalizedWidth == w
                Surface(
                    onClick = { onSelectWidth(w) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) PrimaryCoralSoft else SurfacePill
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (active) PrimaryCoral else InkSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWorldStroke(
    stroke: DoodleStroke,
    viewport: DoodleViewport
) {
    val color = Color(stroke.colorArgb)
    val pxWidth = (stroke.strokeWidth * viewport.scale).coerceAtLeast(2f)
    if (stroke.points.size == 1) {
        val (sx, sy) = DoodleGeometry.worldToScreen(stroke.points.first(), viewport)
        drawCircle(
            color = color,
            radius = pxWidth / 2f,
            center = Offset(sx, sy)
        )
        return
    }
    val path = Path().apply {
        val (firstX, firstY) = DoodleGeometry.worldToScreen(stroke.points.first(), viewport)
        moveTo(firstX, firstY)
        for (i in 1 until stroke.points.size) {
            val (sx, sy) = DoodleGeometry.worldToScreen(stroke.points[i], viewport)
            lineTo(sx, sy)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = pxWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

@Composable
private fun DoodleArchiveTile(
    item: DoodleItem,
    timeLabel: String,
    onOpenPreview: () -> Unit,
    onSaveToGallery: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp = remember(item.id, item.createdAtMillis) {
        MediaHelper.decodeBase64ToBitmap(item.imageBase64)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.85f))
            .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPreview)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(MediaHelper.DOODLE_BG_COLOR))
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.note.ifBlank { "Çizim" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Surface(
                onClick = onToggleFavorite,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (item.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                        contentDescription = if (item.isFavorite) "Favoriden çıkar" else "Favorile",
                        tint = PrimaryCoral,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Surface(
                onClick = onSaveToGallery,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IkappIcons.Download,
                        contentDescription = "Galeriye kaydet",
                        tint = InkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Text(
            text = if (item.isMine) "Sen" else item.senderName,
            style = MaterialTheme.typography.labelMedium.copy(
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.note.ifBlank { timeLabel },
            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DoodleHistoryFullCard(
    item: DoodleItem,
    timeLabel: String,
    onOpenPreview: () -> Unit,
    onSaveToGallery: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val bmp = remember(item.id, item.createdAtMillis) {
        MediaHelper.decodeBase64ToBitmap(item.imageBase64)
    }
    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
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
                    label = if (item.isMine) "Senin Çizimin" else "${item.senderName} çizdi"
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSaveToGallery,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Download,
                        contentDescription = "Galeriye kaydet",
                        tint = InkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (item.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                        contentDescription = if (item.isFavorite) "Favoriden çıkar" else "Favorile",
                        tint = PrimaryCoral,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(MediaHelper.DOODLE_BG_COLOR))
                .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenPreview)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.note.ifBlank { "Favori çizim" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (item.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "“${item.note}”",
                style = MaterialTheme.typography.titleMedium.copy(color = InkPrimary)
            )
        }
    }
}

@Composable
private fun FullscreenDoodleViewerDialog(
    item: DoodleItem,
    timeLabel: String,
    feedback: Pair<String, Boolean>?,
    onSaveToGallery: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
) {
    val bmp = remember(item.id, item.createdAtMillis) {
        MediaHelper.decodeBase64ToBitmap(item.imageBase64)
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale <= 1.02f) Offset.Zero else offset + panChange
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF018121E))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.note.ifBlank { "Çizim" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 84.dp, horizontal = 12.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                        .transformable(state = transformState)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (item.isMine) "Senin Çizimin" else "${item.senderName} çizdi",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.78f))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onSaveToGallery,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Download,
                                contentDescription = "Galeriye kaydet",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (item.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                                contentDescription = if (item.isFavorite) "Favoriden çıkar" else "Favorile",
                                tint = PrimaryCoral,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Minimize,
                                contentDescription = "Kapat",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (feedback != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (feedback.second) ErrorRose else SuccessGreen,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 68.dp, start = 20.dp, end = 20.dp)
                ) {
                    Text(
                        text = feedback.first,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            if (item.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "“${item.note}”",
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
