package com.example.ikapp.feature.countdown

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.SettingsCircleButton
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CountdownEventType
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.ui.theme.AccentButter
import com.example.ikapp.ui.theme.AccentLavender
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun CountdownScreen(
    events: List<CountdownEvent>,
    onAddEvent: (title: String, type: CountdownEventType, targetMillis: Long, isPrimary: Boolean, note: String) -> Unit,
    onSetPrimary: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showAddDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    val sortedEvents = remember(events) {
        events.sortedWith(
            compareByDescending<CountdownEvent> { it.isPrimary }
                .thenBy { it.targetAtMillis }
        )
    }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(2800L)
            feedbackBanner = null
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val foldable = LocalFoldableMetrics.current
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = foldable.maxContentWidth),
        contentPadding = PaddingValues(
            start = foldable.horizontalPadding,
            end = foldable.horizontalPadding,
            top = if (foldable.isCoverScreen) 8.dp else 12.dp,
            bottom = foldable.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(if (foldable.isCoverScreen) 10.dp else 14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Geri Sayım", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "Yıldız ile ana sayaç ve widget'ı seç",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoralPillButton(
                        text = "Ekle",
                        leadingIcon = IkappIcons.Plus,
                        height = 44.dp,
                        contentPadding = PaddingValues(horizontal = if (foldable.isCompactWidth) 10.dp else 18.dp),
                        onClick = { showAddDialog = true }
                    )
                    SettingsCircleButton(onClick = onOpenSettings)
                }
            }
        }

        if (feedbackBanner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AccentMint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (sortedEvents.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Henüz bir tarih eklenmedi",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Bir sonraki buluşma, yıl dönümü veya doğum günü ekleyerek sayaç başlatabilirsin.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(sortedEvents, key = { it.id }) { event ->
                val breakdown = IkappFormatters.formatCountdownBreakdown(event.targetAtMillis, nowMillis)
                val chipColors = when (event.type) {
                    CountdownEventType.MEETING -> PrimaryCoralSoft to PrimaryCoral
                    CountdownEventType.ANNIVERSARY -> AccentLavender to InkPrimary
                    CountdownEventType.BIRTHDAY -> AccentButter to Color(0xFF9A6518)
                    CountdownEventType.CUSTOM -> AccentMint to Color(0xFF287553)
                }
                GlassCard(
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryChipBadge(
                                label = event.type.label,
                                backgroundColor = chipColors.first,
                                contentColor = chipColors.second
                            )
                            if (event.isPrimary) {
                                CategoryChipBadge(
                                    label = "Ana Sayaç",
                                    backgroundColor = PrimaryCoral,
                                    contentColor = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (event.isPrimary) PrimaryCoralSoft else SurfacePill)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (event.isPrimary) {
                                            feedbackBanner = "${event.title} zaten ana sayaç ★"
                                        } else {
                                            onSetPrimary(event.id)
                                            feedbackBanner = "${event.title} ana sayaç ve widget olarak seçildi ★"
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Star,
                                    contentDescription = "Ana sayaç yap",
                                    tint = if (event.isPrimary) PrimaryCoral else InkSecondary.copy(alpha = 0.55f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteEvent(event.id) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Trash,
                                    contentDescription = "Sil",
                                    tint = ErrorRose.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(text = event.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = IkappFormatters.formatTurkishDate(event.targetAtMillis),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (event.note.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = event.note,
                            style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary.copy(alpha = 0.8f))
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(SurfacePill)
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (breakdown.isPast) "Geçen süre" else "Kalan süre",
                            style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                        )
                        Text(
                            text = "${breakdown.days} gün • %02d:%02d:%02d".format(
                                breakdown.hours,
                                breakdown.minutes,
                                breakdown.seconds
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = PrimaryCoral,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                    }
                }
            }
        }
    }
    }

    if (showAddDialog) {
        AddCountdownDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, type, targetMillis, isPrimary, note ->
                onAddEvent(title, type, targetMillis, isPrimary, note)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCountdownDialog(
    onDismiss: () -> Unit,
    onSave: (String, CountdownEventType, Long, Boolean, String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CountdownEventType.MEETING) }
    var isPrimary by remember { mutableStateOf(false) }
    var targetMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 14)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
            }.timeInMillis
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(text = "Yeni Tarih Ekle", style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PillTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "Başlık (ör. Hafta Sonu Buluşması)"
                )

                // Tür seçici
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CountdownEventType.entries.forEach { item ->
                        val selected = item == type
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) PrimaryCoral else SurfacePill,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { type = item }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 9.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) Color.White else InkSecondary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Tarih seçici
                Surface(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = targetMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(y, m, d, 12, 0, 0)
                                targetMillis = cal.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = SurfacePill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = IkappIcons.Calendar,
                                contentDescription = null,
                                tint = PrimaryCoral,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = IkappFormatters.formatTurkishDate(targetMillis),
                                style = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary)
                            )
                        }
                        Text(
                            text = "Değiştir",
                            style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                        )
                    }
                }

                PillTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = "Kısa not (isteğe bağlı)"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ana sayaç ve widget'ta göster",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PrimaryCoral
                        )
                    )
                }
            }
        },
        confirmButton = {
            CoralPillButton(
                text = "Kaydet",
                height = 44.dp,
                enabled = title.trim().isNotEmpty(),
                onClick = { onSave(title, type, targetMillis, isPrimary, note) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = InkSecondary)
            }
        }
    )
}
