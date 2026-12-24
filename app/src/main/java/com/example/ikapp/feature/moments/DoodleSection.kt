package com.example.ikapp.feature.moments

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import kotlinx.coroutines.launch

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
    onSendDoodle: suspend (imageBase64: String, note: String) -> RepoResult<Unit>,
    onSimulatePartnerDoodle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val strokes = remember { mutableStateListOf<DoodleStroke>() }
    var activePoints by remember { mutableStateOf<List<DoodleStrokePoint>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(BrushPalette.first()) }
    var isEraser by remember { mutableStateOf(false) }
    var normalizedWidth by remember { mutableFloatStateOf(0.024f) }
    var isFullscreen by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var widgetMsg by remember { mutableStateOf<String?>(null) }
    var strokeVersion by remember { mutableIntStateOf(0) }
    var viewportRevision by remember { mutableIntStateOf(0) }

    LaunchedEffect(isFullscreen) {
        viewportRevision++
    }

    val latestBitmap = remember(latestDoodle?.id, latestDoodle?.createdAtMillis) {
        latestDoodle?.let { MediaHelper.decodeBase64ToBitmap(it.imageBase64) }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")) }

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
                        label = if (latestDoodle == null) {
                            "Widget Önizleme"
                        } else if (latestDoodle.isMine) {
                            "Son Gönderdiğin"
                        } else {
                            "${latestDoodle.senderName} çizdi"
                        }
                    )
                    if (latestDoodle != null) {
                        Text(
                            text = timeFormatter.format(Date(latestDoodle.createdAtMillis)),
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

            if (latestBitmap != null && latestDoodle != null) {
                Image(
                    bitmap = latestBitmap.asImageBitmap(),
                    contentDescription = "Son çizim",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(MediaHelper.DOODLE_BG_COLOR))
                        .border(1.dp, Color(0xFFF0DCE6), RoundedCornerShape(20.dp))
                )
                if (latestDoodle.note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "“${latestDoodle.note}”",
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
