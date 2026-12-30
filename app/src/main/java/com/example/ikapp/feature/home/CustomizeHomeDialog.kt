package com.example.ikapp.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.HomeCustomizationPolicy
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.model.HomeCustomization
import com.example.ikapp.core.model.HomeSectionType
import com.example.ikapp.core.model.HomeThemePreset
import com.example.ikapp.ui.theme.DividerSoft
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.SurfacePill

private enum class CustomizeHomeTab(val label: String) {
    APPEARANCE("Görünüm"),
    BLOCKS("Bloklar")
}

@Composable
fun CustomizeHomeDialog(
    customization: HomeCustomization,
    onUpdate: (HomeCustomization) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val accentColor = Color(customization.themePreset.accentHex)
    val softColor = Color(customization.themePreset.softHex)
    val ordered = customization.normalizedOrder
    val visibleCount = customization.visibleSections.size
    var activeTab by remember { mutableStateOf(CustomizeHomeTab.APPEARANCE) }

    Dialog(
        onDismissRequest = onDismiss,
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
            ) {
                // Üst başlık
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Biz Ekranını Özelleştir",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Görünüm tercihlerini ve kart düzenini kontrol et",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        color = accentColor
                    ) {
                        Text(
                            text = "Tamam",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }

                // 2 Sekmeli Seçici (Görünüm | Bloklar)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfacePill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CustomizeHomeTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(if (selected) Color.White else Color.Transparent)
                                    .clickable { activeTab = tab }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) InkPrimary else InkSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "customizeHomeTab",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (tab == CustomizeHomeTab.APPEARANCE) {
                            // 1) Tema Rengi Seçimi
                            GlassCard(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Renk Teması",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Geri sayım kartı ve vurgu renklerini zevkinize göre değiştirin.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HomeThemePreset.entries.forEach { preset ->
                                        val selected = preset == customization.themePreset
                                        val start = Color(preset.gradientStartHex)
                                        val end = Color(preset.gradientEndHex)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(if (selected) Color(preset.softHex) else SurfacePill)
                                                .border(
                                                    width = if (selected) 1.8.dp else 1.dp,
                                                    color = if (selected) start else Color.White,
                                                    shape = RoundedCornerShape(18.dp)
                                                )
                                                .clickable {
                                                    onUpdate(customization.copy(themePreset = preset))
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(listOf(start, end)))
                                                    .border(2.dp, Color.White, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = IkappIcons.Check,
                                                        contentDescription = "Seçili",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = InkPrimary,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // 2) Özel "Biz" Mottosu
                            GlassCard(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Özel İlişki Mottosu",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "\"Biz\" ekranının en üstünde isimlerinizin altında görünür (isteğe bağlı).",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                                Spacer(Modifier.height(10.dp))
                                PillTextField(
                                    value = customization.customMotto,
                                    onValueChange = { raw ->
                                        if (raw.length <= HomeCustomizationPolicy.MAX_MOTTO_LENGTH) {
                                            onUpdate(customization.copy(customMotto = raw))
                                        }
                                    },
                                    placeholder = "Ör: Mesafeler sadece sayı ♡",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                val suggestions = listOf(
                                    "Mesafeler sadece sayı ♡",
                                    "Her an aklımdasın ✨",
                                    "Kavuşmaya az kaldı 🌙"
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    suggestions.forEach { sample ->
                                        Surface(
                                            onClick = { onUpdate(customization.copy(customMotto = sample)) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = softColor
                                        ) {
                                            Text(
                                                text = sample,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = accentColor,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (customization.customMotto.isNotBlank()) {
                                        Surface(
                                            onClick = { onUpdate(customization.copy(customMotto = "")) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = SurfacePill
                                        ) {
                                            Text(
                                                text = "Temizle",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = InkSecondary,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 3) Kart Sıralaması ve Görünürlük
                            GlassCard(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Kart Sırası ve Görünürlük",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Oklarla sıralamayı değiştirin, istemediğiniz blokları kapatın (en az 1 blok açık kalmalı).",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                                Spacer(Modifier.height(12.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ordered.forEachIndexed { index, section ->
                                        val isVisible = !customization.hiddenSections.contains(section)
                                        val canHide = !isVisible || visibleCount > 1
                                        val layoutTag = sectionLayoutHint(section, customization)

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    if (isVisible) Color.White.copy(alpha = 0.85f) else SurfacePill.copy(alpha = 0.7f)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isVisible) softColor else Color(0xFFE6DCE2)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = sectionIcon(section),
                                                    contentDescription = null,
                                                    tint = if (isVisible) accentColor else InkSecondary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = section.title,
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            color = if (isVisible) InkPrimary else InkSecondary,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isVisible && layoutTag != null) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = softColor
                                                        ) {
                                                            Text(
                                                                text = layoutTag,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    color = accentColor,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontSize = 9.5.sp
                                                                ),
                                                                maxLines = 1,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = section.subtitle,
                                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                ReorderStepButton(
                                                    icon = IkappIcons.ArrowUp,
                                                    contentDescription = "Yukarı taşı",
                                                    enabled = index > 0,
                                                    tint = accentColor,
                                                    onClick = {
                                                        onUpdate(HomeCustomizationPolicy.moveSection(customization, section, -1))
                                                    }
                                                )
                                                ReorderStepButton(
                                                    icon = IkappIcons.ArrowDown,
                                                    contentDescription = "Aşağı taşı",
                                                    enabled = index < ordered.lastIndex,
                                                    tint = accentColor,
                                                    onClick = {
                                                        onUpdate(HomeCustomizationPolicy.moveSection(customization, section, +1))
                                                    }
                                                )
                                            }

                                            Switch(
                                                checked = isVisible,
                                                enabled = canHide,
                                                onCheckedChange = {
                                                    onUpdate(HomeCustomizationPolicy.toggleVisibility(customization, section))
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = accentColor
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // 4) Yerleşim & Ekran Kontrolleri
                            GlassCard(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Yerleşim & Ekran Kontrolleri",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Son eklenen tüm \"Biz\" özelliklerini buradan açıp kapatabilirsin.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                                )
                                Spacer(Modifier.height(10.dp))

                                CustomizeSwitchRow(
                                    title = "2'li Bento Izgara",
                                    subtitle = "Dokunuş/Yemek-Su ile Sayaç/Soru kartlarını yan yana diz",
                                    checked = customization.bentoLayout,
                                    accentColor = accentColor,
                                    onCheckedChange = {
                                        onUpdate(customization.copy(bentoLayout = it))
                                    }
                                )
                                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                                CustomizeSwitchRow(
                                    title = "Hero'da Profil Fotoğrafları",
                                    subtitle = "Ayarlardan eklenen avatarları göster; kapalıysa illüstrasyon görünür",
                                    checked = customization.showProfileAvatars,
                                    accentColor = accentColor,
                                    onCheckedChange = {
                                        onUpdate(customization.copy(showProfileAvatars = it))
                                    }
                                )
                                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                                CustomizeSwitchRow(
                                    title = "Son Anıları Birleştir",
                                    subtitle = "Son Çizim ve Günün Karesi kartlarını tek sekmeli vitrinde topla",
                                    checked = customization.mergeRecentMoments,
                                    enabled = customization.bentoLayout,
                                    accentColor = accentColor,
                                    onCheckedChange = {
                                        onUpdate(customization.copy(mergeRecentMoments = it))
                                    }
                                )
                                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                                CustomizeSwitchRow(
                                    title = "Hero'da Ruh Hali & Şarj",
                                    subtitle = "Üst kartta eşinin ruh hali ve şarj durumu rozetlerini göster",
                                    checked = customization.showStatusPillsInHero,
                                    accentColor = accentColor,
                                    onCheckedChange = {
                                        onUpdate(customization.copy(showStatusPillsInHero = it))
                                    }
                                )
                                HorizontalDivider(color = DividerSoft, modifier = Modifier.padding(vertical = 8.dp))
                                CustomizeSwitchRow(
                                    title = "Kompakt Görünüm",
                                    subtitle = "Kart aralıklarını daraltır, ekrana daha fazla bölüm sığar",
                                    checked = customization.compactMode,
                                    accentColor = accentColor,
                                    onCheckedChange = {
                                        onUpdate(customization.copy(compactMode = it))
                                    }
                                )
                            }
                        }

                        // Varsayılana Sıfırla
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(onClick = onReset) {
                                Text(
                                    text = "Varsayılan \"Biz\" Düzenine Sıfırla",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = accentColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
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
private fun CustomizeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (enabled) InkPrimary else InkSecondary,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = if (enabled) InkSecondary else InkSecondary.copy(alpha = 0.6f)
                )
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor
            )
        )
    }
}

private fun sectionLayoutHint(
    section: HomeSectionType,
    customization: HomeCustomization
): String? {
    if (!customization.bentoLayout) return null
    val visible = customization.visibleSections.toSet()
    return when (section) {
        HomeSectionType.SECRET_TOUCH ->
            if (visible.contains(HomeSectionType.MEAL_WATER)) "2'li satır" else null
        HomeSectionType.MEAL_WATER ->
            if (visible.contains(HomeSectionType.SECRET_TOUCH)) "2'li satır" else null
        HomeSectionType.COUNTDOWN ->
            if (visible.contains(HomeSectionType.DAILY_QUESTION)) "2'li satır" else null
        HomeSectionType.DAILY_QUESTION ->
            if (visible.contains(HomeSectionType.COUNTDOWN)) "2'li satır" else null
        HomeSectionType.LATEST_DOODLE ->
            if (customization.mergeRecentMoments && visible.contains(HomeSectionType.DAILY_PHOTO)) "Tek vitrin" else null
        HomeSectionType.DAILY_PHOTO ->
            if (customization.mergeRecentMoments && visible.contains(HomeSectionType.LATEST_DOODLE)) "Tek vitrin" else null
        else -> null
    }
}

@Composable
private fun ReorderStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) Color.White else Color(0xFFF0E7EC),
        modifier = Modifier.size(30.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else InkSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun sectionIcon(section: HomeSectionType): ImageVector = when (section) {
    HomeSectionType.DISTANCE_HERO -> IkappIcons.Location
    HomeSectionType.NUDGE -> IkappIcons.Heart
    HomeSectionType.SECRET_TOUCH -> IkappIcons.Fingerprint
    HomeSectionType.MEAL_WATER -> IkappIcons.WaterDrop
    HomeSectionType.COUNTDOWN -> IkappIcons.Clock
    HomeSectionType.DAILY_QUESTION -> IkappIcons.MessageHeart
    HomeSectionType.LATEST_DOODLE -> IkappIcons.Brush
    HomeSectionType.DAILY_PHOTO -> IkappIcons.Camera
    HomeSectionType.MINI_CALENDAR -> IkappIcons.Calendar
    HomeSectionType.QUICK_ACTIONS -> IkappIcons.Sparkles
}
