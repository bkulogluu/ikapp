package com.example.ikapp.feature.calendar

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.CalendarCustomizationPolicy
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarPersonalColor
import com.example.ikapp.core.model.CalendarSectionType
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.SurfacePill

@Composable
fun CustomizeCalendarDialog(
    customization: CalendarCustomization,
    myName: String,
    partnerName: String,
    onUpdate: (CalendarCustomization) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val accentColor = Color(customization.myColor.colorHex)
    val softColor = Color(customization.myColor.softHex)
    val ordered = customization.normalizedOrder
    val visibleCount = customization.visibleSections.size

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Takvimi Özelleştir",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Kişisel renkleri ve kart sırasını seç",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        color = PrimaryCoral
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

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1) Kişisel Renkler
                    GlassCard(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Kişisel Renkler",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Hangi gün kimin planı olduğunu tek bakışta görmek için renkleri ayarla.",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                        )
                        Spacer(Modifier.height(14.dp))

                        PersonalColorRow(
                            label = "Benim Rengim (${myName.ifBlank { "Ben" }})",
                            selected = customization.myColor,
                            onSelect = { onUpdate(customization.copy(myColor = it)) }
                        )
                        Spacer(Modifier.height(12.dp))
                        PersonalColorRow(
                            label = "Eşimin Rengi (${partnerName.ifBlank { "Eşin" }})",
                            selected = customization.partnerColor,
                            onSelect = { onUpdate(customization.copy(partnerColor = it)) }
                        )
                        Spacer(Modifier.height(12.dp))
                        PersonalColorRow(
                            label = "Ortak Rengimiz (İkimiz)",
                            selected = customization.sharedColor,
                            onSelect = { onUpdate(customization.copy(sharedColor = it)) }
                        )
                    }

                    // 2) Görünüm Tercihleri
                    GlassCard(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Görünüm",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                        PreferenceSwitchRow(
                            title = "Kompakt Görünüm",
                            subtitle = "Takvim satırlarını daha da sadeleştirir.",
                            checked = customization.compactMode,
                            accentColor = accentColor,
                            onCheckedChange = { onUpdate(customization.copy(compactMode = it)) }
                        )
                        PreferenceSwitchRow(
                            title = "Sayaçları Göster",
                            subtitle = "Geri sayım günlerinde ★ işareti ve kartı gösterir.",
                            checked = customization.showCountdowns,
                            accentColor = accentColor,
                            onCheckedChange = { onUpdate(customization.copy(showCountdowns = it)) }
                        )
                    }

                    // 3) Kart Sırası ve Görünürlük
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
                            text = "İstediğin kartları sırala veya gizle (en az 1 kart açık kalır).",
                            style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                        )
                        Spacer(Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ordered.forEachIndexed { index, section ->
                                val isVisible = !customization.hiddenSections.contains(section)
                                val canHide = !isVisible || visibleCount > 1

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (isVisible) Color.White.copy(alpha = 0.85f) else SurfacePill.copy(alpha = 0.7f))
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
                                            imageVector = calendarSectionIcon(section),
                                            contentDescription = null,
                                            tint = if (isVisible) accentColor else InkSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = section.title,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                color = if (isVisible) InkPrimary else InkSecondary,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = section.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        CalendarReorderButton(
                                            icon = IkappIcons.ArrowUp,
                                            contentDescription = "Yukarı taşı",
                                            enabled = index > 0,
                                            tint = accentColor,
                                            onClick = {
                                                onUpdate(CalendarCustomizationPolicy.moveSection(customization, section, -1))
                                            }
                                        )
                                        CalendarReorderButton(
                                            icon = IkappIcons.ArrowDown,
                                            contentDescription = "Aşağı taşı",
                                            enabled = index < ordered.lastIndex,
                                            tint = accentColor,
                                            onClick = {
                                                onUpdate(CalendarCustomizationPolicy.moveSection(customization, section, +1))
                                            }
                                        )
                                    }

                                    Switch(
                                        checked = isVisible,
                                        enabled = canHide,
                                        onCheckedChange = {
                                            onUpdate(CalendarCustomizationPolicy.toggleVisibility(customization, section))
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

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = onReset) {
                            Text(
                                text = "Varsayılan Takvim Düzenine Sıfırla",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = PrimaryCoral,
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

@Composable
private fun PersonalColorRow(
    label: String,
    selected: CalendarPersonalColor,
    onSelect: (CalendarPersonalColor) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(selected.colorHex))
            )
            Text(
                text = "$label • ${selected.label}",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalendarPersonalColor.entries.forEach { color ->
                val isSelected = color == selected
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(color.colorHex))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.5.dp,
                            color = if (isSelected) InkPrimary.copy(alpha = 0.7f) else Color.White,
                            shape = CircleShape
                        )
                        .clickable { onSelect(color) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = IkappIcons.Check,
                            contentDescription = color.label,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor
            )
        )
    }
}

@Composable
private fun CalendarReorderButton(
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

private fun calendarSectionIcon(section: CalendarSectionType): ImageVector = when (section) {
    CalendarSectionType.COLOR_LEGEND -> IkappIcons.Heart
    CalendarSectionType.CALENDAR_GRID -> IkappIcons.Calendar
    CalendarSectionType.DAY_PLANS -> IkappIcons.Clock
    CalendarSectionType.UPCOMING -> IkappIcons.Sparkles
}
