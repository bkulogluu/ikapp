package com.example.ikapp.feature.moments

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlin.math.roundToInt
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DailyPhotoTabContent(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    photos: List<DailyPhotoItem>,
    showFavoritesOnly: Boolean,
    onUploadPhoto: suspend (imageBase64: String, caption: String) -> RepoResult<Unit>,
    onToggleFavorite: suspend (photoId: String) -> RepoResult<Boolean>,
    onSimulatePartnerPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val todayKey = remember { IkappFormatters.formatDateKey() }
    val todayDisplay = remember { IkappFormatters.formatShortDate(System.currentTimeMillis()) }

    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingBase64 by remember { mutableStateOf<String?>(null) }
    var pendingSavePhoto by remember { mutableStateOf<DailyPhotoItem?>(null) }
    var fullscreenPhotoId by remember { mutableStateOf<String?>(null) }
    var fullscreenFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var captionInput by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(fullscreenFeedback) {
        if (fullscreenFeedback != null) {
            kotlinx.coroutines.delay(2400L)
            fullscreenFeedback = null
        }
    }

    fun performGallerySave(item: DailyPhotoItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                MediaHelper.saveBase64ImageToGallery(context, item.imageBase64, "ikapp_${item.dateKey}")
            }
            val msg = if (saved) "Fotoğraf galeriye kaydedildi ✓" else "Fotoğraf galeriye kaydedilemedi."
            isError = !saved
            statusMsg = msg
            if (fullscreenPhotoId != null) {
                fullscreenFeedback = msg to !saved
            }
        }
    }

    val storagePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val item = pendingSavePhoto
        pendingSavePhoto = null
        if (granted && item != null) {
            performGallerySave(item)
        } else {
            isError = true
            val msg = "Kaydetmek için depolama izni gerekiyor."
            statusMsg = msg
            if (fullscreenPhotoId != null) {
                fullscreenFeedback = msg to true
            }
        }
    }

    val savePhotoToGalleryAction: (DailyPhotoItem) -> Unit = { item ->
        val needsLegacyPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyPerm) {
            pendingSavePhoto = item
            storagePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            performGallerySave(item)
        }
    }

    val favoritePhotos = remember(photos) { photos.filter { it.isFavorite } }

    fun handlePickedUri(uri: Uri) {
        scope.launch {
            val base64 = withContext(Dispatchers.IO) {
                MediaHelper.uriToCompressedBase64(context, uri, maxDimension = 720, quality = 72)
            }
            if (base64 == null) {
                isError = true
                statusMsg = "Fotoğraf işlenemedi, lütfen başka bir görsel dene."
            } else {
                pendingBase64 = base64
                captionInput = ""
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) handlePickedUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingUri
        if (success && uri != null) {
            handlePickedUri(uri)
        }
    }

    fun openCameraInternal() {
        runCatching {
            val file = MediaHelper.createTempCaptureFile(context)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            pendingUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            isError = true
            statusMsg = "Kamera açılamadı. Galeriden seçmeyi deneyebilirsin."
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openCameraInternal()
        } else {
            isError = true
            statusMsg = "Kamera izni verilmedi. Galeriden fotoğraf seçebilirsin."
        }
    }

    val toggleFavAction: (String) -> Unit = { photoId ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val res = onToggleFavorite(photoId)
            if (res is RepoResult.Error) {
                isError = true
                statusMsg = res.message
            }
        }
    }

    val myToday = photos.firstOrNull { it.dateKey == todayKey && it.isMine }
    val partnerToday = photos.firstOrNull { it.dateKey == todayKey && !it.isMine }
    val olderGrouped = photos
        .filterNot { it.dateKey == todayKey }
        .groupBy { it.dateKey }
        .entries
        .sortedByDescending { it.key }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showFavoritesOnly) {
            if (favoritePhotos.isEmpty()) {
                item {
                    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Henüz favori fotoğraf yok",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Beğendiğin karelerin sağ üstündeki kalp ikonuna dokunarak burada saklayabilirsin.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(favoritePhotos.chunked(2)) { pair ->
                    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { item ->
                                TodayPhotoSlot(
                                    label = "${if (item.isMine) myName else item.senderName} • ${item.dateKey}",
                                    photo = item,
                                    emptyText = "",
                                    onToggleFavorite = toggleFavAction,
                                    onSaveToGallery = savePhotoToGalleryAction,
                                    onOpenFullscreen = { fullscreenPhotoId = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Bugünün Anlık Karesi", style = MaterialTheme.typography.titleMedium)
                        CategoryChipBadge(
                            label = todayDisplay,
                            backgroundColor = PrimaryCoralSoft,
                            contentColor = PrimaryCoral
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TodayPhotoSlot(
                            label = "$myName (Sen)",
                            photo = myToday,
                            emptyText = "Kareni paylaş",
                            onToggleFavorite = toggleFavAction,
                            onSaveToGallery = savePhotoToGalleryAction,
                            onOpenFullscreen = { fullscreenPhotoId = it },
                            modifier = Modifier.weight(1f)
                        )
                        TodayPhotoSlot(
                            label = partnerName,
                            photo = partnerToday,
                            emptyText = "Bekleniyor...",
                            onToggleFavorite = toggleFavAction,
                            onSaveToGallery = savePhotoToGalleryAction,
                            onOpenFullscreen = { fullscreenPhotoId = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CoralPillButton(
                            text = "Kamera",
                            leadingIcon = IkappIcons.Camera,
                            height = 46.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            onClick = {
                                statusMsg = null
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) openCameraInternal()
                                else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryPillButton(
                            text = "Galeri",
                            leadingIcon = IkappIcons.Gallery,
                            height = 46.dp,
                            horizontalPadding = 12.dp,
                            onClick = {
                                statusMsg = null
                                galleryLauncher.launch("image/*")
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (statusMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = statusMsg.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isError) ErrorRose else SuccessGreen
                            )
                        )
                    }

                    if (!isRemoteMode) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = onSimulatePartnerPhoto,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Demo: $partnerName'in bugünkü karesini al",
                                style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                            )
                        }
                    }
                }
            }

            if (olderGrouped.isNotEmpty()) {
                item {
                    Text(text = "Önceki Günler", style = MaterialTheme.typography.titleLarge)
                }
                items(olderGrouped, key = { it.key }) { (dateKey, dayPhotos) ->
                    GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = dateKey,
                            style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            dayPhotos.sortedByDescending { it.isMine }.forEach { item ->
                                TodayPhotoSlot(
                                    label = if (item.isMine) myName else item.senderName,
                                    photo = item,
                                    emptyText = "",
                                    onToggleFavorite = toggleFavAction,
                                    onSaveToGallery = savePhotoToGalleryAction,
                                    onOpenFullscreen = { fullscreenPhotoId = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (dayPhotos.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Tam Ekran Fotoğraf Görüntüleyici
    val fullPhoto = fullscreenPhotoId?.let { id -> photos.firstOrNull { it.id == id } }
    if (fullPhoto != null) {
        val fullBitmap = remember(fullPhoto.id, fullPhoto.createdAtMillis) {
            MediaHelper.decodeBase64ToBitmap(fullPhoto.imageBase64)
        }
        var scale by remember(fullPhoto.id) { mutableFloatStateOf(1f) }
        var offset by remember(fullPhoto.id) { mutableStateOf(Offset.Zero) }

        Dialog(
            onDismissRequest = { fullscreenPhotoId = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF216101B))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                fun clampOffset(targetScale: Float, candidate: Offset): Offset {
                    if (targetScale <= 1.01f) return Offset.Zero
                    val maxX = (maxW * (targetScale - 1f)) / 2f
                    val maxY = (maxH * (targetScale - 1f)) / 2f
                    return Offset(
                        x = candidate.x.coerceIn(-maxX, maxX),
                        y = candidate.y.coerceIn(-maxY, maxY)
                    )
                }

                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap.asImageBitmap(),
                        contentDescription = fullPhoto.caption.ifBlank { fullPhoto.senderName },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 72.dp, horizontal = 8.dp)
                            .pointerInput(fullPhoto.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.05f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                            offset = Offset.Zero
                                        }
                                    }
                                )
                            }
                            .pointerInput(fullPhoto.id, maxW, maxH) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    offset = if (newScale <= 1.01f) {
                                        Offset.Zero
                                    } else {
                                        clampOffset(newScale, offset + pan)
                                    }
                                }
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }

                // Üst bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (fullPhoto.isMine) "$myName (Sen)" else fullPhoto.senderName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = fullPhoto.dateKey,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            onClick = { savePhotoToGalleryAction(fullPhoto) },
                            shape = CircleShape,
                            color = Color(0x33FFFFFF),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IkappIcons.Download,
                                    contentDescription = "Galeriye kaydet",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { toggleFavAction(fullPhoto.id) },
                            shape = CircleShape,
                            color = Color(0x33FFFFFF),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (fullPhoto.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                                    contentDescription = if (fullPhoto.isFavorite) "Favoriden çıkar" else "Favoriye ekle",
                                    tint = if (fullPhoto.isFavorite) PrimaryCoral else Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { fullscreenPhotoId = null },
                            shape = CircleShape,
                            color = Color(0x33FFFFFF),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IkappIcons.Minimize,
                                    contentDescription = "Kapat",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                fullscreenFeedback?.let { (fbMsg, fbError) ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (fbError) ErrorRose.copy(alpha = 0.92f) else SuccessGreen.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 68.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Text(
                            text = fbMsg,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }

                // Alt yakınlaştırma kontrolleri ve açıklama çubuğu
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x88000000)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Surface(
                                onClick = {
                                    val next = (scale - 0.5f).coerceIn(1f, 4f)
                                    scale = next
                                    offset = clampOffset(next, offset)
                                },
                                enabled = scale > 1.01f,
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = if (scale > 1.01f) Color.White else Color.White.copy(alpha = 0.4f),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                shape = RoundedCornerShape(50),
                                color = Color(0x28FFFFFF)
                            ) {
                                Text(
                                    text = "${(scale * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    val next = (scale + 0.5f).coerceIn(1f, 4f)
                                    scale = next
                                    offset = clampOffset(next, offset)
                                },
                                enabled = scale < 3.99f,
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = if (scale < 3.99f) Color.White else Color.White.copy(alpha = 0.4f),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (fullPhoto.caption.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0x66000000)
                        ) {
                            Text(
                                text = fullPhoto.caption,
                                style = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val readyBase64 = pendingBase64
    if (readyBase64 != null) {
        val previewBitmap = remember(readyBase64) { MediaHelper.decodeBase64ToBitmap(readyBase64) }
        AlertDialog(
            onDismissRequest = { if (!uploading) pendingBase64 = null },
            containerColor = Color(0xFFFDF7FA),
            shape = RoundedCornerShape(28.dp),
            title = { Text("Bu Anı Paylaş", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }
                    PillTextField(
                        value = captionInput,
                        onValueChange = { if (it.length <= 120) captionInput = it },
                        placeholder = "Kısa bir not yaz (isteğe bağlı)..."
                    )
                }
            },
            confirmButton = {
                CoralPillButton(
                    text = if (uploading) "Yükleniyor..." else "Paylaş",
                    height = 44.dp,
                    enabled = !uploading,
                    onClick = {
                        uploading = true
                        scope.launch {
                            when (val res = onUploadPhoto(readyBase64, captionInput)) {
                                is RepoResult.Error -> {
                                    isError = true
                                    statusMsg = res.message
                                }
                                is RepoResult.Success -> {
                                    isError = false
                                    statusMsg = "Bugünkü karen paylaşıldı ♡"
                                }
                            }
                            uploading = false
                            pendingBase64 = null
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { if (!uploading) pendingBase64 = null }) {
                    Text("Vazgeç", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun TodayPhotoSlot(
    label: String,
    photo: DailyPhotoItem?,
    emptyText: String,
    onToggleFavorite: (String) -> Unit,
    onSaveToGallery: (DailyPhotoItem) -> Unit,
    onOpenFullscreen: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photo?.id, photo?.createdAtMillis) {
        photo?.let { MediaHelper.decodeBase64ToBitmap(it.imageBase64) }
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(20.dp))
                .background(SurfacePill)
                .then(
                    if (photo != null && bitmap != null) {
                        Modifier.clickable { onOpenFullscreen(photo.id) }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null && photo != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xCCFFFFFF))
                        .clickable { onToggleFavorite(photo.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (photo.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                        contentDescription = if (photo.isFavorite) "Favoriden çıkar" else "Favorile",
                        tint = if (photo.isFavorite) PrimaryCoral else InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xCCFFFFFF))
                        .clickable { onSaveToGallery(photo) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.Download,
                        contentDescription = "Galeriye kaydet",
                        tint = InkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = IkappIcons.Camera,
                        contentDescription = null,
                        tint = InkSecondary.copy(alpha = 0.45f),
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        if (!photo?.caption.isNullOrBlank()) {
            Text(
                text = photo?.caption.orEmpty(),
                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                maxLines = 2
            )
        }
    }
}
