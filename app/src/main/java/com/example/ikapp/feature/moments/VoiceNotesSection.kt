package com.example.ikapp.feature.moments

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.data.VoiceNoteLockPolicy
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.model.VoiceNoteItem
import com.example.ikapp.core.util.AudioPlayerController
import com.example.ikapp.core.util.AudioRecorderController
import com.example.ikapp.core.util.MediaHelper
import com.example.ikapp.ui.theme.AccentLavender
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class UnlockPreset(val label: String) {
    NOW("Hemen"),
    MORNING("08:00"),
    TONIGHT("23:00"),
    CUSTOM("Saat Seç")
}

@Composable
fun VoiceNotesTabContent(
    partnerName: String,
    isRemoteMode: Boolean,
    voiceNotes: List<VoiceNoteItem>,
    showFavoritesOnly: Boolean,
    onUploadVoiceNote: suspend (title: String, audioBase64: String, durationSec: Int, unlockAtMillis: Long) -> RepoResult<Unit>,
    onLoadAudio: suspend (noteId: String) -> RepoResult<String>,
    onDeleteNote: suspend (noteId: String) -> RepoResult<Unit>,
    onToggleFavorite: suspend (noteId: String) -> RepoResult<Boolean>,
    onSimulatePartnerVoiceNote: (lockedForFuture: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val recorder = remember { AudioRecorderController(context) }
    val player = remember { AudioPlayerController(context) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            player.release()
        }
    }

    var titleInput by remember { mutableStateOf("") }
    var preset by remember { mutableStateOf(UnlockPreset.NOW) }
    var customUnlockMillis by remember { mutableLongStateOf(VoiceNoteLockPolicy.nextOccurrenceMillis(8, 0)) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var recordedAudio by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val timeFmt = remember { SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr-TR")) }
    val hhmmFmt = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            elapsedSec = 0
            while (isRecording && elapsedSec < MediaHelper.MAX_AUDIO_DURATION_SEC) {
                delay(1000L)
                elapsedSec += 1
            }
            if (isRecording) {
                val res = recorder.stopAndReadBase64()
                isRecording = false
                if (res != null) {
                    recordedAudio = res
                    isError = false
                    statusMsg = "Kayıt hazır (${res.second} sn)."
                }
            }
        }
    }

    fun startRecording() {
        player.stop()
        playingId = null
        recordedAudio = null
        if (recorder.start()) {
            isRecording = true
            isError = false
            statusMsg = null
        } else {
            isError = true
            statusMsg = "Mikrofon başlatılamadı."
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else {
            isError = true
            statusMsg = "Sesli not kaydetmek için mikrofon izni gerekli."
        }
    }

    val computedUnlockAt = when (preset) {
        UnlockPreset.NOW -> System.currentTimeMillis()
        UnlockPreset.MORNING -> VoiceNoteLockPolicy.nextOccurrenceMillis(8, 0, nowMillis)
        UnlockPreset.TONIGHT -> VoiceNoteLockPolicy.nextOccurrenceMillis(23, 0, nowMillis)
        UnlockPreset.CUSTOM -> customUnlockMillis
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Kayıt kartı
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Zaman Ayarlı Sesli Not", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "İyi geceler mesajı bırak, sadece seçtiğin saatte açılıp dinlensin (maks. 30 sn).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))

                PillTextField(
                    value = titleInput,
                    onValueChange = { if (it.length <= 60) titleInput = it },
                    placeholder = "Başlık (ör. Günaydın notu ☀️)"
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Açılış zamanı",
                    style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UnlockPreset.entries.forEach { p ->
                        val active = p == preset
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) PrimaryCoral else SurfacePill,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    preset = p
                                    if (p == UnlockPreset.CUSTOM) {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                customUnlockMillis =
                                                    VoiceNoteLockPolicy.nextOccurrenceMillis(h, m)
                                            },
                                            8,
                                            0,
                                            true
                                        ).show()
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (p == UnlockPreset.CUSTOM && preset == UnlockPreset.CUSTOM) {
                                        hhmmFmt.format(Date(customUnlockMillis))
                                    } else p.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (active) Color.White else InkSecondary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Büyük kayıt butonu
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) ErrorRose else PrimaryCoral)
                            .clickable {
                                if (isRecording) {
                                    val res = recorder.stopAndReadBase64()
                                    isRecording = false
                                    if (res != null) {
                                        recordedAudio = res
                                        isError = false
                                        statusMsg = "Kayıt hazır (${res.second} sn)."
                                    } else {
                                        isError = true
                                        statusMsg = "Kayıt alınamadı, tekrar dene."
                                    }
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) startRecording()
                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) IkappIcons.Stop else IkappIcons.Mic,
                            contentDescription = if (isRecording) "Kaydı durdur" else "Kayıt başlat",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            isRecording -> "Kaydediliyor... %02d:%02d / 00:30".format(0, elapsedSec)
                            recordedAudio != null -> "Hazır (${recordedAudio!!.second} sn) — dinle veya gönder"
                            else -> "Kaydetmek için dokun"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isRecording) ErrorRose else InkSecondary
                        )
                    )
                }

                if (recordedAudio != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                val data = recordedAudio ?: return@Surface
                                if (playingId == "preview") {
                                    player.stop()
                                    playingId = null
                                } else {
                                    playingId = "preview"
                                    player.play(
                                        id = "preview",
                                        audioBase64 = data.first,
                                        onComplete = { playingId = null },
                                        onError = {
                                            playingId = null
                                            isError = true
                                            statusMsg = it
                                        }
                                    )
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            color = SurfacePill,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (playingId == "preview") IkappIcons.Pause else IkappIcons.Play,
                                    contentDescription = "Önizle",
                                    tint = PrimaryCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Dinle", style = MaterialTheme.typography.labelLarge.copy(color = InkPrimary))
                            }
                        }

                        CoralPillButton(
                            text = if (sending) "Gönderiliyor..." else "Gönder",
                            leadingIcon = IkappIcons.Send,
                            height = 48.dp,
                            enabled = !sending,
                            onClick = {
                                val data = recordedAudio ?: return@CoralPillButton
                                sending = true
                                player.stop()
                                playingId = null
                                scope.launch {
                                    when (val res = onUploadVoiceNote(
                                        titleInput.ifBlank { "Sesli Not" },
                                        data.first,
                                        data.second,
                                        computedUnlockAt
                                    )) {
                                        is RepoResult.Error -> {
                                            isError = true
                                            statusMsg = res.message
                                        }
                                        is RepoResult.Success -> {
                                            isError = false
                                            statusMsg = if (preset == UnlockPreset.NOW) {
                                                "Sesli not gönderildi ♡"
                                            } else {
                                                "Zamanlı sesli not kilitlenip gönderildi 🔒"
                                            }
                                            recordedAudio = null
                                            titleInput = ""
                                        }
                                    }
                                    sending = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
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
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(onClick = { onSimulatePartnerVoiceNote(true) }) {
                            Text(
                                text = "Demo: Kilitli not",
                                style = MaterialTheme.typography.labelSmall.copy(color = PrimaryCoral)
                            )
                        }
                        TextButton(onClick = { onSimulatePartnerVoiceNote(false) }) {
                            Text(
                                text = "Demo: Açık not",
                                style = MaterialTheme.typography.labelSmall.copy(color = PrimaryCoral)
                            )
                        }
                    }
                }
            }
        }

        // Sesli not listesi (Favoriler filtresi AppBar butonundan yönetilir)
        val displayedNotes = if (showFavoritesOnly) voiceNotes.filter { it.isFavorite } else voiceNotes
        if (displayedNotes.isEmpty()) {
            item {
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (showFavoritesOnly) {
                            "Henüz favori sesli not yok. Beğendiğin notların kalp ikonuna dokunabilirsin."
                        } else {
                            "Henüz sesli not yok. $partnerName için ilk kaydını bırakabilirsin ♡"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(displayedNotes, key = { it.id }) { note ->
                val isUnlocked = VoiceNoteLockPolicy.isUnlocked(note.isMine, note.unlockAtMillis, nowMillis)
                val isPlaying = playingId == note.id
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isUnlocked) PrimaryCoral else SurfacePill)
                                .clickable {
                                    if (!isUnlocked) {
                                        isError = true
                                        statusMsg = "Bu sesli not henüz açılış saatine ulaşmadı (${hhmmFmt.format(Date(note.unlockAtMillis))})."
                                        return@clickable
                                    }
                                    if (isPlaying) {
                                        player.stop()
                                        playingId = null
                                    } else {
                                        scope.launch {
                                            when (val audioRes = onLoadAudio(note.id)) {
                                                is RepoResult.Error -> {
                                                    isError = true
                                                    statusMsg = audioRes.message
                                                }
                                                is RepoResult.Success -> {
                                                    playingId = note.id
                                                    player.play(
                                                        id = note.id,
                                                        audioBase64 = audioRes.data,
                                                        onComplete = { playingId = null },
                                                        onError = {
                                                            playingId = null
                                                            isError = true
                                                            statusMsg = it
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    !isUnlocked -> IkappIcons.Lock
                                    isPlaying -> IkappIcons.Pause
                                    else -> IkappIcons.Play
                                },
                                contentDescription = if (isUnlocked) "Oynat" else "Kilitli",
                                tint = if (isUnlocked) Color.White else PrimaryCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "${if (note.isMine) "Sen" else note.senderName} • ${note.durationSec} sn • ${timeFmt.format(Date(note.createdAtMillis))}",
                                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                            )
                            Spacer(Modifier.height(4.dp))
                            if (isUnlocked) {
                                CategoryChipBadge(
                                    label = "Dinlenebilir",
                                    backgroundColor = AccentMint,
                                    contentColor = SuccessGreen
                                )
                            } else {
                                CategoryChipBadge(
                                    label = VoiceNoteLockPolicy.remainingLockLabel(note.unlockAtMillis, nowMillis),
                                    backgroundColor = PrimaryCoralSoft,
                                    contentColor = PrimaryCoral
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    val res = onToggleFavorite(note.id)
                                    if (res is RepoResult.Error) {
                                        isError = true
                                        statusMsg = res.message
                                    }
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (note.isFavorite) IkappIcons.Heart else IkappIcons.HeartOutline,
                                contentDescription = if (note.isFavorite) "Favoriden çıkar" else "Favoriye ekle",
                                tint = if (note.isFavorite) PrimaryCoral else InkSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        if (note.isMine) {
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        player.stop()
                                        playingId = null
                                    }
                                    scope.launch { onDeleteNote(note.id) }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Trash,
                                    contentDescription = "Sil",
                                    tint = ErrorRose.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
