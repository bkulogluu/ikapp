package com.example.ikapp.feature.countdown

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.ikapp.core.data.CalendarPolicy
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.PillTextField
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
    onAddEvent: (title: String, type: CountdownEventType, targetMillis: Long, endMillis: Long?, isPrimary: Boolean, note: String) -> Unit,
    onSetPrimary: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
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
                CoralPillButton(
                    text = "Ekle",
                    leadingIcon = IkappIcons.Plus,
                    height = 44.dp,
                    contentPadding = PaddingValues(horizontal = if (foldable.isCompactWidth) 10.dp else 18.dp),
                    onClick = { showAddDialog = true }
                )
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
                val isOngoing = event.endAtMillis != null && nowMillis in event.targetAtMillis..event.endAtMillis
                val countdownTarget = if (isOngoing) event.endAtMillis else event.targetAtMillis
                val breakdown = IkappFormatters.formatCountdownBreakdown(countdownTarget, nowMillis)
                val timeRangeLabel = remember(event.targetAtMillis, event.endAtMillis) {
                    CalendarPolicy.formatCountdownTimeRange(event.targetAtMillis, event.endAtMillis)
                }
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
                            if (isOngoing) {
                                CategoryChipBadge(
                                    label = "Şu an devam ediyor ✨",
                                    backgroundColor = AccentMint,
                                    contentColor = SuccessGreen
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = IkappFormatters.formatTurkishDate(event.targetAtMillis),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (timeRangeLabel != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PrimaryCoralSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = IkappIcons.Clock,
                                        contentDescription = null,
                                        tint = PrimaryCoral,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = timeRangeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = PrimaryCoral,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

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
                            .background(if (isOngoing) AccentMint else SurfacePill)
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isOngoing -> "Bitişe kalan"
                                breakdown.isPast -> "Geçen süre"
                                else -> "Kalan süre"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isOngoing) SuccessGreen else InkSecondary
                            )
                        )
                        Text(
                            text = "${breakdown.days} gün • %02d:%02d:%02d".format(
                                breakdown.hours,
                                breakdown.minutes,
                                breakdown.seconds
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = if (isOngoing) SuccessGreen else PrimaryCoral,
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
            onSave = { title, type, targetMillis, endMillis, isPrimary, note ->
                onAddEvent(title, type, targetMillis, endMillis, isPrimary, note)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCountdownDialog(
    onDismiss: () -> Unit,
    onSave: (String, CountdownEventType, Long, Long?, Boolean, String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CountdownEventType.MEETING) }
    var isPrimary by remember { mutableStateOf(false) }
    var dateKey by remember {
        mutableStateOf(
            Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 14) }
                .let { CalendarPolicy.dateKeyFromMillis(it.timeInMillis) }
        )
    }
    var isAllDay by remember { mutableStateOf(false) }
    var startMinutes by remember { mutableStateOf(14 * 60) }
    var endMinutes by remember { mutableStateOf(18 * 60) }

    val durationLabel = remember(startMinutes, endMinutes, isAllDay) {
        if (!isAllDay) CalendarPolicy.formatDurationLabel(startMinutes, endMinutes) else ""
    }

    fun pickTime(currentMin: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute -> onPicked(hour * 60 + minute) },
            (currentMin / 60).coerceIn(0, 23),
            (currentMin % 60).coerceIn(0, 59),
            true
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(text = "Yeni Tarih Ekle", style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                        val p = CalendarPolicy.parseDateKey(dateKey)
                        val cal = Calendar.getInstance()
                        val y = p?.year ?: cal.get(Calendar.YEAR)
                        val m = (p?.month ?: (cal.get(Calendar.MONTH) + 1)) - 1
                        val d = p?.day ?: cal.get(Calendar.DAY_OF_MONTH)
                        DatePickerDialog(
                            context,
                            { _, pickedY, pickedM, pickedD ->
                                dateKey = CalendarPolicy.formatDateKey(pickedY, pickedM + 1, pickedD)
                            },
                            y, m, d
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
                                text = CalendarPolicy.formatTurkishFullDate(dateKey).substringBefore(" •"),
                                style = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary)
                            )
                        }
                        Text(
                            text = "Değiştir",
                            style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                        )
                    }
                }

                // Saat aralığı seçici
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SurfacePill,
                    border = BorderStroke(1.dp, Color(0x99FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Clock,
                                    contentDescription = null,
                                    tint = PrimaryCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Saat aralığı",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                if (durationLabel.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PrimaryCoralSoft
                                    ) {
                                        Text(
                                            text = durationLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = PrimaryCoral,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Tüm gün",
                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                                )
                                Switch(
                                    checked = isAllDay,
                                    onCheckedChange = { isAllDay = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = PrimaryCoral
                                    )
                                )
                            }
                        }

                        if (!isAllDay) {
                            val presets = listOf(
                                Triple("09:00–12:00", 9 * 60, 12 * 60),
                                Triple("13:00–17:00", 13 * 60, 17 * 60),
                                Triple("19:00–22:00", 19 * 60, 22 * 60),
                                Triple("21:00–23:30", 21 * 60, 23 * 60 + 30)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                presets.forEach { (label, sMin, eMin) ->
                                    val selected = startMinutes == sMin && endMinutes == eMin
                                    Surface(
                                        onClick = {
                                            startMinutes = sMin
                                            endMinutes = eMin
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) PrimaryCoral else Color.White,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) PrimaryCoral else Color(0xFFE6DCE2)
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) Color.White else InkSecondary,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CountdownTimeTile(
                                    label = "Başlangıç",
                                    value = CalendarPolicy.formatMinutesOfDay(startMinutes),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        pickTime(startMinutes) { picked ->
                                            startMinutes = picked
                                            if (endMinutes <= picked) {
                                                endMinutes = (picked + 60).coerceAtMost(23 * 60 + 59)
                                            }
                                        }
                                    }
                                )
                                CountdownTimeTile(
                                    label = "Bitiş",
                                    value = CalendarPolicy.formatMinutesOfDay(endMinutes),
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        pickTime(endMinutes) { picked ->
                                            endMinutes = if (picked <= startMinutes) {
                                                (startMinutes + 30).coerceAtMost(23 * 60 + 59)
                                            } else {
                                                picked
                                            }
                                        }
                                    }
                                )
                            }
                        }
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
                onClick = {
                    val targetMillis = if (isAllDay) {
                        CalendarPolicy.combineDateAndMinutes(dateKey, 0)
                    } else {
                        CalendarPolicy.combineDateAndMinutes(dateKey, startMinutes)
                    }
                    val endMillis = if (isAllDay) {
                        null
                    } else {
                        CalendarPolicy.combineDateAndMinutes(dateKey, endMinutes)
                            .takeIf { it > targetMillis }
                    }
                    onSave(title, type, targetMillis, endMillis, isPrimary, note)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = InkSecondary)
            }
        }
    )
}

@Composable
private fun CountdownTimeTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE6DCE2)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}
