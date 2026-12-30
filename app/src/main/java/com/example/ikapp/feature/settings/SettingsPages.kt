package com.example.ikapp.feature.settings

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.ProfileAvatarCircle
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.core.model.CityPreset
import com.example.ikapp.core.model.CityPresets
import com.example.ikapp.core.model.CoupleInfo
import com.example.ikapp.core.model.HapticStrength
import com.example.ikapp.core.model.MoodType
import com.example.ikapp.core.model.SecuritySettings
import com.example.ikapp.core.model.UserProfile
import com.example.ikapp.core.util.HapticAndNotificationHelper
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.DividerSoft
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import com.example.ikapp.widget.IkappDistanceWidgetProvider
import com.example.ikapp.widget.IkappDoodleWidgetProvider

internal enum class SettingsPage(
    val title: String,
    val subtitle: String
) {
    HOME("Ayarlar", "Kategori seçerek tercihlerini düzenle"),
    PROFILE("Profil & Konum", "Profil fotoğrafı, ruh hali ve konum"),
    NOTIFICATIONS("Bildirim & Titreşim", "Canlı bağlantı, izinler ve kalp atışı"),
    WIDGETS_SYNC("Widget & Bulut", "Ana ekran widget'ları ve Cloudflare D1"),
    SECURITY("Güvenlik & Gizlilik", "PIN, biyometrik kilit ve ekran koruması"),
    SESSION("Oturum & Eşleşme", "Oda kodu ve oturum yönetimi")
}

private fun copyRoomCode(context: Context, roomCode: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("ikapp_code", roomCode))
    Toast.makeText(context, "Bağlantı kodu kopyalandı: $roomCode", Toast.LENGTH_SHORT).show()
}

@Composable
internal fun SettingsHomePage(
    user: UserProfile,
    couple: CoupleInfo,
    isRemote: Boolean,
    serviceRunning: Boolean,
    hapticStrength: HapticStrength,
    securitySettings: SecuritySettings,
    onOpenPage: (SettingsPage) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Kompakt Profil Özet Kartı
        GlassCard(
            cornerRadius = 26.dp,
            onClick = { onOpenPage(SettingsPage.PROFILE) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileAvatarCircle(
                    displayName = user.displayName,
                    avatarBase64 = user.avatarBase64,
                    size = 54.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PrimaryCoralSoft
                        ) {
                            Text(
                                text = "${user.mood.emoji} ${user.mood.label}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PrimaryCoral,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${user.city.name} • Kod: ${couple.roomCode}",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            onClick = { copyRoomCode(context, couple.roomCode) },
                            shape = CircleShape,
                            color = PrimaryCoralSoft
                        ) {
                            Box(
                                modifier = Modifier.padding(5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Copy,
                                    contentDescription = "Kodu kopyala",
                                    tint = PrimaryCoral,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
                Icon(
                    imageVector = IkappIcons.ChevronRight,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (!couple.partnerConnected) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRose.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "${couple.partnerName} şu an oturumdan ayrıldı • Aynı kodla tekrar katılabilir",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ErrorRose,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Kategori Menüsü
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            SettingsCategoryMenuRow(
                icon = IkappIcons.Bell,
                title = "Bildirim & Titreşim",
                subtitle = "Canlı bağlantı: ${if (serviceRunning) "Aktif" else "Kapalı"} • ${hapticStrength.label}",
                badgeLabel = if (serviceRunning) "Canlı" else null,
                badgeBg = AccentMint,
                badgeFg = SuccessGreen,
                onClick = { onOpenPage(SettingsPage.NOTIFICATIONS) }
            )
            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 10.dp))
            SettingsCategoryMenuRow(
                icon = IkappIcons.Widget,
                title = "Widget & Bulut",
                subtitle = "${if (isRemote) "D1 Canlı" else "Yerel Demo"} • Ana ekran widget'ları",
                badgeLabel = if (isRemote) "Canlı" else "Yerel",
                badgeBg = if (isRemote) AccentMint else SurfacePill,
                badgeFg = if (isRemote) SuccessGreen else InkSecondary,
                onClick = { onOpenPage(SettingsPage.WIDGETS_SYNC) }
            )
            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 10.dp))
            SettingsCategoryMenuRow(
                icon = IkappIcons.Shield,
                title = "Güvenlik & Gizlilik",
                subtitle = "PIN Kilidi: ${if (securitySettings.isLockEnabled) "Aktif" else "Kapalı"}",
                onClick = { onOpenPage(SettingsPage.SECURITY) }
            )
            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 10.dp))
            SettingsCategoryMenuRow(
                icon = IkappIcons.Key,
                title = "Oturum & Eşleşme",
                subtitle = "Kod: ${couple.roomCode} • ${if (couple.partnerConnected) "${couple.partnerName} bağlı" else "${couple.partnerName} ayrıldı"}",
                onClick = { onOpenPage(SettingsPage.SESSION) }
            )
        }
    }
}

@Composable
internal fun SettingsProfilePage(
    user: UserProfile,
    couple: CoupleInfo,
    isRemote: Boolean,
    isUpdatingPhoto: Boolean,
    photoStatusMessage: String?,
    photoStatusIsError: Boolean,
    onPickFromGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onUpdateProfile: (name: String, city: CityPreset, mood: MoodType) -> Unit,
    onOpenMyCityPicker: () -> Unit,
    onOpenPartnerCityPicker: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // İsteğe Bağlı Profil Fotoğrafı
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profil Fotoğrafı",
                    style = MaterialTheme.typography.titleMedium
                )
                CategoryChipBadge(
                    label = "İsteğe bağlı",
                    backgroundColor = SurfacePill,
                    contentColor = InkSecondary
                )
            }
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clickable(enabled = !isUpdatingPhoto, onClick = onPickFromGallery),
                    contentAlignment = Alignment.Center
                ) {
                    ProfileAvatarCircle(
                        displayName = user.displayName,
                        avatarBase64 = user.avatarBase64,
                        size = 92.dp,
                        borderColor = Color.White,
                        borderWidth = 3.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = PrimaryCoral,
                        border = BorderStroke(2.dp, Color.White),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Camera,
                                contentDescription = "Profil fotoğrafı seç",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (user.avatarBase64 != null) {
                        "Eşin de bu fotoğrafı görebilir."
                    } else {
                        "İsteğe bağlı • İstersen ekle, yoksa baş harfin görünür."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryPillButton(
                        text = "Galeri",
                        leadingIcon = IkappIcons.Gallery,
                        height = 44.dp,
                        horizontalPadding = 12.dp,
                        onClick = { if (!isUpdatingPhoto) onPickFromGallery() },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryPillButton(
                        text = "Kamera",
                        leadingIcon = IkappIcons.Camera,
                        height = 44.dp,
                        horizontalPadding = 12.dp,
                        onClick = { if (!isUpdatingPhoto) onTakePhoto() },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (user.avatarBase64 != null) {
                    TextButton(
                        enabled = !isUpdatingPhoto,
                        onClick = onRemovePhoto
                    ) {
                        Icon(
                            imageVector = IkappIcons.Trash,
                            contentDescription = null,
                            tint = ErrorRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Fotoğrafı Kaldır",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = ErrorRose,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
                if (isUpdatingPhoto) {
                    Text(
                        text = "Kaydediliyor...",
                        style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                    )
                } else if (!photoStatusMessage.isNullOrBlank()) {
                    Text(
                        text = photoStatusMessage,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (photoStatusIsError) ErrorRose else SuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Ruh Halin (12 seçenek yatay kaydırılabilir)
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Şu anki ruh halin",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryCoralSoft
                    ) {
                        Text(
                            text = "${user.mood.emoji} ${user.mood.label}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryCoral,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "Kaydır →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = InkSecondary.copy(alpha = 0.75f)
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(MoodType.entries, key = { it.name }) { mood ->
                    val selected = user.mood == mood
                    Surface(
                        onClick = { onUpdateProfile(user.displayName, user.city, mood) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) PrimaryCoral else Color.White
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = mood.emoji,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = mood.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) PrimaryCoral else InkPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Konum & Saat Farkı
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Text(text = "Konum & Saat Farkı", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            SettingsRowItem(
                title = "Senin şehrin",
                subtitle = "${user.city.name}, ${user.city.country}",
                icon = IkappIcons.Location,
                onClick = onOpenMyCityPicker
            )
            if (!isRemote) {
                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                SettingsRowItem(
                    title = "${couple.partnerName}'in şehri (önizleme)",
                    subtitle = "${couple.partnerCity.name}, ${couple.partnerCity.country}",
                    icon = IkappIcons.HeartOutline,
                    onClick = onOpenPartnerCityPicker
                )
            }
        }
    }
}

@Composable
internal fun SettingsNotificationsPage(
    serviceRunning: Boolean,
    liveSyncEnabled: Boolean,
    notifGranted: Boolean,
    batteryUnrestricted: Boolean,
    hapticStrength: HapticStrength,
    nudgeCooldownSeconds: Int,
    notifTestMessage: String?,
    notifTestIsError: Boolean,
    onToggleLiveSync: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onSetHapticStrength: (HapticStrength) -> Unit,
    onSetNudgeCooldownSeconds: (Int) -> Unit,
    onTestHaptic: () -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Arka Plan & Anlık Bildirimler
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = IkappIcons.Bell,
                        contentDescription = null,
                        tint = PrimaryCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(text = "Arka Plan & Anlık Bildirimler", style = MaterialTheme.typography.titleMedium)
                }
                CategoryChipBadge(
                    label = if (serviceRunning) "Canlı ✓" else "Kapalı",
                    backgroundColor = if (serviceRunning) AccentMint else SurfacePill,
                    contentColor = if (serviceRunning) SuccessGreen else InkSecondary
                )
            }

            Spacer(Modifier.height(10.dp))
            ToggleSettingRow(
                title = "Canlı Arka Plan Bağlantısı",
                subtitle = "Uygulama kapalıyken bile bildirim ve widget'ları anında yakalar",
                checked = liveSyncEnabled,
                onCheckedChange = onToggleLiveSync
            )

            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
            SettingsRowItem(
                title = "Bildirim İzni",
                subtitle = if (notifGranted) "Aktif ✓" else "Kapalı — Açmak için dokun",
                icon = IkappIcons.Bell,
                onClick = {
                    if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        onRequestNotificationPermission()
                    }
                }
            )

            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
            SettingsRowItem(
                title = "Pil Optimizasyonu",
                subtitle = if (batteryUnrestricted) {
                    "Sınırsız ✓ (Arka planda kapanmaz)"
                } else {
                    "Kısıtlı — Dokun ve Sınırsız Yap"
                },
                icon = IkappIcons.Shield,
                onClick = {
                    HapticAndNotificationHelper.openBatteryOptimizationSettings(context)
                }
            )

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (notifTestMessage != null) {
                    Text(
                        text = notifTestMessage,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (notifTestIsError) ErrorRose else SuccessGreen
                        ),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = onTestNotification) {
                    Text(
                        text = "Test Bildirimi",
                        style = MaterialTheme.typography.labelLarge.copy(color = PrimaryCoral)
                    )
                }
            }
        }

        // Kalp Atışı & Titreşim Ayarları
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = IkappIcons.Heart,
                        contentDescription = null,
                        tint = PrimaryCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(text = "Kalp Atışı & Titreşim", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = onTestHaptic) {
                    Text(
                        text = "Test Et",
                        style = MaterialTheme.typography.labelLarge.copy(color = PrimaryCoral)
                    )
                }
            }

            Text(
                text = "Titreşim şiddeti",
                style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HapticStrength.entries.forEach { strength ->
                    val selected = hapticStrength == strength
                    Surface(
                        onClick = { onSetHapticStrength(strength) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strength.label,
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
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Gönderim aralığı (bekleme süresi)",
                style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(3, 5, 10, 15).forEach { seconds ->
                    val selected = nudgeCooldownSeconds == seconds
                    Surface(
                        onClick = { onSetNudgeCooldownSeconds(seconds) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "$seconds sn",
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
            }
        }
    }
}

@Composable
internal fun SettingsWidgetsSyncPage(
    apiBaseUrl: String,
    isRemote: Boolean,
    isSyncing: Boolean,
    syncError: String?,
    syncMessage: String?,
    notifGranted: Boolean,
    widgetMessage: String?,
    onWidgetMessage: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenServerDialog: () -> Unit,
    onSyncNowClick: () -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Ana Ekran Widget'ları
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Ana Ekran Widget'ları", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Mesafe sayacı ve canlı çizim notlarını ana ekranına ekle.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                CategoryChipBadge(label = "Faz 1 & 2")
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoralPillButton(
                    text = "Mesafe Widget'ı",
                    leadingIcon = IkappIcons.Widget,
                    height = 46.dp,
                    onClick = {
                        IkappDistanceWidgetProvider.notifyAllWidgets(context)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val mgr = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, IkappDistanceWidgetProvider::class.java)
                            if (mgr.isRequestPinAppWidgetSupported) {
                                mgr.requestPinAppWidget(provider, null, null)
                                onWidgetMessage("Mesafe widget ekleme isteği gönderildi!")
                            } else {
                                onWidgetMessage("Ana ekrana basılı tutup Widget'lar menüsünden ikapp'ı ekleyebilirsin.")
                            }
                        } else {
                            onWidgetMessage("Ana ekrana basılı tutup Widget'lar menüsünden ikapp'ı ekleyebilirsin.")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    text = "Çizim Widget'ı",
                    leadingIcon = IkappIcons.Brush,
                    height = 46.dp,
                    onClick = {
                        IkappDoodleWidgetProvider.notifyAllWidgets(context)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val mgr = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, IkappDoodleWidgetProvider::class.java)
                            if (mgr.isRequestPinAppWidgetSupported) {
                                mgr.requestPinAppWidget(provider, null, null)
                                onWidgetMessage("Çizim widget ekleme isteği gönderildi!")
                            } else {
                                onWidgetMessage("Ana ekrana basılı tutup Widget'lar menüsünden 'ikapp Çizim & Not'u ekleyebilirsin.")
                            }
                        } else {
                            onWidgetMessage("Ana ekrana basılı tutup Widget'lar menüsünden 'ikapp Çizim & Not'u ekleyebilirsin.")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 10.dp))
                SettingsRowItem(
                    title = "Anlık Bildirimler",
                    subtitle = if (notifGranted) "Aktif — dürtme, çizim ve fotoğraflar bildirilir" else "Açmak için dokun (Android 13+)",
                    icon = IkappIcons.Bell,
                    onClick = {
                        if (!notifGranted) {
                            onRequestNotificationPermission()
                        }
                    }
                )
            }
            if (widgetMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = widgetMessage,
                    style = MaterialTheme.typography.labelMedium.copy(color = SuccessGreen)
                )
            }
        }

        // Cloudflare D1 Bulut Senkron
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Cloudflare D1 Senkron", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (isRemote) apiBaseUrl else "Şu an yerel demo modunda çalışıyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CategoryChipBadge(
                    label = if (isRemote) "Canlı" else "Yerel",
                    backgroundColor = if (isRemote) AccentMint else SurfacePill,
                    contentColor = if (isRemote) SuccessGreen else InkSecondary
                )
            }
            if (syncError != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = syncError,
                    style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose)
                )
            } else if (syncMessage != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = syncMessage,
                    style = MaterialTheme.typography.labelMedium.copy(color = SuccessGreen)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryPillButton(
                    text = if (isRemote) "URL Değiştir" else "D1 Bağla",
                    height = 44.dp,
                    onClick = onOpenServerDialog,
                    modifier = Modifier.weight(1f)
                )
                if (isRemote) {
                    CoralPillButton(
                        text = if (isSyncing) "Eşitleniyor..." else "Şimdi Eşitle",
                        height = 44.dp,
                        enabled = !isSyncing,
                        onClick = onSyncNowClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsSecurityPage(
    securitySettings: SecuritySettings,
    canUseBiometrics: Boolean,
    onOpenPinSetup: () -> Unit,
    onDisableLock: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleScreenshotBlock: (Boolean) -> Unit
) {
    GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = IkappIcons.Shield,
                contentDescription = null,
                tint = PrimaryCoral,
                modifier = Modifier.size(20.dp)
            )
            Text(text = "Güvenlik ve Gizlilik", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(12.dp))

        ToggleSettingRow(
            title = "PIN Kilidi",
            subtitle = if (securitySettings.isLockEnabled) "Aktif — 30 sn sonra kilitlenir" else "Kapalı",
            checked = securitySettings.isLockEnabled,
            onCheckedChange = { enable ->
                if (enable) onOpenPinSetup() else onDisableLock()
            }
        )

        if (securitySettings.isLockEnabled) {
            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow(
                title = "Biyometrik Kilit",
                subtitle = if (canUseBiometrics) "Parmak izi / Yüz tanıma ile aç" else "Bu cihazda desteklenmiyor",
                checked = securitySettings.isBiometricEnabled && canUseBiometrics,
                enabled = canUseBiometrics,
                onCheckedChange = onToggleBiometric
            )
            HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
            SettingsRowItem(
                title = "PIN Kodunu Değiştir",
                subtitle = "4 haneli yeni kod belirle",
                icon = IkappIcons.Key,
                onClick = onOpenPinSetup
            )
        }

        HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
        ToggleSettingRow(
            title = "Ekran Görüntüsünü Engelle",
            subtitle = "FLAG_SECURE ile özel anıları koru",
            checked = securitySettings.isScreenshotBlocked,
            onCheckedChange = onToggleScreenshotBlock
        )
    }
}

@Composable
internal fun SettingsSessionPage(
    couple: CoupleInfo,
    onRequestLeave: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val formattedCode = if (couple.roomCode.length == 6) {
        "${couple.roomCode.substring(0, 3)} ${couple.roomCode.substring(3, 6)}"
    } else {
        couple.roomCode
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Oda Bilgileri", style = MaterialTheme.typography.titleMedium)
                CategoryChipBadge(
                    label = if (couple.partnerConnected) "${couple.partnerName} bağlı" else "${couple.partnerName} ayrıldı",
                    backgroundColor = if (couple.partnerConnected) AccentMint else ErrorRose.copy(alpha = 0.1f),
                    contentColor = if (couple.partnerConnected) SuccessGreen else ErrorRose
                )
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                onClick = { copyRoomCode(context, couple.roomCode) },
                shape = RoundedCornerShape(18.dp),
                color = PrimaryCoralSoft.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bağlantı Kodu",
                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                        )
                        Text(
                            text = formattedCode,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                color = PrimaryCoral,
                                letterSpacing = 3.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IkappIcons.Copy,
                                contentDescription = "Kodu kopyala",
                                tint = PrimaryCoral,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Ayrıldığınızda ortak veriler eşinde korunur; aynı kodla eşinin onayını alarak tekrar katılabilirsin. Eşleştirme bitirilip 60 gün boyunca kullanılmayan hesapların verileri otomatik olarak silinir.",
                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryPillButton(
                text = "Oturumdan Ayrıl",
                onClick = onRequestLeave,
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(28.dp),
                color = ErrorRose.copy(alpha = 0.1f),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = IkappIcons.LogOut,
                        contentDescription = null,
                        tint = ErrorRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Kod Giriş Ekranına Dön",
                        style = MaterialTheme.typography.labelLarge.copy(color = ErrorRose)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeLabel: String? = null,
    badgeBg: Color = AccentMint,
    badgeFg: Color = SuccessGreen,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(PrimaryCoralSoft.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryCoral,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeLabel != null) {
            CategoryChipBadge(
                label = badgeLabel,
                backgroundColor = badgeBg,
                contentColor = badgeFg
            )
        }
        Icon(
            imageVector = IkappIcons.ChevronRight,
            contentDescription = null,
            tint = InkSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun SettingsRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfacePill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryCoral,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(
            imageVector = IkappIcons.ChevronRight,
            contentDescription = null,
            tint = InkSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryCoral
            )
        )
    }
}

@Composable
internal fun CityPickerDialog(
    title: String,
    selectedCity: CityPreset,
    onDismiss: () -> Unit,
    onSelect: (CityPreset) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = { Text(text = title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CityPresets.all, key = { it.name }) { city ->
                    val selected = city.name == selectedCity.name
                    Surface(
                        onClick = { onSelect(city) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = if (selected) PrimaryCoral else InkPrimary
                                    )
                                )
                                Text(
                                    text = "${city.country} • ${city.timezoneId}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = IkappIcons.Check,
                                    contentDescription = null,
                                    tint = PrimaryCoral,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = InkSecondary)
            }
        }
    )
}
