package com.example.ikapp.feature.together

import android.app.DatePickerDialog
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.data.TimeCapsulePolicy
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.core.model.TimeCapsuleItem
import com.example.ikapp.core.util.IkappFormatters
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import java.util.Calendar
import kotlinx.coroutines.launch

@Composable
fun TimeCapsuleTabContent(
    myName: String,
    capsules: List<TimeCapsuleItem>,
    onCreateCapsule: suspend (title: String, body: String, moodEmoji: String, unlockAtMillis: Long) -> RepoResult<Unit>,
    onOpenCapsule: suspend (capsuleId: String) -> RepoResult<String>,
    onDeleteCapsule: suspend (capsuleId: String) -> RepoResult<Unit>,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val now = System.currentTimeMillis()
    var showCreateDialog by remember { mutableStateOf(false) }
    var readerCapsule by remember { mutableStateOf<Pair<TimeCapsuleItem, String>?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var openingId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(text = "Zaman Kapsülü", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Geleceğe mühürlenen mektuplar; tarih gelmeden sunucuda kilitli kalır.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    CoralPillButton(
                        text = "Mühürle",
                        leadingIcon = IkappIcons.Plus,
                        height = 42.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        onClick = {
                            statusMsg = null
                            showCreateDialog = true
                        }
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
            }
        }

        if (capsules.isEmpty()) {
            item {
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Henüz zaman kapsülü yok", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "6 ay sonrası veya 1. yıl dönümünüz için birbirinize sürpriz mektuplar bırakın 💌",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(capsules, key = { it.id }) { capsule ->
                val unlocked = capsule.isUnlocked || TimeCapsulePolicy.isUnlocked(capsule.unlockAtMillis, now)
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (unlocked) AccentMint else PrimaryCoralSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = capsule.moodEmoji, fontSize = 20.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = capsule.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${if (capsule.isMine) "$myName (Sen)" else capsule.senderName} • ${IkappFormatters.formatShortDate(capsule.unlockAtMillis)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                            )
                        }
                        if (capsule.isMine) {
                            Surface(
                                onClick = { scope.launch { onDeleteCapsule(capsule.id) } },
                                shape = CircleShape,
                                color = SurfacePill,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = IkappIcons.Trash,
                                        contentDescription = "Sil",
                                        tint = ErrorRose,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryChipBadge(
                            label = if (unlocked) "Açıldı ✨" else TimeCapsulePolicy.remainingTimeLabel(capsule.unlockAtMillis, now),
                            backgroundColor = if (unlocked) AccentMint else PrimaryCoralSoft,
                            contentColor = if (unlocked) SuccessGreen else PrimaryCoral
                        )

                        if (unlocked) {
                            CoralPillButton(
                                text = if (openingId == capsule.id) "..." else "Mektubu Oku",
                                height = 38.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                onClick = {
                                    openingId = capsule.id
                                    scope.launch {
                                        when (val res = onOpenCapsule(capsule.id)) {
                                            is RepoResult.Error -> {
                                                isError = true
                                                statusMsg = res.message
                                            }
                                            is RepoResult.Success -> {
                                                readerCapsule = capsule to res.data
                                            }
                                        }
                                        openingId = null
                                    }
                                }
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IkappIcons.Lock,
                                    contentDescription = null,
                                    tint = InkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Mühürlü",
                                    style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCapsuleDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, body, emoji, unlockAt ->
                val res = onCreateCapsule(title, body, emoji, unlockAt)
                if (res is RepoResult.Success) {
                    isError = false
                    statusMsg = "Mektup kapsülü mühürlendi! 💌"
                    showCreateDialog = false
                }
                res
            }
        )
    }

    readerCapsule?.let { (item, body) ->
        AlertDialog(
            onDismissRequest = { readerCapsule = null },
            containerColor = Color(0xFFFFF8FB),
            shape = RoundedCornerShape(28.dp),
            title = {
                Column {
                    Text(text = "${item.moodEmoji} ${item.title}", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${item.senderName} • ${IkappFormatters.formatShortDate(item.createdAtMillis)} tarihinde mühürledi",
                        style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                    )
                }
            },
            text = {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfacePill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            },
            confirmButton = {
                CoralPillButton(
                    text = "Kapat",
                    height = 42.dp,
                    onClick = { readerCapsule = null }
                )
            }
        )
    }
}

@Composable
private fun CreateCapsuleDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (title: String, body: String, moodEmoji: String, unlockAtMillis: Long) -> RepoResult<Unit>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val emojis = listOf("💌", "🌹", "✨", "🌙")
    val presets = listOf(
        "1 Hafta" to 7,
        "1 Ay" to 30,
        "3 Ay" to 90,
        "6 Ay" to 180,
        "1 Yıl" to 365
    )

    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf(emojis.first()) }
    var unlockAtMillis by remember {
        mutableLongStateOf(System.currentTimeMillis() + 30L * 86_400_000L)
    }
    var busy by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = { Text("Mektup Mühürle", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PillTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 80) title = it
                        errMsg = null
                    },
                    placeholder = "Mektup başlığı..."
                )
                PillTextField(
                    value = body,
                    onValueChange = {
                        if (it.length <= 2000) body = it
                        errMsg = null
                    },
                    placeholder = "Gelecekteki bize bir not yaz...",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    emojis.forEach { e ->
                        val active = selectedEmoji == e
                        Surface(
                            onClick = { selectedEmoji = e },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) PrimaryCoralSoft else SurfacePill,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = e,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Açılış tarihi: ${IkappFormatters.formatShortDate(unlockAtMillis)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PrimaryCoral,
                        fontWeight = FontWeight.Bold
                    )
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { (label, days) ->
                                Surface(
                                    onClick = {
                                        unlockAtMillis = System.currentTimeMillis() + days.toLong() * 86_400_000L
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfacePill,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = InkPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                            if (row.size < 3) {
                                Surface(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply { timeInMillis = unlockAtMillis }
                                        DatePickerDialog(
                                            context,
                                            { _, year, month, day ->
                                                val chosen = Calendar.getInstance().apply {
                                                    set(year, month, day, 9, 0, 0)
                                                    set(Calendar.MILLISECOND, 0)
                                                }
                                                unlockAtMillis = chosen.timeInMillis
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).apply {
                                            datePicker.minDate = System.currentTimeMillis() + 86_400_000L
                                        }.show()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = PrimaryCoralSoft,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Özel Tarih",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = PrimaryCoral,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (errMsg != null) {
                    Text(
                        text = errMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose)
                    )
                }
            }
        },
        confirmButton = {
            CoralPillButton(
                text = if (busy) "Mühürleniyor..." else "Mühürle",
                height = 42.dp,
                enabled = title.trim().length >= 2 && body.trim().length >= 5 && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        when (val res = onCreate(title, body, selectedEmoji, unlockAtMillis)) {
                            is RepoResult.Error -> errMsg = res.message
                            is RepoResult.Success -> errMsg = null
                        }
                        busy = false
                    }
                }
            )
        },
        dismissButton = {
            SecondaryPillButton(
                text = "Vazgeç",
                height = 42.dp,
                horizontalPadding = 14.dp,
                onClick = { if (!busy) onDismiss() }
            )
        }
    )
}
