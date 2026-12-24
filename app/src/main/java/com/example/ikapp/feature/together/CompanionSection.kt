package com.example.ikapp.feature.together

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.data.CompanionPolicy
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PillTextField
import com.example.ikapp.core.model.CompanionType
import com.example.ikapp.core.model.CoupleCompanionState
import com.example.ikapp.ui.theme.AccentMint
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import com.example.ikapp.ui.theme.SuccessGreen
import com.example.ikapp.ui.theme.SurfacePill
import kotlinx.coroutines.launch

@Composable
fun CompanionTabContent(
    partnerName: String,
    isRemoteMode: Boolean,
    companion: CoupleCompanionState,
    onCare: suspend () -> RepoResult<Unit>,
    onUpdateConfig: suspend (CompanionType, String) -> RepoResult<Unit>,
    onSimulatePartnerCare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var caring by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val stage = CompanionPolicy.stageForPoints(companion.carePoints)
    val prevThreshold = CompanionPolicy.previousStageThreshold(stage)
    val nextThreshold = CompanionPolicy.nextStageThreshold(stage)
    val xpProgress = if (stage >= 4) 1f else {
        ((companion.carePoints - prevThreshold).toFloat() / (nextThreshold - prevThreshold).coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
    }
    val stageTitle = CompanionPolicy.stageTitle(companion.companionType, stage)
    val isWilting = companion.health < 40

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Streak & Seviye Kartı
        GlassCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = companion.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Aşama $stage • $stageTitle",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                TextButton(onClick = { showRenameDialog = true }) {
                    Text(
                        text = "Adını Değiştir",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryCoral,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Animasyonlu özel Compose Canvas illüstrasyonu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isWilting) Color(0xFFF6ECF0) else Color(0xFFFFF8FB)),
                contentAlignment = Alignment.Center
            ) {
                CompanionAnimatedCanvas(
                    type = companion.companionType,
                    stage = stage,
                    isSad = isWilting,
                    modifier = Modifier.fillMaxSize()
                )
                if (isWilting) {
                    CategoryChipBadge(
                        label = "Bakım bekliyor 🥺",
                        backgroundColor = Color(0xFFEBD9E0),
                        contentColor = ErrorRose,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompanionStatPill(
                    emoji = "🔥",
                    label = "Streak",
                    value = "${companion.streakDays} gün",
                    bg = PrimaryCoralSoft,
                    modifier = Modifier.weight(1f)
                )
                CompanionStatPill(
                    emoji = "🏆",
                    label = "En İyi",
                    value = "${companion.bestStreak} gün",
                    bg = SurfacePill,
                    modifier = Modifier.weight(1f)
                )
                CompanionStatPill(
                    emoji = "💚",
                    label = "Sağlık",
                    value = "%${companion.health}",
                    bg = if (isWilting) Color(0xFFFBE2E6) else AccentMint,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (stage >= 4) "Son aşamaya ulaştınız! ✨" else "Büyüme Puanı",
                    style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                )
                Text(
                    text = if (stage >= 4) "${companion.carePoints} XP" else "${companion.carePoints} / $nextThreshold XP",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PrimaryCoral,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { xpProgress },
                color = PrimaryCoral,
                trackColor = SurfacePill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(Modifier.height(12.dp))

            // Günlük bakım durumları
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CareBadge(
                    label = if (companion.caredByMeToday) "Sen bugün baktın ✓" else "Sen henüz bakmadın",
                    done = companion.caredByMeToday,
                    modifier = Modifier.weight(1f)
                )
                CareBadge(
                    label = if (companion.caredByPartnerToday) "$partnerName baktı ✓" else "$partnerName bekleniyor",
                    done = companion.caredByPartnerToday,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            CoralPillButton(
                text = if (companion.caredByMeToday) {
                    "Bugünkü Bakım Tamam ✓"
                } else if (caring) {
                    "Kaydediliyor..."
                } else {
                    "${companion.companionType.emoji} ${companion.companionType.actionLabel} (+15 XP)"
                },
                leadingIcon = IkappIcons.Heart,
                enabled = !companion.caredByMeToday && !caring,
                onClick = {
                    caring = true
                    scope.launch {
                        when (val res = onCare()) {
                            is RepoResult.Error -> {
                                isError = true
                                statusMsg = res.message
                            }
                            is RepoResult.Success -> {
                                isError = false
                                statusMsg = if (companion.caredByPartnerToday) {
                                    "İkiniz de baktınız! +10 bonus XP kazandınız ♡"
                                } else {
                                    "Bakım tamamlandı! Streak büyümeye devam ediyor ♡"
                                }
                            }
                        }
                        caring = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (statusMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isError) ErrorRose else SuccessGreen
                    )
                )
            }

            if (!isRemoteMode && !companion.caredByPartnerToday) {
                TextButton(
                    onClick = onSimulatePartnerCare,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Demo: $partnerName de bakım yapsın",
                        style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                    )
                }
            }
        }

        // Tür Seçimi (Bitki / Kedi)
        GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
            Text(text = "Ortak Dostunuzu Seçin", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompanionType.entries.forEach { type ->
                    val selected = companion.companionType == type
                    Surface(
                        onClick = {
                            if (selected) return@Surface
                            scope.launch {
                                val nextName = if (companion.name == "Minik Filiz" && type == CompanionType.CAT) {
                                    "Pamuk"
                                } else if (companion.name == "Pamuk" && type == CompanionType.PLANT) {
                                    "Minik Filiz"
                                } else {
                                    companion.name
                                }
                                onUpdateConfig(type, nextName)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) PrimaryCoralSoft else SurfacePill,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = "${type.emoji} ${type.label}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (selected) PrimaryCoral else InkSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var nameInput by remember(companion.name) { mutableStateOf(companion.name) }
        var renameErr by remember { mutableStateOf<String?>(null) }
        var saving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!saving) showRenameDialog = false },
            containerColor = Color(0xFFFDF7FA),
            shape = RoundedCornerShape(28.dp),
            title = { Text("İsim Ver", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillTextField(
                        value = nameInput,
                        onValueChange = {
                            if (it.length <= 24) nameInput = it
                            renameErr = null
                        },
                        placeholder = "Örn. Minik Filiz, Pamuk..."
                    )
                    if (renameErr != null) {
                        Text(
                            text = renameErr.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose)
                        )
                    }
                }
            },
            confirmButton = {
                CoralPillButton(
                    text = if (saving) "..." else "Kaydet",
                    height = 42.dp,
                    enabled = nameInput.trim().length >= 2 && !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            when (val res = onUpdateConfig(companion.companionType, nameInput)) {
                                is RepoResult.Error -> renameErr = res.message
                                is RepoResult.Success -> showRenameDialog = false
                            }
                            saving = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { if (!saving) showRenameDialog = false }) {
                    Text("Vazgeç", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun CompanionAnimatedCanvas(
    type: CompanionType,
    stage: Int,
    isSad: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "companionBob")
    val bob by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val sway by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val baseY = size.height * 0.84f

        // Yumuşak zemin gölgesi
        drawOval(
            color = Color(0x1AC88EA6),
            topLeft = Offset(cx - 72f, baseY - 12f),
            size = Size(144f, 24f)
        )

        if (type == CompanionType.PLANT) {
            // Saksı
            val potPath = Path().apply {
                moveTo(cx - 46f, baseY - 62f)
                lineTo(cx + 46f, baseY - 62f)
                lineTo(cx + 34f, baseY)
                lineTo(cx - 34f, baseY)
                close()
            }
            drawPath(potPath, color = Color(0xFFEF9A9A))
            drawRoundRect(
                color = Color(0xFFEF7479),
                topLeft = Offset(cx - 52f, baseY - 72f),
                size = Size(104f, 16f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Toprak
            drawOval(
                color = Color(0xFF7D5A50),
                topLeft = Offset(cx - 42f, baseY - 68f),
                size = Size(84f, 14f)
            )

            val droop = if (isSad) 28f else 0f
            val leafColor = if (isSad) Color(0xFFA8A382) else Color(0xFF5FB487)
            val stemColor = if (isSad) Color(0xFF8C876E) else Color(0xFF3E9E72)
            val stemTopY = baseY - (72f + stage * 30f) + bob * 0.6f

            // Gövde
            val stemPath = Path().apply {
                moveTo(cx, baseY - 66f)
                quadraticTo(
                    cx + (if (isSad) droop else sway),
                    (baseY - 66f + stemTopY) / 2f,
                    cx + (if (isSad) droop * 0.6f else sway * 0.5f),
                    stemTopY
                )
            }
            drawPath(stemPath, color = stemColor, style = Stroke(width = 12f, cap = StrokeCap.Round))

            val tipX = cx + (if (isSad) droop * 0.6f else sway * 0.5f)
            // Yapraklar
            drawOval(
                color = leafColor,
                topLeft = Offset(tipX - 50f, stemTopY + (if (isSad) 12f else -6f)),
                size = Size(48f, 24f)
            )
            if (stage >= 2) {
                drawOval(
                    color = leafColor,
                    topLeft = Offset(tipX + 4f, stemTopY + (if (isSad) 18f else 0f)),
                    size = Size(50f, 24f)
                )
            }
            if (stage >= 3) {
                drawOval(
                    color = if (isSad) Color(0xFFB3B091) else Color(0xFF7AD0A1),
                    topLeft = Offset(tipX - 24f, stemTopY - 34f),
                    size = Size(48f, 28f)
                )
            }
            if (stage >= 4) {
                // Çiçek taç yaprakları
                val bloomCenter = Offset(tipX, stemTopY - 40f)
                val petalColor = if (isSad) Color(0xFFD8B8C0) else Color(0xFFF397A5)
                listOf(
                    Offset(-18f, 0f),
                    Offset(18f, 0f),
                    Offset(0f, -18f),
                    Offset(0f, 18f)
                ).forEach { off ->
                    drawCircle(color = petalColor, radius = 16f, center = bloomCenter + off)
                }
                drawCircle(color = Color(0xFFFFD166), radius = 13f, center = bloomCenter)
            }
        } else {
            // Sevimli pastel kedi
            val scale = 0.72f + stage * 0.08f
            val bodyW = 104f * scale
            val bodyH = 82f * scale
            val bodyColor = if (isSad) Color(0xFFD8CCD4) else Color(0xFFF8E6EE)
            val earInner = Color(0xFFF397A5)
            val centerY = baseY - bodyH * 0.52f + bob * 0.5f

            // Sallanan kuyruk
            val tailPath = Path().apply {
                moveTo(cx + bodyW * 0.36f, centerY + bodyH * 0.22f)
                quadraticTo(
                    cx + bodyW * 0.72f,
                    centerY + (if (isSad) 30f else -24f + sway * 1.4f),
                    cx + bodyW * 0.65f,
                    centerY - (if (isSad) -20f else 42f)
                )
            }
            drawPath(tailPath, color = bodyColor, style = Stroke(width = 16f, cap = StrokeCap.Round))

            // Gövde
            drawOval(
                color = bodyColor,
                topLeft = Offset(cx - bodyW / 2f, centerY - bodyH / 2f),
                size = Size(bodyW, bodyH)
            )
            // Baş
            val headR = 44f * scale
            val headCenter = Offset(cx, centerY - bodyH * 0.55f)
            // Kulaklar
            val leftEar = Path().apply {
                moveTo(headCenter.x - headR * 0.85f, headCenter.y - headR * 0.2f)
                lineTo(headCenter.x - headR * 0.68f, headCenter.y - headR * 1.25f)
                lineTo(headCenter.x - headR * 0.12f, headCenter.y - headR * 0.72f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(headCenter.x + headR * 0.85f, headCenter.y - headR * 0.2f)
                lineTo(headCenter.x + headR * 0.68f, headCenter.y - headR * 1.25f)
                lineTo(headCenter.x + headR * 0.12f, headCenter.y - headR * 0.72f)
                close()
            }
            drawPath(leftEar, color = bodyColor)
            drawPath(rightEar, color = bodyColor)
            drawCircle(color = earInner, radius = 9f * scale, center = Offset(headCenter.x - headR * 0.56f, headCenter.y - headR * 0.78f))
            drawCircle(color = earInner, radius = 9f * scale, center = Offset(headCenter.x + headR * 0.56f, headCenter.y - headR * 0.78f))

            drawCircle(color = bodyColor, radius = headR, center = headCenter)

            // Gözler
            val eyeColor = Color(0xFF3E3347)
            val eyeOffsetX = headR * 0.36f
            val eyeY = headCenter.y - headR * 0.08f
            if (isSad) {
                drawLine(eyeColor, Offset(headCenter.x - eyeOffsetX - 8f, eyeY), Offset(headCenter.x - eyeOffsetX + 8f, eyeY + 4f), strokeWidth = 4f, cap = StrokeCap.Round)
                drawLine(eyeColor, Offset(headCenter.x + eyeOffsetX - 8f, eyeY + 4f), Offset(headCenter.x + eyeOffsetX + 8f, eyeY), strokeWidth = 4f, cap = StrokeCap.Round)
            } else {
                drawCircle(eyeColor, radius = 5.5f * scale, center = Offset(headCenter.x - eyeOffsetX, eyeY))
                drawCircle(eyeColor, radius = 5.5f * scale, center = Offset(headCenter.x + eyeOffsetX, eyeY))
            }
            // Burun ve yanaklar
            drawCircle(color = PrimaryCoral, radius = 4.5f * scale, center = Offset(headCenter.x, headCenter.y + headR * 0.16f))
            drawCircle(color = Color(0x55EF7479), radius = 8f * scale, center = Offset(headCenter.x - headR * 0.55f, headCenter.y + headR * 0.22f))
            drawCircle(color = Color(0x55EF7479), radius = 8f * scale, center = Offset(headCenter.x + headR * 0.55f, headCenter.y + headR * 0.22f))

            // Aşama 4 — Kraliyet Tacı
            if (stage >= 4 && !isSad) {
                val crown = Path().apply {
                    val cy = headCenter.y - headR * 0.85f
                    moveTo(headCenter.x - 18f, cy)
                    lineTo(headCenter.x - 20f, cy - 22f)
                    lineTo(headCenter.x - 6f, cy - 10f)
                    lineTo(headCenter.x, cy - 28f)
                    lineTo(headCenter.x + 6f, cy - 10f)
                    lineTo(headCenter.x + 20f, cy - 22f)
                    lineTo(headCenter.x + 18f, cy)
                    close()
                }
                drawPath(crown, color = Color(0xFFFFD166))
            }
        }
    }
}

@Composable
private fun CompanionStatPill(
    emoji: String,
    label: String,
    value: String,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = emoji, fontSize = 18.sp)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = InkPrimary,
                fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary),
            maxLines = 1
        )
    }
}

@Composable
private fun CareBadge(
    label: String,
    done: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (done) AccentMint else SurfacePill)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (done) SuccessGreen else InkSecondary,
                fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
            ),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
