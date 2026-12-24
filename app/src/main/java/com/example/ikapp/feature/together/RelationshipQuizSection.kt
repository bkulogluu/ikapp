package com.example.ikapp.feature.together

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.data.CoupleQuizzesSeed
import com.example.ikapp.core.data.QuizMatchPolicy
import com.example.ikapp.core.data.QuizPack
import com.example.ikapp.core.data.RepoResult
import com.example.ikapp.core.designsystem.CategoryChipBadge
import com.example.ikapp.core.designsystem.CoralPillButton
import com.example.ikapp.core.designsystem.GlassCard
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.SecondaryPillButton
import com.example.ikapp.core.model.QuizPackResult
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
fun RelationshipQuizTabContent(
    myName: String,
    partnerName: String,
    isRemoteMode: Boolean,
    results: List<QuizPackResult>,
    onSubmitAnswers: suspend (packId: String, answers: List<Int>) -> RepoResult<Unit>,
    onSimulatePartnerSubmission: (packId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val resultByPack = remember(results) { results.associateBy { it.packId } }
    var activePack by remember { mutableStateOf<QuizPack?>(null) }
    var comparePack by remember { mutableStateOf<Pair<QuizPack, QuizPackResult>?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Text(text = "İlişki Testleri", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "İkiniz de 5 soruyu tamamlamadan cevaplarınız birbirine görünmez. Sonra uyum yüzdeniz açılır!",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        items(CoupleQuizzesSeed.packs, key = { it.id }) { pack ->
            val res = resultByPack[pack.id]
            val matchPercent = if (res != null && res.isUnlocked) {
                QuizMatchPolicy.computeMatchPercent(res.myAnswers.orEmpty(), res.partnerAnswers.orEmpty())
            } else null

            GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryCoralSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = pack.emoji, fontSize = 22.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = pack.title, style = MaterialTheme.typography.titleMedium)
                        Text(text = pack.subtitle, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (badgeText, badgeBg, badgeFg) = when {
                        matchPercent != null -> Triple("%$matchPercent Uyum", AccentMint, SuccessGreen)
                        res?.myAnswers != null -> Triple("$partnerName bekleniyor", PrimaryCoralSoft, PrimaryCoral)
                        res?.partnerHasSubmitted == true -> Triple("$partnerName çözdü!", PrimaryCoralSoft, PrimaryCoral)
                        else -> Triple("5 Soru", SurfacePill, InkSecondary)
                    }
                    CategoryChipBadge(
                        label = badgeText,
                        backgroundColor = badgeBg,
                        contentColor = badgeFg
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (res != null && res.isUnlocked) {
                            CoralPillButton(
                                text = "Karşılaştır",
                                height = 38.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                onClick = { comparePack = pack to res }
                            )
                            SecondaryPillButton(
                                text = "Yeniden",
                                height = 38.dp,
                                horizontalPadding = 12.dp,
                                onClick = { activePack = pack }
                            )
                        } else {
                            CoralPillButton(
                                text = if (res?.myAnswers != null) "Cevabı Değiştir" else "Testi Çöz",
                                height = 38.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                onClick = { activePack = pack }
                            )
                        }
                    }
                }

                if (res != null && res.myAnswers != null && !res.isUnlocked && !isRemoteMode) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { onSimulatePartnerSubmission(pack.id) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = "Demo: $partnerName de testi çözsün",
                            style = MaterialTheme.typography.labelMedium.copy(color = PrimaryCoral)
                        )
                    }
                }
            }
        }
    }

    activePack?.let { pack ->
        QuizRunnerDialog(
            pack = pack,
            onDismiss = { activePack = null },
            onSubmit = { answers ->
                val res = onSubmitAnswers(pack.id, answers)
                if (res is RepoResult.Success) {
                    activePack = null
                }
                res
            }
        )
    }

    comparePack?.let { (pack, res) ->
        val myAnswers = res.myAnswers.orEmpty()
        val partnerAnswers = res.partnerAnswers.orEmpty()
        val percent = QuizMatchPolicy.computeMatchPercent(myAnswers, partnerAnswers)

        AlertDialog(
            onDismissRequest = { comparePack = null },
            containerColor = Color(0xFFFFF8FB),
            shape = RoundedCornerShape(28.dp),
            title = {
                Column {
                    Text(text = "${pack.emoji} %$percent Uyum!", style = MaterialTheme.typography.headlineMedium.copy(color = PrimaryCoral))
                    Text(
                        text = QuizMatchPolicy.matchComment(percent),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(pack.questions.indices.toList()) { idx ->
                        val q = pack.questions[idx]
                        val myIdx = myAnswers.getOrNull(idx) ?: 0
                        val pIdx = partnerAnswers.getOrNull(idx) ?: 0
                        val matched = myIdx == pIdx
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (matched) AccentMint.copy(alpha = 0.7f) else SurfacePill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}. ${q.text}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = InkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "$myName: ${q.options.getOrElse(myIdx) { "-" }}",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary)
                                )
                                Text(
                                    text = "$partnerName: ${q.options.getOrElse(pIdx) { "-" }}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (matched) SuccessGreen else PrimaryCoral,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                CoralPillButton(
                    text = "Harika!",
                    height = 42.dp,
                    onClick = { comparePack = null }
                )
            }
        )
    }
}

@Composable
private fun QuizRunnerDialog(
    pack: QuizPack,
    onDismiss: () -> Unit,
    onSubmit: suspend (List<Int>) -> RepoResult<Unit>
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    val picks = remember { mutableStateListOf(-1, -1, -1, -1, -1) }
    var busy by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val question = pack.questions[step]
    val selectedOption = picks[step]

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = Color(0xFFFDF7FA),
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "${pack.emoji} ${pack.title}", style = MaterialTheme.typography.titleLarge)
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / pack.questions.size.toFloat() },
                    color = PrimaryCoral,
                    trackColor = SurfacePill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                )
                Text(
                    text = "Soru ${step + 1} / ${pack.questions.size}",
                    style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = question.text, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                question.options.forEachIndexed { idx, opt ->
                    val chosen = selectedOption == idx
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) PrimaryCoralSoft else SurfacePill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                picks[step] = idx
                                errMsg = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (chosen) PrimaryCoral else InkPrimary,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (chosen) {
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
                text = if (step < pack.questions.lastIndex) "Sonraki" else if (busy) "Gönderiliyor..." else "Tamamla",
                height = 42.dp,
                enabled = selectedOption >= 0 && !busy,
                onClick = {
                    if (step < pack.questions.lastIndex) {
                        step++
                    } else {
                        busy = true
                        scope.launch {
                            when (val res = onSubmit(picks.toList())) {
                                is RepoResult.Error -> errMsg = res.message
                                is RepoResult.Success -> errMsg = null
                            }
                            busy = false
                        }
                    }
                }
            )
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (busy) return@TextButton
                    if (step > 0) step-- else onDismiss()
                }
            ) {
                Text(if (step > 0) "Geri" else "Kapat", color = InkSecondary)
            }
        }
    )
}
