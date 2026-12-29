package com.example.ikapp.feature.calendar

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ikapp.core.data.CalendarDayCell
import com.example.ikapp.core.data.CalendarPolicy
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.LocalFoldableMetrics
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.model.CalendarCustomization
import com.example.ikapp.core.model.CalendarEventItem
import com.example.ikapp.core.model.CalendarOwnerScope
import com.example.ikapp.core.model.CalendarRecurrence
import com.example.ikapp.core.model.CalendarSectionType
import com.example.ikapp.core.model.CountdownEvent
import com.example.ikapp.core.model.CountdownEventType
import com.example.ikapp.ui.theme.AccentButter
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.InkTertiary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import com.example.ikapp.ui.theme.WarningAmber
import kotlinx.coroutines.delay

private data class UpcomingEntry(
    val dateKey: String,
    val event: CalendarEventItem
)

private fun ownerColors(
    scope: CalendarOwnerScope,
    customization: CalendarCustomization
): Pair<Color, Color> = when (scope) {
    CalendarOwnerScope.ME -> Color(customization.myColor.colorHex) to Color(customization.myColor.softHex)
    CalendarOwnerScope.PARTNER -> Color(customization.partnerColor.colorHex) to Color(customization.partnerColor.softHex)
    CalendarOwnerScope.BOTH -> Color(customization.sharedColor.colorHex) to Color(customization.sharedColor.softHex)
}

private fun ownerDisplayName(
    scope: CalendarOwnerScope,
    myName: String,
    partnerName: String
): String = when (scope) {
    CalendarOwnerScope.ME -> myName.ifBlank { "Ben" }
    CalendarOwnerScope.PARTNER -> partnerName.ifBlank { "Eşin" }
    CalendarOwnerScope.BOTH -> "İkimiz"
}

@Composable
fun CalendarScreen(
    myName: String,
    partnerName: String,
    calendarEvents: List<CalendarEventItem>,
    countdownEvents: List<CountdownEvent>,
    customization: CalendarCustomization,
    isRemoteMode: Boolean,
    onUpdateCustomization: (CalendarCustomization) -> Unit,
    onResetCustomization: () -> Unit,
    onAddEvent: (CalendarEventItem) -> Unit,
    onUpdateEvent: (CalendarEventItem) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onAddCountdownEvent: (
        title: String,
        type: CountdownEventType,
        targetMillis: Long,
        endMillis: Long?,
        isPrimary: Boolean,
        note: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { CalendarPolicy.dateKeyFromMillis(System.currentTimeMillis()) }
    val todayParsed = remember(todayKey) { CalendarPolicy.parseDateKey(todayKey)!! }

    var visibleYear by remember { mutableIntStateOf(todayParsed.year) }
    var visibleMonth by remember { mutableIntStateOf(todayParsed.month) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var selectedScopeFilter by remember { mutableStateOf<CalendarOwnerScope?>(null) }

    var expandedCalendarOpen by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventItem?>(null) }
    var pendingDelete by remember { mutableStateOf<CalendarEventItem?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(2400L)
            feedbackBanner = null
        }
    }

    val effectiveCountdowns = remember(countdownEvents, customization.showCountdowns) {
        if (customization.showCountdowns) countdownEvents else emptyList()
    }

    val filteredEvents = remember(calendarEvents, selectedScopeFilter) {
        if (selectedScopeFilter == null) {
            calendarEvents
        } else {
            calendarEvents.filter { it.ownerScope == selectedScopeFilter }
        }
    }

    val monthGrid = remember(visibleYear, visibleMonth, todayKey) {
        CalendarPolicy.buildMonthGrid(visibleYear, visibleMonth, todayKey)
    }

    val selectedDayEvents = remember(filteredEvents, selectedDateKey) {
        CalendarPolicy.eventsForDate(filteredEvents, selectedDateKey)
    }
    val selectedDayCountdowns = remember(effectiveCountdowns, selectedDateKey) {
        CalendarPolicy.countdownsForDate(effectiveCountdowns, selectedDateKey)
    }
    val selectedDayStatus = remember(calendarEvents, selectedDateKey) {
        CalendarPolicy.evaluateDayStatus(CalendarPolicy.eventsForDate(calendarEvents, selectedDateKey))
    }

    val upcomingEntries = remember(filteredEvents, todayKey) {
        val result = mutableListOf<UpcomingEntry>()
        val seen = mutableSetOf<String>()
        for (offset in 0..30) {
            val dk = CalendarPolicy.addDays(todayKey, offset)
            val evs = CalendarPolicy.eventsForDate(filteredEvents, dk).filterNot { it.isCompleted }
            for (ev in evs) {
                val key = "${ev.id}:$dk"
                if (seen.add(key)) {
                    result.add(UpcomingEntry(dk, ev))
                    if (result.size >= 5) return@remember result
                }
            }
        }
        result
    }

    fun jumpToDate(dateKey: String) {
        selectedDateKey = dateKey
        CalendarPolicy.parseDateKey(dateKey)?.let {
            visibleYear = it.year
            visibleMonth = it.month
        }
    }

    val foldable = LocalFoldableMetrics.current
    val effectiveCompact = customization.compactMode || foldable.isCoverScreen
    val visibleSections = customization.visibleSections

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
            verticalArrangement = Arrangement.spacedBy(if (effectiveCompact) 8.dp else 12.dp)
        ) {
            // Sade başlık (Özelleştir + Ekle; Ayarlar yalnızca Biz sekmesinde!)
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(text = "Takvim", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = if (isRemoteMode) {
                                "Büyütmek için takvime dokun"
                            } else {
                                "Yerel mod • büyütmek için dokun"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { showCustomizeDialog = true },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, Color(0xCCFFFFFF)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IkappIcons.Tune,
                                    contentDescription = "Takvimi özelleştir",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Button(
                            onClick = {
                                editingEvent = null
                                editorOpen = true
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryCoral,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(
                                horizontal = if (foldable.isCompactWidth) 12.dp else 16.dp
                            ),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(
                                imageVector = IkappIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Ekle",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (feedbackBanner != null) {
                item(key = "feedback") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AccentMint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = feedbackBanner.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            // Modüler 4 Kart (özelleştirilebilir sıra ve görünürlük)
            items(visibleSections, key = { it.name }) { section ->
                when (section) {
                    CalendarSectionType.COLOR_LEGEND -> {
                        PersonalColorLegendCard(
                            myName = myName,
                            partnerName = partnerName,
                            customization = customization,
                            selectedFilter = selectedScopeFilter,
                            onSelectFilter = { scope ->
                                selectedScopeFilter = if (selectedScopeFilter == scope) null else scope
                            },
                            onOpenColorSettings = { showCustomizeDialog = true }
                        )
                    }

                    CalendarSectionType.CALENDAR_GRID -> {
                        CompactMonthCard(
                            year = visibleYear,
                            month = visibleMonth,
                            cells = monthGrid,
                            selectedDateKey = selectedDateKey,
                            events = filteredEvents,
                            countdowns = effectiveCountdowns,
                            customization = customization,
                            compact = effectiveCompact,
                            onPrevMonth = {
                                val (y, m) = CalendarPolicy.shiftMonth(visibleYear, visibleMonth, -1)
                                visibleYear = y
                                visibleMonth = m
                            },
                            onNextMonth = {
                                val (y, m) = CalendarPolicy.shiftMonth(visibleYear, visibleMonth, 1)
                                visibleYear = y
                                visibleMonth = m
                            },
                            onJumpToday = { jumpToDate(todayKey) },
                            onSelectDay = { selectedDateKey = it },
                            onExpand = { expandedCalendarOpen = true }
                        )
                    }

                    CalendarSectionType.DAY_PLANS -> {
                        CompactDayPlansCard(
                            selectedDateKey = selectedDateKey,
                            dayStatus = selectedDayStatus,
                            countdowns = selectedDayCountdowns,
                            events = selectedDayEvents,
                            myName = myName,
                            partnerName = partnerName,
                            customization = customization,
                            onAddForDay = {
                                editingEvent = null
                                editorOpen = true
                            },
                            onToggleCompleted = onToggleCompleted,
                            onEdit = { ev ->
                                editingEvent = ev
                                editorOpen = true
                            },
                            onDelete = { pendingDelete = it }
                        )
                    }

                    CalendarSectionType.UPCOMING -> {
                        UpcomingPlansCard(
                            entries = upcomingEntries,
                            todayKey = todayKey,
                            myName = myName,
                            partnerName = partnerName,
                            customization = customization,
                            onClickEntry = { jumpToDate(it.dateKey) }
                        )
                    }
                }
            }
        }
    }

    if (expandedCalendarOpen) {
        ExpandedCalendarDialog(
            year = visibleYear,
            month = visibleMonth,
            cells = monthGrid,
            selectedDateKey = selectedDateKey,
            myName = myName,
            partnerName = partnerName,
            allEvents = calendarEvents,
            countdowns = effectiveCountdowns,
            customization = customization,
            selectedFilter = selectedScopeFilter,
            onSelectFilter = { scope ->
                selectedScopeFilter = if (selectedScopeFilter == scope) null else scope
            },
            onPrevMonth = {
                val (y, m) = CalendarPolicy.shiftMonth(visibleYear, visibleMonth, -1)
                visibleYear = y
                visibleMonth = m
            },
            onNextMonth = {
                val (y, m) = CalendarPolicy.shiftMonth(visibleYear, visibleMonth, 1)
                visibleYear = y
                visibleMonth = m
            },
            onJumpToday = { jumpToDate(todayKey) },
            onSelectDay = { selectedDateKey = it },
            onEditEvent = { ev ->
                editingEvent = ev
                editorOpen = true
            },
            onAddForSelectedDay = {
                editingEvent = null
                editorOpen = true
            },
            onDismiss = { expandedCalendarOpen = false }
        )
    }

    if (showCustomizeDialog) {
        CustomizeCalendarDialog(
            customization = customization,
            myName = myName,
            partnerName = partnerName,
            onUpdate = onUpdateCustomization,
            onReset = onResetCustomization,
            onDismiss = { showCustomizeDialog = false }
        )
    }

    if (editorOpen) {
        CalendarEventEditorDialog(
            initialEvent = editingEvent,
            initialDateKey = selectedDateKey,
            myName = myName,
            partnerName = partnerName,
            myColor = customization.myColor,
            partnerColor = customization.partnerColor,
            sharedColor = customization.sharedColor,
            onDismiss = {
                editorOpen = false
                editingEvent = null
            },
            onSave = { item, alsoAddCountdown ->
                if (editingEvent == null) {
                    onAddEvent(item)
                    if (alsoAddCountdown) {
                        val cdType = if (item.category == com.example.ikapp.core.model.CalendarCategory.MEETING) {
                            CountdownEventType.MEETING
                        } else {
                            CountdownEventType.CUSTOM
                        }
                        val targetMillis = if (!item.isAllDay && item.startTimeMinutes != null) {
                            CalendarPolicy.combineDateAndMinutes(item.startDateKey, item.startTimeMinutes)
                        } else {
                            CalendarPolicy.combineDateAndMinutes(item.startDateKey, 0)
                        }
                        val endMillis = if (!item.isAllDay && item.endTimeMinutes != null) {
                            CalendarPolicy.combineDateAndMinutes(item.endDateKey, item.endTimeMinutes)
                                .takeIf { it > targetMillis }
                        } else {
                            null
                        }
                        onAddCountdownEvent(item.title, cdType, targetMillis, endMillis, false, item.description)
                    }
                    jumpToDate(item.startDateKey)
                    feedbackBanner = if (alsoAddCountdown) "Takvime ve Sayaca eklendi ✨" else "Plan eklendi ✓"
                } else {
                    onUpdateEvent(item)
                    jumpToDate(item.startDateKey)
                    feedbackBanner = "Plan güncellendi ✓"
                }
                editorOpen = false
                editingEvent = null
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Planı sil?") },
            text = { Text("\"${target.title}\" ortak takvimden silinecek.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEvent(target.id)
                    pendingDelete = null
                    feedbackBanner = "Plan silindi"
                }) {
                    Text("Sil", color = ErrorRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Vazgeç", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun PersonalColorLegendCard(
    myName: String,
    partnerName: String,
    customization: CalendarCustomization,
    selectedFilter: CalendarOwnerScope?,
    onSelectFilter: (CalendarOwnerScope) -> Unit,
    onOpenColorSettings: () -> Unit
) {
    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(CalendarOwnerScope.ME, CalendarOwnerScope.PARTNER, CalendarOwnerScope.BOTH).forEach { scope ->
                    val (solid, soft) = ownerColors(scope, customization)
                    val selected = selectedFilter == scope
                    Surface(
                        onClick = { onSelectFilter(scope) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) solid else soft,
                        border = BorderStroke(
                            1.dp,
                            if (selected) solid else solid.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else solid)
                            )
                            Text(
                                text = ownerDisplayName(scope, myName, partnerName),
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
            Text(
                text = "Renkler",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = InkSecondary,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenColorSettings)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CompactMonthCard(
    year: Int,
    month: Int,
    cells: List<CalendarDayCell>,
    selectedDateKey: String,
    events: List<CalendarEventItem>,
    countdowns: List<CountdownEvent>,
    customization: CalendarCustomization,
    compact: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDay: (String) -> Unit,
    onExpand: () -> Unit
) {
    GlassCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (compact) 10.dp else 12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Üst ay çubuğu — başlığa veya ⤢ ikonuna dokununca tam ekran açılır
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onExpand)
                    .padding(end = 4.dp)
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(32.dp)) {
                    Icon(IkappIcons.ChevronLeft, contentDescription = "Önceki ay", tint = InkPrimary, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = CalendarPolicy.formatTurkishMonthYear(year, month),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                    Icon(IkappIcons.ChevronRight, contentDescription = "Sonraki ay", tint = InkPrimary, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onJumpToday,
                    shape = RoundedCornerShape(14.dp),
                    color = SurfacePill
                ) {
                    Text(
                        text = "Bugün",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    onClick = onExpand,
                    shape = CircleShape,
                    color = PrimaryCoralSoft,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IkappIcons.Expand,
                            contentDescription = "Takvimi büyüt",
                            tint = PrimaryCoral,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            CalendarPolicy.WEEKDAY_LABELS_SHORT.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (idx >= 5) PrimaryCoral.copy(alpha = 0.85f) else InkTertiary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        val rows = remember(cells) { cells.chunked(7) }
        val cellHeight = if (compact) 34.dp else 40.dp

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEach { cell ->
                        val dayEvents = CalendarPolicy.eventsForDate(events, cell.dateKey)
                        val activeScopes = remember(dayEvents) {
                            listOf(CalendarOwnerScope.ME, CalendarOwnerScope.PARTNER, CalendarOwnerScope.BOTH)
                                .filter { scope -> dayEvents.any { it.ownerScope == scope } }
                        }
                        val hasCountdown = countdowns.any {
                            CalendarPolicy.dateKeyFromMillis(it.targetAtMillis) == cell.dateKey
                        }
                        val selected = cell.dateKey == selectedDateKey
                        val tintedBg = when {
                            selected -> InkPrimary
                            activeScopes.size == 1 && cell.inCurrentMonth ->
                                ownerColors(activeScopes.first(), customization).second.copy(alpha = 0.72f)
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(cellHeight)
                                .clip(RoundedCornerShape(11.dp))
                                .background(tintedBg)
                                .then(
                                    if (cell.isToday && !selected) {
                                        Modifier.border(1.4.dp, PrimaryCoral, RoundedCornerShape(11.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectDay(cell.dateKey) }
                                .alpha(if (cell.inCurrentMonth) 1f else 0.3f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${cell.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = when {
                                                selected -> Color.White
                                                cell.isToday -> PrimaryCoral
                                                else -> InkPrimary
                                            },
                                            fontWeight = if (selected || cell.isToday || activeScopes.isNotEmpty()) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Medium
                                            }
                                        )
                                    )
                                    if (hasCountdown) {
                                        Text(
                                            text = "★",
                                            fontSize = 7.sp,
                                            color = if (selected) AccentButter else WarningAmber
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    activeScopes.forEach { scope ->
                                        val dotColor = if (selected) {
                                            ownerColors(scope, customization).first.copy(alpha = 0.95f)
                                        } else {
                                            ownerColors(scope, customization).first
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(if (activeScopes.size == 1) 14.dp else 7.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(if (selected && activeScopes.size == 1) Color.White else dotColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactDayPlansCard(
    selectedDateKey: String,
    dayStatus: com.example.ikapp.core.data.DayAvailabilitySummary,
    countdowns: List<CountdownEvent>,
    events: List<CalendarEventItem>,
    myName: String,
    partnerName: String,
    customization: CalendarCustomization,
    onAddForDay: () -> Unit,
    onToggleCompleted: (String) -> Unit,
    onEdit: (CalendarEventItem) -> Unit,
    onDelete: (CalendarEventItem) -> Unit
) {
    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = CalendarPolicy.formatTurkishFullDate(selectedDateKey),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    val (statusText, statusBg, statusFg) = when {
                        dayStatus.hasTimedConflict -> Triple("Çakışma ⚠️", Color(0xFFFDE7EA), ErrorRose)
                        dayStatus.isMutualFree -> Triple("İkiniz de müsait ✨", AccentMint, SuccessGreen)
                        dayStatus.myBusy && dayStatus.partnerBusy -> Triple("İkiniz de yoğun", Color(0xFFFDE7EA), ErrorRose)
                        dayStatus.myBusy -> Triple("${myName.ifBlank { "Sen" }} yoğun", AccentButter, WarningAmber)
                        else -> Triple("${partnerName.ifBlank { "Eşin" }} yoğun", AccentButter, WarningAmber)
                    }
                    CategoryChipBadge(label = statusText, backgroundColor = statusBg, contentColor = statusFg)
                }

                Surface(
                    onClick = onAddForDay,
                    shape = RoundedCornerShape(16.dp),
                    color = PrimaryCoralSoft
                ) {
                    Text(
                        text = "+ Ekle",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryCoral,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (countdowns.isEmpty() && events.isEmpty()) {
                Text(
                    text = "Bu günde plan yok. \"+ Ekle\" ile saat aralıklı yeni plan oluşturabilirsin.",
                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                countdowns.forEach { cd ->
                    val timeRange = remember(cd.targetAtMillis, cd.endAtMillis) {
                        CalendarPolicy.formatCountdownTimeRange(cd.targetAtMillis, cd.endAtMillis)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AccentButter.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("★", color = WarningAmber, fontSize = 15.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cd.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (timeRange != null) {
                                    Text(
                                        text = "🕒 $timeRange",
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF9A6518))
                                    )
                                }
                            }
                            CategoryChipBadge(label = "Sayaç", backgroundColor = Color.White, contentColor = WarningAmber)
                        }
                    }
                }

                events.forEach { ev ->
                    CleanEventRowCard(
                        event = ev,
                        myName = myName,
                        partnerName = partnerName,
                        customization = customization,
                        onToggleCompleted = { onToggleCompleted(ev.id) },
                        onEdit = { onEdit(ev) },
                        onDelete = { onDelete(ev) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanEventRowCard(
    event: CalendarEventItem,
    myName: String,
    partnerName: String,
    customization: CalendarCustomization,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (solid, soft) = ownerColors(event.ownerScope, customization)
    val ownerName = ownerDisplayName(event.ownerScope, myName, partnerName)
    val timeLabel = remember(event) { CalendarPolicy.formatEventTimeRange(event) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, solid.copy(alpha = 0.18f)),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (event.isCompleted) 0.65f else 1f)
            .clickable(onClick = onEdit)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(if (event.location.isNotBlank() || event.description.isNotBlank()) 76.dp else 58.dp)
                    .background(solid)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (event.isCompleted) solid else soft)
                    .border(1.5.dp, solid.copy(alpha = 0.6f), CircleShape)
                    .clickable(onClick = onToggleCompleted),
                contentAlignment = Alignment.Center
            ) {
                if (event.isCompleted) {
                    Icon(IkappIcons.Check, contentDescription = "Tamamlandı", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (event.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = soft) {
                        Text(
                            text = "${event.category.emoji} $ownerName",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = solid,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (event.recurrence != CalendarRecurrence.NONE) {
                        Text(text = "↻", style = MaterialTheme.typography.labelSmall.copy(color = InkTertiary))
                    }
                }
                val extra = event.location.ifBlank { event.description }
                if (extra.isNotBlank()) {
                    Text(
                        text = extra,
                        style = MaterialTheme.typography.labelSmall.copy(color = InkTertiary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = IkappIcons.Trash,
                    contentDescription = "Sil",
                    tint = ErrorRose.copy(alpha = 0.75f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
        }
    }
}

@Composable
private fun UpcomingPlansCard(
    entries: List<UpcomingEntry>,
    todayKey: String,
    myName: String,
    partnerName: String,
    customization: CalendarCustomization,
    onClickEntry: (UpcomingEntry) -> Unit
) {
    GlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Yaklaşanlar",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (entries.isEmpty()) {
                Text(
                    text = "Önümüzdeki 30 günde yaklaşan plan yok.",
                    style = MaterialTheme.typography.bodySmall.copy(color = InkSecondary)
                )
            } else {
                entries.forEach { entry ->
                    val (solid, soft) = ownerColors(entry.event.ownerScope, customization)
                    val dateLabel = if (entry.dateKey == todayKey) {
                        "Bugün"
                    } else {
                        CalendarPolicy.formatShortTurkishDate(entry.dateKey)
                    }
                    Surface(
                        onClick = { onClickEntry(entry) },
                        shape = RoundedCornerShape(16.dp),
                        color = SurfacePill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = soft
                            ) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = solid,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.event.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = InkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ownerDisplayName(entry.event.ownerScope, myName, partnerName)} • ${CalendarPolicy.formatEventTimeRange(entry.event)}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(solid)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedCalendarDialog(
    year: Int,
    month: Int,
    cells: List<CalendarDayCell>,
    selectedDateKey: String,
    myName: String,
    partnerName: String,
    allEvents: List<CalendarEventItem>,
    countdowns: List<CountdownEvent>,
    customization: CalendarCustomization,
    selectedFilter: CalendarOwnerScope?,
    onSelectFilter: (CalendarOwnerScope) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDay: (String) -> Unit,
    onEditEvent: (CalendarEventItem) -> Unit,
    onAddForSelectedDay: () -> Unit,
    onDismiss: () -> Unit
) {
    val visibleEvents = remember(allEvents, selectedFilter) {
        if (selectedFilter == null) allEvents else allEvents.filter { it.ownerScope == selectedFilter }
    }
    val selectedDayEvents = remember(visibleEvents, selectedDateKey) {
        CalendarPolicy.eventsForDate(visibleEvents, selectedDateKey)
    }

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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Üst çubuk
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPrevMonth, modifier = Modifier.size(36.dp)) {
                            Icon(IkappIcons.ChevronLeft, contentDescription = "Önceki ay", tint = InkPrimary)
                        }
                        Text(
                            text = CalendarPolicy.formatTurkishMonthYear(year, month),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(onClick = onNextMonth, modifier = Modifier.size(36.dp)) {
                            Icon(IkappIcons.ChevronRight, contentDescription = "Sonraki ay", tint = InkPrimary)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onJumpToday,
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = "Bugün",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = PrimaryCoral,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.92f),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IkappIcons.Minimize,
                                    contentDescription = "Küçült",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Kişisel renk filtresi
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(CalendarOwnerScope.ME, CalendarOwnerScope.PARTNER, CalendarOwnerScope.BOTH).forEach { scope ->
                        val (solid, soft) = ownerColors(scope, customization)
                        val selected = selectedFilter == scope
                        Surface(
                            onClick = { onSelectFilter(scope) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) solid else soft,
                            border = BorderStroke(1.dp, solid.copy(alpha = if (selected) 1f else 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else solid)
                                )
                                Text(
                                    text = ownerDisplayName(scope, myName, partnerName),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // Haftanın günleri başlık
                Row(modifier = Modifier.fillMaxWidth()) {
                    CalendarPolicy.WEEKDAY_LABELS_SHORT.forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (idx >= 5) PrimaryCoral else InkSecondary,
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Tam boy 6 satır ay ızgarası (renkli mini plan etiketleriyle!)
                val rows = remember(cells) { cells.chunked(7) }
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        rows.forEach { week ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                week.forEach { cell ->
                                    val dayEvents = CalendarPolicy.eventsForDate(visibleEvents, cell.dateKey)
                                    val hasCountdown = countdowns.any {
                                        CalendarPolicy.dateKeyFromMillis(it.targetAtMillis) == cell.dateKey
                                    }
                                    val selected = cell.dateKey == selectedDateKey
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    selected -> PrimaryCoralSoft.copy(alpha = 0.85f)
                                                    cell.inCurrentMonth -> Color.White.copy(alpha = 0.55f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (cell.isToday || selected) 1.4.dp else 0.5.dp,
                                                color = when {
                                                    selected -> PrimaryCoral
                                                    cell.isToday -> PrimaryCoral.copy(alpha = 0.7f)
                                                    else -> Color(0xFFEBDDE6)
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSelectDay(cell.dateKey) }
                                            .alpha(if (cell.inCurrentMonth) 1f else 0.35f)
                                            .padding(horizontal = 2.dp, vertical = 3.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${cell.dayOfMonth}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (cell.isToday || selected) PrimaryCoral else InkPrimary,
                                                    fontWeight = if (cell.isToday || selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    fontSize = 10.sp
                                                )
                                            )
                                            if (hasCountdown) {
                                                Text("★", fontSize = 8.sp, color = WarningAmber)
                                            }
                                        }

                                        dayEvents.take(3).forEach { ev ->
                                            val (solid, _) = ownerColors(ev.ownerScope, customization)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(solid.copy(alpha = if (ev.isCompleted) 0.45f else 0.92f))
                                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = ev.title,
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    lineHeight = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (dayEvents.size > 3) {
                                            Text(
                                                text = "+${dayEvents.size - 3}",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = InkSecondary,
                                                modifier = Modifier.padding(start = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Alt seçili gün hızlı şeridi
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = CalendarPolicy.formatTurkishFullDate(selectedDateKey),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = onAddForSelectedDay,
                                shape = RoundedCornerShape(14.dp),
                                color = PrimaryCoral
                            ) {
                                Text(
                                    text = "+ Ekle",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (selectedDayEvents.isEmpty()) {
                            Text(
                                text = "Bu günde plan yok.",
                                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                selectedDayEvents.forEach { ev ->
                                    val (solid, soft) = ownerColors(ev.ownerScope, customization)
                                    Surface(
                                        onClick = { onEditEvent(ev) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = soft,
                                        border = BorderStroke(1.dp, solid.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(solid)
                                            )
                                            Column {
                                                Text(
                                                    text = ev.title,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        color = InkPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "${ownerDisplayName(ev.ownerScope, myName, partnerName)} • ${CalendarPolicy.formatEventTimeRange(ev)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
