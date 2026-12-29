package com.example.ikapp.feature.calendar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.CalendarPolicy
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.model.CalendarAvailability
import com.example.ikapp.core.model.CalendarCategory
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CalendarPersonalColor
import com.example.ikapp.core.model.CalendarRecurrence
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.InkTertiary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SurfacePill

@Composable
fun CalendarEventEditorDialog(
    initialEvent: CalendarEventItem?,
    initialDateKey: String,
    myName: String,
    partnerName: String,
    myColor: CalendarPersonalColor = CalendarPersonalColor.CORAL,
    partnerColor: CalendarPersonalColor = CalendarPersonalColor.LAVENDER,
    sharedColor: CalendarPersonalColor = CalendarPersonalColor.MINT,
    onDismiss: () -> Unit,
    onSave: (event: CalendarEventItem, alsoAddCountdown: Boolean) -> Unit
) {
    val context = LocalContext.current
    val isEditing = initialEvent != null

    var title by remember { mutableStateOf(initialEvent?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialEvent?.description.orEmpty()) }
    var location by remember { mutableStateOf(initialEvent?.location.orEmpty()) }
    var category by remember { mutableStateOf(initialEvent?.category ?: CalendarCategory.DATE_PLAN) }
    var ownerScope by remember { mutableStateOf(initialEvent?.ownerScope ?: CalendarOwnerScope.BOTH) }
    var availability by remember { mutableStateOf(initialEvent?.availability ?: CalendarAvailability.FREE) }
    var recurrence by remember { mutableStateOf(initialEvent?.recurrence ?: CalendarRecurrence.NONE) }
    var startDateKey by remember { mutableStateOf(initialEvent?.startDateKey ?: initialDateKey) }
    var endDateKey by remember { mutableStateOf(initialEvent?.endDateKey ?: initialDateKey) }
    var isAllDay by remember { mutableStateOf(initialEvent?.isAllDay ?: false) }
    var startMinutes by remember { mutableStateOf(initialEvent?.startTimeMinutes ?: (19 * 60)) }
    var endMinutes by remember { mutableStateOf(initialEvent?.endTimeMinutes ?: (21 * 60)) }
    var alsoAddCountdown by remember { mutableStateOf(false) }

    var showMoreDetails by remember {
        mutableStateOf(
            initialEvent != null && (
                initialEvent.recurrence != CalendarRecurrence.NONE ||
                    initialEvent.location.isNotBlank() ||
                    initialEvent.description.isNotBlank() ||
                    initialEvent.availability != CalendarAvailability.FREE
                )
        )
    }

    val spanDays = remember(startDateKey, endDateKey) {
        (CalendarPolicy.daysBetween(startDateKey, endDateKey) + 1L).coerceAtLeast(1L)
    }
    val durationLabel = remember(startDateKey, endDateKey, startMinutes, endMinutes, isAllDay) {
        if (!isAllDay && startDateKey == endDateKey) {
            CalendarPolicy.formatDurationLabel(startMinutes, endMinutes)
        } else ""
    }
    val showCountdownOption = !isEditing && (category == CalendarCategory.MEETING || category == CalendarCategory.SPECIAL)

    fun colorForScope(scope: CalendarOwnerScope): CalendarPersonalColor = when (scope) {
        CalendarOwnerScope.ME -> myColor
        CalendarOwnerScope.PARTNER -> partnerColor
        CalendarOwnerScope.BOTH -> sharedColor
    }

    fun pickDate(currentKey: String, onPicked: (String) -> Unit) {
        val p = CalendarPolicy.parseDateKey(currentKey) ?: CalendarPolicy.parseDateKey(initialDateKey)
        DatePickerDialog(
            context,
            { _, year, month, day -> onPicked(CalendarPolicy.formatDateKey(year, month + 1, day)) },
            p?.year ?: 2026,
            (p?.month ?: 1) - 1,
            p?.day ?: 1
        ).show()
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFDF8FA),
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditing) "Planı Düzenle" else "Yeni Plan",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Kapat", color = InkSecondary)
                    }
                }

                Spacer(Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PillTextField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it },
                        placeholder = "Başlık (ör. Buluşma, Sınav, İzin...)"
                    )

                    // Kim için? (kişisel renklerle!)
                    EditorLabel("Kim için?")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(CalendarOwnerScope.ME, CalendarOwnerScope.PARTNER, CalendarOwnerScope.BOTH).forEach { scope ->
                            val pColor = colorForScope(scope)
                            val solid = Color(pColor.colorHex)
                            val soft = Color(pColor.softHex)
                            val label = when (scope) {
                                CalendarOwnerScope.BOTH -> "İkimiz"
                                CalendarOwnerScope.ME -> myName.ifBlank { "Ben" }
                                CalendarOwnerScope.PARTNER -> partnerName.ifBlank { "Eşin" }
                            }
                            val selected = scope == ownerScope
                            Surface(
                                onClick = { ownerScope = scope },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) solid else soft,
                                border = BorderStroke(1.dp, if (selected) solid else solid.copy(alpha = 0.25f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White else solid)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (selected) Color.White else InkPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Tarih aralığı
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorLabel("Tarih")
                        if (spanDays > 1L) {
                            Surface(shape = RoundedCornerShape(10.dp), color = PrimaryCoralSoft) {
                                Text(
                                    text = "$spanDays gün",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = PrimaryCoral,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateTimeTile(
                            label = "Başlangıç",
                            value = CalendarPolicy.formatShortTurkishDate(startDateKey),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                pickDate(startDateKey) { picked ->
                                    startDateKey = picked
                                    if (endDateKey < picked) endDateKey = picked
                                }
                            }
                        )
                        DateTimeTile(
                            label = "Bitiş",
                            value = CalendarPolicy.formatShortTurkishDate(endDateKey),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                pickDate(endDateKey) { picked ->
                                    endDateKey = if (picked < startDateKey) startDateKey else picked
                                }
                            }
                        )
                    }

                    // Saat aralığı kartı
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfacePill,
                        border = BorderStroke(1.dp, Color(0x99FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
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
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "Saat aralığı",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = InkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    if (durationLabel.isNotEmpty()) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = PrimaryCoralSoft) {
                                            Text(
                                                text = durationLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = PrimaryCoral,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Tüm gün", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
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
                                    Triple("19:00–21:00", 19 * 60, 21 * 60),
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
                                    DateTimeTile(
                                        label = "Başlangıç",
                                        value = CalendarPolicy.formatMinutesOfDay(startMinutes),
                                        backgroundColor = Color.White,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            pickTime(startMinutes) { picked ->
                                                startMinutes = picked
                                                if (startDateKey == endDateKey && endMinutes <= picked) {
                                                    endMinutes = (picked + 60).coerceAtMost(23 * 60 + 59)
                                                }
                                            }
                                        }
                                    )
                                    DateTimeTile(
                                        label = "Bitiş",
                                        value = CalendarPolicy.formatMinutesOfDay(endMinutes),
                                        backgroundColor = Color.White,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            pickTime(endMinutes) { picked ->
                                                endMinutes = if (startDateKey == endDateKey && picked <= startMinutes) {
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

                    // Kategori (tek satır kaydırılabilir)
                    EditorLabel("Kategori")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalendarCategory.entries.forEach { cat ->
                            val selected = cat == category
                            Surface(
                                onClick = { category = cat },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) Color(cat.colorHex) else Color(cat.softHex)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = cat.emoji, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) Color.White else InkPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Daha fazla detay (gizli/açılır sade alan)
                    Surface(
                        onClick = { showMoreDetails = !showMoreDetails },
                        shape = RoundedCornerShape(16.dp),
                        color = SurfacePill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daha fazla detay (tekrar, durum, konum, not)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = InkSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Icon(
                                imageVector = if (showMoreDetails) IkappIcons.ArrowUp else IkappIcons.ArrowDown,
                                contentDescription = null,
                                tint = InkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showMoreDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorLabel("Uygunluk")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalendarAvailability.entries.forEach { avail ->
                                    val selected = avail == availability
                                    Surface(
                                        onClick = { availability = avail },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) PrimaryCoral.copy(alpha = 0.6f) else Color.Transparent
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = avail.emoji)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = avail.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (selected) PrimaryCoral else InkSecondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            EditorLabel("Tekrar")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CalendarRecurrence.entries.forEach { rec ->
                                    val selected = rec == recurrence
                                    Surface(
                                        onClick = { recurrence = rec },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) PrimaryCoralSoft else SurfacePill
                                    ) {
                                        Text(
                                            text = rec.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) PrimaryCoral else InkSecondary,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            PillTextField(
                                value = location,
                                onValueChange = { if (it.length <= 120) location = it },
                                placeholder = "Konum (isteğe bağlı)",
                                leadingIcon = IkappIcons.Location
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfacePill,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 66.dp, max = 120.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    if (description.isEmpty()) {
                                        Text(
                                            text = "Not (isteğe bağlı)...",
                                            style = MaterialTheme.typography.bodySmall.copy(color = InkTertiary)
                                        )
                                    }
                                    BasicTextField(
                                        value = description,
                                        onValueChange = { if (it.length <= 500) description = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                                        cursorBrush = SolidColor(PrimaryCoral),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    if (showCountdownOption) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(PrimaryCoralSoft.copy(alpha = 0.7f))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Geri Sayıma da Ekle",
                                    style = MaterialTheme.typography.labelLarge.copy(color = PrimaryCoral)
                                )
                                Text(
                                    text = "Sayaç sekmesinde de saat aralığıyla ekler",
                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                                )
                            }
                            Switch(
                                checked = alsoAddCountdown,
                                onCheckedChange = { alsoAddCountdown = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PrimaryCoral
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                CoralPillButton(
                    text = if (isEditing) "Kaydet" else "Takvime Ekle",
                    enabled = title.trim().isNotEmpty(),
                    onClick = {
                        val now = System.currentTimeMillis()
                        val item = CalendarEventItem(
                            id = initialEvent?.id ?: "",
                            title = title.trim(),
                            description = description.trim(),
                            location = location.trim(),
                            startDateKey = startDateKey,
                            endDateKey = if (endDateKey < startDateKey) startDateKey else endDateKey,
                            startTimeMinutes = if (isAllDay) null else startMinutes,
                            endTimeMinutes = if (isAllDay) null else endMinutes,
                            isAllDay = isAllDay,
                            category = category,
                            ownerScope = ownerScope,
                            availability = availability,
                            recurrence = recurrence,
                            isCompleted = initialEvent?.isCompleted ?: false,
                            createdByName = initialEvent?.createdByName ?: myName,
                            isCreatedByMe = initialEvent?.isCreatedByMe ?: true,
                            createdAtMillis = initialEvent?.createdAtMillis ?: now,
                            updatedAtMillis = now
                        )
                        onSave(item, showCountdownOption && alsoAddCountdown)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EditorLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            color = InkSecondary,
            fontWeight = FontWeight.SemiBold
        )
    )
}

@Composable
private fun DateTimeTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = SurfacePill
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, Color(0x99FFFFFF)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = InkTertiary)
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}
