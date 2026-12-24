package com.example.ikapp.feature.moments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.SettingsCircleButton
import com.example.ikapp.core.model.DailyPhotoItem
import com.example.ikapp.core.model.DoodleItem
import com.example.ikapp.core.model.VoiceNoteItem
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.SurfacePill

enum class MomentsSubTab(val label: String) {
    DOODLE("Çizim"),
    PHOTO("Fotoğraf"),
    VOICE("Sesli Not")
}

@Composable
fun MomentsHubScreen(
    selectedTab: MomentsSubTab,
    onSelectTab: (MomentsSubTab) -> Unit,
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    latestDoodle: DoodleItem?,
    doodles: List<DoodleItem>,
    dailyPhotos: List<DailyPhotoItem>,
    voiceNotes: List<VoiceNoteItem>,
    onSendDoodle: suspend (imageBase64: String, note: String) -> RepoResult<Unit>,
    onToggleDoodleFavorite: suspend (doodleId: String) -> RepoResult<Boolean>,
    onSimulatePartnerDoodle: () -> Unit,
    onUploadDailyPhoto: suspend (imageBase64: String, caption: String) -> RepoResult<Unit>,
    onTogglePhotoFavorite: suspend (photoId: String) -> RepoResult<Boolean>,
    onSimulatePartnerPhoto: () -> Unit,
    onUploadVoiceNote: suspend (title: String, audioBase64: String, durationSec: Int, unlockAtMillis: Long) -> RepoResult<Unit>,
    onLoadVoiceNoteAudio: suspend (noteId: String) -> RepoResult<String>,
    onDeleteVoiceNote: suspend (noteId: String) -> RepoResult<Unit>,
    onToggleVoiceNoteFavorite: suspend (noteId: String) -> RepoResult<Boolean>,
    onSimulatePartnerVoiceNote: (lockedForFuture: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val foldable = LocalFoldableMetrics.current
    var showFavoritesOnly by remember { mutableStateOf(false) }

    val supportsFavorites = true
    val activeFavoriteCount = when (selectedTab) {
        MomentsSubTab.DOODLE -> doodles.count { it.isFavorite }
        MomentsSubTab.PHOTO -> dailyPhotos.count { it.isFavorite }
        MomentsSubTab.VOICE -> voiceNotes.count { it.isFavorite }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = foldable.maxContentWidth)
                .padding(top = if (foldable.isCoverScreen) 8.dp else 12.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = foldable.horizontalPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Anlık Bağ", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = if (showFavoritesOnly && supportsFavorites) {
                            "Yalnızca favorilerin gösteriliyor"
                        } else {
                            "Çizim bırak, günün karesini paylaş, sesli not gönder."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (supportsFavorites) {
                        Surface(
                            onClick = { showFavoritesOnly = !showFavoritesOnly },
                            shape = RoundedCornerShape(24.dp),
                            color = if (showFavoritesOnly) PrimaryCoral else Color.White.copy(alpha = 0.88f),
                            border = BorderStroke(
                                1.dp,
                                if (showFavoritesOnly) PrimaryCoral else Color(0xCCFFFFFF)
                            ),
                            shadowElevation = if (showFavoritesOnly) 6.dp else 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (showFavoritesOnly) IkappIcons.Heart else IkappIcons.HeartOutline,
                                    contentDescription = "Favoriler filtresi",
                                    tint = if (showFavoritesOnly) Color.White else PrimaryCoral,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "$activeFavoriteCount",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (showFavoritesOnly) Color.White else InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                    SettingsCircleButton(onClick = onOpenSettings)
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(30.dp),
                color = SurfacePill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MomentsSubTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(26.dp))
                                .background(if (selected) Color.White else Color.Transparent)
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) InkPrimary else InkSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (selectedTab) {
            MomentsSubTab.DOODLE -> DoodleTabContent(
                partnerName = partnerName,
                isRemoteMode = isRemoteMode,
                latestDoodle = latestDoodle,
                doodles = doodles,
                showFavoritesOnly = showFavoritesOnly,
                onSendDoodle = onSendDoodle,
                onToggleFavorite = onToggleDoodleFavorite,
                onSimulatePartnerDoodle = onSimulatePartnerDoodle,
                modifier = Modifier.weight(1f)
            )

            MomentsSubTab.PHOTO -> DailyPhotoTabContent(
                myName = myName,
                partnerName = partnerName,
                isRemoteMode = isRemoteMode,
                photos = dailyPhotos,
                showFavoritesOnly = showFavoritesOnly,
                onUploadPhoto = onUploadDailyPhoto,
                onToggleFavorite = onTogglePhotoFavorite,
                onSimulatePartnerPhoto = onSimulatePartnerPhoto,
                modifier = Modifier.weight(1f)
            )

            MomentsSubTab.VOICE -> VoiceNotesTabContent(
                partnerName = partnerName,
                isRemoteMode = isRemoteMode,
                voiceNotes = voiceNotes,
                showFavoritesOnly = showFavoritesOnly,
                onUploadVoiceNote = onUploadVoiceNote,
                onLoadAudio = onLoadVoiceNoteAudio,
                onDeleteNote = onDeleteVoiceNote,
                onToggleFavorite = onToggleVoiceNoteFavorite,
                onSimulatePartnerVoiceNote = onSimulatePartnerVoiceNote,
                modifier = Modifier.weight(1f)
            )
        }
        }
    }
}
